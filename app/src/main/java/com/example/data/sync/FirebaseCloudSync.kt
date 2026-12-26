package com.example.data.sync

import com.example.data.firebase.FirebaseEnvironment
import com.example.data.repository.ValteRepository
import com.example.domain.WorkingStateSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

/**
 * Per-account cloud backup. Room remains the source used by the UI while offline.
 * On sign-in, the newest working snapshot and per-date history entries are merged
 * using their saved timestamps; cloud data is never shared between Firebase UIDs.
 */
interface CloudSyncService {
    suspend fun sync(uid: String, branchName: String, repository: ValteRepository)
    suspend fun deleteHistory(uid: String, branchName: String, businessDate: String)
}

class FirebaseCloudSync(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) : CloudSyncService {

    override suspend fun sync(
        uid: String,
        branchName: String,
        repository: ValteRepository
    ) {
        FirebaseEnvironment.requireStagingProject()
        val branch = firestore.collection("users").document(uid)
            .collection("branches").document(branchName)

        val localWorking = repository.loadWorkingState(branchName)
        val remoteWorkingRef = branch.collection("workingState").document("current")
        val remoteWorking = remoteWorkingRef.get().await()
        val remoteWorkingData = remoteWorking.data

        if (remoteWorkingData != null &&
            (remoteWorkingData.longValue("updatedAt") ?: 0L) > localWorking.updatedAt
        ) {
            repository.saveWorkingState(remoteWorkingData.toWorkingState(branchName))
        } else {
            remoteWorkingRef.set(localWorking.toCloudMap()).await()
        }

        val historyCollection = branch.collection("dailyHistory")
        val localHistory = repository.observeDailyHistory(branchName).first()
        val remoteHistory = historyCollection.get().await()
        val localByDate = localHistory.associateBy { it.businessDate }

        remoteHistory.documents.forEach { document ->
            val data = document.data ?: return@forEach
            val date = document.id
            val remoteSavedAt = data.longValue("savedAt") ?: 0L
            val localEntry = localByDate[date]
            if (localEntry == null || remoteSavedAt > localEntry.savedAt) {
                val balance = data.longValue("finalBalanceMinor") ?: return@forEach
                repository.saveDailyHistory(branchName, date, balance, remoteSavedAt)
            }
        }

        localHistory.forEach { entry ->
            val remote = remoteHistory.documents.firstOrNull { it.id == entry.businessDate }
            val remoteSavedAt = remote?.data?.longValue("savedAt") ?: 0L
            if (entry.savedAt >= remoteSavedAt) {
                historyCollection.document(entry.businessDate).set(
                    mapOf(
                        "branchName" to branchName,
                        "businessDate" to entry.businessDate,
                        "finalBalanceMinor" to entry.finalBalanceMinor,
                        "savedAt" to entry.savedAt
                    )
                ).await()
            }
        }
    }

    override suspend fun deleteHistory(
        uid: String,
        branchName: String,
        businessDate: String
    ) {
        FirebaseEnvironment.requireStagingProject()
        firestore.collection("users").document(uid)
            .collection("branches").document(branchName)
            .collection("dailyHistory").document(businessDate)
            .delete().await()
    }

    private fun WorkingStateSnapshot.toCloudMap(): Map<String, Any> = mapOf(
        "branchName" to branchName,
        "bundleCounts" to bundleCounts.entries.associate { it.key.toString() to it.value },
        "pettyCounts" to pettyCounts.entries.associate { it.key.toString() to it.value },
        "previousEndingBalanceMinor" to previousEndingBalanceMinor,
        "creditMinor" to creditMinor,
        "debitMinor" to debitMinor,
        "updatedAt" to updatedAt
    )

    private fun Map<String, Any>.toWorkingState(branchName: String): WorkingStateSnapshot {
        fun counts(name: String): Map<Long, Long> =
            (this[name] as? Map<*, *>)?.mapNotNull { (key, value) ->
                val denomination = key?.toString()?.toLongOrNull()
                val quantity = (value as? Number)?.toLong()
                if (denomination != null && quantity != null) denomination to quantity.coerceAtLeast(0L)
                else null
            }?.toMap().orEmpty()

        return WorkingStateSnapshot(
            branchName = branchName,
            bundleCounts = counts("bundleCounts"),
            pettyCounts = counts("pettyCounts"),
            previousEndingBalanceMinor = longValue("previousEndingBalanceMinor") ?: 0L,
            creditMinor = longValue("creditMinor") ?: 0L,
            debitMinor = longValue("debitMinor") ?: 0L,
            updatedAt = longValue("updatedAt") ?: System.currentTimeMillis()
        )
    }

    private fun Map<String, Any>.longValue(key: String): Long? =
        (this[key] as? Number)?.toLong()
}
