package com.cpsc411a.projectapp

import android.content.Context
import android.database.Cursor
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        StudySpot::class,
        LocalAccount::class,
        AccountFavorite::class,
        AccountSpotNote::class,
        AccountSpotRating::class,
        AccountRecentSpot::class
    ],
    version = 12,
    exportSchema = false
)
@androidx.room.TypeConverters(OpeningScheduleConverter::class)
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
                ).addMigrations(*migrations())
                    .fallbackToDestructiveMigration(true)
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
                "ALTER TABLE StudySpot ADD COLUMN weeklyHours TEXT NOT NULL DEFAULT ''"
            )
            database.execSQL(
                """
                UPDATE StudySpot SET weeklyHours = CASE name
                    WHEN 'Pollak Library' THEN '1:420-1380;2:420-1380;3:420-1380;4:420-1380;5:420-1020;6:600-1080;7:600-1080'
                    WHEN 'The Night Owl' THEN '1:420-1380;2:420-1380;3:420-1380;4:420-1380;5:420-1380;6:420-1380;7:420-1380'
                    WHEN 'Play Coffee' THEN '1:420-1140;2:420-1140;3:420-1140;4:420-1140;5:420-1140;6:420-1140;7:420-1140'
                    WHEN 'Titan Student Union' THEN '1:420-1320;2:420-1320;3:420-1320;4:420-1320;5:420-1320;6:540-1200;7:540-1200'
                    WHEN 'Mihaylo Hall Study Lounge' THEN '1:480-1260;2:480-1260;3:480-1260;4:480-1260;5:480-1260'
                    WHEN 'Fullerton Arboretum' THEN '1:480-960;2:480-960;3:480-960;4:480-960;5:480-960;6:480-960;7:480-960'
                    WHEN 'Fullerton Public Library' THEN '1:600-1200;2:600-1200;3:600-1200;4:600-1200;5:600-1020;6:600-1020'
                    WHEN 'Hillcrest Park' THEN '1:360-1320;2:360-1320;3:360-1320;4:360-1320;5:360-1320;6:360-1320;7:360-1320'
                    WHEN 'Downtown Fullerton Cafe' THEN '1:480-1200;2:480-1200;3:480-1200;4:480-1200;5:480-1200;6:480-1200;7:480-1200'
                    WHEN 'Anaheim Central Library' THEN '1:600-1200;2:600-1200;3:600-1200;4:600-1200;5:600-1020;6:600-1020'
                    WHEN 'Brea Mall Food Court' THEN '1:600-1260;2:600-1260;3:600-1260;4:600-1260;5:600-1260;6:600-1260;7:600-1260'
                    ELSE ''
                END
                WHERE weeklyHours = ''
                """.trimIndent()
            )
        }

        private val MIGRATION_7_8 = Migration(7, 8) { database ->
            database.execSQL("ALTER TABLE StudySpot ADD COLUMN hasIndoorSeating INTEGER")
            database.execSQL("ALTER TABLE StudySpot ADD COLUMN hasOutdoorSeating INTEGER")
            database.execSQL("ALTER TABLE StudySpot ADD COLUMN isWheelchairAccessible INTEGER")
            database.execSQL("ALTER TABLE StudySpot ADD COLUMN hasRestrooms INTEGER")
            database.execSQL(
                """
                UPDATE StudySpot SET
                    hasIndoorSeating = CASE name
                        WHEN 'Pollak Library' THEN 1
                        WHEN 'The Night Owl' THEN 1
                        WHEN 'Play Coffee' THEN 1
                        WHEN 'Titan Student Union' THEN 1
                        WHEN 'Mihaylo Hall Study Lounge' THEN 1
                        WHEN 'Fullerton Arboretum' THEN 0
                        WHEN 'Fullerton Public Library' THEN 1
                        WHEN 'Hillcrest Park' THEN 0
                        WHEN 'Downtown Fullerton Cafe' THEN 1
                        WHEN 'Anaheim Central Library' THEN 1
                        WHEN 'Brea Mall Food Court' THEN 1
                        ELSE NULL
                    END,
                    hasOutdoorSeating = CASE name
                        WHEN 'Pollak Library' THEN 0
                        WHEN 'The Night Owl' THEN 0
                        WHEN 'Play Coffee' THEN 0
                        WHEN 'Titan Student Union' THEN 1
                        WHEN 'Mihaylo Hall Study Lounge' THEN 0
                        WHEN 'Fullerton Arboretum' THEN 1
                        WHEN 'Fullerton Public Library' THEN 0
                        WHEN 'Hillcrest Park' THEN 1
                        WHEN 'Downtown Fullerton Cafe' THEN 0
                        WHEN 'Anaheim Central Library' THEN 0
                        WHEN 'Brea Mall Food Court' THEN 0
                        ELSE NULL
                    END,
                    isWheelchairAccessible = CASE name
                        WHEN 'Pollak Library' THEN 1
                        WHEN 'The Night Owl' THEN 1
                        WHEN 'Play Coffee' THEN 1
                        WHEN 'Titan Student Union' THEN 1
                        WHEN 'Mihaylo Hall Study Lounge' THEN 1
                        WHEN 'Fullerton Arboretum' THEN 1
                        WHEN 'Fullerton Public Library' THEN 1
                        WHEN 'Hillcrest Park' THEN 1
                        WHEN 'Downtown Fullerton Cafe' THEN 1
                        WHEN 'Anaheim Central Library' THEN 1
                        WHEN 'Brea Mall Food Court' THEN 1
                        ELSE NULL
                    END,
                    hasRestrooms = CASE name
                        WHEN 'Pollak Library' THEN 1
                        WHEN 'The Night Owl' THEN 1
                        WHEN 'Play Coffee' THEN 1
                        WHEN 'Titan Student Union' THEN 1
                        WHEN 'Mihaylo Hall Study Lounge' THEN 1
                        WHEN 'Fullerton Arboretum' THEN 0
                        WHEN 'Fullerton Public Library' THEN 1
                        WHEN 'Hillcrest Park' THEN 1
                        WHEN 'Downtown Fullerton Cafe' THEN 1
                        WHEN 'Anaheim Central Library' THEN 1
                        WHEN 'Brea Mall Food Court' THEN 1
                        ELSE NULL
                    END
                WHERE name IN (
                    'Pollak Library', 'The Night Owl', 'Play Coffee', 'Titan Student Union',
                    'Mihaylo Hall Study Lounge', 'Fullerton Arboretum',
                    'Fullerton Public Library', 'Hillcrest Park',
                    'Downtown Fullerton Cafe', 'Anaheim Central Library',
                    'Brea Mall Food Court'
                )
                """.trimIndent()
            )
        }

        private val MIGRATION_8_9 = Migration(8, 9) { database ->
            database.execSQL(
                """
                CREATE TABLE IF NOT EXISTS account_favorites (
                    accountEmail TEXT NOT NULL,
                    spotId INTEGER NOT NULL,
                    PRIMARY KEY(accountEmail, spotId),
                    FOREIGN KEY(accountEmail) REFERENCES local_accounts(email)
                        ON UPDATE CASCADE ON DELETE CASCADE,
                    FOREIGN KEY(spotId) REFERENCES StudySpot(id)
                        ON DELETE CASCADE
                )
                """.trimIndent()
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS index_account_favorites_spotId " +
                    "ON account_favorites (spotId)"
            )
            database.execSQL(
                """
                INSERT OR IGNORE INTO account_favorites (accountEmail, spotId)
                SELECT (
                    SELECT email FROM local_accounts ORDER BY email LIMIT 1
                ), id
                FROM StudySpot
                WHERE isFavorite = 1
                    AND EXISTS (SELECT 1 FROM local_accounts)
                """.trimIndent()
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