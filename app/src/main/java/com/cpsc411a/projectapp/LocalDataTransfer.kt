package com.cpsc411a.projectapp

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.IOException

class LocalDataTransfer(private val database: AppDatabase) {
    private val dao = database.studySpotDao()
    private val scheduleConverter = OpeningScheduleConverter()

    suspend fun export(accountEmail: String): String {
        val spots = dao.getAll().first()
        val favoriteIds = dao.getFavoriteIds(accountEmail).first()
        val notes = dao.getPrivateNotes(accountEmail).first()
        val ratings = dao.getPrivateRatings(accountEmail).first()
        val recentSpots = dao.getRecentSpotRecords(accountEmail).first()

        val json = JSONObject()
            .put("formatVersion", FORMAT_VERSION)
            .put("spots", JSONArray().apply { spots.forEach { put(it.toJson()) } })
            .put("favorites", JSONArray().apply { favoriteIds.forEach(::put) })
            .put("notes", JSONArray().apply {
                notes.forEach {
                    put(JSONObject().put("spotId", it.spotId).put("note", it.note))
                }
            })
            .put("ratings", JSONArray().apply {
                ratings.forEach {
                    put(JSONObject().put("spotId", it.spotId).put("rating", it.rating))
                }
            })
            .put("recentSpots", JSONArray().apply {
                recentSpots.forEach {
                    put(JSONObject().put("spotId", it.spotId).put("viewedAt", it.viewedAt))
                }
            })
            .toString(2)
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) {
            "The backup is too large to export."
        }
        return json
    }

    suspend fun import(accountEmail: String, json: String): Int {
        require(json.toByteArray(Charsets.UTF_8).size <= MAX_BACKUP_BYTES) {
            "The selected backup is too large."
        }
        val archive = decode(json)
        database.withTransaction {
            val existingSpots = dao.getAll().first()
            val existingByKey = existingSpots.associateBy(::spotKey).toMutableMap()
            val importedIds = mutableMapOf<Int, Int>()

            archive.spots.forEach { imported ->
                val oldId = imported.id ?: error("Backup contains a study spot without an ID.")
                val existing = existingByKey[spotKey(imported)]
                val currentId = if (existing != null) {
                    existing.id ?: error("Stored study spot has no ID.")
                } else {
                    val insertedId = dao.insertForImport(imported.copy(id = null, isFavorite = false))
                    if (insertedId == -1L) {
                        error("Couldn't add a study spot from the backup.")
                    }

                    insertedId.toInt().also {
                        existingByKey[spotKey(imported)] = imported.copy(id = it)
                    }
                }
                importedIds[oldId] = currentId
            }

            archive.favoriteIds.forEach { oldId ->
                dao.addFavorite(
                    AccountFavorite(accountEmail, importedIds.getValue(oldId))
                )
            }
            archive.notes.forEach { (oldId, note) ->
                dao.savePrivateNote(
                    AccountSpotNote(accountEmail, importedIds.getValue(oldId), note)
                )
            }
            archive.ratings.forEach { (oldId, rating) ->
                dao.savePrivateRating(
                    AccountSpotRating(accountEmail, importedIds.getValue(oldId), rating)
                )
            }
            archive.recentSpots.forEach { (oldId, viewedAt) ->
                dao.recordRecentSpot(
                    AccountRecentSpot(accountEmail, importedIds.getValue(oldId), viewedAt)
                )
            }
        }
        return archive.spots.size
    }

    private fun StudySpot.toJson() = JSONObject()
        .put("id", id ?: JSONObject.NULL)
        .put("name", name)
        .put("address", address)
        .put("noiseLevel", noiseLevel)
        .put("hasWifi", hasWifi)
        .put("hasElectricity", hasElectricity)
        .put("latitude", latitude)
        .put("longitude", longitude)
        .put("category", category)
        .put("description", description)
        .put("openingHours", openingHours)
        .put("rating", rating)
        .put("reviewCount", reviewCount)
        .put("weeklyHours", scheduleConverter.toDatabaseValue(weeklyHours))
        .put("hasIndoorSeating", hasIndoorSeating.jsonValue())
        .put("hasOutdoorSeating", hasOutdoorSeating.jsonValue())
        .put("isWheelchairAccessible", isWheelchairAccessible.jsonValue())
        .put("hasRestrooms", hasRestrooms.jsonValue())

    private fun Boolean?.jsonValue(): Any = this ?: JSONObject.NULL

    private fun decode(json: String): LocalDataArchive {
        val root = JSONTokener(json).nextValue() as? JSONObject
            ?: throw IllegalArgumentException("The selected file is not a StudySpot backup.")
        require(root.optInt("formatVersion", -1) == FORMAT_VERSION) {
            "This backup format isn't supported."
        }
        val spots = root.getJSONArray("spots").toStudySpots()
        require(spots.size <= MAX_SPOTS) { "The backup contains too many study spots." }
        val ids = spots.map { it.id ?: error("Backup contains a study spot without an ID.") }
        require(ids.distinct().size == ids.size) { "The backup contains duplicate spot IDs." }
        val idSet = ids.toSet()

        val favorites = root.getJSONArray("favorites").intValues()
        require(favorites.all(idSet::contains)) { "The backup contains an invalid favorite." }

        val notes = root.getJSONArray("notes").let { array ->
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                item.getInt("spotId") to item.getString("note")
            }
        }
        val ratings = root.getJSONArray("ratings").let { array ->
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                val rating = item.getInt("rating")
                require(rating in 1..5) { "The backup contains an invalid personal rating." }
                item.getInt("spotId") to rating
            }
        }
        val recentSpots = root.getJSONArray("recentSpots").let { array ->
            (0 until array.length()).map { index ->
                val item = array.getJSONObject(index)
                item.getInt("spotId") to item.getLong("viewedAt")
            }
        }
        require(notes.all { it.first in idSet } &&
            ratings.all { it.first in idSet } &&
            recentSpots.all { it.first in idSet }
        ) { "The backup contains data for a missing study spot." }

        return LocalDataArchive(spots, favorites, notes, ratings, recentSpots)
    }

    private fun JSONArray.intValues(): List<Int> =
        (0 until length()).map { getInt(it) }

    private fun JSONArray.toStudySpots(): List<StudySpot> =
        (0 until length()).map { index ->
            val item = getJSONObject(index)
            val idValue = item.opt("id")
            val id = if (idValue == null || idValue == JSONObject.NULL) {
                null
            } else {
                item.getInt("id")
            }
            val schedule = scheduleConverter.fromDatabaseValue(item.getString("weeklyHours"))
            StudySpot(
                id = id,
                name = item.getString("name").also { require(it.isNotBlank()) },
                address = item.getString("address"),
                noiseLevel = item.getString("noiseLevel"),
                hasWifi = item.getBoolean("hasWifi"),
                hasElectricity = item.getBoolean("hasElectricity"),
                latitude = item.getDouble("latitude").also { require(it.isFinite()) },
                longitude = item.getDouble("longitude").also { require(it.isFinite()) },
                isFavorite = false,
                category = item.getString("category"),
                description = item.getString("description"),
                openingHours = item.getString("openingHours"),
                rating = item.getDouble("rating").also { require(it in 0.0..5.0) },
                reviewCount = item.getInt("reviewCount").also { require(it >= 0) },
                weeklyHours = schedule,
                hasIndoorSeating = item.optionalBoolean("hasIndoorSeating"),
                hasOutdoorSeating = item.optionalBoolean("hasOutdoorSeating"),
                isWheelchairAccessible = item.optionalBoolean("isWheelchairAccessible"),
                hasRestrooms = item.optionalBoolean("hasRestrooms")
            )
        }

    private fun JSONObject.optionalBoolean(key: String): Boolean? =
        if (isNull(key)) null else getBoolean(key)

    private fun spotKey(spot: StudySpot): String =
        "${spot.name.trim().lowercase()}|${spot.address.trim().lowercase()}"

    private data class LocalDataArchive(
        val spots: List<StudySpot>,
        val favoriteIds: List<Int>,
        val notes: List<Pair<Int, String>>,
        val ratings: List<Pair<Int, Int>>,
        val recentSpots: List<Pair<Int, Long>>
    )

    companion object {
        const val FORMAT_VERSION = 1
        private const val MAX_SPOTS = 10_000
        private const val MAX_BACKUP_BYTES = 10 * 1024 * 1024

        fun writeBackup(context: Context, uri: Uri, json: String) {
            val output = context.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Couldn't open the selected location for writing.")
            output.bufferedWriter(Charsets.UTF_8).use { it.write(json) }
        }

        fun readBackup(context: Context, uri: Uri): String {
            val input = context.contentResolver.openInputStream(uri)
                ?: throw IOException("Couldn't open the selected backup.")
            input.use {
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = it.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_BACKUP_BYTES) {
                        throw IllegalArgumentException("The selected backup is too large.")
                    }
                    output.write(buffer, 0, count)
                }
                return output.toString(Charsets.UTF_8.name())
            }
        }
    }
}
