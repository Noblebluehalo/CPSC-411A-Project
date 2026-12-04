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
                    hasElectricity = true, latitude = 33.8812480, longitude = -117.8852610,
                    category = "University library",
                    description = "Campus library with individual study areas, group tables, and printer access.",
                    openingHours = "Sample hours: Mon-Thu 7 AM-11 PM; Fri 7 AM-5 PM; Sat-Sun 10 AM-6 PM",
                    rating = 4.4,
                    reviewCount = 126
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
                    longitude = -117.92413104232911,
                    category = "Cafe",
                    description = "Late-night cafe with indoor seating suited to evening study sessions.",
                    openingHours = "Sample hours: Daily 7 AM-11 PM",
                    rating = 4.3,
                    reviewCount = 84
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
                    longitude = -117.92552151349365,
                    category = "Coffee shop",
                    description = "Downtown coffee shop with a relaxed atmosphere and workspace seating.",
                    openingHours = "Sample hours: Daily 7 AM-7 PM",
                    rating = 4.5,
                    reviewCount = 57
                )
            )
        }
        val extraSpots = listOf(
            StudySpot(
                name = "Titan Student Union", address = "800 N State College Blvd, Fullerton",
                noiseLevel = "Loud", hasWifi = true, hasElectricity = true,
                latitude = 33.8793, longitude = -117.8878,
                category = "Student center",
                description = "Campus hub with food, lounges, and shared student seating.",
                openingHours = "Sample hours: Mon-Fri 7 AM-10 PM; Sat-Sun 9 AM-8 PM",
                rating = 4.1,
                reviewCount = 92
            ),
            StudySpot(
                name = "Mihaylo Hall Study Lounge", address = "800 N State College Blvd, Fullerton",
                noiseLevel = "Moderate", hasWifi = true, hasElectricity = true,
                latitude = 33.8789, longitude = -117.8833,
                category = "Campus study lounge",
                description = "Indoor campus study area with tables and nearby classrooms.",
                openingHours = "Sample hours: Mon-Fri 8 AM-9 PM; weekends vary",
                rating = 4.0,
                reviewCount = 38
            ),
            StudySpot(
                name = "Fullerton Arboretum", address = "1900 Associated Rd, Fullerton",
                noiseLevel = "Quiet", hasWifi = false, hasElectricity = false,
                latitude = 33.8921, longitude = -117.8856,
                category = "Outdoor garden",
                description = "Outdoor botanical garden with peaceful paths and open-air seating.",
                openingHours = "Sample hours: Daily 8 AM-4 PM",
                rating = 4.6,
                reviewCount = 73
            ),
            StudySpot(
                name = "Fullerton Public Library", address = "353 W Commonwealth Ave, Fullerton",
                noiseLevel = "Quiet", hasWifi = true, hasElectricity = true,
                latitude = 33.8700, longitude = -117.9296,
                category = "Public library",
                description = "Public library with quiet reading rooms, public computers, and study tables.",
                openingHours = "Sample hours: Mon-Thu 10 AM-8 PM; Fri-Sat 10 AM-5 PM; Sun closed",
                rating = 4.2,
                reviewCount = 114
            ),
            StudySpot(
                name = "Hillcrest Park", address = "1155 N Harbor Blvd, Fullerton",
                noiseLevel = "Moderate", hasWifi = false, hasElectricity = false,
                latitude = 33.8850, longitude = -117.9236,
                category = "Public park",
                description = "Open green space with benches and outdoor seating areas.",
                openingHours = "Sample hours: Daily 6 AM-10 PM",
                rating = 4.3,
                reviewCount = 61
            ),
            StudySpot(
                name = "Downtown Fullerton Cafe", address = "Downtown Fullerton",
                noiseLevel = "Moderate", hasWifi = true, hasElectricity = true,
                latitude = 33.8737, longitude = -117.9243,
                category = "Cafe",
                description = "Example downtown cafe entry; check the venue for current details.",
                openingHours = "Sample hours: Daily 8 AM-8 PM",
                rating = 3.9,
                reviewCount = 24
            ),
            StudySpot(
                name = "Anaheim Central Library", address = "500 W Broadway, Anaheim",
                noiseLevel = "Quiet", hasWifi = true, hasElectricity = true,
                latitude = 33.8353, longitude = -117.9190,
                category = "Public library",
                description = "Public library with reading spaces, study tables, and computer access.",
                openingHours = "Sample hours: Mon-Thu 10 AM-8 PM; Fri-Sat 10 AM-5 PM; Sun closed",
                rating = 4.4,
                reviewCount = 105
            ),
            StudySpot(
                name = "Brea Mall Food Court", address = "1065 Brea Mall, Brea",
                noiseLevel = "Loud", hasWifi = true, hasElectricity = false,
                latitude = 33.9178, longitude = -117.8864,
                category = "Food court",
                description = "Indoor food court with multiple dining options and shared tables.",
                openingHours = "Sample hours: Daily 10 AM-9 PM",
                rating = 3.8,
                reviewCount = 47
            )
        )
        extraSpots.forEach { repository.insert(it) }
    }
}
