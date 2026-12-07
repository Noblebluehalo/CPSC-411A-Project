package com.cpsc411a.projectapp

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity
data class StudySpot(
    @PrimaryKey(autoGenerate = true)
    val id: Int? = null,
    val name: String,
    val address: String,
    val noiseLevel: String,
    val hasWifi: Boolean,
    val hasElectricity: Boolean,
    val latitude: Double,
    val longitude: Double,
    @ColumnInfo(defaultValue = "0")
    val isFavorite: Boolean = false,
    @ColumnInfo(defaultValue = "'Study spot'")
    val category: String = "Study spot",
    @ColumnInfo(defaultValue = "'No additional details provided.'")
    val description: String = "No additional details provided.",
    @ColumnInfo(defaultValue = "'Hours not verified.'")
    val openingHours: String = "Hours not verified.",
    @ColumnInfo(defaultValue = "0.0")
    val rating: Double = 0.0,
    @ColumnInfo(defaultValue = "0")
    val reviewCount: Int = 0,
    @ColumnInfo(defaultValue = "''")
    val weeklyHours: OpeningSchedule = OpeningSchedule(),
    val hasIndoorSeating: Boolean? = null,
    val hasOutdoorSeating: Boolean? = null,
    val isWheelchairAccessible: Boolean? = null,
    val hasRestrooms: Boolean? = null
)
