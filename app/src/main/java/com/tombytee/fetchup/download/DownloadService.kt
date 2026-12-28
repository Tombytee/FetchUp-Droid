package com.tombytee.fetchup.download

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.tombytee.fetchup.FetchUpApp
import com.tombytee.fetchup.domain.model.DownloadStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DownloadService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observerJob: Job? = null
    private var isForegroundStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val app = application as FetchUpApp
        val engine = app.downloadEngine
        val notifications = app.notificationHelper

        when (intent?.action) {
            ACTION_PAUSE -> {
                val id = intent.getStringExtra(EXTRA_DOWNLOAD_ID)
                if (id != null) {
                    serviceScope.launch { engine.pause(id) }
                }
            }
            ACTION_RESUME -> {
                val id = intent.getStringExtra(EXTRA_DOWNLOAD_ID)
                if (id != null) {
                    serviceScope.launch { engine.resume(id) }
                }
            }
            ACTION_CANCEL -> {
                val id = intent.getStringExtra(EXTRA_DOWNLOAD_ID)
                if (id != null) {
                    serviceScope.launch { engine.cancel(id) }
                }
            }
        }

        if (observerJob == null) {
            startObserving(app, notifications)
        }

        return START_NOT_STICKY
    }

    private fun startObserving(app: FetchUpApp, notifications: NotificationHelper) {
        // Immediately satisfy startForegroundService contract
        val initialNotification = notifications.buildForegroundNotification(emptyList())
        enterForeground(initialNotification)

        observerJob = serviceScope.launch {
            app.downloadEngine.downloadsFlow.collectLatest { items ->
                val active = items.filter {
                    it.status == DownloadStatus.DOWNLOADING ||
                        it.status == DownloadStatus.QUEUED ||
                        it.status == DownloadStatus.VERIFYING
                }
                if (active.isEmpty()) {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    isForegroundStarted = false
                    stopSelf()
                } else {
                    val notification = notifications.buildForegroundNotification(active)
                    if (!isForegroundStarted) {
                        enterForeground(notification)
                    } else {
                        runCatching {
                            val manager = getSystemService(android.app.NotificationManager::class.java)
                            manager?.notify(NotificationHelper.FOREGROUND_NOTIFICATION_ID, notification)
                        }
                    }
                }
            }
        }
    }

    private fun enterForeground(notification: android.app.Notification) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NotificationHelper.FOREGROUND_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NotificationHelper.FOREGROUND_NOTIFICATION_ID, notification)
            }
            isForegroundStarted = true
        }
    }

    override fun onDestroy() {
        observerJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.tombytee.fetchup.action.START_DOWNLOAD_SERVICE"
        const val ACTION_PAUSE = "com.tombytee.fetchup.action.PAUSE_DOWNLOAD"
        const val ACTION_RESUME = "com.tombytee.fetchup.action.RESUME_DOWNLOAD"
        const val ACTION_CANCEL = "com.tombytee.fetchup.action.CANCEL_DOWNLOAD"
        const val EXTRA_DOWNLOAD_ID = "extra_download_id"
    }
}
