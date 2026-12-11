package com.edutrack.data.datasource

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.edutrack.domain.model.Coordinates
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LocationDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val fusedLocationClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    suspend fun getCurrentLocation(): Coordinates? {
        val fineGranted = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarseGranted = hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!fineGranted && !coarseGranted) return null

        return try {
            val cancellationTokenSource = CancellationTokenSource()
            try {
                // Si el usuario solo concedió ubicación aproximada, pedir alta precisión
                // haría fallar la petición con SecurityException.
                val priority = if (fineGranted) {
                    Priority.PRIORITY_HIGH_ACCURACY
                } else {
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY
                }
                // No dejamos la UI indefinidamente en "Obteniendo ubicación..."
                // si el proveedor no responde.
                val location = withTimeoutOrNull(15_000L) {
                    fusedLocationClient
                        .getCurrentLocation(priority, cancellationTokenSource.token)
                        .await()
                }
                location?.let { Coordinates(it.latitude, it.longitude) }
            } finally {
                cancellationTokenSource.cancel()
            }
        } catch (e: SecurityException) {
            null
        } catch (e: Exception) {
            null
        }
    }

    private fun hasPermission(permission: String): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            permission
        ) == PackageManager.PERMISSION_GRANTED
    }
}
