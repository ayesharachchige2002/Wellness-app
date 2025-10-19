package com.example.wellness.app.ui.fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.airbnb.lottie.LottieDrawable
import com.example.wellness.R
import com.example.wellness.app.data.repositories.HabitRepository
import com.example.wellness.app.data.repositories.MoodRepository
import com.example.wellness.databinding.FragmentDashboardBinding
import kotlinx.coroutines.launch
import java.util.Calendar


class DashboardFragment : Fragment() {

    private var _binding: FragmentDashboardBinding? = null
    private val binding get() = _binding!!
    private lateinit var habitRepository: HabitRepository
    private lateinit var moodRepository: MoodRepository

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDashboardBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        habitRepository = HabitRepository(requireContext())
        moodRepository = MoodRepository(requireContext())

        setupLottieAnimation()
        updateGreeting()
        loadDashboardData()
        setupClickListeners()
    }

    private fun setupLottieAnimation() {
        with(binding.progressCircular) {

            repeatCount = LottieDrawable.INFINITE
            playAnimation()
        }
    }

    private fun updateGreeting() {
        val calendar = Calendar.getInstance()
        val hour = calendar.get(Calendar.HOUR_OF_DAY)

        val greeting = when (hour) {
            in 5..11 -> {
                "Good Morning! ☀️"
            }
            in 12..17 -> {
                "Good Afternoon! 🌤️"
            }
            in 18..21 -> {
                "Good Evening! 🌙"
            }
            else -> {
                "Good Night! 🌟"
            }
        }

        binding.tvGreeting.text = greeting
    }

    private fun loadDashboardData() {
        lifecycleScope.launch {
            try {

                val habits = habitRepository.getHabits()
                val completionPercentage = habitRepository.getTodayCompletionPercentage()
                val recentMoods = moodRepository.getMoodEntriesForLastDays(7)
                val completedHabitsCount = habits.count { it.completed }
                val totalHabitsCount = habits.size


                updateProgressSection(completionPercentage, completedHabitsCount, totalHabitsCount)
                updateStatsSection(habits, recentMoods)
                updateCompletedSection(completedHabitsCount, totalHabitsCount)

            } catch (e: Exception) {

                e.printStackTrace()
                setDefaultValues()
            }
        }
    }

    private fun updateProgressSection(completionPercentage: Float, completed: Int, total: Int) {

        binding.tvCompletionPercent.text = "${completionPercentage.toInt()}%"


        updateProgressColor(completionPercentage)
    }

    private fun updateStatsSection(habits: List<com.example.wellness.app.data.models.Habit>, recentMoods: List<com.example.wellness.app.data.models.MoodEntry>) {

        binding.tvHabitsCount.text = habits.size.toString()


        val latestMood = if (recentMoods.isNotEmpty()) {

            recentMoods.lastOrNull()
        } else {
            null
        }
        binding.tvRecentMood.text = latestMood?.emoji ?: getDefaultMoodEmoji()
    }

    private fun updateCompletedSection(completedCount: Int, totalCount: Int) {
        binding.tvCompletedHabits.text = completedCount.toString()


        val context = requireContext()
        when {
            completedCount == totalCount && totalCount > 0 -> {
                // All habits completed
                binding.tvCompletedHabits.setTextColor(context.getColor(R.color.success_green))
            }
            completedCount == 0 -> {
                // No habits completed
                binding.tvCompletedHabits.setTextColor(context.getColor(R.color.text_secondary))
            }
            else -> {
                // Some habits completed
                binding.tvCompletedHabits.setTextColor(context.getColor(R.color.water_blue))
            }
        }
    }

    private fun updateProgressColor(percentage: Float) {
        val context = requireContext()
        val colorRes = when {
            percentage >= 80 -> R.color.success_green
            percentage >= 50 -> R.color.water_blue
            percentage >= 25 -> R.color.warning_orange
            else -> R.color.text_secondary
        }
        binding.tvCompletionPercent.setTextColor(context.getColor(colorRes))
    }

    private fun getDefaultMoodEmoji(): String {
        return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "☀️" // Morning sun
            in 12..17 -> "😊" // Neutral happy
            in 18..21 -> "🌙" // Evening moon
            else -> "⭐" // Night star
        }
    }

    private fun setDefaultValues() {
        val context = requireContext()

        binding.tvCompletionPercent.text = "0%"
        binding.tvHabitsCount.text = "0"
        binding.tvCompletedHabits.text = "0"
        binding.tvRecentMood.text = getDefaultMoodEmoji()
        binding.tvCompletionPercent.setTextColor(context.getColor(R.color.text_secondary))
        binding.tvCompletedHabits.setTextColor(context.getColor(R.color.text_secondary))
    }

    private fun setupClickListeners() {
        // habits card click listener
        binding.cardHabits.setOnClickListener {
            navigateToTab(R.id.nav_habits)
        }

        // mood card click listener
        binding.cardMood.setOnClickListener {
            navigateToTab(R.id.nav_mood)
        }

        // add click listener to progress circular for refresh
        binding.progressCircular.setOnClickListener {
            loadDashboardData()
        }

        // add click listener to welcome area for refresh
        binding.tvGreeting.setOnClickListener {
            loadDashboardData()
        }
    }

    //weekly progress



    private fun navigateToTab(tabId: Int) {
        try {
            val bottomNav = requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottom_navigation)
            bottomNav.selectedItemId = tabId
        } catch (e: Exception) {
            e.printStackTrace()

            showNavigationError()
        }
    }

    private fun showNavigationError() {

        // Toast.makeText(requireContext(), "Navigation unavailable", Toast.LENGTH_SHORT).show()
    }

    override fun onResume() {
        super.onResume()

        updateGreeting()
        loadDashboardData()


        binding.progressCircular.playAnimation()
    }

    override fun onPause() {
        super.onPause()

        binding.progressCircular.pauseAnimation()
    }

    override fun onDestroyView() {
        super.onDestroyView()

        binding.progressCircular.cancelAnimation()
        _binding = null
    }

    companion object {
        fun newInstance(): DashboardFragment {
            return DashboardFragment()
        }
    }
}