package com.example.farming

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

class HealthViewModel : ViewModel() {

    var results by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val api: HealthApi = Retrofit.Builder()
        .baseUrl("http://localhost:8001/")
        .client(client)
        .addConverterFactory(GsonConverterFactory.create())
        .build()
        .create(HealthApi::class.java)

    fun check() {
        viewModelScope.launch {
            val out = LinkedHashMap<String, String>()
            for (entry in ApiConfig.services.entries) {
                val name: String = entry.key
                val base: String = entry.value
                out[name] = try {
                    api.health(base + "health")["status"] ?: "no status"
                } catch (e: Exception) {
                    "FAILED: " + e.javaClass.simpleName + " " + (e.message ?: "")
                }
                results = LinkedHashMap(out)
            }
        }
    }
}