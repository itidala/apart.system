package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [Dues::class, Proposal::class, UserVote::class],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun duesDao(): DuesDao
    abstract fun proposalDao(): ProposalDao
    abstract fun userVoteDao(): UserVoteDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "apartment_management_db"
                ).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
