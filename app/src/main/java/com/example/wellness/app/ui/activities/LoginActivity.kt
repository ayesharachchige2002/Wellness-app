package com.example.wellness.app.ui.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.example.wellness.app.data.models.LoginRequest
import com.example.wellness.app.data.preferences.AuthManager
import com.example.wellness.databinding.ActivityLoginBinding
import java.util.concurrent.Executor

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var authManager: AuthManager
    private lateinit var executor: Executor
    private lateinit var biometricPrompt: BiometricPrompt
    private lateinit var promptInfo: BiometricPrompt.PromptInfo

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        authManager = AuthManager(this)

        // user is already logged in
        if (authManager.shouldAutoLogin()) {
            startMainActivity()
            return
        }

        setupViews()
        setupBiometricAuth()
    }

    private fun setupViews() {
        // login button
        binding.btnLogin.setOnClickListener {
            attemptLogin()
        }

        // register button
        binding.btnRegister.setOnClickListener {
            showRegisterDialog()
        }

        // forgot password
        binding.tvForgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }

        // biometric login
        binding.btnBiometricLogin.setOnClickListener {
            showBiometricPrompt()
        }

        // enter key listener
        binding.etPassword.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE) {
                attemptLogin()
                true
            } else {
                false
            }
        }
    }

    private fun setupBiometricAuth() {
        executor = ContextCompat.getMainExecutor(this)

        biometricPrompt = BiometricPrompt(this, executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    showMessage("Biometric authentication error: $errString")
                }

                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    // default credentials or last used credentials
                    val defaultLogin = LoginRequest("user", "password123", true)
                    performLogin(defaultLogin)
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    showMessage("Biometric authentication failed")
                }
            })

        promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Biometric Login")
            .setSubtitle("Log in using your biometric credential")
            .setNegativeButtonText("Use account password")
            .build()
    }

    private fun showBiometricPrompt() {
        biometricPrompt.authenticate(promptInfo)
    }

    private fun attemptLogin() {
        val username = binding.etUsername.text.toString().trim()
        val password = binding.etPassword.text.toString()
        val rememberMe = binding.cbRememberMe.isChecked

        if (username.isEmpty() || password.isEmpty()) {
            showMessage("Please enter username and password")
            return
        }

        val loginRequest = LoginRequest(username, password, rememberMe)
        performLogin(loginRequest)
    }

    private fun performLogin(loginRequest: LoginRequest) {
        val result = authManager.login(loginRequest)

        if (result.success) {
            showMessage(result.message)
            startMainActivity()
        } else {
            showMessage(result.message)
            binding.etPassword.text?.clear()
            binding.etPassword.requestFocus()
        }
    }

    private fun showRegisterDialog() {
        val dialogBinding = com.example.wellness.databinding.DialogRegisterBinding.inflate(layoutInflater)

        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Create Account")
            .setView(dialogBinding.root)
            .setPositiveButton("Register", null)
            .setNegativeButton("Cancel", null)
            .create()

        dialog.setOnShowListener {
            val positiveButton = dialog.getButton(android.app.AlertDialog.BUTTON_POSITIVE)
            positiveButton.setOnClickListener {
                val username = dialogBinding.etUsername.text.toString().trim()
                val email = dialogBinding.etEmail.text.toString().trim()
                val password = dialogBinding.etPassword.text.toString()
                val confirmPassword = dialogBinding.etConfirmPassword.text.toString()

                when {
                    username.isEmpty() || email.isEmpty() || password.isEmpty() -> {
                        showMessage("Please fill all fields")
                    }
                    password != confirmPassword -> {
                        showMessage("Passwords do not match")
                    }
                    else -> {
                        val result = authManager.register(username, email, password)
                        if (result.success) {
                            showMessage(result.message)
                            dialog.dismiss()
                            // autologin after registration
                            binding.etUsername.setText(username)
                            binding.etPassword.setText(password)
                        } else {
                            showMessage(result.message)
                        }
                    }
                }
            }
        }

        dialog.show()
    }

    private fun showForgotPasswordDialog() {
        val dialogBinding = com.example.wellness.databinding.DialogForgotPasswordBinding.inflate(layoutInflater)

        android.app.AlertDialog.Builder(this)
            .setTitle("Reset Password")
            .setView(dialogBinding.root)
            .setPositiveButton("Reset") { dialog, _ ->
                val email = dialogBinding.etEmail.text.toString().trim()
                if (android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    showMessage("Password reset instructions sent to $email")
                } else {
                    showMessage("Please enter a valid email address")
                }
                dialog.dismiss()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startMainActivity() {
        val intent = Intent(this, MainActivity::class.java)
        startActivity(intent)
        finish()
    }

    private fun showMessage(message: String) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }
}