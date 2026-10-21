package com.cpsc411a.projectapp

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class Database(
    @PrimaryKey(autoGenerate = true)
    val id: Int? = null,
    val firstName: String,
    val lastName: String,
    val phoneNumber: String
)
