package com.cpsc411a.projectapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PasswordHasherTest {
    @Test
    fun verifiesCorrectPasswordAndRejectsIncorrectPassword() {
        val password = "study-spot-password".toCharArray()
        val digest = PasswordHasher.create(password)

        assertTrue(
            PasswordHasher.verify(
                "study-spot-password".toCharArray(),
                digest.salt,
                digest.hash
            )
        )
        assertFalse(
            PasswordHasher.verify(
                "not-the-password".toCharArray(),
                digest.salt,
                digest.hash
            )
        )
    }

    @Test
    fun samePasswordGetsDifferentSaltsAndHashes() {
        val first = PasswordHasher.create("study-spot-password".toCharArray())
        val second = PasswordHasher.create("study-spot-password".toCharArray())

        assertNotEquals(first.salt, second.salt)
        assertNotEquals(first.hash, second.hash)
    }
}
