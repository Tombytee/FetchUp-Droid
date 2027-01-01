package com.tombytee.fetchup.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.DownloadItem
import com.tombytee.fetchup.domain.model.DownloadStatus
import com.tombytee.fetchup.domain.model.UpdateCheckState
import com.tombytee.fetchup.ui.theme.FetchUpTheme
import com.tombytee.fetchup.ui.theme.JetBrainsMonoFamily
import com.tombytee.fetchup.ui.theme.tabular

@Composable
fun UpdateBottomSheet(
    update: UpdateCheckState.UpdateAvailable,
    activeDownload: DownloadItem?,
    onDownloadUpdate: () -> Unit,
    onInstallUpdate: (DownloadItem) -> Unit,
    onDismiss: () -> Unit,
    onSkipVersion: () -> Unit
) {
    val colors = FetchUpTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.linearGradient(listOf(colors.accent, colors.indigo))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SystemUpdate,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Update Available",
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.labelPrimary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "v${update.currentVersion}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.labelSecondary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier
                                .padding(horizontal = 6.dp)
                                .size(14.dp)
                        )
                        Text(
                            text = update.release.tagName,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(colors.cardSecondary)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = colors.labelSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Package & SHA-256 summary card
            IosCard(contentPadding = 14.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = update.apkAsset.asset.name,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.labelPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ArchBadge(update.apkAsset.architecture)
                            PillBadge(
                                text = FormattingUtils.formatBytes(update.apkAsset.asset.sizeBytes),
                                backgroundColor = colors.cardSecondary,
                                contentColor = colors.labelSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                IosDivider()
                Spacer(modifier = Modifier.height(10.dp))

                if (!update.expectedSha256.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.success,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SHA-256 verification enabled",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.success
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = FormattingUtils.shortSha(update.expectedSha256),
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFamily),
                        color = colors.labelSecondary
                    )
                } else if (!update.checksumAssetUrl.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "SHA-256 checksum will be fetched & verified after download",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent
                        )
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "No SHA-256 checksum published for this release",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.warning
                        )
                    }
                }
            }

            // Changelog card
            IosSectionHeader(title = "What's New")
            IosCard(
                modifier = Modifier.heightIn(max = 220.dp),
                contentPadding = 14.dp
            ) {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    MarkdownReleaseNotes(markdown = update.release.body)
                }
            }

            // Live progress / status area
            if (activeDownload != null) {
                IosCard(contentPadding = 14.dp) {
                    when (activeDownload.status) {
                        DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING -> {
                            val animatedProgress by animateFloatAsState(
                                targetValue = activeDownload.progressFraction,
                                animationSpec = tween(durationMillis = 280),
                                label = "update_sheet_progress"
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (activeDownload.status == DownloadStatus.QUEUED) "Preparing download…" else "Downloading update…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.labelPrimary
                                )
                                Text(
                                    text = "${activeDownload.progressPercent}%",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = colors.accent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = colors.accent,
                                trackColor = colors.cardSecondary,
                                strokeCap = StrokeCap.Round
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${FormattingUtils.formatBytes(activeDownload.downloadedBytes)} / ${
                                    FormattingUtils.formatBytes(activeDownload.totalBytes)
                                } · ${FormattingUtils.formatSpeed(activeDownload.speedBytesPerSec)}",
                                style = MaterialTheme.typography.bodySmall.tabular(),
                                color = colors.labelSecondary
                            )
                        }
                        DownloadStatus.VERIFYING -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Verifying SHA-256 integrity…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.accent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = colors.accent,
                                trackColor = colors.cardSecondary
                            )
                        }
                        DownloadStatus.COMPLETED -> {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = if (activeDownload.checksumStatus == ChecksumStatus.VERIFIED) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.WarningAmber
                                    },
                                    contentDescription = null,
                                    tint = if (activeDownload.checksumStatus == ChecksumStatus.VERIFIED) {
                                        colors.success
                                    } else {
                                        colors.warning
                                    },
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (activeDownload.checksumStatus == ChecksumStatus.VERIFIED) {
                                        "Verified & ready to install"
                                    } else {
                                        "Downloaded · Ready to install"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (activeDownload.checksumStatus == ChecksumStatus.VERIFIED) {
                                        colors.success
                                    } else {
                                        colors.labelPrimary
                                    }
                                )
                            }
                        }
                        DownloadStatus.FAILED -> {
                            Row(verticalAlignment = Alignment.Top) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = colors.danger,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = activeDownload.errorMessage ?: "Update download failed.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.danger
                                )
                            }
                        }
                        else -> Unit
                    }
                }
            }

            // Action button
            val buttonModifier = Modifier.fillMaxWidth()
            when (activeDownload?.status) {
                DownloadStatus.COMPLETED -> {
                    IosPrimaryButton(
                        text = "Install Update",
                        icon = Icons.Rounded.InstallMobile,
                        containerColor = colors.success,
                        onClick = { onInstallUpdate(activeDownload) },
                        modifier = buttonModifier
                    )
                }
                DownloadStatus.QUEUED, DownloadStatus.DOWNLOADING, DownloadStatus.VERIFYING -> {
                    IosPrimaryButton(
                        text = if (activeDownload.status == DownloadStatus.VERIFYING) "Verifying…" else "Downloading (${activeDownload.progressPercent}%)",
                        enabled = false,
                        onClick = {},
                        modifier = buttonModifier
                    )
                }
                DownloadStatus.FAILED -> {
                    IosPrimaryButton(
                        text = "Retry Download",
                        icon = Icons.Rounded.Download,
                        onClick = onDownloadUpdate,
                        modifier = buttonModifier
                    )
                }
                else -> {
                    IosPrimaryButton(
                        text = "Download & Update",
                        icon = Icons.Rounded.Download,
                        onClick = onDownloadUpdate,
                        modifier = buttonModifier
                    )
                }
            }

            if (activeDownload == null || activeDownload.status == DownloadStatus.FAILED) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(onClick = onSkipVersion) {
                        Text(
                            text = "Remind me later",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.labelSecondary
                        )
                    }
                }
            }
        }
    }
}
