package com.tombytee.fetchup.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        DownloadEntity::class,
        RecentRepoEntity::class,
        ReleaseHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class FetchUpDatabase : RoomDatabase() {
    abstract fun downloadDao(): DownloadDao
    abstract fun recentRepoDao(): RecentRepoDao
    abstract fun releaseHistoryDao(): ReleaseHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: FetchUpDatabase? = null

        fun getInstance(context: Context): FetchUpDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    FetchUpDatabase::class.java,
                    "fetchup.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
        }
    }
}
