package com.cpsc411a.projectapp

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface UserFavoriteDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(favorite: UserFavorite)

    @Query("DELETE FROM user_favorites WHERE userEmail = :userEmail AND spotId = :spotId")
    suspend fun delete(userEmail: String, spotId: Int)

    @Query(
        """
        SELECT StudySpot.* FROM StudySpot
        INNER JOIN user_favorites ON StudySpot.id = user_favorites.spotId
        WHERE user_favorites.userEmail = :userEmail
        """
    )
    fun getFavoritesForUser(userEmail: String): Flow<List<StudySpot>>

    @Query("SELECT spotId FROM user_favorites WHERE userEmail = :userEmail")
    fun getFavoriteSpotIdsForUser(userEmail: String): Flow<List<Int>>
}
