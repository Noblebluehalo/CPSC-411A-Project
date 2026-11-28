package com.cpsc411a.projectapp

import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class PasswordDigest(
    val salt: String,
    val hash: String
)

object PasswordHasher {
    private const val SALT_SIZE_BYTES = 16
    private const val HASH_SIZE_BITS = 256
    private const val ITERATIONS = 120_000
    private val secureRandom = SecureRandom()

    fun create(password: CharArray): PasswordDigest {
        val salt = ByteArray(SALT_SIZE_BYTES).also(secureRandom::nextBytes)
        return PasswordDigest(
            salt = Base64.getEncoder().encodeToString(salt),
            hash = derive(password, salt)
        )
    }

    fun verify(password: CharArray, salt: String, expectedHash: String): Boolean {
        val saltBytes: ByteArray
        val expectedBytes: ByteArray
        try {
            saltBytes = Base64.getDecoder().decode(salt)
            expectedBytes = Base64.getDecoder().decode(expectedHash)
        } catch (error: IllegalArgumentException) {
            throw IllegalStateException("Stored password hash is invalid", error)
        }
        val actualBytes = Base64.getDecoder().decode(derive(password, saltBytes))
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    private fun derive(password: CharArray, salt: ByteArray): String {
        val spec = PBEKeySpec(password, salt, ITERATIONS, HASH_SIZE_BITS)
        return try {
            val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            Base64.getEncoder().encodeToString(key)
        } catch (error: GeneralSecurityException) {
            throw IllegalStateException("Password hashing is unavailable", error)
        } finally {
            spec.clearPassword()
        }
    }
}
