package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

enum class ThemeMode(
    val id: String,
    val label: String,
) {
    SYSTEM(id = "system", label = "System"),
    LIGHT(id = "light", label = "Light"),
    DARK(id = "dark", label = "Dark");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

enum class AppThemeOption(
    val id: String,
    val title: String,
    val subtitle: String,
    val lightAccent: Color,
    val darkAccent: Color,
    val secondaryAccent: Color,
) {
    OBSIDIAN(
        id = "obsidian",
        title = "Pacific",
        subtitle = "Sky & Slate",
        lightAccent = Color(0xFF007AFF),
        darkAccent = Color(0xFF38BDF8),
        secondaryAccent = Color(0xFFF59E0B),
    ),
    TWILIGHT(
        id = "twilight",
        title = "Cosmic",
        subtitle = "Indigo & Cyan",
        lightAccent = Color(0xFF0891B2),
        darkAccent = Color(0xFF22D3EE),
        secondaryAccent = Color(0xFFA78BFA),
    ),
    GRAPHITE(
        id = "graphite",
        title = "Titanium",
        subtitle = "Amber Studio",
        lightAccent = Color(0xFFD97706),
        darkAccent = Color(0xFFF59E0B),
        secondaryAccent = Color(0xFF38BDF8),
    ),
    EMERALD(
        id = "emerald",
        title = "Verdant",
        subtitle = "Mint & Pine",
        lightAccent = Color(0xFF059669),
        darkAccent = Color(0xFF34D399),
        secondaryAccent = Color(0xFF2DD4BF),
    ),
    CRIMSON(
        id = "crimson",
        title = "Ruby",
        subtitle = "Rose & Coral",
        lightAccent = Color(0xFFE11D48),
        darkAccent = Color(0xFFFB7185),
        secondaryAccent = Color(0xFFF59E0B),
    ),
    AMETHYST(
        id = "amethyst",
        title = "Iris",
        subtitle = "Royal Violet",
        lightAccent = Color(0xFF7C3AED),
        darkAccent = Color(0xFFA78BFA),
        secondaryAccent = Color(0xFFF472B6),
    ),
    SUNSET(
        id = "sunset",
        title = "Solar",
        subtitle = "Warm Coral",
        lightAccent = Color(0xFFEA580C),
        darkAccent = Color(0xFFFB923C),
        secondaryAccent = Color(0xFFFACC15),
    ),
    MONOCHROME(
        id = "monochrome",
        title = "Ink",
        subtitle = "Pure Contrast",
        lightAccent = Color(0xFF18181B),
        darkAccent = Color(0xFFF4F4F5),
        secondaryAccent = Color(0xFF38BDF8),
    );

    companion object {
        fun fromId(id: String?): AppThemeOption = when (id) {
            "frost" -> OBSIDIAN
            else -> entries.firstOrNull { it.id == id } ?: OBSIDIAN
        }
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

fun contrastOn(background: Color): Color =
    if (background.luminance() > 0.45f) Color(0xFF111115) else Color(0xFFFFFFFF)

fun paletteForTheme(
    option: AppThemeOption,
    darkTheme: Boolean = true,
): SumBreakPalette = if (darkTheme) {
    darkPaletteFor(option)
} else {
    lightPaletteFor(option)
}

private fun darkPaletteFor(option: AppThemeOption): SumBreakPalette = when (option) {
    AppThemeOption.OBSIDIAN -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF060912),
        bgBottom = Color(0xFF0D1426),
        surface = Color(0xFF131B2E),
        surfaceElevated = Color(0xFF1C2640),
        surfaceSubtle = Color(0xFF0D1322),
        navBar = Color(0xFF0E1525),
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
        boardSurfaceBottom = Color(0xFF0A101E),
        emptySocket = Color(0xFF070B14),
        occupiedSocket = Color(0xFF1A243C),
        socketBorder = Color(0xFF2B3A5E),
        heroOverlayStart = Color(0xF0080D1A),
        heroOverlayEnd = Color(0xB80E1629),
    )

    AppThemeOption.TWILIGHT -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF090D1A),
        bgBottom = Color(0xFF141D3B),
        surface = Color(0xFF18223F),
        surfaceElevated = Color(0xFF212E52),
        surfaceSubtle = Color(0xFF10172C),
        navBar = Color(0xFF121A32),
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
        bgBottom = Color(0xFF1B1B20),
        surface = Color(0xFF212127),
        surfaceElevated = Color(0xFF2B2B33),
        surfaceSubtle = Color(0xFF17171C),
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

    AppThemeOption.EMERALD -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF061310),
        bgBottom = Color(0xFF0C201B),
        surface = Color(0xFF112621),
        surfaceElevated = Color(0xFF18332C),
        surfaceSubtle = Color(0xFF0B1B17),
        navBar = Color(0xFF0D1D19),
        outline = Color(0xFF244940),
        textPrimary = Color(0xFFF0FDF4),
        textSecondary = Color(0xFFBAE6D5),
        textMuted = Color(0xFF74A896),
        accent = Color(0xFF34D399),
        onAccent = Color(0xFF032117),
        accentSoft = Color(0xFF0F3D2E),
        secondary = Color(0xFFFBBF24),
        danger = Color(0xFFFB7185),
        success = Color(0xFF4ADE80),
        violet = Color(0xFFA78BFA),
        boardSurfaceTop = Color(0xFF10241F),
        boardSurfaceBottom = Color(0xFF091613),
        emptySocket = Color(0xFF050E0C),
        occupiedSocket = Color(0xFF16322B),
        socketBorder = Color(0xFF295247),
        heroOverlayStart = Color(0xF0061310),
        heroOverlayEnd = Color(0xBA0C201B),
    )

    AppThemeOption.CRIMSON -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF14090E),
        bgBottom = Color(0xFF220E18),
        surface = Color(0xFF27131D),
        surfaceElevated = Color(0xFF331926),
        surfaceSubtle = Color(0xFF1B0C14),
        navBar = Color(0xFF1D0E16),
        outline = Color(0xFF4F273B),
        textPrimary = Color(0xFFFFF1F2),
        textSecondary = Color(0xFFFECDD3),
        textMuted = Color(0xFFB88394),
        accent = Color(0xFFFB7185),
        onAccent = Color(0xFF2B0610),
        accentSoft = Color(0xFF4A1828),
        secondary = Color(0xFFFBBF24),
        danger = Color(0xFFFF6B6B),
        success = Color(0xFF34D399),
        violet = Color(0xFFC084FC),
        boardSurfaceTop = Color(0xFF24111B),
        boardSurfaceBottom = Color(0xFF170A11),
        emptySocket = Color(0xFF0F060B),
        occupiedSocket = Color(0xFF311725),
        socketBorder = Color(0xFF562B40),
        heroOverlayStart = Color(0xF014090E),
        heroOverlayEnd = Color(0xBA220E18),
    )

    AppThemeOption.AMETHYST -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF0D0A1A),
        bgBottom = Color(0xFF181132),
        surface = Color(0xFF1F173D),
        surfaceElevated = Color(0xFF2A204F),
        surfaceSubtle = Color(0xFF140F29),
        navBar = Color(0xFF16102C),
        outline = Color(0xFF41336E),
        textPrimary = Color(0xFFF5F3FF),
        textSecondary = Color(0xFFDDD6FE),
        textMuted = Color(0xFF9E91C7),
        accent = Color(0xFFA78BFA),
        onAccent = Color(0xFF1B0E38),
        accentSoft = Color(0xFF312259),
        secondary = Color(0xFFF472B6),
        danger = Color(0xFFFB7185),
        success = Color(0xFF34D399),
        violet = Color(0xFFC084FC),
        boardSurfaceTop = Color(0xFF1B1436),
        boardSurfaceBottom = Color(0xFF100B22),
        emptySocket = Color(0xFF0A0716),
        occupiedSocket = Color(0xFF271E4B),
        socketBorder = Color(0xFF483978),
        heroOverlayStart = Color(0xF00D0A1A),
        heroOverlayEnd = Color(0xBA181132),
    )

    AppThemeOption.SUNSET -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF140D08),
        bgBottom = Color(0xFF22160D),
        surface = Color(0xFF281B12),
        surfaceElevated = Color(0xFF342418),
        surfaceSubtle = Color(0xFF1B120C),
        navBar = Color(0xFF1E140D),
        outline = Color(0xFF523824),
        textPrimary = Color(0xFFFFF7ED),
        textSecondary = Color(0xFFFED7AA),
        textMuted = Color(0xFFB89272),
        accent = Color(0xFFFB923C),
        onAccent = Color(0xFF291100),
        accentSoft = Color(0xFF4D2912),
        secondary = Color(0xFFFACC15),
        danger = Color(0xFFFB7185),
        success = Color(0xFF34D399),
        violet = Color(0xFFA78BFA),
        boardSurfaceTop = Color(0xFF241810),
        boardSurfaceBottom = Color(0xFF160E09),
        emptySocket = Color(0xFF0E0805),
        occupiedSocket = Color(0xFF322217),
        socketBorder = Color(0xFF5A3F2A),
        heroOverlayStart = Color(0xF0140D08),
        heroOverlayEnd = Color(0xBA22160D),
    )

    AppThemeOption.MONOCHROME -> SumBreakPalette(
        option = option,
        isLight = false,
        bgTop = Color(0xFF09090B),
        bgBottom = Color(0xFF121216),
        surface = Color(0xFF18181D),
        surfaceElevated = Color(0xFF23232A),
        surfaceSubtle = Color(0xFF101014),
        navBar = Color(0xFF121216),
        outline = Color(0xFF34343D),
        textPrimary = Color(0xFFFAFAFA),
        textSecondary = Color(0xFFD4D4D8),
        textMuted = Color(0xFF8A8A94),
        accent = Color(0xFFF4F4F5),
        onAccent = Color(0xFF09090B),
        accentSoft = Color(0xFF2E2E36),
        secondary = Color(0xFF38BDF8),
        danger = Color(0xFFFB7185),
        success = Color(0xFF34D399),
        violet = Color(0xFFA78BFA),
        boardSurfaceTop = Color(0xFF17171B),
        boardSurfaceBottom = Color(0xFF0D0D10),
        emptySocket = Color(0xFF070709),
        occupiedSocket = Color(0xFF212128),
        socketBorder = Color(0xFF3A3A44),
        heroOverlayStart = Color(0xF009090B),
        heroOverlayEnd = Color(0xBA18181D),
    )
}

private fun lightPaletteFor(option: AppThemeOption): SumBreakPalette = when (option) {
    AppThemeOption.OBSIDIAN -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFF4F6FA),
        bgBottom = Color(0xFFE9EEF7),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFF8FAFC),
        surfaceSubtle = Color(0xFFEDF2F8),
        navBar = Color(0xFFFCFDFF),
        outline = Color(0xFFD3DCEB),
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
        boardSurfaceTop = Color(0xFFE3E9F4),
        boardSurfaceBottom = Color(0xFFD5DFEE),
        emptySocket = Color(0xFFC5D0E0),
        occupiedSocket = Color(0xFFEBF0F8),
        socketBorder = Color(0xFFB3C0D4),
        heroOverlayStart = Color(0xEB0F172A),
        heroOverlayEnd = Color(0xAD1E293B),
    )

    AppThemeOption.TWILIGHT -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFF1F6FA),
        bgBottom = Color(0xFFE3EEF6),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFF6FAFD),
        surfaceSubtle = Color(0xFFE8F1F8),
        navBar = Color(0xFFFAFDFF),
        outline = Color(0xFFC9DCE8),
        textPrimary = Color(0xFF0B192C),
        textSecondary = Color(0xFF3E5670),
        textMuted = Color(0xFF607892),
        accent = Color(0xFF0891B2),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFD8F3FA),
        secondary = Color(0xFFD97706),
        danger = Color(0xFFE11D48),
        success = Color(0xFF059669),
        violet = Color(0xFF6D28D9),
        boardSurfaceTop = Color(0xFFDFECF5),
        boardSurfaceBottom = Color(0xFFCFE1EE),
        emptySocket = Color(0xFFBED3E3),
        occupiedSocket = Color(0xFFEAF3FA),
        socketBorder = Color(0xFFA7C1D6),
        heroOverlayStart = Color(0xEB0B192C),
        heroOverlayEnd = Color(0xAD162D4C),
    )

    AppThemeOption.GRAPHITE -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFF6F5F2),
        bgBottom = Color(0xFFECEAE4),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFAF9F7),
        surfaceSubtle = Color(0xFFF1EFEA),
        navBar = Color(0xFFFDFCFA),
        outline = Color(0xFFDDD8CE),
        textPrimary = Color(0xFF1C1917),
        textSecondary = Color(0xFF57534E),
        textMuted = Color(0xFF78716C),
        accent = Color(0xFFD97706),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFFEF3C7),
        secondary = Color(0xFF0284C7),
        danger = Color(0xFFDC2626),
        success = Color(0xFF16A34A),
        violet = Color(0xFF7C3AED),
        boardSurfaceTop = Color(0xFFE8E4DC),
        boardSurfaceBottom = Color(0xFFDBD5CA),
        emptySocket = Color(0xFFCBC3B6),
        occupiedSocket = Color(0xFFF2EFE9),
        socketBorder = Color(0xFFBDB4A5),
        heroOverlayStart = Color(0xEB1C1917),
        heroOverlayEnd = Color(0xAD292524),
    )

    AppThemeOption.EMERALD -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFF1F9F5),
        bgBottom = Color(0xFFE3F2EB),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFF7FCF9),
        surfaceSubtle = Color(0xFFE9F5EE),
        navBar = Color(0xFFFAFEFC),
        outline = Color(0xFFC8E2D5),
        textPrimary = Color(0xFF0B241B),
        textSecondary = Color(0xFF395E50),
        textMuted = Color(0xFF5A8071),
        accent = Color(0xFF059669),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFD1FAE5),
        secondary = Color(0xFFD97706),
        danger = Color(0xFFE11D48),
        success = Color(0xFF047857),
        violet = Color(0xFF7C3AED),
        boardSurfaceTop = Color(0xFFDCEEE4),
        boardSurfaceBottom = Color(0xFFCDE4D8),
        emptySocket = Color(0xFFBAD6C8),
        occupiedSocket = Color(0xFFEBF6F0),
        socketBorder = Color(0xFFA3C6B4),
        heroOverlayStart = Color(0xEB0B241B),
        heroOverlayEnd = Color(0xAD133B2C),
    )

    AppThemeOption.CRIMSON -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFFCF4F6),
        bgBottom = Color(0xFFF6E6EB),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFFF8FA),
        surfaceSubtle = Color(0xFFF9ECF0),
        navBar = Color(0xFFFFFAFB),
        outline = Color(0xFFEBCDD6),
        textPrimary = Color(0xFF2B0E18),
        textSecondary = Color(0xFF6B3D4D),
        textMuted = Color(0xFF8E5E6F),
        accent = Color(0xFFE11D48),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFFFE4E9),
        secondary = Color(0xFFD97706),
        danger = Color(0xFFBE123C),
        success = Color(0xFF059669),
        violet = Color(0xFF7C3AED),
        boardSurfaceTop = Color(0xFFF3DFE6),
        boardSurfaceBottom = Color(0xFFEBD0DA),
        emptySocket = Color(0xFFDDBAC6),
        occupiedSocket = Color(0xFFFBF0F4),
        socketBorder = Color(0xFFCCA3B2),
        heroOverlayStart = Color(0xEB2B0E18),
        heroOverlayEnd = Color(0xAD451727),
    )

    AppThemeOption.AMETHYST -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFF6F4FC),
        bgBottom = Color(0xFFEBE6F8),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFAF8FF),
        surfaceSubtle = Color(0xFFF0ECFA),
        navBar = Color(0xFFFCFAFF),
        outline = Color(0xFFD8CEEE),
        textPrimary = Color(0xFF1D1338),
        textSecondary = Color(0xFF52447A),
        textMuted = Color(0xFF74669E),
        accent = Color(0xFF7C3AED),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFEDE9FE),
        secondary = Color(0xFFDB2777),
        danger = Color(0xFFE11D48),
        success = Color(0xFF059669),
        violet = Color(0xFF6D28D9),
        boardSurfaceTop = Color(0xFFE7E0F6),
        boardSurfaceBottom = Color(0xFFD9CFF0),
        emptySocket = Color(0xFFC8BCE6),
        occupiedSocket = Color(0xFFF3EFFB),
        socketBorder = Color(0xFFB3A4D8),
        heroOverlayStart = Color(0xEB1D1338),
        heroOverlayEnd = Color(0xAD2E1F57),
    )

    AppThemeOption.SUNSET -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFFCF6F0),
        bgBottom = Color(0xFFF6E9DC),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFFFAF5),
        surfaceSubtle = Color(0xFFF8EEE4),
        navBar = Color(0xFFFFFCFA),
        outline = Color(0xFFEBD4BE),
        textPrimary = Color(0xFF2B1608),
        textSecondary = Color(0xFF6E472D),
        textMuted = Color(0xFF8E674D),
        accent = Color(0xFFEA580C),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFFFEDD5),
        secondary = Color(0xFFCA8A04),
        danger = Color(0xFFDC2626),
        success = Color(0xFF059669),
        violet = Color(0xFF7C3AED),
        boardSurfaceTop = Color(0xFFF2E2D2),
        boardSurfaceBottom = Color(0xFFEAD4BE),
        emptySocket = Color(0xFFDDC0A4),
        occupiedSocket = Color(0xFFFAF1E8),
        socketBorder = Color(0xFFCAAB8C),
        heroOverlayStart = Color(0xEB2B1608),
        heroOverlayEnd = Color(0xAD47250F),
    )

    AppThemeOption.MONOCHROME -> SumBreakPalette(
        option = option,
        isLight = true,
        bgTop = Color(0xFFF5F5F7),
        bgBottom = Color(0xFFE9E9EE),
        surface = Color(0xFFFFFFFF),
        surfaceElevated = Color(0xFFFAFAFC),
        surfaceSubtle = Color(0xFFEEEEF2),
        navBar = Color(0xFFFCFCFD),
        outline = Color(0xFFD4D4DC),
        textPrimary = Color(0xFF111115),
        textSecondary = Color(0xFF4A4A55),
        textMuted = Color(0xFF6E6E7A),
        accent = Color(0xFF18181B),
        onAccent = Color(0xFFFFFFFF),
        accentSoft = Color(0xFFE4E4E7),
        secondary = Color(0xFF0284C7),
        danger = Color(0xFFE11D48),
        success = Color(0xFF059669),
        violet = Color(0xFF7C3AED),
        boardSurfaceTop = Color(0xFFE5E5EA),
        boardSurfaceBottom = Color(0xFFD8D8E0),
        emptySocket = Color(0xFFC6C6D0),
        occupiedSocket = Color(0xFFF0F0F5),
        socketBorder = Color(0xFFB2B2BE),
        heroOverlayStart = Color(0xEB111115),
        heroOverlayEnd = Color(0xAD27272E),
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
