package com.fannimowathaq.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.tasks.await

/**
 * Thin wrapper around FusedLocationProviderClient. Callers must already hold
 * ACCESS_FINE_LOCATION (or ACCESS_COARSE_LOCATION) — request it via a Compose
 * permission launcher before calling this, otherwise it returns null.
 */
object LocationProvider {

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
        return fine == PackageManager.PERMISSION_GRANTED || coarse == PackageManager.PERMISSION_GRANTED
    }

    /** Returns (latitude, longitude) of the device's last known location, or null if unavailable/denied. */
    suspend fun getCurrentLatLng(context: Context): Pair<Double, Double>? {
        if (!hasLocationPermission(context)) return null
        return try {
            val client = LocationServices.getFusedLocationProviderClient(context)
            val location = client.lastLocation.await() ?: return null
            location.latitude to location.longitude
        } catch (e: Exception) {
            null
        }
    }
}
