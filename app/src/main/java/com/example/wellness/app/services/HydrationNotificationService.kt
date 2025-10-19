package com.example.wellness.app.services

import android.app.Service
import android.content.Intent
import android.os.IBinder

class HydrationNotificationService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Handle notification logic here
        return START_NOT_STICKY
    }
}