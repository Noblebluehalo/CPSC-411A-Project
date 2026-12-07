package com.cpsc411a.projectapp.screens

import android.database.sqlite.SQLiteException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cpsc411a.projectapp.AppDatabase
import com.cpsc411a.projectapp.AccountViewModel
import com.cpsc411a.projectapp.LocalDataTransfer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONException
import java.io.IOException

@Composable
fun ProfileScreen(
    accountEmail: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountViewModel = viewModel()
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val account by remember(accountEmail) {
        viewModel.observeAccount(accountEmail)
    }.collectAsState(initial = null)
    val message by viewModel.message.collectAsState()
    val messageIsError by viewModel.messageIsError.collectAsState()
    val isWorking by viewModel.isWorking.collectAsState()
    var displayName by remember(account) { mutableStateOf(account?.displayName.orEmpty()) }
    var username by remember(account) { mutableStateOf(account?.username.orEmpty()) }
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var deletePassword by remember { mutableStateOf("") }
    var isTransferring by remember { mutableStateOf(false) }
    var transferMessage by remember { mutableStateOf<String?>(null) }

    val exportBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isTransferring = true
                transferMessage = null
                try {
                    val json = withContext(Dispatchers.IO) {
                        LocalDataTransfer(AppDatabase.getInstance(context)).export(accountEmail)
                    }
                    withContext(Dispatchers.IO) {
                        LocalDataTransfer.writeBackup(context, uri, json)
                    }
                    transferMessage = "Local data backup exported."
                } catch (error: IOException) {
                    transferMessage = "Couldn't write the backup: ${error.message}"
                } catch (error: SQLiteException) {
                    transferMessage = "Couldn't read local data: ${error.message}"
                } catch (error: IllegalArgumentException) {
                    transferMessage = error.message ?: "The backup couldn't be created."
                } catch (error: CancellationException) {
                    throw error
                } finally {
                    isTransferring = false
                }
            }
        }
    }
    val importBackup = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                isTransferring = true
                transferMessage = null
                try {
                    val imported = withContext(Dispatchers.IO) {
                        val transfer = LocalDataTransfer(AppDatabase.getInstance(context))
                        val json = LocalDataTransfer.readBackup(context, uri)
                        transfer.import(accountEmail, json)
                    }
                    transferMessage = "Imported data for $imported study spots."
                } catch (error: IOException) {
                    transferMessage = "Couldn't read the selected backup: ${error.message}"
                } catch (error: JSONException) {
                    transferMessage = "The selected file isn't a valid StudySpot backup."
                } catch (error: SQLiteException) {
                    transferMessage = "Couldn't save the imported data: ${error.message}"
                } catch (error: IllegalArgumentException) {
                    transferMessage = error.message ?: "The selected backup is invalid."
                } catch (error: CancellationException) {
                    throw error
                } finally {
                    isTransferring = false
                }
            }
        }
    }

    LaunchedEffect(message) {
        if (message == "Password changed.") {
            currentPassword = ""
            newPassword = ""
            confirmation = ""
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Your profile",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (account == null) {
            Text("Account information is unavailable.")
        } else {
            OutlinedTextField(
                value = displayName,
                onValueChange = {
                    displayName = it
                    viewModel.clearMessage()
                },
                label = { Text("Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = username,
                onValueChange = {
                    username = it
                    viewModel.clearMessage()
                },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text("Email: $accountEmail", style = MaterialTheme.typography.bodyMedium)

            message?.let {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    it,
                    color = if (messageIsError) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = {
                    viewModel.updateProfile(accountEmail, displayName, username)
                },
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isWorking) CircularProgressIndicator()
                else Text("Save profile")
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text(
                "Local data backup",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "Export or merge this account's favorites, notes, ratings, recent spots, " +
                    "and study spot listings. Passwords and account credentials are never included.",
                style = MaterialTheme.typography.bodyMedium
            )
            transferMessage?.let {
                Text(
                    it,
                    color = if (it.startsWith("Local data backup exported") ||
                        it.startsWith("Imported data")
                    ) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
                    modifier = Modifier.padding(top = 8.dp)
                )
            }
            OutlinedButton(
                onClick = {
                    transferMessage = null
                    exportBackup.launch("studyspot-backup.json")
                },
                enabled = !isTransferring,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text(if (isTransferring) "Working..." else "Export local data")
            }
            OutlinedButton(
                onClick = {
                    transferMessage = null
                    importBackup.launch(arrayOf("application/json", "text/*"))
                },
                enabled = !isTransferring,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Import local data")
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text(
                "Change password",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() }
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = currentPassword,
                onValueChange = {
                    currentPassword = it
                    viewModel.clearMessage()
                },
                label = { Text("Current password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = newPassword,
                onValueChange = {
                    newPassword = it
                    viewModel.clearMessage()
                },
                label = { Text("New password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = confirmation,
                onValueChange = {
                    confirmation = it
                    viewModel.clearMessage()
                },
                label = { Text("Confirm new password") },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    viewModel.changePassword(
                        accountEmail,
                        currentPassword,
                        newPassword,
                        confirmation
                    )
                },
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
            ) {
                if (isWorking) CircularProgressIndicator()
                else Text("Change password")
            }

            Spacer(modifier = Modifier.height(28.dp))
            Text("Delete account", style = MaterialTheme.typography.titleLarge)
            Text(
                "This removes your local account and its private favorites. " +
                    "Study spot listings remain on this device.",
                style = MaterialTheme.typography.bodyMedium
            )
            OutlinedButton(
                onClick = {
                    viewModel.clearMessage()
                    deletePassword = ""
                    showDeleteDialog = true
                },
                enabled = !isWorking,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            ) {
                Text("Delete account")
            }
        }

        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            Text("Go back")
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = {
                showDeleteDialog = false
                deletePassword = ""
            },
            title = { Text("Delete your account?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "This cannot be undone. Confirm your password to remove " +
                            "your account and private favorites."
                    )
                    OutlinedTextField(
                        value = deletePassword,
                        onValueChange = {
                            deletePassword = it
                            viewModel.clearMessage()
                        },
                        label = { Text("Current password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (messageIsError && message != null) {
                        Text(message.orEmpty(), color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteAccount(accountEmail, deletePassword) },
                    enabled = !isWorking
                ) {
                    Text(if (isWorking) "Deleting..." else "Delete permanently")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        deletePassword = ""
                        viewModel.clearMessage()
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
