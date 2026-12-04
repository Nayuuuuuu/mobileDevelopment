package com.nyp.scaffoldingapp.data.remote

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

interface ExerciseApi {
    @GET("/")
    suspend fun getExercises(): List<ExerciseDto>
}

object ApiClient {
    // Exercises (friend's MockAPI project)
    private const val BASE_URL = "https://lelys0.mockapi.dog/"

    // Facilities and progress (your MockAPI project).
    // Must end with "/" and have no path: the paths are in FacilityApi ("facilities") and ProgressApi ("progress").
    private const val MY_BASE_URL = "https://rhy7go.mockapi.dog/"

    // Timeouts: a slow server fails with a message instead of hanging forever
    private val okHttp = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .build()

    val exerciseApi: ExerciseApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ExerciseApi::class.java)
    }

    val facilityApi: FacilityApi by lazy {
        Retrofit.Builder()
            .baseUrl(MY_BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FacilityApi::class.java)
    }

    val progressApi: ProgressApi by lazy {
        Retrofit.Builder()
            .baseUrl(MY_BASE_URL)
            .client(okHttp)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ProgressApi::class.java)
    }
}