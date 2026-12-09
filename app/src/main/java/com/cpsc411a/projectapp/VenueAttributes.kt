package com.cpsc411a.projectapp

fun StudySpot.venueAttributeLabels(): List<String> = buildList {
    hasIndoorSeating?.let { add(if (it) "Indoor seating" else "No indoor seating") }
    hasOutdoorSeating?.let { add(if (it) "Outdoor seating" else "No outdoor seating") }
    isWheelchairAccessible?.let {
        add(if (it) "Wheelchair accessible" else "Not wheelchair accessible")
    }
    hasRestrooms?.let { add(if (it) "Restrooms" else "No restrooms") }
}
