package com.cpsc411a.projectapp

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SpotWithDistance(
    val spot: StudySpot,
    val distanceMiles: Double? // null until we have a location
)

enum class LocationStatus {
    REQUESTING,
    AVAILABLE,
    UNAVAILABLE,
    DENIED
}

class StudySpotViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = StudySpotRepository(AppDatabase.getInstance(app).studySpotDao())
    private val fusedClient = LocationServices.getFusedLocationProviderClient(app)
    private val userLocation = MutableStateFlow<Location?>(null)
    private val _locationStatus = MutableStateFlow(LocationStatus.REQUESTING)
    val locationStatus: StateFlow<LocationStatus> = _locationStatus

    val spots: StateFlow<List<SpotWithDistance>> =
        combine(repository.getAll(), userLocation) { list, loc ->
            if (loc == null) {
                list.sortedBy { it.name }.map { SpotWithDistance(it, null) }
            } else {
                list.map { SpotWithDistance(it, milesBetween(loc, it)) }
                    .sortedBy { it.distanceMiles }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val favorites: StateFlow<List<StudySpot>> =
        repository.getFavorites().stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            emptyList()
        )

    init {
        viewModelScope.launch {
            if (repository.count() == 0) seedSampleData()
        }
    }

    // Call after location permission is granted
    /*@SuppressLint("MissingPermission")
    fun refreshLocation() {
        fusedClient
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location -> userLocation.value = location }
    }*/
    @SuppressLint("MissingPermission")
    fun refreshLocation() {
        _locationStatus.value = LocationStatus.REQUESTING
        fusedClient
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                android.util.Log.d("Study", "lat=${location?.latitude}, lng=${location?.longitude}")
                if (location != null) {
                    userLocation.value = location
                    _locationStatus.value = LocationStatus.AVAILABLE
                } else {
                    fusedClient.lastLocation.addOnSuccessListener { last ->
                        android.util.Log.d("Study", "last = ${last?.latitude}, ${last?.longitude}")
                        userLocation.value = last
                        _locationStatus.value =
                            if (last != null) LocationStatus.AVAILABLE
                            else LocationStatus.UNAVAILABLE
                    }
                }
            }
            .addOnFailureListener {
                _locationStatus.value = LocationStatus.UNAVAILABLE
            }
    }

    fun markLocationDenied() {
        _locationStatus.value = LocationStatus.DENIED
    }

    fun setFavorite(spot: StudySpot, isFavorite: Boolean) {
        val id = spot.id ?: return
        viewModelScope.launch {
            repository.setFavorite(id, isFavorite)
        }
    }

    fun getSpot(id: Int) = repository.getById(id)

    private fun milesBetween(from: Location, to: StudySpot): Double {
        val distance = FloatArray(1)
        Location.distanceBetween(
            from.latitude, from.longitude,
            to.latitude, to.longitude, distance
        )

        return distance[0] / 1609.34
    }

    private suspend fun seedSampleData() {
        repository.run {
            insert(
                StudySpot(
                    name = "Pollak Library", address = "800 State College Blvd, Fullerton",
                    noiseLevel = "Quiet",
                    hasWifi = true,
                    hasElectricity = true, latitude = 33.8812480, longitude = -117.8852610
                )
            )
            insert(
                StudySpot(
                    name = "The Night Owl",
                    address = "200 N Harbor Blvd, Fullerton",
                    noiseLevel = "Quiet",
                    hasWifi = true,
                    hasElectricity = true,
                    latitude = 33.871705454800775,
                    longitude = -117.92413104232911
                )
            )
            insert(
                StudySpot(
                    name = "Play Coffee",
                    address = "128 W Commonwealth Ave, Fullerton",
                    noiseLevel = "Quiet",
                    hasWifi = true,
                    hasElectricity = true,
                    latitude = 33.870352192955956,
                    longitude = -117.92552151349365
                )
            )
        }
        val extraSpots = listOf(
            StudySpot(
                name = "Titan Student Union", address = "800 N State College Blvd, Fullerton",
                noiseLevel = "Loud", hasWifi = true, hasElectricity = true,
                latitude = 33.8793, longitude = -117.8878
            ),
            StudySpot(
                name = "Mihaylo Hall Study Lounge", address = "800 N State College Blvd, Fullerton",
                noiseLevel = "Moderate", hasWifi = true, hasElectricity = true,
                latitude = 33.8789, longitude = -117.8833
            ),
            StudySpot(
                name = "Fullerton Arboretum", address = "1900 Associated Rd, Fullerton",
                noiseLevel = "Quiet", hasWifi = false, hasElectricity = false,
                latitude = 33.8921, longitude = -117.8856
            ),
            StudySpot(
                name = "Fullerton Public Library", address = "353 W Commonwealth Ave, Fullerton",
                noiseLevel = "Quiet", hasWifi = true, hasElectricity = true,
                latitude = 33.8700, longitude = -117.9296
            ),
            StudySpot(
                name = "Hillcrest Park", address = "1155 N Harbor Blvd, Fullerton",
                noiseLevel = "Moderate", hasWifi = false, hasElectricity = false,
                latitude = 33.8850, longitude = -117.9236
            ),
            StudySpot(
                name = "Downtown Fullerton Cafe", address = "Downtown Fullerton",
                noiseLevel = "Moderate", hasWifi = true, hasElectricity = true,
                latitude = 33.8737, longitude = -117.9243
            ),
            StudySpot(
                name = "Anaheim Central Library", address = "500 W Broadway, Anaheim",
                noiseLevel = "Quiet", hasWifi = true, hasElectricity = true,
                latitude = 33.8353, longitude = -117.9190
            ),
            StudySpot(
                name = "Brea Mall Food Court", address = "1065 Brea Mall, Brea",
                noiseLevel = "Loud", hasWifi = true, hasElectricity = false,
                latitude = 33.9178, longitude = -117.8864
            )
        )
        extraSpots.forEach { repository.insert(it) }
    }
}
