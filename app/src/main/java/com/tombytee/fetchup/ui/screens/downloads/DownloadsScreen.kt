package com.tombytee.fetchup.ui.screens.downloads

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.ChecksumStatus
import com.tombytee.fetchup.domain.model.DownloadItem
import com.tombytee.fetchup.domain.model.DownloadStatus
import com.tombytee.fetchup.ui.components.ArchBadge
import com.tombytee.fetchup.ui.components.ChecksumStatusBadge
import com.tombytee.fetchup.ui.components.EmptyStateCard
import com.tombytee.fetchup.ui.components.FileTypeBadge
import com.tombytee.fetchup.ui.components.IosCard
import com.tombytee.fetchup.ui.components.IosSectionHeader
import com.tombytee.fetchup.ui.components.PillBadge
import com.tombytee.fetchup.ui.theme.FetchUpTheme
import com.tombytee.fetchup.ui.theme.tabular

@Composable
fun DownloadsScreen(
    downloads: List<DownloadItem>,
    listState: LazyListState = rememberLazyListState(),
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onCancel: (String) -> Unit,
    onRetry: (String) -> Unit,
    onDelete: (String) -> Unit,
    onInstallOrOpen: (DownloadItem) -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onClearHistory: () -> Unit,
    onGoHome: () -> Unit
) {
    val colors = FetchUpTheme.colors
    var itemToDelete by remember { mutableStateOf<DownloadItem?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val activeItems = remember(downloads) {
        downloads.filter {
            it.status == DownloadStatus.DOWNLOADING ||
                it.status == DownloadStatus.QUEUED ||
                it.status == DownloadStatus.PAUSED ||
                it.status == DownloadStatus.VERIFYING
        }
    }
    val historyItems = remember(downloads) {
        downloads.filter {
            it.status == DownloadStatus.COMPLETED ||
                it.status == DownloadStatus.FAILED ||
                it.status == DownloadStatus.CANCELLED
        }
    }

    val hasRunning = activeItems.any { it.status == DownloadStatus.DOWNLOADING || it.status == DownloadStatus.QUEUED }
    val hasPaused = activeItems.any { it.status == DownloadStatus.PAUSED }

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
        item(key = "dl_header") {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Downloads",
                            style = MaterialTheme.typography.displayLarge,
                            color = colors.labelPrimary
                        )
                        val totalSpeed = activeItems
                            .filter { it.status == DownloadStatus.DOWNLOADING }
                            .sumOf { it.speedBytesPerSec }
                        Text(
                            text = when {
                                totalSpeed > 0L -> "${activeItems.size} active · ${FormattingUtils.formatSpeed(totalSpeed)}"
                                activeItems.isNotEmpty() -> "${activeItems.size} active or paused"
                                downloads.isNotEmpty() -> "${historyItems.size} in history"
                                else -> "Manage APKs & release files"
                            },
                            style = MaterialTheme.typography.bodyMedium.tabular(),
                            color = colors.labelSecondary
                        )
                    }

                    if (hasRunning) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.card)
                                .border(0.75.dp, colors.cardBorder, RoundedCornerShape(50))
                                .clickable(onClick = onPauseAll)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Pause All",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        }
                    } else if (hasPaused) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accentSoft)
                                .border(0.75.dp, colors.accent.copy(alpha = 0.25f), RoundedCornerShape(50))
                                .clickable(onClick = onResumeAll)
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Resume All",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }

        if (downloads.isEmpty()) {
            item(key = "dl_empty") {
                Spacer(modifier = Modifier.height(10.dp))
                EmptyStateCard(
                    icon = Icons.Rounded.DownloadDone,
                    title = "No downloads yet",
                    subtitle = "Fetch any GitHub release from Home to download compatible APKs with live speed, pause/resume, and SHA-256 verification.",
                    actionText = "Browse Releases",
                    onAction = onGoHome
                )
            }
        } else {
            if (activeItems.isNotEmpty()) {
                item(key = "dl_active_header") {
                    IosSectionHeader(title = "Active (${activeItems.size})")
                }
                items(activeItems, key = { it.id }) { item ->
                    DownloadCard(
                        modifier = Modifier.animateItem(),
                        item = item,
                        onPause = { onPause(item.id) },
                        onResume = { onResume(item.id) },
                        onCancel = { onCancel(item.id) },
                        onRetry = { onRetry(item.id) },
                        onDelete = { itemToDelete = item },
                        onInstallOrOpen = { onInstallOrOpen(item) }
                    )
                }
            }

            if (historyItems.isNotEmpty()) {
                item(key = "dl_history_header") {
                    IosSectionHeader(
                        title = "History (${historyItems.size})",
                        trailing = {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = colors.danger,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showClearDialog = true }
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    )
                }
                items(historyItems, key = { it.id }) { item ->
                    DownloadCard(
                        modifier = Modifier.animateItem(),
                        item = item,
                        onPause = { onPause(item.id) },
                        onResume = { onResume(item.id) },
                        onCancel = { onCancel(item.id) },
                        onRetry = { onRetry(item.id) },
                        onDelete = { itemToDelete = item },
                        onInstallOrOpen = { onInstallOrOpen(item) }
                    )
                }
            }
        }
    }

    if (itemToDelete != null) {
        val target = itemToDelete!!
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            containerColor = colors.card,
            title = { Text("Remove Download?", color = colors.labelPrimary) },
            text = {
                Text(
                    text = "This removes \"${target.fileName}\" from your history and deletes the downloaded file from FetchUp storage.",
                    color = colors.labelSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(target.id)
                        itemToDelete = null
                    }
                ) {
                    Text("Delete", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { itemToDelete = null }) {
                    Text("Cancel", color = colors.labelSecondary)
                }
            }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = colors.card,
            title = { Text("Clear Download History?", color = colors.labelPrimary) },
            text = {
                Text(
                    text = "Finished and failed entries will be cleared from the list. Downloaded files remain in storage until deleted individually.",
                    color = colors.labelSecondary
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    }
                ) {
                    Text("Clear", color = colors.danger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text("Cancel", color = colors.labelSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DownloadCard(
    item: DownloadItem,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onDelete: () -> Unit,
    onInstallOrOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FetchUpTheme.colors
    val isCorrupted = item.checksumStatus == ChecksumStatus.MISMATCH
    val accentTint = when (item.status) {
        DownloadStatus.COMPLETED -> colors.success
        DownloadStatus.FAILED -> colors.danger
        DownloadStatus.PAUSED -> colors.warning
        DownloadStatus.CANCELLED -> colors.labelTertiary
        else -> colors.accent
    }

    val pulseAlpha = if (item.status == DownloadStatus.DOWNLOADING) {
        val transition = rememberInfiniteTransition(label = "dl_pulse")
        transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.35f,
            animationSpec = infiniteRepeatable(tween(750), RepeatMode.Reverse),
            label = "dl_pulse_alpha"
        ).value
    } else 1f

    IosCard(
        modifier = modifier.animateContentSize(),
        border = if (isCorrupted) {
            BorderStroke(1.dp, colors.danger.copy(alpha = 0.42f))
        } else {
            BorderStroke(0.75.dp, colors.cardBorder)
        },
        contentPadding = 14.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentTint.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when {
                        item.status == DownloadStatus.VERIFYING -> Icons.Rounded.Shield
                        item.status == DownloadStatus.FAILED -> Icons.Rounded.ErrorOutline
                        item.fileType == AssetFileType.APK -> Icons.Rounded.Android
                        else -> Icons.Rounded.Download
                    },
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.fileName,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${item.repoFullName} · ${item.releaseTag}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.labelSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accentTint.copy(alpha = 0.14f))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (item.status == DownloadStatus.DOWNLOADING) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .alpha(pulseAlpha)
                            .clip(CircleShape)
                            .background(accentTint)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = when (item.status) {
                        DownloadStatus.DOWNLOADING -> "${item.progressPercent}%"
                        DownloadStatus.QUEUED -> "Queued"
                        DownloadStatus.PAUSED -> "Paused"
                        DownloadStatus.VERIFYING -> "Verifying"
                        DownloadStatus.COMPLETED -> "Done"
                        DownloadStatus.FAILED -> if (isCorrupted) "Rejected" else "Failed"
                        DownloadStatus.CANCELLED -> "Cancelled"
                    },
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = accentTint
                )
            }
        }

        Spacer(modifier = Modifier.height(9.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FileTypeBadge(item.fileType)
            ArchBadge(item.architecture)
            if (item.isSelfUpdate) {
                PillBadge(
                    text = "App Update",
                    backgroundColor = colors.indigo.copy(alpha = 0.14f),
                    contentColor = colors.indigo
                )
            }
            ChecksumStatusBadge(item.checksumStatus)
        }

        if (item.status == DownloadStatus.DOWNLOADING ||
            item.status == DownloadStatus.QUEUED ||
            item.status == DownloadStatus.PAUSED ||
            item.status == DownloadStatus.VERIFYING
        ) {
            val smoothProgress by animateFloatAsState(
                targetValue = item.progressFraction,
                animationSpec = tween(260),
                label = "dl_progress_${item.id}"
            )
            Spacer(modifier = Modifier.height(10.dp))
            if (item.status == DownloadStatus.VERIFYING || (item.status == DownloadStatus.DOWNLOADING && item.totalBytes <= 0L)) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accentTint,
                    trackColor = colors.cardSecondary,
                    strokeCap = StrokeCap.Round
                )
            } else {
                LinearProgressIndicator(
                    progress = { smoothProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accentTint,
                    trackColor = colors.cardSecondary,
                    strokeCap = StrokeCap.Round
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${FormattingUtils.formatBytes(item.downloadedBytes)} / ${
                        if (item.totalBytes > 0L) FormattingUtils.formatBytes(item.totalBytes) else "…"
                    }",
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.labelSecondary
                )
                Text(
                    text = when (item.status) {
                        DownloadStatus.DOWNLOADING -> {
                            val eta = FormattingUtils.formatEta(item.etaSeconds)
                            val speed = FormattingUtils.formatSpeed(item.speedBytesPerSec)
                            if (eta.isNotEmpty()) "$speed · $eta" else speed
                        }
                        DownloadStatus.VERIFYING -> "Checking SHA-256…"
                        DownloadStatus.PAUSED -> "Tap resume to continue"
                        else -> "Waiting in queue…"
                    },
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.labelSecondary
                )
            }
        }

        if (!item.errorMessage.isNullOrBlank() && item.status == DownloadStatus.FAILED) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = item.errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = colors.danger
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = if (item.status == DownloadStatus.COMPLETED) {
                    "${FormattingUtils.formatBytes(item.totalBytes)} · ${
                        FormattingUtils.formatRelativeMillis(item.completedAt ?: item.updatedAt)
                    }"
                } else {
                    FormattingUtils.formatRelativeMillis(item.updatedAt)
                },
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colors.labelTertiary
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                when (item.status) {
                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED -> {
                        CompactPillAction(
                            icon = Icons.Rounded.Pause,
                            label = "Pause",
                            bg = colors.warningSoft,
                            fg = colors.warning,
                            onClick = onPause
                        )
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.dangerSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = "Cancel",
                                tint = colors.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DownloadStatus.PAUSED -> {
                        CompactPillAction(
                            icon = Icons.Rounded.PlayArrow,
                            label = "Resume",
                            bg = colors.accentSoft,
                            fg = colors.accent,
                            onClick = onResume
                        )
                        IconButton(
                            onClick = onCancel,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.dangerSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cancel,
                                contentDescription = "Cancel",
                                tint = colors.danger,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DownloadStatus.FAILED, DownloadStatus.CANCELLED -> {
                        CompactPillAction(
                            icon = Icons.Rounded.Refresh,
                            label = "Retry",
                            bg = colors.accentSoft,
                            fg = colors.accent,
                            onClick = onRetry
                        )
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.cardSecondary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = colors.labelSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DownloadStatus.COMPLETED -> {
                        if (!isCorrupted) {
                            CompactPillAction(
                                icon = if (item.fileType == AssetFileType.APK) Icons.Rounded.InstallMobile else Icons.Rounded.OpenInNew,
                                label = if (item.fileType == AssetFileType.APK) "Install" else "Open",
                                bg = if (item.fileType == AssetFileType.APK) colors.successSoft else colors.accentSoft,
                                fg = if (item.fileType == AssetFileType.APK) colors.success else colors.accent,
                                onClick = onInstallOrOpen
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(colors.cardSecondary)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete",
                                tint = colors.labelSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    DownloadStatus.VERIFYING -> Unit
                }
            }
        }
    }
}

@Composable
private fun CompactPillAction(
    icon: ImageVector,
    label: String,
    bg: Color,
    fg: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = fg, modifier = Modifier.size(15.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = fg
        )
    }
}
