package com.cpsc411a.projectapp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class OpeningScheduleConverterTest {
    private val converter = OpeningScheduleConverter()

    @Test
    fun roundTripsMultipleDaysAndIntervals() {
        val schedule = OpeningSchedule(
            mapOf(
                DayOfWeek.MONDAY to listOf(
                    OpeningInterval(480, 720),
                    OpeningInterval(780, 1020)
                ),
                DayOfWeek.SUNDAY to listOf(OpeningInterval(600, 900))
            )
        )

        assertEquals(schedule, converter.fromDatabaseValue(converter.toDatabaseValue(schedule)))
    }

    @Test
    fun emptyDatabaseValueIsAnUnknownSchedule() {
        assertTrue(converter.fromDatabaseValue("").days.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidStoredTimes() {
        converter.fromDatabaseValue("1:1500-1600")
    }
}
