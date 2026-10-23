package com.cpsc411a.projectapp.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.cpsc411a.projectapp.Routes
import com.cpsc411a.projectapp.ui.theme.ProjectappTheme

@Composable
fun HomeScreen(navController: NavController) {
    HomeScreenContent(
        onDiscoverClick = { navController.navigate(Routes.LIST) },
        onFavoritesClick = { navController.navigate(Routes.FAVORITE) }
    )
}

@Composable
fun HomeScreenContent(
    onDiscoverClick: () -> Unit,
    onFavoritesClick: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("StudySpot", style = MaterialTheme.typography.headlineLarge)
        Text("Find a place to study", style = MaterialTheme.typography.bodyLarge)

        Spacer(modifier = Modifier.height(32.dp))

        Button(
            onClick = onDiscoverClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Discover Study Spots")
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onFavoritesClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Favorites")
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomeScreenPreview() {
    ProjectappTheme {
        HomeScreenContent(
            onDiscoverClick = {},
            onFavoritesClick = {}
        )
    }
}
