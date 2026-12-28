package com.tombytee.fetchup.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.CpuArch
import com.tombytee.fetchup.domain.model.DownloadItem
import com.tombytee.fetchup.domain.model.DownloadStatus

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val repoFullName: String,
    val releaseTag: String,
    val fileName: String,
    val downloadUrl: String,
    val localPath: String,
    val tempPath: String,
    val fileType: String,
    val architecture: String,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val speedBytesPerSec: Long,
    val status: String,
    val checksumStatus: String,
    val expectedSha256: String?,
    val actualSha256: String?,
    val checksumAssetUrl: String?,
    val errorMessage: String?,
    val isSelfUpdate: Boolean,
    val supportsResume: Boolean,
    val eTag: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val completedAt: Long?
) {
    fun toDomain(): DownloadItem = DownloadItem(
        id = id,
        repoFullName = repoFullName,
        releaseTag = releaseTag,
        fileName = fileName,
        downloadUrl = downloadUrl,
        localPath = localPath,
        tempPath = tempPath,
        fileType = runCatching { AssetFileType.valueOf(fileType) }.getOrDefault(AssetFileType.OTHER),
        architecture = runCatching { CpuArch.valueOf(architecture) }.getOrDefault(CpuArch.NOT_APPLICABLE),
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        speedBytesPerSec = speedBytesPerSec,
        status = runCatching { DownloadStatus.valueOf(status) }.getOrDefault(DownloadStatus.FAILED),
        checksumStatus = runCatching { ChecksumStatus.valueOf(checksumStatus) }.getOrDefault(ChecksumStatus.NOT_CHECKED),
        expectedSha256 = expectedSha256,
        actualSha256 = actualSha256,
        checksumAssetUrl = checksumAssetUrl,
        errorMessage = errorMessage,
        isSelfUpdate = isSelfUpdate,
        supportsResume = supportsResume,
        eTag = eTag,
        createdAt = createdAt,
        updatedAt = updatedAt,
        completedAt = completedAt
    )

    companion object {
        fun fromDomain(item: DownloadItem): DownloadEntity = DownloadEntity(
            id = item.id,
            repoFullName = item.repoFullName,
            releaseTag = item.releaseTag,
            fileName = item.fileName,
            downloadUrl = item.downloadUrl,
            localPath = item.localPath,
            tempPath = item.tempPath,
            fileType = item.fileType.name,
            architecture = item.architecture.name,
            totalBytes = item.totalBytes,
            downloadedBytes = item.downloadedBytes,
            speedBytesPerSec = item.speedBytesPerSec,
            status = item.status.name,
            checksumStatus = item.checksumStatus.name,
            expectedSha256 = item.expectedSha256,
            actualSha256 = item.actualSha256,
            checksumAssetUrl = item.checksumAssetUrl,
            errorMessage = item.errorMessage,
            isSelfUpdate = item.isSelfUpdate,
            supportsResume = item.supportsResume,
            eTag = item.eTag,
            createdAt = item.createdAt,
            updatedAt = item.updatedAt,
            completedAt = item.completedAt
        )
    }
}

@Entity(tableName = "recent_repos")
data class RecentRepoEntity(
    @PrimaryKey val fullName: String,
    val owner: String,
    val name: String,
    val description: String?,
    val avatarUrl: String?,
    val latestTag: String?,
    val lastFetchedAt: Long,
    val isPinned: Boolean = false
)

@Entity(tableName = "release_history")
data class ReleaseHistoryEntity(
    @PrimaryKey val historyKey: String,
    val releaseId: Long,
    val repoFullName: String,
    val owner: String,
    val repoName: String,
    val avatarUrl: String?,
    val tagName: String,
    val name: String,
    val body: String,
    val publishedAt: String?,
    val htmlUrl: String,
    val isPrerelease: Boolean,
    val assetsJson: String,
    val assetCount: Int,
    val fetchedAt: Long
)
