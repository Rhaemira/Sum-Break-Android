package com.example.widget

import android.content.Context
import android.content.res.Configuration
import com.example.data.SumBreakRepository
import com.example.engine.LevelCatalog
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.SumBreakPalette
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.paletteForTheme

data class WidgetSnapshot(
    val dailyClearedDateKey: String = "",
    val dailyStreak: Int = 0,
    val totalStars: Int = 0,
    val maxStars: Int = LevelCatalog.levels.size * 3,
    val levelsCompleted: Int = 0,
    val totalLevels: Int = LevelCatalog.levels.size,
    val totalScore: Long = 0L,
    val activeBoardInProgress: Boolean = false,
    val activeLevelTitle: String = "",
    val activeGridLabel: String = "",
    val activeRemainingTiles: Int = 0,
    val activeBoardRows: Int = 0,
    val activeBoardCols: Int = 0,
    val activeBoardCellsCsv: String = "",
    val activeMoves: Int = 0,
    val themeOptionId: String = AppThemeOption.OBSIDIAN.id,
    val themeModeId: String = ThemeMode.SYSTEM.id,
    val iconThemeOptionId: String = AppThemeOption.OBSIDIAN.id,
) {
    fun isDailyClearedToday(todayKey: String = SumBreakRepository.todayDateKey()): Boolean =
        dailyClearedDateKey == todayKey

    fun parsedBoardCells(): IntArray? {
        if (!activeBoardInProgress || activeBoardRows <= 0 || activeBoardCols <= 0 || activeBoardCellsCsv.isBlank()) {
            return null
        }
        val parts = activeBoardCellsCsv.split(',')
        if (parts.size != activeBoardRows * activeBoardCols) return null
        return IntArray(parts.size) { idx -> parts[idx].toIntOrNull() ?: 0 }
    }
}

data class ResolvedWidgetTheme(
    val palette: SumBreakPalette,
    val iconTheme: AppThemeOption,
    val isDark: Boolean,
)

object WidgetStateStore {
    private const val PREFS_NAME = "sumbreak_widget_state"
    private const val KEY_DAILY_CLEARED_DATE = "daily_cleared_date"
    private const val KEY_DAILY_STREAK = "daily_streak"
    private const val KEY_TOTAL_STARS = "total_stars"
    private const val KEY_LEVELS_COMPLETED = "levels_completed"
    private const val KEY_TOTAL_SCORE = "total_score"
    private const val KEY_ACTIVE_IN_PROGRESS = "active_in_progress"
    private const val KEY_ACTIVE_TITLE = "active_title"
    private const val KEY_ACTIVE_GRID = "active_grid"
    private const val KEY_ACTIVE_REMAINING = "active_remaining"
    private const val KEY_ACTIVE_ROWS = "active_rows"
    private const val KEY_ACTIVE_COLS = "active_cols"
    private const val KEY_ACTIVE_CELLS_CSV = "active_cells_csv"
    private const val KEY_ACTIVE_MOVES = "active_moves"
    private const val KEY_THEME_OPTION = "widget_theme_option"
    private const val KEY_THEME_MODE = "widget_theme_mode"
    private const val KEY_ICON_THEME_OPTION = "widget_icon_theme_option"

    fun read(context: Context): WidgetSnapshot = runCatching {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        WidgetSnapshot(
            dailyClearedDateKey = prefs.getString(KEY_DAILY_CLEARED_DATE, "") ?: "",
            dailyStreak = prefs.getInt(KEY_DAILY_STREAK, 0),
            totalStars = prefs.getInt(KEY_TOTAL_STARS, 0),
            maxStars = LevelCatalog.levels.size * 3,
            levelsCompleted = prefs.getInt(KEY_LEVELS_COMPLETED, 0),
            totalLevels = LevelCatalog.levels.size,
            totalScore = prefs.getLong(KEY_TOTAL_SCORE, 0L),
            activeBoardInProgress = prefs.getBoolean(KEY_ACTIVE_IN_PROGRESS, false),
            activeLevelTitle = prefs.getString(KEY_ACTIVE_TITLE, "") ?: "",
            activeGridLabel = prefs.getString(KEY_ACTIVE_GRID, "") ?: "",
            activeRemainingTiles = prefs.getInt(KEY_ACTIVE_REMAINING, 0),
            activeBoardRows = prefs.getInt(KEY_ACTIVE_ROWS, 0),
            activeBoardCols = prefs.getInt(KEY_ACTIVE_COLS, 0),
            activeBoardCellsCsv = prefs.getString(KEY_ACTIVE_CELLS_CSV, "") ?: "",
            activeMoves = prefs.getInt(KEY_ACTIVE_MOVES, 0),
            themeOptionId = prefs.getString(KEY_THEME_OPTION, AppThemeOption.OBSIDIAN.id)
                ?: AppThemeOption.OBSIDIAN.id,
            themeModeId = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.id)
                ?: ThemeMode.SYSTEM.id,
            iconThemeOptionId = prefs.getString(KEY_ICON_THEME_OPTION, AppThemeOption.OBSIDIAN.id)
                ?: AppThemeOption.OBSIDIAN.id,
        )
    }.getOrElse { WidgetSnapshot() }

    fun resolveWidgetTheme(
        context: Context,
        snapshot: WidgetSnapshot = read(context),
    ): ResolvedWidgetTheme {
        val appTheme = AppThemeOption.fromId(snapshot.themeOptionId)
        val iconTheme = AppThemeOption.fromId(snapshot.iconThemeOptionId)
        val mode = ThemeMode.fromId(snapshot.themeModeId)
        val sysNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val isDark = when (mode) {
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.SYSTEM -> sysNight
        }
        return ResolvedWidgetTheme(
            palette = paletteForTheme(appTheme, darkTheme = isDark),
            iconTheme = iconTheme,
            isDark = isDark,
        )
    }

    fun updateStats(
        context: Context,
        dailyClearedDateKey: String?,
        dailyStreak: Int,
        totalStars: Int,
        levelsCompleted: Int,
        totalScore: Long,
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putString(KEY_DAILY_CLEARED_DATE, dailyClearedDateKey ?: "")
            .putInt(KEY_DAILY_STREAK, dailyStreak)
            .putInt(KEY_TOTAL_STARS, totalStars)
            .putInt(KEY_LEVELS_COMPLETED, levelsCompleted)
            .putLong(KEY_TOTAL_SCORE, totalScore)
            .apply()
    }

    fun updateActiveBoard(
        context: Context,
        inProgress: Boolean,
        levelTitle: String,
        gridLabel: String,
        remainingTiles: Int,
        rows: Int = 0,
        cols: Int = 0,
        cellsCsv: String = "",
        moves: Int = 0,
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVE_IN_PROGRESS, inProgress)
            .putString(KEY_ACTIVE_TITLE, levelTitle)
            .putString(KEY_ACTIVE_GRID, gridLabel)
            .putInt(KEY_ACTIVE_REMAINING, remainingTiles)
            .putInt(KEY_ACTIVE_ROWS, rows)
            .putInt(KEY_ACTIVE_COLS, cols)
            .putString(KEY_ACTIVE_CELLS_CSV, cellsCsv)
            .putInt(KEY_ACTIVE_MOVES, moves)
            .apply()
    }

    fun updateAppearance(
        context: Context,
        themeOption: AppThemeOption,
        themeMode: ThemeMode,
        iconThemeOption: AppThemeOption,
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_THEME_OPTION, themeOption.id)
            .putString(KEY_THEME_MODE, themeMode.id)
            .putString(KEY_ICON_THEME_OPTION, iconThemeOption.id)
            .apply()
    }

    fun clearStatsAndBoard(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_DAILY_CLEARED_DATE)
            .remove(KEY_DAILY_STREAK)
            .remove(KEY_TOTAL_STARS)
            .remove(KEY_LEVELS_COMPLETED)
            .remove(KEY_TOTAL_SCORE)
            .remove(KEY_ACTIVE_IN_PROGRESS)
            .remove(KEY_ACTIVE_TITLE)
            .remove(KEY_ACTIVE_GRID)
            .remove(KEY_ACTIVE_REMAINING)
            .remove(KEY_ACTIVE_ROWS)
            .remove(KEY_ACTIVE_COLS)
            .remove(KEY_ACTIVE_CELLS_CSV)
            .remove(KEY_ACTIVE_MOVES)
            .apply()
    }

    fun clear(context: Context) {
        clearStatsAndBoard(context)
    }
}
