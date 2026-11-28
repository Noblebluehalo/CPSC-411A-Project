package com.cpsc411a.projectapp

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertArrayEquals
import org.junit.Test
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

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

    @Test
    fun hashMatchesPbkdf2HmacSha256() {
        val password = "study-spot-password".toCharArray()
        val digest = PasswordHasher.create(password)
        val spec = PBEKeySpec(
            password,
            Base64.getDecoder().decode(digest.salt),
            120_000,
            256
        )
        val expected = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            .generateSecret(spec)
            .encoded
        val actual = Base64.getDecoder().decode(digest.hash)

        assertArrayEquals(expected, actual)
        spec.clearPassword()
    }
}
