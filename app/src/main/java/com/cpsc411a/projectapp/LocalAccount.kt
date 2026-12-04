package com.cpsc411a.projectapp

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "local_accounts",
    indices = [Index(value = ["username"], unique = true)]
)
data class LocalAccount(
    @PrimaryKey val email: String,
    val displayName: String,
    val username: String,
    val passwordSalt: String,
    val passwordHash: String
)
