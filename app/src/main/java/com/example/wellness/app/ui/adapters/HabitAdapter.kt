package com.example.wellness.app.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.wellness.app.data.models.Habit

import com.example.wellness.databinding.ItemHabitBinding

class HabitAdapter(
    private val onIncrement: (String) -> Unit,
    private val onEdit: (Habit) -> Unit,
    private val onDelete: (Habit) -> Unit
) : ListAdapter<Habit, HabitAdapter.HabitViewHolder>(HabitDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HabitViewHolder {
        val binding = ItemHabitBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return HabitViewHolder(binding)
    }

    override fun onBindViewHolder(holder: HabitViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class HabitViewHolder(private val binding: ItemHabitBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(habit: Habit) {
            binding.tvHabitTitle.text = habit.title
            binding.tvHabitDescription.text = habit.description
            binding.tvProgress.text = "${habit.currentCount}/${habit.targetCount}"
            binding.progressBar.max = habit.targetCount
            binding.progressBar.progress = habit.currentCount

            val percentage = habit.getCompletionPercentage()
            binding.tvPercentage.text = "${percentage.toInt()}%"

            //  state
            if (habit.completed) {
                binding.cardHabit.setCardBackgroundColor(
                    binding.root.context.getColor(android.R.color.holo_green_light)
                )
                binding.btnIncrement.isEnabled = false
            } else {
                binding.cardHabit.setCardBackgroundColor(
                    binding.root.context.getColor(android.R.color.background_light)
                )
                binding.btnIncrement.isEnabled = true
            }

            binding.btnIncrement.setOnClickListener {
                onIncrement(habit.id)
            }

            binding.btnEdit.setOnClickListener {
                onEdit(habit)
            }

            binding.btnDelete.setOnClickListener {
                onDelete(habit)
            }
        }
    }
}

class HabitDiffCallback : DiffUtil.ItemCallback<Habit>() {
    override fun areItemsTheSame(oldItem: Habit, newItem: Habit): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: Habit, newItem: Habit): Boolean {
        return oldItem == newItem
    }
}