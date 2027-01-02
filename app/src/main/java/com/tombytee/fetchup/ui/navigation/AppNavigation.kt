package com.tombytee.fetchup.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tombytee.fetchup.domain.model.UpdateCheckState
import com.tombytee.fetchup.download.ApkInstaller
import com.tombytee.fetchup.ui.MainViewModel
import com.tombytee.fetchup.ui.components.FetchUpTab
import com.tombytee.fetchup.ui.components.FloatingGlassNavBar
import com.tombytee.fetchup.ui.components.FloatingGlassToast
import com.tombytee.fetchup.ui.components.UpdateBottomSheet
import com.tombytee.fetchup.ui.screens.downloads.DownloadsScreen
import com.tombytee.fetchup.ui.screens.home.HomeScreen
import com.tombytee.fetchup.ui.screens.release.ReleaseDetailScreen
import com.tombytee.fetchup.ui.screens.settings.SettingsScreen
import com.tombytee.fetchup.ui.theme.FetchUpTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun FetchUpRoot(viewModel: MainViewModel) {
    val colors = FetchUpTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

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
    val signatureConflict by viewModel.signatureConflictDialog.collectAsState()

    // Hoisted scroll states preserve position across tab switches & enable tap-to-scroll-top
    val homeListState = rememberLazyListState()
    val downloadsListState = rememberLazyListState()
    val settingsListState = rememberLazyListState()

    var toastMessage by remember { mutableStateOf<String?>(null) }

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
            toastMessage = message
        }
    }
    LaunchedEffect(toastMessage) {
        if (toastMessage != null) {
            delay(2800L)
            toastMessage = null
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
                val forward = targetState.ordinal >= initialState.ordinal
                (fadeIn(tween(240)) + slideInHorizontally(tween(260)) { width ->
                    if (forward) width / 16 else -width / 16
                }) togetherWith (fadeOut(tween(170)) + slideOutHorizontally(tween(200)) { width ->
                    if (forward) -width / 18 else width / 18
                })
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
                            listState = homeListState,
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
                            enter = slideInHorizontally(
                                spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)
                            ) { it / 2 } + fadeIn(tween(220)),
                            exit = slideOutHorizontally(tween(220)) { it / 2 } + fadeOut(tween(170))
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
                        listState = downloadsListState,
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
                        listState = settingsListState,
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
                        onRefreshStorage = viewModel::refreshStorageInfo,
                        onDismissStatusMessage = viewModel::dismissSettingsStatus
                    )
                }
            }
        }

        // Custom floating frosted-glass toast pill hovering cleanly above the nav bar
        AnimatedVisibility(
            visible = toastMessage != null,
            enter = slideInVertically(
                spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow)
            ) { it } + fadeIn(tween(180)),
            exit = slideOutVertically(tween(200)) { it } + fadeOut(tween(150)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 98.dp, start = 20.dp, end = 20.dp)
        ) {
            toastMessage?.let { msg ->
                FloatingGlassToast(message = msg)
            }
        }

        // Liquid frosted-glass pill bottom navigation bar
        FloatingGlassNavBar(
            selectedTab = selectedTab,
            onTabSelected = viewModel::selectTab,
            onTabReselected = { tab ->
                scope.launch {
                    when (tab) {
                        FetchUpTab.HOME -> {
                            if (currentRelease != null) {
                                viewModel.closeReleaseDetail()
                            } else {
                                homeListState.animateScrollToItem(0)
                            }
                        }
                        FetchUpTab.DOWNLOADS -> downloadsListState.animateScrollToItem(0)
                        FetchUpTab.SETTINGS -> settingsListState.animateScrollToItem(0)
                    }
                }
            },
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
                        Text("Open Settings", color = colors.accent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissInstallPermissionDialog) {
                        Text("Cancel", color = colors.labelSecondary)
                    }
                }
            )
        }

        // Signing Certificate Conflict Dialog (prevents cryptic Android package conflict error)
        signatureConflict?.let { conflict ->
            AlertDialog(
                onDismissRequest = viewModel::dismissSignatureConflictDialog,
                containerColor = colors.card,
                title = { Text("Signing Key Mismatch", color = colors.labelPrimary) },
                text = {
                    androidx.compose.foundation.layout.Column {
                        Text(
                            text = "This update APK was signed with a different certificate than the installed app, so Android cannot install it over the existing version without uninstalling first.",
                            color = colors.labelSecondary
                        )
                        androidx.compose.foundation.layout.Spacer(modifier = androidx.compose.ui.Modifier.padding(top = 10.dp))
                        Text(
                            text = "Installed key:\n${com.tombytee.fetchup.domain.FormattingUtils.shortSha(conflict.installedCertSha256)}\n\nUpdate APK key:\n${com.tombytee.fetchup.domain.FormattingUtils.shortSha(conflict.apkCertSha256)}",
                            color = colors.labelPrimary,
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall.copy(
                                fontFamily = com.tombytee.fetchup.ui.theme.JetBrainsMonoFamily
                            )
                        )
                    }
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.dismissSignatureConflictDialog()
                            ApkInstaller.openAppDetailsSettings(context)
                        }
                    ) {
                        Text("App Info", color = colors.accent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissSignatureConflictDialog) {
                        Text("Close", color = colors.labelSecondary)
                    }
                }
            )
        }
    }
}
