package com.heritage.feature.home

import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.MapPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchUiStateTest {
    @Test
    fun blankQueryShowsAuthoredTargetsAndFeatureDestinations() {
        val state = GlobalSearchUiState(targets = listOf(sampleTarget()))

        val results = state.results

        assertTrue(results.any { it.title == "Alexander Nevsky Cathedral" })
        assertTrue(results.any { it.destination == GlobalSearchDestination.Camera })
        assertTrue(results.any { it.destination == GlobalSearchDestination.Chat })
    }

    @Test
    fun queryFiltersTargetsByNameSubtitleDescriptionAndTags() {
        val state = GlobalSearchUiState(
            query = "sofia cathedral",
            targets = listOf(sampleTarget())
        )

        val result = state.results.first()

        assertEquals("building_alexander_nevsky_cathedral", result.targetId)
        assertEquals(GlobalSearchDestination.Story, result.destination)
    }

    @Test
    fun queryFindsFeatureDestinations() {
        val state = GlobalSearchUiState(query = "saved bookmarks")

        val result = state.results.first()

        assertEquals(GlobalSearchDestination.Saved, result.destination)
    }

    private fun sampleTarget() = HeritageTarget(
        id = "building_alexander_nevsky_cathedral",
        kind = HeritageTargetKind.Building,
        displayName = "Alexander Nevsky Cathedral",
        subtitle = "Sofia landmark",
        shortDescription = "Authored geospatial cathedral scene in Sofia.",
        primaryLocale = "en-GB",
        tags = listOf("sofia", "cathedral", "geospatial"),
        recognitionRuleIds = emptyList(),
        defaultSceneId = "scene_nevsky",
        mapPoint = MapPoint(latitude = 42.6958, longitude = 23.3329),
        externalReferenceIds = emptyList()
    )
}
