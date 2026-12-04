package com.nyp.scaffoldingapp.data.remote

import retrofit2.http.GET

interface FacilityApi {
    // Change "facilities" to your endpoint's path, or use "/" if the whole mock lives at the base URL
    @GET("facilities")
    suspend fun getFacilities(): List<FacilityDto>
}

/**
 * Nullable on purpose: Gson leaves a field null/0 if the JSON omits it,
 * and the mapper skips any entry that is unusable (see FacilityMappers.kt).
 * Hours are "HH:mm" strings, e.g. "07:00" and "22:00"; use "00:00" to "24:00" for open 24 hours.
 */
data class FacilityDto(
    val id: Int = 0,
    val name: String? = null,
    val address: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val sports: List<String>? = null,
    val opensAt: String? = null,
    val closesAt: String? = null,
    val bookingUrl: String? = null,
    val courts: Int = 0           // optional; the app uses 4 if missing
)