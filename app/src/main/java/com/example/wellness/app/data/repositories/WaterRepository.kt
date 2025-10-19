package com.example.wellness.app.data.repositories

import android.content.Context
import com.example.wellness.app.data.models.WaterIntake
import com.example.wellness.app.data.preferences.SharedPrefManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.*

class WaterRepository(private val context: Context) {

    private val sharedPrefManager by lazy { SharedPrefManager(context) }

    companion object {
        private const val DEFAULT_WATER_GOAL = 3700
    }

    // today water intake
    suspend fun getTodayWaterIntake(): WaterIntake {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getTodayWaterIntake()
        }
    }

    // weekly water intake data
    suspend fun getWeeklyWaterData(): List<WaterIntake> {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getWeeklyWaterIntake()
        }
    }

    //monthly water intake data
    suspend fun getMonthlyWaterData(): List<WaterIntake> {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getMonthlyWaterIntake()
        }
    }

    // Save water intake for a specific date
    suspend fun saveWaterIntake(waterIntake: WaterIntake) {
        withContext(Dispatchers.IO) {
            sharedPrefManager.saveWaterIntake(waterIntake)
        }
    }

    // water to today's intake
    suspend fun addWaterToToday(amount: Int) {
        withContext(Dispatchers.IO) {
            val todayIntake = sharedPrefManager.getTodayWaterIntake()
            val updatedIntake = todayIntake.copy(
                amount = todayIntake.amount + amount,
                goal = todayIntake.goal
            )
            sharedPrefManager.saveWaterIntake(updatedIntake)
        }
    }

    // custom water goal
    suspend fun setWaterGoal(goal: Int) {
        withContext(Dispatchers.IO) {
            sharedPrefManager.saveWaterGoal(goal)

            //  today intake with new goal
            val todayIntake = sharedPrefManager.getTodayWaterIntake()
            if (todayIntake.goal != goal) {
                val updatedIntake = todayIntake.copy(goal = goal)
                sharedPrefManager.saveWaterIntake(updatedIntake)
            }
        }
    }

    // current water goal
    suspend fun getWaterGoal(): Int {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getWaterGoalWithDefault()
        }
    }

    // Reset today water intake
    suspend fun resetTodayWater() {
        withContext(Dispatchers.IO) {
            val today = getStartOfDay()
            val waterIntake = WaterIntake(
                date = today,
                amount = 0,
                goal = sharedPrefManager.getWaterGoalWithDefault()
            )
            sharedPrefManager.saveWaterIntake(waterIntake)
        }
    }

    //  water intake for a specific date
    suspend fun getWaterIntakeForDate(date: Long): WaterIntake? {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getWaterIntake(date)
        }
    }

    // water statistics
    suspend fun getWaterStatistics(): Map<String, Any> {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getWaterStatistics()
        }
    }

    // hydration insights
    suspend fun getHydrationInsights(): Map<String, Any> {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getHydrationInsights()
        }
    }

    //current streak
    suspend fun getCurrentStreak(): Int {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getCurrentStreak()
        }
    }

    // best streak
    suspend fun getBestStreak(): Int {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getBestStreak()
        }
    }

    // check if today goal is achieved
    suspend fun isTodayGoalAchieved(): Boolean {
        return withContext(Dispatchers.IO) {
            val todayIntake = sharedPrefManager.getTodayWaterIntake()
            todayIntake.amount >= todayIntake.goal
        }
    }

    // today progress percentage
    suspend fun getTodayProgressPercentage(): Float {
        return withContext(Dispatchers.IO) {
            val todayIntake = sharedPrefManager.getTodayWaterIntake()
            if (todayIntake.goal > 0) {
                (todayIntake.amount.toFloat() / todayIntake.goal) * 100
            } else {
                0f
            }
        }
    }

    // remaining water for today
    suspend fun getRemainingWater(): Int {
        return withContext(Dispatchers.IO) {
            val todayIntake = sharedPrefManager.getTodayWaterIntake()
            maxOf(0, todayIntake.goal - todayIntake.amount)
        }
    }

    // average daily intake for the week
    suspend fun getWeeklyAverage(): Int {
        return withContext(Dispatchers.IO) {
            val weeklyData = sharedPrefManager.getWeeklyWaterIntake()
            if (weeklyData.isNotEmpty()) {
                weeklyData.sumOf { it.amount } / weeklyData.size
            } else {
                0
            }
        }
    }

    // goal achievement rate for the week
    suspend fun getWeeklyGoalAchievementRate(): Float {
        return withContext(Dispatchers.IO) {
            val weeklyData = sharedPrefManager.getWeeklyWaterIntake()
            if (weeklyData.isNotEmpty()) {
                val achievedDays = weeklyData.count { it.amount >= it.goal }
                (achievedDays.toFloat() / weeklyData.size) * 100
            } else {
                0f
            }
        }
    }

    // water intake trend (comparing)
    suspend fun getWaterIntakeTrend(): Map<String, Any> {
        return withContext(Dispatchers.IO) {
            val calendar = Calendar.getInstance()

            // this week's data
            val thisWeekData = sharedPrefManager.getWeeklyWaterIntake()
            val thisWeekAverage = if (thisWeekData.isNotEmpty()) {
                thisWeekData.sumOf { it.amount } / thisWeekData.size
            } else 0

            // last week data
            val lastWeekData = mutableListOf<WaterIntake>()
            for (i in 7 until 14) {
                calendar.timeInMillis = System.currentTimeMillis()
                calendar.add(Calendar.DAY_OF_YEAR, -i)
                val date = getStartOfDay(calendar.timeInMillis)
                val waterIntake = sharedPrefManager.getWaterIntake(date) ?: WaterIntake(
                    date = date,
                    amount = 0,
                    goal = sharedPrefManager.getWaterGoalWithDefault()
                )
                lastWeekData.add(waterIntake)
            }

            val lastWeekAverage = if (lastWeekData.isNotEmpty()) {
                lastWeekData.sumOf { it.amount } / lastWeekData.size
            } else 0

            val trend = if (lastWeekAverage > 0) {
                ((thisWeekAverage - lastWeekAverage).toFloat() / lastWeekAverage) * 100
            } else {
                0f
            }

            mapOf(
                "thisWeekAverage" to thisWeekAverage,
                "lastWeekAverage" to lastWeekAverage,
                "trendPercentage" to trend,
                "isImproving" to (trend > 0)
            )
        }
    }

    //recommended water intake based on user data
    suspend fun getRecommendedWaterIntake(): Int {
        return withContext(Dispatchers.IO) {

            val weeklyAverage = getWeeklyAverage()
            val goalAchievementRate = getWeeklyGoalAchievementRate()

            when {
                goalAchievementRate >= 90 -> {
                    //  keep current goal
                    sharedPrefManager.getWaterGoalWithDefault()
                }
                goalAchievementRate >= 70 -> {
                    //mostly meets goal, slight increase
                    (sharedPrefManager.getWaterGoalWithDefault() * 1.05).toInt()
                }
                goalAchievementRate <= 30 -> {
                    //struggles to meet goal, decrease goal
                    maxOf(2000, (sharedPrefManager.getWaterGoalWithDefault() * 0.8).toInt())
                }
                else -> {
                    // moderate performance, keep current goal
                    sharedPrefManager.getWaterGoalWithDefault()
                }
            }
        }
    }

    // export water data
    suspend fun exportWaterData(): String {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.exportData()
        }
    }

    // import water data
    suspend fun importWaterData(jsonData: String): Boolean {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.importData(jsonData)
        }
    }

    // clean up old water data
    suspend fun cleanupOldData() {
        withContext(Dispatchers.IO) {
            sharedPrefManager.cleanupOldData()
        }
    }

    // storage statistics
    suspend fun getStorageStats(): Map<String, Any> {
        return withContext(Dispatchers.IO) {
            sharedPrefManager.getStorageStats()
        }
    }

    // utility method to get start of day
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

    //water intake for date range
    suspend fun getWaterIntakeForDateRange(startDate: Long, endDate: Long): List<WaterIntake> {
        return withContext(Dispatchers.IO) {
            val waterIntakes = mutableListOf<WaterIntake>()
            val calendar = Calendar.getInstance()

            var currentDate = startDate
            while (currentDate <= endDate) {
                val waterIntake = sharedPrefManager.getWaterIntake(currentDate) ?: WaterIntake(
                    date = currentDate,
                    amount = 0,
                    goal = sharedPrefManager.getWaterGoalWithDefault()
                )
                waterIntakes.add(waterIntake)

                calendar.timeInMillis = currentDate
                calendar.add(Calendar.DAY_OF_YEAR, 1)
                currentDate = calendar.timeInMillis
            }

            waterIntakes.sortedByDescending { it.date }
        }
    }

    // check if user needs hydration reminder based on recent activity
    suspend fun needsHydrationReminder(): Boolean {
        return withContext(Dispatchers.IO) {
            val todayIntake = sharedPrefManager.getTodayWaterIntake()
            val progressPercentage = if (todayIntake.goal > 0) {
                (todayIntake.amount.toFloat() / todayIntake.goal) * 100
            } else {
                0f
            }

            val calendar = Calendar.getInstance()
            val currentHour = calendar.get(Calendar.HOUR_OF_DAY)

            // only suggest reminders during active hours and if progress is low
            currentHour in 8..21 && progressPercentage < 80
        }
    }

    // motivational message based on progress
    suspend fun getMotivationalMessage(): String {
        return withContext(Dispatchers.IO) {
            val progressPercentage = getTodayProgressPercentage()
            val streak = sharedPrefManager.getCurrentStreak()

            when {
                progressPercentage >= 100 -> "🎉 Amazing! You've reached your daily water goal!"
                progressPercentage >= 80 -> "💪 Almost there! You're doing great!"
                progressPercentage >= 50 -> "🔥 Good progress! Keep hydrating!"
                streak >= 3 -> "🔥 You're on a $streak-day streak! Keep it up!"
                else -> "💧 Time to hydrate! Your body will thank you."
            }
        }
    }
}