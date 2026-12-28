package com.tombytee.fetchup.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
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

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    deviceInfo: DeviceInfo,
    storageInfo: StorageInfo,
    updateState: UpdateCheckState,
    canInstallApks: Boolean,
    statusMessage: String?,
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
    onRefreshStorage: () -> Unit
) {
    val colors = FetchUpTheme.colors
    val context = LocalContext.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = 112.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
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

        if (statusMessage != null) {
            item {
                IosCard(
                    containerColor = colors.accentSoft,
                    border = null,
                    contentPadding = 12.dp
                ) {
                    Text(
                        text = statusMessage,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.accent
                    )
                }
            }
        }

        // Appearance (iOS Segmented Theme Picker)
        item {
            IosSectionHeader(title = "Appearance")
            IosCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardSecondary)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val options = listOf(
                        Triple(ThemeMode.SYSTEM, "System", Icons.Rounded.SettingsBrightness),
                        Triple(ThemeMode.LIGHT, "Light", Icons.Rounded.LightMode),
                        Triple(ThemeMode.DARK, "Dark", Icons.Rounded.DarkMode)
                    )
                    options.forEach { (mode, label, icon) ->
                        val selected = preferences.themeMode == mode
                        val bg by animateColorAsState(
                            targetValue = if (selected) colors.card else Color.Transparent,
                            label = "theme_seg_${mode.name}"
                        )
                        val fg by animateColorAsState(
                            targetValue = if (selected) colors.accent else colors.labelSecondary,
                            label = "theme_fg_${mode.name}"
                        )
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .background(bg)
                                .clickable { onThemeModeChange(mode) }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                ),
                                color = fg
                            )
                        }
                    }
                }
            }
        }

        // App Updates
        item {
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
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
                IosDivider(startPadding = 54.dp)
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
        item {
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
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = colors.labelPrimary
                        )
                        Text(
                            text = "Run up to ${preferences.maxConcurrentDownloads} transfers at once",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.labelSecondary
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.cardSecondary)
                    ) {
                        IconButton(
                            onClick = { onMaxConcurrentChange((preferences.maxConcurrentDownloads - 1).coerceAtLeast(1)) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = colors.accent, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = preferences.maxConcurrentDownloads.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.labelPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                        IconButton(
                            onClick = { onMaxConcurrentChange((preferences.maxConcurrentDownloads + 1).coerceAtMost(5)) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = colors.accent, modifier = Modifier.size(16.dp))
                        }
                    }
                }
                IosDivider(startPadding = 54.dp)
                SettingsToggleRow(
                    icon = Icons.Rounded.Wifi,
                    iconTint = colors.teal,
                    title = "Wi-Fi Only Downloads",
                    subtitle = "Prevent large APK downloads on cellular data",
                    checked = preferences.wifiOnlyDownloads,
                    onCheckedChange = onWifiOnlyChange
                )
                IosDivider(startPadding = 54.dp)
                SettingsToggleRow(
                    icon = Icons.Rounded.InstallMobile,
                    iconTint = colors.success,
                    title = "Auto-Open Installer",
                    subtitle = "Launch Android installer when APK completes",
                    checked = preferences.autoOpenInstaller,
                    onCheckedChange = onAutoOpenInstallerChange
                )
                IosDivider(startPadding = 54.dp)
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

        // Storage Information
        item {
            IosSectionHeader(
                title = "Storage",
                trailing = {
                    Text(
                        text = "Refresh",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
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
                                text = "${FormattingUtils.formatBytes(storageInfo.downloadedFilesBytes)} used by downloads",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = colors.labelPrimary
                            )
                            Text(
                                text = "${storageInfo.downloadedFileCount} file(s) · ${
                                    FormattingUtils.formatBytes(storageInfo.deviceFreeBytes)
                                } free on device",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.labelSecondary
                            )
                        }
                    }
                    if (storageInfo.deviceTotalBytes > 0L) {
                        val usedFraction = ((storageInfo.deviceTotalBytes - storageInfo.deviceFreeBytes).toFloat() /
                            storageInfo.deviceTotalBytes.toFloat()).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { usedFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = colors.accent,
                            trackColor = colors.cardSecondary,
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
                IosDivider(startPadding = 54.dp)
                SettingsActionRow(
                    icon = Icons.Rounded.CleaningServices,
                    iconTint = colors.warning,
                    title = "Clear Partial Downloads",
                    subtitle = FormattingUtils.formatBytes(storageInfo.partialFilesBytes),
                    onClick = onClearPartialFiles
                )
                IosDivider(startPadding = 54.dp)
                SettingsActionRow(
                    icon = Icons.Rounded.DeleteSweep,
                    iconTint = colors.danger,
                    title = "Clear Release Cache",
                    subtitle = "Remove saved release history entries",
                    onClick = onClearReleaseCache
                )
                IosDivider(startPadding = 54.dp)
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
        item {
            IosSectionHeader(title = "Device & Permissions")
            IosCard(contentPadding = 0.dp) {
                SettingsInfoRow(
                    icon = Icons.Rounded.Memory,
                    iconTint = colors.indigo,
                    title = "CPU Architecture",
                    value = deviceInfo.supportedAbis.joinToString(", ")
                )
                IosDivider(startPadding = 54.dp)
                SettingsInfoRow(
                    icon = Icons.Rounded.PhoneAndroid,
                    iconTint = colors.accent,
                    title = "Android Version",
                    value = "Android ${deviceInfo.androidVersion} (API ${deviceInfo.sdkInt})"
                )
                IosDivider(startPadding = 54.dp)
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
        item {
            IosSectionHeader(title = "About")
            IosCard(contentPadding = 0.dp) {
                SettingsInfoRow(
                    icon = Icons.Rounded.Security,
                    iconTint = colors.success,
                    title = "Application ID",
                    value = BuildConfig.APPLICATION_ID
                )
                IosDivider(startPadding = 54.dp)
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
    }
}

@Composable
private fun SettingsIconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(tint.copy(alpha = 0.16f)),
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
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
    value: String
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
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                color = colors.labelPrimary
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall,
                color = colors.labelSecondary
            )
        }
    }
}
