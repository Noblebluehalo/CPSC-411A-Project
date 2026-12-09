package com.cpsc411a.projectapp

import android.content.Context
import android.database.Cursor
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [StudySpot::class, LocalAccount::class, UserFavorite::class],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun studySpotDao(): StudySpotDao
    abstract fun localAccountDao(): LocalAccountDao
    abstract fun userFavoriteDao(): UserFavoriteDao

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
                    .addMigrations(MIGRATION_5_6)
                    .addMigrations(MIGRATION_6_7)
                    .build()
                    .also { instance = it }
            }

        fun migrations(): Array<Migration> =
            arrayOf(
                MIGRATION_1_2,
                MIGRATION_2_3,
                MIGRATION_3_4,
                MIGRATION_4_5,
                MIGRATION_5_6,
                MIGRATION_6_7,
                MIGRATION_7_8,
                MIGRATION_8_9,
                MIGRATION_9_10,
                MIGRATION_10_11,
                MIGRATION_11_12
            )

        private val MIGRATION_11_12 = Migration(11, 12) { database ->
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS account_recent_spots (
                    accountEmail TEXT NOT NULL,
                    spotId INTEGER NOT NULL,
                    viewedAt INTEGER NOT NULL,
                    PRIMARY KEY(accountEmail, spotId),
                    FOREIGN KEY(accountEmail) REFERENCES local_accounts(email)
                        ON UPDATE CASCADE ON DELETE CASCADE,
                    FOREIGN KEY(spotId) REFERENCES StudySpot(id)
                        ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_account_recent_spots_spotId " +
                    "ON account_recent_spots (spotId)"
            )
        }

        private val MIGRATION_10_11 = Migration(10, 11) { database ->
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS account_spot_ratings (
                    accountEmail TEXT NOT NULL,
                    spotId INTEGER NOT NULL,
                    rating INTEGER NOT NULL CHECK (rating BETWEEN 1 AND 5),
                    PRIMARY KEY(accountEmail, spotId),
                    FOREIGN KEY(accountEmail) REFERENCES local_accounts(email)
                        ON UPDATE CASCADE ON DELETE CASCADE,
                    FOREIGN KEY(spotId) REFERENCES StudySpot(id)
                        ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_account_spot_ratings_spotId " +
                    "ON account_spot_ratings (spotId)"
            )
        }

        private val MIGRATION_9_10 = Migration(9, 10) { database ->
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS account_spot_notes (
                    accountEmail TEXT NOT NULL,
                    spotId INTEGER NOT NULL,
                    note TEXT NOT NULL,
                    PRIMARY KEY(accountEmail, spotId),
                    FOREIGN KEY(accountEmail) REFERENCES local_accounts(email)
                        ON UPDATE CASCADE ON DELETE CASCADE,
                    FOREIGN KEY(spotId) REFERENCES StudySpot(id)
                        ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_account_spot_notes_spotId " +
                    "ON account_spot_notes (spotId)"
            )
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

        private val MIGRATION_5_6 = Migration(5, 6) { database ->
            database.execSQL(
                "ALTER TABLE StudySpot ADD COLUMN category TEXT NOT NULL DEFAULT 'Study spot'"
            )
            database.execSQL(
                "ALTER TABLE StudySpot ADD COLUMN description TEXT NOT NULL " +
                    "DEFAULT 'No additional details provided.'"
            )
            database.execSQL(
                "ALTER TABLE StudySpot ADD COLUMN openingHours TEXT NOT NULL " +
                    "DEFAULT 'Hours not verified.'"
            )
            database.execSQL(
                "ALTER TABLE StudySpot ADD COLUMN rating REAL NOT NULL DEFAULT 0.0"
            )
            database.execSQL(
                "ALTER TABLE StudySpot ADD COLUMN reviewCount INTEGER NOT NULL DEFAULT 0"
            )
            database.execSQL(
                """
                UPDATE StudySpot SET
                    category = CASE name
                        WHEN 'Pollak Library' THEN 'University library'
                        WHEN 'The Night Owl' THEN 'Cafe'
                        WHEN 'Play Coffee' THEN 'Coffee shop'
                        WHEN 'Titan Student Union' THEN 'Student center'
                        WHEN 'Mihaylo Hall Study Lounge' THEN 'Campus study lounge'
                        WHEN 'Fullerton Arboretum' THEN 'Outdoor garden'
                        WHEN 'Fullerton Public Library' THEN 'Public library'
                        WHEN 'Hillcrest Park' THEN 'Public park'
                        WHEN 'Downtown Fullerton Cafe' THEN 'Cafe'
                        WHEN 'Anaheim Central Library' THEN 'Public library'
                        WHEN 'Brea Mall Food Court' THEN 'Food court'
                        ELSE category
                    END,
                    description = CASE name
                        WHEN 'Pollak Library' THEN 'Campus library with individual study areas, group tables, and printer access.'
                        WHEN 'The Night Owl' THEN 'Late-night cafe with indoor seating suited to evening study sessions.'
                        WHEN 'Play Coffee' THEN 'Downtown coffee shop with a relaxed atmosphere and workspace seating.'
                        WHEN 'Titan Student Union' THEN 'Campus hub with food, lounges, and shared student seating.'
                        WHEN 'Mihaylo Hall Study Lounge' THEN 'Indoor campus study area with tables and nearby classrooms.'
                        WHEN 'Fullerton Arboretum' THEN 'Outdoor botanical garden with peaceful paths and open-air seating.'
                        WHEN 'Fullerton Public Library' THEN 'Public library with quiet reading rooms, public computers, and study tables.'
                        WHEN 'Hillcrest Park' THEN 'Open green space with benches and outdoor seating areas.'
                        WHEN 'Downtown Fullerton Cafe' THEN 'Example downtown cafe entry; check the venue for current details.'
                        WHEN 'Anaheim Central Library' THEN 'Public library with reading spaces, study tables, and computer access.'
                        WHEN 'Brea Mall Food Court' THEN 'Indoor food court with multiple dining options and shared tables.'
                        ELSE description
                    END,
                    openingHours = CASE name
                        WHEN 'Pollak Library' THEN 'Sample hours: Mon-Thu 7 AM-11 PM; Fri 7 AM-5 PM; Sat-Sun 10 AM-6 PM'
                        WHEN 'The Night Owl' THEN 'Sample hours: Daily 7 AM-11 PM'
                        WHEN 'Play Coffee' THEN 'Sample hours: Daily 7 AM-7 PM'
                        WHEN 'Titan Student Union' THEN 'Sample hours: Mon-Fri 7 AM-10 PM; Sat-Sun 9 AM-8 PM'
                        WHEN 'Mihaylo Hall Study Lounge' THEN 'Sample hours: Mon-Fri 8 AM-9 PM; weekends vary'
                        WHEN 'Fullerton Arboretum' THEN 'Sample hours: Daily 8 AM-4 PM'
                        WHEN 'Fullerton Public Library' THEN 'Sample hours: Mon-Thu 10 AM-8 PM; Fri-Sat 10 AM-5 PM; Sun closed'
                        WHEN 'Hillcrest Park' THEN 'Sample hours: Daily 6 AM-10 PM'
                        WHEN 'Downtown Fullerton Cafe' THEN 'Sample hours: Daily 8 AM-8 PM'
                        WHEN 'Anaheim Central Library' THEN 'Sample hours: Mon-Thu 10 AM-8 PM; Fri-Sat 10 AM-5 PM; Sun closed'
                        WHEN 'Brea Mall Food Court' THEN 'Sample hours: Daily 10 AM-9 PM'
                        ELSE openingHours
                    END,
                    rating = CASE name
                        WHEN 'Pollak Library' THEN 4.4
                        WHEN 'The Night Owl' THEN 4.3
                        WHEN 'Play Coffee' THEN 4.5
                        WHEN 'Titan Student Union' THEN 4.1
                        WHEN 'Mihaylo Hall Study Lounge' THEN 4.0
                        WHEN 'Fullerton Arboretum' THEN 4.6
                        WHEN 'Fullerton Public Library' THEN 4.2
                        WHEN 'Hillcrest Park' THEN 4.3
                        WHEN 'Downtown Fullerton Cafe' THEN 3.9
                        WHEN 'Anaheim Central Library' THEN 4.4
                        WHEN 'Brea Mall Food Court' THEN 3.8
                        ELSE rating
                    END,
                    reviewCount = CASE name
                        WHEN 'Pollak Library' THEN 126
                        WHEN 'The Night Owl' THEN 84
                        WHEN 'Play Coffee' THEN 57
                        WHEN 'Titan Student Union' THEN 92
                        WHEN 'Mihaylo Hall Study Lounge' THEN 38
                        WHEN 'Fullerton Arboretum' THEN 73
                        WHEN 'Fullerton Public Library' THEN 114
                        WHEN 'Hillcrest Park' THEN 61
                        WHEN 'Downtown Fullerton Cafe' THEN 24
                        WHEN 'Anaheim Central Library' THEN 105
                        WHEN 'Brea Mall Food Court' THEN 47
                        ELSE reviewCount
                    END
                WHERE category = 'Study spot'
                """.trimIndent()
            )
        }

        private val MIGRATION_6_7 = Migration(6, 7) { database ->
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS user_favorites (
                    userEmail TEXT NOT NULL,
                    spotId INTEGER NOT NULL,
                    PRIMARY KEY(userEmail, spotId),
                    FOREIGN KEY(userEmail) REFERENCES local_accounts(email) ON DELETE CASCADE,
                    FOREIGN KEY(spotId) REFERENCES StudySpot(id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_user_favorites_spotId ON user_favorites(spotId)"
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