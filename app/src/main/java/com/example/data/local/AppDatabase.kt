package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TransactionEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                // Ensure legacy pre-populated/mock databases are purged so the user gets
                // a completely clean, zero-entry database upon installing this updated version.
                val appContext = context.applicationContext
                val prefs = appContext.getSharedPreferences("expense_tracker_clean_meta", Context.MODE_PRIVATE)
                val isPurged = prefs.getBoolean("clean_fresh_start_v5", false)
                if (!isPurged) {
                    try {
                        appContext.deleteDatabase("expense_tracker.db")
                        appContext.deleteDatabase("upi_expenses_clean.db")
                        appContext.deleteDatabase("production_expenses.db")
                        appContext.deleteDatabase("clean_expense_records.db")
                    } catch (_: Exception) {}
                    prefs.edit().putBoolean("clean_fresh_start_v5", true).apply()
                }

                val instance = Room.databaseBuilder(
                    appContext,
                    AppDatabase::class.java,
                    "upi_expenses_live.db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
