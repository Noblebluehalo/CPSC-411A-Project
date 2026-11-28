package com.cpsc411a.projectapp

import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

data class PasswordDigest(
    val salt: String,
    val hash: String
)

object PasswordHasher {
    private const val SALT_SIZE_BYTES = 16
    private const val HASH_SIZE_BITS = 256
    private const val ITERATIONS = 120_000
    private const val HMAC_ALGORITHM = "HmacSHA256"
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
        val passwordBytes = Charsets.UTF_8.encode(java.nio.CharBuffer.wrap(password))
        val passwordData = ByteArray(passwordBytes.remaining())
        passwordBytes.get(passwordData)
        val block = ByteArray(salt.size + Int.SIZE_BYTES)
        salt.copyInto(block)
        block[block.lastIndex] = 1
        var previous = ByteArray(0)
        val derived = ByteArray(HASH_SIZE_BITS / 8)
        return try {
            val mac = Mac.getInstance(HMAC_ALGORITHM)
            mac.init(SecretKeySpec(passwordData, HMAC_ALGORITHM))
            previous = mac.doFinal(block)
            previous.copyInto(derived)

            repeat(ITERATIONS - 1) {
                val next = mac.doFinal(previous)
                for (index in derived.indices) {
                    derived[index] = (derived[index].toInt() xor next[index].toInt()).toByte()
                }
                previous.fill(0)
                previous = next
            }
            Base64.getEncoder().encodeToString(derived)
        } catch (error: GeneralSecurityException) {
            throw IllegalStateException("Password hashing is unavailable", error)
        } finally {
            passwordData.fill(0)
            block.fill(0)
            previous.fill(0)
            derived.fill(0)
            if (passwordBytes.hasArray()) passwordBytes.array().fill(0)
        }
    }
}
