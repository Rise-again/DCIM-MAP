package com.mapphotoapp.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

class LocationTracker(context: Context) {
    private val appContext = context.applicationContext
    private val preferences = appContext.getSharedPreferences(
        "map_photo_location_cache",
        Context.MODE_PRIVATE
    )
    private val client = LocationServices.getFusedLocationProviderClient(context)
    private val locationManager =
        appContext.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Location? {
        val cachedLocation = getCachedLocation(maxAgeMillis = FRESH_LOCATION_MAX_AGE_MS)
        if (cachedLocation != null) return cachedLocation

        val fusedLocation = getCurrentLocationFromFused()
        if (fusedLocation != null) {
            saveLocation(fusedLocation)
            return fusedLocation
        }

        return requestCurrentLocationFromSystem()?.also(::saveLocation)
    }

    fun getSavedLocation(): Location? {
        if (!preferences.contains(KEY_LATITUDE) || !preferences.contains(KEY_LONGITUDE)) {
            return null
        }
        return Location(preferences.getString(KEY_PROVIDER, "saved") ?: "saved").apply {
            latitude = java.lang.Double.longBitsToDouble(
                preferences.getLong(KEY_LATITUDE, 0L)
            )
            longitude = java.lang.Double.longBitsToDouble(
                preferences.getLong(KEY_LONGITUDE, 0L)
            )
            time = preferences.getLong(KEY_TIME, 0L)
            val accuracy = preferences.getFloat(KEY_ACCURACY, -1f)
            if (accuracy >= 0f) {
                this.accuracy = accuracy
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(): Flow<Location> = callbackFlow {
        getCachedLocation(maxAgeMillis = Long.MAX_VALUE)?.let { location ->
            saveLocation(location)
            trySend(location)
        } ?: getSavedLocation()?.let { location ->
            trySend(location)
        }

        val fusedRequest = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            LOCATION_UPDATE_INTERVAL_MS
        )
            .setMinUpdateIntervalMillis(FASTEST_LOCATION_UPDATE_INTERVAL_MS)
            .setMinUpdateDistanceMeters(MIN_LOCATION_UPDATE_DISTANCE_METERS)
            .setWaitForAccurateLocation(false)
            .build()

        val fusedCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.locations.forEach { location ->
                    saveLocation(location)
                    trySend(location)
                }
            }
        }

        runCatching {
            client.requestLocationUpdates(
                fusedRequest,
                fusedCallback,
                Looper.getMainLooper()
            )
        }

        val systemListener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                saveLocation(location)
                trySend(location)
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit
        }

        getEnabledSystemProviders().forEach { provider ->
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    locationManager.requestLocationUpdates(
                        provider,
                        LOCATION_UPDATE_INTERVAL_MS,
                        MIN_LOCATION_UPDATE_DISTANCE_METERS,
                        appContext.mainExecutor,
                        systemListener
                    )
                } else {
                    @Suppress("DEPRECATION")
                    locationManager.requestLocationUpdates(
                        provider,
                        LOCATION_UPDATE_INTERVAL_MS,
                        MIN_LOCATION_UPDATE_DISTANCE_METERS,
                        systemListener,
                        Looper.getMainLooper()
                    )
                }
            }
        }

        awaitClose {
            runCatching { client.removeLocationUpdates(fusedCallback) }
            runCatching { locationManager.removeUpdates(systemListener) }
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCachedLocation(maxAgeMillis: Long): Location? {
        val fusedLastLocation = runCatching { client.lastLocation.await() }.getOrNull()
        val systemLastLocation = getSystemLastKnownLocation()
        return listOfNotNull(fusedLastLocation, systemLastLocation)
            .filter { isLocationFresh(it, maxAgeMillis) }
            .maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun getCurrentLocationFromFused(): Location? = suspendCancellableCoroutine { continuation ->
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .build()

        client.getCurrentLocation(request, null)
            .addOnSuccessListener { location ->
                if (continuation.isActive) {
                    continuation.resume(location)
                }
            }
            .addOnFailureListener {
                if (continuation.isActive) {
                    continuation.resume(null)
                }
            }
    }

    @SuppressLint("MissingPermission")
    private fun getSystemLastKnownLocation(): Location? {
        return getEnabledSystemProviders()
            .mapNotNull { provider -> runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull() }
            .maxByOrNull { it.time }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestCurrentLocationFromSystem(): Location? = suspendCancellableCoroutine { continuation ->
        val providers = getEnabledSystemProviders()
        if (providers.isEmpty()) {
            continuation.resume(null)
            return@suspendCancellableCoroutine
        }

        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                if (continuation.isActive) {
                    locationManager.removeUpdates(this)
                    continuation.resume(location)
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit
        }

        providers.forEach { provider ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                locationManager.requestLocationUpdates(
                    provider,
                    0L,
                    0f,
                    appContext.mainExecutor,
                    listener
                )
            } else {
                @Suppress("DEPRECATION")
                locationManager.requestLocationUpdates(
                    provider,
                    0L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }

        continuation.invokeOnCancellation {
            runCatching { locationManager.removeUpdates(listener) }
        }
    }

    private fun getEnabledSystemProviders(): List<String> {
        return listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER
        ).filter { provider ->
            runCatching { locationManager.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    private fun saveLocation(location: Location) {
        preferences.edit()
            .putLong(KEY_LATITUDE, java.lang.Double.doubleToRawLongBits(location.latitude))
            .putLong(KEY_LONGITUDE, java.lang.Double.doubleToRawLongBits(location.longitude))
            .putLong(KEY_TIME, location.time.takeIf { it > 0L } ?: System.currentTimeMillis())
            .putFloat(KEY_ACCURACY, if (location.hasAccuracy()) location.accuracy else -1f)
            .putString(KEY_PROVIDER, location.provider ?: "unknown")
            .apply()
    }

    companion object {
        private const val KEY_LATITUDE = "latitude"
        private const val KEY_LONGITUDE = "longitude"
        private const val KEY_TIME = "time"
        private const val KEY_ACCURACY = "accuracy"
        private const val KEY_PROVIDER = "provider"

        private const val LOCATION_UPDATE_INTERVAL_MS = 4_000L
        private const val FASTEST_LOCATION_UPDATE_INTERVAL_MS = 1_500L
        private const val MIN_LOCATION_UPDATE_DISTANCE_METERS = 3f
        private const val FRESH_LOCATION_MAX_AGE_MS = 2 * 60 * 1_000L
        const val PHOTO_LOCATION_MAX_AGE_MS = 10 * 60 * 1_000L

        fun isLocationFresh(location: Location, maxAgeMillis: Long): Boolean {
            if (maxAgeMillis == Long.MAX_VALUE) return true
            val locationTime = location.time
            return locationTime > 0L && System.currentTimeMillis() - locationTime <= maxAgeMillis
        }
    }
}
