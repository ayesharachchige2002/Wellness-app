package com.example.wellness.app.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.wellness.app.data.models.AppSettings
import com.example.wellness.app.data.models.WaterIntake
import com.example.wellness.app.data.preferences.SharedPrefManager
import com.example.wellness.databinding.FragmentSettingsBinding
import com.example.wellness.app.utils.WorkManagerHelper
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.min

class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!
    private lateinit var sharedPrefManager: SharedPrefManager
    private lateinit var workManagerHelper: WorkManagerHelper

    companion object {
        private const val DAILY_WATER_GOAL = 3700
        private const val DEFAULT_WATER_GOAL = 3700
    }

    private var currentWaterIntake = 0
    private var dailyWaterGoal = DEFAULT_WATER_GOAL

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        sharedPrefManager = SharedPrefManager(requireContext())
        workManagerHelper = WorkManagerHelper(requireContext())

        initViews()
        loadSettings()
        loadWaterData()
        setupListeners()
        setupWeeklyProgress()
        setupBroadcastReceiver()
    }

    private fun initViews() {

        // binding.waterProgressView.maxProgress = DAILY_WATER_GOAL
    }

    private fun loadSettings() {
        val settings = sharedPrefManager.getAppSettings()

        binding.switchHydrationReminder.isChecked = settings.hydrationReminderEnabled
        binding.switchNotifications.isChecked = settings.notificationEnabled
        binding.etReminderInterval.setText(settings.reminderInterval.toString())

        // load custom water goal if exists
        dailyWaterGoal = sharedPrefManager.getWaterGoalWithDefault()
        binding.etWaterGoal.setText((dailyWaterGoal / 1000f).toString())

        updateReminderIntervalVisibility(settings.hydrationReminderEnabled)
    }

    private fun loadWaterData() {
        lifecycleScope.launch {
            val todayWater = sharedPrefManager.getTodayWaterIntake()
            currentWaterIntake = todayWater.amount
            dailyWaterGoal = todayWater.goal
            updateWaterUI()
            setupWeeklyProgress()
        }
    }

    private fun setupListeners() {
        // existing settings listeners
        binding.switchHydrationReminder.setOnCheckedChangeListener { _, isChecked ->
            updateReminderIntervalVisibility(isChecked)
            saveSettings()
        }

        binding.switchNotifications.setOnCheckedChangeListener { _, _ ->
            saveSettings()
        }

        binding.etReminderInterval.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                saveSettings()
            }
        }

        binding.btnResetData.setOnClickListener {
            showResetConfirmationDialog()
        }

        // water tracking listeners
        binding.btnAdd250ml.setOnClickListener { addWater(250) }
        binding.btnAdd500ml.setOnClickListener { addWater(500) }
        binding.btnAddCustom.setOnClickListener { addCustomWater() }

        binding.etWaterGoal.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                saveWaterGoal()
            }
        }

        // q actions
        binding.btnQuickActions.setOnClickListener {
            showQuickActionsMenu()
        }

        // add water  custom amount field
        binding.etCustomWater.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                addCustomWater()
                true
            } else {
                false
            }
        }
    }

    private fun addWater(amount: Int) {
        currentWaterIntake += amount
        saveWaterIntake()
        updateWaterUI()
        showWaterAddedMessage(amount)

        // check if goal reached
        if (currentWaterIntake >= dailyWaterGoal) {
            showGoalAchievedCelebration()
        }

        //smart reminders based on new water intake
        updateSmartReminders()
    }

    private fun addCustomWater() {
        val customAmount = binding.etCustomWater.text.toString().toIntOrNull() ?: 0
        if (customAmount > 0 && customAmount <= 5000) {
            addWater(customAmount)
            binding.etCustomWater.text?.clear()
            // hide keyboard
            val imm = requireContext().getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
            imm.hideSoftInputFromWindow(binding.etCustomWater.windowToken, 0)
        } else {
            showError("Please enter amount between 1-5000 ml")
        }
    }

    private fun saveWaterIntake() {
        lifecycleScope.launch {
            val today = getStartOfDay()
            val waterIntake = WaterIntake(
                date = today,
                amount = currentWaterIntake,
                goal = dailyWaterGoal
            )
            sharedPrefManager.saveWaterIntake(waterIntake)


            setupWeeklyProgress()


            updateWidgets()
        }
    }

    private fun saveWaterGoal() {
        val goalText = binding.etWaterGoal.text.toString()
        val goalInLiters = goalText.toFloatOrNull() ?: (DAILY_WATER_GOAL / 1000f)
        dailyWaterGoal = (goalInLiters * 1000).toInt().coerceIn(500, 10000)

        sharedPrefManager.saveWaterGoal(dailyWaterGoal)
        updateWaterUI()


        saveWaterIntake()
    }

    private fun updateWaterUI() {
        binding.tvCurrentWater.text = currentWaterIntake.toString()
        binding.tvWaterGoal.text = "/ $dailyWaterGoal ml"

        val progress = if (dailyWaterGoal > 0) {
            min(100f, (currentWaterIntake.toFloat() / dailyWaterGoal) * 100)
        } else {
            0f
        }


        binding.tvWaterProgress.text = String.format("%.1f%%", progress)


        val remaining = dailyWaterGoal - currentWaterIntake
        binding.tvRemainingWater.text = if (remaining > 0) {
            "$remaining ml remaining"
        } else {
            "Goal achieved! 🎉"
        }


        binding.progressBarWater.max = dailyWaterGoal
        binding.progressBarWater.progress = currentWaterIntake


        updateHydrationNotification()
    }

    private fun updateHydrationNotification() {
        val message = workManagerHelper.getSmartHydrationMessage(currentWaterIntake, dailyWaterGoal)
        workManagerHelper.updateHydrationNotificationMessage(message)
    }

    private fun updateSmartReminders() {
        if (sharedPrefManager.getAppSettings().hydrationReminderEnabled) {
            workManagerHelper.scheduleSmartHydrationReminder(
                intervalMinutes = sharedPrefManager.getAppSettings().reminderInterval.toLong(),
                currentWaterIntake = currentWaterIntake,
                dailyGoal = dailyWaterGoal
            )
        }
    }

    private fun updateWidgets() {

        try {
            com.example.wellness.app.widget.MyWellnessWidgetProvider.updateAllWidgets(requireContext())
        } catch (e: Exception) {

            android.util.Log.d("SettingsFragment", "Widget update not available")
        }
    }

    private fun showWaterAddedMessage(amount: Int) {
        android.widget.Toast.makeText(
            requireContext(),
            "💧 $amount ml added! Total: $currentWaterIntake/$dailyWaterGoal ml",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    private fun showGoalAchievedCelebration() {
        android.widget.Toast.makeText(
            requireContext(),
            "🎉 Congratulations! You've reached your daily water goal!",
            android.widget.Toast.LENGTH_LONG
        ).show()


        lifecycleScope.launch {
            val currentStreak = sharedPrefManager.getCurrentStreak()
            val bestStreak = sharedPrefManager.getBestStreak()

            if (currentStreak > 1) {
                android.widget.Toast.makeText(
                    requireContext(),
                    "🔥 You're on a $currentStreak-day streak! (Best: $bestStreak days)",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun setupWeeklyProgress() {
        lifecycleScope.launch {
            val weeklyData = sharedPrefManager.getWeeklyWaterIntake()
            updateWeeklyProgressBars(weeklyData)
        }
    }

    private fun updateWeeklyProgressBars(weeklyData: List<WaterIntake>) {
        val calendar = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("EEE", Locale.getDefault())

        //the progress container
        val container = binding.weeklyProgressContainer


        for (i in 0 until container.childCount) {
            val dayLayout = container.getChildAt(i) as? android.widget.LinearLayout
            if (dayLayout != null && dayLayout.childCount >= 3) {

                calendar.timeInMillis = System.currentTimeMillis()
                calendar.add(Calendar.DAY_OF_YEAR, -i)
                val date = getStartOfDay(calendar.timeInMillis)


                val waterData = weeklyData.find { it.date == date }
                val amount = waterData?.amount ?: 0
                val goal = waterData?.goal ?: dailyWaterGoal
                val progress = if (goal > 0) (amount.toFloat() / goal) * 100 else 0f

                // Get the views
                val dayLabel = dayLayout.getChildAt(0) as? android.widget.TextView
                val progressBar = dayLayout.getChildAt(1) as? android.widget.ProgressBar
                val progressText = dayLayout.getChildAt(2) as? android.widget.TextView

                // day label with actual day name
                val dayName = dateFormat.format(Date(date))
                dayLabel?.text = dayName

                //  progress bar
                progressBar?.max = 100
                progressBar?.progress = progress.toInt()

                // progress text with color coding
                progressText?.text = String.format("%.0f%%", progress)
                when {
                    progress >= 100 -> progressText?.setTextColor(requireContext().getColor(com.example.wellness.R.color.success_green))
                    progress >= 70 -> progressText?.setTextColor(requireContext().getColor(com.example.wellness.R.color.water_blue))
                    else -> progressText?.setTextColor(requireContext().getColor(com.example.wellness.R.color.text_secondary))
                }
            }
        }
    }

    private fun showQuickActionsMenu() {
        val actions = arrayOf("Add 150 ml", "Add 750 ml", "Add 1000 ml", "Reset Today", "View History", "Statistics")

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Quick Actions")
            .setItems(actions) { _, which ->
                when (which) {
                    0 -> addWater(150)
                    1 -> addWater(750)
                    2 -> addWater(1000)
                    3 -> showResetWaterConfirmation()
                    4 -> showWaterHistory()
                    5 -> showStatistics()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showResetWaterConfirmation() {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Reset Today's Water")
            .setMessage("Are you sure you want to reset today's water intake?")
            .setPositiveButton("Reset") { _, _ ->
                resetTodayWater()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun resetTodayWater() {
        currentWaterIntake = 0
        saveWaterIntake()
        updateWaterUI()
        android.widget.Toast.makeText(requireContext(), "Today's water intake reset", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun showWaterHistory() {
        lifecycleScope.launch {
            val weeklyData = sharedPrefManager.getWeeklyWaterIntake()
            showWeeklySummary(weeklyData)
        }
    }

    private fun showWeeklySummary(weeklyData: List<WaterIntake>) {
        val summary = StringBuilder("📊 Weekly Water Intake\n\n")
        val dateFormat = SimpleDateFormat("MMM dd", Locale.getDefault())

        weeklyData.sortedByDescending { it.date }.forEach { intake ->
            val dateStr = dateFormat.format(Date(intake.date))
            val percentage = if (intake.goal > 0) (intake.amount.toFloat() / intake.goal * 100) else 0f
            val status = if (intake.amount >= intake.goal) "✅" else "⏳"
            summary.append("$status $dateStr: ${intake.amount} ml (${"%.1f".format(percentage)}%)\n")
        }

        // add summary statistics
        val total = weeklyData.sumOf { it.amount }
        val average = if (weeklyData.isNotEmpty()) total / weeklyData.size else 0
        val goalDays = weeklyData.count { it.amount >= it.goal }

        summary.append("\n📈 Summary:\n")
        summary.append("Total: ${total} ml\n")
        summary.append("Daily Avg: ${average} ml\n")
        summary.append("Goal Days: ${goalDays}/7\n")

        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Water History")
            .setMessage(summary.toString())
            .setPositiveButton("OK", null)
            .show()
    }

    private fun showStatistics() {
        lifecycleScope.launch {
            val stats = sharedPrefManager.getWaterStatistics()
            val insights = sharedPrefManager.getHydrationInsights()

            val message = StringBuilder("📊 Hydration Statistics\n\n")

            message.append("Current Streak: ${stats["currentStreak"]} days\n")
            message.append("Best Streak: ${stats["bestStreak"]} days\n")
            message.append("Weekly Average: ${insights["weeklyAverage"]} ml\n")
            message.append("Goal Achievement: ${"%.1f".format(stats["goalAchievementRate"])}%\n")
            message.append("Consistency Score: ${"%.1f".format(insights["consistencyScore"])}%\n\n")

            message.append("💡 Tips:\n")
            when {
                insights["consistencyScore"] as Float > 80f -> message.append("Excellent consistency! Keep it up! 🎉")
                insights["consistencyScore"] as Float > 60f -> message.append("Good progress! Try to be more consistent.")
                else -> message.append("Focus on building consistent hydration habits.")
            }

            android.app.AlertDialog.Builder(requireContext())
                .setTitle("Hydration Insights")
                .setMessage(message.toString())
                .setPositiveButton("OK", null)
                .show()
        }
    }

    private fun saveSettings() {
        val interval = binding.etReminderInterval.text.toString().toIntOrNull() ?: 60
        val settings = AppSettings(
            hydrationReminderEnabled = binding.switchHydrationReminder.isChecked,
            reminderInterval = interval,
            notificationEnabled = binding.switchNotifications.isChecked,
            firstLaunch = false
        )

        sharedPrefManager.saveAppSettings(settings)

        //  hydration reminder
        if (settings.hydrationReminderEnabled) {
            workManagerHelper.scheduleHydrationReminder(settings.reminderInterval.toLong())

            updateSmartReminders()
        } else {
            workManagerHelper.cancelHydrationReminder()
        }
    }

    private fun updateReminderIntervalVisibility(isVisible: Boolean) {
        binding.reminderIntervalLayout.visibility = if (isVisible) View.VISIBLE else View.GONE
    }

    private fun showResetConfirmationDialog() {
        android.app.AlertDialog.Builder(requireContext())
            .setTitle("Reset All Data")
            .setMessage("Are you sure you want to delete all your data including water intake, habits, and mood entries?")
            .setPositiveButton("Reset") { _, _ ->
                resetAllData()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun resetAllData() {
        lifecycleScope.launch {
            sharedPrefManager.saveHabits(emptyList())
            sharedPrefManager.saveMoodEntries(emptyList())
            sharedPrefManager.resetWaterData()

            currentWaterIntake = 0
            dailyWaterGoal = DAILY_WATER_GOAL
            binding.etWaterGoal.setText((DAILY_WATER_GOAL / 1000f).toString())

            updateWaterUI()
            setupWeeklyProgress()

            // cancel all reminders
            workManagerHelper.cancelHydrationReminder()

            android.widget.Toast.makeText(requireContext(), "All data has been reset", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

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

    private fun showError(message: String) {
        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_SHORT).show()
    }


    private val waterUpdateReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: android.content.Intent?) {
            if (intent?.action == "WATER_INTAKE_UPDATED") {
                loadWaterData()
            }
        }
    }

    private fun setupBroadcastReceiver() {
        val filter = android.content.IntentFilter("WATER_INTAKE_UPDATED")


        androidx.localbroadcastmanager.content.LocalBroadcastManager.getInstance(requireContext())
            .registerReceiver(waterUpdateReceiver, filter)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        try {

            androidx.localbroadcastmanager.content.LocalBroadcastManager.getInstance(requireContext())
                .unregisterReceiver(waterUpdateReceiver)
        } catch (e: Exception) {

        }
        _binding = null
    }
}