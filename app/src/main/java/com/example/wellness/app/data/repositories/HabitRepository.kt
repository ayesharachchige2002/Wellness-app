package com.example.wellness.app.data.repositories

import android.content.Context
import com.example.wellness.app.data.models.Habit
import com.example.wellness.app.data.preferences.SharedPrefManager
//import com.wellness.app.data.models.Habit
//import com.wellness.app.data.preferences.SharedPrefManager
import java.util.*

class HabitRepository(private val context: Context) {
    private val sharedPrefManager = SharedPrefManager(context)

    fun getHabits(): List<Habit> {
        sharedPrefManager.resetDailyData()
        return sharedPrefManager.getHabits()
    }

    fun addHabit(habit: Habit) {
        val habits = getHabits().toMutableList()
        habits.add(habit.copy(id = UUID.randomUUID().toString()))
        sharedPrefManager.saveHabits(habits)
    }

    fun updateHabit(updatedHabit: Habit) {
        val habits = getHabits().toMutableList()
        val index = habits.indexOfFirst { it.id == updatedHabit.id }
        if (index != -1) {
            habits[index] = updatedHabit
            sharedPrefManager.saveHabits(habits)
        }
    }

    fun deleteHabit(habitId: String) {
        val habits = getHabits().toMutableList()
        habits.removeAll { it.id == habitId }
        sharedPrefManager.saveHabits(habits)
    }

    fun incrementHabitProgress(habitId: String) {
        val habits = getHabits()
        val habit = habits.find { it.id == habitId }
        habit?.let {
            val newCount = it.currentCount + 1
            val completed = newCount >= it.targetCount
            updateHabit(it.copy(currentCount = newCount, completed = completed))
        }
    }

    fun getTodayCompletionPercentage(): Float {
        val habits = getHabits()
        return if (habits.isNotEmpty()) {
            habits.map { it.getCompletionPercentage() }.average().toFloat()
        } else 0f
    }
}