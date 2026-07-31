package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        Dues::class,
        Proposal::class,
        UserVote::class,
        SystemSetting::class,
        KumbaraTransaction::class,
        SharedItem::class,
        GoldDay::class,
        GoldDayMember::class,
        Expense::class,
        RegisteredSite::class,
        RegisteredResident::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun duesDao(): DuesDao
    abstract fun proposalDao(): ProposalDao
    abstract fun userVoteDao(): UserVoteDao
    abstract fun systemSettingDao(): SystemSettingDao
    abstract fun kumbaraDao(): KumbaraDao
    abstract fun sharedItemDao(): SharedItemDao
    abstract fun goldDayDao(): GoldDayDao
    abstract fun goldDayMemberDao(): GoldDayMemberDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun registeredSiteDao(): RegisteredSiteDao
    abstract fun registeredResidentDao(): RegisteredResidentDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "apartment_management_db"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
