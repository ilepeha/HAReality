package com.heritage.feature.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObjectRecognitionRankerTest {
    @Test
    fun prefersHeritageCandidateOverGenericObject() {
        val ranked = ObjectRecognitionRanker.rank(
            listOf(
                ObjectDetectionCandidate(
                    label = "object",
                    confidence = 0.72f,
                    boundingBox = null,
                    source = "image_labeling"
                ),
                ObjectDetectionCandidate(
                    label = "painting",
                    confidence = 0.58f,
                    boundingBox = null,
                    source = "image_labeling"
                )
            )
        )

        assertEquals("painting", ranked.first().candidate.label)
        assertTrue(ranked.first().heritageHint)
    }

    @Test
    fun keepsObjectDetectorCandidatesCompetitiveWhenLabelsAreSpecific() {
        val ranked = ObjectRecognitionRanker.rank(
            listOf(
                ObjectDetectionCandidate(
                    label = "book",
                    confidence = 0.48f,
                    boundingBox = null,
                    source = "object_detection"
                ),
                ObjectDetectionCandidate(
                    label = "table",
                    confidence = 0.50f,
                    boundingBox = null,
                    source = "image_labeling"
                )
            )
        )

        assertEquals("book", ranked.first().candidate.label)
    }
}
