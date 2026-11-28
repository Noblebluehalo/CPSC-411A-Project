package com.cpsc411a.projectapp

import android.content.Context
import android.database.Cursor
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [StudySpot::class, LocalAccount::class], version = 5, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studySpotDao(): StudySpotDao
    abstract fun localAccountDao(): LocalAccountDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "studyspot.db"
                ).addMigrations(MIGRATION_1_2)
                    .addMigrations(MIGRATION_2_3)
                    .addMigrations(MIGRATION_3_4)
                    .addMigrations(MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }

        private val MIGRATION_1_2 = Migration(1, 2) { database ->
            database.execSQL(
                "ALTER TABLE StudySpot ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0"
            )
        }

        private val MIGRATION_2_3 = Migration(2, 3) { database ->
            val hasFavorite = hasColumn(database, "favorite")
            val hasIsFavorite = hasColumn(database, "isFavorite")

            if (hasFavorite) {
                val favoriteValue = if (hasIsFavorite) {
                    "CASE WHEN isFavorite = 1 OR favorite = 1 THEN 1 ELSE 0 END"
                } else {
                    "favorite"
                }
                database.execSQL(
                    """
                    CREATE TABLE StudySpot_new (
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
                    INSERT INTO StudySpot_new (
                        id, name, address, noiseLevel, hasWifi, hasElectricity,
                        latitude, longitude, isFavorite
                    )
                    SELECT id, name, address, noiseLevel, hasWifi, hasElectricity,
                        latitude, longitude, $favoriteValue
                    FROM StudySpot
                    """.trimIndent()
                )
                database.execSQL("DROP TABLE StudySpot")
                database.execSQL("ALTER TABLE StudySpot_new RENAME TO StudySpot")
            } else if (!hasIsFavorite) {
                database.execSQL(
                    "ALTER TABLE StudySpot ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        private val MIGRATION_3_4 = Migration(3, 4) { database ->
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS local_accounts (
                    email TEXT NOT NULL PRIMARY KEY,
                    displayName TEXT NOT NULL,
                    passwordSalt TEXT NOT NULL,
                    passwordHash TEXT NOT NULL
                )
                """.trimIndent()
            )
        }

        private val MIGRATION_4_5 = Migration(4, 5) { database ->
            database.execSQL(
                "ALTER TABLE local_accounts ADD COLUMN username TEXT NOT NULL DEFAULT ''"
            )
            database.execSQL("UPDATE local_accounts SET username = email WHERE username = ''")
            database.execSQL(
                "CREATE UNIQUE INDEX IF NOT EXISTS index_local_accounts_username " +
                    "ON local_accounts (username)"
            )
        }

        private fun hasColumn(database: SupportSQLiteDatabase, columnName: String): Boolean {
            val cursor: Cursor = database.query("PRAGMA table_info(StudySpot)")
            cursor.use {
                val nameIndex = it.getColumnIndex("name")
                while (it.moveToNext()) {
                    if (it.getString(nameIndex) == columnName) return true
                }
            }
            return false
        }
    }
}