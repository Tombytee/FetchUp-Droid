package com.tombytee.fetchup.domain.model

import kotlinx.serialization.Serializable

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class CpuArch(val label: String, val shortLabel: String) {
    ARM64("ARM64 (arm64-v8a)", "ARM64"),
    ARM("ARM (armeabi-v7a)", "ARM32"),
    X86_64("x86_64", "x86_64"),
    X86("x86 (32-bit)", "x86"),
    UNIVERSAL("Universal", "Universal"),
    NOT_APPLICABLE("N/A", "N/A")
}

enum class AssetFileType(val label: String) {
    APK("APK"),
    APKS("Split APK"),
    AAB("App Bundle"),
    CHECKSUM("Checksum"),
    ARCHIVE("Archive"),
    WINDOWS("Windows"),
    MACOS("macOS"),
    LINUX("Linux"),
    OTHER("File")
}

enum class CompatibilityRank(val score: Int, val label: String) {
    BEST_MATCH(100, "Best Match"),
    UNIVERSAL(85, "Compatible"),
    SECONDARY_MATCH(70, "Compatible (32-bit)"),
    INCOMPATIBLE_ABI(30, "Different ABI"),
    OTHER_ANDROID(20, "Android Package"),
    CHECKSUM(10, "Checksum"),
    OTHER(5, "Other File")
}

@Serializable
data class ReleaseAsset(
    val id: Long,
    val name: String,
    val downloadUrl: String,
    val sizeBytes: Long,
    val contentType: String,
    val downloadCount: Long = 0L,
    val apiDigestSha256: String? = null
)

data class ClassifiedAsset(
    val asset: ReleaseAsset,
    val fileType: AssetFileType,
    val architecture: CpuArch,
    val compatibilityRank: CompatibilityRank,
    val isDebugBuild: Boolean,
    val isCompatibleApk: Boolean,
    val sortScore: Int,
    val associatedChecksumUrl: String? = null,
    val expectedSha256: String? = null
)

data class GitHubRelease(
    val id: Long,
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
    val isDraft: Boolean,
    val assets: List<ReleaseAsset>
)

data class ClassifiedRelease(
    val release: GitHubRelease,
    val assets: List<ClassifiedAsset>
) {
    val recommendedApk: ClassifiedAsset?
        get() = assets.firstOrNull { it.isCompatibleApk && !it.isDebugBuild }
            ?: assets.firstOrNull { it.isCompatibleApk }

    val apkCount: Int
        get() = assets.count { it.fileType == AssetFileType.APK }
}

enum class DownloadStatus {
    QUEUED,
    DOWNLOADING,
    PAUSED,
    VERIFYING,
    COMPLETED,
    FAILED,
    CANCELLED
}

enum class ChecksumStatus {
    NOT_CHECKED,
    PENDING,
    VERIFIED,
    MISMATCH,
    UNAVAILABLE
}

data class DownloadItem(
    val id: String,
    val repoFullName: String,
    val releaseTag: String,
    val fileName: String,
    val downloadUrl: String,
    val localPath: String,
    val tempPath: String,
    val fileType: AssetFileType,
    val architecture: CpuArch,
    val totalBytes: Long,
    val downloadedBytes: Long,
    val speedBytesPerSec: Long,
    val status: DownloadStatus,
    val checksumStatus: ChecksumStatus,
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
    val progressFraction: Float
        get() = if (totalBytes > 0L) {
            (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
        } else 0f

    val progressPercent: Int
        get() = (progressFraction * 100f).toInt().coerceIn(0, 100)

    val etaSeconds: Long?
        get() = if (status == DownloadStatus.DOWNLOADING && speedBytesPerSec > 0L && totalBytes > downloadedBytes) {
            (totalBytes - downloadedBytes) / speedBytesPerSec
        } else null
}

data class DeviceInfo(
    val model: String,
    val manufacturer: String,
    val androidVersion: String,
    val sdkInt: Int,
    val supportedAbis: List<String>
) {
    val primaryAbi: String
        get() = supportedAbis.firstOrNull() ?: "unknown"
}

data class StorageInfo(
    val downloadedFilesBytes: Long,
    val partialFilesBytes: Long,
    val downloadedFileCount: Int,
    val deviceFreeBytes: Long,
    val deviceTotalBytes: Long,
    val downloadsDirPath: String
)

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoCheckUpdates: Boolean = true,
    val wifiOnlyDownloads: Boolean = false,
    val maxConcurrentDownloads: Int = 3,
    val includePrereleases: Boolean = false,
    val autoOpenInstaller: Boolean = false,
    val lastUpdateCheckMillis: Long = 0L,
    val dismissedUpdateTag: String? = null
)

sealed interface UpdateCheckState {
    data object Idle : UpdateCheckState
    data object Checking : UpdateCheckState
    data class UpToDate(val currentVersion: String, val checkedAt: Long) : UpdateCheckState
    data class UpdateAvailable(
        val currentVersion: String,
        val release: GitHubRelease,
        val apkAsset: ClassifiedAsset,
        val checksumAssetUrl: String?,
        val expectedSha256: String?
    ) : UpdateCheckState
    data class Error(val message: String) : UpdateCheckState
}

data class ParsedRepo(
    val owner: String,
    val name: String,
    val requestedTag: String? = null
) {
    val fullName: String get() = "$owner/$name"
}
