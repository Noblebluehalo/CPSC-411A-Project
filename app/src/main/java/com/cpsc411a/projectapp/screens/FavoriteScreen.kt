package com.cpsc411a.projectapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.cpsc411a.projectapp.StudySpotViewModel

@Composable
fun FavoriteScreen(
    navController: NavController,
    accountEmail: String,
    viewModel: StudySpotViewModel = viewModel()
) {
    val favorites by remember(accountEmail) {
        viewModel.getFavorites(accountEmail)
    }.collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text("Favorite Study Spots", style = MaterialTheme.typography.headlineMedium)

        if (favorites.isEmpty()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    "No favorites yet",
                    style = MaterialTheme.typography.titleMedium
                )
                Text("Add a study spot from the discovery list.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f).padding(vertical = 12.dp)
            ) {
                items(favorites, key = { it.id ?: it.name }) { spot ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(spot.name, style = MaterialTheme.typography.titleMedium)
                            Text(spot.address, style = MaterialTheme.typography.bodyMedium)
                            Text("Noise: ${spot.noiseLevel}")
                            OutlinedButton(
                                onClick = {
                                    viewModel.setFavorite(accountEmail, spot, false)
                                },
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            ) {
                                Text("Remove from Favorites")
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = { navController.popBackStack() },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Go back")
        }
    }
}
