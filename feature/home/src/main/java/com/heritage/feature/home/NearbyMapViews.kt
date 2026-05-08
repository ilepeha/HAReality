package com.heritage.feature.home

import android.content.pm.PackageManager
import android.location.Location
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import java.util.Locale

data class NearbyPlace(
    val id: String,
    val name: String,
    val description: String,
    val distanceKm: Double,
    val latitude: Double,
    val longitude: Double,
    val distance: String
)

private data class LandmarkSeed(
    val id: String,
    val name: String,
    val description: String,
    val latLng: LatLng
)

private val curatedNearbyCatalog = listOf(
    LandmarkSeed("n1", "Varna Archaeological Museum", "Museum", LatLng(43.2081, 27.9161)),
    LandmarkSeed("n2", "Dormition of the Mother of God Cathedral", "Cathedral", LatLng(43.2116, 27.9156)),
    LandmarkSeed("n3", "Roman Thermae Varna", "Ancient baths", LatLng(43.2045, 27.9233)),
    LandmarkSeed("n4", "Sea Garden Varna", "City park", LatLng(43.2136, 27.9481)),
    LandmarkSeed("n5", "Dolphinarium Varna", "Marine attraction", LatLng(43.2179, 27.9647)),
    LandmarkSeed("n6", "Aladzha Monastery", "Rock monastery", LatLng(43.2736, 28.0083)),
    LandmarkSeed("n7", "Varna Retro Museum", "Retro collection", LatLng(43.2186, 27.8929)),
    LandmarkSeed("n8", "Naval Museum Varna", "Naval history", LatLng(43.2048, 27.9313))
)

fun nearbyPlaces(
    location: Location?,
    radiusKm: Double,
    maxItems: Int? = null
): List<NearbyPlace> {
    val reference = location ?: return emptyList()
    return nearbyPlacesForCoordinates(
        latitude = reference.latitude,
        longitude = reference.longitude,
        radiusKm = radiusKm,
        maxItems = maxItems
    )
}

internal fun nearbyPlacesForCoordinates(
    latitude: Double,
    longitude: Double,
    radiusKm: Double,
    maxItems: Int? = null
): List<NearbyPlace> {
    val catalogCenter = LatLng(43.2081, 27.9161)
    val distanceToCatalogCenterKm = distanceKm(latitude, longitude, catalogCenter.latitude, catalogCenter.longitude)
    if (distanceToCatalogCenterKm > CURATED_NEARBY_COVERAGE_RADIUS_KM) {
        return emptyList()
    }
    val nearby = curatedNearbyCatalog.map { seed ->
        val distanceKm = distanceKm(latitude, longitude, seed.latLng.latitude, seed.latLng.longitude)
        Triple(seed, distanceKm, formatDistance(distanceKm))
    }
        .filter { (_, km, _) -> km <= radiusKm }
        .sortedBy { (_, km, _) -> km }
        .map { (seed, km, prettyDistance) ->
            NearbyPlace(
                id = seed.id,
                name = seed.name,
                description = seed.description,
                distanceKm = km,
                latitude = seed.latLng.latitude,
                longitude = seed.latLng.longitude,
                distance = prettyDistance
            )
        }
    return if (maxItems != null) nearby.take(maxItems) else nearby
}

private fun distanceKm(fromLat: Double, fromLon: Double, toLat: Double, toLon: Double): Double {
    val earthRadiusKm = 6371.0088
    val fromLatRad = Math.toRadians(fromLat)
    val toLatRad = Math.toRadians(toLat)
    val deltaLatRad = Math.toRadians(toLat - fromLat)
    val deltaLonRad = Math.toRadians(toLon - fromLon)
    val a = sin(deltaLatRad / 2) * sin(deltaLatRad / 2) +
        cos(fromLatRad) * cos(toLatRad) * sin(deltaLonRad / 2) * sin(deltaLonRad / 2)
    val c = 2 * asin(min(1.0, sqrt(a)))
    return earthRadiusKm * c
}

private fun formatDistance(km: Double): String {
    if (km < 1.0) return "${(km * 1000).toInt()} m"
    return String.format(Locale.UK, "%.1f km", km)
}

private const val CURATED_NEARBY_COVERAGE_RADIUS_KM = 80.0

@Composable
fun rememberMapsApiConfigured(): Boolean {
    val context = LocalContext.current
    return remember(context.packageName) {
        try {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA
            )
            appInfo.metaData?.getString("com.google.android.geo.API_KEY").orEmpty().trim().isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
private fun NearbyMapUnavailableFallback(message: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .background(
                Brush.linearGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun NearbyPlacesGoogleMap(
    modifier: Modifier = Modifier,
    location: Location?,
    places: List<NearbyPlace>,
    hasLocationPermission: Boolean,
    gestureInteractionEnabled: Boolean,
    contentPaddingBottomDp: Float = 0f,
    selectedPlaceId: String? = null,
    onPlaceSelected: (NearbyPlace) -> Unit = {}
) {
    val configured = rememberMapsApiConfigured()
    if (!configured) {
        NearbyMapUnavailableFallback(
            message = "Add HERITAGE_MAPS_API_KEY when building so Google Maps can load tiles.",
            modifier = modifier
        )
        return
    }

    if (!hasLocationPermission && places.isEmpty()) {
        NearbyMapUnavailableFallback(
            message = "Location access is needed to show nearby places.",
            modifier = modifier
        )
        return
    }

    if (location == null && places.isEmpty()) {
        NearbyMapUnavailableFallback(
            message = "Waiting for a recent location fix to show nearby places.",
            modifier = modifier
        )
        return
    }

    val center = remember(location, places) {
        location?.let { LatLng(it.latitude, it.longitude) }
            ?: places.firstOrNull()?.let { LatLng(it.latitude, it.longitude) }
            ?: LatLng(42.6977, 23.3219)
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(center, 14f)
    }

    val uiSettings = remember(gestureInteractionEnabled) {
        MapUiSettings(
            zoomControlsEnabled = false,
            compassEnabled = gestureInteractionEnabled,
            myLocationButtonEnabled = gestureInteractionEnabled && hasLocationPermission,
            mapToolbarEnabled = false,
            scrollGesturesEnabled = gestureInteractionEnabled,
            zoomGesturesEnabled = gestureInteractionEnabled,
            tiltGesturesEnabled = gestureInteractionEnabled,
            rotationGesturesEnabled = gestureInteractionEnabled
        )
    }

    GoogleMap(
        modifier = modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        properties = MapProperties(
            isMyLocationEnabled = hasLocationPermission && gestureInteractionEnabled,
            isBuildingEnabled = true
        ),
        uiSettings = uiSettings,
        contentPadding = PaddingValues(bottom = contentPaddingBottomDp.dp)
    ) {
        places.forEach { place ->
            key(place.id) {
                val latLng = LatLng(place.latitude, place.longitude)
                val isSelected = place.id == selectedPlaceId
                Marker(
                    state = rememberUpdatedMarkerState(position = latLng),
                    title = place.name,
                    snippet = "${place.description} • ${place.distance}",
                    icon = BitmapDescriptorFactory.defaultMarker(
                        if (isSelected) BitmapDescriptorFactory.HUE_GREEN else BitmapDescriptorFactory.HUE_ORANGE
                    ),
                    onClick = {
                        onPlaceSelected(place)
                        true
                    }
                )
            }
        }
    }

    LaunchedEffect(center, gestureInteractionEnabled) {
        if (!gestureInteractionEnabled) {
            cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(center, 14f))
        }
    }

    LaunchedEffect(selectedPlaceId, places) {
        if (!gestureInteractionEnabled) return@LaunchedEffect
        val selected = places.firstOrNull { it.id == selectedPlaceId } ?: return@LaunchedEffect
        cameraPositionState.animate(
            CameraUpdateFactory.newLatLngZoom(
                LatLng(selected.latitude, selected.longitude),
                14.8f
            )
        )
    }
}
