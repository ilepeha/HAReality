package com.heritage.domain.recognition

import com.heritage.core.model.HeritageTarget

data class VisionRecognitionInput(
    val labels: List<String>
)

enum class VisionRecognitionSource {
    LocalLabelMatcher
}

data class VisionRecognitionCandidate(
    val target: HeritageTarget,
    val confidence: Float,
    val source: VisionRecognitionSource,
    val evidence: List<String>
)

interface VisionRecognitionProvider {
    suspend fun recognize(input: VisionRecognitionInput): VisionRecognitionCandidate?
}
