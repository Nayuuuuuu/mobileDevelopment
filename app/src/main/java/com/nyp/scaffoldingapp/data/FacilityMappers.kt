package com.nyp.scaffoldingapp.data

import com.nyp.scaffoldingapp.data.remote.FacilityDto
import com.nyp.scaffoldingapp.models.Facility

/** Returns null for an entry that has no name or no location, so it is skipped. */
fun FacilityDto.toModel(): Facility? {
    val title = name?.takeIf { it.isNotBlank() } ?: return null
    if (latitude == 0.0 && longitude == 0.0) return null

    return Facility(
        id = id,
        name = title,
        address = address.orEmpty(),
        latitude = latitude,
        longitude = longitude,
        sports = sports.orEmpty(),
        opensAtMinute = parseMinutes(opensAt, fallback = 0),
        closesAtMinute = parseMinutes(closesAt, fallback = 24 * 60),
        bookingUrl = bookingUrl.orEmpty(),
        courts = courts.takeIf { it > 0 } ?: 4
    )
}

/** "07:30" -> 450. Missing or invalid text uses the fallback. */
private fun parseMinutes(text: String?, fallback: Int): Int {
    val parts = text?.trim()?.split(":") ?: return fallback
    val hours = parts.getOrNull(0)?.toIntOrNull() ?: return fallback
    val minutes = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return (hours * 60 + minutes).coerceIn(0, 24 * 60)
}