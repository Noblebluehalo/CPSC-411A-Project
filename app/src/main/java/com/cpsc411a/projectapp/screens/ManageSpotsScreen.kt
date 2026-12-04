package com.cpsc411a.projectapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.cpsc411a.projectapp.StudySpot
import com.cpsc411a.projectapp.StudySpotViewModel

@Composable
fun ManageSpotsScreen(
    navController: NavController,
    viewModel: StudySpotViewModel = viewModel()
) {
    val spots by viewModel.spots.collectAsState()
    val message by viewModel.managementMessage.collectAsState()
    var showEditor by remember { mutableStateOf(false) }
    var editingSpot by remember { mutableStateOf<StudySpot?>(null) }
    var deletingSpot by remember { mutableStateOf<StudySpot?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Manage study spots", style = MaterialTheme.typography.headlineMedium)
        Text(
            "Changes are saved on this device.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp)
        )

        message?.let {
            Text(
                it,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Button(
            onClick = {
                viewModel.clearManagementMessage()
                editingSpot = null
                showEditor = true
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Text("Add a study spot")
        }

        if (spots.isEmpty()) {
            Text(
                "No study spots yet. Add one to get started.",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 24.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = spots.map { it.spot }.sortedBy { it.name },
                    key = { it.id ?: it.name }
                ) { spot ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(spot.name, style = MaterialTheme.typography.titleMedium)
                            Text(spot.category, style = MaterialTheme.typography.labelLarge)
                            Text(spot.address, style = MaterialTheme.typography.bodyMedium)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        viewModel.clearManagementMessage()
                                        editingSpot = spot
                                        showEditor = true
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Edit")
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.clearManagementMessage()
                                        deletingSpot = spot
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }

        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Go back")
        }
    }

    if (showEditor) {
        SpotEditorDialog(
            initialSpot = editingSpot,
            onDismiss = { showEditor = false },
            onSave = { spot ->
                viewModel.saveSpot(spot)
                showEditor = false
            }
        )
    }

    deletingSpot?.let { spot ->
        AlertDialog(
            onDismissRequest = { deletingSpot = null },
            title = { Text("Delete ${spot.name}?") },
            text = { Text("This study spot will be removed from this device.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteSpot(spot)
                        deletingSpot = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingSpot = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SpotEditorDialog(
    initialSpot: StudySpot?,
    onDismiss: () -> Unit,
    onSave: (StudySpot) -> Unit
) {
    var name by remember(initialSpot) { mutableStateOf(initialSpot?.name.orEmpty()) }
    var category by remember(initialSpot) { mutableStateOf(initialSpot?.category.orEmpty()) }
    var address by remember(initialSpot) { mutableStateOf(initialSpot?.address.orEmpty()) }
    var description by remember(initialSpot) {
        mutableStateOf(initialSpot?.description ?: "No additional details provided.")
    }
    var openingHours by remember(initialSpot) {
        mutableStateOf(initialSpot?.openingHours ?: "Hours not verified.")
    }
    var noiseLevel by remember(initialSpot) { mutableStateOf(initialSpot?.noiseLevel ?: "Quiet") }
    var hasWifi by remember(initialSpot) { mutableStateOf(initialSpot?.hasWifi ?: false) }
    var hasElectricity by remember(initialSpot) {
        mutableStateOf(initialSpot?.hasElectricity ?: false)
    }
    var latitude by remember(initialSpot) {
        mutableStateOf(initialSpot?.latitude?.toString().orEmpty())
    }
    var longitude by remember(initialSpot) {
        mutableStateOf(initialSpot?.longitude?.toString().orEmpty())
    }
    var noiseMenuExpanded by remember { mutableStateOf(false) }
    var validationMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialSpot == null) "Add study spot" else "Edit study spot") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address *") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = openingHours,
                    onValueChange = { openingHours = it },
                    label = { Text("Opening hours") },
                    modifier = Modifier.fillMaxWidth()
                )

                Box {
                    OutlinedButton(onClick = { noiseMenuExpanded = true }) {
                        Text("Noise level: $noiseLevel")
                    }
                    DropdownMenu(
                        expanded = noiseMenuExpanded,
                        onDismissRequest = { noiseMenuExpanded = false }
                    ) {
                        listOf("Quiet", "Moderate", "Loud").forEach { level ->
                            DropdownMenuItem(
                                text = { Text(level) },
                                onClick = {
                                    noiseLevel = level
                                    noiseMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = hasWifi, onCheckedChange = { hasWifi = it })
                    Text("Wi-Fi available")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = hasElectricity,
                        onCheckedChange = { hasElectricity = it }
                    )
                    Text("Outlets available")
                }
                OutlinedTextField(
                    value = latitude,
                    onValueChange = { latitude = it },
                    label = { Text("Latitude *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = longitude,
                    onValueChange = { longitude = it },
                    label = { Text("Longitude *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                validationMessage?.let {
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val parsedLatitude = latitude.trim().toDoubleOrNull()
                    val parsedLongitude = longitude.trim().toDoubleOrNull()
                    validationMessage = when {
                        name.isBlank() -> "Enter a name."
                        category.isBlank() -> "Enter a category."
                        address.isBlank() -> "Enter an address."
                        parsedLatitude == null || !parsedLatitude.isFinite() ||
                            parsedLatitude !in -90.0..90.0 ->
                            "Enter a latitude between -90 and 90."
                        parsedLongitude == null || !parsedLongitude.isFinite() ||
                            parsedLongitude !in -180.0..180.0 ->
                            "Enter a longitude between -180 and 180."
                        else -> null
                    }

                    if (
                        validationMessage == null &&
                        parsedLatitude != null &&
                        parsedLongitude != null
                    ) {
                        val spot = (initialSpot ?: StudySpot(
                            name = name.trim(),
                            address = address.trim(),
                            noiseLevel = noiseLevel,
                            hasWifi = hasWifi,
                            hasElectricity = hasElectricity,
                            latitude = parsedLatitude,
                            longitude = parsedLongitude
                        )).copy(
                            name = name.trim(),
                            category = category.trim(),
                            address = address.trim(),
                            description = description.trim().ifEmpty {
                                "No additional details provided."
                            },
                            openingHours = openingHours.trim().ifEmpty {
                                "Hours not verified."
                            },
                            noiseLevel = noiseLevel,
                            hasWifi = hasWifi,
                            hasElectricity = hasElectricity,
                            latitude = parsedLatitude,
                            longitude = parsedLongitude
                        )
                        onSave(spot)
                    }
                }
            ) {
                Text(if (initialSpot == null) "Add spot" else "Save changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
