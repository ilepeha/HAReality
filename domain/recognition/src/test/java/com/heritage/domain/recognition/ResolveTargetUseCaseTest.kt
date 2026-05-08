package com.heritage.domain.recognition

import com.heritage.core.model.AugmentedImageRule
import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.MapPoint
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.RecognitionRuleType
import com.heritage.core.model.RecognitionSignal
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ResolveTargetUseCaseTest {
    private val repository = FakeRecognitionRepository()
    private val useCase = ResolveTargetUseCase(repository)

    @Test
    fun resolvesCuratedAugmentedImageWhenQualityPasses() = runTest {
        val target = useCase(
            RecognitionSignal.AugmentedImageMatched(
                referenceImageName = "mona_lisa_reference",
                imageDatabaseKey = "louvre_paintings_m1",
                qualityScore = 90f
            )
        )

        assertEquals("painting_mona_lisa", target?.id)
    }

    @Test
    fun rejectsAugmentedImageWhenQualityIsTooLow() = runTest {
        val target = useCase(
            RecognitionSignal.AugmentedImageMatched(
                referenceImageName = "mona_lisa_reference",
                imageDatabaseKey = "louvre_paintings_m1",
                qualityScore = 20f
            )
        )

        assertNull(target)
    }

    @Test
    fun resolvesQrCodeWhenExactAuthoredValueMatches() = runTest {
        val target = useCase(
            RecognitionSignal.QrCodeMatched(
                codeValue = "heritage://mona-lisa"
            )
        )

        assertEquals("painting_mona_lisa", target?.id)
    }

    @Test
    fun rejectsAugmentedImageWhenDatabaseKeyDoesNotMatchAuthoredRule() = runTest {
        val target = useCase(
            RecognitionSignal.AugmentedImageMatched(
                referenceImageName = "mona_lisa_reference",
                imageDatabaseKey = "another_db",
                qualityScore = 99f
            )
        )

        assertNull(target)
    }
}

private class FakeRecognitionRepository : DomainContentRepository {
    private val target = HeritageTarget(
        id = "painting_mona_lisa",
        kind = HeritageTargetKind.Painting,
        displayName = "Mona Lisa",
        subtitle = "Louvre",
        shortDescription = "Known painting",
        primaryLocale = "en-GB",
        tags = emptyList(),
        recognitionRuleIds = listOf("rule"),
        defaultSceneId = "scene",
        mapPoint = MapPoint(0.0, 0.0),
        externalReferenceIds = emptyList()
    )

    private val rule = RecognitionRule(
        id = "rule",
        targetId = target.id,
        type = RecognitionRuleType.AugmentedImage,
        fallbackRuleIds = emptyList(),
        augmentedImageRule = AugmentedImageRule(
            imageDatabaseKey = "louvre_paintings_m1",
            referenceImageName = "mona_lisa_reference",
            physicalWidthMeters = 0.53f,
            minimumQualityScore = 75f,
            fixedImage = true
        ),
        qrCodeRule = com.heritage.core.model.QrCodeRule(codeValue = "heritage://mona-lisa")
    )

    override suspend fun getTargets(): List<HeritageTarget> = listOf(target)
    override suspend fun getTarget(targetId: String): HeritageTarget? = target.takeIf { it.id == targetId }
    override suspend fun getStoryScene(sceneId: String) = null
    override suspend fun getDefaultStoryForTarget(targetId: String) = null
    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule> = when (type) {
        RecognitionRuleType.AugmentedImage.name,
        RecognitionRuleType.QrCode.name -> listOf(rule)
        else -> emptyList()
    }
    override suspend fun getReenactmentConfig(configId: String) = null
}
