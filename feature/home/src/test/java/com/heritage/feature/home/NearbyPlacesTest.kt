package com.heritage.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NearbyPlacesTest {
    @Test
    fun nearbyPlacesRequiresDeviceLocation() {
        assertEquals(emptyList<NearbyPlace>(), nearbyPlaces(location = null, radiusKm = 5.0))
    }

    @Test
    fun nearbyPlacesAreCalculatedFromProvidedLocation() {
        val places = nearbyPlacesForCoordinates(
            latitude = 43.2141,
            longitude = 27.9147,
            radiusKm = 5.0
        )

        assertTrue(places.any { it.name == "Dormition of the Mother of God Cathedral" })
        assertTrue(places.all { it.distanceKm <= 5.0 })
    }
}
