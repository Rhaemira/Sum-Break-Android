package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.LaunchContract
import com.example.MainActivity
import com.example.R

class SumBreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { appWidgetId ->
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH_WIDGET) {
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext) ?: return
            val componentName = ComponentName(appContext, SumBreakWidgetProvider::class.java)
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
            val dailyCleared = snapshot.isDailyClearedToday()

            val views = RemoteViews(context.packageName, R.layout.widget_sum_break)
            views.setTextViewText(
                R.id.widget_streak_badge,
                context.getString(R.string.widget_streak_format, snapshot.dailyStreak),
            )
            views.setTextViewText(
                R.id.widget_stars_badge,
                context.getString(R.string.widget_stars_format, snapshot.totalStars, snapshot.maxStars),
            )

            if (snapshot.activeBoardInProgress && snapshot.activeLevelTitle.isNotBlank()) {
                views.setTextViewText(
                    R.id.widget_status_title,
                    context.getString(
                        R.string.widget_active_board_title,
                        snapshot.activeLevelTitle,
                        snapshot.activeGridLabel,
                    ),
                )
                views.setTextViewText(
                    R.id.widget_status_subtitle,
                    context.getString(R.string.widget_active_board_subtitle, snapshot.activeRemainingTiles),
                )
                views.setTextViewText(
                    R.id.widget_btn_secondary,
                    context.getString(R.string.widget_action_resume),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_status_card,
                    launchPendingIntent(context, 201, LaunchContract.DEST_RESUME),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_secondary,
                    launchPendingIntent(context, 202, LaunchContract.DEST_RESUME),
                )
            } else {
                views.setTextViewText(
                    R.id.widget_status_title,
                    context.getString(R.string.widget_daily_title),
                )
                views.setTextViewText(
                    R.id.widget_status_subtitle,
                    if (dailyCleared) {
                        context.getString(
                            R.string.widget_daily_cleared_summary,
                            snapshot.levelsCompleted,
                            snapshot.totalLevels,
                        )
                    } else {
                        context.getString(R.string.widget_daily_ready)
                    },
                )
                views.setTextViewText(
                    R.id.widget_btn_secondary,
                    context.getString(R.string.widget_action_endless),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_status_card,
                    launchPendingIntent(context, 203, LaunchContract.DEST_DAILY),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_secondary,
                    launchPendingIntent(context, 204, LaunchContract.DEST_ENDLESS),
                )
            }

            views.setTextViewText(
                R.id.widget_btn_daily,
                if (dailyCleared) {
                    context.getString(R.string.widget_action_daily_done)
                } else {
                    context.getString(R.string.widget_action_daily)
                },
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_daily,
                launchPendingIntent(context, 205, LaunchContract.DEST_DAILY),
            )
            views.setOnClickPendingIntent(
                R.id.widget_title,
                launchPendingIntent(context, 206, LaunchContract.DEST_HOME),
            )
            views.setOnClickPendingIntent(
                R.id.widget_app_icon,
                launchPendingIntent(context, 207, LaunchContract.DEST_HOME),
            )

            val refreshIntent = Intent(context, SumBreakWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                208,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            views.setOnClickPendingIntent(R.id.widget_btn_refresh, refreshPendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun launchPendingIntent(
            context: Context,
            requestCode: Int,
            destination: String,
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(LaunchContract.EXTRA_LAUNCH_DESTINATION, destination)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
