package com.heritage.domain.recognition

import com.heritage.core.model.HeritageTarget
import javax.inject.Inject
import kotlin.system.measureTimeMillis

sealed interface CameraRecognitionOutcome {
    data class Suggestion(
        val target: HeritageTarget,
        val confidence: Float,
        val source: VisionRecognitionSource,
        val reason: String,
        val latencyMs: Long
    ) : CameraRecognitionOutcome

    data class Unresolved(
        val reason: String,
        val latencyMs: Long
    ) : CameraRecognitionOutcome
}

class RecognizeTargetFromCameraUseCase @Inject constructor(
    private val visionRecognitionProvider: VisionRecognitionProvider,
    private val thresholds: CameraRecognitionThresholds
) {
    suspend operator fun invoke(labels: List<String>): CameraRecognitionOutcome {
        if (labels.isEmpty()) return CameraRecognitionOutcome.Unresolved(
            reason = "No visual labels received from camera.",
            latencyMs = 0
        )
        var candidate: VisionRecognitionCandidate? = null
        val latencyMs = measureTimeMillis {
            candidate = visionRecognitionProvider.recognize(VisionRecognitionInput(labels))
        }
        val resolvedCandidate = candidate ?: return CameraRecognitionOutcome.Unresolved(
            reason = "No target candidate matched these labels.",
            latencyMs = latencyMs
        )

        return when {
            resolvedCandidate.confidence >= thresholds.strongMatchThreshold -> CameraRecognitionOutcome.Suggestion(
                target = resolvedCandidate.target,
                confidence = resolvedCandidate.confidence,
                source = resolvedCandidate.source,
                reason = "High-confidence visual match. Confirm with QR, image anchor, or manual selection.",
                latencyMs = latencyMs
            )

            resolvedCandidate.confidence >= thresholds.softMatchThreshold -> CameraRecognitionOutcome.Suggestion(
                target = resolvedCandidate.target,
                confidence = resolvedCandidate.confidence,
                source = resolvedCandidate.source,
                reason = "Confidence is moderate. Confirm with QR or better framing.",
                latencyMs = latencyMs
            )

            else -> CameraRecognitionOutcome.Unresolved(
                reason = "Confidence is too low for safe automatic routing.",
                latencyMs = latencyMs
            )
        }
    }

}
