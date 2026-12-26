package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.auth.AuthFailure
import com.example.data.auth.AuthService
import com.example.data.auth.AuthSession
import com.example.data.auth.DefaultAuthService
import com.example.data.repository.LocalValteRepository
import com.example.data.repository.ValteRepository
import com.example.data.sync.CloudSyncService
import com.example.domain.AuditTrailEntry
import com.example.domain.BUNDLE_DENOMINATIONS
import com.example.domain.CashCalculator
import com.example.domain.DEFAULT_BRANCH_NAME
import com.example.domain.DailyCashRecord
import com.example.domain.DailyHistoryEntry
import com.example.domain.DateUtils
import com.example.domain.DemoUser
import com.example.domain.EtbFormatter
import com.example.domain.PETTY_DENOMINATIONS
import com.example.domain.STATUS_DRAFT
import com.example.domain.STATUS_FINALIZED
import com.example.domain.WorkingStateSnapshot
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

sealed interface ValteScreen {
    data object Splash : ValteScreen
    data object Onboarding : ValteScreen
    data object Login : ValteScreen
    data object Register : ValteScreen
    data object Home : ValteScreen
    data object CashCounting : ValteScreen
    data object DailyCalculation : ValteScreen
    data object Reconciliation : ValteScreen
    data object History : ValteScreen
    data class HistoryDetail(val businessDate: String) : ValteScreen
    data object Settings : ValteScreen
    data object DeveloperSupport : ValteScreen
}

data class ValteUiState(
    val currentScreen: ValteScreen = ValteScreen.Splash,
    val isReady: Boolean = false,
    val isBusy: Boolean = false,
    val isGoogleBusy: Boolean = false,
    val user: DemoUser? = null,
    val branchName: String = DEFAULT_BRANCH_NAME,
    val workingDate: String = DateUtils.todayIso(),
    val previousEndingBalanceMinor: Long = LocalValteRepository.DEFAULT_PREVIOUS_BALANCE_MINOR,
    val currentRecordStatus: String = STATUS_DRAFT,
    val currentRecordFinalizedAt: Long? = null,
    val bundleCounts: Map<Long, Long> = CashCalculator.emptyCounts(BUNDLE_DENOMINATIONS),
    val pettyCounts: Map<Long, Long> = CashCalculator.emptyCounts(PETTY_DENOMINATIONS),
    val creditInput: String = "",
    val debitInput: String = "",
    val creditMinor: Long = 0L,
    val debitMinor: Long = 0L,
    val creditError: String? = null,
    val debitError: String? = null,
    val authError: String? = null,
    val googleAuthError: String? = null,
    val loginFailureCount: Int = 0,
    val feedbackMessage: String? = null,
    val historyRecords: List<DailyHistoryEntry> = emptyList(),
    val selectedDateAudit: List<AuditTrailEntry> = emptyList()
) {
    val totalBundleCashMinor: Long
        get() = CashCalculator.totalBundleCashMinor(bundleCounts)

    val totalPettyCashMinor: Long
        get() = CashCalculator.totalPettyCashMinor(pettyCounts)

    val physicalCashMinor: Long
        get() = CashCalculator.physicalCashMinor(totalBundleCashMinor, totalPettyCashMinor)

    val calculatedBalanceMinor: Long
        get() = CashCalculator.calculatedBalanceMinor(
            previousEndingBalanceMinor = previousEndingBalanceMinor,
            creditMinor = creditMinor,
            debitMinor = debitMinor
        )

    val differenceMinor: Long
        get() = CashCalculator.differenceMinor(physicalCashMinor, calculatedBalanceMinor)

    val isBalanced: Boolean
        get() = CashCalculator.isBalanced(differenceMinor)

    val isCurrentDateFinalized: Boolean
        get() = currentRecordStatus == STATUS_FINALIZED

    val greetingLabel: String
        get() {
            val hour = java.util.Calendar.getInstance(DateUtils.ethiopiaTimeZone)
                .get(java.util.Calendar.HOUR_OF_DAY)
            return when (hour) {
                in 5..11 -> "Good morning"
                in 12..17 -> "Good afternoon"
                else -> "Good evening"
            }
        }
}

class ValteViewModel(
    private val repository: ValteRepository,
    private val authService: AuthService = DefaultAuthService(repository),
    private val cloudSyncService: CloudSyncService? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ValteUiState())
    val uiState: StateFlow<ValteUiState> = _uiState.asStateFlow()

    // Kept strictly in memory only; never persisted to plain-text storage.
    private var inMemoryAuthSession: AuthSession? = null

    private val workingStateWriteMutex = Mutex()

    private var historyJob: Job? = null
    private var auditJob: Job? = null

    init {
        bootstrap()
    }

    private fun bootstrap() {
        viewModelScope.launch {
            repository.ensureSeedData()
            val restoredSession = authService.currentSession()
            inMemoryAuthSession = restoredSession
            if (restoredSession == null) repository.setActiveUsername(null)
            val activeUser = restoredSession?.user ?: repository.getActiveUser()
            val branch = activeUser?.branchName ?: DEFAULT_BRANCH_NAME
            val today = DateUtils.todayIso()
            val storedDate = repository.getActiveWorkingDate()
            // Advance stale dates to today (Africa/Addis_Ababa) while ALWAYS keeping working inputs.
            val workingDate = if (storedDate < today) today else storedDate
            repository.setActiveWorkingDate(workingDate)
            restoredSession?.firebaseUid?.let { uid ->
                runCatching { withTimeoutOrNull(5_000L) { cloudSyncService?.sync(uid, storageBranchKey(branch), repository) } }
            }

            observeHistory(branch)
            loadWorkingStateForDate(branch, workingDate)

            _uiState.update {
                it.copy(
                    user = activeUser,
                    branchName = branch,
                    workingDate = workingDate,
                    isReady = true
                )
            }

            // Brief splash display matching the branded welcome screen
            delay(1300L)
            val nextScreen = when {
                activeUser != null -> ValteScreen.Home
                repository.hasSeenOnboarding() -> ValteScreen.Login
                else -> ValteScreen.Onboarding
            }
            _uiState.update { it.copy(currentScreen = nextScreen) }
        }
    }

    private fun storageBranchKey(branchName: String): String =
        inMemoryAuthSession?.firebaseUid?.let { "$branchName#$it" } ?: branchName

    private fun observeHistory(branchName: String) {
        historyJob?.cancel()
        historyJob = viewModelScope.launch {
            repository.observeDailyHistory(storageBranchKey(branchName)).collect { list ->
                _uiState.update { it.copy(historyRecords = list) }
            }
        }
    }

    private fun observeAudit(branchName: String, businessDate: String) {
        auditJob?.cancel()
        auditJob = viewModelScope.launch {
            repository.observeAuditForDate(storageBranchKey(branchName), businessDate).collect { entries ->
                _uiState.update { it.copy(selectedDateAudit = entries) }
            }
        }
    }

    /**
     * Loads the employee's persistent working table without EVER resetting quantities
     * when the date changes or the app reopens.
     */
    private suspend fun loadWorkingStateForDate(branchName: String, businessDate: String) {
        val working = workingStateWriteMutex.withLock {
            repository.loadWorkingState(storageBranchKey(branchName))
        }
        val existingHistory = repository.getDailyHistory(storageBranchKey(branchName), businessDate)
        _uiState.update {
            it.copy(
                branchName = branchName,
                workingDate = businessDate,
                previousEndingBalanceMinor = working.previousEndingBalanceMinor,
                currentRecordStatus = if (existingHistory != null) STATUS_FINALIZED else STATUS_DRAFT,
                currentRecordFinalizedAt = existingHistory?.savedAt,
                bundleCounts = working.bundleCounts,
                pettyCounts = working.pettyCounts,
                creditMinor = working.creditMinor,
                debitMinor = working.debitMinor,
                creditInput = EtbFormatter.formatPlainInput(working.creditMinor),
                debitInput = EtbFormatter.formatPlainInput(working.debitMinor),
                creditError = null,
                debitError = null
            )
        }
    }

    private fun schedulePersistWorkingState() {
        val state = _uiState.value
        val snapshot = WorkingStateSnapshot(
            branchName = storageBranchKey(state.branchName),
            bundleCounts = state.bundleCounts.toMap(),
            pettyCounts = state.pettyCounts.toMap(),
            previousEndingBalanceMinor = state.previousEndingBalanceMinor,
            creditMinor = state.creditMinor,
            debitMinor = state.debitMinor,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            workingStateWriteMutex.withLock {
                repository.saveWorkingState(snapshot)
            }
        }
    }

    private suspend fun persistWorkingStateNow() {
        val state = _uiState.value
        val snapshot = WorkingStateSnapshot(
            branchName = storageBranchKey(state.branchName),
            bundleCounts = state.bundleCounts.toMap(),
            pettyCounts = state.pettyCounts.toMap(),
            previousEndingBalanceMinor = state.previousEndingBalanceMinor,
            creditMinor = state.creditMinor,
            debitMinor = state.debitMinor,
            updatedAt = System.currentTimeMillis()
        )
        workingStateWriteMutex.withLock {
            repository.saveWorkingState(snapshot)
        }
    }

    fun finishOnboarding() {
        repository.markOnboardingSeen()
        _uiState.update { it.copy(currentScreen = ValteScreen.Login, authError = null) }
    }

    fun navigateTo(screen: ValteScreen) {
        _uiState.update { it.copy(currentScreen = screen, authError = null) }
        if (screen is ValteScreen.HistoryDetail) {
            observeAudit(_uiState.value.branchName, screen.businessDate)
        }
    }

    fun navigateBack() {
        val current = _uiState.value.currentScreen
        val target = when (current) {
            ValteScreen.Splash -> ValteScreen.Splash
            ValteScreen.Onboarding -> ValteScreen.Onboarding
            ValteScreen.Login -> ValteScreen.Login
            ValteScreen.Register -> ValteScreen.Login
            ValteScreen.Home -> ValteScreen.Home
            ValteScreen.CashCounting -> ValteScreen.Home
            ValteScreen.DailyCalculation -> ValteScreen.CashCounting
            ValteScreen.Reconciliation -> ValteScreen.DailyCalculation
            ValteScreen.History -> ValteScreen.Home
            is ValteScreen.HistoryDetail -> ValteScreen.History
            ValteScreen.Settings -> ValteScreen.Home
            ValteScreen.DeveloperSupport -> ValteScreen.Settings
        }
        _uiState.update { it.copy(currentScreen = target, authError = null) }
    }

    fun login(username: String, password: String) {
        if (_uiState.value.isBusy || _uiState.value.isGoogleBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null, googleAuthError = null) }
            val result = authService.signInWithEmail(username, password)
            result.onSuccess { session ->
                inMemoryAuthSession = session
                val user = session.user
                session.firebaseUid?.let { uid ->
                    runCatching { withTimeoutOrNull(5_000L) { cloudSyncService?.sync(uid, storageBranchKey(user.branchName), repository) } }
                }
                val workingDate = repository.getActiveWorkingDate()
                observeHistory(user.branchName)
                loadWorkingStateForDate(user.branchName, workingDate)
                _uiState.update {
                    it.copy(
                        user = user,
                        isBusy = false,
                        authError = null,
                        googleAuthError = null,
                        currentScreen = ValteScreen.Home
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        authError = err.message ?: "Unable to sign in.",
                        loginFailureCount = it.loginFailureCount + 1
                    )
                }
            }
        }
    }

    fun signInWithGoogle() {
        if (_uiState.value.isBusy || _uiState.value.isGoogleBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(isGoogleBusy = true, authError = null, googleAuthError = null) }
            val result = authService.signInWithGoogle()
            result.onSuccess { session ->
                inMemoryAuthSession = session
                val user = session.user
                session.firebaseUid?.let { uid ->
                    runCatching { withTimeoutOrNull(5_000L) { cloudSyncService?.sync(uid, storageBranchKey(user.branchName), repository) } }
                }
                val workingDate = repository.getActiveWorkingDate()
                observeHistory(user.branchName)
                loadWorkingStateForDate(user.branchName, workingDate)
                _uiState.update {
                    it.copy(
                        user = user,
                        isGoogleBusy = false,
                        authError = null,
                        googleAuthError = null,
                        currentScreen = ValteScreen.Home
                    )
                }
            }.onFailure { err ->
                val message = when (err) {
                    is AuthFailure.NoNetwork -> err.message
                    is AuthFailure.Cancelled -> err.message
                    else -> err.message ?: AuthFailure.Cancelled.message
                }
                _uiState.update {
                    it.copy(
                        isGoogleBusy = false,
                        googleAuthError = message
                    )
                }
            }
        }
    }

    fun register(fullName: String, username: String, password: String, confirmPassword: String) {
        if (password != confirmPassword) {
            _uiState.update { it.copy(authError = "Passwords do not match.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, authError = null) }
            val result = authService.registerWithEmail(fullName, username, password)
            result.onSuccess { session ->
                inMemoryAuthSession = session
                val user = session.user
                session.firebaseUid?.let { uid ->
                    runCatching { cloudSyncService?.sync(uid, user.branchName, repository) }
                }
                val workingDate = repository.getActiveWorkingDate()
                observeHistory(user.branchName)
                loadWorkingStateForDate(user.branchName, workingDate)
                _uiState.update {
                    it.copy(
                        user = user,
                        isBusy = false,
                        authError = null,
                        currentScreen = ValteScreen.Home
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBusy = false,
                        authError = err.message ?: "Unable to create account."
                    )
                }
            }
        }
    }

    fun signOut() {
        authService.signOut()
        inMemoryAuthSession = null
        repository.setActiveUsername(null)
        _uiState.update {
            it.copy(
                user = null,
                authError = null,
                googleAuthError = null,
                currentScreen = ValteScreen.Login
            )
        }
    }

    fun startCalculation() {
        viewModelScope.launch {
            loadWorkingStateForDate(_uiState.value.branchName, _uiState.value.workingDate)
            _uiState.update { it.copy(currentScreen = ValteScreen.CashCounting) }
        }
    }

    fun updateBundleCount(denominationMinor: Long, rawValue: String) {
        val cleaned = rawValue.filter { it.isDigit() }.trimStart('0').take(6)
        val count = if (cleaned.isEmpty()) 0L else cleaned.toLongOrNull() ?: return
        _uiState.update { state ->
            val updated = state.bundleCounts.toMutableMap()
            updated[denominationMinor] = count
            state.copy(bundleCounts = updated)
        }
        schedulePersistWorkingState()
    }

    fun stepBundleCount(denominationMinor: Long, delta: Long) {
        _uiState.update { state ->
            val current = state.bundleCounts[denominationMinor] ?: 0L
            val updated = state.bundleCounts.toMutableMap()
            updated[denominationMinor] = (current + delta).coerceIn(0L, 999_999L)
            state.copy(bundleCounts = updated)
        }
        schedulePersistWorkingState()
    }

    fun updatePettyCount(denominationMinor: Long, rawValue: String) {
        val cleaned = rawValue.filter { it.isDigit() }.trimStart('0').take(7)
        val count = if (cleaned.isEmpty()) 0L else cleaned.toLongOrNull() ?: return
        _uiState.update { state ->
            val updated = state.pettyCounts.toMutableMap()
            updated[denominationMinor] = count
            state.copy(pettyCounts = updated)
        }
        schedulePersistWorkingState()
    }

    fun stepPettyCount(denominationMinor: Long, delta: Long) {
        _uiState.update { state ->
            val current = state.pettyCounts[denominationMinor] ?: 0L
            val updated = state.pettyCounts.toMutableMap()
            updated[denominationMinor] = (current + delta).coerceIn(0L, 9_999_999L)
            state.copy(pettyCounts = updated)
        }
        schedulePersistWorkingState()
    }

    /**
     * Explicit user-confirmed clear ONLY.
     * Clears working counts in memory and persists the cleared state to working_state.
     * NEVER touches daily history.
     */
    fun clearCounts() {
        _uiState.update {
            it.copy(
                bundleCounts = CashCalculator.emptyCounts(BUNDLE_DENOMINATIONS),
                pettyCounts = CashCalculator.emptyCounts(PETTY_DENOMINATIONS),
                feedbackMessage = "Working counts cleared to zero. History unchanged."
            )
        }
        schedulePersistWorkingState()
    }

    fun loadSampleTestData() {
        _uiState.update {
            it.copy(
                previousEndingBalanceMinor = 1_250_000_00L,
                bundleCounts = CashCalculator.sampleBundleCounts(),
                pettyCounts = CashCalculator.samplePettyCounts(),
                creditMinor = 250_000_00L,
                debitMinor = 500_000_00L,
                creditInput = "250000",
                debitInput = "500000",
                creditError = null,
                debitError = null,
                feedbackMessage = "Sample test values loaded."
            )
        }
        schedulePersistWorkingState()
    }

    fun updatePreviousEndingBalance(raw: String) {
        val sanitized = raw.filter { it.isDigit() || it == '.' || it == ',' }
        val parsed = EtbFormatter.parseToMinor(sanitized) ?: return
        _uiState.update {
            it.copy(previousEndingBalanceMinor = parsed)
        }
        schedulePersistWorkingState()
    }

    fun updateCreditInput(raw: String) {
        val sanitized = raw.filter { it.isDigit() || it == '.' || it == ',' }
        val parsed = EtbFormatter.parseToMinor(sanitized)
        _uiState.update {
            it.copy(
                creditInput = sanitized,
                creditMinor = parsed ?: it.creditMinor,
                creditError = if (parsed == null) "Enter a valid non-negative amount." else null
            )
        }
        schedulePersistWorkingState()
    }

    fun updateDebitInput(raw: String) {
        val sanitized = raw.filter { it.isDigit() || it == '.' || it == ',' }
        val parsed = EtbFormatter.parseToMinor(sanitized)
        _uiState.update {
            it.copy(
                debitInput = sanitized,
                debitMinor = parsed ?: it.debitMinor,
                debitError = if (parsed == null) "Enter a valid non-negative amount." else null
            )
        }
        schedulePersistWorkingState()
    }

    fun saveAndGoToCalculation() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            persistWorkingStateNow()
            val syncMessage = syncCloudIfSignedIn()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    currentScreen = ValteScreen.DailyCalculation,
                    feedbackMessage = syncMessage
                )
            }
        }
    }

    fun proceedToReconciliation() {
        val state = _uiState.value
        val crParsed = EtbFormatter.parseToMinor(state.creditInput)
        val drParsed = EtbFormatter.parseToMinor(state.debitInput)
        if (crParsed == null || drParsed == null) {
            _uiState.update {
                it.copy(
                    creditError = if (crParsed == null) "Enter a valid non-negative amount." else null,
                    debitError = if (drParsed == null) "Enter a valid non-negative amount." else null
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, creditMinor = crParsed, debitMinor = drParsed) }
            persistWorkingStateNow()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    currentScreen = ValteScreen.Reconciliation
                )
            }
        }
    }

    fun saveDraftFromReconciliation() {
        viewModelScope.launch {
            val state = _uiState.value
            _uiState.update { it.copy(isBusy = true) }
            persistWorkingStateNow()
            val saved = repository.saveDailyHistory(
                branchName = storageBranchKey(state.branchName),
                businessDate = state.workingDate,
                finalBalanceMinor = state.calculatedBalanceMinor
            )
            syncCloudIfSignedIn()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    currentRecordStatus = STATUS_FINALIZED,
                    currentRecordFinalizedAt = saved.savedAt,
                    feedbackMessage = "Saved ${EtbFormatter.format(saved.finalBalanceMinor)} to history for ${
                        DateUtils.formatDisplayDate(saved.businessDate)
                    }. Working counts kept."
                )
            }
        }
    }

    fun finalizeCurrentRecord() {
        val state = _uiState.value
        if (!state.isBalanced) {
            _uiState.update {
                it.copy(
                    feedbackMessage = "Finalization requires a zero difference. Save to history instead."
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true) }
            persistWorkingStateNow()
            val saved = repository.saveDailyHistory(
                branchName = storageBranchKey(state.branchName),
                businessDate = state.workingDate,
                finalBalanceMinor = state.calculatedBalanceMinor
            )
            syncCloudIfSignedIn()
            _uiState.update {
                it.copy(
                    isBusy = false,
                    currentRecordStatus = STATUS_FINALIZED,
                    currentRecordFinalizedAt = saved.savedAt,
                    feedbackMessage = "Finalized ${DateUtils.formatDisplayDate(saved.businessDate)}. Working counts kept."
                )
            }
        }
    }

    fun deleteHistoryEntry(businessDate: String) {
        viewModelScope.launch {
            val branch = _uiState.value.branchName
            repository.deleteDailyHistory(storageBranchKey(branch), businessDate)
            inMemoryAuthSession?.firebaseUid?.let { uid ->
                runCatching { cloudSyncService?.deleteHistory(uid, storageBranchKey(branch), businessDate) }
            }
            _uiState.update { state ->
                val isCurrentDate = state.workingDate == businessDate
                state.copy(
                    currentRecordStatus = if (isCurrentDate) STATUS_DRAFT else state.currentRecordStatus,
                    currentRecordFinalizedAt = if (isCurrentDate) null else state.currentRecordFinalizedAt,
                    feedbackMessage = "Deleted history for ${DateUtils.formatDisplayDate(businessDate)}. Working counts unchanged."
                )
            }
        }
    }

    fun finishToHome() {
        _uiState.update { it.copy(currentScreen = ValteScreen.Home) }
    }

    fun openRecordForEditing(businessDate: String) {
        viewModelScope.launch {
            repository.setActiveWorkingDate(businessDate)
            loadWorkingStateForDate(_uiState.value.branchName, businessDate)
            _uiState.update { it.copy(currentScreen = ValteScreen.CashCounting) }
        }
    }

    /**
     * Advances to the next Ethiopian calendar working date while ALWAYS retaining
     * the employee's working cash-counting table as the starting point.
     */
    fun startNextWorkingDay() {
        viewModelScope.launch {
            val state = _uiState.value
            val branch = state.branchName
            val nextDate = DateUtils.nextCalendarDayIso(state.workingDate)
            val savedForCurrent = repository.getDailyHistory(storageBranchKey(branch), state.workingDate)
            val nextPreviousBalance = savedForCurrent?.finalBalanceMinor ?: state.previousEndingBalanceMinor

            repository.setActiveWorkingDate(nextDate)
            // Preserve bundleCounts, pettyCounts, creditMinor, and debitMinor intact.
            val updatedWorking = WorkingStateSnapshot(
                branchName = storageBranchKey(branch),
                bundleCounts = state.bundleCounts.toMap(),
                pettyCounts = state.pettyCounts.toMap(),
                previousEndingBalanceMinor = nextPreviousBalance,
                creditMinor = state.creditMinor,
                debitMinor = state.debitMinor,
                updatedAt = System.currentTimeMillis()
            )
            workingStateWriteMutex.withLock {
                repository.saveWorkingState(updatedWorking)
            }

            val nextDateHistory = repository.getDailyHistory(storageBranchKey(branch), nextDate)
            _uiState.update {
                it.copy(
                    workingDate = nextDate,
                    previousEndingBalanceMinor = nextPreviousBalance,
                    currentRecordStatus = if (nextDateHistory != null) STATUS_FINALIZED else STATUS_DRAFT,
                    currentRecordFinalizedAt = nextDateHistory?.savedAt,
                    currentScreen = ValteScreen.Home,
                    feedbackMessage = "Moved to ${DateUtils.formatDisplayDate(nextDate)}. Previous quantities retained."
                )
            }
        }
    }

    private suspend fun syncCloudIfSignedIn(): String? {
        val uid = inMemoryAuthSession?.firebaseUid ?: return null
        return try {
            val completed = withTimeoutOrNull(5_000L) {
                cloudSyncService?.sync(uid, storageBranchKey(_uiState.value.branchName), repository)
                true
            } ?: false
            if (completed) "Cloud backup complete."
            else "Saved on this phone. Cloud sync will continue when internet is available."
        } catch (_: Exception) {
            "Saved on this phone. Cloud backup will retry when internet is available."
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    fun clearAuthError() {
        _uiState.update { it.copy(authError = null) }
    }

    fun clearGoogleAuthError() {
        _uiState.update { it.copy(googleAuthError = null) }
    }
}

class ValteViewModelFactory(
    private val repository: ValteRepository,
    private val authService: AuthService = DefaultAuthService(repository),
    private val cloudSyncService: CloudSyncService? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ValteViewModel::class.java)) {
            return ValteViewModel(repository, authService, cloudSyncService) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
