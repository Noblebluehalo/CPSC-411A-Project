package com.cpsc411a.projectapp

import java.util.Locale

data class RegistrationValidation(
    val displayName: String,
    val username: String,
    val email: String,
    val error: String? = null
)

object AccountInputValidator {
    private const val MIN_PASSWORD_LENGTH = 8
    private val usernamePattern = Regex("[a-z0-9._-]{3,30}")
    private val emailPattern = Regex(
        "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@" +
            "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$"
    )

    fun validateRegistration(
        displayNameInput: String,
        usernameInput: String,
        emailInput: String,
        password: String,
        confirmation: String
    ): RegistrationValidation {
        val displayName = displayNameInput.trim()
        val username = normalize(usernameInput)
        val email = normalize(emailInput)
        val error = when {
            displayName.isEmpty() -> "Enter your name."
            !usernamePattern.matches(username) ->
                "Username must be 3-30 letters, numbers, dots, dashes, or underscores."
            !emailPattern.matches(email) -> "Enter a valid email address."
            password.length < MIN_PASSWORD_LENGTH ->
                "Use a password with at least 8 characters."
            password != confirmation -> "Passwords do not match."
            else -> null
        }
        return RegistrationValidation(displayName, username, email, error)
    }

    fun validateLogin(usernameInput: String, password: String): String? =
        if (normalize(usernameInput).isBlank() || password.isEmpty()) {
            "Enter your username and password."
        } else {
            null
        }

    fun validateProfile(displayNameInput: String, usernameInput: String): String? {
        val displayName = displayNameInput.trim()
        val username = normalize(usernameInput)
        return when {
            displayName.isEmpty() -> "Enter your name."
            !usernamePattern.matches(username) ->
                "Username must be 3-30 letters, numbers, dots, dashes, or underscores."
            else -> null
        }
    }

    fun validatePasswordChange(
        currentPassword: String,
        newPassword: String,
        confirmation: String
    ): String? = when {
        currentPassword.isEmpty() -> "Enter your current password."
        newPassword.length < MIN_PASSWORD_LENGTH ->
            "Use a new password with at least 8 characters."
        newPassword != confirmation -> "New passwords do not match."
        newPassword == currentPassword -> "Choose a new password different from your current one."
        else -> null
    }

    fun validateAccountDeletion(password: String): String? =
        if (password.isEmpty()) "Enter your password to delete your account." else null

    fun normalizeUsername(usernameInput: String): String = normalize(usernameInput)

    fun normalizeLogin(usernameInput: String): String = normalize(usernameInput)

    private fun normalize(value: String) = value.trim().lowercase(Locale.ROOT)
}
