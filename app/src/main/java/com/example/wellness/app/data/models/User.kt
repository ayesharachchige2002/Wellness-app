package com.example.wellness.app.data.models



data class User(
    val username: String,
    val email: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class LoginRequest(
    val username: String,
    val password: String,
    val rememberMe: Boolean = false
)

data class AuthResponse(
    val success: Boolean,
    val message: String,
    val user: User? = null
)