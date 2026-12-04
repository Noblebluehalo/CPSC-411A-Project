package com.cpsc411a.projectapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudySpotFilterTest {
    private fun spot(
        name: String,
        quiet: Boolean = true,
        wifi: Boolean = true,
        outlets: Boolean = true,
        rating: Double = 0.0,
        distanceMiles: Double? = null,
        category: String = "Study spot"
    ) = SpotWithDistance(
        StudySpot(
            name = name,
            address = "Test address",
            noiseLevel = if (quiet) "Quiet" else "Loud",
            hasWifi = wifi,
            hasElectricity = outlets,
            latitude = 0.0,
            longitude = 0.0,
            rating = rating,
            category = category
        ),
        distanceMiles = distanceMiles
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
    fun distanceLimitExcludesSpotsWithoutLocationOrOutsideRadius() {
        val result = filterStudySpots(
            listOf(
                spot("Nearby", distanceMiles = 2.0),
                spot("Far", distanceMiles = 8.0),
                spot("No location")
            ),
            StudySpotFilter(maxDistanceMiles = 5.0)
        )

        assertEquals(listOf("Nearby"), result.map { it.spot.name })
    }

    @Test
    fun ratingFilterAndSortUseRatingValues() {
        val result = filterStudySpots(
            listOf(
                spot("Alpha", rating = 4.1),
                spot("Beta", rating = 4.8),
                spot("Unrated", rating = 0.0)
            ),
            StudySpotFilter(minimumRating = 4.0, sortBy = StudySpotSort.RATING)
        )

        assertEquals(listOf("Beta", "Alpha"), result.map { it.spot.name })
    }

    @Test
    fun searchMatchesCategory() {
        val result = filterStudySpots(
            listOf(spot("Quiet Place", category = "Public library")),
            StudySpotFilter(query = "library")
        )

        assertEquals(listOf("Quiet Place"), result.map { it.spot.name })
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
            StudySpotFilter(sortBy = StudySpotSort.NAME)
        )

        assertEquals(listOf("Alpha", "Zulu"), result.map { it.spot.name })
    }
}
