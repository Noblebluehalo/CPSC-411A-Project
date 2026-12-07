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
        category: String = "Study spot",
        description: String = "Sample details"
    ) = SpotWithDistance(
        StudySpot(
            name = name,
            address = "Test address",
            noiseLevel = if (quiet) "Quiet" else "Loud",
            hasWifi = wifi,
            hasElectricity = outlets,
            latitude = 0.0,
            longitude = 0.0,
            category = category,
            description = description,
            rating = rating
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
    fun distanceLimitIncludesExactBoundary() {
        val result = filterStudySpots(
            listOf(
                spot("At boundary", distanceMiles = 5.0),
                spot("Outside boundary", distanceMiles = 5.01)
            ),
            StudySpotFilter(maxDistanceMiles = 5.0)
        )

        assertEquals(listOf("At boundary"), result.map { it.spot.name })
    }

    @Test
    fun nearestSortPutsUnknownDistancesAfterKnownDistances() {
        val result = filterStudySpots(
            listOf(
                spot("Unknown", distanceMiles = null),
                spot("Far", distanceMiles = 4.0),
                spot("Near", distanceMiles = 1.0)
            ),
            StudySpotFilter(sortBy = StudySpotSort.NEAREST)
        )

        assertEquals(listOf("Near", "Far", "Unknown"), result.map { it.spot.name })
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
    fun categoryFilterMatchesWithoutCaseSensitivity() {
        val result = filterStudySpots(
            listOf(
                spot("Library", category = "Public library"),
                spot("Cafe", category = "Cafe")
            ),
            StudySpotFilter(category = "PUBLIC LIBRARY")
        )

        assertEquals(listOf("Library"), result.map { it.spot.name })
    }

    @Test
    fun searchMatchesDescriptionWithoutCaseSensitivity() {
        val result = filterStudySpots(
            listOf(spot("Quiet Place", description = "Outdoor garden seating")),
            StudySpotFilter(query = "GARDEN")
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

    @Test
    fun shareTextIncludesUsefulPublicSpotDetails() {
        val shareText = buildStudySpotShareText(
            StudySpot(
                name = "Quiet Library",
                address = "1 Test Street",
                noiseLevel = "Quiet",
                hasWifi = true,
                hasElectricity = true,
                latitude = 33.0,
                longitude = -117.0,
                category = "Public library",
                description = "A quiet place to study.",
                openingHours = "Sample hours: Daily 8 AM-8 PM"
            )
        )

        assertTrue(shareText.contains("Quiet Library"))
        assertTrue(shareText.contains("Public library"))
        assertTrue(shareText.contains("1 Test Street"))
        assertTrue(shareText.contains("A quiet place to study."))
        assertTrue(shareText.contains("Sample hours"))
        assertTrue(!shareText.contains("private"))
    }
}
