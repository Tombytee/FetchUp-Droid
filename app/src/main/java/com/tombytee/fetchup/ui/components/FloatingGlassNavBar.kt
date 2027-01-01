package com.tombytee.fetchup.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tombytee.fetchup.ui.theme.FetchUpTheme
import com.tombytee.fetchup.ui.theme.tabular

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
 * Refined iOS-inspired floating frosted-glass pill bottom navigation bar.
 * Features:
 * - Soft ambient fade scrim beneath the pill so scrolling content glides smoothly underneath
 * - Layered translucent frost with top specular rim highlight & precision hairline border
 * - Liquid asymmetric spring active-tab indicator capsule (leading edge glides faster than trailing)
 * - Tactile press squish, subtle haptics, animated badge counters, and tap-to-scroll-top reselection
 */
@Composable
fun FloatingGlassNavBar(
    selectedTab: FetchUpTab,
    onTabSelected: (FetchUpTab) -> Unit,
    onTabReselected: (FetchUpTab) -> Unit = {},
    activeDownloadCount: Int = 0,
    hasUpdateBadge: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = FetchUpTheme.colors
    val haptics = LocalHapticFeedback.current
    val pillShape = RoundedCornerShape(36.dp)
    val tabs = remember { FetchUpTab.entries }
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    var previousIndex by remember { mutableIntStateOf(selectedIndex) }
    val movingRight = selectedIndex >= previousIndex
    LaunchedEffect(selectedIndex) {
        previousIndex = selectedIndex
    }

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.BottomCenter
    ) {
        // Ambient bottom fade scrim so cards scrolling under the glass pill soften gracefully
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp)
                .background(
                    brush = Brush.verticalGradient(
                        0.0f to Color.Transparent,
                        0.45f to colors.background.copy(alpha = if (colors.isDark) 0.62f else 0.52f),
                        1.0f to colors.background.copy(alpha = if (colors.isDark) 0.94f else 0.88f)
                    )
                )
        )

        // Floating glass pill container
        Box(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .widthIn(max = 356.dp)
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = if (colors.isDark) 28.dp else 20.dp,
                    shape = pillShape,
                    ambientColor = colors.glassShadow,
                    spotColor = colors.glassShadow
                )
                .clip(pillShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.glassSurface,
                            colors.glassSurfaceSecondary
                        )
                    )
                )
                .drawBehind {
                    // Subtle luminous top sheen across the frosted surface
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to colors.glassSpecular,
                            0.42f to Color.Transparent
                        ),
                        topLeft = Offset(0f, 0f),
                        size = Size(size.width, size.height * 0.52f),
                        cornerRadius = CornerRadius(36.dp.toPx(), 36.dp.toPx())
                    )
                    // Delicate bottom bounce reflection in light/dark mode
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            1.0f to (if (colors.isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.35f))
                        ),
                        topLeft = Offset(0f, size.height * 0.6f),
                        size = Size(size.width, size.height * 0.4f),
                        cornerRadius = CornerRadius(36.dp.toPx(), 36.dp.toPx())
                    )
                }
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
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val tabWidth = maxWidth / tabs.size

                // Asymmetric leading/trailing springs create a fluid liquid-pill glide
                val fastSpring = spring<androidx.compose.ui.unit.Dp>(
                    dampingRatio = 0.74f,
                    stiffness = Spring.StiffnessMedium
                )
                val trailingSpring = spring<androidx.compose.ui.unit.Dp>(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessLow * 1.45f
                )

                val indicatorStart by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = if (movingRight) trailingSpring else fastSpring,
                    label = "pill_start"
                )
                val indicatorEnd by animateDpAsState(
                    targetValue = tabWidth * (selectedIndex + 1),
                    animationSpec = if (movingRight) fastSpring else trailingSpring,
                    label = "pill_end"
                )
                val indicatorWidth = (indicatorEnd - indicatorStart).coerceAtLeast(tabWidth * 0.75f)

                // Active-tab liquid glass capsule
                Box(
                    modifier = Modifier
                        .offset(x = indicatorStart)
                        .width(indicatorWidth)
                        .fillMaxHeight()
                        .padding(1.dp)
                        .clip(RoundedCornerShape(30.dp))
                        .background(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.glassActivePillTop,
                                    colors.glassActivePillBottom
                                )
                            )
                        )
                        .border(
                            width = 0.85.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = if (colors.isDark) 0.48f else 0.28f),
                                    colors.accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
                                )
                            ),
                            shape = RoundedCornerShape(30.dp)
                        )
                )

                // Tab buttons
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val iconColor by animateColorAsState(
                            targetValue = if (isSelected) colors.accent else colors.labelSecondary,
                            animationSpec = tween(220),
                            label = "tab_color_${tab.route}"
                        )
                        val pressScale by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.90f
                                isSelected -> 1.07f
                                else -> 0.98f
                            },
                            animationSpec = spring(
                                dampingRatio = 0.62f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "tab_scale_${tab.route}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(30.dp))
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                    if (!isSelected) {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTabSelected(tab)
                                    } else {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onTabReselected(tab)
                                    }
                                }
                                .graphicsLayer {
                                    scaleX = pressScale
                                    scaleY = pressScale
                                },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                AnimatedContent(
                                    targetState = isSelected,
                                    transitionSpec = {
                                        (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(180))) togetherWith
                                            (fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120)))
                                    },
                                    label = "tab_icon_${tab.route}"
                                ) { selected ->
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label,
                                        tint = iconColor,
                                        modifier = Modifier.size(23.dp)
                                    )
                                }

                                // Live download count badge
                                this@Column.AnimatedVisibility(
                                    visible = tab == FetchUpTab.DOWNLOADS && activeDownloadCount > 0,
                                    enter = scaleIn(spring(dampingRatio = 0.6f)) + fadeIn(),
                                    exit = scaleOut() + fadeOut()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 9.dp, y = (-4).dp)
                                            .size(17.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                            .border(1.5.dp, colors.card, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedContent(
                                            targetState = if (activeDownloadCount > 9) "9+" else activeDownloadCount.toString(),
                                            transitionSpec = {
                                                (fadeIn(tween(150)) + scaleIn(initialScale = 0.7f)) togetherWith fadeOut(tween(100))
                                            },
                                            label = "badge_count"
                                        ) { countLabel ->
                                            Text(
                                                text = countLabel,
                                                style = MaterialTheme.typography.labelSmall.tabular().copy(
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    lineHeight = 10.sp
                                                ),
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                // Update available dot badge
                                this@Column.AnimatedVisibility(
                                    visible = tab == FetchUpTab.SETTINGS && hasUpdateBadge,
                                    enter = scaleIn(spring(dampingRatio = 0.55f)) + fadeIn(),
                                    exit = scaleOut() + fadeOut()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .offset(x = 5.dp, y = (-2).dp)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(colors.danger)
                                            .border(1.5.dp, colors.card, CircleShape)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.5.dp))
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.5.sp,
                                    letterSpacing = if (isSelected) 0.1.sp else 0.2.sp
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
