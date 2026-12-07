package com.cpsc411a.projectapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime

class OpeningScheduleTest {
    @Test
    fun openingIsInclusiveAndClosingIsExclusive() {
        val schedule = OpeningSchedule(
            mapOf(DayOfWeek.MONDAY to listOf(OpeningInterval(9 * 60, 17 * 60)))
        )

        assertFalse(schedule.isOpenAt(time(DayOfWeek.MONDAY, 8, 59)))
        assertTrue(schedule.isOpenAt(time(DayOfWeek.MONDAY, 9, 0)))
        assertTrue(schedule.isOpenAt(time(DayOfWeek.MONDAY, 16, 59)))
        assertFalse(schedule.isOpenAt(time(DayOfWeek.MONDAY, 17, 0)))
    }

    @Test
    fun overnightHoursCarryIntoTheNextDay() {
        val schedule = OpeningSchedule(
            mapOf(DayOfWeek.FRIDAY to listOf(OpeningInterval(22 * 60, 2 * 60)))
        )

        assertTrue(schedule.isOpenAt(time(DayOfWeek.FRIDAY, 23, 0)))
        assertTrue(schedule.isOpenAt(time(DayOfWeek.SATURDAY, 1, 59)))
        assertFalse(schedule.isOpenAt(time(DayOfWeek.SATURDAY, 2, 0)))
    }

    @Test
    fun closedDayAndEmptyScheduleReportClosed() {
        val schedule = OpeningSchedule.weekdays(8 * 60, 17 * 60)

        assertFalse(schedule.isOpenAt(time(DayOfWeek.SATURDAY, 12, 0)))
        assertFalse(OpeningSchedule().isOpenAt(time(DayOfWeek.MONDAY, 12, 0)))
    }

    private fun time(day: DayOfWeek, hour: Int, minute: Int) =
        LocalDate.of(2026, 11, 30)
            .plusDays((day.value - 1).toLong())
            .atTime(hour, minute)
}
