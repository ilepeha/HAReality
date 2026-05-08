package com.heritage.data.content.repo

import com.heritage.core.model.QrCodeRule
import com.heritage.core.model.QuizBlock
import com.heritage.core.model.AppAction
import com.heritage.core.model.AppActionKind
import com.heritage.core.model.AugmentedImageRule
import com.heritage.core.model.BodyBlock
import com.heritage.core.model.BodyBlockType
import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.ExternalReference
import com.heritage.core.model.GeospatialSiteRule
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.LoopPolicy
import com.heritage.core.model.MapPoint
import com.heritage.core.model.MediaAsset
import com.heritage.core.model.MediaAssetType
import com.heritage.core.model.OcclusionMode
import com.heritage.core.model.PlacementMode
import com.heritage.core.model.PlanePlacementRule
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.RecognitionRuleType
import com.heritage.core.model.ReenactmentConfig
import com.heritage.core.model.ReenactmentType
import com.heritage.core.model.StoryScene
import com.heritage.core.model.StorySceneType
import com.heritage.data.content.ContentRepository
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
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class RoomContentRepository @Inject constructor(
    private val dao: ContentDao
) : ContentRepository {
    private val seedMutex = Mutex()
    private var seeded = false

    override fun observeTargets(): Flow<List<HeritageTarget>> =
        dao.observeTargets()
            .onStart { ensureSeeded() }
            .map { rows -> rows.mapNotNull(TargetEntity::toDomainOrNull) }

    override fun observeTarget(targetId: String): Flow<HeritageTarget?> =
        observeTargets().map { targets -> targets.firstOrNull { it.id == targetId } }

    override suspend fun getTarget(targetId: String): HeritageTarget? {
        ensureSeeded()
        return dao.getTarget(targetId)?.toDomainOrNull()
    }

    override suspend fun getStoryScene(sceneId: String): StoryScene? {
        ensureSeeded()
        val scene = dao.getScene(sceneId) ?: return null
        return scene.toDomainOrNull(dao.getBodyBlocks(sceneId))
    }

    override suspend fun getDefaultStoryForTarget(targetId: String): StoryScene? {
        val target = getTarget(targetId) ?: return null
        return getStoryScene(target.defaultSceneId)
    }

    override suspend fun getRecognitionRule(ruleId: String): RecognitionRule? {
        ensureSeeded()
        return dao.getRecognitionRules(listOf(ruleId)).firstOrNull()?.toDomainOrNull()
    }

    override suspend fun getRecognitionRulesForTarget(targetId: String): List<RecognitionRule> {
        ensureSeeded()
        return dao.getRecognitionRulesForTarget(targetId).mapNotNull(RecognitionRuleEntity::toDomainOrNull)
    }

    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule> {
        ensureSeeded()
        return dao.getRecognitionRulesByType(type).mapNotNull(RecognitionRuleEntity::toDomainOrNull)
    }

    override suspend fun getMediaAsset(assetId: String): MediaAsset? {
        ensureSeeded()
        return dao.getMediaAsset(assetId)?.toDomain()
    }

    override suspend fun getMediaAssetsForPolicies(policies: List<String>): List<MediaAsset> {
        ensureSeeded()
        if (policies.isEmpty()) return emptyList()
        return dao.getMediaAssetsForPolicies(policies).map(MediaAssetEntity::toDomain)
    }

    override suspend fun getActions(actionIds: List<String>): List<AppAction> {
        ensureSeeded()
        if (actionIds.isEmpty()) return emptyList()
        val actionsById = dao.getActions(actionIds).associateBy { it.id }
        return actionIds.mapNotNull(actionsById::get).map(AppActionEntity::toDomain)
    }

    override suspend fun getExternalReference(referenceId: String): ExternalReference? {
        ensureSeeded()
        return dao.getExternalReference(referenceId)?.toDomain()
    }

    override suspend fun getReenactmentConfig(configId: String): ReenactmentConfig? {
        ensureSeeded()
        return dao.getReenactmentConfig(configId)?.toDomain()
    }

    override suspend fun ensureSeeded() {
        seedMutex.withLock {
            if (seeded) return
            dao.cleanupDeprecatedSeedData(
                deprecatedMediaAssetIds = listOf(SeedData.DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID),
                deprecatedModelAssetId = SeedData.DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID,
                replacementModelAssetId = SeedData.CIVIC_GUIDE_MODEL_ASSET_ID
            )
            if (isSeedDataComplete()) {
                seeded = true
                return
            }
            dao.insertSeedData(
                targets = SeedData.targets,
                recognitionRules = SeedData.recognitionRules,
                scenes = SeedData.scenes,
                bodyBlocks = SeedData.bodyBlocks,
                mediaAssets = SeedData.mediaAssets,
                externalReferences = SeedData.externalReferences,
                actions = SeedData.actions,
                reenactmentConfigs = SeedData.reenactmentConfigs,
                deprecatedMediaAssetIds = listOf(SeedData.DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID),
                deprecatedModelAssetId = SeedData.DEPRECATED_CIVIC_GUIDE_MODEL_ASSET_ID,
                replacementModelAssetId = SeedData.CIVIC_GUIDE_MODEL_ASSET_ID
            )
            seeded = true
        }
    }

    private suspend fun isSeedDataComplete(): Boolean =
        dao.targetCountByIds(SeedData.targets.map { it.id }) == SeedData.targets.size &&
            dao.recognitionRuleCountByIds(SeedData.recognitionRules.map { it.id }) == SeedData.recognitionRules.size &&
            dao.sceneCountByIds(SeedData.scenes.map { it.id }) == SeedData.scenes.size &&
            dao.bodyBlockCountByIds(SeedData.bodyBlocks.map { it.id }) == SeedData.bodyBlocks.size &&
            dao.mediaAssetCountByIds(SeedData.mediaAssets.map { it.id }) == SeedData.mediaAssets.size &&
            dao.externalReferenceCountByIds(SeedData.externalReferences.map { it.id }) == SeedData.externalReferences.size &&
            dao.actionCountByIds(SeedData.actions.map { it.id }) == SeedData.actions.size &&
            dao.reenactmentConfigCountByIds(SeedData.reenactmentConfigs.map { it.id }) == SeedData.reenactmentConfigs.size
}

private fun String.unpack(): List<String> =
    split("|").map(String::trim).filter(String::isNotEmpty)

private fun TargetEntity.toDomainOrNull(): HeritageTarget? {
    val parsedKind = enumValueOrNull<HeritageTargetKind>(kind) ?: return null
    return HeritageTarget(
        id = id,
        kind = parsedKind,
        displayName = displayName,
        subtitle = subtitle,
        shortDescription = shortDescription,
        primaryLocale = primaryLocale,
        tags = tags.unpack(),
        recognitionRuleIds = recognitionRuleIds.unpack(),
        defaultSceneId = defaultSceneId,
        mapPoint = MapPoint(mapLatitude, mapLongitude, mapLabel),
        externalReferenceIds = externalReferenceIds.unpack()
    )
}

private fun SceneEntity.toDomainOrNull(blocks: List<BodyBlockEntity>): StoryScene? {
    val parsedSceneType = enumValueOrNull<StorySceneType>(sceneType) ?: return null
    return StoryScene(
        id = id,
        targetId = targetId,
        sceneType = parsedSceneType,
        title = title,
        summary = summary,
        bodyBlocks = blocks.mapNotNull(BodyBlockEntity::toDomainOrNull),
        audioGuideAssetId = audioGuideAssetId,
        videoAssetIds = videoAssetIds.unpack(),
        actionIds = actionIds.unpack(),
        reenactmentConfigId = reenactmentConfigId,
        estimatedDurationSeconds = estimatedDurationSeconds
    )
}

private fun BodyBlockEntity.toDomainOrNull(): BodyBlock? {
    val parsedType = enumValueOrNull<BodyBlockType>(type) ?: return null
    return BodyBlock(
        type = parsedType,
        text = text,
        spokenVariant = spokenVariant,
        audienceVariant = audienceVariant,
        id = id,
        quizBlock = if (parsedType == BodyBlockType.Quiz) {
            QuizBlock(
                question = quizQuestion.orEmpty(),
                options = quizOptions?.unpack().orEmpty(),
                correctOptionIndex = quizCorrectIndex ?: 0,
                feedbackCorrect = quizFeedbackCorrect.orEmpty(),
                feedbackIncorrect = quizFeedbackIncorrect.orEmpty()
            )
        } else null
    )
}

private fun RecognitionRuleEntity.toDomainOrNull(): RecognitionRule? {
    val parsedType = enumValueOrNull<RecognitionRuleType>(type) ?: return null
    val parsedPlacementMode = enumValueOrNull<PlacementMode>(
        preferredPlacementMode ?: PlacementMode.GeospatialAnchor.name
    ) ?: PlacementMode.GeospatialAnchor
    val geospatialRule = if (parsedType == RecognitionRuleType.GeospatialSite) {
        val lat = latitude ?: return null
        val lng = longitude ?: return null
        GeospatialSiteRule(
            latitude = lat,
            longitude = lng,
            radiusMeters = radiusMeters ?: 0f,
            headingCentreDegrees = headingCentreDegrees,
            headingToleranceDegrees = headingToleranceDegrees,
            requiresVps = requiresVps == true,
            preferredPlacementMode = parsedPlacementMode
        )
    } else null

    val planeRule = if (parsedType == RecognitionRuleType.PlanePlacement) {
        val planePlacementMode = enumValueOrNull<PlacementMode>(
            preferredPlacementMode ?: PlacementMode.PlaneHitTest.name
        ) ?: PlacementMode.PlaneHitTest
        PlanePlacementRule(
            preferredPlacementMode = planePlacementMode,
            allowDepthPoints = allowDepthPoints == true,
            allowEstimatedPlanes = allowEstimatedPlanes == true,
            placementInstruction = placementInstruction.orEmpty()
        )
    } else null

    val imageRule = if (parsedType == RecognitionRuleType.AugmentedImage) {
        val dbKey = imageDatabaseKey ?: return null
        val imageName = referenceImageName ?: return null
        AugmentedImageRule(
            imageDatabaseKey = dbKey,
            referenceImageName = imageName,
            physicalWidthMeters = physicalWidthMeters,
            minimumQualityScore = minimumQualityScore ?: 0f,
            fixedImage = fixedImage == true
        )
    } else null

    return RecognitionRule(
        id = id,
        targetId = targetId,
        type = parsedType,
        fallbackRuleIds = fallbackRuleIds.unpack(),
        augmentedImageRule = imageRule,
        geospatialSiteRule = geospatialRule,
        planePlacementRule = planeRule,
        qrCodeRule = if (parsedType == RecognitionRuleType.QrCode) {
            QrCodeRule(codeValue = qrCodeValue.orEmpty())
        } else {
            null
        }
    )
}

private fun MediaAssetEntity.toDomain(): MediaAsset =
    MediaAsset(
        id = id,
        type = MediaAssetType.valueOf(type),
        uri = uri,
        cacheKey = cacheKey,
        checksum = checksum,
        mimeType = mimeType,
        durationMs = durationMs,
        languageTag = languageTag,
        downloadPolicy = DownloadPolicy.valueOf(downloadPolicy)
    )

private fun AppActionEntity.toDomain(): AppAction =
    AppAction(
        id = id,
        kind = AppActionKind.valueOf(kind),
        label = label,
        payload = payload
    )

private fun ExternalReferenceEntity.toDomain(): ExternalReference =
    ExternalReference(
        id = id,
        label = label,
        url = url,
        sourceName = sourceName,
        kind = kind
    )

private fun ReenactmentConfigEntity.toDomain(): ReenactmentConfig =
    ReenactmentConfig(
        id = id,
        type = ReenactmentType.valueOf(type),
        placementStrategy = PlacementMode.valueOf(placementStrategy),
        modelAssetIds = modelAssetIds.unpack(),
        animationClipIds = animationClipIds.unpack(),
        timelineSteps = timelineSteps.unpack(),
        loopPolicy = LoopPolicy.valueOf(loopPolicy),
        occlusionMode = OcclusionMode.valueOf(occlusionMode),
        safetyRadiusMeters = safetyRadiusMeters ?: 1.5f,
        spatialAudioAssetId = spatialAudioAssetId
    )

private inline fun <reified T : Enum<T>> enumValueOrNull(raw: String): T? =
    runCatching { enumValueOf<T>(raw) }.getOrNull()
