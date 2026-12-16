package com.example.widget

import android.content.Context
import com.example.data.SumBreakRepository
import com.example.engine.LevelCatalog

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
) {
    fun isDailyClearedToday(todayKey: String = SumBreakRepository.todayDateKey()): Boolean =
        dailyClearedDateKey == todayKey
}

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

    fun read(context: Context): WidgetSnapshot {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WidgetSnapshot(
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
    ) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_ACTIVE_IN_PROGRESS, inProgress)
            .putString(KEY_ACTIVE_TITLE, levelTitle)
            .putString(KEY_ACTIVE_GRID, gridLabel)
            .putInt(KEY_ACTIVE_REMAINING, remainingTiles)
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .clear()
            .apply()
    }
}
