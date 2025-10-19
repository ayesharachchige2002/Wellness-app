package com.example.wellness.app.services

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.wellness.app.data.preferences.SharedPrefManager
import com.example.wellness.app.utils.WorkManagerHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar

class HydrationReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    private val sharedPrefManager = SharedPrefManager(applicationContext)
    private val workManagerHelper = WorkManagerHelper(applicationContext)
    private val notificationService = NotificationService(applicationContext)

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val settings = sharedPrefManager.getAppSettings()

            // reminders are enabled
            if (!settings.hydrationReminderEnabled || !settings.notificationEnabled) {
                android.util.Log.d(TAG, "Reminders disabled in settings")
                return@withContext Result.success()
            }

            // notifications are enabled system wide
            if (!notificationService.areNotificationsEnabled()) {
                android.util.Log.d(TAG, "Notifications disabled system-wide")
                return@withContext Result.success()
            }

            // reasonable hours (7 AM - 10 PM)
            if (!isWithinReasonableHours()) {
                android.util.Log.d(TAG, "Outside reasonable hours, skipping notification")
                return@withContext Result.success()
            }


            if (!workManagerHelper.shouldShowNotification()) {
                android.util.Log.d(TAG, "Anti-spam protection active, skipping notification")
                return@withContext Result.success()
            }

            // current water data
            val todayWater = sharedPrefManager.getTodayWaterIntake()
            val dailyGoal = sharedPrefManager.getWaterGoalWithDefault()
            val currentStreak = sharedPrefManager.getCurrentStreak()
            val previousRecord = sharedPrefManager.getBestStreak()


            when {
                //  show maintenance reminder
                todayWater.amount >= dailyGoal -> {
                    showGoalMaintenanceNotification(todayWater.amount, dailyGoal, currentStreak)
                    return@withContext Result.success()
                }
                // special  notification
                shouldShowStreakNotification(currentStreak, previousRecord) -> {
                    showStreakNotification(currentStreak, previousRecord)
                    return@withContext Result.success()
                }
                // evening progress check
                isEvening() && todayWater.amount < dailyGoal * 0.7 -> {
                    showEveningProgressNotification(todayWater.amount, dailyGoal)
                    return@withContext Result.success()
                }
                // progress milestone
                shouldShowProgressMilestone(todayWater.amount, dailyGoal) -> {
                    showProgressMilestoneNotification(todayWater.amount, dailyGoal)
                    return@withContext Result.success()
                }
                // Default smart reminder
                else -> {
                    showSmartHydrationReminder(todayWater.amount, dailyGoal, currentStreak)
                }
            }

            Result.success()
        } catch (e: Exception) {
            android.util.Log.e(TAG, "Error in hydration reminder: ${e.message}", e)

            if (runAttemptCount < 3) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    private suspend fun showSmartHydrationReminder(currentIntake: Int, dailyGoal: Int, streak: Int) {
        val (title, message) = generateSmartNotificationMessage(currentIntake, dailyGoal, streak)

        // show the notification
        notificationService.showHydrationReminder(title, message)

        // tracking data
        workManagerHelper.saveLastNotificationTime()
        workManagerHelper.saveLastWaterAmount(currentIntake)

        // log the notification
        android.util.Log.d(
            TAG,
            "Smart reminder shown: $title - $message. Progress: $currentIntake/$dailyGoal ml"
        )
    }

    private suspend fun showGoalMaintenanceNotification(currentIntake: Int, dailyGoal: Int, streak: Int) {
        val maintenanceMessages = listOf(
            "Great job! You've reached your goal. Consider drinking a bit more for optimal hydration.",
            "Goal achieved! Staying consistently hydrated helps maintain your $streak-day streak.",
            "Well done! You've hit $dailyGoal ml. Your body will thank you for staying hydrated."
        )

        val randomMessage = maintenanceMessages.random()
        notificationService.showHydrationReminder("🎉 Goal Achieved!", randomMessage)

        workManagerHelper.saveLastNotificationTime()

        //  streak notification day to prevent duplicate notifications
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        workManagerHelper.setLastStreakNotificationDay(today)

        android.util.Log.d(TAG, "Goal maintenance notification shown")
    }

    private suspend fun showStreakNotification(streak: Int, previousRecord: Int) {
        notificationService.showStreakNotification(streak, previousRecord)
        workManagerHelper.saveLastNotificationTime()

        //  streak notification day to prevent duplicate notifications
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        workManagerHelper.setLastStreakNotificationDay(today)

        // best streak if this is a new record
        if (streak > previousRecord) {
            sharedPrefManager.setBestStreak(streak)
        }

        android.util.Log.d(TAG, "Streak notification shown: $streak days (previous: $previousRecord)")
    }

    private suspend fun showEveningProgressNotification(currentIntake: Int, dailyGoal: Int) {
        notificationService.showEveningReminder(currentIntake, dailyGoal)
        workManagerHelper.saveLastNotificationTime()
        android.util.Log.d(TAG, "Evening progress notification shown: $currentIntake/$dailyGoal ml")
    }

    private suspend fun showProgressMilestoneNotification(currentIntake: Int, dailyGoal: Int) {
        val progress = (currentIntake.toFloat() / dailyGoal * 100).toInt()
        notificationService.showProgressNotification(currentIntake, dailyGoal, progress)
        workManagerHelper.saveLastNotificationTime()

        //last progress milestone to prevent duplicates
        workManagerHelper.setLastProgressMilestone(progress)

        android.util.Log.d(TAG, "Progress milestone notification shown: $progress%")
    }

    private fun isWithinReasonableHours(): Boolean {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        // only show reminders between 7 AM and 10 PM
        return hour in 7..22
    }

    private fun generateSmartNotificationMessage(
        currentIntake: Int,
        dailyGoal: Int,
        streak: Int
    ): Pair<String, String> {
        val remaining = dailyGoal - currentIntake
        val percentage = (currentIntake.toFloat() / dailyGoal * 100).toInt()
        val glasses = currentIntake / 250 // Assuming 250ml per glass
        val remainingGlasses = (remaining + 249) / 250 // Round up

        val timeBasedMessages = when {
            isMorning() -> listOf(
                "Start your day hydrated! Your body needs water after sleep.",
                "Morning hydration boosts metabolism and energy levels.",
                "Kickstart your day with a glass of water for better focus."
            )
            isAfternoon() -> listOf(
                "Afternoon hydration helps combat the midday slump.",
                "Stay refreshed and focused with some water.",
                "Replenish your energy with hydration this afternoon."
            )
            isEvening() -> listOf(
                "Evening hydration supports overnight recovery.",
                "Finish your day strong with proper hydration.",
                "Hydrate before evening to support restful sleep."
            )
            else -> listOf("Stay hydrated for optimal health and wellness.")
        }

        return when {
            // goal achieved (shouldn't normally reach here due to early return)
            remaining <= 0 -> Pair(
                "🎉 Hydration Goal Achieved!",
                "You've reached ${dailyGoal}ml today! Maintain your $streak-day streak!"
            )

            // very close to goal
            remaining <= 250 -> Pair(
                "💪 Almost There!",
                "Only $remaining ml left! One more glass to reach your goal! ${timeBasedMessages.random()}"
            )

            // good progress
            percentage >= 75 -> Pair(
                "🔥 Great Progress!",
                "You're $percentage% done! Only $remaining ml left. ${timeBasedMessages.random()}"
            )

            // good progress in evening
            percentage >= 70 && isEvening() -> Pair(
                "🌙 Evening Check-in",
                "You're at $percentage%! $remaining ml to go. Finish strong! ${timeBasedMessages.random()}"
            )

            // moderate progress
            percentage >= 50 -> Pair(
                "👍 Halfway Mark!",
                "You've had $glasses glasses ($currentIntake ml). $remainingGlasses glasses to go. ${timeBasedMessages.random()}"
            )

            // morning - first reminder
            isMorning() && currentIntake == 0 -> Pair(
                "🌅 Good Morning!",
                "Start fresh with hydration! Aim for ${dailyGoal}ml today. ${timeBasedMessages.random()}"
            )

            // low progress
            percentage < 30 -> Pair(
                "💧 Time to Hydrate",
                "You're at $percentage%. $remainingGlasses glasses remaining today. ${timeBasedMessages.random()}"
            )

            // default reminder
            else -> Pair(
                "💧 Hydration Reminder",
                "You've had $glasses glasses. $remainingGlasses glasses left to reach your goal. ${timeBasedMessages.random()}"
            )
        }
    }

    private fun shouldShowStreakNotification(currentStreak: Int, previousRecord: Int): Boolean {
        if (currentStreak < 2) return false

        val lastStreakNotification = workManagerHelper.getLastStreakNotificationDay()
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)

        // dont show streak notification if we already showed one today
        if (lastStreakNotification == today) return false

        return when {
            currentStreak > previousRecord -> true
            currentStreak % 7 == 0 -> true // weekly milestones
            currentStreak == 30 -> true // monthly milestone
            currentStreak == 100 -> true // 100-day milestone
            else -> false
        }
    }

    private fun shouldShowProgressMilestone(currentIntake: Int, dailyGoal: Int): Boolean {
        val progress = (currentIntake.toFloat() / dailyGoal * 100).toInt()
        val lastProgressNotification = workManagerHelper.getLastProgressMilestone()

        // only show progress  percentages and not too frequently
        return when (progress) {
            25, 50, 75, 90 -> progress != lastProgressNotification
            else -> false
        }
    }

    private fun isMorning(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour in 6..11
    }

    private fun isAfternoon(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour in 12..17
    }

    private fun isEvening(): Boolean {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return hour in 18..22
    }

    companion object {
        private const val TAG = "HydrationReminderWorker"
    }
}