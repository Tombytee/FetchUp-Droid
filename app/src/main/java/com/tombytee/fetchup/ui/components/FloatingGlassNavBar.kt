package com.tombytee.fetchup.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DownloadForOffline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tombytee.fetchup.ui.theme.FetchUpTheme

enum class FetchUpTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(
        route = "home",
        label = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home
    ),
    DOWNLOADS(
        route = "downloads",
        label = "Downloads",
        selectedIcon = Icons.Rounded.DownloadForOffline,
        unselectedIcon = Icons.Outlined.DownloadForOffline
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        selectedIcon = Icons.Rounded.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )
}

/**
 * Custom iOS-inspired floating pill-shaped frosted-glass bottom navigation bar.
 * Features layered translucency, specular rim lighting, soft elevation shadows,
 * spring-physics sliding active indicator capsule, and active download badge.
 */
@Composable
fun FloatingGlassNavBar(
    selectedTab: FetchUpTab,
    onTabSelected: (FetchUpTab) -> Unit,
    activeDownloadCount: Int = 0,
    hasUpdateBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = FetchUpTheme.colors
    val haptics = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(34.dp)
    val tabs = remember { FetchUpTab.entries }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 360.dp)
                .fillMaxWidth()
                .height(66.dp)
                .shadow(
                    elevation = if (colors.isDark) 22.dp else 18.dp,
                    shape = pillShape,
                    ambientColor = colors.glassShadow,
                    spotColor = colors.glassShadow
                )
                .clip(pillShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassSurface.copy(alpha = if (colors.isDark) 0.86f else 0.88f),
                            colors.glassSurfaceSecondary.copy(alpha = if (colors.isDark) 0.80f else 0.82f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassBorderTop,
                            colors.glassBorderBottom
                        )
                    ),
                    shape = pillShape
                )
                .padding(5.dp)
        ) {
            // Subtle inner glass highlight band along the top
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp)
                    .clip(RoundedCornerShape(topStart = 29.dp, topEnd = 29.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (colors.isDark) 0.10f else 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            )

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / tabs.size
                val indicatorOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.78f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "glass_indicator_offset"
                )

                // Sliding active-tab glass capsule
                Box(
                    modifier = Modifier
                        .offset(x = indicatorOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .padding(1.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = if (colors.isDark) 0.28f else 0.14f),
                                    colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.08f)
                                )
                            )
                        )
                        .border(
                            width = 0.75.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = if (colors.isDark) 0.40f else 0.24f),
                                    colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.06f)
                                )
                            ),
                            shape = RoundedCornerShape(28.dp)
                        )
                )

                // Tab items
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val iconColor by animateColorAsState(
                            targetValue = if (isSelected) colors.accent else colors.labelSecondary,
                            animationSpec = tween(220),
                            label = "tab_color_${tab.route}"
                        )
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.08f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "tab_scale_${tab.route}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(28.dp))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    onTabSelected(tab)
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                Icon(
                                    imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = tab.label,
                                    tint = iconColor,
                                    modifier = Modifier
                                        .size(23.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )

                                if (tab == FetchUpTab.DOWNLOADS && activeDownloadCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 8.dp, y = (-3).dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                            .border(1.5.dp, colors.card, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (activeDownloadCount > 9) "9+" else activeDownloadCount.toString(),
                                            color = Color.White,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else if (tab == FetchUpTab.SETTINGS && hasUpdateBadge) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 4.dp, y = (-1).dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.danger)
                                            .border(1.dp, colors.card, CircleShape)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    fontSize = 10.5.sp
                                ),
                                color = iconColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
