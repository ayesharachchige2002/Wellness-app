package com.example.wellness.app.data.repositories

import android.content.Context
import android.util.Log
import com.example.wellness.app.data.models.MoodEntry
import com.example.wellness.app.data.preferences.SharedPrefManager
import java.util.*

class MoodRepository(private val context: Context) {
    private val sharedPrefManager = SharedPrefManager(context)
    private val TAG = "MoodRepository"

    fun getMoodEntries(): List<MoodEntry> {
        return try {
            sharedPrefManager.getMoodEntries().sortedByDescending { it.timestamp }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting mood entries", e)
            emptyList()
        }
    }

    fun getRecentMoodEntries(limit: Int = 50): List<MoodEntry> {
        return try {
            getMoodEntries().take(limit)
        } catch (e: Exception) {
            Log.e(TAG, "Error getting recent mood entries", e)
            emptyList()
        }
    }

    fun addMoodEntry(emoji: String, note: String = "") {
        try {
            val entries = getMoodEntries().toMutableList()
            val newEntry = MoodEntry(
                id = UUID.randomUUID().toString(),
                emoji = emoji,
                note = note,
                timestamp = System.currentTimeMillis()
            )
            entries.add(0, newEntry)
            sharedPrefManager.saveMoodEntries(entries)
            Log.d(TAG, "Mood entry added: $emoji - $note")
        } catch (e: Exception) {
            Log.e(TAG, "Error adding mood entry", e)
            throw e
        }
    }

    fun getMoodEntriesForLastDays(days: Int): List<MoodEntry> {
        return try {
            val cutoff = System.currentTimeMillis() - (days * 24 * 60 * 60 * 1000L)
            getMoodEntries().filter { it.timestamp >= cutoff }
        } catch (e: Exception) {
            Log.e(TAG, "Error getting mood entries for last days", e)
            emptyList()
        }
    }

    fun deleteMoodEntry(entryId: String) {
        try {
            val entries = getMoodEntries().toMutableList()
            entries.removeAll { it.id == entryId }
            sharedPrefManager.saveMoodEntries(entries)
        } catch (e: Exception) {
            Log.e(TAG, "Error deleting mood entry", e)
        }
    }
}