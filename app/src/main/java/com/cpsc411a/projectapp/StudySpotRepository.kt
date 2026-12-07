package com.cpsc411a.projectapp

import kotlinx.coroutines.flow.Flow

class StudySpotRepository(private val dao: StudySpotDao) {
    fun getAll(): Flow<List<StudySpot>> = dao.getAll()
    fun getFavorites(accountEmail: String): Flow<List<StudySpot>> =
        dao.getFavorites(accountEmail)
    fun getFavoriteIds(accountEmail: String): Flow<List<Int>> =
        dao.getFavoriteIds(accountEmail)
    fun getById(id: Int): Flow<StudySpot?> = dao.getById(id)

    suspend fun count(): Int = dao.count()
    suspend fun setFavorite(accountEmail: String, id: Int, isFavorite: Boolean) {
        if (isFavorite) dao.addFavorite(AccountFavorite(accountEmail, id))
        else dao.removeFavorite(accountEmail, id)
    }
    fun getPrivateNote(accountEmail: String, spotId: Int) =
        dao.getPrivateNote(accountEmail, spotId)

    suspend fun savePrivateNote(accountEmail: String, spotId: Int, note: String) {
        dao.savePrivateNote(AccountSpotNote(accountEmail, spotId, note))
    }

    fun getPrivateRating(accountEmail: String, spotId: Int) =
        dao.getPrivateRating(accountEmail, spotId)

    suspend fun savePrivateRating(accountEmail: String, spotId: Int, rating: Int) {
        require(rating in 1..5) { "A private rating must be between 1 and 5." }
        dao.savePrivateRating(AccountSpotRating(accountEmail, spotId, rating))
    }

    suspend fun removePrivateRating(accountEmail: String, spotId: Int) {
        dao.removePrivateRating(accountEmail, spotId)
    }

    fun getRecentSpots(accountEmail: String, limit: Int = 5) =
        dao.getRecentSpots(accountEmail, limit)

    suspend fun recordRecentSpot(accountEmail: String, spotId: Int, viewedAt: Long) {
        dao.recordRecentSpot(AccountRecentSpot(accountEmail, spotId, viewedAt))
    }

    suspend fun insert(spot: StudySpot) = dao.insert(spot)
    suspend fun delete(spot: StudySpot) = dao.delete(spot)
}
