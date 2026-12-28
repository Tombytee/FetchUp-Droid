package com.tombytee.fetchup.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.tombytee.fetchup.domain.model.ThemeMode

object FetchUpTheme {
    val colors: FetchUpColors
        @Composable
        @ReadOnlyComposable
        get() = LocalFetchUpColors.current
}

@Composable
fun FetchUpAppTheme(
    themeMode: ThemeMode,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val target = if (useDark) DarkFetchUpColors else LightFetchUpColors
    val animSpec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 280)

    val animatedColors = target.copy(
        background = animateColorAsState(target.background, animSpec, label = "bg").value,
        card = animateColorAsState(target.card, animSpec, label = "card").value,
        cardSecondary = animateColorAsState(target.cardSecondary, animSpec, label = "card2").value,
        separator = animateColorAsState(target.separator, animSpec, label = "sep").value,
        labelPrimary = animateColorAsState(target.labelPrimary, animSpec, label = "lp").value,
        labelSecondary = animateColorAsState(target.labelSecondary, animSpec, label = "ls").value,
        accent = animateColorAsState(target.accent, animSpec, label = "acc").value,
        glassSurface = animateColorAsState(target.glassSurface, animSpec, label = "gs").value
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    val materialScheme = if (useDark) {
        darkColorScheme(
            primary = animatedColors.accent,
            secondary = animatedColors.indigo,
            background = animatedColors.background,
            surface = animatedColors.card,
            surfaceVariant = animatedColors.cardSecondary,
            onPrimary = androidx.compose.ui.graphics.Color.White,
            onBackground = animatedColors.labelPrimary,
            onSurface = animatedColors.labelPrimary,
            onSurfaceVariant = animatedColors.labelSecondary,
            outline = animatedColors.separator,
            error = animatedColors.danger
        )
    } else {
        lightColorScheme(
            primary = animatedColors.accent,
            secondary = animatedColors.indigo,
            background = animatedColors.background,
            surface = animatedColors.card,
            surfaceVariant = animatedColors.cardSecondary,
            onPrimary = androidx.compose.ui.graphics.Color.White,
            onBackground = animatedColors.labelPrimary,
            onSurface = animatedColors.labelPrimary,
            onSurfaceVariant = animatedColors.labelSecondary,
            outline = animatedColors.separator,
            error = animatedColors.danger
        )
    }

    CompositionLocalProvider(LocalFetchUpColors provides animatedColors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = FetchUpTypography,
            content = content
        )
    }
}
