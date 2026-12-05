package com.example.farming

import retrofit2.http.GET
import retrofit2.http.Url

interface HealthApi {
    @GET
    suspend fun health(@Url url: String): Map<String, String>
}