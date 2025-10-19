package com.example.wellness.app.ui.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.wellness.app.data.models.MoodEntry
import com.example.wellness.databinding.ItemMoodEntryBinding

class MoodAdapter(
    private val onItemClick: (MoodEntry) -> Unit = {},
    private val onItemLongClick: (MoodEntry) -> Unit = {}
) : ListAdapter<MoodEntry, MoodAdapter.MoodViewHolder>(MoodDiffCallback()) {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MoodViewHolder {
        val binding = ItemMoodEntryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return MoodViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MoodViewHolder, position: Int) {
        holder.bind(getItem(position))
    }

    inner class MoodViewHolder(private val binding: ItemMoodEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: MoodEntry) {
            binding.tvEmoji.text = entry.emoji
            binding.tvNote.text = if (entry.note.isNotEmpty()) entry.note else "No notes added"
            binding.tvDate.text = entry.getFormattedDate()
            binding.tvDay.text = entry.getDayOfWeek()


            binding.root.setOnClickListener {
                onItemClick(entry)
            }

            binding.root.setOnLongClickListener {
                onItemLongClick(entry)
                true
            }
        }
    }
}

class MoodDiffCallback : DiffUtil.ItemCallback<MoodEntry>() {
    override fun areItemsTheSame(oldItem: MoodEntry, newItem: MoodEntry): Boolean {
        return oldItem.id == newItem.id
    }

    override fun areContentsTheSame(oldItem: MoodEntry, newItem: MoodEntry): Boolean {
        return oldItem == newItem
    }
}