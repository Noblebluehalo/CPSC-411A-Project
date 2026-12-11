package com.cpsc411a.projectapp.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.lifecycle.viewmodel.compose.viewModel
import com.cpsc411a.projectapp.StudySpot
import com.cpsc411a.projectapp.StudySpotViewModel
import com.cpsc411a.projectapp.Routes
import com.cpsc411a.projectapp.R
import com.cpsc411a.projectapp.ui.theme.ProjectappTheme

@Composable
fun HomeScreen(
    navController: NavController,
    email: String,
    onSignOut: () -> Unit,
    onProfileClick: () -> Unit,
    onRecentSpotClick: (Int) -> Unit,
    viewModel: StudySpotViewModel = viewModel()
) {
    val recentSpots by remember(email) {
        viewModel.getRecentSpots(email)
    }.collectAsState(initial = emptyList())
    val recentViewMessage by viewModel.recentViewMessage.collectAsState()

    HomeScreenContent(
        onDiscoverClick = { navController.navigate(Routes.LIST) },
        onFavoritesClick = { navController.navigate(Routes.FAVORITE) },
        onManageSpotsClick = { navController.navigate(Routes.MANAGE_SPOTS) },
        email = email,
        onSignOut = onSignOut,
        onProfileClick = onProfileClick,
        recentSpots = recentSpots,
        onRecentSpotClick = onRecentSpotClick,
        recentViewMessage = recentViewMessage
    )
}

@Composable
fun HomeScreenContent(
    onDiscoverClick: () -> Unit,
    onFavoritesClick: () -> Unit,
    email: String = "",
    onSignOut: () -> Unit = {},
    onManageSpotsClick: () -> Unit = {},
    onProfileClick: () -> Unit = {},
    recentSpots: List<StudySpot> = emptyList(),
    onRecentSpotClick: (Int) -> Unit = {},
    recentViewMessage: String? = null
) {
    val darkTheme = isSystemInDarkTheme()
    val recentCardColor = if (darkTheme) Color(0xFF203A37) else Color(0xFFE2F1ED)
    val recentTextColor = if (darkTheme) Color(0xFFE2F1ED) else Color(0xFF173B35)

    Column(
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            "StudySpot",
            style = MaterialTheme.typography.headlineLarge,
            modifier = Modifier.semantics { heading() }
        )
        Text("Find a place to study", style = MaterialTheme.typography.bodyLarge)
        if (email.isNotEmpty()) {
            Text("Signed in as $email", style = MaterialTheme.typography.bodyMedium)
        }

        Spacer(modifier = Modifier.height(16.dp))
        Image(
            painter = painterResource(R.drawable.study_desk_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(3f)
                .clip(MaterialTheme.shapes.medium)
        )
        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onDiscoverClick,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF17645B),
                contentColor = Color.White
            )
        ) {
            Text("Discover Study Spots")
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onFavoritesClick) {
            Text("Favorites")
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(
            "Recently Viewed",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.fillMaxWidth().semantics { heading() }
        )

        if (recentViewMessage != null) {
            Text(recentViewMessage, style = MaterialTheme.typography.bodySmall)
        }

        if (recentSpots.isEmpty()) {
            Text(
                "Open a study spot and it’ll appear here.",
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        } else {
            recentSpots.forEach { spot ->
                Card(
                    onClick = {
                        spot.id?.let(onRecentSpotClick)
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = recentCardColor,
                        contentColor = recentTextColor
                    )
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(spot.name, style = MaterialTheme.typography.titleMedium)
                        Text(spot.address, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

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

        Spacer(modifier = Modifier.height(8.dp))
        TextButton(onClick = onSignOut) {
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
