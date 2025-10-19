package com.example.wellness.app.services

import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.wellness.app.data.preferences.SharedPrefManager
import com.example.wellness.app.utils.WorkManagerHelper
import com.example.wellness.app.widget.MyWellnessWidgetProvider

class HydrationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        try {
            when (intent.action) {
                "ADD_WATER_250" -> addWater(context, 250)
                "ADD_WATER_500" -> addWater(context, 500)
                "ADD_WATER_CUSTOM" -> addCustomWater(context, intent.getIntExtra("CUSTOM_AMOUNT", 250))
                "DISMISS_REMINDER" -> dismissReminder(context)
                "OPEN_APP" -> openApp(context)
            }
        } catch (e: Exception) {
            android.util.Log.e("HydrationActionReceiver", "Error handling action", e)
            // show error toast
            Toast.makeText(context, "Error processing action", Toast.LENGTH_SHORT).show()
        }
    }

    private fun addWater(context: Context, amount: Int) {
        val sharedPrefManager = SharedPrefManager(context)
        val workManagerHelper = WorkManagerHelper(context)

        // today water intake
        val todayWater = sharedPrefManager.getTodayWaterIntake()
        val newAmount = todayWater.amount + amount
        val dailyGoal = sharedPrefManager.getWaterGoalWithDefault()

        //  water intake
        val updatedWaterIntake = todayWater.copy(amount = newAmount)
        sharedPrefManager.saveWaterIntake(updatedWaterIntake)

        // notification message for next reminder
        val message = workManagerHelper.getSmartHydrationMessage(newAmount, dailyGoal)
        workManagerHelper.updateHydrationNotificationMessage(message)

        // Show confirmation toast
        showToast(context, "💧 $amount ml added! Total: $newAmount/$dailyGoal ml")

        // Log the action
        android.util.Log.d("HydrationAction", "Added $amount ml. Total: $newAmount ml")

        // Cancel the current notification
        cancelNotification(context)

        // Check if goal was achieved
        if (newAmount >= dailyGoal) {
            showGoalAchievedNotification(context, newAmount, dailyGoal)
        }


        updateAppWidgets(context)


        sendWaterUpdateBroadcast(context, newAmount, dailyGoal)
    }

    private fun addCustomWater(context: Context, amount: Int) {
        if (amount in 1..1000) {
            addWater(context, amount)
        } else {
            showToast(context, "Please enter amount between 1-1000 ml")
        }
    }

    private fun dismissReminder(context: Context) {
        cancelNotification(context)
        showToast(context, "Reminder dismissed")
        android.util.Log.d("HydrationAction", "Reminder dismissed by user")
    }

    private fun openApp(context: Context) {
        try {
            val packageName = context.packageName
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            launchIntent?.apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_water_tab", true)
            }
            context.startActivity(launchIntent)
            cancelNotification(context) // Close notification when app opens
        } catch (e: Exception) {
            android.util.Log.e("HydrationAction", "Error opening app", e)
            showToast(context, "Error opening app")
        }
    }

    private fun cancelNotification(context: Context) {
        try {
            val notificationManager = ContextCompat.getSystemService(context, NotificationManager::class.java)
            notificationManager?.cancel(1) // Cancel the main hydration notification
        } catch (e: Exception) {
            android.util.Log.e("HydrationAction", "Error canceling notification", e)
        }
    }

    private fun showToast(context: Context, message: String) {
        try {
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            android.util.Log.e("HydrationAction", "Error showing toast", e)
        }
    }

    private fun showGoalAchievedNotification(context: Context, currentIntake: Int, goal: Int) {
        try {
            val notificationService = NotificationService(context)
            val sharedPrefManager = SharedPrefManager(context)
            val streak = sharedPrefManager.getCurrentStreak()

            notificationService.showGoalAchievedNotification(currentIntake, goal, streak)

            // show celebration toast
            showToast(context, "🎉 Goal achieved! $currentIntake/$goal ml")
        } catch (e: Exception) {
            android.util.Log.e("HydrationAction", "Error showing goal notification", e)
        }
    }

    private fun updateAppWidgets(context: Context) {
        try {

            MyWellnessWidgetProvider.updateAllWidgets(context)
            android.util.Log.d("HydrationAction", "Widgets updated successfully")
        } catch (e: Exception) {

            android.util.Log.d("HydrationAction", "Widget update not available: ${e.message}")
        }
    }

    private fun sendWaterUpdateBroadcast(context: Context, currentAmount: Int, goal: Int) {
        try {

            val updateIntent = Intent("WATER_INTAKE_UPDATED").apply {
                putExtra("current_amount", currentAmount)
                putExtra("daily_goal", goal)
                putExtra("timestamp", System.currentTimeMillis())
            }

            androidx.localbroadcastmanager.content.LocalBroadcastManager.getInstance(context)
                .sendBroadcast(updateIntent)
            android.util.Log.d("HydrationAction", "Sent water update broadcast: $currentAmount/$goal ml")
        } catch (e: Exception) {
            android.util.Log.e("HydrationAction", "Error sending broadcast", e)
        }
    }

    companion object {
        private const val TAG = "HydrationActionReceiver"


        fun getWaterActionIntent(context: Context, amount: Int, requestCode: Int): android.app.PendingIntent {
            val intent = Intent(context, HydrationActionReceiver::class.java).apply {
                action = when (amount) {
                    250 -> "ADD_WATER_250"
                    500 -> "ADD_WATER_500"
                    else -> "ADD_WATER_CUSTOM".also {
                        putExtra("CUSTOM_AMOUNT", amount)
                    }
                }
            }
            return android.app.PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun getDismissIntent(context: Context, requestCode: Int): android.app.PendingIntent {
            val intent = Intent(context, HydrationActionReceiver::class.java).apply {
                action = "DISMISS_REMINDER"
            }
            return android.app.PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun getOpenAppIntent(context: Context, requestCode: Int): android.app.PendingIntent {
            val intent = Intent(context, HydrationActionReceiver::class.java).apply {
                action = "OPEN_APP"
            }
            return android.app.PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE
            )
        }
    }
}