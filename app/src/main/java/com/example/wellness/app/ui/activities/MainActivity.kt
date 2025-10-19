package com.example.wellness.app.ui.activities

import android.content.Intent
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.wellness.R
import com.example.wellness.app.data.preferences.AuthManager
import com.example.wellness.app.ui.fragments.DashboardFragment
import com.example.wellness.app.ui.fragments.HabitsFragment
import com.example.wellness.app.ui.fragments.MoodJournalFragment
import com.example.wellness.app.ui.fragments.SettingsFragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class MainActivity : AppCompatActivity() {

    private lateinit var bottomNavigation: BottomNavigationView
    private lateinit var authManager: AuthManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        authManager = AuthManager(this)


        if (!authManager.isLoggedIn()) {
            redirectToLogin()
            return
        }

        setContentView(R.layout.activity_main)
        setupUI(savedInstanceState)
    }

    private fun setupUI(savedInstanceState: Bundle?) {
        setupBottomNavigation()
        setupToolbar()


        if (savedInstanceState == null) {
            loadFragment(DashboardFragment())
        }
    }

    private fun setupBottomNavigation() {
        bottomNavigation = findViewById(R.id.bottom_navigation)
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_dashboard -> loadFragment(DashboardFragment())
                R.id.nav_habits -> loadFragment(HabitsFragment())
                R.id.nav_mood -> loadFragment(MoodJournalFragment())
                R.id.nav_settings -> loadFragment(SettingsFragment())
            }
            true
        }

       // setupNavigationBadges()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<androidx.appcompat.widget.Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)


        supportActionBar?.setDisplayShowTitleEnabled(false)


        authManager.getCurrentUser()?.let { user ->
            supportActionBar?.subtitle = "Hello, ${user.username}"
        }
    }



   /* private fun setupNavigationBadges() {

        val habitsBadge = bottomNavigation.getOrCreateBadge(R.id.nav_habits)
        habitsBadge.isVisible = true
        habitsBadge.number = 0
        habitsBadge.backgroundColor = getColor(R.color.water_blue)
    }*/

    private fun loadFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.fade_in,
                R.anim.fade_out
            )
            .replace(R.id.fragment_container, fragment)
            .commit()
    }

    override fun onCreateOptionsMenu(menu: Menu): Boolean {
        menuInflater.inflate(R.menu.main_toolbar_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_profile -> {
                showProfileDialog()
                true
            }
            R.id.menu_logout -> {
                showLogoutConfirmation()
                true
            }
            R.id.menu_help -> {
                showHelp()
                true
            }
            R.id.menu_about -> {
                showAbout()
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    private fun showProfileDialog() {
        val user = authManager.getCurrentUser()
        MaterialAlertDialogBuilder(this)
            .setTitle("Profile")
            .setMessage(
                "Username: ${user?.username ?: "N/A"}\n" +
                        "Email: ${user?.email ?: "N/A"}\n" +
                        "Member since: ${getFormattedJoinDate(user)}"
            )
            .setPositiveButton("OK", null)
            .setNeutralButton("Edit Profile") { _, _ ->
                // TODO: Implement edit profile functionality
                showMessage("Edit profile feature coming soon!")
            }
            .show()
    }

    private fun showLogoutConfirmation() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Logout")
            .setMessage("Are you sure you want to logout?")
            .setPositiveButton("Logout") { _, _ ->
                performLogout()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun performLogout() {
        authManager.logout()
        showMessage("Logged out successfully")
        redirectToLogin()
    }

    private fun showHelp() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Help & Support")
            .setMessage(
                "📊 Dashboard: View your daily progress and weekly water intake\n\n" +
                        "💧 Water Tracking: Log your water intake in Settings\n\n" +
                        "✅ Habits: Track your daily wellness habits\n\n" +
                        "😊 Mood Journal: Record your daily mood\n\n" +
                        "⚙️ Settings: Manage your preferences and goals"
            )
            .setPositiveButton("Got it", null)
            .show()
    }

    private fun showAbout() {
        MaterialAlertDialogBuilder(this)
            .setTitle("About Wellness Tracker")
            .setMessage(
                "Wellness Tracker v1.0\n\n" +
                        "Stay hydrated and build healthy habits with our comprehensive wellness tracking app.\n\n" +
                        "Features:\n" +
                        "• Water intake tracking\n" +
                        "• Habit formation\n" +
                        "• Mood journaling\n" +
                        "• Progress analytics\n" +
                        "• Smart reminders"
            )
            .setPositiveButton("OK", null)
            .show()
    }

    private fun getFormattedJoinDate(user: com.example.wellness.app.data.models.User?): String {
        return if (user != null) {
            val date = java.text.SimpleDateFormat("MMM dd, yyyy", java.util.Locale.getDefault())
                .format(java.util.Date(user.createdAt))
            date
        } else {
            "Unknown"
        }
    }

    private fun redirectToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }

    private fun showMessage(message: String) {
        android.widget.Toast.makeText(this, message, android.widget.Toast.LENGTH_SHORT).show()
    }

    /* Handle back button press
    override fun onBackPressed() {
        when {
            bottomNavigation.selectedItemId != R.id.nav_dashboard -> {
                // Navigate to dashboard instead of exiting
                bottomNavigation.selectedItemId = R.id.nav_dashboard
            }
            supportFragmentManager.backStackEntryCount > 0 -> {
                super.onBackPressed()
            }
            else -> {
                showExitConfirmation()
            }
        }
    }*/

    private fun showExitConfirmation() {
        MaterialAlertDialogBuilder(this)
            .setTitle("Exit App")
            .setMessage("Are you sure you want to exit?")
            .setPositiveButton("Exit") { _, _ ->
                finishAffinity()
            }
            .setNegativeButton("Cancel", null)
            .setNeutralButton("Minimize") { _, _ ->
                moveTaskToBack(true)
            }
            .show()
    }


    override fun onResume() {
        super.onResume()
        updateNavigationBadges()
    }

    private fun updateNavigationBadges() {

        updateHabitsBadge()
    }

    private fun updateHabitsBadge() {

    }


    private var backPressedTime: Long = 0
    private val BACK_PRESS_INTERVAL = 2000

    private fun handleDoubleBackPress() {
        if (backPressedTime + BACK_PRESS_INTERVAL > System.currentTimeMillis()) {
            super.onBackPressed()
            return
        } else {
            showMessage("Press back again to exit")
            backPressedTime = System.currentTimeMillis()
        }
    }


    private fun setupBackPressHandler() {

    }
}