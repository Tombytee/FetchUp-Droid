package com.tombytee.fetchup.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tombytee.fetchup.domain.model.UpdateCheckState
import com.tombytee.fetchup.download.ApkInstaller
import com.tombytee.fetchup.ui.MainViewModel
import com.tombytee.fetchup.ui.components.FetchUpTab
import com.tombytee.fetchup.ui.components.FloatingGlassNavBar
import com.tombytee.fetchup.ui.components.UpdateBottomSheet
import com.tombytee.fetchup.ui.screens.downloads.DownloadsScreen
import com.tombytee.fetchup.ui.screens.home.HomeScreen
import com.tombytee.fetchup.ui.screens.release.ReleaseDetailScreen
import com.tombytee.fetchup.ui.screens.settings.SettingsScreen
import com.tombytee.fetchup.ui.theme.FetchUpTheme

@Composable
fun FetchUpRoot(viewModel: MainViewModel) {
    val colors = FetchUpTheme.colors
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedTab by viewModel.selectedTab.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val isFetching by viewModel.isFetching.collectAsState()
    val isSwitchingRelease by viewModel.isSwitchingRelease.collectAsState()
    val fetchError by viewModel.fetchError.collectAsState()
    val recentRepos by viewModel.recentRepos.collectAsState()
    val releaseHistory by viewModel.releaseHistory.collectAsState()
    val downloads by viewModel.downloads.collectAsState()
    val activeDownloadCount by viewModel.activeDownloadCount.collectAsState()
    val currentRelease by viewModel.currentRelease.collectAsState()
    val availableReleases by viewModel.availableReleases.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val storageInfo by viewModel.storageInfo.collectAsState()
    val updateState by viewModel.updateState.collectAsState()
    val showUpdateSheet by viewModel.showUpdateSheet.collectAsState()
    val activeUpdateDownloadId by viewModel.activeUpdateDownloadId.collectAsState()
    val settingsStatus by viewModel.settingsStatusMessage.collectAsState()
    val needsInstallPerm by viewModel.needsInstallPermissionDialog.collectAsState()
    var canInstallApks by remember {
        mutableStateOf(ApkInstaller.canInstallPackages(context))
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canInstallApks = ApkInstaller.canInstallPackages(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val downloadsByUrl = remember(downloads) {
        downloads.associateBy { it.downloadUrl }
    }
    val activeUpdateDownload = remember(downloads, activeUpdateDownloadId, updateState) {
        val byId = activeUpdateDownloadId?.let { id -> downloads.firstOrNull { it.id == id } }
        if (byId != null) byId else {
            val available = updateState as? UpdateCheckState.UpdateAvailable
            available?.let { downloadsByUrl[it.apkAsset.asset.downloadUrl] }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = currentRelease != null && selectedTab == FetchUpTab.HOME) {
        viewModel.closeReleaseDetail()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            },
            label = "main_tab_transition"
        ) { tab ->
            when (tab) {
                FetchUpTab.HOME -> {
                    Box(modifier = Modifier.fillMaxSize()) {
                        HomeScreen(
                            query = query,
                            isLoading = isFetching,
                            errorMessage = fetchError,
                            deviceInfo = viewModel.deviceInfo,
                            recentRepos = recentRepos,
                            releaseHistory = releaseHistory,
                            updateState = updateState,
                            onQueryChange = viewModel::updateSearchQuery,
                            onFetchClick = viewModel::fetchRepository,
                            onClearError = viewModel::clearFetchError,
                            onRecentRepoClick = { viewModel.fetchRepository(it.fullName) },
                            onTogglePinRepo = viewModel::togglePinRepo,
                            onRemoveRecentRepo = viewModel::removeRecentRepo,
                            onHistoryItemClick = viewModel::openHistoryItem,
                            onOpenUpdateSheet = viewModel::openUpdateSheet
                        )

                        AnimatedVisibility(
                            visible = currentRelease != null,
                            enter = slideInHorizontally(tween(280)) { it / 2 } + fadeIn(tween(240)),
                            exit = slideOutHorizontally(tween(220)) { it / 2 } + fadeOut(tween(180))
                        ) {
                            currentRelease?.let { release ->
                                ReleaseDetailScreen(
                                    classifiedRelease = release,
                                    availableReleases = availableReleases,
                                    downloadsByUrl = downloadsByUrl,
                                    isSwitchingRelease = isSwitchingRelease,
                                    onBack = viewModel::closeReleaseDetail,
                                    onRefresh = viewModel::refreshCurrentRelease,
                                    onSelectReleaseTag = viewModel::switchReleaseTag,
                                    onDownloadAsset = viewModel::downloadAsset,
                                    onPauseDownload = viewModel::pauseDownload,
                                    onResumeDownload = viewModel::resumeDownload,
                                    onInstallOrOpen = { viewModel.installOrOpen(context, it) }
                                )
                            }
                        }
                    }
                }
                FetchUpTab.DOWNLOADS -> {
                    DownloadsScreen(
                        downloads = downloads,
                        onPause = viewModel::pauseDownload,
                        onResume = viewModel::resumeDownload,
                        onCancel = viewModel::cancelDownload,
                        onRetry = viewModel::retryDownload,
                        onDelete = viewModel::deleteDownload,
                        onInstallOrOpen = { viewModel.installOrOpen(context, it) },
                        onPauseAll = viewModel::pauseAllDownloads,
                        onResumeAll = viewModel::resumeAllDownloads,
                        onClearHistory = viewModel::clearDownloadHistory,
                        onGoHome = { viewModel.selectTab(FetchUpTab.HOME) }
                    )
                }
                FetchUpTab.SETTINGS -> {
                    SettingsScreen(
                        preferences = preferences,
                        deviceInfo = viewModel.deviceInfo,
                        storageInfo = storageInfo,
                        updateState = updateState,
                        canInstallApks = canInstallApks,
                        statusMessage = settingsStatus,
                        onThemeModeChange = viewModel::setThemeMode,
                        onAutoCheckUpdatesChange = viewModel::setAutoCheckUpdates,
                        onWifiOnlyChange = viewModel::setWifiOnly,
                        onMaxConcurrentChange = viewModel::setMaxConcurrent,
                        onIncludePrereleasesChange = viewModel::setIncludePrereleases,
                        onAutoOpenInstallerChange = viewModel::setAutoOpenInstaller,
                        onCheckForUpdates = viewModel::checkForUpdatesManual,
                        onOpenUpdateSheet = viewModel::openUpdateSheet,
                        onClearPartialFiles = viewModel::clearPartialFiles,
                        onClearReleaseCache = viewModel::clearReleaseCache,
                        onClearDownloadHistory = viewModel::clearDownloadHistory,
                        onRefreshStorage = viewModel::refreshStorageInfo
                    )
                }
            }
        }

        // Snackbar positioned above floating glass nav bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 104.dp, start = 16.dp, end = 16.dp)
        )

        // Signature iOS-inspired floating frosted-glass pill bottom navigation bar
        FloatingGlassNavBar(
            selectedTab = selectedTab,
            onTabSelected = viewModel::selectTab,
            activeDownloadCount = activeDownloadCount,
            hasUpdateBadge = updateState is UpdateCheckState.UpdateAvailable,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        // In-app Update Bottom Sheet
        val availableUpdate = updateState as? UpdateCheckState.UpdateAvailable
        if (showUpdateSheet && availableUpdate != null) {
            UpdateBottomSheet(
                update = availableUpdate,
                activeDownload = activeUpdateDownload,
                onDownloadUpdate = viewModel::startSelfUpdateDownload,
                onInstallUpdate = { viewModel.installOrOpen(context, it) },
                onDismiss = viewModel::dismissUpdateSheet,
                onSkipVersion = viewModel::skipCurrentUpdate
            )
        }

        // Install Unknown Apps Permission Dialog
        if (needsInstallPerm) {
            AlertDialog(
                onDismissRequest = viewModel::dismissInstallPermissionDialog,
                containerColor = colors.card,
                title = { Text("Allow App Installs", color = colors.labelPrimary) },
                text = {
                    Text(
                        text = "Android requires permission for FetchUp to install downloaded APKs. Enable \"Install unknown apps\" in Settings, then tap Install again.",
                        color = colors.labelSecondary
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.dismissInstallPermissionDialog()
                            ApkInstaller.openInstallPermissionSettings(context)
                        }
                    ) {
                        Text("Open Settings", color = colors.accent, fontWeight = FontWeight.SemiBold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissInstallPermissionDialog) {
                        Text("Cancel", color = colors.labelSecondary)
                    }
                }
            )
        }
    }
}
