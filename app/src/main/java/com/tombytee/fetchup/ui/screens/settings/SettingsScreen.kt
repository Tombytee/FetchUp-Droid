package com.tombytee.fetchup.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.tombytee.fetchup.BuildConfig
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.AppPreferences
import com.tombytee.fetchup.domain.model.DeviceInfo
import com.tombytee.fetchup.domain.model.StorageInfo
import com.tombytee.fetchup.domain.model.ThemeMode
import com.tombytee.fetchup.domain.model.UpdateCheckState
import com.tombytee.fetchup.download.ApkInstaller
import com.tombytee.fetchup.ui.components.IosCard
import com.tombytee.fetchup.ui.components.IosDivider
import com.tombytee.fetchup.ui.components.IosPrimaryButton
import com.tombytee.fetchup.ui.components.IosSectionHeader
import com.tombytee.fetchup.ui.theme.FetchUpTheme
import com.tombytee.fetchup.ui.theme.JetBrainsMonoFamily
import com.tombytee.fetchup.ui.theme.tabular

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    deviceInfo: DeviceInfo,
    storageInfo: StorageInfo,
    updateState: UpdateCheckState,
    canInstallApks: Boolean,
    statusMessage: String?,
    listState: LazyListState = rememberLazyListState(),
    onThemeModeChange: (ThemeMode) -> Unit,
    onAutoCheckUpdatesChange: (Boolean) -> Unit,
    onWifiOnlyChange: (Boolean) -> Unit,
    onMaxConcurrentChange: (Int) -> Unit,
    onIncludePrereleasesChange: (Boolean) -> Unit,
    onAutoOpenInstallerChange: (Boolean) -> Unit,
    onCheckForUpdates: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    onClearPartialFiles: () -> Unit,
    onClearReleaseCache: () -> Unit,
    onClearDownloadHistory: () -> Unit,
    onRefreshStorage: () -> Unit,
    onDismissStatusMessage: () -> Unit = {}
) {
    val colors = FetchUpTheme.colors
    val context = LocalContext.current

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 14.dp,
            bottom = 124.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_header") {
            Column(modifier = Modifier.statusBarsPadding()) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.displayLarge,
                    color = colors.labelPrimary
                )
                Text(
                    text = "Appearance, updates, downloads & storage",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.labelSecondary
                )
            }
        }

        item(key = "settings_status_banner") {
            AnimatedVisibility(
                visible = statusMessage != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                if (statusMessage != null) {
                    IosCard(
                        onClick = onDismissStatusMessage,
                        containerColor = colors.accentSoft,
                        border = null,
                        contentPadding = 12.dp
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = statusMessage,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }

        // Authentic iOS Sliding Segmented Theme Picker
        item(key = "settings_appearance") {
            IosSectionHeader(title = "Appearance")
            IosCard(contentPadding = 10.dp) {
                val options = remember {
                    listOf(
                        Triple(ThemeMode.SYSTEM, "System", Icons.Rounded.SettingsBrightness),
                        Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                        Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode)
                    )
                }
                val selectedIndex = options.indexOfFirst { it.first == preferences.themeMode }.coerceAtLeast(0)

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardSecondary)
                        .padding(3.dp)
                ) {
                    val segmentWidth = maxWidth / options.size
                    val offset by animateDpAsState(
                        targetValue = segmentWidth * selectedIndex,
                        animationSpec = spring(
                            dampingRatio = 0.78f,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        label = "theme_slider_offset"
                    )

                    // Elevated sliding capsule
                    Box(
                        modifier = Modifier
                            .offset(x = offset)
                            .width(segmentWidth)
                            .fillMaxHeight()
                            .shadow(
                                elevation = if (colors.isDark) 4.dp else 6.dp,
                                shape = RoundedCornerShape(11.dp),
                                ambientColor = Color.Black.copy(alpha = 0.08f),
                                spotColor = Color.Black.copy(alpha = 0.12f)
                            )
                            .clip(RoundedCornerShape(11.dp))
                            .background(colors.card)
                            .border(0.5.dp, colors.cardBorder, RoundedCornerShape(11.dp))
                    )

                    Row(modifier = Modifier.fillMaxSize()) {
                        options.forEach { (mode, label, icon) ->
                            val selected = preferences.themeMode == mode
                            val fg by animateColorAsState(
                                targetValue = if (selected) colors.accent else colors.labelSecondary,
                                label = "theme_fg_${mode.name}"
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(11.dp))
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) { onThemeModeChange(mode) },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = fg
                                )
                            }
                        }
                    }
                }
            }
        }

        // App Updates
        item(key = "settings_updates") {
            IosSectionHeader(title = "App Updates")
            IosCard(contentPadding = 0.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Rounded.SystemUpdate, colors.accent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "FetchUp v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.labelPrimary
                            )
                            Text(
                                text = when (updateState) {
                                    is UpdateCheckState.Checking -> "Checking GitHub Releases…"
                                    is UpdateCheckState.UpdateAvailable -> "New version ${updateState.release.tagName} available!"
                                    is UpdateCheckState.UpToDate -> "Up to date · Checked ${FormattingUtils.formatRelativeMillis(updateState.checkedAt)}"
                                    is UpdateCheckState.Error -> updateState.message
                                    UpdateCheckState.Idle -> "Last checked: ${FormattingUtils.formatRelativeMillis(preferences.lastUpdateCheckMillis)}"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = when (updateState) {
                                    is UpdateCheckState.UpdateAvailable -> colors.success
                                    is UpdateCheckState.Error -> colors.danger
                                    else -> colors.labelSecondary
                                }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (updateState is UpdateCheckState.UpdateAvailable) {
                        IosPrimaryButton(
                            text = "View Update ${updateState.release.tagName}",
                            icon = Icons.Rounded.SystemUpdate,
                            containerColor = colors.success,
                            onClick = onOpenUpdateSheet,
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp
                        )
                    } else {
                        IosPrimaryButton(
                            text = if (updateState is UpdateCheckState.Checking) "Checking…" else "Check for Updates",
                            enabled = updateState !is UpdateCheckState.Checking,
                            onClick = onCheckForUpdates,
                            modifier = Modifier.fillMaxWidth(),
                            height = 44.dp
                        )
                    }
                }
                IosDivider(startPadding = 56.dp)
                SettingsToggleRow(
                    icon = Icons.Rounded.Security,
                    iconTint = colors.success,
                    title = "Automatic Update Checks",
                    subtitle = "Check FetchUp-Droid releases on launch",
                    checked = preferences.autoCheckUpdates,
                    onCheckedChange = onAutoCheckUpdatesChange
                )
            }
        }

        // Downloads Preferences
        item(key = "settings_downloads") {
            IosSectionHeader(title = "Downloads")
            IosCard(contentPadding = 0.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsIconBadge(Icons.Rounded.Download, colors.indigo)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Max Concurrent Downloads",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.labelPrimary
                        )
                        Text(
                            text = "Run up to ${preferences.maxConcurrentDownloads} transfers at once",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = colors.labelSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.cardSecondary)
                            .border(0.5.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                    ) {
                        IconButton(
                            onClick = { onMaxConcurrentChange((preferences.maxConcurrentDownloads - 1).coerceAtLeast(1)) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = colors.accent, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = preferences.maxConcurrentDownloads.toString(),
                            style = MaterialTheme.typography.labelLarge.tabular(),
                            color = colors.labelPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { onMaxConcurrentChange((preferences.maxConcurrentDownloads + 1).coerceAtMost(5)) },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = colors.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                IosDivider(startPadding = 56.dp)
                SettingsToggleRow(
                    icon = Icons.Rounded.Wifi,
                    iconTint = colors.teal,
                    title = "Wi-Fi Only Downloads",
                    subtitle = "Prevent large APK downloads on cellular data",
                    checked = preferences.wifiOnlyDownloads,
                    onCheckedChange = onWifiOnlyChange
                )
                IosDivider(startPadding = 56.dp)
                SettingsToggleRow(
                    icon = Icons.Rounded.InstallMobile,
                    iconTint = colors.success,
                    title = "Auto-Open Installer",
                    subtitle = "Launch Android installer when APK completes",
                    checked = preferences.autoOpenInstaller,
                    onCheckedChange = onAutoOpenInstallerChange
                )
                IosDivider(startPadding = 56.dp)
                SettingsToggleRow(
                    icon = Icons.Rounded.Code,
                    iconTint = colors.warning,
                    title = "Include Pre-releases",
                    subtitle = "Allow beta & nightly tags when fetching latest",
                    checked = preferences.includePrereleases,
                    onCheckedChange = onIncludePrereleasesChange
                )
            }
        }

        // Storage Information with segmented bar + legend
        item(key = "settings_storage") {
            IosSectionHeader(
                title = "Storage",
                trailing = {
                    Text(
                        text = "Refresh",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = colors.accent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onRefreshStorage)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            )
            IosCard(contentPadding = 0.dp) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SettingsIconBadge(Icons.Rounded.Storage, colors.accent)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${FormattingUtils.formatBytes(storageInfo.downloadedFilesBytes)} used by FetchUp",
                                style = MaterialTheme.typography.titleSmall.tabular(),
                                color = colors.labelPrimary
                            )
                            Text(
                                text = "${storageInfo.downloadedFileCount} file(s) · ${
                                    FormattingUtils.formatBytes(storageInfo.deviceFreeBytes)
                                } free on device",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = colors.labelSecondary
                            )
                        }
                    }

                    if (storageInfo.deviceTotalBytes > 0L) {
                        val totalF = storageInfo.deviceTotalBytes.toFloat()
                        val otherUsed = (storageInfo.deviceTotalBytes - storageInfo.deviceFreeBytes - storageInfo.downloadedFilesBytes - storageInfo.partialFilesBytes).coerceAtLeast(0L)
                        val usedOtherFrac = (otherUsed / totalF).coerceIn(0f, 1f)
                        val fetchUpFrac = (storageInfo.downloadedFilesBytes / totalF).coerceIn(0f, 1f)
                        val partialFrac = (storageInfo.partialFilesBytes / totalF).coerceIn(0f, 1f)

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.cardSecondary)
                        ) {
                            if (usedOtherFrac > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .weight(usedOtherFrac)
                                        .fillMaxHeight()
                                        .background(colors.labelTertiary.copy(alpha = 0.45f))
                                )
                            }
                            if (fetchUpFrac > 0.001f) {
                                Box(
                                    modifier = Modifier
                                        .weight(fetchUpFrac.coerceAtLeast(0.02f))
                                        .fillMaxHeight()
                                        .background(colors.accent)
                                )
                            }
                            if (partialFrac > 0.001f) {
                                Box(
                                    modifier = Modifier
                                        .weight(partialFrac.coerceAtLeast(0.015f))
                                        .fillMaxHeight()
                                        .background(colors.warning)
                                )
                            }
                            val freeWeight = (1f - usedOtherFrac - fetchUpFrac - partialFrac).coerceAtLeast(0.01f)
                            Spacer(modifier = Modifier.weight(freeWeight))
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            StorageLegendDot(colors.accent, "APKs")
                            StorageLegendDot(colors.warning, "Partial")
                            StorageLegendDot(colors.labelTertiary.copy(alpha = 0.5f), "System")
                        }
                    }
                }
                IosDivider(startPadding = 56.dp)
                SettingsActionRow(
                    icon = Icons.Rounded.CleaningServices,
                    iconTint = colors.warning,
                    title = "Clear Partial Downloads",
                    subtitle = FormattingUtils.formatBytes(storageInfo.partialFilesBytes),
                    onClick = onClearPartialFiles
                )
                IosDivider(startPadding = 56.dp)
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    iconTint = colors.danger,
                    title = "Clear Release Cache",
                    subtitle = "Remove saved release history entries",
                    onClick = onClearReleaseCache
                )
                IosDivider(startPadding = 56.dp)
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    iconTint = colors.danger,
                    title = "Clear Download History",
                    subtitle = "Removes finished & failed list records",
                    onClick = onClearDownloadHistory
                )
            }
        }

        // Device & Permissions Info
        item(key = "settings_device") {
            IosSectionHeader(title = "Device & Permissions")
            IosCard(contentPadding = 0.dp) {
                SettingsInfoRow(
                    icon = Icons.Rounded.Memory,
                    iconTint = colors.indigo,
                    title = "CPU Architecture",
                    value = deviceInfo.supportedAbis.joinToString(", "),
                    monoValue = true
                )
                IosDivider(startPadding = 56.dp)
                SettingsInfoRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    iconTint = colors.accent,
                    title = "Android Version",
                    value = "Android ${deviceInfo.androidVersion} (API ${deviceInfo.sdkInt})"
                )
                IosDivider(startPadding = 56.dp)
                SettingsActionRow(
                    icon = if (canInstallApks) Icons.Rounded.CheckCircle else Icons.Rounded.InstallMobile,
                    iconTint = if (canInstallApks) colors.success else colors.warning,
                    title = "Install Unknown Apps",
                    subtitle = if (canInstallApks) "Allowed for FetchUp" else "Tap to grant permission",
                    onClick = { ApkInstaller.openInstallPermissionSettings(context) }
                )
            }
        }

        // About
        item(key = "settings_about") {
            val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
            val certFingerprint = remember(context) { ApkInstaller.getInstalledSigningCertFingerprint(context) }
            IosSectionHeader(title = "About")
            IosCard(contentPadding = 0.dp) {
                SettingsInfoRow(
                    icon = Icons.Rounded.Security,
                    iconTint = colors.success,
                    title = "Application ID",
                    value = BuildConfig.APPLICATION_ID,
                    monoValue = true
                )
                if (!certFingerprint.isNullOrBlank()) {
                    IosDivider(startPadding = 56.dp)
                    SettingsActionRow(
                        icon = Icons.Rounded.Security,
                        iconTint = colors.indigo,
                        title = "Signing Key (SHA-256)",
                        subtitle = FormattingUtils.shortSha(certFingerprint),
                        onClick = {
                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(certFingerprint))
                        }
                    )
                }
                IosDivider(startPadding = 56.dp)
                SettingsActionRow(
                    icon = Icons.Rounded.Code,
                    iconTint = colors.accent,
                    title = "Official Repository",
                    subtitle = BuildConfig.SELF_UPDATE_REPO,
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/${BuildConfig.SELF_UPDATE_REPO}"))
                            )
                        }
                    }
                )
            }
        }

        // Clean version footer
        item(key = "settings_footer") {
            Text(
                text = "FetchUp v${BuildConfig.VERSION_NAME} · Built with Kotlin & Compose",
                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                color = colors.labelTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp)
            )
        }
    }
}

@Composable
private fun StorageLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = FetchUpTheme.colors.labelSecondary
        )
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = FetchUpTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, iconTint)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.labelPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.labelSecondary
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = colors.success,
                uncheckedThumbColor = Color.White,
                uncheckedTrackColor = colors.separator
            )
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = FetchUpTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, iconTint)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.labelPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.labelSecondary
            )
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = colors.labelTertiary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String,
    monoValue: Boolean = false
) {
    val colors = FetchUpTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingsIconBadge(icon, iconTint)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.labelPrimary
            )
            Text(
                text = value,
                style = if (monoValue) {
                    MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily)
                } else {
                    MaterialTheme.typography.bodySmall
                },
                color = colors.labelSecondary
            )
        }
    }
}
