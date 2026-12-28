package com.tombytee.fetchup.download

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tombytee.fetchup.MainActivity
import com.tombytee.fetchup.R
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.DownloadItem
import com.tombytee.fetchup.domain.model.DownloadStatus

class NotificationHelper(private val context: Context) {

    private val notificationManager = NotificationManagerCompat.from(context)

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val progressChannel = NotificationChannel(
            CHANNEL_DOWNLOADS_PROGRESS,
            context.getString(R.string.channel_downloads_progress_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_downloads_progress_desc)
            setShowBadge(false)
        }

        val completeChannel = NotificationChannel(
            CHANNEL_DOWNLOADS_COMPLETE,
            context.getString(R.string.channel_downloads_complete_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_downloads_complete_desc)
        }

        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            context.getString(R.string.channel_updates_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = context.getString(R.string.channel_updates_desc)
        }

        manager.createNotificationChannels(listOf(progressChannel, completeChannel, updatesChannel))
    }

    fun buildForegroundNotification(activeItems: List<DownloadItem>): Notification {
        val openDownloadsIntent = openTabPendingIntent(TAB_DOWNLOADS)
        if (activeItems.size == 1) {
            val item = activeItems.first()
            val statusText = when (item.status) {
                DownloadStatus.VERIFYING -> "Verifying SHA-256 checksum…"
                DownloadStatus.QUEUED -> "Queued for download"
                else -> {
                    val speed = FormattingUtils.formatSpeed(item.speedBytesPerSec)
                    val transferred = "${FormattingUtils.formatBytes(item.downloadedBytes)} / ${
                        if (item.totalBytes > 0) FormattingUtils.formatBytes(item.totalBytes) else "…"
                    }"
                    "$transferred · $speed"
                }
            }

            val pauseIntent = serviceActionPendingIntent(
                DownloadService.ACTION_PAUSE,
                item.id,
                item.id.hashCode() + 1
            )
            val cancelIntent = serviceActionPendingIntent(
                DownloadService.ACTION_CANCEL,
                item.id,
                item.id.hashCode() + 2
            )

            return NotificationCompat.Builder(context, CHANNEL_DOWNLOADS_PROGRESS)
                .setSmallIcon(R.drawable.ic_notification_fetchup)
                .setContentTitle(item.fileName)
                .setContentText(statusText)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setContentIntent(openDownloadsIntent)
                .setProgress(
                    100,
                    item.progressPercent,
                    item.totalBytes <= 0L || item.status == DownloadStatus.VERIFYING || item.status == DownloadStatus.QUEUED
                )
                .addAction(0, "Pause", pauseIntent)
                .addAction(0, "Cancel", cancelIntent)
                .build()
        }

        val totalSpeed = activeItems.sumOf { it.speedBytesPerSec }
        val avgProgress = if (activeItems.isEmpty()) 0 else {
            activeItems.sumOf { it.progressPercent } / activeItems.size
        }

        return NotificationCompat.Builder(context, CHANNEL_DOWNLOADS_PROGRESS)
            .setSmallIcon(R.drawable.ic_notification_fetchup)
            .setContentTitle("${activeItems.size} downloads in progress")
            .setContentText("Total speed: ${FormattingUtils.formatSpeed(totalSpeed)}")
            .setOnlyAlertOnce(true)
            .setOngoing(true)
            .setContentIntent(openDownloadsIntent)
            .setProgress(100, avgProgress, false)
            .build()
    }

    fun showCompletedNotification(item: DownloadItem) {
        if (!canPostNotifications()) return
        val subtitle = when {
            item.checksumStatus == ChecksumStatus.VERIFIED && item.fileType == AssetFileType.APK ->
                "SHA-256 verified · Tap to install"
            item.fileType == AssetFileType.APK ->
                "${FormattingUtils.formatBytes(item.totalBytes)} · Ready to install"
            else ->
                "${FormattingUtils.formatBytes(item.totalBytes)} · Download complete"
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS_COMPLETE)
            .setSmallIcon(R.drawable.ic_notification_fetchup)
            .setContentTitle(if (item.isSelfUpdate) "FetchUp update ready" else "Downloaded ${item.fileName}")
            .setContentText(subtitle)
            .setAutoCancel(true)
            .setContentIntent(openTabPendingIntent(TAB_DOWNLOADS))

        notificationManager.notify(item.id.hashCode(), builder.build())
    }

    fun showFailedNotification(item: DownloadItem) {
        if (!canPostNotifications()) return
        val title = if (item.checksumStatus == ChecksumStatus.MISMATCH) {
            "Corrupted download rejected"
        } else {
            "Download failed: ${item.fileName}"
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS_COMPLETE)
            .setSmallIcon(R.drawable.ic_notification_fetchup)
            .setContentTitle(title)
            .setContentText(item.errorMessage ?: "Tap to retry in FetchUp")
            .setAutoCancel(true)
            .setContentIntent(openTabPendingIntent(TAB_DOWNLOADS))

        notificationManager.notify(item.id.hashCode(), builder.build())
    }

    fun showUpdateAvailableNotification(versionTag: String) {
        if (!canPostNotifications()) return
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_UPDATE_SHEET, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            UPDATE_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_UPDATES)
            .setSmallIcon(R.drawable.ic_notification_fetchup)
            .setContentTitle("FetchUp $versionTag is available")
            .setContentText("Tap to view changelog and update securely.")
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        notificationManager.notify(UPDATE_NOTIFICATION_ID, notification)
    }

    fun canPostNotifications(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return notificationManager.areNotificationsEnabled()
    }

    private fun openTabPendingIntent(tab: String): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_TARGET_TAB, tab)
        }
        return PendingIntent.getActivity(
            context,
            tab.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun serviceActionPendingIntent(action: String, downloadId: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, DownloadService::class.java).apply {
            this.action = action
            putExtra(DownloadService.EXTRA_DOWNLOAD_ID, downloadId)
        }
        return PendingIntent.getService(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_DOWNLOADS_PROGRESS = "fetchup_downloads_progress"
        const val CHANNEL_DOWNLOADS_COMPLETE = "fetchup_downloads_complete"
        const val CHANNEL_UPDATES = "fetchup_app_updates"
        const val FOREGROUND_NOTIFICATION_ID = 4100
        const val UPDATE_NOTIFICATION_ID = 4200
        const val EXTRA_TARGET_TAB = "extra_target_tab"
        const val EXTRA_OPEN_UPDATE_SHEET = "extra_open_update_sheet"
        const val TAB_DOWNLOADS = "downloads"
    }
}
