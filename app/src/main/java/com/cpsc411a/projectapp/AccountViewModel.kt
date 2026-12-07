package com.cpsc411a.projectapp

import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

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
        val validation = AccountInputValidator.validateRegistration(
            displayName,
            usernameInput,
            emailInput,
            password,
            confirmation
        )
        validation.error?.let { return showMessage(it) }

        runAccountAction {
            val created = repository.createAccount(
                validation.displayName,
                validation.email,
                validation.username,
                password.toCharArray()
            )
            if (created) setSignedIn(validation.email)
            else showMessage("That username or email is already in use.")
        }
    }

    fun login(usernameInput: String, password: String) {
        AccountInputValidator.validateLogin(usernameInput, password)?.let {
            showMessage(it)
            return
        }

        runAccountAction {
            val account = repository.authenticate(
                AccountInputValidator.normalizeLogin(usernameInput),
                password.toCharArray()
            )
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

    private companion object {
        const val KEY_EMAIL = "email"
    }
}
