package com.heritage.feature.home

import android.graphics.Rect
import kotlin.math.max

data class RankedObjectCandidate(
    val candidate: ObjectDetectionCandidate,
    val score: Float,
    val heritageHint: Boolean
)

object ObjectRecognitionRanker {
    private val heritageKeywords = setOf(
        "art",
        "artwork",
        "painting",
        "portrait",
        "frame",
        "mural",
        "fresco",
        "photo",
        "photograph",
        "monument",
        "statue",
        "sculpture",
        "building",
        "architecture",
        "church",
        "cathedral",
        "tower",
        "plaque",
        "sign",
        "coin",
        "vase",
        "book"
    )

    private val genericLabels = setOf(
        "object",
        "thing",
        "product",
        "goods",
        "item"
    )

    fun rank(candidates: List<ObjectDetectionCandidate>): List<RankedObjectCandidate> {
        val largestArea = candidates.maxOfOrNull { it.boundingBox.safeArea() }?.coerceAtLeast(1) ?: 1
        return candidates
            .map { candidate ->
                val label = candidate.label.trim().lowercase()
                val heritageHint = heritageKeywords.any { keyword -> label.contains(keyword) }
                val genericPenalty = genericLabels.any { label == it || label.contains("$it ") }
                val confidence = candidate.confidence ?: 0.45f
                val sourceBoost = when (candidate.source) {
                    "object_detection" -> 0.08f
                    "image_labeling" -> 0.03f
                    else -> 0f
                }
                val areaRatio = candidate.boundingBox.safeArea().toFloat() / largestArea.toFloat()
                val areaBoost = 0.12f * areaRatio.coerceIn(0f, 1f)
                val heritageBoost = if (heritageHint) 0.16f else 0f
                val penalty = if (genericPenalty) 0.18f else 0f
                RankedObjectCandidate(
                    candidate = candidate,
                    score = (confidence + sourceBoost + areaBoost + heritageBoost - penalty).coerceIn(0f, 1f),
                    heritageHint = heritageHint
                )
            }
            .sortedWith(
                compareByDescending<RankedObjectCandidate> { it.score }
                    .thenByDescending { it.candidate.confidence ?: 0f }
                    .thenByDescending { it.candidate.boundingBox.safeArea() }
            )
    }
}

private fun Rect?.safeArea(): Int =
    this?.let { max(0, it.width()) * max(0, it.height()) } ?: 0
