package com.nyp.scaffoldingapp.data.remote

import retrofit2.http.GET

interface ProgressApi {
    @GET("progress")
    suspend fun getSettings(): ProgressSettingsDto
}

/** Every field is optional: anything missing or invalid falls back to the defaults (see ProgressMappers.kt). */
data class ProgressSettingsDto(
    val weeklyTarget: Int = 0,
    val fullWeekSessions: Int = 0,
    val groups: List<String>? = null,
    val muscleGroups: Map<String, String>? = null
)