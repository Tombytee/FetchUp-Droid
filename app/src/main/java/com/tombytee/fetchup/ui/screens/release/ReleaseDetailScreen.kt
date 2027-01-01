package com.tombytee.fetchup.ui.screens.release

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.ArrowBackIosNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.AssetFileType
import com.tombytee.fetchup.domain.model.ClassifiedAsset
import com.tombytee.fetchup.domain.model.ClassifiedRelease
import com.tombytee.fetchup.domain.model.DownloadItem
import com.tombytee.fetchup.domain.model.DownloadStatus
import com.tombytee.fetchup.domain.model.GitHubRelease
import com.tombytee.fetchup.ui.components.ArchBadge
import com.tombytee.fetchup.ui.components.CompatibilityBadge
import com.tombytee.fetchup.ui.components.FileTypeBadge
import com.tombytee.fetchup.ui.components.IosCard
import com.tombytee.fetchup.ui.components.IosPrimaryButton
import com.tombytee.fetchup.ui.components.IosSectionHeader
import com.tombytee.fetchup.ui.components.MarkdownReleaseNotes
import com.tombytee.fetchup.ui.components.PillBadge
import com.tombytee.fetchup.ui.components.RepoAvatar
import com.tombytee.fetchup.ui.theme.FetchUpTheme
import com.tombytee.fetchup.ui.theme.JetBrainsMonoFamily
import com.tombytee.fetchup.ui.theme.tabular

private enum class AssetFilter(val label: String) {
    ALL("All"),
    APKS("APKs"),
    OTHER("Other")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReleaseDetailScreen(
    classifiedRelease: ClassifiedRelease,
    availableReleases: List<GitHubRelease>,
    downloadsByUrl: Map<String, DownloadItem>,
    isSwitchingRelease: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSelectReleaseTag: (String) -> Unit,
    onDownloadAsset: (ClassifiedAsset) -> Unit,
    onPauseDownload: (String) -> Unit,
    onResumeDownload: (String) -> Unit,
    onInstallOrOpen: (DownloadItem) -> Unit
) {
    val colors = FetchUpTheme.colors
    val context = LocalContext.current
    val release = classifiedRelease.release
    val recommended = classifiedRelease.recommendedApk

    var selectedFilter by remember { mutableStateOf(AssetFilter.ALL) }
    // Keyed on release.id so switching tags cleanly collapses long notes
    var notesExpanded by remember(release.id) { mutableStateOf(false) }

    val filteredAssets = remember(classifiedRelease, selectedFilter) {
        when (selectedFilter) {
            AssetFilter.ALL -> classifiedRelease.assets
            AssetFilter.APKS -> classifiedRelease.assets.filter {
                it.fileType == AssetFileType.APK || it.fileType == AssetFileType.APKS || it.fileType == AssetFileType.AAB
            }
            AssetFilter.OTHER -> classifiedRelease.assets.filter {
                it.fileType != AssetFileType.APK && it.fileType != AssetFileType.APKS && it.fileType != AssetFileType.AAB
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentPadding = PaddingValues(
            start = 18.dp,
            end = 18.dp,
            top = 12.dp,
            bottom = 124.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top navigation bar
        item(key = "release_topbar") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.card)
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBackIosNew,
                        contentDescription = "Back",
                        tint = colors.accent,
                        modifier = Modifier.size(17.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = release.repoFullName,
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.labelPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.card)
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                ) {
                    if (isSwitchingRelease) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = colors.accent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Refresh",
                            tint = colors.accent,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(7.dp))
                IconButton(
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(release.htmlUrl)))
                        }
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(colors.card)
                        .border(0.75.dp, colors.cardBorder, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenInBrowser,
                        contentDescription = "Open in Browser",
                        tint = colors.accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Release Hero Card
        item(key = "release_hero") {
            IosCard(contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RepoAvatar(owner = release.owner, avatarUrl = release.avatarUrl, size = 52.dp)
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = release.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.labelPrimary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.accentSoft)
                                    .padding(horizontal = 8.dp, vertical = 3.5.dp)
                            ) {
                                Text(
                                    text = release.tagName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.5.sp
                                    ),
                                    color = colors.accent,
                                    maxLines = 1
                                )
                            }
                            if (release.isPrerelease) {
                                PillBadge(
                                    text = "Pre-release",
                                    backgroundColor = colors.warningSoft,
                                    contentColor = colors.warning
                                )
                            }
                            PillBadge(
                                text = FormattingUtils.formatRelativeIso(release.publishedAt),
                                backgroundColor = colors.cardSecondary,
                                contentColor = colors.labelSecondary
                            )
                        }
                    }
                }

                // Version switcher pills
                if (availableReleases.size > 1) {
                    Spacer(modifier = Modifier.height(14.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(availableReleases.take(12), key = { it.id }) { candidate ->
                            val isSelected = candidate.tagName == release.tagName
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) colors.accent else colors.cardSecondary)
                                    .clickable(enabled = !isSwitchingRelease) {
                                        if (!isSelected) onSelectReleaseTag(candidate.tagName)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = candidate.tagName,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    color = if (isSelected) Color.White else colors.labelSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Smart Recommended APK Spotlight
        if (recommended != null) {
            item(key = "release_recommended") {
                val active = downloadsByUrl[recommended.asset.downloadUrl]
                IosCard(
                    containerColor = colors.card,
                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.36f)),
                    contentPadding = 16.dp
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Brush.linearGradient(listOf(colors.success, colors.teal))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Verified,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RECOMMENDED FOR THIS DEVICE",
                                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.5.sp),
                                color = colors.success
                            )
                            Text(
                                text = recommended.asset.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.labelPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ArchBadge(recommended.architecture)
                                PillBadge(
                                    text = FormattingUtils.formatBytes(recommended.asset.sizeBytes),
                                    backgroundColor = colors.cardSecondary,
                                    contentColor = colors.labelSecondary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    when (active?.status) {
                        DownloadStatus.COMPLETED -> {
                            IosPrimaryButton(
                                text = "Install APK",
                                icon = Icons.Rounded.InstallMobile,
                                containerColor = colors.success,
                                onClick = { onInstallOrOpen(active) },
                                modifier = Modifier.fillMaxWidth(),
                                height = 46.dp
                            )
                        }
                        DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.VERIFYING -> {
                            val smoothProgress by animateFloatAsState(
                                targetValue = active.progressFraction,
                                animationSpec = tween(260),
                                label = "spot_progress"
                            )
                            Column {
                                LinearProgressIndicator(
                                    progress = { smoothProgress },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = colors.success,
                                    trackColor = colors.cardSecondary,
                                    strokeCap = StrokeCap.Round
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (active.status == DownloadStatus.VERIFYING) {
                                            "Verifying SHA-256…"
                                        } else {
                                            "${active.progressPercent}% · ${FormattingUtils.formatSpeed(active.speedBytesPerSec)}"
                                        },
                                        style = MaterialTheme.typography.bodySmall.tabular(),
                                        color = colors.labelSecondary
                                    )
                                    Text(
                                        text = "Pause",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { onPauseDownload(active.id) }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        DownloadStatus.PAUSED -> {
                            IosPrimaryButton(
                                text = "Resume Download (${active.progressPercent}%)",
                                icon = Icons.Rounded.PlayArrow,
                                containerColor = colors.accent,
                                onClick = { onResumeDownload(active.id) },
                                modifier = Modifier.fillMaxWidth(),
                                height = 46.dp
                            )
                        }
                        else -> {
                            IosPrimaryButton(
                                text = "Download ${recommended.architecture.shortLabel} APK",
                                icon = Icons.Rounded.Download,
                                containerColor = colors.success,
                                onClick = { onDownloadAsset(recommended) },
                                modifier = Modifier.fillMaxWidth(),
                                height = 46.dp
                            )
                        }
                    }
                }
            }
        }

        // Release Notes
        item(key = "release_notes") {
            IosSectionHeader(
                title = "Release Notes",
                trailing = {
                    if (release.body.lines().size > 6) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { notesExpanded = !notesExpanded }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (notesExpanded) "Show Less" else "Read More",
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.accent
                            )
                            Icon(
                                imageVector = if (notesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                contentDescription = null,
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            )
            IosCard(contentPadding = 14.dp) {
                AnimatedContent(targetState = notesExpanded, label = "notes_expand") { expanded ->
                    MarkdownReleaseNotes(
                        markdown = release.body,
                        maxBlocks = if (expanded) Int.MAX_VALUE else 6
                    )
                }
            }
        }

        // Assets Filter Header
        item(key = "release_assets_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IosSectionHeader(
                    title = "Assets (${classifiedRelease.assets.size})",
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssetFilter.entries.forEach { filter ->
                        val active = filter == selectedFilter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (active) colors.accent else colors.card)
                                .border(
                                    width = 0.75.dp,
                                    color = if (active) Color.Transparent else colors.cardBorder,
                                    shape = RoundedCornerShape(50)
                                )
                                .clickable { selectedFilter = filter }
                                .padding(horizontal = 12.dp, vertical = 5.5.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else colors.labelSecondary
                            )
                        }
                    }
                }
            }
        }

        // Asset List
        if (filteredAssets.isEmpty()) {
            item(key = "release_assets_empty") {
                IosCard(contentPadding = 20.dp) {
                    Text(
                        text = if (classifiedRelease.assets.isEmpty()) {
                            "This release doesn't include downloadable assets."
                        } else {
                            "No assets match the selected filter."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.labelSecondary
                    )
                }
            }
        } else {
            items(filteredAssets, key = { it.asset.id }) { classified ->
                AssetRowCard(
                    modifier = Modifier.animateItem(),
                    classified = classified,
                    downloadItem = downloadsByUrl[classified.asset.downloadUrl],
                    onDownload = { onDownloadAsset(classified) },
                    onPause = { id -> onPauseDownload(id) },
                    onResume = { id -> onResumeDownload(id) },
                    onInstallOrOpen = onInstallOrOpen
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssetRowCard(
    classified: ClassifiedAsset,
    downloadItem: DownloadItem?,
    onDownload: () -> Unit,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onInstallOrOpen: (DownloadItem) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = FetchUpTheme.colors
    val asset = classified.asset
    val hasSha = !classified.expectedSha256.isNullOrBlank() || !classified.associatedChecksumUrl.isNullOrBlank()

    IosCard(modifier = modifier, contentPadding = 14.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (classified.fileType == AssetFileType.APK) colors.accentSoft else colors.cardSecondary
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (classified.fileType) {
                        AssetFileType.APK, AssetFileType.APKS, AssetFileType.AAB -> Icons.Rounded.Android
                        AssetFileType.CHECKSUM -> Icons.Rounded.Shield
                        else -> Icons.Rounded.Download
                    },
                    contentDescription = null,
                    tint = if (classified.fileType == AssetFileType.APK) colors.accent else colors.labelSecondary,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = asset.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = colors.labelPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(5.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FileTypeBadge(classified.fileType)
                    ArchBadge(classified.architecture)
                    if (classified.fileType == AssetFileType.APK) {
                        CompatibilityBadge(classified.compatibilityRank)
                    }
                    if (classified.isDebugBuild) {
                        PillBadge(
                            text = "Debug",
                            backgroundColor = colors.warningSoft,
                            contentColor = colors.warning
                        )
                    }
                    if (hasSha && classified.fileType != AssetFileType.CHECKSUM) {
                        PillBadge(
                            text = "SHA-256",
                            backgroundColor = colors.successSoft,
                            contentColor = colors.success,
                            icon = Icons.Rounded.Shield
                        )
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = buildString {
                        append(FormattingUtils.formatBytes(asset.sizeBytes))
                        if (asset.downloadCount > 0L) {
                            append(" · ${FormattingUtils.formatCount(asset.downloadCount)} downloads")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = colors.labelSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))

            when (downloadItem?.status) {
                DownloadStatus.COMPLETED -> {
                    IconButton(
                        onClick = { onInstallOrOpen(downloadItem) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.successSoft)
                    ) {
                        Icon(
                            imageVector = if (classified.fileType == AssetFileType.APK) {
                                Icons.Rounded.InstallMobile
                            } else {
                                Icons.Rounded.CheckCircle
                            },
                            contentDescription = "Install or open",
                            tint = colors.success,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED, DownloadStatus.VERIFYING -> {
                    IconButton(
                        onClick = { onPause(downloadItem.id) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "Pause",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                DownloadStatus.PAUSED -> {
                    IconButton(
                        onClick = { onResume(downloadItem.id) },
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.accentSoft)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Resume",
                            tint = colors.accent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                else -> {
                    IconButton(
                        onClick = onDownload,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = "Download",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (downloadItem != null && (downloadItem.status == DownloadStatus.DOWNLOADING ||
                downloadItem.status == DownloadStatus.QUEUED ||
                downloadItem.status == DownloadStatus.VERIFYING ||
                downloadItem.status == DownloadStatus.PAUSED)
        ) {
            val smoothProgress by animateFloatAsState(
                targetValue = downloadItem.progressFraction,
                animationSpec = tween(260),
                label = "asset_progress_${asset.id}"
            )
            Spacer(modifier = Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { smoothProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (downloadItem.status == DownloadStatus.PAUSED) colors.warning else colors.accent,
                trackColor = colors.cardSecondary,
                strokeCap = StrokeCap.Round
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (downloadItem.status) {
                    DownloadStatus.VERIFYING -> "Verifying SHA-256 checksum…"
                    DownloadStatus.PAUSED -> "Paused at ${downloadItem.progressPercent}%"
                    DownloadStatus.QUEUED -> "Queued…"
                    else -> "${downloadItem.progressPercent}% · ${FormattingUtils.formatSpeed(downloadItem.speedBytesPerSec)}"
                },
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = colors.labelSecondary
            )
        }
    }
}
