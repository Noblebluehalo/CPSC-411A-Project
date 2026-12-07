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

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertForImport(spot: StudySpot): Long

    @Delete
    suspend fun delete(spot: StudySpot)

    @Query("SELECT * FROM StudySpot")
    fun getAll(): Flow<List<StudySpot>>

    @Query("SELECT * FROM StudySpot WHERE id = :id")
    fun getById(id: Int): Flow<StudySpot?>

    @Query("SELECT COUNT(*) FROM StudySpot")
    suspend fun count(): Int

    @Query(
        """
        SELECT StudySpot.* FROM StudySpot
        INNER JOIN account_favorites ON StudySpot.id = account_favorites.spotId
        WHERE account_favorites.accountEmail = :accountEmail
        ORDER BY StudySpot.name
        """
    )
    fun getFavorites(accountEmail: String): Flow<List<StudySpot>>

    @Query("SELECT spotId FROM account_favorites WHERE accountEmail = :accountEmail")
    fun getFavoriteIds(accountEmail: String): Flow<List<Int>>

    @Query("SELECT * FROM account_spot_notes WHERE accountEmail = :accountEmail")
    fun getPrivateNotes(accountEmail: String): Flow<List<AccountSpotNote>>

    @Query("SELECT * FROM account_spot_ratings WHERE accountEmail = :accountEmail")
    fun getPrivateRatings(accountEmail: String): Flow<List<AccountSpotRating>>

    @Query("SELECT * FROM account_recent_spots WHERE accountEmail = :accountEmail")
    fun getRecentSpotRecords(accountEmail: String): Flow<List<AccountRecentSpot>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addFavorite(favorite: AccountFavorite)

    @Query(
        "DELETE FROM account_favorites WHERE accountEmail = :accountEmail AND spotId = :spotId"
    )
    suspend fun removeFavorite(accountEmail: String, spotId: Int)

    @Query(
        "SELECT note FROM account_spot_notes " +
            "WHERE accountEmail = :accountEmail AND spotId = :spotId"
    )
    fun getPrivateNote(accountEmail: String, spotId: Int): Flow<String?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePrivateNote(note: AccountSpotNote)

    @Query(
        "SELECT rating FROM account_spot_ratings " +
            "WHERE accountEmail = :accountEmail AND spotId = :spotId"
    )
    fun getPrivateRating(accountEmail: String, spotId: Int): Flow<Int?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun savePrivateRating(rating: AccountSpotRating)

    @Query(
        "DELETE FROM account_spot_ratings " +
            "WHERE accountEmail = :accountEmail AND spotId = :spotId"
    )
    suspend fun removePrivateRating(accountEmail: String, spotId: Int)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun recordRecentSpot(recentSpot: AccountRecentSpot)

    @Query(
        """
        SELECT StudySpot.* FROM StudySpot
        INNER JOIN account_recent_spots
            ON StudySpot.id = account_recent_spots.spotId
        WHERE account_recent_spots.accountEmail = :accountEmail
        ORDER BY account_recent_spots.viewedAt DESC, StudySpot.name COLLATE NOCASE ASC
        LIMIT :limit
        """
    )
    fun getRecentSpots(accountEmail: String, limit: Int): Flow<List<StudySpot>>
}