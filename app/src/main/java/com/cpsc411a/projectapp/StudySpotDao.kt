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

    @Query("SELECT * FROM StudySpot WHERE isFavorite = 1")
    fun getFavorites(): Flow<List<StudySpot>>

    @Query("UPDATE StudySpot SET isFavorite = :isFavorite WHERE id = :id")
    suspend fun setFavorite(id: Int, isFavorite: Boolean)

    @Query("SELECT * FROM StudySpot WHERE id = :id")
    fun getById(id: Int): Flow<StudySpot?>

    @Query("SELECT COUNT(*) FROM StudySpot")
    suspend fun count(): Int
}