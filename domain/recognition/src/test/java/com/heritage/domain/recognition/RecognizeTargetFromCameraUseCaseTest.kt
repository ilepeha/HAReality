package com.heritage.domain.recognition

import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.MapPoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecognizeTargetFromCameraUseCaseTest {
    @Test
    fun returnsSuggestionWhenConfidenceIsHigh() = runTest {
        val target = sampleTarget("target_high")
        val useCase = RecognizeTargetFromCameraUseCase(
            visionRecognitionProvider = FakeVisionRecognitionProvider(
                VisionRecognitionCandidate(
                    target = target,
                    confidence = 0.9f,
                    source = VisionRecognitionSource.LocalLabelMatcher,
                    evidence = listOf("museum")
                )
            ),
            thresholds = CameraRecognitionThresholds()
        )

        val result = useCase(listOf("museum"))

        val suggestion = result as CameraRecognitionOutcome.Suggestion
        assertEquals("target_high", suggestion.target.id)
        assertEquals(0.9f, suggestion.confidence)
        assertEquals(VisionRecognitionSource.LocalLabelMatcher, suggestion.source)
        assertTrue(suggestion.reason.contains("High-confidence visual match"))
        assertTrue(suggestion.latencyMs >= 0)
    }

    @Test
    fun returnsSuggestionWhenConfidenceIsMedium() = runTest {
        val target = sampleTarget("target_soft")
        val useCase = RecognizeTargetFromCameraUseCase(
            visionRecognitionProvider = FakeVisionRecognitionProvider(
                VisionRecognitionCandidate(
                    target = target,
                    confidence = 0.55f,
                    source = VisionRecognitionSource.LocalLabelMatcher,
                    evidence = listOf("cathedral")
                )
            ),
            thresholds = CameraRecognitionThresholds()
        )

        val result = useCase(listOf("cathedral"))

        val suggestion = result as CameraRecognitionOutcome.Suggestion
        assertEquals("target_soft", suggestion.target.id)
        assertTrue(suggestion.latencyMs >= 0)
    }

    @Test
    fun returnsUnresolvedWhenConfidenceIsLow() = runTest {
        val target = sampleTarget("target_low")
        val useCase = RecognizeTargetFromCameraUseCase(
            visionRecognitionProvider = FakeVisionRecognitionProvider(
                VisionRecognitionCandidate(
                    target = target,
                    confidence = 0.2f,
                    source = VisionRecognitionSource.LocalLabelMatcher,
                    evidence = listOf("statue")
                )
            ),
            thresholds = CameraRecognitionThresholds()
        )

        val result = useCase(listOf("statue"))

        val unresolved = result as CameraRecognitionOutcome.Unresolved
        assertEquals("Confidence is too low for safe automatic routing.", unresolved.reason)
        assertTrue(unresolved.latencyMs >= 0)
    }
}

private class FakeVisionRecognitionProvider(
    private val response: VisionRecognitionCandidate?
) : VisionRecognitionProvider {
    override suspend fun recognize(input: VisionRecognitionInput): VisionRecognitionCandidate? = response
}

private fun sampleTarget(id: String) = HeritageTarget(
    id = id,
    kind = HeritageTargetKind.Building,
    displayName = "Target $id",
    subtitle = "Subtitle",
    shortDescription = "Short",
    primaryLocale = "en-GB",
    tags = listOf("test"),
    recognitionRuleIds = emptyList(),
    defaultSceneId = "scene",
    mapPoint = MapPoint(0.0, 0.0),
    externalReferenceIds = emptyList()
)
