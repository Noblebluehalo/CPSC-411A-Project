package com.cpsc411a.projectapp

import android.annotation.SuppressLint
import android.app.Application
import android.location.Location
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigationevent.NavigationEventDispatcher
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

class StudySpotViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.getInstance(app).studySpotDao()
    private val fusedClient = LocationServices.getFusedLocationProviderClient(app)
    private val userLocation = MutableStateFlow<Location?>(null)

    val spots: StateFlow<List<SpotWithDistance>> =
        combine(dao.getAll(), userLocation) { list, loc ->
            if(loc == null) {
                list.sortedBy { it.name }.map { SpotWithDistance(it, null) }
            } else {
                list.map { SpotWithDistance(it, milesBetween(loc, it)) }
                    .sortedBy { it.distanceMiles }
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            if (dao.count() == 0) seedSampleData()
        }
    }

    // Call after location permission is granted
    @SuppressLint("MissingPermission")
    fun refreshLocation() {
        fusedClient
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location -> userLocation.value = location }
    }

    private fun milesBetween(from: Location, to: StudySpot): Double {
        val distance = FloatArray(1)
        Location.distanceBetween(
            from.latitude, from.longitude,
            to.latitude, to.longitude, distance
        )

        return distance[0]/ 1609.34
    }

    private suspend fun seedSampleData() {
        dao.insert(StudySpot(name = "Pollak Library", address = "800 State College Blvd, Fullerton"
            , noiseLevel = "Quiet", hasWifi = true, hasElectricity = true
            , latitude = 33.8812480 , longitude = -117.8852610))
        dao.insert(StudySpot(name = "The Night Owl", address = "200 N Harbor Blvd, Fullerton"
            , noiseLevel = "Quiet", hasWifi = true, hasElectricity = true
            , latitude = 33.871705454800775 , longitude = -117.92413104232911))
        dao.insert(StudySpot(name = "Play Coffee", address = "128 W Commonwealth Ave, Fullerton"
            , noiseLevel = "Quiet", hasWifi = true, hasElectricity = true
            , latitude = 33.870352192955956, longitude = -117.92552151349365))
    }
}
