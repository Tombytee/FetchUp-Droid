package com.tombytee.fetchup

import android.app.Application
import com.tombytee.fetchup.data.api.GitHubClient
import com.tombytee.fetchup.data.local.FetchUpDatabase
import com.tombytee.fetchup.data.local.PreferencesManager
import com.tombytee.fetchup.data.repository.ReleaseRepository
import com.tombytee.fetchup.download.DownloadEngine
import com.tombytee.fetchup.download.NotificationHelper
import com.tombytee.fetchup.updater.SelfUpdateManager

class FetchUpApp : Application() {

    lateinit var database: FetchUpDatabase
        private set
    lateinit var gitHubClient: GitHubClient
        private set
    lateinit var preferencesManager: PreferencesManager
        private set
    lateinit var releaseRepository: ReleaseRepository
        private set
    lateinit var notificationHelper: NotificationHelper
        private set
    lateinit var downloadEngine: DownloadEngine
        private set
    lateinit var selfUpdateManager: SelfUpdateManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = FetchUpDatabase.getInstance(this)
        gitHubClient = GitHubClient()
        preferencesManager = PreferencesManager(this)
        releaseRepository = ReleaseRepository(
            gitHubClient = gitHubClient,
            recentRepoDao = database.recentRepoDao(),
            releaseHistoryDao = database.releaseHistoryDao()
        )
        notificationHelper = NotificationHelper(this).also { it.ensureChannels() }
        downloadEngine = DownloadEngine(
            context = this,
            downloadDao = database.downloadDao(),
            gitHubClient = gitHubClient,
            preferencesManager = preferencesManager,
            notificationHelper = notificationHelper
        )
        selfUpdateManager = SelfUpdateManager(
            gitHubClient = gitHubClient,
            preferencesManager = preferencesManager,
            downloadEngine = downloadEngine,
            notificationHelper = notificationHelper
        )
    }
}
