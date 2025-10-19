package com.example.wellness.app.services

import android.app.Service
import android.content.Intent
import android.os.IBinder

class HydrationTrackingService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Handle water tracking logic here
        return START_STICKY
    }
}