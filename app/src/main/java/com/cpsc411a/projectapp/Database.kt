package com.cpsc411a.projectapp

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Database(
    @PrimaryKey(autoGenerate = true)
    val id: Int? = null,
    val name: String,
    val address: String,
    val noiseLevel: String,
    val hasWifi: Boolean,
    val hasElectricity: Boolean
)
