package com.example.wellness.app.data.preferences

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.wellness.app.data.models.AppSettings
import com.example.wellness.app.data.models.Habit
import com.example.wellness.app.data.models.MoodEntry
import com.example.wellness.app.data.models.WaterIntake
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.*

class SharedPrefManager(private val context: Context) {
    private val sharedPref: SharedPreferences = context.getSharedPreferences("WellnessApp", Context.MODE_PRIVATE)
    private val gson = Gson()

    companion object {
        private const val DEFAULT_WATER_GOAL = 3700
        private const val KEY_HABITS = "habits"
        private const val KEY_MOOD_ENTRIES = "mood_entries"
        private const val KEY_APP_SETTINGS = "app_settings"
        private const val KEY_LAST_RESET = "last_reset"
        private const val KEY_WATER_GOAL = "water_goal"
        private const val PREF_WATER_INTAKE_PREFIX = "water_intake_"
        private const val KEY_BEST_STREAK = "best_streak"
        private const val KEY_LAST_STREAK_NOTIFICATION_DAY = "last_streak_notification_day"
        private const val KEY_LAST_PROGRESS_MILESTONE = "last_progress_milestone"
        private const val KEY_LAST_EVENING_REMINDER = "last_evening_reminder"
    }

    // habits management
    fun saveHabits(habits: List<Habit>) {
        val json = gson.toJson(habits)
        sharedPref.edit().putString(KEY_HABITS, json).apply()
        Log.d("SharedPrefManager", "Saved ${habits.size} habits")
    }

    fun getHabits(): List<Habit> {
        val json = sharedPref.getString(KEY_HABITS, null)
        return if (json != null) {
            val type = object : TypeToken<List<Habit>>() {}.type
            gson.fromJson<List<Habit>>(json, type) ?: emptyList()
        } else {
            emptyList()
        }
    }

    // mood entries management
    fun saveMoodEntries(entries: List<MoodEntry>) {
        try {
            val json = gson.toJson(entries)
            sharedPref.edit().putString(KEY_MOOD_ENTRIES, json).apply()
            Log.d("SharedPrefManager", "Saved ${entries.size} mood entries")
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error saving mood entries", e)
        }
    }

    fun getMoodEntries(): List<MoodEntry> {
        return try {
            val json = sharedPref.getString(KEY_MOOD_ENTRIES, null)
            if (json != null) {
                val type = object : TypeToken<List<MoodEntry>>() {}.type
                gson.fromJson<List<MoodEntry>>(json, type) ?: emptyList()
            } else {
                emptyList()
            }
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error getting mood entries", e)
            emptyList()
        }
    }

    // app settings
    fun saveAppSettings(settings: AppSettings) {
        val json = gson.toJson(settings)
        sharedPref.edit().putString(KEY_APP_SETTINGS, json).apply()
        Log.d("SharedPrefManager", "Saved app settings: $settings")
    }

    fun getAppSettings(): AppSettings {
        val json = sharedPref.getString(KEY_APP_SETTINGS, null)
        return if (json != null) {
            gson.fromJson(json, AppSettings::class.java)
        } else {
            AppSettings()
        }
    }

    // Water Intake Management
    fun saveWaterIntake(waterIntake: WaterIntake) {
        try {
            val key = "$PREF_WATER_INTAKE_PREFIX${waterIntake.date}"
            val json = gson.toJson(waterIntake)
            sharedPref.edit().putString(key, json).apply()
            Log.d("SharedPrefManager", "Saved water intake: ${waterIntake.amount}ml for date ${waterIntake.date}")

            // Update best streak when saving water intake
            updateBestStreak()
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error saving water intake", e)
        }
    }

    fun getWaterIntake(date: Long): WaterIntake? {
        return try {
            val key = "$PREF_WATER_INTAKE_PREFIX$date"
            val json = sharedPref.getString(key, null)
            if (json != null) {
                gson.fromJson(json, WaterIntake::class.java)
            } else {
                null
            }
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error getting water intake for date $date", e)
            null
        }
    }

    fun getTodayWaterIntake(): WaterIntake {
        val today = getStartOfDay()
        return getWaterIntake(today) ?: WaterIntake(
            date = today,
            amount = 0,
            goal = getWaterGoal() ?: DEFAULT_WATER_GOAL
        )
    }

    fun getWeeklyWaterIntake(): List<WaterIntake> {
        val weeklyData = mutableListOf<WaterIntake>()
        val calendar = Calendar.getInstance()

        // Get data for last 7 days including today
        for (i in 0 until 7) {
            calendar.timeInMillis = System.currentTimeMillis()
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            val date = getStartOfDay(calendar.timeInMillis)

            val waterIntake = getWaterIntake(date) ?: WaterIntake(
                date = date,
                amount = 0,
                goal = getWaterGoal() ?: DEFAULT_WATER_GOAL
            )
            weeklyData.add(waterIntake)
        }

        Log.d("SharedPrefManager", "Retrieved ${weeklyData.size} days of water data")
        return weeklyData.sortedByDescending { it.date }
    }

    fun getMonthlyWaterIntake(): List<WaterIntake> {
        val monthlyData = mutableListOf<WaterIntake>()
        val calendar = Calendar.getInstance()

        // Get data for last 30 days
        for (i in 0 until 30) {
            calendar.timeInMillis = System.currentTimeMillis()
            calendar.add(Calendar.DAY_OF_YEAR, -i)
            val date = getStartOfDay(calendar.timeInMillis)

            getWaterIntake(date)?.let { monthlyData.add(it) }
        }

        return monthlyData.sortedByDescending { it.date }
    }

    // Water Goal Management
    fun saveWaterGoal(goal: Int) {
        sharedPref.edit().putInt(KEY_WATER_GOAL, goal).apply()
        Log.d("SharedPrefManager", "Saved water goal: $goal ml")

        // Update today's water intake with new goal
        val today = getStartOfDay()
        val currentIntake = getWaterIntake(today)
        if (currentIntake != null) {
            saveWaterIntake(currentIntake.copy(goal = goal))
        }
    }

    fun getWaterGoal(): Int? {
        return if (sharedPref.contains(KEY_WATER_GOAL)) {
            sharedPref.getInt(KEY_WATER_GOAL, DEFAULT_WATER_GOAL)
        } else {
            null
        }
    }

    fun getWaterGoalWithDefault(): Int {
        return getWaterGoal() ?: DEFAULT_WATER_GOAL
    }

    // Streak Management
    fun getCurrentStreak(): Int {
        val calendar = Calendar.getInstance()
        var streak = 0

        while (true) {
            val date = getStartOfDay(calendar.timeInMillis)
            val waterIntake = getWaterIntake(date)

            if (waterIntake == null || waterIntake.amount < waterIntake.goal) {
                break
            }

            streak++
            calendar.add(Calendar.DAY_OF_YEAR, -1)
        }

        // Update best streak if current streak is higher
        updateBestStreak()

        return streak
    }

    fun getBestStreak(): Int {
        return sharedPref.getInt(KEY_BEST_STREAK, 0)
    }

    fun setBestStreak(streak: Int) {
        val currentBest = getBestStreak()
        if (streak > currentBest) {
            sharedPref.edit().putInt(KEY_BEST_STREAK, streak).apply()
            Log.d("SharedPrefManager", "New best streak set: $streak days")
        }
    }

    private fun updateBestStreak() {
        val currentStreak = getCurrentStreak()
        setBestStreak(currentStreak)
    }

    // Notification Tracking
    fun getLastStreakNotificationDay(): Int {
        return sharedPref.getInt(KEY_LAST_STREAK_NOTIFICATION_DAY, -1)
    }

    fun setLastStreakNotificationDay(dayOfYear: Int) {
        sharedPref.edit().putInt(KEY_LAST_STREAK_NOTIFICATION_DAY, dayOfYear).apply()
    }

    fun getLastProgressMilestone(): Int {
        return sharedPref.getInt(KEY_LAST_PROGRESS_MILESTONE, -1)
    }

    fun setLastProgressMilestone(milestone: Int) {
        sharedPref.edit().putInt(KEY_LAST_PROGRESS_MILESTONE, milestone).apply()
    }

    fun getLastEveningReminder(): Long {
        return sharedPref.getLong(KEY_LAST_EVENING_REMINDER, 0)
    }

    fun setLastEveningReminder(timestamp: Long) {
        sharedPref.edit().putLong(KEY_LAST_EVENING_REMINDER, timestamp).apply()
    }

    // Statistics and Analytics
    fun getWaterStatistics(): Map<String, Any> {
        val weeklyData = getWeeklyWaterIntake()
        val totalIntake = weeklyData.sumOf { it.amount }
        val averageDaily = if (weeklyData.isNotEmpty()) totalIntake / weeklyData.size else 0
        val goalAchievementRate = if (weeklyData.isNotEmpty()) {
            val achievedDays = weeklyData.count { it.amount >= it.goal }
            (achievedDays.toFloat() / weeklyData.size) * 100
        } else 0f

        val currentStreak = getCurrentStreak()
        val bestStreak = getBestStreak()

        return mapOf<String, Any>(
            "totalWeeklyIntake" to totalIntake,
            "averageDailyIntake" to averageDaily,
            "goalAchievementRate" to goalAchievementRate,
            "daysTracked" to weeklyData.size,
            "currentStreak" to currentStreak,
            "bestStreak" to bestStreak
        )
    }

    fun getHydrationInsights(): Map<String, Any> {
        val weeklyData = getWeeklyWaterIntake()
        val monthlyData = getMonthlyWaterIntake()
        val currentStreak = getCurrentStreak()
        val bestStreak = getBestStreak()

        val weeklyAverage = if (weeklyData.isNotEmpty()) weeklyData.sumOf { it.amount } / weeklyData.size else 0
        val monthlyAverage = if (monthlyData.isNotEmpty()) monthlyData.sumOf { it.amount } / monthlyData.size else 0

        val goalMetDays = weeklyData.count { it.amount >= it.goal }
        val consistencyScore = if (weeklyData.isNotEmpty()) (goalMetDays.toFloat() / weeklyData.size) * 100 else 0f

        return mapOf<String, Any>(
            "weeklyAverage" to weeklyAverage,
            "monthlyAverage" to monthlyAverage,
            "currentStreak" to currentStreak,
            "bestStreak" to bestStreak,
            "consistencyScore" to consistencyScore,
            "goalMetThisWeek" to goalMetDays,
            "totalDaysTracked" to monthlyData.size
        )
    }

    // Data Management
    fun resetDailyData() {
        val lastReset = sharedPref.getLong(KEY_LAST_RESET, 0L)
        val today = getStartOfDay()

        if (lastReset < today) {
            // Reset habits for new day
            val habits = getHabits().map { it.copy(currentCount = 0, completed = false) }
            saveHabits(habits)

            sharedPref.edit().putLong(KEY_LAST_RESET, System.currentTimeMillis()).apply()
            Log.d("SharedPrefManager", "Daily data reset completed")
        }
    }

    fun resetWaterData() {
        try {
            val allEntries = sharedPref.all
            val waterKeys = allEntries.keys.filter { it.startsWith(PREF_WATER_INTAKE_PREFIX) }
            val editor = sharedPref.edit()

            waterKeys.forEach { key ->
                editor.remove(key)
            }
            editor.remove(KEY_WATER_GOAL)
            editor.remove(KEY_BEST_STREAK)
            editor.remove(KEY_LAST_STREAK_NOTIFICATION_DAY)
            editor.remove(KEY_LAST_PROGRESS_MILESTONE)
            editor.remove(KEY_LAST_EVENING_REMINDER)
            editor.apply()

            Log.d("SharedPrefManager", "Reset water data: removed ${waterKeys.size} entries")
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error resetting water data", e)
        }
    }

    fun resetAllData() {
        try {
            sharedPref.edit().clear().apply()
            Log.d("SharedPrefManager", "All data reset completed")
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error resetting all data", e)
        }
    }

    fun exportData(): String {
        val dataMap = mutableMapOf<String, Any?>()

        dataMap["habits"] = getHabits()
        dataMap["mood_entries"] = getMoodEntries()
        dataMap["app_settings"] = getAppSettings()
        dataMap["water_goal"] = getWaterGoal()
        dataMap["water_intakes"] = getMonthlyWaterIntake()
        dataMap["best_streak"] = getBestStreak()

        return gson.toJson(dataMap)
    }

    fun importData(jsonData: String): Boolean {
        return try {
            val type = object : TypeToken<Map<String, Any?>>() {}.type
            val dataMap: Map<String, Any?> = gson.fromJson(jsonData, type)

            dataMap["habits"]?.let { habitsData ->
                val habits = gson.fromJson<List<Habit>>(gson.toJson(habitsData), object : TypeToken<List<Habit>>() {}.type)
                saveHabits(habits)
            }

            dataMap["mood_entries"]?.let { moodData ->
                val moodEntries = gson.fromJson<List<MoodEntry>>(gson.toJson(moodData), object : TypeToken<List<MoodEntry>>() {}.type)
                saveMoodEntries(moodEntries)
            }

            dataMap["app_settings"]?.let { settingsData ->
                val settings = gson.fromJson(gson.toJson(settingsData), AppSettings::class.java)
                saveAppSettings(settings)
            }

            dataMap["water_goal"]?.let { goalData ->
                when (goalData) {
                    is Double -> saveWaterGoal(goalData.toInt())
                    is Int -> saveWaterGoal(goalData)
                    else -> Log.w("SharedPrefManager", "Unexpected water goal type: ${goalData?.javaClass}")
                }
            }

            dataMap["water_intakes"]?.let { waterData ->
                val waterIntakes = gson.fromJson<List<WaterIntake>>(gson.toJson(waterData), object : TypeToken<List<WaterIntake>>() {}.type)
                waterIntakes.forEach { waterIntake ->
                    saveWaterIntake(waterIntake)
                }
            }

            dataMap["best_streak"]?.let { streakData ->
                when (streakData) {
                    is Double -> setBestStreak(streakData.toInt())
                    is Int -> setBestStreak(streakData)
                    else -> Log.w("SharedPrefManager", "Unexpected best streak type: ${streakData?.javaClass}")
                }
            }

            Log.d("SharedPrefManager", "Data import completed successfully")
            true
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error importing data", e)
            false
        }
    }

    // Utility Methods
    private fun getStartOfDay(timestamp: Long = System.currentTimeMillis()): Long {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.timeInMillis
    }

    // Backup and Restore
    fun createBackup(): Map<String, Any> {
        return mapOf<String, Any>(
            "timestamp" to System.currentTimeMillis(),
            "habits" to getHabits(),
            "moodEntries" to getMoodEntries(),
            "appSettings" to getAppSettings(),
            "waterGoal" to (getWaterGoal() ?: DEFAULT_WATER_GOAL),
            "waterIntakes" to getMonthlyWaterIntake(),
            "bestStreak" to getBestStreak()
        )
    }

    fun getStorageStats(): Map<String, Any> {
        val allEntries = sharedPref.all
        val waterEntriesCount = allEntries.keys.count { it.startsWith(PREF_WATER_INTAKE_PREFIX) }

        return mapOf<String, Any>(
            "totalEntries" to allEntries.size,
            "waterEntries" to waterEntriesCount,
            "habitsCount" to getHabits().size,
            "moodEntriesCount" to getMoodEntries().size,
            "currentStreak" to getCurrentStreak(),
            "bestStreak" to getBestStreak()
        )
    }

    // Clean up old water data (older than 60 days)
    fun cleanupOldData() {
        try {
            val calendar = Calendar.getInstance()
            calendar.add(Calendar.DAY_OF_YEAR, -60) // 60 days ago
            val cutoffDate = getStartOfDay(calendar.timeInMillis)

            val allEntries = sharedPref.all
            val oldWaterKeys = allEntries.keys.filter { key ->
                if (key.startsWith(PREF_WATER_INTAKE_PREFIX)) {
                    val dateString = key.removePrefix(PREF_WATER_INTAKE_PREFIX)
                    val date = dateString.toLongOrNull() ?: 0L
                    date < cutoffDate
                } else {
                    false
                }
            }

            if (oldWaterKeys.isNotEmpty()) {
                val editor = sharedPref.edit()
                oldWaterKeys.forEach { key ->
                    editor.remove(key)
                }
                editor.apply()
                Log.d("SharedPrefManager", "Cleaned up ${oldWaterKeys.size} old water entries")
            }
        } catch (e: Exception) {
            Log.e("SharedPrefManager", "Error cleaning up old data", e)
        }
    }
}