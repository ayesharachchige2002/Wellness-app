package com.example.wellness.app.data.models

// waterIntake
data class WaterIntake(
    val date: Long,
    val amount: Int,
    val goal: Int = 3700
)

// appSettings
data class AppSettings(
    val hydrationReminderEnabled: Boolean = false,
    val reminderInterval: Int = 60,
    val notificationEnabled: Boolean = true,
    val firstLaunch: Boolean = true,
    val waterGoal: Int = 3700
)

