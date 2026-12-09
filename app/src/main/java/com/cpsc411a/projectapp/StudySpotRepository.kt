package com.cpsc411a.projectapp

import kotlinx.coroutines.flow.Flow

class StudySpotRepository(
    private val dao: StudySpotDao,
    private val favoriteDao: UserFavoriteDao
) {
    fun getAll(): Flow<List<StudySpot>> = dao.getAll()
    fun getFavoritesForUser(userEmail: String): Flow<List<StudySpot>> =
        favoriteDao.getFavoritesForUser(userEmail)
    fun getFavoriteSpotIdsForUser(userEmail: String): Flow<List<Int>> =
        favoriteDao.getFavoriteSpotIdsForUser(userEmail)
    fun getById(id: Int): Flow<StudySpot?> = dao.getById(id)

    suspend fun count(): Int = dao.count()
    suspend fun setFavorite(userEmail: String, spotId: Int, isFavorite: Boolean) {
        if (isFavorite) {
            favoriteDao.insert(UserFavorite(userEmail, spotId))
        } else {
            favoriteDao.delete(userEmail, spotId)
        }
    }

    suspend fun insert(spot: StudySpot) = dao.insert(spot)
    suspend fun delete(spot: StudySpot) = dao.delete(spot)
}
