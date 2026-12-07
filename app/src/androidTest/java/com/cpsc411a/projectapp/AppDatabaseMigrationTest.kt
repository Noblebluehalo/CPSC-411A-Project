package com.cpsc411a.projectapp

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class AppDatabaseMigrationTest {
    @Test
    fun migrationFromVersionFivePreservesRowsAndAddsSpotDetails() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val databaseName = "migration-${UUID.randomUUID()}.db"
        context.deleteDatabase(databaseName)

        val legacyDatabase = VersionFiveDatabase(context, databaseName)
        legacyDatabase.writableDatabase.close()
        legacyDatabase.close()

        val database = Room.databaseBuilder(context, AppDatabase::class.java, databaseName)
            .addMigrations(*AppDatabase.migrations())
            .build()

        try {
            val spots = database.studySpotDao().getAll().first().associateBy { it.id }
            val existingSpot = spots[1] ?: error("Existing spot was lost during migration")
            val sampleSpot = spots[2] ?: error("Sample spot was lost during migration")
            val account = database.localAccountDao().findByUsername("existing-user")

            assertEquals("Existing address", existingSpot.address)
            assertTrue(existingSpot.isFavorite)
            assertEquals("Study spot", existingSpot.category)
            assertEquals("Hours not verified.", existingSpot.openingHours)
            assertEquals(0.0, existingSpot.rating, 0.0)

            assertEquals("University library", sampleSpot.category)
            assertEquals(4.4, sampleSpot.rating, 0.0)
            assertEquals(126, sampleSpot.reviewCount)
            assertEquals(
                listOf(OpeningInterval(420, 1380)),
                sampleSpot.weeklyHours.days[java.time.DayOfWeek.MONDAY]
            )
            assertEquals(true, sampleSpot.hasIndoorSeating)
            assertEquals(true, sampleSpot.isWheelchairAccessible)
            assertEquals("existing@example.com", account?.email)
            assertEquals(
                listOf("Existing spot"),
                database.studySpotDao().getFavorites("existing@example.com")
                    .first().map { it.name }
            )
        } finally {
            database.close()
            context.deleteDatabase(databaseName)
        }
    }

    private class VersionFiveDatabase(
        context: Context,
        name: String
    ) : SQLiteOpenHelper(context, name, null, 5) {
        override fun onCreate(database: SQLiteDatabase) {
            database.execSQL(
                """
                CREATE TABLE StudySpot (
                    id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    name TEXT NOT NULL,
                    address TEXT NOT NULL,
                    noiseLevel TEXT NOT NULL,
                    hasWifi INTEGER NOT NULL,
                    hasElectricity INTEGER NOT NULL,
                    latitude REAL NOT NULL,
                    longitude REAL NOT NULL,
                    isFavorite INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                CREATE TABLE local_accounts (
                    email TEXT NOT NULL PRIMARY KEY,
                    displayName TEXT NOT NULL,
                    username TEXT NOT NULL,
                    passwordSalt TEXT NOT NULL,
                    passwordHash TEXT NOT NULL
                )
                """.trimIndent()
            )
            database.execSQL(
                "CREATE UNIQUE INDEX index_local_accounts_username " +
                    "ON local_accounts (username)"
            )
            database.execSQL(
                """
                INSERT INTO StudySpot (
                    id, name, address, noiseLevel, hasWifi, hasElectricity,
                    latitude, longitude, isFavorite
                ) VALUES (
                    1, 'Existing spot', 'Existing address', 'Quiet', 1, 1,
                    33.88, -117.88, 1
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                INSERT INTO StudySpot (
                    id, name, address, noiseLevel, hasWifi, hasElectricity,
                    latitude, longitude, isFavorite
                ) VALUES (
                    2, 'Pollak Library', 'Library address', 'Quiet', 1, 1,
                    33.88, -117.88, 0
                )
                """.trimIndent()
            )
            database.execSQL(
                """
                INSERT INTO local_accounts (
                    email, displayName, username, passwordSalt, passwordHash
                ) VALUES (
                    'existing@example.com', 'Existing User', 'existing-user', 'salt', 'hash'
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(database: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}
