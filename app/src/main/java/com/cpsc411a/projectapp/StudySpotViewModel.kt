package com.cpsc411a.projectapp

import android.annotation.SuppressLint
import android.app.Application
import android.content.Context
import android.database.sqlite.SQLiteException
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import java.time.DayOfWeek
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
    private val dataPreferences =
        app.getSharedPreferences("study_spot_data", Context.MODE_PRIVATE)
    private val userLocation = MutableStateFlow<Location?>(null)
    private val _locationStatus = MutableStateFlow(LocationStatus.REQUESTING)
    val locationStatus: StateFlow<LocationStatus> = _locationStatus
    private val _managementMessage = MutableStateFlow<String?>(null)
    val managementMessage: StateFlow<String?> = _managementMessage
    private val _privateNoteMessage = MutableStateFlow<String?>(null)
    val privateNoteMessage: StateFlow<String?> = _privateNoteMessage
    private val _privateRatingMessage = MutableStateFlow<String?>(null)
    val privateRatingMessage: StateFlow<String?> = _privateRatingMessage
    private val _recentViewMessage = MutableStateFlow<String?>(null)
    val recentViewMessage: StateFlow<String?> = _recentViewMessage

    val spots: StateFlow<List<SpotWithDistance>> =
        combine(repository.getAll(), userLocation) { list, loc ->
            if (loc == null) {
                list.sortedBy { it.name }.map { SpotWithDistance(it, null) }
            } else {
                list.map { SpotWithDistance(it, milesBetween(loc, it)) }
                    .sortedBy { it.distanceMiles }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            if (!dataPreferences.getBoolean(KEY_SAMPLE_DATA_SEEDED, false)) {
                if (repository.count() == 0) seedSampleData()
                dataPreferences.edit().putBoolean(KEY_SAMPLE_DATA_SEEDED, true).apply()
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun refreshLocation() {
        _locationStatus.value = LocationStatus.REQUESTING
        fusedClient
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null) {
                    updateLocation(location)
                } else {
                    refreshLastLocation()
                }
            }
            .addOnFailureListener {
                refreshLastLocation()
            }
    }

    @SuppressLint("MissingPermission")
    private fun refreshLastLocation() {
        fusedClient.lastLocation
            .addOnSuccessListener(::updateLocation)
            .addOnFailureListener { updateLocation(null) }
    }

    private fun updateLocation(location: Location?) {
        userLocation.value = location
        _locationStatus.value =
            if (location != null) LocationStatus.AVAILABLE
            else LocationStatus.UNAVAILABLE
    }

    fun markLocationDenied() {
        _locationStatus.value = LocationStatus.DENIED
    }

    fun setFavorite(accountEmail: String, spot: StudySpot, isFavorite: Boolean) {
        val id = spot.id ?: return
        viewModelScope.launch {
            repository.setFavorite(accountEmail, id, isFavorite)
        }
    }

    fun getFavorites(accountEmail: String) = repository.getFavorites(accountEmail)

    fun getFavoriteIds(accountEmail: String) = repository.getFavoriteIds(accountEmail)

    fun getPrivateNote(accountEmail: String, spotId: Int) =
        repository.getPrivateNote(accountEmail, spotId)

    fun savePrivateNote(accountEmail: String, spotId: Int, note: String) {
        viewModelScope.launch {
            _privateNoteMessage.value = null
            try {
                repository.savePrivateNote(accountEmail, spotId, note)
                _privateNoteMessage.value = "Private note saved."
            } catch (error: SQLiteException) {
                _privateNoteMessage.value = "Couldn't save the private note."
            }
        }
    }

    fun clearPrivateNoteMessage() {
        _privateNoteMessage.value = null
    }

    fun getPrivateRating(accountEmail: String, spotId: Int) =
        repository.getPrivateRating(accountEmail, spotId)

    fun getRecentSpots(accountEmail: String) = repository.getRecentSpots(accountEmail)

    fun recordRecentSpot(accountEmail: String, spotId: Int) {
        viewModelScope.launch {
            try {
                repository.recordRecentSpot(accountEmail, spotId, System.currentTimeMillis())
                _recentViewMessage.value = null
            } catch (error: SQLiteException) {
                _recentViewMessage.value = "Couldn't update recently viewed study spots."
            }
        }
    }

    fun savePrivateRating(accountEmail: String, spotId: Int, rating: Int) {
        updatePrivateRating(accountEmail, spotId) {
            repository.savePrivateRating(accountEmail, spotId, rating)
            _privateRatingMessage.value = "Private rating saved."
        }
    }

    fun removePrivateRating(accountEmail: String, spotId: Int) {
        updatePrivateRating(accountEmail, spotId) {
            repository.removePrivateRating(accountEmail, spotId)
            _privateRatingMessage.value = "Private rating removed."
        }
    }

    private fun updatePrivateRating(accountEmail: String, spotId: Int, action: suspend () -> Unit) {
        viewModelScope.launch {
            _privateRatingMessage.value = null
            try {
                action()
            } catch (error: SQLiteException) {
                _privateRatingMessage.value = "Couldn't update the private rating."
            }
        }
    }

    fun saveSpot(spot: StudySpot) {
        runSpotAction("Study spot saved.", "Couldn't save the study spot.") {
            repository.insert(spot)
        }
    }

    fun deleteSpot(spot: StudySpot) {
        runSpotAction("Study spot deleted.", "Couldn't delete the study spot.") {
            repository.delete(spot)
        }
    }

    fun clearManagementMessage() {
        _managementMessage.value = null
    }

    fun getSpot(id: Int) = repository.getById(id)

    private fun runSpotAction(
        successMessage: String,
        failureMessage: String,
        action: suspend () -> Unit
    ) {
        viewModelScope.launch {
            _managementMessage.value = null
            try {
                action()
                _managementMessage.value = successMessage
            } catch (error: SQLiteException) {
                _managementMessage.value = failureMessage
            }
        }
    }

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
                    reviewCount = 126,
                    weeklyHours = OpeningSchedule(
                        mapOf(
                            java.time.DayOfWeek.MONDAY to listOf(OpeningInterval(420, 1380)),
                            java.time.DayOfWeek.TUESDAY to listOf(OpeningInterval(420, 1380)),
                            java.time.DayOfWeek.WEDNESDAY to listOf(OpeningInterval(420, 1380)),
                            java.time.DayOfWeek.THURSDAY to listOf(OpeningInterval(420, 1380)),
                            java.time.DayOfWeek.FRIDAY to listOf(OpeningInterval(420, 1020)),
                            java.time.DayOfWeek.SATURDAY to listOf(OpeningInterval(600, 1080)),
                            java.time.DayOfWeek.SUNDAY to listOf(OpeningInterval(600, 1080))
                        )
                    ),
                    hasIndoorSeating = true,
                    hasOutdoorSeating = false,
                    isWheelchairAccessible = true,
                    hasRestrooms = true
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
                    reviewCount = 84,
                    weeklyHours = OpeningSchedule.daily(420, 1380),
                    hasIndoorSeating = true,
                    hasOutdoorSeating = false,
                    isWheelchairAccessible = true,
                    hasRestrooms = true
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
                    reviewCount = 57,
                    weeklyHours = OpeningSchedule.daily(420, 1140),
                    hasIndoorSeating = true,
                    hasOutdoorSeating = false,
                    isWheelchairAccessible = true,
                    hasRestrooms = true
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
                reviewCount = 92,
                weeklyHours = OpeningSchedule(
                    DayOfWeek.values().associateWith {
                        listOf(
                            if (it.value <= DayOfWeek.FRIDAY.value) {
                                OpeningInterval(420, 1320)
                            } else {
                                OpeningInterval(540, 1200)
                            }
                        )
                    }
                ),
                hasIndoorSeating = true,
                hasOutdoorSeating = true,
                isWheelchairAccessible = true,
                hasRestrooms = true
            ),
            StudySpot(
                name = "Mihaylo Hall Study Lounge", address = "800 N State College Blvd, Fullerton",
                noiseLevel = "Moderate", hasWifi = true, hasElectricity = true,
                latitude = 33.8789, longitude = -117.8833,
                category = "Campus study lounge",
                description = "Indoor campus study area with tables and nearby classrooms.",
                openingHours = "Sample hours: Mon-Fri 8 AM-9 PM; weekends vary",
                rating = 4.0,
                reviewCount = 38,
                weeklyHours = OpeningSchedule.weekdays(480, 1260),
                hasIndoorSeating = true,
                hasOutdoorSeating = false,
                isWheelchairAccessible = true,
                hasRestrooms = true
            ),
            StudySpot(
                name = "Fullerton Arboretum", address = "1900 Associated Rd, Fullerton",
                noiseLevel = "Quiet", hasWifi = false, hasElectricity = false,
                latitude = 33.8921, longitude = -117.8856,
                category = "Outdoor garden",
                description = "Outdoor botanical garden with peaceful paths and open-air seating.",
                openingHours = "Sample hours: Daily 8 AM-4 PM",
                rating = 4.6,
                reviewCount = 73,
                weeklyHours = OpeningSchedule.daily(480, 960),
                hasIndoorSeating = false,
                hasOutdoorSeating = true,
                isWheelchairAccessible = true,
                hasRestrooms = false
            ),
            StudySpot(
                name = "Fullerton Public Library", address = "353 W Commonwealth Ave, Fullerton",
                noiseLevel = "Quiet", hasWifi = true, hasElectricity = true,
                latitude = 33.8700, longitude = -117.9296,
                category = "Public library",
                description = "Public library with quiet reading rooms, public computers, and study tables.",
                openingHours = "Sample hours: Mon-Thu 10 AM-8 PM; Fri-Sat 10 AM-5 PM; Sun closed",
                rating = 4.2,
                reviewCount = 114,
                weeklyHours = OpeningSchedule(
                    mapOf(
                        DayOfWeek.MONDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.TUESDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.WEDNESDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.THURSDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.FRIDAY to listOf(OpeningInterval(600, 1020)),
                        DayOfWeek.SATURDAY to listOf(OpeningInterval(600, 1020))
                    )
                ),
                hasIndoorSeating = true,
                hasOutdoorSeating = false,
                isWheelchairAccessible = true,
                hasRestrooms = true
            ),
            StudySpot(
                name = "Hillcrest Park", address = "1155 N Harbor Blvd, Fullerton",
                noiseLevel = "Moderate", hasWifi = false, hasElectricity = false,
                latitude = 33.8850, longitude = -117.9236,
                category = "Public park",
                description = "Open green space with benches and outdoor seating areas.",
                openingHours = "Sample hours: Daily 6 AM-10 PM",
                rating = 4.3,
                reviewCount = 61,
                weeklyHours = OpeningSchedule.daily(360, 1320),
                hasIndoorSeating = false,
                hasOutdoorSeating = true,
                isWheelchairAccessible = true,
                hasRestrooms = true
            ),
            StudySpot(
                name = "Downtown Fullerton Cafe", address = "Downtown Fullerton",
                noiseLevel = "Moderate", hasWifi = true, hasElectricity = true,
                latitude = 33.8737, longitude = -117.9243,
                category = "Cafe",
                description = "Example downtown cafe entry; check the venue for current details.",
                openingHours = "Sample hours: Daily 8 AM-8 PM",
                rating = 3.9,
                reviewCount = 24,
                weeklyHours = OpeningSchedule.daily(480, 1200),
                hasIndoorSeating = true,
                hasOutdoorSeating = false,
                isWheelchairAccessible = true,
                hasRestrooms = true
            ),
            StudySpot(
                name = "Anaheim Central Library", address = "500 W Broadway, Anaheim",
                noiseLevel = "Quiet", hasWifi = true, hasElectricity = true,
                latitude = 33.8353, longitude = -117.9190,
                category = "Public library",
                description = "Public library with reading spaces, study tables, and computer access.",
                openingHours = "Sample hours: Mon-Thu 10 AM-8 PM; Fri-Sat 10 AM-5 PM; Sun closed",
                rating = 4.4,
                reviewCount = 105,
                weeklyHours = OpeningSchedule(
                    mapOf(
                        DayOfWeek.MONDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.TUESDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.WEDNESDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.THURSDAY to listOf(OpeningInterval(600, 1200)),
                        DayOfWeek.FRIDAY to listOf(OpeningInterval(600, 1020)),
                        DayOfWeek.SATURDAY to listOf(OpeningInterval(600, 1020))
                    )
                ),
                hasIndoorSeating = true,
                hasOutdoorSeating = false,
                isWheelchairAccessible = true,
                hasRestrooms = true
            ),
            StudySpot(
                name = "Brea Mall Food Court", address = "1065 Brea Mall, Brea",
                noiseLevel = "Loud", hasWifi = true, hasElectricity = false,
                latitude = 33.9178, longitude = -117.8864,
                category = "Food court",
                description = "Indoor food court with multiple dining options and shared tables.",
                openingHours = "Sample hours: Daily 10 AM-9 PM",
                rating = 3.8,
                reviewCount = 47,
                weeklyHours = OpeningSchedule.daily(600, 1260),
                hasIndoorSeating = true,
                hasOutdoorSeating = false,
                isWheelchairAccessible = true,
                hasRestrooms = true
            )
        )
        extraSpots.forEach { repository.insert(it) }
    }

    private companion object {
        const val KEY_SAMPLE_DATA_SEEDED = "sample_data_seeded"
    }
}
