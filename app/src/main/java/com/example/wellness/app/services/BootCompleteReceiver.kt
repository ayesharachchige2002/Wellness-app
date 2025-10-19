package com.example.wellness.app.services

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.wellness.app.utils.WorkManagerHelper

class BootCompleteReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            // Restart hydration reminders
            val workManagerHelper = WorkManagerHelper(context)
            // You might want to check user preferences before restarting
            workManagerHelper.rescheduleIfNeeded(60)
        }
    }
}