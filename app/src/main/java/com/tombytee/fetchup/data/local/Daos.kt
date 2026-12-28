package com.tombytee.fetchup.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadDao {
    @Query("SELECT * FROM downloads ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<DownloadEntity>>

    @Query("SELECT * FROM downloads WHERE status IN ('QUEUED', 'DOWNLOADING', 'VERIFYING') ORDER BY createdAt ASC")
    suspend fun getInFlight(): List<DownloadEntity>

    @Query("SELECT * FROM downloads WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadEntity?

    @Query("SELECT * FROM downloads WHERE downloadUrl = :url ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatestByUrl(url: String): DownloadEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadEntity)

    @Query("DELETE FROM downloads WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM downloads WHERE status IN ('COMPLETED', 'FAILED', 'CANCELLED')")
    suspend fun clearFinished()

    @Query("SELECT COUNT(*) FROM downloads WHERE status IN ('QUEUED', 'DOWNLOADING', 'VERIFYING')")
    fun observeActiveCount(): Flow<Int>
}

@Dao
interface RecentRepoDao {
    @Query("SELECT * FROM recent_repos ORDER BY isPinned DESC, lastFetchedAt DESC LIMIT 20")
    fun observeRecent(): Flow<List<RecentRepoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentRepoEntity)

    @Query("SELECT * FROM recent_repos WHERE fullName = :fullName LIMIT 1")
    suspend fun getByFullName(fullName: String): RecentRepoEntity?

    @Query("UPDATE recent_repos SET isPinned = :pinned WHERE fullName = :fullName")
    suspend fun setPinned(fullName: String, pinned: Boolean)

    @Query("DELETE FROM recent_repos WHERE fullName = :fullName")
    suspend fun delete(fullName: String)

    @Query("DELETE FROM recent_repos WHERE isPinned = 0")
    suspend fun clearUnpinned()
}

@Dao
interface ReleaseHistoryDao {
    @Query("SELECT * FROM release_history ORDER BY fetchedAt DESC LIMIT 30")
    fun observeHistory(): Flow<List<ReleaseHistoryEntity>>

    @Query("SELECT * FROM release_history WHERE historyKey = :key LIMIT 1")
    suspend fun getByKey(key: String): ReleaseHistoryEntity?

    @Query("SELECT * FROM release_history WHERE repoFullName = :repoFullName ORDER BY fetchedAt DESC")
    suspend fun getForRepo(repoFullName: String): List<ReleaseHistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReleaseHistoryEntity)

    @Query("DELETE FROM release_history WHERE historyKey = :key")
    suspend fun deleteByKey(key: String)

    @Query("DELETE FROM release_history")
    suspend fun clearAll()
}
