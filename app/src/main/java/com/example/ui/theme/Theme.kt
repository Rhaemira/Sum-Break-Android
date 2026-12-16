package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SumBreakColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF041C24),
    primaryContainer = Color(0xFF0E3A4D),
    onPrimaryContainer = Color(0xFFA5F3FC),
    secondary = WarmAmber,
    onSecondary = Color(0xFF291800),
    secondaryContainer = Color(0xFF422C08),
    onSecondaryContainer = Color(0xFFFDE68A),
    tertiary = CoralPulse,
    onTertiary = Color(0xFF2D0611),
    tertiaryContainer = Color(0xFF4C1124),
    onTertiaryContainer = Color(0xFFFECDD3),
    background = ArcadeAbyss,
    onBackground = TextPrimary,
    surface = ArcadeNavy,
    onSurface = TextPrimary,
    surfaceVariant = ArcadeSlate,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ArcadeAbyss,
    surfaceContainerLow = ArcadeNavy,
    surfaceContainer = ArcadeSlate,
    surfaceContainerHigh = ArcadeSlateElevated,
    outline = ArcadeOutline,
    outlineVariant = Color(0xFF273459),
    error = CoralPulse,
    onError = Color(0xFF2D0611),
)

val SumBreakShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun SumBreakTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = SumBreakColorScheme,
        typography = Typography,
        shapes = SumBreakShapes,
        content = content,
    )
}
