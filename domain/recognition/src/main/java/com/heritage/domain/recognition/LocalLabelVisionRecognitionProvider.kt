package com.heritage.domain.recognition

import javax.inject.Inject

class LocalLabelVisionRecognitionProvider @Inject constructor(
    private val resolveTargetFromVisualLabelsUseCase: ResolveTargetFromVisualLabelsUseCase
) : VisionRecognitionProvider {
    override suspend fun recognize(input: VisionRecognitionInput): VisionRecognitionCandidate? {
        val match = resolveTargetFromVisualLabelsUseCase(input.labels) ?: return null
        return VisionRecognitionCandidate(
            target = match.target,
            confidence = match.score,
            source = VisionRecognitionSource.LocalLabelMatcher,
            evidence = input.labels
        )
    }
}
