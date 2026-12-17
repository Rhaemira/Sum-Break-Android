package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.example.LaunchContract
import com.example.R
import com.example.data.SumBreakRepository

class DailyPulseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val componentName = ComponentName(appContext, DailyPulseWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(componentName)
            ids.forEach { appWidgetId ->
                updateSingleWidget(appContext, manager, appWidgetId)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
        ) {
            val snapshot = WidgetStateStore.read(context)
            val theme = WidgetStateStore.resolveWidgetTheme(context, snapshot)
            val palette = theme.palette
            val todayKey = SumBreakRepository.todayDateKey()
            val dailyCleared = snapshot.isDailyClearedToday(todayKey)

            val views = RemoteViews(context.packageName, R.layout.widget_daily_pulse)
            views.setImageViewBitmap(
                R.id.daily_widget_bg_image,
                WidgetThemeRenderer.renderRoundedPanelBitmap(
                    context = context,
                    widthDp = 160,
                    heightDp = 160,
                    cornerRadiusDp = 24f,
                    topColor = palette.bgTop,
                    bottomColor = palette.bgBottom,
                    borderColor = if (dailyCleared) palette.success else palette.outline,
                    borderWidthDp = 1.25f,
                ),
            )
            views.setImageViewBitmap(
                R.id.daily_widget_app_icon,
                WidgetThemeRenderer.renderThemedAppIconBitmap(context, theme.iconTheme, sizeDp = 26),
            )
            views.setTextViewText(R.id.daily_widget_date, todayKey.takeLast(5))
            views.setTextColor(R.id.daily_widget_date, palette.textMuted.toArgb())

            views.setTextViewText(R.id.daily_widget_streak_num, "${snapshot.dailyStreak}d")
            views.setTextColor(
                R.id.daily_widget_streak_num,
                (if (snapshot.dailyStreak > 0) palette.danger else palette.textPrimary).toArgb(),
            )
            views.setTextColor(R.id.daily_widget_streak_label, palette.textSecondary.toArgb())

            val masteryProgress = snapshot.totalStars.toFloat() / snapshot.maxStars.coerceAtLeast(1)
            views.setImageViewBitmap(
                R.id.daily_widget_progress_bar,
                WidgetThemeRenderer.renderProgressBarBitmap(
                    context = context,
                    widthDp = 136,
                    heightDp = 6,
                    progress = masteryProgress,
                    trackColor = palette.surfaceSubtle,
                    fillColor = palette.secondary,
                ),
            )
            views.setTextViewText(
                R.id.daily_widget_stars_text,
                "${snapshot.totalStars}/${snapshot.maxStars} ★ • ${snapshot.levelsCompleted}/${snapshot.totalLevels}",
            )
            views.setTextColor(R.id.daily_widget_stars_text, palette.secondary.toArgb())

            views.setImageViewBitmap(
                R.id.daily_widget_cta_bg,
                WidgetThemeRenderer.renderPillBitmap(
                    context = context,
                    widthDp = 136,
                    heightDp = 48,
                    cornerRadiusDp = 14f,
                    fillColor = if (dailyCleared) palette.success else palette.accent,
                ),
            )
            views.setTextViewText(
                R.id.daily_widget_cta_label,
                if (dailyCleared) context.getString(R.string.widget_action_daily_done)
                else context.getString(R.string.widget_action_daily),
            )
            views.setTextColor(R.id.daily_widget_cta_label, palette.onAccent.toArgb())

            views.setOnClickPendingIntent(
                R.id.daily_widget_root,
                SumBreakWidgetUpdater.launchPendingIntent(context, 301, LaunchContract.DEST_STATS),
            )
            views.setOnClickPendingIntent(
                R.id.daily_widget_cta,
                SumBreakWidgetUpdater.launchPendingIntent(context, 302, LaunchContract.DEST_DAILY),
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
