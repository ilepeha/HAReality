package com.heritage.domain.recognition

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.MapPoint
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class ResolveTargetFromVisualLabelsUseCaseTest {
    @Test
    fun returnsBestTargetForMatchingLabels() = runTest {
        val useCase = ResolveTargetFromVisualLabelsUseCase(
            contentRepository = FakeContentRepository(
                targets = listOf(
                    target(
                        id = "painting_mona_lisa",
                        displayName = "Mona Lisa",
                        subtitle = "Louvre Museum",
                        tags = listOf("painting", "louvre", "portrait")
                    ),
                    target(
                        id = "building_alexander_nevsky_cathedral",
                        displayName = "St Alexander Nevsky Cathedral",
                        subtitle = "Sofia",
                        tags = listOf("cathedral", "building", "church")
                    )
                )
            )
        )

        val match = useCase(listOf("Louvre", "painting", "art"))

        assertNotNull(match)
        assertEquals("painting_mona_lisa", match?.target?.id)
    }

    @Test
    fun returnsNullForEmptyLabelList() = runTest {
        val useCase = ResolveTargetFromVisualLabelsUseCase(FakeContentRepository(emptyList()))
        val match = useCase(emptyList())
        assertEquals(null, match)
    }
}

private class FakeContentRepository(
    private val targets: List<HeritageTarget>
) : DomainContentRepository {
    override suspend fun getTargets(): List<HeritageTarget> = targets
    override suspend fun getTarget(targetId: String): HeritageTarget? = targets.firstOrNull { it.id == targetId }
    override suspend fun getStoryScene(sceneId: String) = null
    override suspend fun getDefaultStoryForTarget(targetId: String) = null
    override suspend fun getRecognitionRulesByType(type: String) = emptyList<com.heritage.core.model.RecognitionRule>()
    override suspend fun getReenactmentConfig(configId: String) = null
}

private fun target(
    id: String,
    displayName: String,
    subtitle: String,
    tags: List<String>
) = HeritageTarget(
    id = id,
    kind = HeritageTargetKind.Building,
    displayName = displayName,
    subtitle = subtitle,
    shortDescription = "Short",
    primaryLocale = "en-GB",
    tags = tags,
    recognitionRuleIds = emptyList(),
    defaultSceneId = "scene",
    mapPoint = MapPoint(0.0, 0.0),
    externalReferenceIds = emptyList()
)
