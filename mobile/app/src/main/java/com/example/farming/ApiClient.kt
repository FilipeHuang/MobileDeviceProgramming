package com.example.farming

import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .addInterceptor(AuthInterceptor())
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build()

    private val retrofits = HashMap<String, Retrofit>()

    fun <T> create(service: String, api: Class<T>): T {
        val base: String = ApiConfig.services[service]
            ?: throw IllegalArgumentException("Unknown service: " + service)
        val retrofit = retrofits.getOrPut(service) {
            Retrofit.Builder()
                .baseUrl(base)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }
        return retrofit.create(api)
    }
}