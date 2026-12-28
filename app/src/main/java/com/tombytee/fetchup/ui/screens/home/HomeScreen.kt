package com.tombytee.fetchup.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.TravelExplore
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tombytee.fetchup.BuildConfig
import com.tombytee.fetchup.data.local.RecentRepoEntity
import com.tombytee.fetchup.data.local.ReleaseHistoryEntity
import com.tombytee.fetchup.domain.FormattingUtils
import com.tombytee.fetchup.domain.model.DeviceInfo
import com.tombytee.fetchup.domain.model.UpdateCheckState
import com.tombytee.fetchup.ui.components.EmptyStateCard
import com.tombytee.fetchup.ui.components.ErrorBannerCard
import com.tombytee.fetchup.ui.components.IosCard
import com.tombytee.fetchup.ui.components.IosDivider
import com.tombytee.fetchup.ui.components.IosPrimaryButton
import com.tombytee.fetchup.ui.components.IosSectionHeader
import com.tombytee.fetchup.ui.components.PillBadge
import com.tombytee.fetchup.ui.components.RepoAvatar
import com.tombytee.fetchup.ui.components.ShimmerBox
import com.tombytee.fetchup.ui.theme.FetchUpTheme

@Composable
fun HomeScreen(
    query: String,
    isLoading: Boolean,
    errorMessage: String?,
    deviceInfo: DeviceInfo,
    recentRepos: List<RecentRepoEntity>,
    releaseHistory: List<ReleaseHistoryEntity>,
    updateState: UpdateCheckState,
    onQueryChange: (String) -> Unit,
    onFetchClick: (String) -> Unit,
    onClearError: () -> Unit,
    onRecentRepoClick: (RecentRepoEntity) -> Unit,
    onTogglePinRepo: (String) -> Unit,
    onRemoveRecentRepo: (String) -> Unit,
    onHistoryItemClick: (ReleaseHistoryEntity) -> Unit,
    onOpenUpdateSheet: () -> Unit
) {
    val colors = FetchUpTheme.colors
    val clipboardManager = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val submit: () -> Unit = {
        keyboardController?.hide()
        onFetchClick(query)
    }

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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Large iOS-style Header
        item {
            Column(modifier = Modifier.statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "FetchUp",
                            style = MaterialTheme.typography.displayLarge,
                            color = colors.labelPrimary
                        )
                        Text(
                            text = "Smart GitHub Release Fetcher",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.labelSecondary
                        )
                    }
                    if (updateState is UpdateCheckState.UpdateAvailable) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accentSoft)
                                .clickable(onClick = onOpenUpdateSheet)
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "Update available",
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = updateState.release.tagName,
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.accent
                            )
                        }
                    }
                }
            }
        }

        // Update available highlight card
        item {
            AnimatedVisibility(
                visible = updateState is UpdateCheckState.UpdateAvailable,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                val available = updateState as? UpdateCheckState.UpdateAvailable
                if (available != null) {
                    IosCard(
                        onClick = onOpenUpdateSheet,
                        containerColor = colors.card,
                        border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.3f)),
                        contentPadding = 14.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(colors.accent, colors.indigo))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "FetchUp ${available.release.tagName} Available",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.labelPrimary
                                )
                                Text(
                                    text = "Tap to view changelog & install securely",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.labelSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.labelTertiary
                            )
                        }
                    }
                }
            }
        }

        // Repository Fetch Input Card
        item {
            IosCard(contentPadding = 16.dp) {
                Text(
                    text = "Fetch Latest Release",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.labelPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Paste a GitHub URL or enter owner/repository",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.labelSecondary
                )
                Spacer(modifier = Modifier.height(12.dp))

                // Sleek iOS search field
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.cardSecondary)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.labelTertiary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "owner/repo or github.com/...",
                                style = MaterialTheme.typography.bodyLarge,
                                color = colors.labelTertiary
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = {
                                onQueryChange(it)
                                if (errorMessage != null) onClearError()
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.labelPrimary),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { submit() }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                tint = colors.labelTertiary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else {
                        IconButton(
                            onClick = {
                                val pasted = clipboardManager.getText()?.text?.trim().orEmpty()
                                if (pasted.isNotEmpty()) {
                                    onQueryChange(pasted)
                                    onClearError()
                                }
                            },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentPaste,
                                contentDescription = "Paste URL",
                                tint = colors.accent,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                IosPrimaryButton(
                    text = if (isLoading) "Fetching Release…" else "Fetch Release",
                    icon = if (isLoading) null else Icons.Rounded.AutoAwesome,
                    enabled = !isLoading && query.isNotBlank(),
                    onClick = submit,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Device compatibility pill
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    PillBadge(
                        text = "${deviceInfo.primaryAbi} · Android ${deviceInfo.androidVersion} (API ${deviceInfo.sdkInt})",
                        backgroundColor = colors.card,
                        contentColor = colors.labelSecondary,
                        icon = Icons.Rounded.Memory,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                item {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(colors.accentSoft)
                            .clickable {
                                onQueryChange(BuildConfig.SELF_UPDATE_REPO)
                                onFetchClick(BuildConfig.SELF_UPDATE_REPO)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Try ${BuildConfig.SELF_UPDATE_REPO.substringAfter('/')}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.accent
                        )
                    }
                }
            }
        }

        // Loading Skeleton
        if (isLoading) {
            item {
                IosCard(contentPadding = 16.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = colors.accent
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Contacting GitHub Releases & ranking APKs…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.labelSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.6f).height(18.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    ShimmerBox(modifier = Modifier.fillMaxWidth().height(14.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    ShimmerBox(modifier = Modifier.fillMaxWidth(0.8f).height(14.dp))
                }
            }
        }

        // Error State
        if (errorMessage != null && !isLoading) {
            item {
                ErrorBannerCard(
                    icon = Icons.Rounded.ErrorOutline,
                    title = "Couldn't fetch release",
                    message = errorMessage,
                    actionText = "Try Again",
                    onAction = submit
                )
            }
        }

        // Recent Repositories
        if (recentRepos.isNotEmpty()) {
            item {
                IosSectionHeader(title = "Recent Repositories")
            }
            item {
                IosCard(contentPadding = 0.dp) {
                    recentRepos.forEachIndexed { index, repo ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onRecentRepoClick(repo) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RepoAvatar(owner = repo.owner, avatarUrl = repo.avatarUrl, size = 40.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = repo.fullName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = colors.labelPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (repo.isPinned) {
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = Icons.Rounded.PushPin,
                                            contentDescription = "Pinned",
                                            tint = colors.accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    repo.latestTag?.let { tag ->
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.accent
                                        )
                                    }
                                    Text(
                                        text = "· ${FormattingUtils.formatRelativeMillis(repo.lastFetchedAt)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = colors.labelTertiary
                                    )
                                }
                            }
                            IconButton(
                                onClick = { onTogglePinRepo(repo.fullName) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pin",
                                    tint = if (repo.isPinned) colors.accent else colors.labelTertiary.copy(alpha = 0.6f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(
                                onClick = { onRemoveRecentRepo(repo.fullName) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove",
                                    tint = colors.labelTertiary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        if (index < recentRepos.lastIndex) {
                            IosDivider(startPadding = 66.dp)
                        }
                    }
                }
            }
        }

        // Release History
        if (releaseHistory.isNotEmpty()) {
            item {
                IosSectionHeader(title = "Release History")
            }
            item {
                IosCard(contentPadding = 0.dp) {
                    releaseHistory.take(10).forEachIndexed { index, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onHistoryItemClick(item) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.cardSecondary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${item.repoFullName} · ${item.tagName}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.labelPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.assetCount} asset${if (item.assetCount == 1) "" else "s"} · ${
                                        FormattingUtils.formatRelativeIso(item.publishedAt)
                                    }",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = colors.labelSecondary
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = colors.labelTertiary
                            )
                        }
                        if (index < releaseHistory.take(10).lastIndex) {
                            IosDivider(startPadding = 62.dp)
                        }
                    }
                }
            }
        }

        // Empty state when no repos/history yet
        if (recentRepos.isEmpty() && releaseHistory.isEmpty() && !isLoading && errorMessage == null) {
            item {
                EmptyStateCard(
                    icon = Icons.Rounded.TravelExplore,
                    title = "Ready to fetch releases",
                    subtitle = "Enter any public GitHub repository URL or owner/repo name above. FetchUp automatically detects the best APK for your device.",
                    actionText = "Check FetchUp-Droid",
                    onAction = {
                        onQueryChange(BuildConfig.SELF_UPDATE_REPO)
                        onFetchClick(BuildConfig.SELF_UPDATE_REPO)
                    }
                )
            }
        }
    }
}
