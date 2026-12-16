package com.example.live

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class LiveActivityDismissReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_UNPIN_LIVE_ACTIVITY,
            ACTION_DISMISS_LIVE_ACTIVITY,
            -> {
                val runId = intent.getStringExtra(EXTRA_RUN_ID)
                LiveActivityManager.onUserDismissedLiveActivity(context, runId)
            }
        }
    }

    companion object {
        const val ACTION_UNPIN_LIVE_ACTIVITY = "com.example.live.ACTION_UNPIN_LIVE_ACTIVITY"
        const val ACTION_DISMISS_LIVE_ACTIVITY = "com.example.live.ACTION_DISMISS_LIVE_ACTIVITY"
        const val EXTRA_RUN_ID = "extra_run_id"
    }
}
