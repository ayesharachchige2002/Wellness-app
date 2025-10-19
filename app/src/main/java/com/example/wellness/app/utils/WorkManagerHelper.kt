package com.example.wellness.app.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.example.wellness.app.services.HydrationReminderWorker
import java.util.concurrent.TimeUnit

class WorkManagerHelper(private val context: Context) {

    companion object {
        private const val HYDRATION_WORK_NAME = "hydration_reminder"
        private const val HYDRATION_WORK_NAME_SMART = "hydration_reminder_smart"
        private const val PREF_HYDRATION_MESSAGE = "hydration_notification_msg"
        private const val PREF_LAST_WATER_AMOUNT = "last_water_amount"
        private const val PREF_LAST_NOTIFICATION_TIME = "last_notification_time"
        private const val PREF_LAST_STREAK_NOTIFICATION_DAY = "last_streak_notification_day"
        private const val PREF_LAST_PROGRESS_MILESTONE = "last_progress_milestone"
        private const val PREF_BEST_STREAK = "best_streak"
        private const val PREF_LAST_EVENING_REMINDER = "last_evening_reminder"
    }

    private val sharedPref: SharedPreferences =
        context.getSharedPreferences("WellnessApp", Context.MODE_PRIVATE)

    fun scheduleHydrationReminder(intervalMinutes: Long) {

        val safeInterval = intervalMinutes.coerceAtLeast(15)

        val workRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            safeInterval, TimeUnit.MINUTES
        )
            .addTag("water_reminder")
            .setInitialDelay(safeInterval, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            HYDRATION_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )

        android.util.Log.d("WorkManagerHelper", "Scheduled hydration reminder every $safeInterval minutes")
    }

    fun scheduleSmartHydrationReminder(intervalMinutes: Long, currentWaterIntake: Int, dailyGoal: Int) {
        val remainingWater = dailyGoal - currentWaterIntake


        val adjustedInterval = calculateSmartInterval(intervalMinutes, remainingWater, dailyGoal)

        val workRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            adjustedInterval, TimeUnit.MINUTES
        )
            .addTag("smart_water_reminder")
            .setInitialDelay(adjustedInterval, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            HYDRATION_WORK_NAME_SMART,
            ExistingPeriodicWorkPolicy.UPDATE,
            workRequest
        )


        saveLastWaterAmount(currentWaterIntake)

        android.util.Log.d("WorkManagerHelper", "Scheduled smart reminder every $adjustedInterval minutes. Progress: $currentWaterIntake/$dailyGoal ml")
    }

    private fun calculateSmartInterval(baseInterval: Long, remainingWater: Int, dailyGoal: Int): Long {
        val progress = (dailyGoal - remainingWater).toFloat() / dailyGoal

        return when {
            progress < 0.3 -> baseInterval // Early day, normal interval
            progress < 0.7 -> (baseInterval * 0.8).toLong() // Mid day, slightly more frequent
            else -> (baseInterval * 0.6).toLong() // Late day, more frequent to reach goal
        }.coerceAtLeast(15) // Minimum 15 minutes
    }

    fun cancelHydrationReminder() {
        WorkManager.getInstance(context).apply {
            cancelUniqueWork(HYDRATION_WORK_NAME)
            cancelUniqueWork(HYDRATION_WORK_NAME_SMART)
            cancelAllWorkByTag("water_reminder")
            cancelAllWorkByTag("smart_water_reminder")
            cancelAllWorkByTag("progressive_reminder")
            cancelAllWorkByTag("evening_reminder")
            cancelAllWorkByTag("one_time_reminder")
            cancelAllWorkByTag("morning_reminder")
        }
        android.util.Log.d("WorkManagerHelper", "Cancelled all hydration reminders")
    }

    fun updateHydrationNotificationMessage(message: String) {
        sharedPref.edit().putString(PREF_HYDRATION_MESSAGE, message).apply()
    }

    fun getHydrationNotificationMessage(): String {
        return sharedPref.getString(PREF_HYDRATION_MESSAGE,
            "💧 Time to drink water! Stay hydrated!") ?: "💧 Time to drink water! Stay hydrated!"
    }

    fun getSmartHydrationMessage(currentWaterIntake: Int, dailyGoal: Int): String {
        val remaining = dailyGoal - currentWaterIntake
        val percentage = (currentWaterIntake.toFloat() / dailyGoal * 100).toInt()

        return when {
            remaining <= 0 -> "🎉 Amazing! You've reached your daily water goal! Maintain the hydration!"
            remaining <= 500 -> "💪 Almost there! Only $remaining ml left to reach your goal!"
            percentage >= 70 -> "🔥 Great progress! You're $percentage% done. Only $remaining ml to go!"
            percentage >= 40 -> "👍 Good job! You've drunk $currentWaterIntake ml. $remaining ml remaining."
            else -> "💧 Time to hydrate! You're at $percentage% of your goal. $remaining ml left today."
        }
    }

    fun saveLastWaterAmount(amount: Int) {
        sharedPref.edit().putInt(PREF_LAST_WATER_AMOUNT, amount).apply()
    }

    fun getLastWaterAmount(): Int {
        return sharedPref.getInt(PREF_LAST_WATER_AMOUNT, 0)
    }

    fun saveLastNotificationTime() {
        sharedPref.edit().putLong(PREF_LAST_NOTIFICATION_TIME, System.currentTimeMillis()).apply()
    }

    fun getLastNotificationTime(): Long {
        return sharedPref.getLong(PREF_LAST_NOTIFICATION_TIME, 0)
    }

    fun shouldShowNotification(): Boolean {
        val lastNotification = getLastNotificationTime()
        if (lastNotification == 0L) return true

        val currentTime = System.currentTimeMillis()
        val minutesSinceLastNotification = (currentTime - lastNotification) / (1000 * 60)

        // Dont show one shown in the last 10 minutes
        return minutesSinceLastNotification >= 10
    }

    // New methods for enhanced features
    fun getLastStreakNotificationDay(): Int {
        return sharedPref.getInt(PREF_LAST_STREAK_NOTIFICATION_DAY, -1)
    }

    fun setLastStreakNotificationDay(dayOfYear: Int) {
        sharedPref.edit().putInt(PREF_LAST_STREAK_NOTIFICATION_DAY, dayOfYear).apply()
    }

    fun getLastProgressMilestone(): Int {
        return sharedPref.getInt(PREF_LAST_PROGRESS_MILESTONE, -1)
    }

    fun setLastProgressMilestone(milestone: Int) {
        sharedPref.edit().putInt(PREF_LAST_PROGRESS_MILESTONE, milestone).apply()
    }

    fun getBestStreak(): Int {
        return sharedPref.getInt(PREF_BEST_STREAK, 0)
    }

    fun setBestStreak(streak: Int) {
        val currentBest = getBestStreak()
        if (streak > currentBest) {
            sharedPref.edit().putInt(PREF_BEST_STREAK, streak).apply()
            android.util.Log.d("WorkManagerHelper", "New best streak: $streak days")
        }
    }

    fun getLastEveningReminder(): Long {
        return sharedPref.getLong(PREF_LAST_EVENING_REMINDER, 0)
    }

    fun setLastEveningReminder(timestamp: Long) {
        sharedPref.edit().putLong(PREF_LAST_EVENING_REMINDER, timestamp).apply()
    }

    fun shouldShowEveningReminder(): Boolean {
        val lastEveningReminder = getLastEveningReminder()
        if (lastEveningReminder == 0L) return true

        val calendar = java.util.Calendar.getInstance()
        val today = calendar.get(java.util.Calendar.DAY_OF_YEAR)
        calendar.timeInMillis = lastEveningReminder
        val lastReminderDay = calendar.get(java.util.Calendar.DAY_OF_YEAR)

        return today != lastReminderDay
    }

    fun scheduleProgressiveReminders(dailyGoal: Int) {
        cancelHydrationReminder()

        val reminderTimes = calculateOptimalReminderTimes(dailyGoal)

        reminderTimes.forEachIndexed { index, interval ->
            val workRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
                interval, TimeUnit.MINUTES
            )
                .addTag("progressive_reminder")
                .setInitialDelay(interval, TimeUnit.MINUTES)
                .build()

            WorkManager.getInstance(context).enqueue(workRequest)
        }

        android.util.Log.d("WorkManagerHelper", "Scheduled ${reminderTimes.size} progressive reminders")
    }

    private fun calculateOptimalReminderTimes(dailyGoal: Int): List<Long> {
        // Calculate intervals based on waking hours (7 AM to 10 PM = 15 hours)
        val totalMinutes = 15 * 60
        val recommendedGlasses = (dailyGoal + 249) / 250
        val interval = (totalMinutes.toLong() / recommendedGlasses).coerceAtLeast(30)

        return List(recommendedGlasses) { interval }
    }

    fun scheduleOneTimeReminder(delayMinutes: Long, message: String? = null) {
        message?.let { updateHydrationNotificationMessage(it) }

        val workRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            delayMinutes, TimeUnit.MINUTES
        )
            .addTag("one_time_reminder")
            .setInitialDelay(delayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueue(workRequest)

        android.util.Log.d("WorkManagerHelper", "Scheduled one-time reminder in $delayMinutes minutes")
    }

    fun isHydrationReminderScheduled(): Boolean {
        return try {
            val workInfos = WorkManager.getInstance(context)
                .getWorkInfosForUniqueWork(HYDRATION_WORK_NAME)
                .get()

            workInfos.any { workInfo ->
                workInfo.state == WorkInfo.State.ENQUEUED || workInfo.state == WorkInfo.State.RUNNING
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkManagerHelper", "Error checking reminder status", e)
            false
        }
    }

    fun getScheduledReminderInfo(): Map<String, Any> {
        return try {
            val workInfos = WorkManager.getInstance(context)
                .getWorkInfosForUniqueWork(HYDRATION_WORK_NAME)
                .get()

            if (workInfos.isNotEmpty()) {
                val workInfo = workInfos.first()
                mapOf(
                    "isScheduled" to (workInfo.state == WorkInfo.State.ENQUEUED || workInfo.state == WorkInfo.State.RUNNING),
                    "state" to workInfo.state.toString(),
                    "tags" to workInfo.tags.joinToString(", ")
                )
            } else {
                mapOf("isScheduled" to false, "state" to "NOT_FOUND", "tags" to "")
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkManagerHelper", "Error getting reminder info", e)
            mapOf("isScheduled" to false, "state" to "ERROR", "tags" to "")
        }
    }

    fun rescheduleIfNeeded(intervalMinutes: Long) {
        if (!isHydrationReminderScheduled()) {
            scheduleHydrationReminder(intervalMinutes)
            android.util.Log.d("WorkManagerHelper", "Rescheduled reminder (was not scheduled)")
        }
    }

    fun scheduleEveningReminder() {
        // Only schedule if we haven't shown one today
        if (!shouldShowEveningReminder()) {
            android.util.Log.d("WorkManagerHelper", "Evening reminder already shown today, skipping")
            return
        }

        // Schedule a special evening reminder
        val eveningRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            120, TimeUnit.MINUTES // Check every 2 hours in the evening
        )
            .addTag("evening_reminder")
            .setInitialDelay(calculateEveningDelay(), TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "${HYDRATION_WORK_NAME}_evening",
            ExistingPeriodicWorkPolicy.REPLACE,
            eveningRequest
        )

        setLastEveningReminder(System.currentTimeMillis())
        android.util.Log.d("WorkManagerHelper", "Scheduled evening reminder")
    }

    private fun calculateEveningDelay(): Long {
        val calendar = java.util.Calendar.getInstance()
        val currentHour = calendar.get(java.util.Calendar.HOUR_OF_DAY)

        return when {
            currentHour < 18 -> (18 - currentHour) * 60L // Start at 6 PM
            else -> 0L // Start immediately if it's already evening
        }
    }

    fun scheduleMorningReminder() {
        val morningRequest = PeriodicWorkRequestBuilder<HydrationReminderWorker>(
            60, TimeUnit.MINUTES // Check every hour in the morning
        )
            .addTag("morning_reminder")
            .setInitialDelay(calculateMorningDelay(), TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "${HYDRATION_WORK_NAME}_morning",
            ExistingPeriodicWorkPolicy.REPLACE,
            morningRequest
        )

        android.util.Log.d("WorkManagerHelper", "Scheduled morning reminder")
    }

    private fun calculateMorningDelay(): Long {
        val calendar = java.util.Calendar.getInstance()
        val currentHour = calendar.get(java.util.Calendar.HOUR_OF_DAY)

        return when {
            currentHour < 7 -> (7 - currentHour) * 60L // Start at 7 AM
            else -> (24 - currentHour + 7) * 60L // Start at 7 AM tomorrow
        }
    }

    fun getAllScheduledWork(): List<Map<String, Any>> {
        return try {
            val workInfos = WorkManager.getInstance(context)
                .getWorkInfosByTag("water_reminder")
                .get()

            workInfos.map { workInfo ->
                mapOf(
                    "id" to workInfo.id.toString(),
                    "state" to workInfo.state.toString(),
                    "tags" to workInfo.tags.joinToString(", "),
                    "runAttemptCount" to workInfo.runAttemptCount
                )
            }
        } catch (e: Exception) {
            android.util.Log.e("WorkManagerHelper", "Error getting all scheduled work", e)
            emptyList()
        }
    }


    fun isAnyHydrationWorkScheduled(): Boolean {
        return try {
            val workInfos = WorkManager.getInstance(context)
                .getWorkInfosByTag("water_reminder")
                .get()

            workInfos.isNotEmpty()
        } catch (e: Exception) {
            android.util.Log.e("WorkManagerHelper", "Error checking hydration work", e)
            false
        }
    }


    fun cancelAllHydrationWork() {
        WorkManager.getInstance(context).cancelAllWork()
        android.util.Log.d("WorkManagerHelper", "Cancelled all work")
    }
}