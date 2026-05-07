package com.heritage.feature.scanner.recognition

import android.util.Log
import javax.inject.Inject

class ScannerRecognitionTelemetry @Inject constructor() {
    fun onDecision(
        source: String,
        outcome: String,
        confidence: Float?,
        latencyMs: Long?
    ) {
        Log.d(
            "ScannerRecognition",
            "source=$source outcome=$outcome confidence=${confidence ?: -1f} latencyMs=${latencyMs ?: -1L}"
        )
    }
}
