package com.tombytee.fetchup.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tombytee.fetchup.FetchUpApp
import com.tombytee.fetchup.data.api.GitHubRepoParser
import com.tombytee.fetchup.data.local.RecentRepoEntity
import com.tombytee.fetchup.data.local.ReleaseHistoryEntity
import com.tombytee.fetchup.domain.DeviceInfoProvider
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.AppPreferences
import com.tombytee.fetchup.domain.model.ClassifiedAsset
import com.tombytee.fetchup.domain.model.ClassifiedRelease
import com.tombytee.fetchup.domain.model.DeviceInfo
import com.tombytee.fetchup.domain.model.DownloadItem
import com.tombytee.fetchup.domain.model.GitHubRelease
import com.tombytee.fetchup.domain.model.StorageInfo
import com.tombytee.fetchup.domain.model.ThemeMode
import com.tombytee.fetchup.domain.model.UpdateCheckState
import com.tombytee.fetchup.download.ApkInstaller
import com.tombytee.fetchup.download.InstallResult
import com.tombytee.fetchup.ui.components.FetchUpTab
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as FetchUpApp

    val deviceInfo: DeviceInfo = DeviceInfoProvider.getDeviceInfo()

    val preferences: StateFlow<AppPreferences> = app.preferencesManager.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val recentRepos: StateFlow<List<RecentRepoEntity>> = app.releaseRepository.observeRecentRepos()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val releaseHistory: StateFlow<List<ReleaseHistoryEntity>> = app.releaseRepository.observeReleaseHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadItem>> = app.downloadEngine.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeDownloadCount: StateFlow<Int> = app.downloadEngine.activeCountFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val updateState: StateFlow<UpdateCheckState> = app.selfUpdateManager.updateState

    private val _selectedTab = MutableStateFlow(FetchUpTab.HOME)
    val selectedTab: StateFlow<FetchUpTab> = _selectedTab.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isFetching = MutableStateFlow(false)
    val isFetching: StateFlow<Boolean> = _isFetching.asStateFlow()

    private val _isSwitchingRelease = MutableStateFlow(false)
    val isSwitchingRelease: StateFlow<Boolean> = _isSwitchingRelease.asStateFlow()

    private val _fetchError = MutableStateFlow<String?>(null)
    val fetchError: StateFlow<String?> = _fetchError.asStateFlow()

    private val _currentRelease = MutableStateFlow<ClassifiedRelease?>(null)
    val currentRelease: StateFlow<ClassifiedRelease?> = _currentRelease.asStateFlow()

    private val _availableReleases = MutableStateFlow<List<GitHubRelease>>(emptyList())
    val availableReleases: StateFlow<List<GitHubRelease>> = _availableReleases.asStateFlow()

    private val _showUpdateSheet = MutableStateFlow(false)
    val showUpdateSheet: StateFlow<Boolean> = _showUpdateSheet.asStateFlow()

    private val _activeUpdateDownloadId = MutableStateFlow<String?>(null)
    val activeUpdateDownloadId: StateFlow<String?> = _activeUpdateDownloadId.asStateFlow()

    private val _storageInfo = MutableStateFlow(app.downloadEngine.getStorageInfo())
    val storageInfo: StateFlow<StorageInfo> = _storageInfo.asStateFlow()

    private val _settingsStatusMessage = MutableStateFlow<String?>(null)
    val settingsStatusMessage: StateFlow<String?> = _settingsStatusMessage.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages = _snackbarMessages.asSharedFlow()

    private val _needsInstallPermissionDialog = MutableStateFlow(false)
    val needsInstallPermissionDialog: StateFlow<Boolean> = _needsInstallPermissionDialog.asStateFlow()

    private val _signatureConflictDialog = MutableStateFlow<InstallResult.SignatureConflict?>(null)
    val signatureConflictDialog: StateFlow<InstallResult.SignatureConflict?> = _signatureConflictDialog.asStateFlow()

    private var fetchJob: Job? = null
    private var switchReleaseJob: Job? = null
    private var statusDismissJob: Job? = null

    init {
        viewModelScope.launch {
            app.selfUpdateManager.checkForUpdatesIfDue()
        }
        // Only recompute disk usage when list size or terminal states change, not on every 300ms progress tick
        viewModelScope.launch {
            downloads
                .map { list ->
                    Triple(
                        list.size,
                        list.count { it.status == com.tombytee.fetchup.domain.model.DownloadStatus.COMPLETED },
                        list.count { it.status == com.tombytee.fetchup.domain.model.DownloadStatus.FAILED || it.status == com.tombytee.fetchup.domain.model.DownloadStatus.CANCELLED }
                    )
                }
                .distinctUntilChanged()
                .collect {
                    refreshStorageInfo()
                }
        }
    }

    fun dismissSettingsStatus() {
        statusDismissJob?.cancel()
        _settingsStatusMessage.value = null
    }

    private fun showSettingsStatus(message: String) {
        statusDismissJob?.cancel()
        _settingsStatusMessage.value = message
        statusDismissJob = viewModelScope.launch {
            delay(3600L)
            _settingsStatusMessage.value = null
        }
    }

    fun selectTab(tab: FetchUpTab) {
        _selectedTab.value = tab
        if (tab == FetchUpTab.SETTINGS) {
            refreshStorageInfo()
        }
    }

    fun updateSearchQuery(value: String) {
        _searchQuery.value = value
    }

    fun clearFetchError() {
        _fetchError.value = null
    }

    fun closeReleaseDetail() {
        _currentRelease.value = null
        _availableReleases.value = emptyList()
    }

    fun openUpdateSheet() {
        if (updateState.value is UpdateCheckState.UpdateAvailable) {
            _showUpdateSheet.value = true
        }
    }

    fun dismissUpdateSheet() {
        _showUpdateSheet.value = false
    }

    fun skipCurrentUpdate() {
        val current = updateState.value as? UpdateCheckState.UpdateAvailable
        _showUpdateSheet.value = false
        if (current != null) {
            viewModelScope.launch {
                app.selfUpdateManager.dismissUpdate(current.release.tagName)
            }
        }
    }

    fun dismissInstallPermissionDialog() {
        _needsInstallPermissionDialog.value = false
    }

    fun fetchRepository(rawInput: String) {
        val parsed = GitHubRepoParser.parse(rawInput).getOrElse { ex ->
            _fetchError.value = ex.message ?: "Invalid GitHub repository."
            return
        }
        fetchJob?.cancel()
        _fetchError.value = null
        _isFetching.value = true
        _searchQuery.value = parsed.fullName

        fetchJob = viewModelScope.launch {
            val result = if (!parsed.requestedTag.isNullOrBlank()) {
                app.releaseRepository.fetchReleaseByTag(parsed.owner, parsed.name, parsed.requestedTag)
            } else {
                app.releaseRepository.fetchLatestRelease(
                    parsed.owner,
                    parsed.name,
                    preferences.value.includePrereleases
                )
            }

            result.fold(
                onSuccess = { classified ->
                    _currentRelease.value = classified
                    _availableReleases.value = listOf(classified.release)
                    _isFetching.value = false
                    // Load release history list in background for version switcher
                    viewModelScope.launch {
                        app.releaseRepository.fetchAllReleases(parsed.owner, parsed.name).onSuccess { list ->
                            if (_currentRelease.value?.release?.repoFullName.equals(classified.release.repoFullName, ignoreCase = true)) {
                                _availableReleases.value = list
                            }
                        }
                    }
                },
                onFailure = { ex ->
                    if (ex !is kotlinx.coroutines.CancellationException) {
                        _isFetching.value = false
                        _fetchError.value = ex.message ?: "Unable to fetch releases from GitHub."
                    }
                }
            )
        }
    }

    fun openHistoryItem(entity: ReleaseHistoryEntity) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            val cached = app.releaseRepository.getCachedRelease(entity.repoFullName, entity.tagName)
            if (cached != null) {
                _currentRelease.value = cached
                _availableReleases.value = listOf(cached.release)
                app.releaseRepository.fetchAllReleases(entity.owner, entity.repoName).onSuccess { list ->
                    if (_currentRelease.value?.release?.repoFullName.equals(entity.repoFullName, ignoreCase = true)) {
                        _availableReleases.value = list
                    }
                }
            } else {
                fetchRepository("${entity.repoFullName}/releases/tag/${entity.tagName}")
            }
        }
    }

    fun refreshCurrentRelease() {
        val current = _currentRelease.value ?: return
        switchReleaseJob?.cancel()
        _isSwitchingRelease.value = true
        switchReleaseJob = viewModelScope.launch {
            app.releaseRepository.fetchReleaseByTag(
                current.release.owner,
                current.release.repoName,
                current.release.tagName
            ).fold(
                onSuccess = { updated -> _currentRelease.value = updated },
                onFailure = { ex ->
                    if (ex !is kotlinx.coroutines.CancellationException) {
                        _snackbarMessages.tryEmit(ex.message ?: "Refresh failed")
                    }
                }
            )
            if (kotlinx.coroutines.currentCoroutineContext().isActive) {
                _isSwitchingRelease.value = false
            }
        }
    }

    fun switchReleaseTag(tagName: String) {
        val current = _currentRelease.value ?: return
        switchReleaseJob?.cancel()
        _isSwitchingRelease.value = true
        switchReleaseJob = viewModelScope.launch {
            app.releaseRepository.fetchReleaseByTag(
                current.release.owner,
                current.release.repoName,
                tagName
            ).fold(
                onSuccess = { updated -> _currentRelease.value = updated },
                onFailure = { ex ->
                    if (ex !is kotlinx.coroutines.CancellationException) {
                        _snackbarMessages.tryEmit(ex.message ?: "Failed to load $tagName")
                    }
                }
            )
            if (kotlinx.coroutines.currentCoroutineContext().isActive) {
                _isSwitchingRelease.value = false
            }
        }
    }

    fun togglePinRepo(fullName: String) {
        viewModelScope.launch {
            app.releaseRepository.togglePinRepo(fullName)
        }
    }

    fun removeRecentRepo(fullName: String) {
        viewModelScope.launch {
            app.releaseRepository.removeRecentRepo(fullName)
        }
    }

    fun downloadAsset(classifiedAsset: ClassifiedAsset) {
        val release = _currentRelease.value?.release ?: return
        viewModelScope.launch {
            app.downloadEngine.enqueueDownload(
                repoFullName = release.repoFullName,
                releaseTag = release.tagName,
                classifiedAsset = classifiedAsset,
                isSelfUpdate = false
            )
            _snackbarMessages.tryEmit("Queued ${classifiedAsset.asset.name}")
        }
    }

    fun startSelfUpdateDownload() {
        val available = updateState.value as? UpdateCheckState.UpdateAvailable ?: return
        viewModelScope.launch {
            val id = app.selfUpdateManager.startUpdateDownload(available)
            _activeUpdateDownloadId.value = id
        }
    }

    fun pauseDownload(id: String) {
        viewModelScope.launch { app.downloadEngine.pause(id) }
    }

    fun resumeDownload(id: String) {
        viewModelScope.launch { app.downloadEngine.resume(id) }
    }

    fun cancelDownload(id: String) {
        viewModelScope.launch { app.downloadEngine.cancel(id) }
    }

    fun retryDownload(id: String) {
        viewModelScope.launch { app.downloadEngine.retry(id) }
    }

    fun deleteDownload(id: String) {
        viewModelScope.launch {
            app.downloadEngine.deleteRecordAndFile(id)
            refreshStorageInfo()
        }
    }

    fun pauseAllDownloads() {
        viewModelScope.launch { app.downloadEngine.pauseAll() }
    }

    fun resumeAllDownloads() {
        viewModelScope.launch { app.downloadEngine.resumeAll() }
    }

    fun clearDownloadHistory() {
        viewModelScope.launch {
            app.downloadEngine.clearFinishedHistory()
            showSettingsStatus("Download history cleared.")
        }
    }

    fun dismissSignatureConflictDialog() {
        _signatureConflictDialog.value = null
    }

    fun installOrOpen(context: Context, item: DownloadItem) {
        val result = if (item.fileType == com.tombytee.fetchup.domain.model.AssetFileType.APK) {
            ApkInstaller.installApk(context, item)
        } else {
            ApkInstaller.openFile(context, File(item.localPath))
        }
        when (result) {
            InstallResult.Launched -> Unit
            InstallResult.NeedsInstallPermission -> _needsInstallPermissionDialog.value = true
            is InstallResult.SignatureConflict -> _signatureConflictDialog.value = result
            is InstallResult.Error -> _snackbarMessages.tryEmit(result.message)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { app.preferencesManager.setThemeMode(mode) }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { app.preferencesManager.setAutoCheckUpdates(enabled) }
    }

    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch { app.preferencesManager.setWifiOnlyDownloads(enabled) }
    }

    fun setMaxConcurrent(count: Int) {
        viewModelScope.launch { app.preferencesManager.setMaxConcurrentDownloads(count) }
    }

    fun setIncludePrereleases(enabled: Boolean) {
        viewModelScope.launch { app.preferencesManager.setIncludePrereleases(enabled) }
    }

    fun setAutoOpenInstaller(enabled: Boolean) {
        viewModelScope.launch { app.preferencesManager.setAutoOpenInstaller(enabled) }
    }

    fun checkForUpdatesManual() {
        viewModelScope.launch {
            val result = app.selfUpdateManager.checkForUpdates(manual = true)
            when (result) {
                is UpdateCheckState.UpdateAvailable -> {
                    _showUpdateSheet.value = true
                    showSettingsStatus("Update ${result.release.tagName} is available.")
                }
                is UpdateCheckState.UpToDate -> {
                    showSettingsStatus("You're running the latest version (v${result.currentVersion}).")
                }
                is UpdateCheckState.Error -> {
                    showSettingsStatus(result.message)
                }
                else -> Unit
            }
        }
    }

    fun refreshStorageInfo() {
        viewModelScope.launch(Dispatchers.IO) {
            _storageInfo.value = app.downloadEngine.getStorageInfo()
        }
    }

    fun clearPartialFiles() {
        viewModelScope.launch {
            val (reclaimed, info) = kotlinx.coroutines.withContext(Dispatchers.IO) {
                val cleared = app.downloadEngine.clearPartialFiles()
                cleared to app.downloadEngine.getStorageInfo()
            }
            _storageInfo.value = info
            showSettingsStatus(
                if (reclaimed > 0L) {
                    "Cleared ${FormattingUtils.formatBytes(reclaimed)} of partial files."
                } else {
                    "No partial download files found."
                }
            )
        }
    }

    fun clearReleaseCache() {
        viewModelScope.launch {
            app.releaseRepository.clearReleaseCache()
            showSettingsStatus("Release history cache cleared.")
        }
    }
}
