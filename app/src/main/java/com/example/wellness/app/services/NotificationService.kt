package com.example.wellness.app.services

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.wellness.app.ui.activities.MainActivity
import com.example.wellness.R

class NotificationService(private val context: Context) {

    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    companion object {
        private const val CHANNEL_ID = "hydration_reminder_channel"
        private const val CHANNEL_NAME = "Hydration Reminders"
        private const val NOTIFICATION_ID = 1
        private const val GOAL_NOTIFICATION_ID = 2
        private const val STREAK_NOTIFICATION_ID = 3
    }

    init {
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                CHANNEL_NAME,
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Reminders to drink water and stay hydrated"
                enableVibration(true)
                setShowBadge(true)
                enableLights(true)
                lightColor = android.graphics.Color.BLUE
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            notificationManager.createNotificationChannel(channel)
        }
    }

    //  get icon with fallback
    private fun getIconResource(iconName: String, fallback: Int = R.drawable.ic_water_drop): Int {
        return try {
            val resourceId = context.resources.getIdentifier(iconName, "drawable", context.packageName)
            if (resourceId != 0) resourceId else fallback
        } catch (e: Exception) {
            fallback
        }
    }

    fun showHydrationReminder(title: String = "💧 Time to Hydrate!", message: String? = null) {

        val openAppIntent = HydrationActionReceiver.getOpenAppIntent(context, 0)


        val add250mlIntent = HydrationActionReceiver.getWaterActionIntent(context, 250, 1)
        val add500mlIntent = HydrationActionReceiver.getWaterActionIntent(context, 500, 2)
        val dismissIntent = HydrationActionReceiver.getDismissIntent(context, 3)

        val defaultMessage = "Stay hydrated for better health and productivity!"
        val notificationMessage = message ?: defaultMessage

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle(title)
            .setContentText(notificationMessage)
            .setStyle(NotificationCompat.BigTextStyle().bigText(notificationMessage))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            // multiple action buttons
            .addAction(
                getIconResource("ic_water_drop"),
                "Add 250ml",
                add250mlIntent
            )
            .addAction(
                getIconResource("ic_water_drop"),
                "Add 500ml",
                add500mlIntent
            )
            .addAction(
                getIconResource("ic_close", R.drawable.ic_water_drop),
                "Dismiss",
                dismissIntent
            )
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
            .setTimeoutAfter(300000) //cancel after 5 minutes
            .setGroup("hydration_reminders")
            .build()

        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    fun showGoalAchievedNotification(currentIntake: Int, goal: Int, streak: Int) {
        val openAppIntent = HydrationActionReceiver.getOpenAppIntent(context, 4)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(getIconResource("ic_celebration", R.drawable.ic_water_drop))
            .setContentTitle("🎉 Goal Achieved!")
            .setContentText("You've reached ${goal}ml today!")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("Congratulations! You've consumed ${currentIntake}ml of water today and maintained a $streak-day streak. Keep up the great work!")
            )
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setContentIntent(openAppIntent)
            .addAction(
                getIconResource("ic_water_drop"),
                "Add More",
                HydrationActionReceiver.getWaterActionIntent(context, 250, 5)
            )
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setTimeoutAfter(600000) // 10 minutes
            .setGroup("hydration_achievements")
            .build()

        notificationManager.notify(GOAL_NOTIFICATION_ID, notification)
    }

    fun showStreakNotification(streak: Int, previousRecord: Int) {
        val openAppIntent = HydrationActionReceiver.getOpenAppIntent(context, 6)

        val title = when {
            streak > previousRecord -> "🏆 New Record! $streak Days!"
            streak % 7 == 0 -> "🔥 $streak Day Streak!"
            streak % 5 == 0 -> "🌟 $streak Days Strong!"
            else -> "👍 $streak Day Streak!"
        }

        val message = when {
            streak > previousRecord -> "You've set a new personal record! $streak consecutive days of meeting your water goal!"
            streak >= 7 -> "Amazing! You've maintained your hydration streak for $streak days in a row!"
            streak >= 3 -> "Great consistency! You're on a $streak-day hydration streak."
            else -> "Good start! You're on a $streak-day hydration streak."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(getIconResource("ic_celebration", R.drawable.ic_water_drop))
            .setContentTitle(title)
            .setContentText("Keep up the great work!")
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .addAction(
                getIconResource("ic_water_drop"),
                "Add Water",
                HydrationActionReceiver.getWaterActionIntent(context, 250, 7)
            )
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setTimeoutAfter(300000) // 5 minutes
            .setGroup("hydration_achievements")
            .build()

        notificationManager.notify(STREAK_NOTIFICATION_ID, notification)
    }

    fun showProgressNotification(currentIntake: Int, goal: Int, progress: Int) {
        val openAppIntent = HydrationActionReceiver.getOpenAppIntent(context, 8)

        val remaining = goal - currentIntake
        val title = when {
            progress >= 90 -> "💪 Almost There! ${remaining}ml to go"
            progress >= 70 -> "🔥 Great Progress! ${remaining}ml left"
            progress >= 50 -> "👍 Halfway! ${remaining}ml remaining"
            else -> "💧 Keep Going! ${remaining}ml to goal"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle(title)
            .setContentText("You're at $progress% of your daily goal")
            .setStyle(NotificationCompat.BigTextStyle().bigText("Current: ${currentIntake}ml / ${goal}ml\nRemaining: ${remaining}ml"))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(openAppIntent)
            .addAction(
                getIconResource("ic_water_drop"),
                "Add 250ml",
                HydrationActionReceiver.getWaterActionIntent(context, 250, 9)
            )
            .addAction(
                getIconResource("ic_water_drop"),
                "Add 500ml",
                HydrationActionReceiver.getWaterActionIntent(context, 500, 10)
            )
            .setAutoCancel(true)
            .setProgress(100, progress, false)
            .setTimeoutAfter(300000) // 5 minutes
            .setGroup("hydration_progress")
            .build()

        notificationManager.notify(NOTIFICATION_ID + 10, notification)
    }

    fun showEveningReminder(currentIntake: Int, goal: Int) {
        val openAppIntent = HydrationActionReceiver.getOpenAppIntent(context, 11)

        val remaining = goal - currentIntake
        val percentage = (currentIntake.toFloat() / goal * 100).toInt()

        val title = when {
            remaining <= 0 -> "🎉 You Did It! Goal Achieved"
            remaining <= 500 -> "🌙 Evening Check: Almost There!"
            percentage < 50 -> "🌙 Evening Alert: Time to Catch Up!"
            else -> "🌙 Evening Update: How's Your Hydration?"
        }

        val message = when {
            remaining <= 0 -> "Perfect! You've reached your water goal for today."
            remaining <= 500 -> "Only $remaining ml left to reach your goal. You can do it!"
            percentage < 50 -> "You're at $percentage% of your goal. $remaining ml remaining. Time to hydrate!"
            else -> "You're at $percentage% with $remaining ml to go. Finish strong!"
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_water_drop)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$message\n\nCurrent: ${currentIntake}ml / ${goal}ml"))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(openAppIntent)
            .addAction(
                getIconResource("ic_water_drop"),
                "Add 250ml",
                HydrationActionReceiver.getWaterActionIntent(context, 250, 12)
            )
            .addAction(
                getIconResource("ic_water_drop"),
                "Add 500ml",
                HydrationActionReceiver.getWaterActionIntent(context, 500, 13)
            )
            .setAutoCancel(true)
            .setDefaults(NotificationCompat.DEFAULT_SOUND)
            .setTimeoutAfter(600000) // 10 minutes
            .setGroup("hydration_evening")
            .build()

        notificationManager.notify(NOTIFICATION_ID + 20, notification)
    }

    fun cancelHydrationReminders() {
        notificationManager.cancel(NOTIFICATION_ID)
        notificationManager.cancel(NOTIFICATION_ID + 10) // progress notification
        notificationManager.cancel(NOTIFICATION_ID + 20) // evening notification
        notificationManager.cancel(GOAL_NOTIFICATION_ID)
        notificationManager.cancel(STREAK_NOTIFICATION_ID)
    }

    fun cancelAllNotifications() {
        notificationManager.cancelAll()
    }

    fun areNotificationsEnabled(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = notificationManager.getNotificationChannel(CHANNEL_ID)
            channel.importance != NotificationManager.IMPORTANCE_NONE
        } else {
            true
        }
    }
}