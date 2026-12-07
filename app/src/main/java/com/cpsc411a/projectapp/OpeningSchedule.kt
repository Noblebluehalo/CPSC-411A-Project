package com.cpsc411a.projectapp

import androidx.room.TypeConverter
import java.time.DayOfWeek
import java.time.LocalDateTime

data class OpeningInterval(
    val opensAtMinute: Int,
    val closesAtMinute: Int
) {
    init {
        require(opensAtMinute in 0 until MINUTES_PER_DAY)
        require(closesAtMinute in 0..MINUTES_PER_DAY)
        require(opensAtMinute != closesAtMinute)
    }

    companion object {
        const val MINUTES_PER_DAY = 24 * 60
    }
}

data class OpeningSchedule(
    val days: Map<DayOfWeek, List<OpeningInterval>> = emptyMap()
) {
    companion object {
        fun daily(opensAtMinute: Int, closesAtMinute: Int) = OpeningSchedule(
            DayOfWeek.values().associateWith {
                listOf(OpeningInterval(opensAtMinute, closesAtMinute))
            }
        )

        fun weekdays(opensAtMinute: Int, closesAtMinute: Int) = OpeningSchedule(
            DayOfWeek.values()
                .filter { it.value <= DayOfWeek.FRIDAY.value }
                .associateWith { listOf(OpeningInterval(opensAtMinute, closesAtMinute)) }
        )
    }
}

fun OpeningSchedule.isOpenAt(time: LocalDateTime): Boolean {
    val day = time.dayOfWeek
    val minuteOfDay = time.hour * 60 + time.minute
    val previousDay = day.minus(1)

    val openToday = days[day].orEmpty().any { interval ->
        if (interval.closesAtMinute > interval.opensAtMinute) {
            minuteOfDay >= interval.opensAtMinute &&
                minuteOfDay < interval.closesAtMinute
        } else {
            minuteOfDay >= interval.opensAtMinute
        }
    }
    if (openToday) return true

    return days[previousDay].orEmpty().any { interval ->
        interval.closesAtMinute < interval.opensAtMinute &&
            minuteOfDay < interval.closesAtMinute
    }
}

class OpeningScheduleConverter {
    @TypeConverter
    fun toDatabaseValue(schedule: OpeningSchedule): String =
        schedule.days.toSortedMap(compareBy { it.value })
            .flatMap { (day, intervals) ->
                intervals.map { interval ->
                    "${day.value}:${interval.opensAtMinute}-${interval.closesAtMinute}"
                }
            }
            .joinToString(separator = ";")

    @TypeConverter
    fun fromDatabaseValue(value: String): OpeningSchedule {
        if (value.isBlank()) return OpeningSchedule()

        val days = mutableMapOf<DayOfWeek, MutableList<OpeningInterval>>()
        value.split(';').forEach { entry ->
            val match = ENTRY_PATTERN.matchEntire(entry)
                ?: throw IllegalArgumentException("Invalid stored opening schedule")
            val day = DayOfWeek.of(match.groupValues[1].toInt())
            val interval = OpeningInterval(
                opensAtMinute = match.groupValues[2].toInt(),
                closesAtMinute = match.groupValues[3].toInt()
            )
            days.getOrPut(day) { mutableListOf() }.add(interval)
        }
        return OpeningSchedule(days.mapValues { it.value.toList() })
    }

    private companion object {
        val ENTRY_PATTERN = Regex("([1-7]):(\\d{1,4})-(\\d{1,4})")
    }
}
