package com.cpsc411a.projectapp

data class StudySpotFilter(
    val query: String = "",
    val category: String? = null,
    val wifiOnly: Boolean = false,
    val outletsOnly: Boolean = false,
    val quietOnly: Boolean = false,
    val maxDistanceMiles: Double? = null,
    val minimumRating: Double? = null,
    val sortBy: StudySpotSort = StudySpotSort.NEAREST
)

enum class StudySpotSort {
    NEAREST,
    RATING,
    NAME
}

fun filterStudySpots(
    spots: List<SpotWithDistance>,
    filter: StudySpotFilter
): List<SpotWithDistance> =
    spots
        .filter {
            filter.query.isBlank() ||
                it.spot.name.contains(filter.query, ignoreCase = true) ||
                it.spot.address.contains(filter.query, ignoreCase = true) ||
                it.spot.category.contains(filter.query, ignoreCase = true) ||
                it.spot.description.contains(filter.query, ignoreCase = true)
        }
        .filter {
            filter.category == null ||
                it.spot.category.equals(filter.category, ignoreCase = true)
        }
        .filter { !filter.wifiOnly || it.spot.hasWifi }
        .filter { !filter.outletsOnly || it.spot.hasElectricity }
        .filter {
            !filter.quietOnly ||
                it.spot.noiseLevel.equals("Quiet", ignoreCase = true)
        }
        .filter {
            filter.maxDistanceMiles == null ||
                (it.distanceMiles != null && it.distanceMiles <= filter.maxDistanceMiles)
        }
        .filter { filter.minimumRating == null || it.spot.rating >= filter.minimumRating }
        .let { filtered ->
            when (filter.sortBy) {
                StudySpotSort.NEAREST ->
                    filtered.sortedWith(
                        compareBy<SpotWithDistance> { it.distanceMiles ?: Double.MAX_VALUE }
                            .thenBy { it.spot.name }
                    )
                StudySpotSort.RATING ->
                    filtered.sortedWith(
                        compareByDescending<SpotWithDistance> { it.spot.rating }
                            .thenBy { it.spot.name }
                    )
                StudySpotSort.NAME -> filtered.sortedBy { it.spot.name }
            }
        }
