package com.nyp.scaffoldingapp.data

import com.nyp.scaffoldingapp.data.remote.ApiClient
import com.nyp.scaffoldingapp.models.Facility

class FacilityRepository {

    private val api = ApiClient.facilityApi

    /** Downloads the facilities. Throws if the request fails. */
    suspend fun fetch(): List<Facility> = api.getFacilities().mapNotNull { it.toModel() }
}