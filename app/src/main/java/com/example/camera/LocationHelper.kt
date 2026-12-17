package com.example.camera

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs

data class GpsLocationResult(
    val addressLabel: String,
    val coordinatesLabel: String
)

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): GpsLocationResult? {
        val fusedClient = LocationServices.getFusedLocationProviderClient(context)

        val freshLocation: Location? = withTimeoutOrNull(6500L) {
            suspendCancellableCoroutine { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }
                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            }
        }

        val location = freshLocation ?: withTimeoutOrNull(2500L) {
            suspendCancellableCoroutine<Location?> { cont ->
                fusedClient.lastLocation
                    .addOnSuccessListener { loc -> if (cont.isActive) cont.resume(loc) }
                    .addOnFailureListener { if (cont.isActive) cont.resume(null) }
            }
        } ?: return null

        val latDir = if (location.latitude >= 0) "N" else "S"
        val lonDir = if (location.longitude >= 0) "E" else "W"
        val coords = String.format(
            Locale.US,
            "%.4f° %s, %.4f° %s",
            abs(location.latitude),
            latDir,
            abs(location.longitude),
            lonDir
        )

        val address = resolveAddress(context, location.latitude, location.longitude)
            ?: coords

        return GpsLocationResult(
            addressLabel = address,
            coordinatesLabel = coords
        )
    }

    @Suppress("DEPRECATION")
    private suspend fun resolveAddress(
        context: Context,
        latitude: Double,
        longitude: Double
    ): String? = withContext(Dispatchers.IO) {
        if (!Geocoder.isPresent()) return@withContext null
        val geocoder = Geocoder(context, Locale("id", "ID"))
        runCatching {
            val address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(latitude, longitude, 1) { list ->
                        if (cont.isActive) cont.resume(list.firstOrNull())
                    }
                }
            } else {
                geocoder.getFromLocation(latitude, longitude, 1)?.firstOrNull()
            }
            if (address != null) {
                val parts = listOfNotNull(
                    address.subLocality?.takeIf { it.isNotBlank() } ?: address.thoroughfare?.takeIf { it.isNotBlank() },
                    address.locality?.takeIf { it.isNotBlank() } ?: address.subAdminArea?.takeIf { it.isNotBlank() },
                    address.adminArea?.takeIf { it.isNotBlank() } ?: address.countryName?.takeIf { it.isNotBlank() }
                ).distinct()
                if (parts.isNotEmpty()) parts.joinToString(", ") else address.getAddressLine(0)
            } else {
                null
            }
        }.getOrNull()
    }
}
