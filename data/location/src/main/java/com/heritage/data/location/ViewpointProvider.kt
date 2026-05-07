package com.heritage.data.location

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import com.heritage.core.model.Viewpoint
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

sealed interface ViewpointResult {
    data class Available(
        val viewpoint: Viewpoint,
        val locationAgeMillis: Long,
        val headingAgeMillis: Long?
    ) : ViewpointResult

    data class Unavailable(val reason: String) : ViewpointResult
}

interface ViewpointProvider {
    suspend fun currentViewpoint(
        maxLocationAgeMillis: Long = DEFAULT_MAX_LOCATION_AGE_MILLIS,
        maxHorizontalAccuracyMeters: Double = DEFAULT_MAX_HORIZONTAL_ACCURACY_METRES
    ): ViewpointResult

    companion object {
        const val DEFAULT_MAX_LOCATION_AGE_MILLIS = 2 * 60 * 1000L
        const val DEFAULT_MAX_HORIZONTAL_ACCURACY_METRES = 50.0
    }
}

@Singleton
class AndroidViewpointProvider @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ViewpointProvider {
    override suspend fun currentViewpoint(
        maxLocationAgeMillis: Long,
        maxHorizontalAccuracyMeters: Double
    ): ViewpointResult = withContext(Dispatchers.Default) {
        if (context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            return@withContext ViewpointResult.Unavailable("Fine location permission is required for geospatial matching.")
        }

        val manager = context.getSystemService(LocationManager::class.java)
            ?: return@withContext ViewpointResult.Unavailable("Location services are unavailable.")
        val location = manager.bestLastKnownLocation()
            ?.takeIf { it.isFreshEnough(maxLocationAgeMillis, maxHorizontalAccuracyMeters) }
            ?: manager.requestFreshLocation()
            ?: return@withContext ViewpointResult.Unavailable("No recent device location is available yet.")
        val ageMillis = location.ageMillis()
        val accuracy = if (location.hasAccuracy()) location.accuracy.toDouble() else null

        if (ageMillis > maxLocationAgeMillis) {
            return@withContext ViewpointResult.Unavailable("The last location is stale. Move outdoors and try again.")
        }
        if (accuracy != null && accuracy > maxHorizontalAccuracyMeters) {
            return@withContext ViewpointResult.Unavailable("Location accuracy is too weak for geospatial matching.")
        }

        ViewpointResult.Available(
            viewpoint = Viewpoint(
                latitude = location.latitude,
                longitude = location.longitude,
                headingDegrees = location.bearingDegreesOrNull(),
                horizontalAccuracyMeters = accuracy
            ),
            locationAgeMillis = ageMillis,
            headingAgeMillis = if (location.hasBearing()) ageMillis else null
        )
    }

    private fun LocationManager.bestLastKnownLocation(): Location? =
        try {
            getProviders(true)
                .mapNotNull { provider -> runCatching { getLastKnownLocation(provider) }.getOrNull() }
                .maxByOrNull { it.elapsedRealtimeNanos }
        } catch (_: SecurityException) {
            null
        }

    private suspend fun LocationManager.requestFreshLocation(): Location? =
        withTimeoutOrNull(FRESH_LOCATION_TIMEOUT_MILLIS) {
            val provider = bestEnabledProvider() ?: return@withTimeoutOrNull null
            suspendCancellableCoroutine { continuation ->
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        val cancellationSignal = CancellationSignal()
                        continuation.invokeOnCancellation { cancellationSignal.cancel() }
                        getCurrentLocation(
                            provider,
                            cancellationSignal,
                            context.mainExecutor
                        ) { location ->
                            if (continuation.isActive) continuation.resume(location)
                        }
                    } else {
                        val listener = object : LocationListener {
                            override fun onLocationChanged(location: Location) {
                                removeUpdates(this)
                                if (continuation.isActive) continuation.resume(location)
                            }

                            @Deprecated("Deprecated platform callback")
                            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                            override fun onProviderEnabled(provider: String) = Unit
                            override fun onProviderDisabled(provider: String) {
                                removeUpdates(this)
                                if (continuation.isActive) continuation.resume(null)
                            }
                        }
                        continuation.invokeOnCancellation { runCatching { removeUpdates(listener) } }
                        requestSingleUpdate(provider, listener, Looper.getMainLooper())
                    }
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                } catch (_: IllegalArgumentException) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }

    private fun LocationManager.bestEnabledProvider(): String? =
        when {
            isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> getProviders(true).firstOrNull()
        }

    private fun Location.ageMillis(): Long =
        ((SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / 1_000_000L).coerceAtLeast(0L)

    private fun Location.isFreshEnough(maxAgeMillis: Long, maxHorizontalAccuracyMeters: Double): Boolean {
        val accuracy = if (hasAccuracy()) accuracy.toDouble() else null
        return ageMillis() <= maxAgeMillis && (accuracy == null || accuracy <= maxHorizontalAccuracyMeters)
    }

    private fun Location.bearingDegreesOrNull(): Float? =
        if (hasBearing()) bearing.normalizeDegrees() else null

    private fun Float.normalizeDegrees(): Float =
        ((this % 360f) + 360f) % 360f
}

private const val FRESH_LOCATION_TIMEOUT_MILLIS = 8_000L

@Module
@InstallIn(SingletonComponent::class)
abstract class LocationDataModule {
    @Binds
    abstract fun bindViewpointProvider(provider: AndroidViewpointProvider): ViewpointProvider
}
