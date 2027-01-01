package com.tombytee.fetchup.download

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import com.tombytee.fetchup.data.api.GitHubClient
import com.tombytee.fetchup.data.local.DownloadDao
import com.tombytee.fetchup.data.local.DownloadEntity
import com.tombytee.fetchup.data.local.PreferencesManager
import com.tombytee.fetchup.domain.ChecksumVerifier
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.AppPreferences
import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.ClassifiedAsset
import com.tombytee.fetchup.domain.model.DownloadItem
import com.tombytee.fetchup.domain.model.DownloadStatus
import com.tombytee.fetchup.domain.model.StorageInfo
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class DownloadEngine(
    private val context: Context,
    private val downloadDao: DownloadDao,
    private val gitHubClient: GitHubClient,
    private val preferencesManager: PreferencesManager,
    private val notificationHelper: NotificationHelper
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val okHttpClient: OkHttpClient = gitHubClient.httpClient
    private val activeJobs = ConcurrentHashMap<String, Job>()
    private val activeCalls = ConcurrentHashMap<String, Call>()
    private val cancelReasons = ConcurrentHashMap<String, CancelReason>()
    private val stateMutex = Mutex()

    private enum class CancelReason { PAUSE, CANCEL }

    val downloadsFlow: Flow<List<DownloadItem>> = downloadDao.observeAll().map { list ->
        list.map { it.toDomain() }
    }

    val activeCountFlow: Flow<Int> = downloadDao.observeActiveCount()

    init {
        scope.launch { reconcileStaleDownloads() }
    }

    private suspend fun reconcileStaleDownloads() {
        val inFlight = downloadDao.getInFlight()
        for (entity in inFlight) {
            val tempFile = File(entity.tempPath)
            val newStatus = if (tempFile.exists() && tempFile.length() > 0L && entity.supportsResume) {
                DownloadStatus.PAUSED
            } else {
                DownloadStatus.FAILED
            }
            val updated = entity.copy(
                status = newStatus.name,
                downloadedBytes = if (tempFile.exists()) tempFile.length() else entity.downloadedBytes,
                speedBytesPerSec = 0L,
                errorMessage = if (newStatus == DownloadStatus.FAILED) "Interrupted before completion. Tap Retry." else null,
                updatedAt = System.currentTimeMillis()
            )
            downloadDao.upsert(updated)
        }
    }

    fun getDownloadsDirectory(): File {
        val base = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
            ?: File(context.filesDir, "downloads")
        if (!base.exists()) base.mkdirs()
        return base
    }

    fun getStorageInfo(): StorageInfo {
        val dir = getDownloadsDirectory()
        val files = dir.listFiles().orEmpty()
        var downloadedBytes = 0L
        var partialBytes = 0L
        var count = 0
        for (file in files) {
            if (!file.isFile) continue
            if (file.name.endsWith(".part")) {
                partialBytes += file.length()
            } else {
                downloadedBytes += file.length()
                count++
            }
        }
        val statFs = runCatching { StatFs(dir.absolutePath) }.getOrNull()
        val freeBytes = statFs?.availableBytes ?: 0L
        val totalBytes = statFs?.totalBytes ?: 0L

        return StorageInfo(
            downloadedFilesBytes = downloadedBytes,
            partialFilesBytes = partialBytes,
            downloadedFileCount = count,
            deviceFreeBytes = freeBytes,
            deviceTotalBytes = totalBytes,
            downloadsDirPath = dir.absolutePath
        )
    }

    fun clearPartialFiles(): Long {
        val dir = getDownloadsDirectory()
        var reclaimed = 0L
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name.endsWith(".part")) {
                val len = file.length()
                if (file.delete()) reclaimed += len
            }
        }
        return reclaimed
    }

    suspend fun enqueueDownload(
        repoFullName: String,
        releaseTag: String,
        classifiedAsset: ClassifiedAsset,
        isSelfUpdate: Boolean = false
    ): String {
        val existing = downloadDao.getLatestByUrl(classifiedAsset.asset.downloadUrl)?.toDomain()
        if (existing != null) {
            when (existing.status) {
                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.VERIFYING -> return existing.id
                DownloadStatus.PAUSED -> {
                    resume(existing.id)
                    return existing.id
                }
                else -> Unit
            }
        }

        val dir = getDownloadsDirectory()
        val baseSafeName = FormattingUtils.sanitizeFileName(classifiedAsset.asset.name)
        val candidateFile = File(dir, baseSafeName)
        val safeName = if (candidateFile.exists() && !isSelfUpdate) {
            FormattingUtils.resolveCollisionSafeName(
                baseFileName = baseSafeName,
                repoFullName = repoFullName,
                releaseTag = releaseTag
            )
        } else {
            baseSafeName
        }
        val finalFile = File(dir, safeName)
        val tempFile = File(dir, "$safeName.part")

        if (tempFile.exists() && !isSelfUpdate) {
            tempFile.delete()
        }

        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val hasChecksumInfo = !classifiedAsset.expectedSha256.isNullOrBlank() ||
            !classifiedAsset.associatedChecksumUrl.isNullOrBlank()

        val item = DownloadItem(
            id = id,
            repoFullName = repoFullName,
            releaseTag = releaseTag,
            fileName = classifiedAsset.asset.name,
            downloadUrl = classifiedAsset.asset.downloadUrl,
            localPath = finalFile.absolutePath,
            tempPath = tempFile.absolutePath,
            fileType = classifiedAsset.fileType,
            architecture = classifiedAsset.architecture,
            totalBytes = classifiedAsset.asset.sizeBytes,
            downloadedBytes = 0L,
            speedBytesPerSec = 0L,
            status = DownloadStatus.QUEUED,
            checksumStatus = if (hasChecksumInfo || isSelfUpdate) ChecksumStatus.PENDING else ChecksumStatus.NOT_CHECKED,
            expectedSha256 = ChecksumVerifier.normalizeHash(classifiedAsset.expectedSha256),
            actualSha256 = null,
            checksumAssetUrl = classifiedAsset.associatedChecksumUrl,
            errorMessage = null,
            isSelfUpdate = isSelfUpdate,
            supportsResume = true,
            eTag = null,
            createdAt = now,
            updatedAt = now,
            completedAt = null
        )

        downloadDao.upsert(DownloadEntity.fromDomain(item))
        ensureServiceRunning()
        scope.launch { pumpQueue() }
        return id
    }

    suspend fun pause(downloadId: String) {
        val current = downloadDao.getById(downloadId)?.toDomain() ?: return
        if (current.status == DownloadStatus.PAUSED || current.status == DownloadStatus.COMPLETED) return

        if (current.status == DownloadStatus.QUEUED) {
            downloadDao.upsert(
                DownloadEntity.fromDomain(
                    current.copy(
                        status = DownloadStatus.PAUSED,
                        speedBytesPerSec = 0L,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            )
            pumpQueue()
            return
        }

        cancelReasons[downloadId] = CancelReason.PAUSE
        activeCalls[downloadId]?.cancel()
        activeJobs[downloadId]?.cancel()
        downloadDao.upsert(
            DownloadEntity.fromDomain(
                current.copy(
                    status = DownloadStatus.PAUSED,
                    speedBytesPerSec = 0L,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
        pumpQueue()
    }

    suspend fun pauseAll() {
        val inFlight = downloadDao.getInFlight()
        for (entity in inFlight) {
            pause(entity.id)
        }
    }

    suspend fun resume(downloadId: String) {
        val current = downloadDao.getById(downloadId)?.toDomain() ?: return
        if (current.status != DownloadStatus.PAUSED && current.status != DownloadStatus.FAILED && current.status != DownloadStatus.CANCELLED) {
            return
        }
        val resetCorrupted = current.checksumStatus == ChecksumStatus.MISMATCH
        if (resetCorrupted) {
            runCatching { File(current.tempPath).delete() }
            runCatching { File(current.localPath).delete() }
        }
        val tempFile = File(current.tempPath)
        val resumeOffset = if (!resetCorrupted && tempFile.exists() && current.supportsResume) tempFile.length() else 0L

        downloadDao.upsert(
            DownloadEntity.fromDomain(
                current.copy(
                    status = DownloadStatus.QUEUED,
                    downloadedBytes = resumeOffset,
                    speedBytesPerSec = 0L,
                    errorMessage = null,
                    checksumStatus = if (resetCorrupted || !current.expectedSha256.isNullOrBlank() || !current.checksumAssetUrl.isNullOrBlank() || current.isSelfUpdate) {
                        ChecksumStatus.PENDING
                    } else {
                        current.checksumStatus
                    },
                    actualSha256 = if (resetCorrupted) null else current.actualSha256,
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
        ensureServiceRunning()
        scope.launch { pumpQueue() }
    }

    suspend fun resumeAll() {
        val all = downloadDao.observeAll().first()
        all.filter { it.status == DownloadStatus.PAUSED.name }.forEach { resume(it.id) }
    }

    suspend fun retry(downloadId: String) = resume(downloadId)

    suspend fun cancel(downloadId: String) {
        val current = downloadDao.getById(downloadId)?.toDomain() ?: return
        cancelReasons[downloadId] = CancelReason.CANCEL
        activeCalls[downloadId]?.cancel()
        activeJobs[downloadId]?.cancel()
        runCatching { File(current.tempPath).delete() }
        downloadDao.upsert(
            DownloadEntity.fromDomain(
                current.copy(
                    status = DownloadStatus.CANCELLED,
                    speedBytesPerSec = 0L,
                    errorMessage = "Cancelled",
                    updatedAt = System.currentTimeMillis()
                )
            )
        )
        pumpQueue()
    }

    suspend fun deleteRecordAndFile(downloadId: String) {
        val current = downloadDao.getById(downloadId)?.toDomain() ?: return
        if (activeJobs.containsKey(downloadId)) {
            cancel(downloadId)
        }
        runCatching { File(current.tempPath).delete() }
        runCatching { File(current.localPath).delete() }
        downloadDao.deleteById(downloadId)
    }

    suspend fun clearFinishedHistory() {
        downloadDao.clearFinished()
    }

    private suspend fun pumpQueue() {
        stateMutex.withLock {
            val prefs = preferencesManager.preferencesFlow.first()
            val maxConcurrent = prefs.maxConcurrentDownloads.coerceIn(1, 5)
            val runningCount = activeJobs.count { it.value.isActive }
            val availableSlots = (maxConcurrent - runningCount).coerceAtLeast(0)
            if (availableSlots == 0) return@withLock

            val queued = downloadDao.getInFlight()
                .filter { it.status == DownloadStatus.QUEUED.name && !activeJobs.containsKey(it.id) }
                .take(availableSlots)

            for (entity in queued) {
                val job = scope.launch {
                    try {
                        executeDownload(entity.id, prefs)
                    } finally {
                        activeJobs.remove(entity.id)
                        activeCalls.remove(entity.id)
                        cancelReasons.remove(entity.id)
                        scope.launch { pumpQueue() }
                    }
                }
                activeJobs[entity.id] = job
            }
        }
    }

    private suspend fun executeDownload(downloadId: String, prefs: AppPreferences) {
        var item = downloadDao.getById(downloadId)?.toDomain() ?: return

        if (prefs.wifiOnlyDownloads && !isOnUnmeteredOrWifi()) {
            val paused = item.copy(
                status = DownloadStatus.FAILED,
                speedBytesPerSec = 0L,
                errorMessage = "Wi-Fi only downloads enabled. Connect to Wi-Fi or disable the setting.",
                updatedAt = System.currentTimeMillis()
            )
            downloadDao.upsert(DownloadEntity.fromDomain(paused))
            notificationHelper.showFailedNotification(paused)
            return
        }

        val tempFile = File(item.tempPath)
        val finalFile = File(item.localPath)
        tempFile.parentFile?.mkdirs()

        val existingBytes = if (tempFile.exists() && item.supportsResume) tempFile.length() else 0L

        item = item.copy(
            status = DownloadStatus.DOWNLOADING,
            downloadedBytes = existingBytes,
            speedBytesPerSec = 0L,
            errorMessage = null,
            updatedAt = System.currentTimeMillis()
        )
        downloadDao.upsert(DownloadEntity.fromDomain(item))

        val requestBuilder = Request.Builder()
            .url(item.downloadUrl)
            .header("User-Agent", GitHubClient.userAgent())
            .header("Accept", "*/*")

        if (existingBytes > 0L) {
            requestBuilder.header("Range", "bytes=$existingBytes-")
            item.eTag?.let { requestBuilder.header("If-Range", it) }
        }

        val call = okHttpClient.newCall(requestBuilder.build())
        activeCalls[downloadId] = call

        try {
            call.execute().use { response ->
                if (response.code == 416 && tempFile.exists() && item.totalBytes > 0L && tempFile.length() == item.totalBytes) {
                    // Already completely downloaded in .part
                    finalizeAndVerify(item, tempFile, finalFile, prefs)
                    return
                }

                if (!response.isSuccessful && response.code != 206) {
                    throw IOException("Server returned HTTP ${response.code} ${response.message}")
                }

                val isResumed = response.code == 206 && existingBytes > 0L
                val acceptRanges = response.header("Accept-Ranges")?.contains("bytes", ignoreCase = true) == true
                val eTag = response.header("ETag") ?: item.eTag
                val contentLength = response.body?.contentLength() ?: -1L
                val totalBytes = when {
                    isResumed -> {
                        response.header("Content-Range")
                            ?.substringAfter('/')
                            ?.toLongOrNull()
                            ?: if (contentLength > 0L) existingBytes + contentLength else item.totalBytes
                    }
                    contentLength > 0L -> contentLength
                    else -> item.totalBytes
                }

                item = item.copy(
                    totalBytes = totalBytes,
                    downloadedBytes = if (isResumed) existingBytes else 0L,
                    supportsResume = acceptRanges || response.code == 206 || eTag != null,
                    eTag = eTag,
                    updatedAt = System.currentTimeMillis()
                )
                downloadDao.upsert(DownloadEntity.fromDomain(item))

                val body = response.body ?: throw IOException("Empty response body")
                var bytesDownloaded = if (isResumed) existingBytes else 0L
                val buffer = ByteArray(64 * 1024)
                var lastPersistTime = System.currentTimeMillis()
                var windowStartTime = lastPersistTime
                var windowStartBytes = bytesDownloaded
                var smoothedSpeed = 0L

                FileOutputStream(tempFile, isResumed).use { output ->
                    body.byteStream().use { input ->
                        while (true) {
                            val read = input.read(buffer)
                            if (read == -1) break
                            if (cancelReasons.containsKey(downloadId)) {
                                throw CancellationException("User stopped download")
                            }
                            output.write(buffer, 0, read)
                            bytesDownloaded += read

                            val now = System.currentTimeMillis()
                            val elapsed = now - lastPersistTime
                            if (elapsed >= 300L) {
                                val windowElapsed = (now - windowStartTime).coerceAtLeast(1L)
                                val instantSpeed = ((bytesDownloaded - windowStartBytes) * 1000L) / windowElapsed
                                smoothedSpeed = if (smoothedSpeed == 0L) instantSpeed else {
                                    ((smoothedSpeed * 6) + (instantSpeed * 4)) / 10
                                }
                                if (windowElapsed >= 1500L) {
                                    windowStartTime = now
                                    windowStartBytes = bytesDownloaded
                                }
                                lastPersistTime = now
                                item = item.copy(
                                    downloadedBytes = bytesDownloaded,
                                    speedBytesPerSec = smoothedSpeed.coerceAtLeast(0L),
                                    updatedAt = now
                                )
                                downloadDao.upsert(DownloadEntity.fromDomain(item))
                            }
                        }
                        output.flush()
                    }
                }

                item = item.copy(
                    downloadedBytes = bytesDownloaded,
                    totalBytes = if (item.totalBytes > 0L) item.totalBytes else bytesDownloaded,
                    speedBytesPerSec = 0L,
                    updatedAt = System.currentTimeMillis()
                )
                finalizeAndVerify(item, tempFile, finalFile, prefs)
            }
        } catch (ce: CancellationException) {
            val reason = cancelReasons[downloadId]
            val targetStatus = if (reason == CancelReason.CANCEL) DownloadStatus.CANCELLED else DownloadStatus.PAUSED
            if (targetStatus == DownloadStatus.CANCELLED) {
                runCatching { tempFile.delete() }
            }
            val currentBytes = if (tempFile.exists() && targetStatus == DownloadStatus.PAUSED) tempFile.length() else item.downloadedBytes
            downloadDao.upsert(
                DownloadEntity.fromDomain(
                    item.copy(
                        status = targetStatus,
                        downloadedBytes = currentBytes,
                        speedBytesPerSec = 0L,
                        errorMessage = if (targetStatus == DownloadStatus.CANCELLED) "Cancelled" else null,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            )
        } catch (ex: Exception) {
            if (cancelReasons.containsKey(downloadId)) {
                val reason = cancelReasons[downloadId]
                val targetStatus = if (reason == CancelReason.CANCEL) DownloadStatus.CANCELLED else DownloadStatus.PAUSED
                if (targetStatus == DownloadStatus.CANCELLED) {
                    runCatching { tempFile.delete() }
                }
                val currentBytes = if (tempFile.exists() && targetStatus == DownloadStatus.PAUSED) tempFile.length() else item.downloadedBytes
                downloadDao.upsert(
                    DownloadEntity.fromDomain(
                        item.copy(
                            status = targetStatus,
                            downloadedBytes = currentBytes,
                            speedBytesPerSec = 0L,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                )
                return
            }

            val failed = item.copy(
                status = DownloadStatus.FAILED,
                downloadedBytes = if (tempFile.exists()) tempFile.length() else item.downloadedBytes,
                speedBytesPerSec = 0L,
                errorMessage = ex.message?.takeIf { it.isNotBlank() } ?: "Download error occurred.",
                updatedAt = System.currentTimeMillis()
            )
            downloadDao.upsert(DownloadEntity.fromDomain(failed))
            notificationHelper.showFailedNotification(failed)
        }
    }

    private suspend fun finalizeAndVerify(
        downloadedItem: DownloadItem,
        tempFile: File,
        finalFile: File,
        prefs: AppPreferences
    ) {
        var item = downloadedItem

        // Resolve checksum if expectedSha256 is absent but a checksum asset URL exists
        var expectedHash = ChecksumVerifier.normalizeHash(item.expectedSha256)
        val shouldVerify = item.isSelfUpdate || expectedHash != null || !item.checksumAssetUrl.isNullOrBlank()

        if (shouldVerify) {
            item = item.copy(
                status = DownloadStatus.VERIFYING,
                checksumStatus = ChecksumStatus.PENDING,
                speedBytesPerSec = 0L,
                updatedAt = System.currentTimeMillis()
            )
            downloadDao.upsert(DownloadEntity.fromDomain(item))

            if (expectedHash == null && !item.checksumAssetUrl.isNullOrBlank()) {
                val checksumText = gitHubClient.fetchTextContent(item.checksumAssetUrl).getOrNull()
                if (!checksumText.isNullOrBlank()) {
                    expectedHash = ChecksumVerifier.parseChecksumText(checksumText, item.fileName)
                }
            }

            val actualHash = ChecksumVerifier.computeSha256(tempFile)
            item = item.copy(expectedSha256 = expectedHash, actualSha256 = actualHash)

            if (expectedHash != null) {
                val matched = ChecksumVerifier.matches(actualHash, expectedHash)
                if (!matched) {
                    // Reject and delete corrupted download immediately
                    runCatching { tempFile.delete() }
                    runCatching { finalFile.delete() }
                    val rejected = item.copy(
                        status = DownloadStatus.FAILED,
                        checksumStatus = ChecksumStatus.MISMATCH,
                        errorMessage = "SHA-256 checksum mismatch — corrupted download rejected.",
                        speedBytesPerSec = 0L,
                        updatedAt = System.currentTimeMillis()
                    )
                    downloadDao.upsert(DownloadEntity.fromDomain(rejected))
                    notificationHelper.showFailedNotification(rejected)
                    return
                } else {
                    item = item.copy(checksumStatus = ChecksumStatus.VERIFIED)
                }
            } else {
                item = item.copy(checksumStatus = ChecksumStatus.UNAVAILABLE)
            }
        }

        // Move atomically into final location
        if (finalFile.exists()) finalFile.delete()
        val moved = tempFile.renameTo(finalFile)
        if (!moved) {
            tempFile.copyTo(finalFile, overwrite = true)
            tempFile.delete()
        }

        val now = System.currentTimeMillis()
        val completed = item.copy(
            localPath = finalFile.absolutePath,
            downloadedBytes = finalFile.length(),
            totalBytes = finalFile.length(),
            speedBytesPerSec = 0L,
            status = DownloadStatus.COMPLETED,
            errorMessage = null,
            updatedAt = now,
            completedAt = now
        )
        downloadDao.upsert(DownloadEntity.fromDomain(completed))
        notificationHelper.showCompletedNotification(completed)

        if (prefs.autoOpenInstaller && completed.fileType == AssetFileType.APK && completed.checksumStatus != ChecksumStatus.MISMATCH) {
            scope.launch(Dispatchers.Main) {
                ApkInstaller.installApk(context, completed)
            }
        }
    }

    private fun isOnUnmeteredOrWifi(): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) ||
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private fun ensureServiceRunning() {
        val intent = Intent(context, DownloadService::class.java).apply {
            action = DownloadService.ACTION_START
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
