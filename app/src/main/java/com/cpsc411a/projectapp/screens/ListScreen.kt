package com.cpsc411a.projectapp.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.cpsc411a.projectapp.SpotWithDistance
import com.cpsc411a.projectapp.StudySpotViewModel

@Composable
fun ListScreen(
    navController: NavController, viewModel: StudySpotViewModel = viewModel()
) {
    val context = LocalContext.current
    val spots by viewModel.spots.collectAsState()

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) viewModel.refreshLocation()
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            viewModel.refreshLocation()
        } else {
            permissions.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text("Study Spots Near You", style = MaterialTheme.typography.headlineMedium)

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            items(spots, key = { it.spot.id ?: it.spot.name }) { item ->
                SpotCard(item)
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            Button(onClick = { navController.popBackStack() }) {
                Text("Go back")
            }
            Button(onClick = { navController.navigate("favorite") }) {
                Text("Favorites")
            }
        }
    }
}

// Card Display information to user
@Composable
private fun SpotCard(item: SpotWithDistance) {
    val spot = item.spot
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(spot.name, style = MaterialTheme.typography.titleMedium)
            Text(spot.address, style = MaterialTheme.typography.bodyMedium)
            Text("Noise: ${spot.noiseLevel}")
            Text(
                listOfNotNull(
                    if (spot.hasWifi) "Wi-Fi" else null,
                    if (spot.hasElectricity) "Outlets" else null
                ).joinToString(" - ").ifEmpty { "No Wi-Fi or outlets" }
            )
            item.distanceMiles?.let {
                Text("%.1f mi away".format(it), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}