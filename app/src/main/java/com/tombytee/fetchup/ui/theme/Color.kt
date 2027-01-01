package com.tombytee.fetchup.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Refined Apple-inspired accent palette
val IosBlueLight = Color(0xFF007AFF)
val IosBlueDark = Color(0xFF0A84FF)
val IosIndigoLight = Color(0xFF5856D6)
val IosIndigoDark = Color(0xFF5E5CE6)
val IosGreenLight = Color(0xFF28B84E)
val IosGreenDark = Color(0xFF30D158)
val IosOrangeLight = Color(0xFFFF9500)
val IosOrangeDark = Color(0xFFFF9F0A)
val IosRedLight = Color(0xFFFF3B30)
val IosRedDark = Color(0xFFFF453A)
val IosTealLight = Color(0xFF26A9E0)
val IosTealDark = Color(0xFF64D2FF)

@Immutable
data class FetchUpColors(
    val isDark: Boolean,
    val background: Color,
    val backgroundElevated: Color,
    val card: Color,
    val cardSecondary: Color,
    val separator: Color,
    val cardBorder: Color,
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
    val glassActivePillTop: Color,
    val glassActivePillBottom: Color,
    val glassShadow: Color,
    val glassSpecular: Color,
    val shimmerBase: Color,
    val shimmerHighlight: Color
)

val LightFetchUpColors = FetchUpColors(
    isDark = false,
    background = Color(0xFFF3F4F8),
    backgroundElevated = Color(0xFFFFFFFF),
    card = Color(0xFFFFFFFF),
    cardSecondary = Color(0xFFF1F2F6),
    separator = Color(0xFFE3E5EC),
    cardBorder = Color(0x140F172A),
    labelPrimary = Color(0xFF111318),
    labelSecondary = Color(0xFF5E6472),
    labelTertiary = Color(0xFF8B91A0),
    accent = IosBlueLight,
    accentSoft = Color(0x16007AFF),
    indigo = IosIndigoLight,
    success = IosGreenLight,
    successSoft = Color(0x1628B84E),
    warning = IosOrangeLight,
    warningSoft = Color(0x18FF9500),
    danger = IosRedLight,
    dangerSoft = Color(0x16FF3B30),
    teal = IosTealLight,
    glassSurface = Color(0xE8FFFFFF),
    glassSurfaceSecondary = Color(0xD4F6F7FB),
    glassBorderTop = Color(0xFAFFFFFF),
    glassBorderBottom = Color(0x22111318),
    glassActivePillTop = Color(0x22007AFF),
    glassActivePillBottom = Color(0x12007AFF),
    glassShadow = Color(0x24111318),
    glassSpecular = Color(0x70FFFFFF),
    shimmerBase = Color(0xFFE6E8EF),
    shimmerHighlight = Color(0xFFF6F7FA)
)

val DarkFetchUpColors = FetchUpColors(
    isDark = true,
    background = Color(0xFF000000),
    backgroundElevated = Color(0xFF121215),
    card = Color(0xFF17181C),
    cardSecondary = Color(0xFF23252C),
    separator = Color(0xFF2E313A),
    cardBorder = Color(0x1FFFFFFF),
    labelPrimary = Color(0xFFF7F8FA),
    labelSecondary = Color(0xFF9EA4B3),
    labelTertiary = Color(0xFF6B7180),
    accent = IosBlueDark,
    accentSoft = Color(0x240A84FF),
    indigo = IosIndigoDark,
    success = IosGreenDark,
    successSoft = Color(0x2230D158),
    warning = IosOrangeDark,
    warningSoft = Color(0x24FF9F0A),
    danger = IosRedDark,
    dangerSoft = Color(0x22FF453A),
    teal = IosTealDark,
    glassSurface = Color(0xDE1D1F26),
    glassSurfaceSecondary = Color(0xCC14161B),
    glassBorderTop = Color(0x47FFFFFF),
    glassBorderBottom = Color(0x14FFFFFF),
    glassActivePillTop = Color(0x380A84FF),
    glassActivePillBottom = Color(0x1E0A84FF),
    glassShadow = Color(0x88000000),
    glassSpecular = Color(0x1CFFFFFF),
    shimmerBase = Color(0xFF1C1E24),
    shimmerHighlight = Color(0xFF2B2E36)
)

val LocalFetchUpColors = staticCompositionLocalOf { LightFetchUpColors }
