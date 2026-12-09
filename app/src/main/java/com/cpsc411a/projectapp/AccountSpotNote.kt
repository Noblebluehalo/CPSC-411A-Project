package com.cpsc411a.projectapp

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "account_spot_notes",
    primaryKeys = ["accountEmail", "spotId"],
    foreignKeys = [
        ForeignKey(
            entity = LocalAccount::class,
            parentColumns = ["email"],
            childColumns = ["accountEmail"],
            onDelete = ForeignKey.CASCADE,
            onUpdate = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = StudySpot::class,
            parentColumns = ["id"],
            childColumns = ["spotId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["spotId"])]
)
data class AccountSpotNote(
    val accountEmail: String,
    val spotId: Int,
    val note: String
)
