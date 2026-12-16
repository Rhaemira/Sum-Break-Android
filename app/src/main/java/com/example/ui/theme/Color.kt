package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val ArcadeAbyss = Color(0xFF090D1A)
val ArcadeNavy = Color(0xFF10172C)
val ArcadeSlate = Color(0xFF18223F)
val ArcadeSlateElevated = Color(0xFF212E52)
val ArcadeOutline = Color(0xFF334370)

val ElectricCyan = Color(0xFF22D3EE)
val ElectricCyanDark = Color(0xFF0891B2)
val WarmAmber = Color(0xFFFBBF24)
val WarmAmberDark = Color(0xFFD97706)
val CoralPulse = Color(0xFFFB7185)
val CoralDark = Color(0xFFE11D48)
val EmeraldMint = Color(0xFF34D399)
val EmeraldDark = Color(0xFF059669)
val VioletPrism = Color(0xFFA78BFA)
val VioletDark = Color(0xFF7C3AED)

val TextPrimary = Color(0xFFF8FAFC)
val TextSecondary = Color(0xFFB3C0DD)
val TextMuted = Color(0xFF7786AB)

data class TileVisualPalette(
    val topColor: Color,
    val bottomColor: Color,
    val borderColor: Color,
    val glowColor: Color,
    val contentColor: Color,
)

fun tilePaletteFor(value: Int, isWildcard: Boolean): TileVisualPalette {
    if (isWildcard) {
        return TileVisualPalette(
            topColor = Color(0xFFC084FC),
            bottomColor = Color(0xFF7E22CE),
            borderColor = Color(0xFFF5D0FE),
            glowColor = Color(0xFFD946EF),
            contentColor = Color(0xFFFFFFFF),
        )
    }
    return when {
        value <= 1 -> TileVisualPalette(
            topColor = Color(0xFF38BDF8),
            bottomColor = Color(0xFF0284C7),
            borderColor = Color(0xFFBAE6FD),
            glowColor = Color(0xFF38BDF8),
            contentColor = Color(0xFFFFFFFF),
        )
        value == 2 -> TileVisualPalette(
            topColor = Color(0xFF2DD4BF),
            bottomColor = Color(0xFF0D9488),
            borderColor = Color(0xFF99F6E4),
            glowColor = Color(0xFF2DD4BF),
            contentColor = Color(0xFFFFFFFF),
        )
        value == 3 -> TileVisualPalette(
            topColor = Color(0xFF4ADE80),
            bottomColor = Color(0xFF16A34A),
            borderColor = Color(0xFFBBF7D0),
            glowColor = Color(0xFF4ADE80),
            contentColor = Color(0xFF052E16),
        )
        value == 4 -> TileVisualPalette(
            topColor = Color(0xFFFACC15),
            bottomColor = Color(0xFFCA8A04),
            borderColor = Color(0xFFFEF08A),
            glowColor = Color(0xFFFACC15),
            contentColor = Color(0xFF2A1800),
        )
        value <= 6 -> TileVisualPalette(
            topColor = Color(0xFFFB923C),
            bottomColor = Color(0xFFEA580C),
            borderColor = Color(0xFFFED7AA),
            glowColor = Color(0xFFFB923C),
            contentColor = Color(0xFFFFFFFF),
        )
        value <= 8 -> TileVisualPalette(
            topColor = Color(0xFFFB7185),
            bottomColor = Color(0xFFE11D48),
            borderColor = Color(0xFFFECDD3),
            glowColor = Color(0xFFFB7185),
            contentColor = Color(0xFFFFFFFF),
        )
        value <= 12 -> TileVisualPalette(
            topColor = Color(0xFFF472B6),
            bottomColor = Color(0xFFDB2777),
            borderColor = Color(0xFFFBCFE8),
            glowColor = Color(0xFFF472B6),
            contentColor = Color(0xFFFFFFFF),
        )
        value <= 16 -> TileVisualPalette(
            topColor = Color(0xFF818CF8),
            bottomColor = Color(0xFF4F46E5),
            borderColor = Color(0xFFC7D2FE),
            glowColor = Color(0xFF818CF8),
            contentColor = Color(0xFFFFFFFF),
        )
        else -> TileVisualPalette(
            topColor = Color(0xFFFBBF24),
            bottomColor = Color(0xFFB45309),
            borderColor = Color(0xFFFEF3C7),
            glowColor = Color(0xFFFBBF24),
            contentColor = Color(0xFF1C0F00),
        )
    }
}
