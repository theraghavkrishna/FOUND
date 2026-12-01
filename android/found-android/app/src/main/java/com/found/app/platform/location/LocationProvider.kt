package com.found.app.platform.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import androidx.core.content.ContextCompat
import com.found.app.domain.model.LocationPoint
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationProvider @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocationPoint(): LocationPoint? {
        if (!hasLocationPermission()) return null
        val loc: Location = runCatching {
            fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null).await()
                ?: fusedClient.lastLocation.await()
        }.getOrNull() ?: return null

        val label = resolveReadableLabel(loc.latitude, loc.longitude)
        return LocationPoint(
            lat = loc.latitude,
            lng = loc.longitude,
            label = label,
            accuracyMeters = loc.accuracy,
            timestampMillis = System.currentTimeMillis()
        )
    }

    fun distanceMeters(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Float {
        val results = FloatArray(1)
        Location.distanceBetween(lat1, lng1, lat2, lng2, results)
        return results[0]
    }

    @Suppress("DEPRECATION")
    private fun resolveReadableLabel(lat: Double, lng: Double): String {
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lng, 1)
            val addr = addresses?.firstOrNull()
            listOfNotNull(addr?.featureName, addr?.subLocality, addr?.locality)
                .distinct()
                .take(2)
                .joinToString(", ")
                .ifBlank { "%.4f, %.4f".format(lat, lng) }
        }.getOrElse {
            "%.4f, %.4f".format(lat, lng)
        }
    }
}
