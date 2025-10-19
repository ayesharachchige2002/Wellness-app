package com.example.wellness.app.data.models

import java.text.SimpleDateFormat
import java.util.*

data class MoodEntry(
    val id: String = UUID.randomUUID().toString(),
    val emoji: String = "",
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
) {
    fun getFormattedDate(): String {
        val date = Date(timestamp)
        val format = SimpleDateFormat("MMM dd, yyyy 'at' HH:mm", Locale.getDefault())
        return format.format(date)
    }

    fun getDayOfWeek(): String {
        val date = Date(timestamp)
        val format = SimpleDateFormat("EEEE", Locale.getDefault())
        return format.format(date)
    }
}