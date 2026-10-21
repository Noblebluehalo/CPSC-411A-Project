package com.cpsc411a.projectapp

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(contact: Database)

    @Delete
    suspend fun delete(contact: Database)

    //@Query("SELECT * FROM contact ORDER BY firstName ASC")
    //fun getContacts(): Flow<List<Database>>
}