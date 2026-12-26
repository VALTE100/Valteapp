package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        UserAccountEntity::class,
        DailyCashRecordEntity::class,
        AuditTrailEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ValteDatabase : RoomDatabase() {
    abstract fun userAccountDao(): UserAccountDao
    abstract fun dailyCashRecordDao(): DailyCashRecordDao
    abstract fun auditTrailDao(): AuditTrailDao

    companion object {
        @Volatile
        private var INSTANCE: ValteDatabase? = null

        fun getInstance(context: Context): ValteDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    ValteDatabase::class.java,
                    "valte_local.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
