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
