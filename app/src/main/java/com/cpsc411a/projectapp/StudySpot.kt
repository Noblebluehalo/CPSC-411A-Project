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
    val isFavorite: Boolean = false
)
