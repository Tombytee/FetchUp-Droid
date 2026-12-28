package com.tombytee.fetchup.updater

import com.tombytee.fetchup.BuildConfig
import com.tombytee.fetchup.data.api.GitHubClient
import com.tombytee.fetchup.data.local.PreferencesManager
import com.tombytee.fetchup.domain.AssetClassifier
import com.tombytee.fetchup.domain.ChecksumVerifier
import com.tombytee.fetchup.domain.DeviceInfoProvider
import com.tombytee.fetchup.domain.VersionComparator
import com.tombytee.fetchup.domain.model.UpdateCheckState
import com.tombytee.fetchup.download.DownloadEngine
import com.tombytee.fetchup.download.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first

class SelfUpdateManager(
    private val gitHubClient: GitHubClient,
    private val preferencesManager: PreferencesManager,
    private val downloadEngine: DownloadEngine,
    private val notificationHelper: NotificationHelper
) {
    private val _updateState = MutableStateFlow<UpdateCheckState>(UpdateCheckState.Idle)
    val updateState: StateFlow<UpdateCheckState> = _updateState.asStateFlow()

    val currentVersion: String = BuildConfig.VERSION_NAME
    val repoFullName: String = BuildConfig.SELF_UPDATE_REPO

    suspend fun checkForUpdatesIfDue() {
        val prefs = preferencesManager.preferencesFlow.first()
        if (!prefs.autoCheckUpdates) return
        val elapsed = System.currentTimeMillis() - prefs.lastUpdateCheckMillis
        if (elapsed < AUTO_CHECK_INTERVAL_MILLIS && _updateState.value !is UpdateCheckState.Idle) return
        checkForUpdates(manual = false)
    }

    suspend fun checkForUpdates(manual: Boolean = true): UpdateCheckState {
        if (_updateState.value is UpdateCheckState.Checking) return _updateState.value
        _updateState.value = UpdateCheckState.Checking

        val owner = repoFullName.substringBefore('/')
        val repo = repoFullName.substringAfter('/')
        val prefs = preferencesManager.preferencesFlow.first()

        val result = gitHubClient.fetchLatestRelease(
            owner = owner,
            repo = repo,
            includePrereleases = prefs.includePrereleases
        )

        val now = System.currentTimeMillis()
        preferencesManager.setLastUpdateCheckMillis(now)

        val nextState = result.fold(
            onSuccess = { release ->
                val classified = AssetClassifier.classifyRelease(release, DeviceInfoProvider.getDeviceInfo())
                val bestApk = classified.recommendedApk
                if (bestApk != null && VersionComparator.isNewer(release.tagName, currentVersion)) {
                    // Pre-fetch expected SHA-256 if published as a checksum asset
                    var expectedHash = ChecksumVerifier.normalizeHash(bestApk.expectedSha256)
                    if (expectedHash == null && !bestApk.associatedChecksumUrl.isNullOrBlank()) {
                        val checksumText = gitHubClient.fetchTextContent(bestApk.associatedChecksumUrl).getOrNull()
                        if (!checksumText.isNullOrBlank()) {
                            expectedHash = ChecksumVerifier.parseChecksumText(checksumText, bestApk.asset.name)
                        }
                    }

                    if (!manual && prefs.dismissedUpdateTag != release.tagName) {
                        notificationHelper.showUpdateAvailableNotification(release.tagName)
                    }

                    UpdateCheckState.UpdateAvailable(
                        currentVersion = currentVersion,
                        release = release,
                        apkAsset = bestApk.copy(expectedSha256 = expectedHash),
                        checksumAssetUrl = bestApk.associatedChecksumUrl,
                        expectedSha256 = expectedHash
                    )
                } else {
                    UpdateCheckState.UpToDate(currentVersion = currentVersion, checkedAt = now)
                }
            },
            onFailure = { error ->
                if (manual) {
                    UpdateCheckState.Error(error.message ?: "Unable to check for updates.")
                } else {
                    UpdateCheckState.Idle
                }
            }
        )

        _updateState.value = nextState
        return nextState
    }

    suspend fun startUpdateDownload(update: UpdateCheckState.UpdateAvailable): String {
        val assetWithHash = update.apkAsset.copy(
            associatedChecksumUrl = update.checksumAssetUrl,
            expectedSha256 = update.expectedSha256
        )
        return downloadEngine.enqueueDownload(
            repoFullName = repoFullName,
            releaseTag = update.release.tagName,
            classifiedAsset = assetWithHash,
            isSelfUpdate = true
        )
    }

    suspend fun dismissUpdate(tagName: String) {
        preferencesManager.setDismissedUpdateTag(tagName)
    }

    companion object {
        private const val AUTO_CHECK_INTERVAL_MILLIS = 6 * 60 * 60 * 1000L // 6 hours
    }
}
