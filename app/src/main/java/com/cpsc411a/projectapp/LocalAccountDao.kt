package com.cpsc411a.projectapp

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface LocalAccountDao {
    @Query("SELECT * FROM local_accounts WHERE username = :username OR email = :username LIMIT 1")
    suspend fun findByUsername(username: String): LocalAccount?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(account: LocalAccount): Long
}
