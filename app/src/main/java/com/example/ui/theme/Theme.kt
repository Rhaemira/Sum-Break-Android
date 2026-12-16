package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val LocalSumBreakPalette = staticCompositionLocalOf {
    paletteForTheme(AppThemeOption.OBSIDIAN, darkTheme = true)
}

val SumBreakShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

private fun colorSchemeFor(palette: SumBreakPalette) = if (palette.isLight) {
    lightColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.secondary,
        onSecondary = palette.onAccent,
        secondaryContainer = palette.surfaceElevated,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.violet,
        onTertiary = palette.onAccent,
        background = palette.bgTop,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        surfaceContainerLowest = palette.bgTop,
        surfaceContainerLow = palette.surfaceSubtle,
        surfaceContainer = palette.surface,
        surfaceContainerHigh = palette.surfaceElevated,
        outline = palette.outline,
        outlineVariant = palette.outline.copy(alpha = 0.6f),
        error = palette.danger,
        onError = palette.onAccent,
    )
} else {
    darkColorScheme(
        primary = palette.accent,
        onPrimary = palette.onAccent,
        primaryContainer = palette.accentSoft,
        onPrimaryContainer = palette.textPrimary,
        secondary = palette.secondary,
        onSecondary = palette.onAccent,
        secondaryContainer = palette.surfaceElevated,
        onSecondaryContainer = palette.textPrimary,
        tertiary = palette.violet,
        onTertiary = palette.onAccent,
        background = palette.bgTop,
        onBackground = palette.textPrimary,
        surface = palette.surface,
        onSurface = palette.textPrimary,
        surfaceVariant = palette.surfaceElevated,
        onSurfaceVariant = palette.textSecondary,
        surfaceContainerLowest = palette.bgTop,
        surfaceContainerLow = palette.surfaceSubtle,
        surfaceContainer = palette.surface,
        surfaceContainerHigh = palette.surfaceElevated,
        outline = palette.outline,
        outlineVariant = palette.outline.copy(alpha = 0.6f),
        error = palette.danger,
        onError = palette.onAccent,
    )
}

private tailrec fun Context.findWindowActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findWindowActivity()
    else -> null
}

@Composable
fun SumBreakTheme(
    themeOption: AppThemeOption = AppThemeOption.OBSIDIAN,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val raw = paletteForTheme(themeOption, darkTheme = useDark)
    val spec = tween<androidx.compose.ui.graphics.Color>(durationMillis = 240)

    val bgTop by animateColorAsState(raw.bgTop, spec, label = "bgTop")
    val bgBottom by animateColorAsState(raw.bgBottom, spec, label = "bgBottom")
    val surface by animateColorAsState(raw.surface, spec, label = "surface")
    val surfaceElevated by animateColorAsState(raw.surfaceElevated, spec, label = "surfaceElevated")
    val surfaceSubtle by animateColorAsState(raw.surfaceSubtle, spec, label = "surfaceSubtle")
    val navBar by animateColorAsState(raw.navBar, spec, label = "navBar")
    val outline by animateColorAsState(raw.outline, spec, label = "outline")
    val textPrimary by animateColorAsState(raw.textPrimary, spec, label = "textPrimary")
    val textSecondary by animateColorAsState(raw.textSecondary, spec, label = "textSecondary")
    val accent by animateColorAsState(raw.accent, spec, label = "accent")
    val onAccent by animateColorAsState(raw.onAccent, spec, label = "onAccent")

    val palette = raw.copy(
        bgTop = bgTop,
        bgBottom = bgBottom,
        surface = surface,
        surfaceElevated = surfaceElevated,
        surfaceSubtle = surfaceSubtle,
        navBar = navBar,
        outline = outline,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        accent = accent,
        onAccent = onAccent,
    )
    val colorScheme = colorSchemeFor(palette)
    val view = LocalView.current

    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findWindowActivity()?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = palette.isLight
                controller.isAppearanceLightNavigationBars = palette.isLight
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = SumBreakShapes,
    ) {
        CompositionLocalProvider(
            LocalSumBreakPalette provides palette,
            LocalContentColor provides palette.textPrimary,
            content = content,
        )
    }
}
