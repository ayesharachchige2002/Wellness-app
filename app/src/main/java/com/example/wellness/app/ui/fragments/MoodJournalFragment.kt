package com.example.wellness.app.ui.fragments

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.wellness.R
import com.example.wellness.app.data.models.MoodEntry
import com.example.wellness.app.data.repositories.MoodRepository
import com.example.wellness.databinding.FragmentMoodJournalBinding
import com.example.wellness.databinding.DialogAddMoodBinding
import com.example.wellness.databinding.ItemEmojiBinding
import com.example.wellness.app.ui.adapters.MoodAdapter

class MoodJournalFragment : Fragment() {

    private var _binding: FragmentMoodJournalBinding? = null
    private val binding get() = _binding!!
    private lateinit var moodRepository: MoodRepository
    private lateinit var moodAdapter: MoodAdapter
    private val TAG = "MoodJournalFragment"

    private val moodEmojis = listOf(
        "😊 Happy", "😄 Joyful", "😍 Loving", "🥰 Blessed",
        "🙂 Good", "😐 Neutral", "🙁 Sad", "😢 Crying",
        "😠 Angry", "😴 Tired", "🤔 Thoughtful", "😎 Cool"
    )

    private val TEST_MODE = false
    private val TEST_WITH_DIALOG = false

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        Log.d(TAG, "onCreateView: Starting fragment creation")
        try {
            _binding = FragmentMoodJournalBinding.inflate(inflater, container, false)
            Log.d(TAG, "onCreateView: Binding inflated successfully")
            return binding.root
        } catch (e: Exception) {
            Log.e(TAG, "onCreateView: Error inflating layout", e)
            throw e
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        Log.d(TAG, "onViewCreated: Starting view setup")

        try {

            Log.d(TAG, "onViewCreated: Initializing MoodRepository...")
            moodRepository = MoodRepository(requireContext())
            Log.d(TAG, "onViewCreated: MoodRepository initialized successfully")


            Log.d(TAG, "onViewCreated: Setting up RecyclerView...")
            setupRecyclerView()
            Log.d(TAG, "onViewCreated: RecyclerView setup successfully")


            Log.d(TAG, "onViewCreated: Loading initial mood entries...")
            loadMoodEntries()
            Log.d(TAG, "onViewCreated: Initial data loaded successfully")


            Log.d(TAG, "onViewCreated: Setting up click listeners...")
            setupClickListeners()
            Log.d(TAG, "onViewCreated: Click listeners setup successfully")

            Log.d(TAG, "onViewCreated: All setup completed successfully!")


        } catch (e: Exception) {
            Log.e(TAG, "onViewCreated: CRITICAL ERROR during setup", e)
            showToast("Failed to initialize Mood Journal: ${e.message}")
        }
    }

    private fun setupRecyclerView() {
        try {
            Log.d(TAG, "setupRecyclerView: Creating MoodAdapter...")
            moodAdapter = MoodAdapter(
                onItemClick = { entry ->
                    Log.d(TAG, "Adapter: Item clicked - ${entry.emoji}")
                    showEditMoodDialog(entry)
                },
                onItemLongClick = { entry ->
                    Log.d(TAG, "Adapter: Item long clicked - ${entry.emoji}")
                    showDeleteConfirmationDialog(entry)
                }
            )
            Log.d(TAG, "setupRecyclerView: MoodAdapter created successfully")

            binding.rvMoodEntries.apply {
                Log.d(TAG, "setupRecyclerView: Configuring RecyclerView...")
                layoutManager = LinearLayoutManager(requireContext())
                adapter = moodAdapter
                setHasFixedSize(true)
            }
            Log.d(TAG, "setupRecyclerView: RecyclerView configured successfully")

        } catch (e: Exception) {
            Log.e(TAG, "setupRecyclerView: Error setting up RecyclerView", e)
            throw e
        }
    }

    private fun setupClickListeners() {
        try {
            Log.d(TAG, "setupClickListeners: Setting up button listeners...")

            if (TEST_MODE) {
                Log.d(TAG, "setupClickListeners: USING TEST MODE")

                binding.fabAddMood.setOnClickListener {
                    Log.d(TAG, "FAB clicked - Test mode")
                    if (TEST_WITH_DIALOG) {
                       // testWithDialog()
                    } else {
                       // testAddMoodDirect()
                    }
                }


            } else {
                Log.d(TAG, "setupClickListeners: USING NORMAL MODE")

                binding.fabAddMood.setOnClickListener {
                    Log.d(TAG, "FAB clicked - Normal mode")
                    showAddMoodDialog()
                }


            }

            binding.btnShareSummary.setOnClickListener {
                Log.d(TAG, "Share Summary clicked")
                shareMoodSummary()
            }

            Log.d(TAG, "setupClickListeners: All listeners setup successfully")

        } catch (e: Exception) {
            Log.e(TAG, "setupClickListeners: Error setting up click listeners", e)
            showToast("Error setting up buttons")
        }
    }





    private fun showAddMoodDialog() {
        Log.d(TAG, "showAddMoodDialog: Starting normal dialog...")
        try {
            val dialogBinding = DialogAddMoodBinding.inflate(layoutInflater, null, false)
            Log.d(TAG, "showAddMoodDialog: Dialog layout inflated")

            // Set default emoji and description
            dialogBinding.selectedEmoji.text = "😊"
            dialogBinding.selectedMoodText.text = "Happy"
            Log.d(TAG, "showAddMoodDialog: Default emoji and description set")

            val dialog = AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.how_are_you_feeling))
                .setView(dialogBinding.root)
                .setPositiveButton(getString(R.string.save)) { _, _ ->
                    Log.d(TAG, "showAddMoodDialog: Save button clicked")
                    try {
                        val selectedEmoji = dialogBinding.selectedEmoji.text.toString()
                        val note = dialogBinding.etMoodNote.text.toString().trim()
                        Log.d(TAG, "showAddMoodDialog: Saving - Emoji: '$selectedEmoji', Note: '$note'")

                        if (selectedEmoji.isNotEmpty()) {
                            moodRepository.addMoodEntry(selectedEmoji, note)
                            loadMoodEntries()
                            showSuccessMessage()
                            Log.d(TAG, "showAddMoodDialog: Mood saved successfully")
                        } else {
                            showToast("Please select an emoji")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "showAddMoodDialog: Error saving mood", e)
                        showToast("Error saving mood: ${e.message}")
                    }
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .create()

            Log.d(TAG, "showAddMoodDialog: Setting up emoji grid...")
            setupEmojiGrid(dialogBinding)
            Log.d(TAG, "showAddMoodDialog: Showing dialog...")
            dialog.show()
            Log.d(TAG, "showAddMoodDialog: Dialog shown successfully")

        } catch (e: Exception) {
            Log.e(TAG, "showAddMoodDialog: CRITICAL ERROR showing dialog", e)
            showToast("Error showing dialog: ${e.message}")
        }
    }

    private fun setupEmojiGrid(dialogBinding: DialogAddMoodBinding) {
        Log.d(TAG, "setupEmojiGrid: Setting up emoji grid with adapter...")
        try {
            val emojiGrid = dialogBinding.emojiGrid

            // Create adapter for GridView
            val emojiAdapter = object : BaseAdapter() {
                private var selectedPosition = -1

                override fun getCount(): Int = moodEmojis.size
                override fun getItem(position: Int): String = moodEmojis[position]
                override fun getItemId(position: Int): Long = position.toLong()


                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val emojiView = convertView ?: LayoutInflater.from(requireContext())
                        .inflate(R.layout.item_emoji, parent, false)

                    val itemBinding = ItemEmojiBinding.bind(emojiView)
                    val moodItem = moodEmojis[position]

                    // Extract emoji and description
                    val emoji = moodItem.substringBefore(" ")
                    val description = moodItem.substringAfter(" ")

                    itemBinding.emojiText.text = emoji
                    itemBinding.moodText.text = description

                    // Set selection state
                    if (position == selectedPosition) {
                        itemBinding.emojiText.setBackgroundResource(R.drawable.emoji_selected_background)
                        itemBinding.moodText.setTextColor(requireContext().getColor(R.color.water_blue))
                    } else {
                        itemBinding.emojiText.setBackgroundResource(R.drawable.emoji_background)
                        itemBinding.moodText.setTextColor(requireContext().getColor(R.color.text_secondary))
                    }

                    // Click listener
                    emojiView.setOnClickListener {
                        Log.d(TAG, "setupEmojiGrid: Emoji clicked: $emoji ($description) at position $position")
                        dialogBinding.selectedEmoji.text = emoji
                        dialogBinding.selectedMoodText.text = description


                        selectedPosition = position
                        notifyDataSetChanged()
                    }

                    return emojiView
                }
            }

            emojiGrid.adapter = emojiAdapter
            Log.d(TAG, "setupEmojiGrid: Emoji grid setup successfully with adapter")

        } catch (e: Exception) {
            Log.e(TAG, "setupEmojiGrid: CRITICAL ERROR setting up emoji grid", e)
            showToast("Error setting up emoji selector")
        }
    }


    private fun loadMoodEntries() {
        Log.d(TAG, "loadMoodEntries: Loading mood entries...")
        try {
            val entries = moodRepository.getMoodEntries()
            Log.d(TAG, "loadMoodEntries: Retrieved ${entries.size} entries")

            moodAdapter.submitList(entries)
            Log.d(TAG, "loadMoodEntries: Adapter updated with ${entries.size} entries")

            updateEmptyState(entries.isEmpty())
            updateStats(entries)
            Log.d(TAG, "loadMoodEntries: UI updated successfully")

        } catch (e: Exception) {
            Log.e(TAG, "loadMoodEntries: Error loading entries", e)
            showToast("Error loading mood entries")
        }
    }

    private fun updateEmptyState(isEmpty: Boolean) {
        Log.d(TAG, "updateEmptyState: isEmpty = $isEmpty")
        if (isEmpty) {
            binding.emptyState.visibility = View.VISIBLE
            binding.rvMoodEntries.visibility = View.GONE
            binding.statsContainer.visibility = View.GONE
            binding.btnShareSummary.visibility = View.GONE
            Log.d(TAG, "updateEmptyState: Showing empty state")
        } else {
            binding.emptyState.visibility = View.GONE
            binding.rvMoodEntries.visibility = View.VISIBLE
            binding.statsContainer.visibility = View.VISIBLE
            binding.btnShareSummary.visibility = View.VISIBLE
            Log.d(TAG, "updateEmptyState: Showing mood entries")
        }
    }

    private fun updateStats(entries: List<MoodEntry>) {
        Log.d(TAG, "updateStats: Updating stats for ${entries.size} entries")
        try {
            if (entries.isNotEmpty()) {
                val todayEntries = entries.filter {
                    android.text.format.DateUtils.isToday(it.timestamp)
                }
                binding.tvTodayCount.text = todayEntries.size.toString()
                binding.tvTotalCount.text = entries.size.toString()

                val latestMood = entries.firstOrNull()
                latestMood?.let {
                    binding.tvLatestMood.text = it.emoji
                }

                binding.statsContainer.visibility = View.VISIBLE
                Log.d(TAG, "updateStats: Stats updated - Today: ${todayEntries.size}, Total: ${entries.size}")
            } else {
                binding.statsContainer.visibility = View.GONE
                Log.d(TAG, "updateStats: No entries, hiding stats")
            }
        } catch (e: Exception) {
            Log.e(TAG, "updateStats: Error updating stats", e)
        }
    }

    private fun showEditMoodDialog(entry: MoodEntry) {
        Log.d(TAG, "showEditMoodDialog: Editing entry: ${entry.emoji}")
        try {
            val dialogBinding = DialogAddMoodBinding.inflate(layoutInflater, null, false)


            dialogBinding.selectedEmoji.text = entry.emoji
            dialogBinding.etMoodNote.setText(entry.note)

            val dialog = AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.edit_mood))
                .setView(dialogBinding.root)
                .setPositiveButton(getString(R.string.update)) { _, _ ->
                    try {
                        val selectedEmoji = dialogBinding.selectedEmoji.text.toString()
                        val note = dialogBinding.etMoodNote.text.toString().trim()

                        if (selectedEmoji.isNotEmpty()) {

                            moodRepository.deleteMoodEntry(entry.id)
                            moodRepository.addMoodEntry(selectedEmoji, note)
                            loadMoodEntries()
                            showSuccessMessage("Mood updated!")
                        }
                    } catch (e: Exception) {
                        Log.e(TAG, "showEditMoodDialog: Error updating mood", e)
                        showToast("Error updating mood")
                    }
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .create()

            setupEmojiGrid(dialogBinding)
            dialog.show()

        } catch (e: Exception) {
            Log.e(TAG, "showEditMoodDialog: Error showing edit dialog", e)
            showToast("Error editing mood")
        }
    }

    private fun showDeleteConfirmationDialog(entry: MoodEntry) {
        Log.d(TAG, "showDeleteConfirmationDialog: Deleting entry: ${entry.emoji}")
        try {
            AlertDialog.Builder(requireContext())
                .setTitle(getString(R.string.delete_mood_entry))
                .setMessage(getString(R.string.delete_mood_confirmation))
                .setPositiveButton(getString(R.string.delete)) { _, _ ->
                    try {
                        moodRepository.deleteMoodEntry(entry.id)
                        loadMoodEntries()
                        showSuccessMessage("Mood entry deleted")
                    } catch (e: Exception) {
                        Log.e(TAG, "showDeleteConfirmationDialog: Error deleting", e)
                        showToast("Error deleting mood entry")
                    }
                }
                .setNegativeButton(getString(R.string.cancel), null)
                .show()
        } catch (e: Exception) {
            Log.e(TAG, "showDeleteConfirmationDialog: Error showing dialog", e)
        }
    }

    private fun shareMoodSummary() {
        Log.d(TAG, "shareMoodSummary: Sharing mood summary...")
        try {
            val entries = moodRepository.getMoodEntriesForLastDays(7)
            if (entries.isNotEmpty()) {
                val summary = buildMoodSummary(entries)
                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    putExtra(Intent.EXTRA_TEXT, summary)
                    type = "text/plain"
                }
                startActivity(Intent.createChooser(shareIntent, getString(R.string.share_mood_summary)))
                Log.d(TAG, "shareMoodSummary: Share intent launched")
            } else {
                showToast("No mood entries to share")
            }
        } catch (e: Exception) {
            Log.e(TAG, "shareMoodSummary: Error sharing", e)
            showToast("Error sharing summary")
        }
    }

    private fun buildMoodSummary(entries: List<MoodEntry>): String {
        val dateFormat = java.text.SimpleDateFormat("MMM dd", java.util.Locale.getDefault())
        val summary = StringBuilder("🌟 My Mood Journal Summary 🌟\n\n")
        summary.append("Here's how I've been feeling this week:\n\n")

        entries.forEach { entry ->
            val date = java.util.Date(entry.timestamp)
            val noteText = if (entry.note.isNotEmpty()) " - ${entry.note}" else ""
            summary.append("${dateFormat.format(date)}: ${entry.emoji}${noteText}\n")
        }

        return summary.toString()
    }

    private fun showSuccessMessage(message: String = "Mood added!") {
        showToast(message)
        Log.d(TAG, "showSuccessMessage: $message")
    }

    private fun showToast(message: String) {
        android.widget.Toast.makeText(requireContext(), message, android.widget.Toast.LENGTH_SHORT).show()
        Log.d(TAG, "Toast shown: $message")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: Refreshing data...")
        loadMoodEntries()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        Log.d(TAG, "onDestroyView: Cleaning up...")
        _binding = null
    }
}