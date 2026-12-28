package com.tombytee.fetchup.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Apple-inspired accent palette
val IosBlueLight = Color(0xFF007AFF)
val IosBlueDark = Color(0xFF0A84FF)
val IosIndigoLight = Color(0xFF5856D6)
val IosIndigoDark = Color(0xFF5E5CE6)
val IosGreenLight = Color(0xFF34C759)
val IosGreenDark = Color(0xFF30D158)
val IosOrangeLight = Color(0xFFFF9500)
val IosOrangeDark = Color(0xFFFF9F0A)
val IosRedLight = Color(0xFFFF3B30)
val IosRedDark = Color(0xFFFF453A)
val IosTealLight = Color(0xFF32ADE6)
val IosTealDark = Color(0xFF64D2FF)

@Immutable
data class FetchUpColors(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardSecondary: Color,
    val separator: Color,
    val labelPrimary: Color,
    val labelSecondary: Color,
    val labelTertiary: Color,
    val accent: Color,
    val accentSoft: Color,
    val indigo: Color,
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val danger: Color,
    val dangerSoft: Color,
    val teal: Color,
    val glassSurface: Color,
    val glassSurfaceSecondary: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val glassActivePill: Color,
    val glassShadow: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color
)

val LightFetchUpColors = FetchUpColors(
    isDark = false,
    background = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardSecondary = Color(0xFFF7F7FA),
    separator = Color(0xFFE5E5EA),
    labelPrimary = Color(0xFF1C1C1E),
    labelSecondary = Color(0xFF6C6C70),
    labelTertiary = Color(0xFF8E8E93),
    accent = IosBlueLight,
    accentSoft = Color(0x18007AFF),
    indigo = IosIndigoLight,
    success = IosGreenLight,
    successSoft = Color(0x1A34C759),
    warning = IosOrangeLight,
    warningSoft = Color(0x1AFF9500),
    danger = IosRedLight,
    dangerSoft = Color(0x1AFF3B30),
    teal = IosTealLight,
    glassSurface = Color(0xCCFFFFFF),
    glassSurfaceSecondary = Color(0xB3F8F8FA),
    glassBorderTop = Color(0xE6FFFFFF),
    glassBorderBottom = Color(0x28000000),
    glassActivePill = Color(0x16007AFF),
    glassShadow = Color(0x1F000000),
    shimmerBase = Color(0xFFE8E8ED),
    shimmerHighlight = Color(0xFFF5F5F9)
)

val DarkFetchUpColors = FetchUpColors(
    isDark = true,
    background = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    cardSecondary = Color(0xFF2C2C2E),
    separator = Color(0xFF38383A),
    labelPrimary = Color(0xFFFFFFFF),
    labelSecondary = Color(0xFF98989D),
    labelTertiary = Color(0xFF6E6E73),
    accent = IosBlueDark,
    accentSoft = Color(0x260A84FF),
    indigo = IosIndigoDark,
    success = IosGreenDark,
    successSoft = Color(0x2430D158),
    warning = IosOrangeDark,
    warningSoft = Color(0x24FF9F0A),
    danger = IosRedDark,
    dangerSoft = Color(0x24FF453A),
    teal = IosTealDark,
    glassSurface = Color(0xCC1F1F24),
    glassSurfaceSecondary = Color(0xB32C2C32),
    glassBorderTop = Color(0x3DFFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    glassActivePill = Color(0x2E0A84FF),
    glassShadow = Color(0x66000000),
    shimmerBase = Color(0xFF1F1F23),
    shimmerHighlight = Color(0xFF2E2E33)
)

val LocalFetchUpColors = staticCompositionLocalOf { LightFetchUpColors }
