package com.example.wellness.app.data.preferences

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.wellness.app.data.models.AuthResponse
import com.example.wellness.app.data.models.LoginRequest
import com.example.wellness.app.data.models.User

class AuthManager(private val context: Context) {

    companion object {
        private const val PREFS_NAME = "secure_auth_prefs"
        private const val KEY_USERNAME = "username"
        private const val KEY_EMAIL = "email"
        private const val KEY_IS_LOGGED_IN = "is_logged_in"
        private const val KEY_REMEMBER_ME = "remember_me"
        private const val KEY_LAST_LOGIN = "last_login"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_LOGIN_ATTEMPTS = "login_attempts"
        private const val KEY_LAST_LOGIN_ATTEMPT = "last_login_attempt"
        private const val MAX_LOGIN_ATTEMPTS = 5
        private const val LOCKOUT_DURATION = 15 * 60 * 1000
    }

    private val sharedPrefs by lazy {
        try {
            val masterKey = MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            EncryptedSharedPreferences.create(
                context,
                PREFS_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {

            android.util.Log.e("AuthManager", "EncryptedSharedPreferences failed, using regular", e)
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }
    }


    private val users = mutableMapOf(
        "user" to "password123",
        "admin" to "admin123",
        "test" to "test123"
    )

    private val userDetails = mutableMapOf(
        "user" to User("user", "user@wellness.com"),
        "admin" to User("admin", "admin@wellness.com"),
        "test" to User("test", "test@wellness.com")
    )

    fun login(loginRequest: LoginRequest): AuthResponse {
        return try {
            // account is locked
            if (isAccountLocked()) {
                return AuthResponse(false, "Account temporarily locked. Try again later.")
            }

            val storedPassword = users[loginRequest.username]

            when {
                loginRequest.username.isBlank() || loginRequest.password.isBlank() -> {
                    AuthResponse(false, "Please enter username and password")
                }
                storedPassword == null -> {
                    recordFailedLoginAttempt()
                    AuthResponse(false, "User not found")
                }
                storedPassword != loginRequest.password -> {
                    recordFailedLoginAttempt()
                    AuthResponse(false, "Invalid password")
                }
                else -> {
                    // login successful
                    resetLoginAttempts()
                    val user = userDetails[loginRequest.username]
                    saveLoginState(loginRequest.username, user?.email ?: "", loginRequest.rememberMe)
                    AuthResponse(true, "Login successful", user)
                }
            }
        } catch (e: Exception) {
            AuthResponse(false, "Login failed: ${e.message}")
        }
    }

    fun register(username: String, email: String, password: String): AuthResponse {
        return try {
            when {
                username.isBlank() || password.isBlank() || email.isBlank() -> {
                    AuthResponse(false, "Please fill all fields")
                }
                users.containsKey(username) -> {
                    AuthResponse(false, "Username already exists")
                }
                password.length < 6 -> {
                    AuthResponse(false, "Password must be at least 6 characters")
                }
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    AuthResponse(false, "Please enter a valid email")
                }
                else -> {
                    // register successful
                    users[username] = password
                    val user = User(username, email, System.currentTimeMillis())
                    userDetails[username] = user
                    AuthResponse(true, "Registration successful", user)
                }
            }
        } catch (e: Exception) {
            AuthResponse(false, "Registration failed: ${e.message}")
        }
    }

    fun logout() {
        try {

            val rememberMe = sharedPrefs.getBoolean(KEY_REMEMBER_ME, false)

            val editor = sharedPrefs.edit()

            // clear these keys
            editor.remove(KEY_USERNAME)
            editor.remove(KEY_EMAIL)
            editor.remove(KEY_IS_LOGGED_IN)
            editor.remove(KEY_REMEMBER_ME)


            if (!rememberMe) {
                editor.remove(KEY_USER_ID)
                editor.remove(KEY_LAST_LOGIN)
            }


            editor.remove(KEY_LOGIN_ATTEMPTS)
            editor.remove(KEY_LAST_LOGIN_ATTEMPT)

            editor.apply()

            android.util.Log.d("AuthManager", "User logged out successfully")
        } catch (e: Exception) {
            android.util.Log.e("AuthManager", "Error during logout", e)
        }
    }


    fun logoutCompletely() {
        try {
            with(sharedPrefs.edit()) {
                clear()
                apply()
            }
            android.util.Log.d("AuthManager", "Complete logout - all data cleared")
        } catch (e: Exception) {
            android.util.Log.e("AuthManager", "Error during complete logout", e)
        }
    }

    fun isLoggedIn(): Boolean {
        return sharedPrefs.getBoolean(KEY_IS_LOGGED_IN, false)
    }

    fun getCurrentUser(): User? {
        return if (isLoggedIn()) {
            val username = sharedPrefs.getString(KEY_USERNAME, null)
            val email = sharedPrefs.getString(KEY_EMAIL, null)
            if (username != null && email != null) {
                User(username, email, sharedPrefs.getLong(KEY_LAST_LOGIN, System.currentTimeMillis()))
            } else {
                null
            }
        } else {
            null
        }
    }

    fun shouldAutoLogin(): Boolean {
        return sharedPrefs.getBoolean(KEY_REMEMBER_ME, false) && isLoggedIn()
    }

    fun changePassword(username: String, oldPassword: String, newPassword: String): AuthResponse {
        return try {
            val storedPassword = users[username]
            when {
                storedPassword == null -> AuthResponse(false, "User not found")
                storedPassword != oldPassword -> AuthResponse(false, "Current password is incorrect")
                newPassword.length < 6 -> AuthResponse(false, "New password must be at least 6 characters")
                else -> {
                    users[username] = newPassword
                    AuthResponse(true, "Password changed successfully")
                }
            }
        } catch (e: Exception) {
            AuthResponse(false, "Password change failed: ${e.message}")
        }
    }

    fun getLoginStats(): Map<String, Any> {
        return mapOf(
            "lastLogin" to sharedPrefs.getLong(KEY_LAST_LOGIN, 0),
            "loginAttempts" to sharedPrefs.getInt(KEY_LOGIN_ATTEMPTS, 0),
            "isLocked" to isAccountLocked(),
            "rememberMe" to sharedPrefs.getBoolean(KEY_REMEMBER_ME, false)
        )
    }

    private fun saveLoginState(username: String, email: String, rememberMe: Boolean) {
        with(sharedPrefs.edit()) {
            putString(KEY_USERNAME, username)
            putString(KEY_EMAIL, email)
            putBoolean(KEY_IS_LOGGED_IN, true)
            putBoolean(KEY_REMEMBER_ME, rememberMe)
            putLong(KEY_LAST_LOGIN, System.currentTimeMillis())
            putString(KEY_USER_ID, generateUserId(username))
            apply()
        }
    }

    private fun generateUserId(username: String): String {
        return Base64.encodeToString("${username}_${System.currentTimeMillis()}".toByteArray(), Base64.NO_WRAP)
    }

    private fun recordFailedLoginAttempt() {
        val currentAttempts = sharedPrefs.getInt(KEY_LOGIN_ATTEMPTS, 0) + 1
        with(sharedPrefs.edit()) {
            putInt(KEY_LOGIN_ATTEMPTS, currentAttempts)
            putLong(KEY_LAST_LOGIN_ATTEMPT, System.currentTimeMillis())
            apply()
        }
    }

    private fun resetLoginAttempts() {
        with(sharedPrefs.edit()) {
            remove(KEY_LOGIN_ATTEMPTS)
            remove(KEY_LAST_LOGIN_ATTEMPT)
            apply()
        }
    }

    private fun isAccountLocked(): Boolean {
        val lastAttempt = sharedPrefs.getLong(KEY_LAST_LOGIN_ATTEMPT, 0)
        val attempts = sharedPrefs.getInt(KEY_LOGIN_ATTEMPTS, 0)

        if (attempts >= MAX_LOGIN_ATTEMPTS) {
            val timeSinceLastAttempt = System.currentTimeMillis() - lastAttempt
            if (timeSinceLastAttempt < LOCKOUT_DURATION) {
                return true
            } else {

                resetLoginAttempts()
            }
        }
        return false
    }

    fun getRemainingLockoutTime(): Long {
        if (!isAccountLocked()) return 0

        val lastAttempt = sharedPrefs.getLong(KEY_LAST_LOGIN_ATTEMPT, 0)
        val elapsed = System.currentTimeMillis() - lastAttempt
        return maxOf(0, LOCKOUT_DURATION - elapsed) / 1000
    }


    fun isUsernameAvailable(username: String): Boolean {
        return !users.containsKey(username)
    }


    fun isValidEmail(email: String): Boolean {
        return android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()
    }

    fun clearAllUserData() {
        try {
            users.clear()
            userDetails.clear()
            logoutCompletely()
        } catch (e: Exception) {
            android.util.Log.e("AuthManager", "Error clearing user data", e)
        }
    }
}