package com.example.wellness.app.ui.fragments

import android.app.AlertDialog
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.wellness.app.data.models.Habit
import com.example.wellness.app.data.repositories.HabitRepository
import com.example.wellness.app.ui.adapters.HabitAdapter
//import com.wellness.app.data.models.Habit
//import com.wellness.app.data.repositories.HabitRepository
import com.example.wellness.databinding.FragmentHabitsBinding
//import com.wellness.app.ui.adapters.HabitAdapter
import com.example.wellness.databinding.DialogAddHabitBinding

class HabitsFragment : Fragment() {

    private var _binding: FragmentHabitsBinding? = null
    private val binding get() = _binding!!
    private lateinit var habitRepository: HabitRepository
    private lateinit var habitAdapter: HabitAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHabitsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        habitRepository = HabitRepository(requireContext())
        setupRecyclerView()
        loadHabits()

        binding.fabAddHabit.setOnClickListener {
            showAddHabitDialog()
        }
    }

    private fun setupRecyclerView() {
        habitAdapter = HabitAdapter(
            onIncrement = { habitId ->
                habitRepository.incrementHabitProgress(habitId)
                loadHabits()
            },
            onEdit = { habit ->
                showEditHabitDialog(habit)
            },
            onDelete = { habit ->
                showDeleteConfirmationDialog(habit)
            }
        )

        binding.rvHabits.apply {
            layoutManager = LinearLayoutManager(requireContext())
            adapter = habitAdapter
        }
    }

    private fun loadHabits() {
        val habits = habitRepository.getHabits()
        habitAdapter.submitList(habits)

        if (habits.isEmpty()) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvHabits.visibility = View.GONE
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvHabits.visibility = View.VISIBLE
        }
    }

    private fun showAddHabitDialog() {
        val dialogBinding = DialogAddHabitBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Add New Habit")
            .setView(dialogBinding.root)
            .setPositiveButton("Add") { _, _ ->
                val title = dialogBinding.etHabitTitle.text.toString().trim()
                val description = dialogBinding.etHabitDescription.text.toString().trim()
                val targetCount = dialogBinding.etTargetCount.text.toString().toIntOrNull() ?: 1

                if (title.isNotEmpty()) {
                    val habit = Habit(
                        title = title,
                        description = description,
                        targetCount = targetCount
                    )
                    habitRepository.addHabit(habit)
                    loadHabits()
                }
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()
    }

    private fun showEditHabitDialog(habit: Habit) {
        val dialogBinding = DialogAddHabitBinding.inflate(layoutInflater)
        dialogBinding.etHabitTitle.setText(habit.title)
        dialogBinding.etHabitDescription.setText(habit.description)
        dialogBinding.etTargetCount.setText(habit.targetCount.toString())

        val dialog = AlertDialog.Builder(requireContext())
            .setTitle("Edit Habit")
            .setView(dialogBinding.root)
            .setPositiveButton("Update") { _, _ ->
                val title = dialogBinding.etHabitTitle.text.toString().trim()
                val description = dialogBinding.etHabitDescription.text.toString().trim()
                val targetCount = dialogBinding.etTargetCount.text.toString().toIntOrNull() ?: 1

                if (title.isNotEmpty()) {
                    val updatedHabit = habit.copy(
                        title = title,
                        description = description,
                        targetCount = targetCount
                    )
                    habitRepository.updateHabit(updatedHabit)
                    loadHabits()
                }
            }
            .setNegativeButton("Cancel", null)
            .create()

        dialog.show()
    }

    private fun showDeleteConfirmationDialog(habit: Habit) {
        AlertDialog.Builder(requireContext())
            .setTitle("Delete Habit")
            .setMessage("Are you sure you want to delete '${habit.title}'?")
            .setPositiveButton("Delete") { _, _ ->
                habitRepository.deleteHabit(habit.id)
                loadHabits()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}