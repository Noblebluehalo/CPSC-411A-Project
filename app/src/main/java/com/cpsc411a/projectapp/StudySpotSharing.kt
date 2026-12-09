package com.cpsc411a.projectapp

fun buildStudySpotShareText(spot: StudySpot): String =
    buildString {
        appendLine(spot.name)
        appendLine(spot.category)
        appendLine(spot.address)
        if (spot.description.isNotBlank()) appendLine(spot.description)
        if (spot.openingHours.isNotBlank()) appendLine(spot.openingHours)
    }.trim()
