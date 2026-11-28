package com.cpsc411a.projectapp

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteException
import android.util.Patterns
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

class AccountViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = LocalAccountRepository(
        AppDatabase.getInstance(app).localAccountDao()
    )
    private val preferences = app.getSharedPreferences("local_auth", Context.MODE_PRIVATE)
    private val _currentEmail = MutableStateFlow(
        preferences.getString(KEY_EMAIL, null)
    )
    val currentEmail: StateFlow<String?> = _currentEmail

    private val _isWorking = MutableStateFlow(false)
    val isWorking: StateFlow<Boolean> = _isWorking

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun register(
        displayName: String,
        usernameInput: String,
        emailInput: String,
        password: String,
        confirmation: String
    ) {
        val name = displayName.trim()
        val username = normalizeInput(usernameInput)
        val email = normalizeInput(emailInput)
        when {
            name.isEmpty() -> return showMessage("Enter your name.")
            !USERNAME_PATTERN.matches(username) ->
                return showMessage("Username must be 3-30 letters, numbers, dots, dashes, or underscores.")
            !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                return showMessage("Enter a valid email address.")
            password.length < MIN_PASSWORD_LENGTH ->
                return showMessage("Use a password with at least 8 characters.")
            password != confirmation -> return showMessage("Passwords do not match.")
        }

        runAccountAction {
            val created = repository.createAccount(
                name,
                email,
                username,
                password.toCharArray()
            )
            if (created) setSignedIn(email)
            else showMessage("That username or email is already in use.")
        }
    }

    fun login(usernameInput: String, password: String) {
        val username = normalizeInput(usernameInput)
        if (username.isBlank() || password.isEmpty()) {
            showMessage("Enter your username and password.")
            return
        }

        runAccountAction {
            val account = repository.authenticate(username, password.toCharArray())
            if (account == null) showMessage("Username or password is incorrect.")
            else setSignedIn(account.email)
        }
    }

    fun signOut() {
        preferences.edit().remove(KEY_EMAIL).apply()
        _currentEmail.value = null
        _message.value = null
    }

    fun clearMessage() {
        _message.value = null
    }

    private fun runAccountAction(action: suspend () -> Unit) {
        if (_isWorking.value) return
        viewModelScope.launch {
            _isWorking.value = true
            _message.value = null
            try {
                withContext(Dispatchers.IO) { action() }
            } catch (error: SQLiteException) {
                showMessage("Couldn't access the local account database. Please try again.")
            } catch (error: IllegalStateException) {
                showMessage("Couldn't securely verify your password. Please try again.")
            } catch (error: CancellationException) {
                throw error
            } finally {
                _isWorking.value = false
            }
        }
    }

    private fun setSignedIn(email: String) {
        preferences.edit().putString(KEY_EMAIL, email).apply()
        _currentEmail.value = email
    }

    private fun showMessage(value: String) {
        _message.value = value
    }

    private fun normalizeInput(value: String) = value.trim().lowercase(Locale.ROOT)

    private companion object {
        const val KEY_EMAIL = "email"
        const val MIN_PASSWORD_LENGTH = 8
        val USERNAME_PATTERN = Regex("[a-z0-9._-]{3,30}")
    }
}
