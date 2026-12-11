package com.cpsc411a.projectapp.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.cpsc411a.projectapp.StudySpotViewModel
import com.cpsc411a.projectapp.buildStudySpotShareText
import com.cpsc411a.projectapp.venueAttributeLabels

@Composable
fun DetailScreen(
    navController: NavController,
    spotId: Int?,
    accountEmail: String,
    viewModel: StudySpotViewModel = viewModel()
) {
    val context = LocalContext.current
    val spotState = spotId?.let { viewModel.getSpot(it).collectAsState(initial = null) }
    val spot = spotState?.value
    val favoriteIds by remember(accountEmail) {
        viewModel.getFavoriteIds(accountEmail)
    }.collectAsState(initial = emptyList<Int>().toSet())
    val noteFlow = remember(accountEmail, spot?.id) {
        spot?.id?.let { viewModel.getPrivateNote(accountEmail, it) }
    }
    val privateNote by (noteFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf(null) })
    val noteMessage by viewModel.privateNoteMessage.collectAsState()
    var noteText by remember(accountEmail, spot?.id) { mutableStateOf("") }
    val ratingFlow = remember(accountEmail, spot?.id) {
        spot?.id?.let { viewModel.getPrivateRating(accountEmail, it) }
    }
    val privateRating by (ratingFlow?.collectAsState(initial = null)
        ?: remember { mutableStateOf(null) })
    val ratingMessage by viewModel.privateRatingMessage.collectAsState()

    LaunchedEffect(accountEmail, spot?.id, privateNote) {
        if (privateNote != null) noteText = privateNote.orEmpty()
    }

    if (spot == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text("Study spot not found", style = MaterialTheme.typography.titleLarge)
            Button(onClick = { navController.popBackStack() }) {
                Text("Go back")
            }
        }
        return
    }

    val selectedSpot = spot!!
    LaunchedEffect(accountEmail, selectedSpot.id) {
        selectedSpot.id?.let { viewModel.recordRecentSpot(accountEmail, it) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            selectedSpot.name,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }
        )
        Text(selectedSpot.category, style = MaterialTheme.typography.titleMedium)
        Text(selectedSpot.address, style = MaterialTheme.typography.bodyLarge)
        OutlinedButton(
            enabled = selectedSpot.address.isNotBlank(),
            onClick = {
                val clipboard = context.getSystemService(ClipboardManager::class.java)
                clipboard?.setPrimaryClip(ClipData.newPlainText("Address", selectedSpot.address))
                if (clipboard != null && Build.VERSION.SDK_INT < 33) {
                    Toast.makeText(context, "Address copied", Toast.LENGTH_SHORT).show()
                }
            }
        ) {
            Text("Copy address")
        }

        Card(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    if (selectedSpot.reviewCount > 0) {
                        "Demo rating: %.1f / 5 (%d sample ratings)".format(
                            selectedSpot.rating,
                            selectedSpot.reviewCount
                        )
                    } else {
                        "No rating yet"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
                if (selectedSpot.weeklyHours.days.isNotEmpty()) {
                    OpeningStatus(selectedSpot.weeklyHours)
                }
                Text(selectedSpot.openingHours)
                Text(selectedSpot.description)
                Text("Noise level: ${selectedSpot.noiseLevel}")
                Text(if (selectedSpot.hasWifi) "Wi-Fi available" else "No Wi-Fi")
                Text(if (selectedSpot.hasElectricity) "Outlets available" else "No outlets")
                val extraAttributes = selectedSpot.venueAttributeLabels()
                if (extraAttributes.isNotEmpty()) {
                    Text(
                        "Sample venue attributes",
                        style = MaterialTheme.typography.titleSmall
                    )
                    extraAttributes.forEach { attribute ->
                        Text(attribute)
                    }
                }
            }
        }

        if (selectedSpot.id != null) {
            Text(
                "Your private rating",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "This rating is private and does not change the sample venue rating.",
                style = MaterialTheme.typography.bodySmall
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                (1..5).forEach { rating ->
                    FilterChip(
                        selected = privateRating == rating,
                        onClick = {
                            viewModel.savePrivateRating(
                                accountEmail,
                                selectedSpot.id,
                                rating
                            )
                        },
                        label = { Text("$rating ★") },
                        modifier = Modifier.semantics {
                            contentDescription = "Set my rating to $rating out of 5 stars"
                        }
                    )
                }
            }
            if (privateRating != null) {
                OutlinedButton(
                    onClick = {
                        viewModel.removePrivateRating(accountEmail, selectedSpot.id)
                    }
                ) {
                    Text("Clear my rating")
                }
            }
            ratingMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            Text(
                "Your private note",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() }
            )
            Text(
                "Only this account on this device can see it.",
                style = MaterialTheme.typography.bodySmall
            )
            OutlinedTextField(
                value = noteText,
                onValueChange = {
                    noteText = it
                    viewModel.clearPrivateNoteMessage()
                },
                label = { Text("Note about this spot") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
            OutlinedButton(
                onClick = {
                    viewModel.savePrivateNote(
                        accountEmail,
                        selectedSpot.id,
                        noteText
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save private note")
            }
            noteMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = {
                    val uri = Uri.parse(
                        "geo:${selectedSpot.latitude},${selectedSpot.longitude}" +
                            "?q=${Uri.encode(selectedSpot.address)}"
                    )
                    context.startActivity(Intent(Intent.ACTION_VIEW, uri))
                },
                modifier = Modifier.weight(1f)
            ) {
                Text("Directions")
            }
            OutlinedButton(
                onClick = {
                    viewModel.setFavorite(
                        accountEmail,
                        selectedSpot,
                        selectedSpot.id !in favoriteIds
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    if (selectedSpot.id in favoriteIds) "Unfavorite" else "Favorite"
                )
            }
        }

        OutlinedButton(
            onClick = {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, selectedSpot.name)
                    putExtra(Intent.EXTRA_TEXT, buildStudySpotShareText(selectedSpot))
                }
                context.startActivity(
                    Intent.createChooser(shareIntent, "Share study spot")
                )
            },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Text("Share spot")
        }

        OutlinedButton(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Text("Go back")
        }
    }
}
