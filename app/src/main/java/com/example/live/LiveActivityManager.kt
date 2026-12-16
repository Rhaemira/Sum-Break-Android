package com.example.live

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.LaunchContract
import com.example.MainActivity
import com.example.R
import com.example.engine.BoardState
import com.example.viewmodel.GameMode
import com.example.viewmodel.GameUiState

object LiveActivityProgressCalculator {
    fun computeProgressPercent(initialTileCount: Int, remainingTiles: Int): Int {
        val totalMerges = (initialTileCount - 1).coerceAtLeast(1)
        val mergedCount = (initialTileCount - remainingTiles).coerceIn(0, totalMerges)
        return ((mergedCount * 100f) / totalMerges.toFloat()).toInt().coerceIn(0, 100)
    }

    fun formatStatusChip(
        remainingTiles: Int,
        isWorkerBusy: Boolean,
        isDeadEnd: Boolean,
        isVictory: Boolean,
    ): String = when {
        isVictory -> "CLEAR!"
        isWorkerBusy -> "SOLVING"
        isDeadEnd -> "LOCKED"
        else -> "${remainingTiles} left".take(7)
    }
}

object LiveActivityManager {
    const val CHANNEL_ID = "sum_break_live_activity"
    private const val NOTIFICATION_ID = 4201
    private const val PREFS_NAME = "sumbreak_live_activity_prefs"
    private const val KEY_DISMISSED_RUN_ID = "dismissed_run_id"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun canPostPromotedLiveUpdates(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        val nm = context.getSystemService(NotificationManager::class.java) ?: return false
        return nm.canPostPromotedNotifications()
    }

    fun isRunDismissed(context: Context, runId: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_DISMISSED_RUN_ID, null) == runId
    }

    fun clearDismissal(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_DISMISSED_RUN_ID)
            .apply()
    }

    fun onUserDismissedLiveActivity(context: Context, runId: String?) {
        if (!runId.isNullOrBlank()) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_DISMISSED_RUN_ID, runId)
                .apply()
        }
        cancel(context)
    }

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = nm.getNotificationChannel(CHANNEL_ID)
        if (existing != null && existing.importance != NotificationManager.IMPORTANCE_MIN) {
            return
        }
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.live_activity_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.live_activity_channel_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    @SuppressLint("MissingPermission")
    fun updateForGame(
        context: Context,
        state: GameUiState,
        runId: String,
        enabledByUser: Boolean,
        workerCount: Int,
    ) {
        if (!enabledByUser || !hasNotificationPermission(context)) {
            cancel(context)
            return
        }
        if (isRunDismissed(context, runId)) {
            return
        }

        ensureChannel(context)

        val initialCount = state.level.initialCells
            .count { it != BoardState.EMPTY }
            .coerceAtLeast(2)
        val remaining = state.board.nonEmptyCount.coerceAtLeast(1)
        val isVictory = state.victory != null
        val progressPercent = if (isVictory) {
            100
        } else {
            LiveActivityProgressCalculator.computeProgressPercent(initialCount, remaining)
        }

        val modeLabel = when (state.mode) {
            GameMode.CAMPAIGN -> "Campaign"
            GameMode.DAILY -> "Daily Challenge"
            GameMode.ENDLESS -> "Endless Arcade"
        }

        val subText = if (state.isWorkerBusy) {
            "$workerCount Workers scanning"
        } else {
            "$modeLabel • ${state.level.rows}×${state.level.cols}"
        }

        val title = if (isVictory) {
            context.getString(R.string.live_title_cleared, state.level.title)
        } else {
            context.getString(R.string.live_title_active, state.level.title)
        }

        val contentText = when {
            isVictory -> context.getString(
                R.string.live_body_cleared,
                state.moves,
                state.score,
                state.victory.stars,
            )
            state.isWorkerBusy -> context.getString(
                R.string.live_body_worker,
                workerCount,
                remaining,
            )
            state.isDeadEnd -> context.getString(
                R.string.live_body_locked,
                remaining,
            )
            else -> context.getString(
                R.string.live_body_active,
                remaining,
                state.moves,
                state.score,
            )
        }

        val statusChip = LiveActivityProgressCalculator.formatStatusChip(
            remainingTiles = remaining,
            isWorkerBusy = state.isWorkerBusy,
            isDeadEnd = state.isDeadEnd,
            isVictory = isVictory,
        )

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(LaunchContract.EXTRA_LAUNCH_DESTINATION, LaunchContract.DEST_RESUME)
        }
        val openPendingIntent = PendingIntent.getActivity(
            context,
            101,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val unpinIntent = Intent(context, LiveActivityDismissReceiver::class.java).apply {
            action = LiveActivityDismissReceiver.ACTION_UNPIN_LIVE_ACTIVITY
            putExtra(LiveActivityDismissReceiver.EXTRA_RUN_ID, runId)
        }
        val unpinPendingIntent = PendingIntent.getBroadcast(
            context,
            102,
            unpinIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val deleteIntent = Intent(context, LiveActivityDismissReceiver::class.java).apply {
            action = LiveActivityDismissReceiver.ACTION_DISMISS_LIVE_ACTIVITY
            putExtra(LiveActivityDismissReceiver.EXTRA_RUN_ID, runId)
        }
        val deletePendingIntent = PendingIntent.getBroadcast(
            context,
            103,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val startTimeMs = System.currentTimeMillis() - (state.elapsedSeconds.coerceAtLeast(0) * 1000L)

        val notification: Notification = if (Build.VERSION.SDK_INT >= 36) {
            buildApi36LiveUpdate(
                context = context,
                title = title,
                contentText = contentText,
                subText = subText,
                statusChip = statusChip,
                progressPercent = progressPercent,
                isVictory = isVictory,
                isDeadEnd = state.isDeadEnd,
                isWorkerBusy = state.isWorkerBusy,
                startTimeMs = startTimeMs,
                openPendingIntent = openPendingIntent,
                unpinPendingIntent = unpinPendingIntent,
                deletePendingIntent = deletePendingIntent,
            )
        } else {
            buildLegacyProgressNotification(
                context = context,
                title = title,
                contentText = contentText,
                subText = subText,
                progressPercent = progressPercent,
                isVictory = isVictory,
                isDeadEnd = state.isDeadEnd,
                isWorkerBusy = state.isWorkerBusy,
                startTimeMs = startTimeMs,
                openPendingIntent = openPendingIntent,
                unpinPendingIntent = unpinPendingIntent,
                deletePendingIntent = deletePendingIntent,
            )
        }

        try {
            val nm = context.getSystemService(NotificationManager::class.java)
            nm?.notify(NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
            // Permission may have been revoked between check and notify
        }
    }

    @RequiresApi(36)
    private fun buildApi36LiveUpdate(
        context: Context,
        title: String,
        contentText: String,
        subText: String,
        statusChip: String,
        progressPercent: Int,
        isVictory: Boolean,
        isDeadEnd: Boolean,
        isWorkerBusy: Boolean,
        startTimeMs: Long,
        openPendingIntent: PendingIntent,
        unpinPendingIntent: PendingIntent,
        deletePendingIntent: PendingIntent,
    ): Notification {
        val activeColor = when {
            isVictory -> 0xFF34D399.toInt()
            isDeadEnd -> 0xFFFB7185.toInt()
            isWorkerBusy -> 0xFFFBBF24.toInt()
            else -> 0xFF22D3EE.toInt()
        }
        val trackColor = 0xFF334155.toInt()

        val segments = when {
            progressPercent <= 0 -> listOf(
                Notification.ProgressStyle.Segment(100).setColor(trackColor),
            )
            progressPercent >= 100 -> listOf(
                Notification.ProgressStyle.Segment(100).setColor(activeColor),
            )
            else -> listOf(
                Notification.ProgressStyle.Segment(progressPercent).setColor(activeColor),
                Notification.ProgressStyle.Segment(100 - progressPercent).setColor(trackColor),
            )
        }

        val points = listOf(
            Notification.ProgressStyle.Point(50).setColor(0xFFFBBF24.toInt()),
            Notification.ProgressStyle.Point(100).setColor(0xFF34D399.toInt()),
        )

        val progressStyle = Notification.ProgressStyle()
            .setStyledByProgress(false)
            .setProgress(progressPercent)
            .setProgressTrackerIcon(
                Icon.createWithResource(context, R.drawable.ic_live_tile_tracker),
            )
            .setProgressSegments(segments)
            .setProgressPoints(points)

        val builder = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_live_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setSubText(subText)
            .setShortCriticalText(statusChip)
            .setRequestPromotedOngoing(!isVictory)
            .setOngoing(!isVictory)
            .setAutoCancel(isVictory)
            .setOnlyAlertOnce(true)
            .setWhen(startTimeMs)
            .setShowWhen(true)
            .setUsesChronometer(!isVictory && !isDeadEnd)
            .setStyle(progressStyle)
            .setContentIntent(openPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .addAction(
                Notification.Action.Builder(
                    null,
                    context.getString(R.string.live_action_open),
                    openPendingIntent,
                ).build(),
            )

        if (!isVictory) {
            builder.addAction(
                Notification.Action.Builder(
                    null,
                    context.getString(R.string.live_action_unpin),
                    unpinPendingIntent,
                ).build(),
            )
        }

        return builder.build()
    }

    private fun buildLegacyProgressNotification(
        context: Context,
        title: String,
        contentText: String,
        subText: String,
        progressPercent: Int,
        isVictory: Boolean,
        isDeadEnd: Boolean,
        isWorkerBusy: Boolean,
        startTimeMs: Long,
        openPendingIntent: PendingIntent,
        unpinPendingIntent: PendingIntent,
        deletePendingIntent: PendingIntent,
    ): Notification {
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_live_notification)
            .setContentTitle(title)
            .setContentText(contentText)
            .setSubText(subText)
            .setOngoing(!isVictory)
            .setAutoCancel(isVictory)
            .setOnlyAlertOnce(true)
            .setWhen(startTimeMs)
            .setShowWhen(true)
            .setUsesChronometer(!isVictory && !isDeadEnd)
            .setProgress(100, progressPercent, isWorkerBusy)
            .setContentIntent(openPendingIntent)
            .setDeleteIntent(deletePendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .addAction(0, context.getString(R.string.live_action_open), openPendingIntent)

        if (!isVictory) {
            builder.addAction(0, context.getString(R.string.live_action_unpin), unpinPendingIntent)
        }

        return builder.build()
    }

    fun cancel(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java)
        nm?.cancel(NOTIFICATION_ID)
    }
}
