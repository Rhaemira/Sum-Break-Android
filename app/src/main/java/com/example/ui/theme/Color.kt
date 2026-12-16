package com.example.ui.theme

import androidx.compose.ui.graphics.Color

enum class AppThemeOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val isLight: Boolean,
) {
    OBSIDIAN(
        id = "obsidian",
        title = "Obsidian",
        subtitle = "Midnight OLED",
        isLight = false,
    ),
    FROST(
        id = "frost",
        title = "Frost",
        subtitle = "Crisp Light",
        isLight = true,
    ),
    TWILIGHT(
        id = "twilight",
        title = "Twilight",
        subtitle = "Cosmic Indigo",
        isLight = false,
    ),
    GRAPHITE(
        id = "graphite",
        title = "Graphite",
        subtitle = "Warm Studio",
        isLight = false,
    );

    companion object {
        fun fromId(id: String?): AppThemeOption =
            entries.firstOrNull { it.id == id } ?: OBSIDIAN
    }
}

data class SumBreakPalette(
    val option: AppThemeOption,
    val isLight: Boolean,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val navBar: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val secondary: Color,
    val danger: Color,
    val success: Color,
    val violet: Color,
    val boardSurfaceTop: Color,
    val boardSurfaceBottom: Color,
    val emptySocket: Color,
    val occupiedSocket: Color,
    val socketBorder: Color,
    val heroOverlayStart: Color,
    val heroOverlayEnd: Color,
)

// Shared semantic accents preserved for compatibility & tile vibrancy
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

fun paletteForTheme(option: AppThemeOption): SumBreakPalette = when (option) {
    AppThemeOption.OBSIDIAN -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF060911),
        bgBottom = Color(0xFF0D1322),
        surface = Color(0xFF141B2D),
        surfaceElevated = Color(0xFF1C253C),
        surfaceSubtle = Color(0xFF0E1423),
        navBar = Color(0xFF101625),
        outline = Color(0xFF2B3858),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFCBD5E1),
        textMuted = Color(0xFF8A99B8),
        accent = Color(0xFF38BDF8),
        onAccent = Color(0xFF041A26),
        accentSoft = Color(0xFF0E344D),
        secondary = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
        success = Color(0xFF34D399),
        violet = Color(0xFFA78BFA),
        boardSurfaceTop = Color(0xFF121A2D),
        boardSurfaceBottom = Color(0xFF0B111F),
        emptySocket = Color(0xFF070B14),
        occupiedSocket = Color(0xFF1A243C),
        socketBorder = Color(0xFF2B3A5E),
        heroOverlayStart = Color(0xF0080D1A),
        heroOverlayEnd = Color(0xB80E1629),
    )

    AppThemeOption.FROST -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFF2F2F7),
        bgBottom = Color(0xFFE9ECF4),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFF8FAFC),
        surfaceSubtle = Color(0xFFEDEEF4),
        navBar = Color(0xFFFAFAFC),
        outline = Color(0xFFD5DCE8),
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF475569),
        textMuted = Color(0xFF64748B),
        accent = Color(0xFF007AFF),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFE0EEFF),
        secondary = Color(0xFFD97706),
        danger = Color(0xFFE11D48),
        success = Color(0xFF059669),
        violet = Color(0xFF7C3AED),
        boardSurfaceTop = Color(0xFFE4E9F2),
        boardSurfaceBottom = Color(0xFFD8E0EE),
        emptySocket = Color(0xFFCBD5E1),
        occupiedSocket = Color(0xFFEAF0F8),
        socketBorder = Color(0xFFB6C2D4),
        heroOverlayStart = Color(0xEB0F172A),
        heroOverlayEnd = Color(0xAD1E293B),
    )

    AppThemeOption.TWILIGHT -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF090D1A),
        bgBottom = Color(0xFF131B36),
        surface = Color(0xFF18223F),
        surfaceElevated = Color(0xFF212E52),
        surfaceSubtle = Color(0xFF10172C),
        navBar = Color(0xFF131B33),
        outline = Color(0xFF334370),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFC2CEE8),
        textMuted = Color(0xFF8697BE),
        accent = Color(0xFF22D3EE),
        onAccent = Color(0xFF041C24),
        accentSoft = Color(0xFF0E3A4D),
        secondary = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
        success = Color(0xFF34D399),
        violet = Color(0xFFA78BFA),
        boardSurfaceTop = Color(0xFF151F3B),
        boardSurfaceBottom = Color(0xFF0C1327),
        emptySocket = Color(0xFF090D1A),
        occupiedSocket = Color(0xFF1B2748),
        socketBorder = Color(0xFF344572),
        heroOverlayStart = Color(0xF0090D1A),
        heroOverlayEnd = Color(0xC210172C),
    )

    AppThemeOption.GRAPHITE -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF111114),
        bgBottom = Color(0xFF1A1A1F),
        surface = Color(0xFF202026),
        surfaceElevated = Color(0xFF2A2A32),
        surfaceSubtle = Color(0xFF16161B),
        navBar = Color(0xFF18181D),
        outline = Color(0xFF3A3A46),
        textPrimary = Color(0xFFF5F5F7),
        textSecondary = Color(0xFFD1D1D6),
        textMuted = Color(0xFF8E8E93),
        accent = Color(0xFFF59E0B),
        onAccent = Color(0xFF1F1300),
        accentSoft = Color(0xFF3B2A0C),
        secondary = Color(0xFF38BDF8),
        danger = Color(0xFFFF453A),
        success = Color(0xFF30D158),
        violet = Color(0xFFBF5AF2),
        boardSurfaceTop = Color(0xFF1E1E24),
        boardSurfaceBottom = Color(0xFF141418),
        emptySocket = Color(0xFF0C0C0F),
        occupiedSocket = Color(0xFF26262E),
        socketBorder = Color(0xFF3F3F4B),
        heroOverlayStart = Color(0xF0111114),
        heroOverlayEnd = Color(0xBA1E1E24),
    )
}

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
