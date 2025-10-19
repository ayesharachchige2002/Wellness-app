package com.example.wellness.app.data.models



import java.util.Date

data class Habit(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val targetCount: Int = 1,
    val currentCount: Int = 0,
    val completed: Boolean = false,
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
) {
    fun getCompletionPercentage(): Float {
        return if (targetCount > 0) {
            (currentCount.toFloat() / targetCount.toFloat()) * 100
        } else 0f
    }
}