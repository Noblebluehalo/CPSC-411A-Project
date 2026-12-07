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

    private val _messageIsError = MutableStateFlow(true)
    val messageIsError: StateFlow<Boolean> = _messageIsError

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

    fun observeAccount(email: String) = repository.observeAccount(email)

    fun updateProfile(email: String, displayName: String, usernameInput: String) {
        val validationError = AccountInputValidator.validateProfile(displayName, usernameInput)
        if (validationError != null) {
            showMessage(validationError)
            return
        }

        runAccountAction {
            val saved = repository.updateProfile(
                email = email,
                displayName = displayName.trim(),
                username = AccountInputValidator.normalizeUsername(usernameInput)
            )
            if (saved) showMessage("Profile saved.", isError = false)
            else showMessage("That username is already in use.")
        }
    }

    fun changePassword(
        email: String,
        currentPassword: String,
        newPassword: String,
        confirmation: String
    ) {
        val validationError = AccountInputValidator.validatePasswordChange(
            currentPassword,
            newPassword,
            confirmation
        )
        if (validationError != null) {
            showMessage(validationError)
            return
        }

        runAccountAction {
            val changed = repository.changePassword(
                email,
                currentPassword.toCharArray(),
                newPassword.toCharArray()
            )
            if (changed) showMessage("Password changed.", isError = false)
            else showMessage("Current password is incorrect.")
        }
    }

    fun deleteAccount(email: String, password: String) {
        AccountInputValidator.validateAccountDeletion(password)?.let {
            showMessage(it)
            return
        }

        runAccountAction {
            if (repository.deleteAccount(email, password.toCharArray())) {
                signOut()
            } else {
                showMessage("Password is incorrect; account was not deleted.")
            }
        }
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

    private fun showMessage(value: String, isError: Boolean = true) {
        _message.value = value
        _messageIsError.value = isError
    }

    private companion object {
        const val KEY_EMAIL = "email"
    }
}
