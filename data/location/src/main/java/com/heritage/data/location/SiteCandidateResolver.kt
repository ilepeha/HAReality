package com.heritage.data.location

import com.heritage.core.model.HeritageTarget

data class ViewpointHint(
    val latitude: Double,
    val longitude: Double,
    val headingDegrees: Float?
)

interface SiteCandidateResolver {
    suspend fun nearbyAuthoredTargets(viewpointHint: ViewpointHint): List<HeritageTarget>
}
