package com.example.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.LaunchContract
import com.example.MainActivity
import com.example.engine.Difficulty

object SumBreakWidgetUpdater {
    fun updateAllWidgets(context: Context) {
        val appContext = context.applicationContext
        runCatching { SumBreakWidgetProvider.updateAllWidgets(appContext) }
        runCatching { DailyPulseWidgetProvider.updateAllWidgets(appContext) }
        runCatching { QuickPlayWidgetProvider.updateAllWidgets(appContext) }
    }

    fun launchPendingIntent(
        context: Context,
        requestCode: Int,
        destination: String,
        presetGridSize: Int? = null,
        presetDifficulty: Difficulty? = null,
        presetWildcard: Boolean? = null,
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(LaunchContract.EXTRA_LAUNCH_DESTINATION, destination)
            if (presetGridSize != null) {
                putExtra(LaunchContract.EXTRA_PRESET_GRID_SIZE, presetGridSize)
            }
            if (presetDifficulty != null) {
                putExtra(LaunchContract.EXTRA_PRESET_DIFFICULTY, presetDifficulty.name)
            }
            if (presetWildcard != null) {
                putExtra(LaunchContract.EXTRA_PRESET_WILDCARD, presetWildcard)
            }
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
