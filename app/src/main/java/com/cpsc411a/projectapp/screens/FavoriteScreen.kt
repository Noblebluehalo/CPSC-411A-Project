package com.cpsc411a.projectapp.screens


import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.cpsc411a.projectapp.SpotWithDistance
import com.cpsc411a.projectapp.StudySpotViewModel


@Composable
fun FavoriteScreen(navController: NavController, viewModel: StudySpotViewModel = viewModel()) {

    val favorites by viewModel.favorites.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text("Favorites", style = MaterialTheme.typography.headlineMedium)
        if (favorites.isEmpty()) {
            Text(
                "No favorites yet. Save some to use later.",
                modifier = Modifier.padding(top = 16.dp)
            )
        }

        LazyColumn(Modifier.weight(1f).padding(vertical = 12.dp)) {
            items(favorites, key = { it.id ?: it.name }) { spot ->
                SpotCard(
                    item = SpotWithDistance(spot, null),
                    onToggleFavorite = { viewModel.toggleFavorite(spot) }
                )
            }
        }
        Button(onClick = { navController.popBackStack() }) {
            Text(
                ("Go back")
            )
        }
    }
}