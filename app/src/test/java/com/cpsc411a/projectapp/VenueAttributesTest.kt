package com.cpsc411a.projectapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VenueAttributesTest {
    @Test
    fun returnsKnownAttributesAndOmitsUnknownValues() {
        val spot = StudySpot(
            name = "Test spot",
            address = "Test address",
            noiseLevel = "Quiet",
            hasWifi = true,
            hasElectricity = true,
            latitude = 0.0,
            longitude = 0.0,
            hasIndoorSeating = true,
            hasOutdoorSeating = false,
            isWheelchairAccessible = null,
            hasRestrooms = true
        )

        assertEquals(
            listOf("Indoor seating", "No outdoor seating", "Restrooms"),
            spot.venueAttributeLabels()
        )
    }

    @Test
    fun oldOrUnverifiedSpotDoesNotClaimUnknownAttributes() {
        val spot = StudySpot(
            name = "Unknown spot",
            address = "Test address",
            noiseLevel = "Quiet",
            hasWifi = true,
            hasElectricity = true,
            latitude = 0.0,
            longitude = 0.0
        )

        assertTrue(spot.venueAttributeLabels().isEmpty())
    }
}
