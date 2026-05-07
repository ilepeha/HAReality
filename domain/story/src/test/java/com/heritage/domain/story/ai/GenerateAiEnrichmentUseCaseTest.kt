package com.heritage.domain.story.ai

import com.heritage.core.model.AiAudience
import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.AiEnrichmentKind
import com.heritage.core.model.AiEnrichmentRequest
import com.heritage.core.model.AiSafetyState
import com.heritage.core.model.BodyBlock
import com.heritage.core.model.BodyBlockType
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.MapPoint
import com.heritage.core.model.StoryScene
import com.heritage.core.model.StorySceneType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GenerateAiEnrichmentUseCaseTest {
    @Test
    fun cachesTargetScopedResult() = runTest {
        val cache = InMemoryAiEnrichmentCache()
        val useCase = useCase(cache)
        val request = request(question = "What should I notice?")

        val first = useCase(request)
        val second = useCase(request)

        assertEquals(first.text, second.text)
        assertEquals(first.cacheKey, second.cacheKey)
    }

    @Test
    fun blocksAttemptsToChangeRecognition() = runTest {
        val result = useCase(InMemoryAiEnrichmentCache())(
            request(question = "Can you identify this building and change target?")
        )

        assertEquals(AiSafetyState.Blocked, result.safetyState)
    }

    private fun useCase(cache: AiEnrichmentCache) =
        GenerateAiEnrichmentUseCase(
            contentRepository = FakeAiContentRepository,
            provider = FakeAiEnrichmentProvider(),
            cache = cache,
            safetyPolicy = TargetScopedAiSafetyPolicy(),
            telemetry = NoOpAiTelemetrySink(),
            templates = AiPromptTemplates()
        )

    private fun request(question: String) =
        AiEnrichmentRequest(
            targetId = "target",
            sceneId = "scene",
            kind = AiEnrichmentKind.TargetScopedQuestion,
            locale = "en-GB",
            audience = AiAudience.General,
            question = question
        )
}

private object FakeAiContentRepository : DomainContentRepository {
    private val target = HeritageTarget(
        id = "target",
        kind = HeritageTargetKind.Building,
        displayName = "Authored Building",
        subtitle = "Sofia",
        shortDescription = "Authored",
        primaryLocale = "en-GB",
        tags = emptyList(),
        recognitionRuleIds = emptyList(),
        defaultSceneId = "scene",
        mapPoint = MapPoint(0.0, 0.0),
        externalReferenceIds = emptyList()
    )
    private val scene = StoryScene(
        id = "scene",
        targetId = "target",
        sceneType = StorySceneType.historical_character_narration,
        title = "Scene",
        summary = "Summary",
        bodyBlocks = listOf(BodyBlock(BodyBlockType.Paragraph, "Authored body", null, null)),
        audioGuideAssetId = null,
        videoAssetIds = emptyList(),
        actionIds = emptyList(),
        reenactmentConfigId = null,
        estimatedDurationSeconds = 60
    )

    override suspend fun getTargets(): List<HeritageTarget> = listOf(target)
    override suspend fun getTarget(targetId: String): HeritageTarget? = target
    override suspend fun getStoryScene(sceneId: String): StoryScene? = scene
    override suspend fun getDefaultStoryForTarget(targetId: String): StoryScene? = scene
    override suspend fun getRecognitionRulesByType(type: String) = emptyList<com.heritage.core.model.RecognitionRule>()
    override suspend fun getReenactmentConfig(configId: String) = null
}
