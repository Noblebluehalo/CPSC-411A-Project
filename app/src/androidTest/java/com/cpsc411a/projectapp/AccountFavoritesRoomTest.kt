package com.cpsc411a.projectapp

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AccountFavoritesRoomTest {
    private lateinit var database: AppDatabase

    @Before
    fun createDatabase() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
    }

    @After
    fun closeDatabase() {
        database.close()
    }

    @Test
    fun favoritesArePrivateToEachAccountAndRemovedWithSpot() = runBlocking {
        val accounts = database.localAccountDao()
        val spots = database.studySpotDao()
        accounts.insert(account("first@example.com", "first"))
        accounts.insert(account("second@example.com", "second"))
        spots.insert(spot())
        val spotId = spots.getAll().first().single().id ?: error("Spot should have an id")

        assertTrue(spots.getFavorites("first@example.com").first().isEmpty())
        assertTrue(spots.getFavorites("second@example.com").first().isEmpty())

        val repository = StudySpotRepository(spots)
        repository.setFavorite("first@example.com", spotId, true)

        assertEquals(1, spots.getFavorites("first@example.com").first().size)
        assertTrue(spots.getFavorites("second@example.com").first().isEmpty())

        spots.delete(spots.getById(spotId).first() ?: error("Spot should exist"))

        assertTrue(spots.getFavorites("first@example.com").first().isEmpty())
    }

    @Test
    fun profileUpdatesKeepEmailAndRejectAnotherAccountsUsername() = runBlocking {
        val dao = database.localAccountDao()
        dao.insert(account("first@example.com", "first"))
        dao.insert(account("second@example.com", "second"))
        val repository = LocalAccountRepository(dao)

        assertTrue(repository.updateProfile("first@example.com", "Updated Name", "updated"))
        assertEquals("Updated Name", dao.findByUsername("first@example.com")?.displayName)
        assertEquals("updated", dao.findByUsername("first@example.com")?.username)
        assertTrue(
            !repository.updateProfile("first@example.com", "Changed", "second")
        )
        assertEquals("first@example.com", dao.findByUsername("updated")?.email)
    }

    @Test
    fun passwordChangeRequiresCurrentPasswordAndReplacesStoredHash() = runBlocking {
        val repository = LocalAccountRepository(database.localAccountDao())
        repository.createAccount(
            "Password Tester",
            "password@example.com",
            "password-user",
            "old-password-1".toCharArray()
        )

        assertTrue(
            !repository.changePassword(
                "password@example.com",
                "wrong-password".toCharArray(),
                "new-password-1".toCharArray()
            )
        )
        assertEquals(
            null,
            repository.authenticate("password-user", "new-password-1".toCharArray())
        )
        assertTrue(
            repository.changePassword(
                "password@example.com",
                "old-password-1".toCharArray(),
                "new-password-1".toCharArray()
            )
        )
        assertEquals(
            "password@example.com",
            repository.authenticate("password-user", "new-password-1".toCharArray())?.email
        )
        assertEquals(
            null,
            repository.authenticate("password-user", "old-password-1".toCharArray())
        )
    }

    @Test
    fun deletingAccountRemovesOnlyItsFavoritesAndRequiresPassword() = runBlocking {
        val accounts = database.localAccountDao()
        val spots = database.studySpotDao()
        val repository = LocalAccountRepository(accounts)
        repository.createAccount(
            "First User",
            "first@example.com",
            "first-user",
            "first-password".toCharArray()
        )
        repository.createAccount(
            "Second User",
            "second@example.com",
            "second-user",
            "second-password".toCharArray()
        )
        spots.insert(spot())
        val spotId = spots.getAll().first().single().id ?: error("Spot should have an id")
        val spotRepository = StudySpotRepository(spots)
        spotRepository.setFavorite("first@example.com", spotId, true)
        spotRepository.setFavorite("second@example.com", spotId, true)

        assertTrue(
            !repository.deleteAccount("first@example.com", "wrong-password".toCharArray())
        )
        assertTrue(
            repository.deleteAccount("first@example.com", "first-password".toCharArray())
        )

        assertEquals(null, accounts.findByUsername("first@example.com"))
        assertTrue(spots.getFavorites("first@example.com").first().isEmpty())
        assertEquals(
            listOf("Test Library"),
            spots.getFavorites("second@example.com").first().map { it.name }
        )
    }

    @Test
    fun privateNotesAreAccountScopedAndCascadeWhenAccountOrSpotIsDeleted() = runBlocking {
        val accounts = database.localAccountDao()
        val spots = database.studySpotDao()
        accounts.insert(account("first@example.com", "first"))
        accounts.insert(account("second@example.com", "second"))
        spots.insert(spot())
        val spotId = spots.getAll().first().single().id ?: error("Spot should have an id")

        spots.savePrivateNote(
            AccountSpotNote("first@example.com", spotId, "Bring headphones")
        )

        assertEquals("Bring headphones", spots.getPrivateNote("first@example.com", spotId).first())
        assertEquals(null, spots.getPrivateNote("second@example.com", spotId).first())

        accounts.deleteByEmail("first@example.com")
        assertEquals(null, spots.getPrivateNote("first@example.com", spotId).first())

        spots.savePrivateNote(
            AccountSpotNote("second@example.com", spotId, "Try the quiet floor")
        )
        spots.delete(spots.getById(spotId).first() ?: error("Spot should exist"))
        assertEquals(null, spots.getPrivateNote("second@example.com", spotId).first())
    }

    @Test
    fun personalRatingsArePrivateReplaceableAndDeletedWithAccount() = runBlocking {
        val accounts = database.localAccountDao()
        val spots = database.studySpotDao()
        accounts.insert(account("first@example.com", "first"))
        accounts.insert(account("second@example.com", "second"))
        spots.insert(spot())
        val spotId = spots.getAll().first().single().id ?: error("Spot should have an id")

        spots.savePrivateRating(AccountSpotRating("first@example.com", spotId, 3))
        assertEquals(3, spots.getPrivateRating("first@example.com", spotId).first())
        assertEquals(null, spots.getPrivateRating("second@example.com", spotId).first())

        spots.savePrivateRating(AccountSpotRating("first@example.com", spotId, 5))
        assertEquals(5, spots.getPrivateRating("first@example.com", spotId).first())

        accounts.deleteByEmail("first@example.com")
        assertEquals(null, spots.getPrivateRating("first@example.com", spotId).first())
    }

    @Test
    fun recentlyViewedSpotsAreAccountScopedOrderedAndLimited() = runBlocking {
        val accounts = database.localAccountDao()
        val spots = database.studySpotDao()
        accounts.insert(account("first@example.com", "first"))
        accounts.insert(account("second@example.com", "second"))
        spots.insert(spot())
        spots.insert(spot().copy(name = "Second Library"))
        val spotIds = spots.getAll().first().associateBy { it.name }
        val firstId = spotIds["Test Library"]?.id ?: error("First spot should have an id")
        val secondId = spotIds["Second Library"]?.id ?: error("Second spot should have an id")

        spots.recordRecentSpot(AccountRecentSpot("first@example.com", firstId, 100L))
        spots.recordRecentSpot(AccountRecentSpot("first@example.com", secondId, 200L))
        spots.recordRecentSpot(AccountRecentSpot("second@example.com", firstId, 300L))

        assertEquals(
            listOf("Second Library", "Test Library"),
            spots.getRecentSpots("first@example.com", 2).first().map { it.name }
        )
        assertEquals(
            listOf("Test Library"),
            spots.getRecentSpots("second@example.com", 2).first().map { it.name }
        )
        assertEquals(
            listOf("Second Library"),
            spots.getRecentSpots("first@example.com", 1).first().map { it.name }
        )

        accounts.deleteByEmail("first@example.com")
        assertTrue(spots.getRecentSpots("first@example.com", 5).first().isEmpty())
    }

    @Test
    fun localDataBackupRestoresPrivateDataWithoutAccountCredentials() = runBlocking {
        val accounts = database.localAccountDao()
        val spots = database.studySpotDao()
        accounts.insert(account("first@example.com", "first").copy(
            passwordSalt = "sensitive-salt",
            passwordHash = "sensitive-hash"
        ))
        accounts.insert(account("second@example.com", "second"))
        spots.insert(spot())
        val spotId = spots.getAll().first().single().id ?: error("Spot should have an id")
        spots.addFavorite(AccountFavorite("first@example.com", spotId))
        spots.savePrivateNote(AccountSpotNote("first@example.com", spotId, "Bring notes"))
        spots.savePrivateRating(AccountSpotRating("first@example.com", spotId, 4))
        spots.recordRecentSpot(AccountRecentSpot("first@example.com", spotId, 123L))

        val transfer = LocalDataTransfer(database)
        val backup = transfer.export("first@example.com")

        assertTrue(!backup.contains("first@example.com"))
        assertTrue(!backup.contains("sensitive-salt"))
        assertTrue(!backup.contains("sensitive-hash"))
        assertEquals(1, transfer.import("second@example.com", backup))
        assertEquals(
            listOf("Test Library"),
            spots.getFavorites("second@example.com").first().map { it.name }
        )
        assertEquals("Bring notes", spots.getPrivateNote("second@example.com", spotId).first())
        assertEquals(4, spots.getPrivateRating("second@example.com", spotId).first())
        assertEquals(
            listOf("Test Library"),
            spots.getRecentSpots("second@example.com", 5).first().map { it.name }
        )
    }

    private fun account(email: String, username: String) = LocalAccount(
        email = email,
        displayName = username,
        username = username,
        passwordSalt = "salt",
        passwordHash = "hash"
    )

    private fun spot() = StudySpot(
        name = "Test Library",
        address = "1 Test Street",
        noiseLevel = "Quiet",
        hasWifi = true,
        hasElectricity = true,
        latitude = 33.0,
        longitude = -117.0
    )
}
