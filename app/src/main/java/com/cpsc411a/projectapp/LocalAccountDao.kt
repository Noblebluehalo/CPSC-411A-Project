package com.cpsc411a.projectapp

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface LocalAccountDao {
    @Query("SELECT * FROM local_accounts WHERE email = :email")
    fun observeByEmail(email: String): kotlinx.coroutines.flow.Flow<LocalAccount?>

    @Query("SELECT * FROM local_accounts WHERE username = :username OR email = :username LIMIT 1")
    suspend fun findByUsername(username: String): LocalAccount?

    @Query(
        "SELECT EXISTS(SELECT 1 FROM local_accounts WHERE username = :username AND email != :email)"
    )
    suspend fun usernameIsTaken(username: String, email: String): Boolean

    @Query(
        """
        UPDATE local_accounts
        SET displayName = :displayName, username = :username
        WHERE email = :email
        """
    )
    suspend fun updateProfile(email: String, displayName: String, username: String): Int

    @Query(
        "UPDATE local_accounts SET passwordSalt = :salt, passwordHash = :hash WHERE email = :email"
    )
    suspend fun updatePassword(email: String, salt: String, hash: String): Int

    @Query("DELETE FROM local_accounts WHERE email = :email")
    suspend fun deleteByEmail(email: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(account: LocalAccount): Long
}
