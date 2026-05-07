package com.heritage.domain.story

import com.heritage.core.model.LoopPolicy
import com.heritage.core.model.OcclusionMode
import com.heritage.core.model.PlacementMode
import com.heritage.core.model.ReenactmentConfig
import com.heritage.core.model.ReenactmentType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ParseReenactmentTimelineUseCaseTest {
    @Test
    fun parsesAuthoredTimelineRows() = runTest {
        val config = ReenactmentConfig(
            id = "reenactment",
            type = ReenactmentType.CharacterNarration,
            placementStrategy = PlacementMode.TerrainAnchor,
            modelAssetIds = listOf("model"),
            animationClipIds = listOf("idle"),
            timelineSteps = listOf("45000:gesture_left:audio:Look towards the facade."),
            loopPolicy = LoopPolicy.PlayOnce,
            occlusionMode = OcclusionMode.DepthWhenAvailable
        )

        val steps = ParseReenactmentTimelineUseCase()(config)

        assertEquals(45_000L, steps.single().offsetMs)
        assertEquals("gesture_left", steps.single().animationClipId)
        assertEquals("Look towards the facade.", steps.single().caption)
    }
}
