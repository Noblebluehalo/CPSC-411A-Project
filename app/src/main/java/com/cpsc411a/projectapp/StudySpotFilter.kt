package com.cpsc411a.projectapp

data class StudySpotFilter(
    val query: String = "",
    val wifiOnly: Boolean = false,
    val outletsOnly: Boolean = false,
    val quietOnly: Boolean = false,
    val nearestFirst: Boolean = true
)

fun filterStudySpots(
    spots: List<SpotWithDistance>,
    filter: StudySpotFilter
): List<SpotWithDistance> =
    spots
        .filter {
            filter.query.isBlank() ||
                it.spot.name.contains(filter.query, ignoreCase = true) ||
                it.spot.address.contains(filter.query, ignoreCase = true)
        }
        .filter { !filter.wifiOnly || it.spot.hasWifi }
        .filter { !filter.outletsOnly || it.spot.hasElectricity }
        .filter {
            !filter.quietOnly ||
                it.spot.noiseLevel.equals("Quiet", ignoreCase = true)
        }
        .let { filtered ->
            if (filter.nearestFirst) filtered
            else filtered.sortedBy { it.spot.name }
        }
