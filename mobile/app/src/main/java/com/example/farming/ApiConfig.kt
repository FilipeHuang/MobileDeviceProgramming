package com.example.farming

object ApiConfig {
    private const val HOST = "localhost"

    val services: Map<String, String> = linkedMapOf(
        "users" to "http://$HOST:8001/",
        "content" to "http://$HOST:8002/",
        "social" to "http://$HOST:8003/",
        "notifications" to "http://$HOST:8004/",
        "messaging" to "http://$HOST:8005/",
        "farming" to "http://$HOST:8006/"
    )
}