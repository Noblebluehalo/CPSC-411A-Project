package com.cpsc411a.projectapp

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "user_favorites",
    primaryKeys = ["userEmail", "spotId"],
    foreignKeys = [
        ForeignKey(
            entity = LocalAccount::class,
            parentColumns = ["email"],
            childColumns = ["userEmail"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudySpot::class,
            parentColumns = ["id"],
            childColumns = ["spotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("spotId")]
)
data class UserFavorite(
    val userEmail: String,
    val spotId: Int
)
