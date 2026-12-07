package com.cpsc411a.projectapp.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.cpsc411a.projectapp.StudySpotViewModel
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
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(selectedSpot.name, style = MaterialTheme.typography.headlineMedium)
        Text(selectedSpot.category, style = MaterialTheme.typography.titleMedium)
        Text(selectedSpot.address, style = MaterialTheme.typography.bodyLarge)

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
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
        ) {
            Text("Go back")
        }
    }
}
