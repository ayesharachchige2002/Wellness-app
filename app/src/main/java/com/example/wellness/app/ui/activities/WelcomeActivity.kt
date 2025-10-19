package com.example.wellness.app.ui.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatActivity
import com.example.wellness.R
//import com.wellness.app.R
import com.example.wellness.app.data.preferences.SharedPrefManager

class WelcomeActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_welcome)

        val sharedPrefManager = SharedPrefManager(this)
        val settings = sharedPrefManager.getAppSettings()

        Handler(Looper.getMainLooper()).postDelayed({
            if (settings.firstLaunch) {
                //  update settings
                sharedPrefManager.saveAppSettings(settings.copy(firstLaunch = false))
            }

            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }, 2000)
    }
}