package com.cpsc411a.projectapp

import kotlinx.coroutines.flow.Flow

class StudySpotRepository(private val dao: StudySpotDao) {
    fun getAll(): Flow<List<StudySpot>> = dao.getAll()
    fun getFavorites(): Flow<List<StudySpot>> = dao.getFavorites()
    fun getById(id: Int): Flow<StudySpot?> = dao.getById(id)

    suspend fun count(): Int = dao.count()
    suspend fun setFavorite(id: Int, isFavorite: Boolean) =
        dao.setFavorite(id, isFavorite)

    suspend fun insert(spot: StudySpot) = dao.insert(spot)
    suspend fun delete(spot: StudySpot) = dao.delete(spot)
}
