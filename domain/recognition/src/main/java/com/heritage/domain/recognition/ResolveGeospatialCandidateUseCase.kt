package com.heritage.domain.recognition

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.GeospatialSiteRule
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.RecognitionRuleType
import com.heritage.core.model.Viewpoint
import javax.inject.Inject
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

data class GeospatialCandidate(
    val target: HeritageTarget,
    val rule: RecognitionRule,
    val distanceMeters: Double,
    val headingDeltaDegrees: Float?,
    val confidence: Float
)

sealed interface GeospatialCandidateResult {
    data class Resolved(val candidate: GeospatialCandidate) : GeospatialCandidateResult
    data class Weak(val candidates: List<GeospatialCandidate>, val reason: String) : GeospatialCandidateResult
    data class Unavailable(val reason: String) : GeospatialCandidateResult
}

class ResolveGeospatialCandidateUseCase @Inject constructor(
    private val contentRepository: DomainContentRepository
) {
    suspend operator fun invoke(viewpoint: Viewpoint): GeospatialCandidateResult {
        val rules = contentRepository.getRecognitionRulesByType(RecognitionRuleType.GeospatialSite.name)
        if (rules.isEmpty()) return GeospatialCandidateResult.Unavailable("No authored geospatial sites are available.")

        val candidates = rules.mapNotNull { rule ->
            val site = rule.geospatialSiteRule ?: return@mapNotNull null
            val target = contentRepository.getTarget(rule.targetId) ?: return@mapNotNull null
            val distance = distanceMeters(viewpoint.latitude, viewpoint.longitude, site.latitude, site.longitude)
            if (distance > site.radiusMeters) return@mapNotNull null
            val headingDelta = viewpoint.headingDegrees?.let {
                headingDeltaDegrees(it, site.headingCentreDegrees)
            }
            val confidence = confidence(site, distance, headingDelta)
            GeospatialCandidate(target, rule, distance, headingDelta, confidence)
        }.sortedByDescending { it.confidence }

        if (candidates.isEmpty()) {
            return GeospatialCandidateResult.Weak(emptyList(), "No authored site matched the current location radius.")
        }

        val best = candidates.first()
        return if (best.confidence >= STRONG_CONFIDENCE) {
            GeospatialCandidateResult.Resolved(best)
        } else {
            GeospatialCandidateResult.Weak(candidates, "Location or heading confidence is weak. Choose a target manually.")
        }
    }

    private fun confidence(
        site: GeospatialSiteRule,
        distanceMeters: Double,
        headingDeltaDegrees: Float?
    ): Float {
        val distanceScore = (1.0 - min(distanceMeters / site.radiusMeters, 1.0)).toFloat()
        val headingCentre = site.headingCentreDegrees
        val headingTolerance = site.headingToleranceDegrees
        val headingScore = when {
            headingCentre == null || headingTolerance == null -> 1f
            headingDeltaDegrees == null -> 0.45f
            else -> (1f - min(headingDeltaDegrees / headingTolerance, 1f))
        }
        val rawConfidence = (distanceScore * 0.65f) + (headingScore * 0.35f)
        return when {
            headingCentre == null || headingTolerance == null -> rawConfidence
            headingDeltaDegrees == null -> min(rawConfidence, MISSING_HEADING_CONFIDENCE_CAP)
            headingDeltaDegrees > headingTolerance -> min(rawConfidence, OUTSIDE_VIEWPOINT_CONFIDENCE_CAP)
            else -> rawConfidence
        }
    }

    private fun headingDeltaDegrees(actual: Float, centre: Float?): Float {
        if (centre == null) return 0f
        val delta = ((actual - centre + 540f) % 360f) - 180f
        return kotlin.math.abs(delta)
    }

    private fun distanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Double {
        val earthRadius = 6_371_000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)
        val a = sin(dLat / 2).pow(2.0) + cos(rLat1) * cos(rLat2) * sin(dLon / 2).pow(2.0)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadius * c
    }

    private companion object {
        const val STRONG_CONFIDENCE = 0.62f
        const val MISSING_HEADING_CONFIDENCE_CAP = 0.58f
        const val OUTSIDE_VIEWPOINT_CONFIDENCE_CAP = 0.55f
    }
}
