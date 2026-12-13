package com.example.farming

object ApiConfig {
    // 10.0.2.2 is the Android emulator's alias for the computer running Docker.
    // For a physical phone connected by USB, change it to "localhost" and run adb-reverse.bat.
    private const val HOST = "10.0.2.2"

    val services: Map<String, String> = linkedMapOf(
        "users" to "http://$HOST:8001/",
        "content" to "http://$HOST:8002/",
        "social" to "http://$HOST:8003/",
        "notifications" to "http://$HOST:8004/",
        "messaging" to "http://$HOST:8005/",
        "farming" to "http://$HOST:8006/"
    )
}