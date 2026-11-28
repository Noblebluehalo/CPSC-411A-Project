package com.cpsc411a.projectapp

import androidx.room.Entity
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
    val isFavorite: Boolean = false
)
