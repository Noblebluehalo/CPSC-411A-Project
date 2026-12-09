package com.cpsc411a.projectapp

import kotlinx.coroutines.flow.Flow

class LocalAccountRepository(private val dao: LocalAccountDao) {
    fun observeAccount(email: String): Flow<LocalAccount?> = dao.observeByEmail(email)

    suspend fun updateProfile(
        email: String,
        displayName: String,
        username: String
    ): Boolean {
        if (dao.usernameIsTaken(username, email)) return false
        return dao.updateProfile(email, displayName, username) == 1
    }

    suspend fun changePassword(
        email: String,
        currentPassword: CharArray,
        newPassword: CharArray
    ): Boolean {
        try {
            val account = dao.findByUsername(email) ?: return false
            if (
                !PasswordHasher.verify(
                    currentPassword,
                    account.passwordSalt,
                    account.passwordHash
                )
            ) return false

            val digest = PasswordHasher.create(newPassword)
            return dao.updatePassword(email, digest.salt, digest.hash) == 1
        } finally {
            currentPassword.fill('\u0000')
            newPassword.fill('\u0000')
        }
    }

    suspend fun deleteAccount(email: String, password: CharArray): Boolean {
        try {
            val account = dao.findByUsername(email) ?: return false
            if (!PasswordHasher.verify(password, account.passwordSalt, account.passwordHash)) {
                return false
            }
            return dao.deleteByEmail(email) == 1
        } finally {
            password.fill('\u0000')
        }
    }

    suspend fun createAccount(
        displayName: String,
        email: String,
        username: String,
        password: CharArray
    ): Boolean = try {
        val digest = PasswordHasher.create(password)
        dao.insert(
            LocalAccount(
                email = email,
                displayName = displayName,
                username = username,
                passwordSalt = digest.salt,
                passwordHash = digest.hash
            )
        ) != -1L
    } finally {
        password.fill('\u0000')
    }

    suspend fun authenticate(username: String, password: CharArray): LocalAccount? {
        return try {
            val account = dao.findByUsername(username) ?: return null
            if (
                PasswordHasher.verify(password, account.passwordSalt, account.passwordHash)
            ) account else null
        } finally {
            password.fill('\u0000')
        }
    }
}
