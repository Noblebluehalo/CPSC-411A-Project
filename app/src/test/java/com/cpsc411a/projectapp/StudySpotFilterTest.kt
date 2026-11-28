package com.cpsc411a.projectapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudySpotFilterTest {
    private fun spot(
        name: String,
        quiet: Boolean = true,
        wifi: Boolean = true,
        outlets: Boolean = true
    ) = SpotWithDistance(
        StudySpot(
            name = name,
            address = "Test address",
            noiseLevel = if (quiet) "Quiet" else "Loud",
            hasWifi = wifi,
            hasElectricity = outlets,
            latitude = 0.0,
            longitude = 0.0
        ),
        distanceMiles = null
    )

    @Test
    fun filtersByQueryAndAmenities() {
        val spots = listOf(
            spot("Quiet Library", wifi = true, outlets = true),
            spot("Loud Cafe", quiet = false, wifi = true, outlets = false)
        )

        val result = filterStudySpots(
            spots,
            StudySpotFilter(query = "library", wifiOnly = true, outletsOnly = true)
        )

        assertEquals(listOf("Quiet Library"), result.map { it.spot.name })
    }

    @Test
    fun quietFilterExcludesLoudSpots() {
        val result = filterStudySpots(
            listOf(spot("Alpha"), spot("Beta", quiet = false)),
            StudySpotFilter(quietOnly = true)
        )

        assertEquals(1, result.size)
        assertTrue(result.single().spot.name == "Alpha")
    }

    @Test
    fun nameSortIsAlphabetical() {
        val result = filterStudySpots(
            listOf(spot("Zulu"), spot("Alpha")),
            StudySpotFilter(nearestFirst = false)
        )

        assertEquals(listOf("Alpha", "Zulu"), result.map { it.spot.name })
    }
}
