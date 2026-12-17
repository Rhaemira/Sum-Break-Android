package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.example.LaunchContract
import com.example.R

class SumBreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { appWidgetId ->
            runCatching {
                updateSingleWidget(context.applicationContext, appWidgetManager, appWidgetId)
            }.onFailure { err ->
                Log.w(TAG, "Failed updating hub widget $appWidgetId", err)
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        runCatching { super.onDeleted(context, appWidgetIds) }
    }

    override fun onDisabled(context: Context) {
        runCatching { super.onDisabled(context) }
    }

    override fun onReceive(context: Context, intent: Intent?) {
        runCatching {
            if (intent != null) {
                super.onReceive(context, intent)
                if (intent.action == ACTION_REFRESH_WIDGET) {
                    SumBreakWidgetUpdater.updateAllWidgets(context)
                }
            }
        }.onFailure { err ->
            Log.w(TAG, "Error handling hub widget broadcast ${intent?.action}", err)
        }
    }

    companion object {
        private const val TAG = "SumBreakWidget"
        const val ACTION_REFRESH_WIDGET = "com.example.widget.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext) ?: return
                val componentName = ComponentName(appContext, SumBreakWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(componentName)
                if (ids.isEmpty()) return
                ids.forEach { appWidgetId ->
                    runCatching {
                        updateSingleWidget(appContext, manager, appWidgetId)
                    }.onFailure { err ->
                        Log.w(TAG, "Failed updating hub widget $appWidgetId", err)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed enumerating hub widgets", err)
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
            val dailyCleared = snapshot.isDailyClearedToday()

            val views = RemoteViews(context.packageName, R.layout.widget_sum_break)
            views.setImageViewBitmap(
                R.id.widget_bg_image,
                WidgetThemeRenderer.renderRoundedPanelBitmap(
                    context = context,
                    widthDp = 320,
                    heightDp = 160,
                    cornerRadiusDp = 24f,
                    topColor = palette.bgTop,
                    bottomColor = palette.bgBottom,
                    borderColor = palette.outline,
                    borderWidthDp = 1.25f,
                ),
            )
            views.setImageViewBitmap(
                R.id.widget_status_card_bg,
                WidgetThemeRenderer.renderRoundedPanelBitmap(
                    context = context,
                    widthDp = 296,
                    heightDp = 72,
                    cornerRadiusDp = 16f,
                    topColor = palette.surfaceElevated,
                    bottomColor = palette.surface,
                    borderColor = palette.outline.copy(alpha = 0.8f),
                ),
            )
            views.setImageViewBitmap(
                R.id.widget_app_icon,
                WidgetThemeRenderer.renderThemedAppIconBitmap(context, theme.iconTheme, sizeDp = 28),
            )
            views.setTextColor(R.id.widget_title, palette.textPrimary.toArgb())
            views.setTextColor(R.id.widget_streak_badge, palette.danger.toArgb())
            views.setTextColor(R.id.widget_stars_badge, palette.secondary.toArgb())
            views.setInt(R.id.widget_btn_refresh, "setColorFilter", palette.textSecondary.toArgb())

            views.setTextViewText(
                R.id.widget_streak_badge,
                context.getString(R.string.widget_streak_format, snapshot.dailyStreak),
            )
            views.setTextViewText(
                R.id.widget_stars_badge,
                context.getString(R.string.widget_stars_format, snapshot.totalStars, snapshot.maxStars),
            )

            // Action pills colored by theme palette
            views.setImageViewBitmap(
                R.id.widget_btn_daily_bg,
                WidgetThemeRenderer.renderPillBitmap(
                    context = context,
                    widthDp = 148,
                    heightDp = 48,
                    cornerRadiusDp = 14f,
                    fillColor = if (dailyCleared) palette.success else palette.accent,
                ),
            )
            views.setTextColor(R.id.widget_btn_daily_label, palette.onAccent.toArgb())

            views.setImageViewBitmap(
                R.id.widget_btn_secondary_bg,
                WidgetThemeRenderer.renderPillBitmap(
                    context = context,
                    widthDp = 148,
                    heightDp = 48,
                    cornerRadiusDp = 14f,
                    fillColor = palette.surfaceElevated,
                    borderColor = palette.outline,
                ),
            )
            views.setTextColor(R.id.widget_btn_secondary_label, palette.textPrimary.toArgb())

            val parsedCells = snapshot.parsedBoardCells()
            if (snapshot.activeBoardInProgress && snapshot.activeLevelTitle.isNotBlank()) {
                views.setTextColor(R.id.widget_status_title, palette.accent.toArgb())
                views.setTextColor(R.id.widget_status_subtitle, palette.textSecondary.toArgb())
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
                    R.id.widget_btn_secondary_label,
                    context.getString(R.string.widget_action_resume),
                )
                if (parsedCells != null) {
                    views.setViewVisibility(R.id.widget_mini_board, View.VISIBLE)
                    views.setImageViewBitmap(
                        R.id.widget_mini_board,
                        WidgetThemeRenderer.renderMiniBoardBitmap(
                            context = context,
                            rows = snapshot.activeBoardRows,
                            cols = snapshot.activeBoardCols,
                            cells = parsedCells,
                            palette = palette,
                            sizeDp = 54,
                        ),
                    )
                } else {
                    views.setViewVisibility(R.id.widget_mini_board, View.GONE)
                }
                views.setOnClickPendingIntent(
                    R.id.widget_status_card,
                    SumBreakWidgetUpdater.launchPendingIntent(context, 201, LaunchContract.DEST_RESUME),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_secondary,
                    SumBreakWidgetUpdater.launchPendingIntent(context, 202, LaunchContract.DEST_RESUME),
                )
            } else {
                views.setViewVisibility(R.id.widget_mini_board, View.GONE)
                views.setTextColor(
                    R.id.widget_status_title,
                    (if (dailyCleared) palette.success else palette.accent).toArgb(),
                )
                views.setTextColor(R.id.widget_status_subtitle, palette.textSecondary.toArgb())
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
                    R.id.widget_btn_secondary_label,
                    context.getString(R.string.widget_action_endless),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_status_card,
                    SumBreakWidgetUpdater.launchPendingIntent(context, 203, LaunchContract.DEST_DAILY),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_btn_secondary,
                    SumBreakWidgetUpdater.launchPendingIntent(context, 204, LaunchContract.DEST_ENDLESS),
                )
            }

            views.setTextViewText(
                R.id.widget_btn_daily_label,
                if (dailyCleared) {
                    context.getString(R.string.widget_action_daily_done)
                } else {
                    context.getString(R.string.widget_action_daily)
                },
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_daily,
                SumBreakWidgetUpdater.launchPendingIntent(context, 205, LaunchContract.DEST_DAILY),
            )
            views.setOnClickPendingIntent(
                R.id.widget_title,
                SumBreakWidgetUpdater.launchPendingIntent(context, 206, LaunchContract.DEST_HOME),
            )
            views.setOnClickPendingIntent(
                R.id.widget_app_icon,
                SumBreakWidgetUpdater.launchPendingIntent(context, 207, LaunchContract.DEST_HOME),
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
    }
}
