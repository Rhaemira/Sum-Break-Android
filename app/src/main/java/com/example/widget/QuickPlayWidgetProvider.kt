package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.example.LaunchContract
import com.example.R
import com.example.engine.Difficulty

class QuickPlayWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        appWidgetIds.forEach { appWidgetId ->
            runCatching {
                updateSingleWidget(context.applicationContext, appWidgetManager, appWidgetId)
            }.onFailure { err ->
                Log.w(TAG, "Failed updating quick play widget $appWidgetId", err)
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
            if (intent != null) super.onReceive(context, intent)
        }.onFailure { err ->
            Log.w(TAG, "Error handling quick play widget broadcast ${intent?.action}", err)
        }
    }

    companion object {
        private const val TAG = "QuickPlayWidget"

        fun updateAllWidgets(context: Context) {
            runCatching {
                val appContext = context.applicationContext
                val manager = AppWidgetManager.getInstance(appContext) ?: return
                val componentName = ComponentName(appContext, QuickPlayWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(componentName)
                if (ids.isEmpty()) return
                ids.forEach { appWidgetId ->
                    runCatching {
                        updateSingleWidget(appContext, manager, appWidgetId)
                    }.onFailure { err ->
                        Log.w(TAG, "Failed updating quick play widget $appWidgetId", err)
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed enumerating quick play widgets", err)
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

            val views = RemoteViews(context.packageName, R.layout.widget_quick_play)
            views.setImageViewBitmap(
                R.id.quick_widget_bg_image,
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
                R.id.quick_widget_app_icon,
                WidgetThemeRenderer.renderThemedAppIconBitmap(context, theme.iconTheme, sizeDp = 26),
            )
            views.setTextColor(R.id.quick_widget_title, palette.textPrimary.toArgb())
            views.setTextViewText(R.id.quick_widget_score, "${snapshot.totalScore} pts")
            views.setTextColor(R.id.quick_widget_score, palette.secondary.toArgb())

            views.setImageViewBitmap(
                R.id.quick_widget_status_bg,
                WidgetThemeRenderer.renderRoundedPanelBitmap(
                    context = context,
                    widthDp = 296,
                    heightDp = 64,
                    cornerRadiusDp = 16f,
                    topColor = palette.surfaceElevated,
                    bottomColor = palette.surface,
                    borderColor = palette.outline.copy(alpha = 0.8f),
                ),
            )

            if (snapshot.activeBoardInProgress && snapshot.activeLevelTitle.isNotBlank()) {
                views.setTextViewText(
                    R.id.quick_widget_mastery_title,
                    context.getString(
                        R.string.widget_active_board_title,
                        snapshot.activeLevelTitle,
                        snapshot.activeGridLabel,
                    ),
                )
                views.setTextViewText(
                    R.id.quick_widget_mastery_value,
                    "${snapshot.activeRemainingTiles} left",
                )
                views.setOnClickPendingIntent(
                    R.id.quick_widget_status_card,
                    SumBreakWidgetUpdater.launchPendingIntent(context, 401, LaunchContract.DEST_RESUME),
                )
            } else {
                views.setTextViewText(
                    R.id.quick_widget_mastery_title,
                    context.getString(
                        R.string.widget_mastery_worlds_format,
                        snapshot.levelsCompleted,
                        snapshot.totalLevels,
                    ),
                )
                views.setTextViewText(
                    R.id.quick_widget_mastery_value,
                    "${snapshot.totalStars}/${snapshot.maxStars} ★",
                )
                views.setOnClickPendingIntent(
                    R.id.quick_widget_status_card,
                    SumBreakWidgetUpdater.launchPendingIntent(context, 402, LaunchContract.DEST_STATS),
                )
            }
            views.setTextColor(R.id.quick_widget_mastery_title, palette.textPrimary.toArgb())
            views.setTextColor(R.id.quick_widget_mastery_value, palette.accent.toArgb())

            val masteryProgress = snapshot.totalStars.toFloat() / snapshot.maxStars.coerceAtLeast(1)
            views.setImageViewBitmap(
                R.id.quick_widget_mastery_bar,
                WidgetThemeRenderer.renderProgressBarBitmap(
                    context = context,
                    widthDp = 264,
                    heightDp = 7,
                    progress = masteryProgress,
                    trackColor = palette.surfaceSubtle,
                    fillColor = palette.accent,
                ),
            )

            // 3 Quick-Launch Preset Pills
            views.setImageViewBitmap(
                R.id.quick_btn_4x4_bg,
                WidgetThemeRenderer.renderPillBitmap(
                    context = context,
                    widthDp = 94,
                    heightDp = 48,
                    cornerRadiusDp = 14f,
                    fillColor = palette.surfaceElevated,
                    borderColor = palette.outline,
                ),
            )
            views.setTextColor(R.id.quick_btn_4x4_label, palette.textPrimary.toArgb())
            views.setOnClickPendingIntent(
                R.id.quick_btn_4x4,
                SumBreakWidgetUpdater.launchPendingIntent(
                    context = context,
                    requestCode = 403,
                    destination = LaunchContract.DEST_ENDLESS_PRESET,
                    presetGridSize = 4,
                    presetDifficulty = Difficulty.TACTICAL,
                    presetWildcard = true,
                ),
            )

            views.setImageViewBitmap(
                R.id.quick_btn_5x5_bg,
                WidgetThemeRenderer.renderPillBitmap(
                    context = context,
                    widthDp = 94,
                    heightDp = 48,
                    cornerRadiusDp = 14f,
                    fillColor = palette.accent,
                ),
            )
            views.setTextColor(R.id.quick_btn_5x5_label, palette.onAccent.toArgb())
            views.setOnClickPendingIntent(
                R.id.quick_btn_5x5,
                SumBreakWidgetUpdater.launchPendingIntent(
                    context = context,
                    requestCode = 404,
                    destination = LaunchContract.DEST_ENDLESS_PRESET,
                    presetGridSize = 5,
                    presetDifficulty = Difficulty.CHALLENGING,
                    presetWildcard = true,
                ),
            )

            views.setImageViewBitmap(
                R.id.quick_btn_6x6_bg,
                WidgetThemeRenderer.renderPillBitmap(
                    context = context,
                    widthDp = 94,
                    heightDp = 48,
                    cornerRadiusDp = 14f,
                    fillColor = palette.surfaceElevated,
                    borderColor = palette.outline,
                ),
            )
            views.setTextColor(R.id.quick_btn_6x6_label, palette.textPrimary.toArgb())
            views.setOnClickPendingIntent(
                R.id.quick_btn_6x6,
                SumBreakWidgetUpdater.launchPendingIntent(
                    context = context,
                    requestCode = 405,
                    destination = LaunchContract.DEST_ENDLESS_PRESET,
                    presetGridSize = 6,
                    presetDifficulty = Difficulty.MASTER,
                    presetWildcard = true,
                ),
            )

            views.setOnClickPendingIntent(
                R.id.quick_widget_app_icon,
                SumBreakWidgetUpdater.launchPendingIntent(context, 406, LaunchContract.DEST_ENDLESS),
            )
            views.setOnClickPendingIntent(
                R.id.quick_widget_title,
                SumBreakWidgetUpdater.launchPendingIntent(context, 407, LaunchContract.DEST_ENDLESS),
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
