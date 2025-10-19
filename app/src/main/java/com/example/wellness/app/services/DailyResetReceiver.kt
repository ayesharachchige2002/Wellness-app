package com.example.wellness.app.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.wellness.app.data.preferences.SharedPrefManager

class DailyResetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_DATE_CHANGED ||
            intent?.action == Intent.ACTION_TIME_CHANGED) {
            // Reset daily data
            val sharedPrefManager = SharedPrefManager(context)
            sharedPrefManager.resetDailyData()
        }
    }
}