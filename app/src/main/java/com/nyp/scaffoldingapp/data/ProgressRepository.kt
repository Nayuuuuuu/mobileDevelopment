package com.nyp.scaffoldingapp.data

import com.nyp.scaffoldingapp.data.remote.ApiClient
import com.nyp.scaffoldingapp.models.ProgressSettings

class ProgressRepository {

    /** Downloads the progress settings from MockAPI. Throws if the request fails. */
    suspend fun fetchSettings(): ProgressSettings = ApiClient.progressApi.getSettings().toModel()

}