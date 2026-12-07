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
fun HomeScreen(
    navController: NavController,
    email: String,
    onSignOut: () -> Unit,
    onProfileClick: () -> Unit
) {
    HomeScreenContent(
        onDiscoverClick = { navController.navigate(Routes.LIST) },
        onFavoritesClick = { navController.navigate(Routes.FAVORITE) },
        onManageSpotsClick = { navController.navigate(Routes.MANAGE_SPOTS) },
        email = email,
        onSignOut = onSignOut,
        onProfileClick = onProfileClick
    )
}

@Composable
fun HomeScreenContent(
    onDiscoverClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    email: String = "",
    onSignOut: () -> Unit = {},
    onManageSpotsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {}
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
        if (email.isNotEmpty()) {
            Text("Signed in as $email", style = MaterialTheme.typography.bodyMedium)
        }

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

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onManageSpotsClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Manage spots")
        }

        Spacer(modifier = Modifier.height(12.dp))
        OutlinedButton(
            onClick = onProfileClick,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Profile")
        }

        Spacer(modifier = Modifier.height(20.dp))
        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sign out")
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
