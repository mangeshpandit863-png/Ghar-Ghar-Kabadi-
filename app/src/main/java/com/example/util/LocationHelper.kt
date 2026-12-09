package com.example.util

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

data class GpsCoordinates(
    val latitude: Double,
    val longitude: Double
)

@SuppressLint("MissingPermission")
suspend fun fetchCurrentGpsLocation(context: Context): GpsCoordinates? {
    val fusedClient = LocationServices.getFusedLocationProviderClient(context)
    val freshLocation = suspendCancellableCoroutine<Location?> { cont ->
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }
        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
            .addOnSuccessListener { loc ->
                if (cont.isActive) cont.resume(loc)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
    }
    if (freshLocation != null) {
        return GpsCoordinates(freshLocation.latitude, freshLocation.longitude)
    }

    val lastKnown = suspendCancellableCoroutine<Location?> { cont ->
        fusedClient.lastLocation
            .addOnSuccessListener { loc ->
                if (cont.isActive) cont.resume(loc)
            }
            .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
            }
    }
    return lastKnown?.let { GpsCoordinates(it.latitude, it.longitude) }
}
