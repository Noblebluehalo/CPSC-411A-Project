package com.cpsc411a.projectapp.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.cpsc411a.projectapp.SpotWithDistance
import com.cpsc411a.projectapp.LocationStatus
import com.cpsc411a.projectapp.StudySpotViewModel
import com.cpsc411a.projectapp.Routes
import com.cpsc411a.projectapp.StudySpotFilter
import com.cpsc411a.projectapp.StudySpotSort
import com.cpsc411a.projectapp.filterStudySpots
import com.cpsc411a.projectapp.venueAttributeLabels

@Composable
fun ListScreen(
    navController: NavController,
    accountEmail: String,
    viewModel: StudySpotViewModel = viewModel()
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val spots by viewModel.spots.collectAsState()
    val locationStatus by viewModel.locationStatus.collectAsState()
    val favoriteIds by remember(accountEmail) {
        viewModel.getFavoriteIds(accountEmail)
    }.collectAsState(initial = emptyList<Int>().toSet())
    var query by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var wifiOnly by remember { mutableStateOf(false) }
    var outletsOnly by remember { mutableStateOf(false) }
    var quietOnly by remember { mutableStateOf(false) }
    var limitDistance by remember { mutableStateOf(false) }
    var maxDistanceMiles by remember { mutableStateOf(5f) }
    var ratingOnly by remember { mutableStateOf(false) }
    var sortBy by remember { mutableStateOf(StudySpotSort.NEAREST) }

    val filterSpots = filterStudySpots(
        spots,
        StudySpotFilter(
            query = query,
            category = selectedCategory,
            wifiOnly = wifiOnly,
            outletsOnly = outletsOnly,
            quietOnly = quietOnly,
            maxDistanceMiles = if (limitDistance) maxDistanceMiles.toDouble() else null,
            minimumRating = if (ratingOnly) 4.0 else null,
            sortBy = sortBy
        )
    )

    val permissions = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        if (results.values.any { it }) {
            viewModel.refreshLocation()
        } else {
            viewModel.markLocationDenied()
        }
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

    androidx.compose.runtime.DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                viewModel.refreshLocation()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        Text(
            "Study Spots Near You",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() }
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search spots") },
            singleLine = true,
            trailingIcon = {
                if (query.isNotEmpty()) {
                    OutlinedButton(onClick = { query = "" }) {
                        Text("Clear")
                    }
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
        )

        val categories = spots.map { it.spot.category }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        if (categories.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = { selectedCategory = null },
                    label = { Text("All types") }
                )
                categories.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory =
                                if (selectedCategory == category) null else category
                        },
                        label = { Text(category) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = wifiOnly,
                onClick = { wifiOnly = !wifiOnly },
                label = { Text("Wi-Fi") }
            )
            FilterChip(
                selected = outletsOnly,
                onClick = { outletsOnly = !outletsOnly },
                label = { Text("Outlets") }
            )
            FilterChip(
                selected = quietOnly,
                onClick = { quietOnly = !quietOnly },
                label = { Text("Quiet") }
            )
            FilterChip(
                selected = sortBy == StudySpotSort.NEAREST,
                onClick = { sortBy = StudySpotSort.NEAREST },
                label = { Text("Nearest") }
            )
            FilterChip(
                selected = sortBy == StudySpotSort.RATING,
                onClick = { sortBy = StudySpotSort.RATING },
                label = { Text("Top rated") }
            )
            FilterChip(
                selected = sortBy == StudySpotSort.NAME,
                onClick = { sortBy = StudySpotSort.NAME },
                label = { Text("Name") }
            )
            FilterChip(
                selected = ratingOnly,
                onClick = { ratingOnly = !ratingOnly },
                label = { Text("4+ stars") }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilterChip(
                selected = limitDistance,
                enabled = locationStatus == LocationStatus.AVAILABLE,
                onClick = { limitDistance = !limitDistance },
                label = { Text(if (limitDistance) "Within ${maxDistanceMiles.toInt()} mi" else "Limit distance") }
            )
            if (locationStatus != LocationStatus.AVAILABLE) {
                Text("Needs location", style = MaterialTheme.typography.labelSmall)
            }
        }
        if (limitDistance && locationStatus == LocationStatus.AVAILABLE) {
            Text(
                "Within ${maxDistanceMiles.toInt()} miles",
                style = MaterialTheme.typography.labelLarge
            )
            Slider(
                value = maxDistanceMiles,
                onValueChange = { maxDistanceMiles = it },
                valueRange = 1f..25f,
                steps = 23,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            "${filterSpots.size} study spot${if (filterSpots.size == 1) "" else "s"}",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 8.dp)
        )

        when (locationStatus) {
            LocationStatus.DENIED -> {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        "Location permission denied. Enable it for distance sorting.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                permissions.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        ) {
                            Text("Retry permission")
                        }
                        OutlinedButton(
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.parse("package:${context.packageName}")
                                    )
                                )
                            }
                        ) {
                            Text("Open settings")
                        }
                    }
                }
            }
            LocationStatus.UNAVAILABLE -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Text(
                        "Location unavailable. Results are sorted alphabetically.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(onClick = viewModel::refreshLocation) {
                        Text("Retry")
                    }
                }
            }
            LocationStatus.REQUESTING -> {}
            LocationStatus.AVAILABLE -> {}
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 12.dp)
        ) {
            item {
                OutlinedButton(
                    enabled = filterSpots.any { it.spot.id != null },
                    onClick = {
                        val spotId = filterSpots.mapNotNull { it.spot.id }.randomOrNull()
                        if (spotId != null) navController.navigate("${Routes.DETAIL}/$spotId")
                    }
                ) {
                    Text("Surprise me")
                }
            }
            if (filterSpots.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp),
                        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally
                    ) {
                        Text("No matching study spots", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(onClick = {
                            query = ""
                            selectedCategory = null
                            wifiOnly = false
                            outletsOnly = false
                            quietOnly = false
                            limitDistance = false
                            ratingOnly = false
                            sortBy = StudySpotSort.NEAREST
                        }) {
                            Text("Clear filters")
                        }
                    }
                }
            } else {
                items(filterSpots, key = { it.spot.id ?: it.spot.name }) { item ->
                    SpotCard(
                        item = item,
                    isFavorite = item.spot.id in favoriteIds,
                        onFavoriteClick = { isFavorite ->
                        viewModel.setFavorite(accountEmail, item.spot, isFavorite)
                        },
                        onClick = {
                            item.spot.id?.let { id ->
                                navController.navigate("${Routes.DETAIL}/$id")
                            }
                        }
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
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
private fun SpotCard(
    item: SpotWithDistance,
    isFavorite: Boolean,
    onFavoriteClick: (Boolean) -> Unit,
    onClick: () -> Unit
) {
    val spot = item.spot
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(spot.name, style = MaterialTheme.typography.titleMedium)
            Text(spot.category, style = MaterialTheme.typography.labelLarge)
            Text(spot.address, style = MaterialTheme.typography.bodyMedium)
            Text(
                if (spot.reviewCount > 0) {
                    "★ %.1f · %d sample ratings".format(spot.rating, spot.reviewCount)
                } else {
                    "No rating yet"
                },
                style = MaterialTheme.typography.labelLarge
            )
            if (spot.weeklyHours.days.isNotEmpty()) {
                OpeningStatus(spot.weeklyHours)
            }
            Text(spot.openingHours, style = MaterialTheme.typography.bodySmall)
            Text(spot.description, style = MaterialTheme.typography.bodyMedium)
            Text("Noise: ${spot.noiseLevel}")
            Text(
                listOfNotNull(
                    if (spot.hasWifi) "Wi-Fi" else null,
                    if (spot.hasElectricity) "Outlets" else null
                ).joinToString(" - ").ifEmpty { "No Wi-Fi or outlets" }
            )
            val extraAttributes = spot.venueAttributeLabels()
            if (extraAttributes.isNotEmpty()) {
                Text(
                    "Sample attributes: ${extraAttributes.joinToString(" · ")}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            item.distanceMiles?.let {
                Text("%.1f mi away".format(it), style = MaterialTheme.typography.labelLarge)
            }
            OutlinedButton(
                onClick = { onFavoriteClick(!isFavorite) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Text(if (isFavorite) "Remove from Favorites" else "Add to Favorites")
            }
        }
    }
}
