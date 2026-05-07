package com.heritage.domain.recognition

data class CameraRecognitionThresholds(
    val strongMatchThreshold: Float = 0.72f,
    val softMatchThreshold: Float = 0.5f
)
