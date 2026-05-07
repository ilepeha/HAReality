package com.heritage.domain.recognition

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.GeospatialSiteRule
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.MapPoint
import com.heritage.core.model.PlacementMode
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.RecognitionRuleType
import com.heritage.core.model.Viewpoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResolveGeospatialCandidateUseCaseTest {
    private val repository = FakeGeospatialRepository()
    private val useCase = ResolveGeospatialCandidateUseCase(repository)

    @Test
    fun resolvesWhenLocationAndHeadingMatchAuthoredSite() = runTest {
        val result = useCase(Viewpoint(42.6958, 23.3329, 270f, 5.0))

        assertEquals(
            "building_alexander_nevsky_cathedral",
            (result as GeospatialCandidateResult.Resolved).candidate.target.id
        )
    }

    @Test
    fun returnsWeakWhenHeadingConfidenceIsLow() = runTest {
        val result = useCase(Viewpoint(42.6958, 23.3329, 40f, 5.0))

        assertTrue(result is GeospatialCandidateResult.Weak)
    }
}

private class FakeGeospatialRepository : DomainContentRepository {
    private val target = HeritageTarget(
        id = "building_alexander_nevsky_cathedral",
        kind = HeritageTargetKind.Building,
        displayName = "St Alexander Nevsky Cathedral",
        subtitle = "Sofia",
        shortDescription = "Authored geospatial target",
        primaryLocale = "en-GB",
        tags = listOf("geospatial"),
        recognitionRuleIds = listOf("rule"),
        defaultSceneId = "scene",
        mapPoint = MapPoint(42.6958, 23.3329),
        externalReferenceIds = emptyList()
    )
    private val rule = RecognitionRule(
        id = "rule",
        targetId = target.id,
        type = RecognitionRuleType.GeospatialSite,
        fallbackRuleIds = emptyList(),
        geospatialSiteRule = GeospatialSiteRule(
            latitude = 42.6958,
            longitude = 23.3329,
            radiusMeters = 120f,
            headingCentreDegrees = 270f,
            headingToleranceDegrees = 85f,
            requiresVps = true,
            preferredPlacementMode = PlacementMode.TerrainAnchor
        )
    )

    override suspend fun getTargets(): List<HeritageTarget> = listOf(target)
    override suspend fun getTarget(targetId: String): HeritageTarget? = target.takeIf { it.id == targetId }
    override suspend fun getStoryScene(sceneId: String) = null
    override suspend fun getDefaultStoryForTarget(targetId: String) = null
    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule> = listOf(rule)
    override suspend fun getReenactmentConfig(configId: String) = null
}
