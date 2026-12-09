package com.example.farming

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper

@SuppressLint("MissingPermission")
fun fetchLocation(
    context: Context,
    onResult: (Double, Double) -> Unit,
    onError: (String) -> Unit
) {
    val manager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
        .filter { manager.isProviderEnabled(it) }

    if (providers.isEmpty()) {
        onError("Location is turned off on this device")
        return
    }

    val last = providers
        .mapNotNull { manager.getLastKnownLocation(it) }
        .maxByOrNull { it.time }
    if (last != null) {
        onResult(last.latitude, last.longitude)
        return
    }

    val handler = Handler(Looper.getMainLooper())
    var finished = false
    val listeners = mutableListOf<LocationListener>()

    fun stopAll() {
        listeners.forEach { manager.removeUpdates(it) }
        listeners.clear()
    }

    val timeout = Runnable {
        if (!finished) {
            finished = true
            stopAll()
            onError("Could not get a location fix")
        }
    }

    providers.forEach { provider ->
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (!finished) {
                    finished = true
                    handler.removeCallbacks(timeout)
                    stopAll()
                    onResult(location.latitude, location.longitude)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}

            override fun onProviderEnabled(provider: String) {}

            override fun onProviderDisabled(provider: String) {}
        }
        listeners.add(listener)
        manager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
    }

    handler.postDelayed(timeout, 15000)
}