package com.cpsc411a.projectapp

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySpotDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(spot: StudySpot)

    @Delete
    suspend fun delete(spot: StudySpot)

    @Query("SELECT * FROM StudySpot")
    fun getAll(): Flow<List<StudySpot>>

    @Query("SELECT COUNT(*) FROM StudySpot")
    suspend fun count(): Int

    @Query("SELECT * FROM StudySpot WHERE favorite = 1 ORDER BY name")
    fun getFavorites(): Flow<List<StudySpot>>

    @Query("UPDATE StudySpot SET favorite = :favorite WHERE id = :id")
    suspend fun setFavorites(id: Int, favorite: Boolean)
}