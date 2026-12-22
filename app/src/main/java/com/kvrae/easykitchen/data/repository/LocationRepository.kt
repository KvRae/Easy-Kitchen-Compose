package com.kvrae.easykitchen.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.kvrae.easykitchen.domain.model.UserLocation
import com.kvrae.easykitchen.domain.util.UNKNOWN_CUISINE
import com.kvrae.easykitchen.domain.util.cuisineForCountryCode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

private const val GEOCODER_TIMEOUT_MS = 10_000L

interface LocationRepository {
    suspend fun getUserLocation(): Result<UserLocation>
    fun hasLocationPermission(): Boolean
}

class LocationRepositoryImpl(
    private val context: Context
) : LocationRepository {

    private val fusedLocationClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context)

    override suspend fun getUserLocation(): Result<UserLocation> {
        return try {
            if (!hasLocationPermission()) {
                // Without permission, we can't resolve location — return unknown so UI can gracefully fallback
                return Result.success(getDefaultLocation())
            }

            val address = getCurrentLocation()?.let { getAddress(it) }
            Result.success(
                UserLocation(
                    country = address?.countryName ?: UNKNOWN_CUISINE,
                    // The code, unlike the name, doesn't depend on the device language
                    cuisineArea = cuisineForCountryCode(address?.countryCode)
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Any error: return unknown so we don't force an incorrect area
            Result.success(getDefaultLocation())
        }
    }

    override fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    private suspend fun getCurrentLocation(): Location? =
        suspendCancellableCoroutine { continuation ->
            try {
                if (!hasLocationPermission()) {
                    continuation.resume(null)
                    return@suspendCancellableCoroutine
                }

                val cancellationTokenSource = CancellationTokenSource()

                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cancellationTokenSource.token
                ).addOnSuccessListener { location ->
                    continuation.resume(location)
                }.addOnFailureListener {
                    continuation.resume(null)
                }

                continuation.invokeOnCancellation {
                    cancellationTokenSource.cancel()
                }
            } catch (e: SecurityException) {
                continuation.resume(null)
            }
        }

    private suspend fun getAddress(location: Location): Address? {
        val geocoder = Geocoder(context, Locale.getDefault())
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            return withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(location.latitude, location.longitude, 1)?.firstOrNull()
            }
        }
        // The answer arrives in a callback, so wait for it
        return withTimeoutOrNull(GEOCODER_TIMEOUT_MS) {
            suspendCancellableCoroutine { continuation ->
                geocoder.getFromLocation(
                    location.latitude,
                    location.longitude,
                    1,
                    object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) =
                            continuation.resume(addresses.firstOrNull())

                        override fun onError(errorMessage: String?) = continuation.resume(null)
                    }
                )
            }
        }
    }

    private fun getDefaultLocation(): UserLocation {
        // Represent unknown location; UI will avoid misleading filters
        return UserLocation(
            country = UNKNOWN_CUISINE,
            cuisineArea = UNKNOWN_CUISINE
        )
    }
}

