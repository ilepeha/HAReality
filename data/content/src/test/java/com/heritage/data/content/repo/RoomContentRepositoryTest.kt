package com.heritage.data.content.repo

import com.heritage.data.content.db.AppActionEntity
import com.heritage.data.content.db.BodyBlockEntity
import com.heritage.data.content.db.ContentDao
import com.heritage.data.content.db.ExternalReferenceEntity
import com.heritage.data.content.db.MediaAssetEntity
import com.heritage.data.content.db.RecognitionRuleEntity
import com.heritage.data.content.db.ReenactmentConfigEntity
import com.heritage.data.content.db.SceneEntity
import com.heritage.data.content.db.TargetEntity
import com.heritage.data.content.seed.SeedData
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RoomContentRepositoryTest {
    @Test
    fun mapsTargetAndSceneRowsToDomainModels() = runTest {
        val repository = RoomContentRepository(FakeContentDao)

        val target = repository.observeTargets().first().single()
        val scene = repository.getStoryScene("scene")!!
        val reenactment = repository.getReenactmentConfig("reenactment")!!

        assertEquals("painting_mona_lisa", target.id)
        assertEquals(listOf("painting", "louvre"), target.tags)
        assertEquals("The authored portrait", scene.title)
        assertEquals("Curated paragraph", scene.bodyBlocks.single().text)
        assertEquals("body", scene.bodyBlocks.single().id)
        assertEquals(2.25f, reenactment.safetyRadiusMeters, 0.001f)
        assertEquals("spatial_audio", reenactment.spatialAudioAssetId)
    }

    @Test
    fun seedDataUsesBundledModelAssetInsteadOfPlaceholderPrefetch() {
        val model = SeedData.mediaAssets.single { it.id == SeedData.CIVIC_GUIDE_MODEL_ASSET_ID }
        val placeholderAssets = SeedData.mediaAssets.filter { asset ->
            asset.uri.contains("example.", ignoreCase = true) ||
                asset.checksum == "1111111111111111111111111111111111111111111111111111111111111111"
        }

        assertEquals("asset:///ar/models/the_kiss_relief.obj", model.uri)
        assertEquals("Bundled", model.downloadPolicy)
        assertTrue(placeholderAssets.isEmpty())
    }

    @Test
    fun skipsInvalidRecognitionRulesInsteadOfCrashing() = runTest {
        val repository = RoomContentRepository(FakeContentDao)

        val rules = repository.getRecognitionRulesByType("GeospatialSite")

        assertTrue(rules.isEmpty())
    }
}

private object FakeContentDao : ContentDao {
    override fun observeTargets() = flowOf(
        listOf(
            TargetEntity(
                id = "painting_mona_lisa",
                kind = "Painting",
                displayName = "Mona Lisa",
                subtitle = "Louvre",
                shortDescription = "A known painting target.",
                primaryLocale = "en-GB",
                tags = "painting|louvre",
                recognitionRuleIds = "rule",
                defaultSceneId = "scene",
                mapLatitude = 1.0,
                mapLongitude = 2.0,
                mapLabel = "Louvre",
                externalReferenceIds = "ref"
            ),
            TargetEntity(
                id = "invalid_target",
                kind = "NotAKind",
                displayName = "Invalid",
                subtitle = "Invalid",
                shortDescription = "Invalid",
                primaryLocale = "en-GB",
                tags = "",
                recognitionRuleIds = "",
                defaultSceneId = "scene",
                mapLatitude = 0.0,
                mapLongitude = 0.0,
                mapLabel = "Invalid",
                externalReferenceIds = ""
            )
        )
    )

    override suspend fun getTarget(targetId: String) = observeTargets().first().firstOrNull { it.id == targetId }

    override suspend fun getScene(sceneId: String) = SceneEntity(
        id = "scene",
        targetId = "painting_mona_lisa",
        sceneType = "painting_story_overlay",
        title = "The authored portrait",
        summary = "Summary",
        audioGuideAssetId = "audio",
        videoAssetIds = "",
        actionIds = "learn|listen|map",
        reenactmentConfigId = null,
        estimatedDurationSeconds = 90
    )

    override suspend fun getBodyBlocks(sceneId: String) = listOf(
        BodyBlockEntity(
            id = "body",
            sceneId = sceneId,
            sortOrder = 0,
            type = "Paragraph",
            text = "Curated paragraph",
            spokenVariant = null,
            audienceVariant = null
        )
    )

    override suspend fun getRecognitionRules(ruleIds: List<String>): List<RecognitionRuleEntity> = emptyList()
    override suspend fun getRecognitionRulesForTarget(targetId: String): List<RecognitionRuleEntity> = emptyList()
    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRuleEntity> =
        listOf(
            RecognitionRuleEntity(
                id = "invalid_geo",
                targetId = "painting_mona_lisa",
                type = "GeospatialSite",
                fallbackRuleIds = "",
                latitude = null,
                longitude = null,
                radiusMeters = 20f,
                headingCentreDegrees = null,
                headingToleranceDegrees = null,
                requiresVps = false,
                preferredPlacementMode = "GeospatialAnchor",
                imageDatabaseKey = null,
                referenceImageName = null,
                physicalWidthMeters = null,
                minimumQualityScore = null,
                fixedImage = null,
                allowDepthPoints = null,
                allowEstimatedPlanes = null,
                placementInstruction = null,
                qrCodeValue = null
            )
        )
    override suspend fun getMediaAsset(assetId: String): MediaAssetEntity? = null
    override suspend fun getMediaAssetsForPolicies(policies: List<String>): List<MediaAssetEntity> = emptyList()
    override suspend fun getActions(actionIds: List<String>): List<AppActionEntity> = emptyList()
    override suspend fun getExternalReference(referenceId: String): ExternalReferenceEntity? = null
    override suspend fun getReenactmentConfig(configId: String): ReenactmentConfigEntity? =
        ReenactmentConfigEntity(
            id = "reenactment",
            type = "CharacterNarration",
            placementStrategy = "PlaneHitTest",
            modelAssetIds = "model",
            animationClipIds = "idle",
            timelineSteps = "0:idle::Hello",
            loopPolicy = "PlayOnce",
            occlusionMode = "DepthWhenAvailable",
            safetyRadiusMeters = 2.25f,
            spatialAudioAssetId = "spatial_audio"
        ).takeIf { it.id == configId }
    override suspend fun targetCount(): Int = 1
    override suspend fun targetCountByIds(ids: List<String>): Int = ids.size
    override suspend fun recognitionRuleCountByIds(ids: List<String>): Int = ids.size
    override suspend fun sceneCountByIds(ids: List<String>): Int = ids.size
    override suspend fun bodyBlockCountByIds(ids: List<String>): Int = ids.size
    override suspend fun mediaAssetCountByIds(ids: List<String>): Int = ids.size
    override suspend fun externalReferenceCountByIds(ids: List<String>): Int = ids.size
    override suspend fun actionCountByIds(ids: List<String>): Int = ids.size
    override suspend fun reenactmentConfigCountByIds(ids: List<String>): Int = ids.size
    override suspend fun deleteMediaAssetsByIds(assetIds: List<String>) = Unit
    override suspend fun replaceReenactmentModelAssetId(
        deprecatedModelAssetId: String,
        replacementModelAssetId: String
    ) = Unit
    override suspend fun insertTargets(targets: List<TargetEntity>) = Unit
    override suspend fun insertScenes(scenes: List<SceneEntity>) = Unit
    override suspend fun insertBodyBlocks(blocks: List<BodyBlockEntity>) = Unit
    override suspend fun insertRecognitionRules(rules: List<RecognitionRuleEntity>) = Unit
    override suspend fun insertMediaAssets(assets: List<MediaAssetEntity>) = Unit
    override suspend fun insertExternalReferences(references: List<ExternalReferenceEntity>) = Unit
    override suspend fun insertActions(actions: List<AppActionEntity>) = Unit
    override suspend fun insertReenactmentConfigs(configs: List<ReenactmentConfigEntity>) = Unit
}
