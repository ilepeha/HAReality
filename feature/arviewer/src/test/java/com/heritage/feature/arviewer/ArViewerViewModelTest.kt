package com.heritage.feature.arviewer

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import com.heritage.core.ar.ArEngine
import com.heritage.core.ar.ArEvent
import com.heritage.core.ar.GeospatialAnchorRequest
import com.heritage.core.ar.ArSessionConfiguration
import com.heritage.core.ar.ArModelLoadState
import com.heritage.core.ar.ArModelSource
import com.heritage.core.ar.ArTrackingDiagnostics
import com.heritage.core.ar.PlacementResult
import com.heritage.core.model.AssetCacheState
import com.heritage.core.media.AudioPlayer
import com.heritage.core.model.AiEnrichmentRequest
import com.heritage.core.model.AiEnrichmentResult
import com.heritage.core.model.AiSafetyState
import com.heritage.core.model.AiSuggestedAction
import com.heritage.core.model.AppAction
import com.heritage.core.model.AppActionKind
import com.heritage.core.model.ArAvailability
import com.heritage.core.model.AudioPlayerState
import com.heritage.core.model.AugmentedImageRule
import com.heritage.core.model.BodyBlock
import com.heritage.core.model.BodyBlockType
import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.GeospatialSiteRule
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.InstallState
import com.heritage.core.model.GeospatialStatus
import com.heritage.core.model.MapPoint
import com.heritage.core.model.MediaAsset
import com.heritage.core.model.MediaAssetType
import com.heritage.core.model.PlacementMode
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.RecognitionRuleType
import com.heritage.core.model.RecognitionSignal
import com.heritage.core.model.StoryScene
import com.heritage.core.model.StorySceneType
import com.heritage.core.model.TrackingState
import com.heritage.core.model.Viewpoint
import com.heritage.core.testing.MainDispatcherRule
import com.heritage.data.assets.AssetDownloadRepository
import com.heritage.data.content.ContentRepository
import com.heritage.data.location.ViewpointProvider
import com.heritage.data.location.ViewpointResult
import com.heritage.domain.recognition.ResolveGeospatialCandidateUseCase
import com.heritage.domain.recognition.ResolveTargetUseCase
import com.heritage.domain.story.GetReenactmentConfigUseCase
import com.heritage.domain.story.GetStorySceneUseCase
import com.heritage.domain.story.ParseReenactmentTimelineUseCase
import com.heritage.domain.story.ai.AiEnrichmentProvider
import com.heritage.domain.story.ai.AiPrompt
import com.heritage.domain.story.ai.cacheKey
import com.heritage.domain.story.ai.AiPromptTemplates
import com.heritage.domain.story.ai.AiTelemetryEvent
import com.heritage.domain.story.ai.AiTelemetrySink
import com.heritage.domain.story.ai.GenerateAiEnrichmentUseCase
import com.heritage.domain.story.ai.InMemoryAiEnrichmentCache
import com.heritage.domain.story.ai.TargetScopedAiSafetyPolicy
import com.heritage.feature.arviewer.vm.ArViewerViewModel
import java.io.File
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArViewerViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun targetResolutionShowsOverlay() = runTest {
        val arEngine = FakeArEngine()
        val repository = FakeArContentRepository()
        val viewModel = createViewModel(arEngine, repository, FakeAudioGuidePlayer())
        advanceUntilIdle()

        arEngine.emit(ArEvent.RecognitionSignalEmitted(RecognitionSignal.ManualTargetSelected("painting_mona_lisa")))
        advanceUntilIdle()

        assertEquals(true, viewModel.uiState.value.overlayState.isVisible)
        assertEquals("The Portrait", viewModel.uiState.value.activeScene?.title)
    }

    @Test
    fun listenActionStartsPlaybackState() = runTest {
        val arEngine = FakeArEngine()
        val repository = FakeArContentRepository()
        val audio = FakeAudioGuidePlayer()
        val viewModel = createViewModel(arEngine, repository, audio)
        advanceUntilIdle()

        arEngine.emit(ArEvent.RecognitionSignalEmitted(RecognitionSignal.ManualTargetSelected("painting_mona_lisa")))
        advanceUntilIdle()
        viewModel.onAction(repository.listenAction)
        advanceUntilIdle()

        assertEquals("audio_mona", audio.playedAssetId)
        assertEquals(true, viewModel.uiState.value.audioPlayerState.isPlaying)
    }

    @Test
    fun augmentedImageDatabaseIsBoundButDisabledUntilPaintingScanStarts() = runTest {
        val arEngine = FakeArEngine()
        val viewModel = createViewModel(arEngine, FakeArContentRepository(), FakeAudioGuidePlayer())
        advanceUntilIdle()

        assertEquals(false, arEngine.configuration?.augmentedImagesEnabled)

        viewModel.startPaintingScan()

        assertEquals(true, arEngine.configuration?.augmentedImagesEnabled)
    }

    @Test
    fun fineLocationDenialKeepsCameraArAvailable() = runTest {
        val viewModel = createViewModel(FakeArEngine(), FakeArContentRepository(), FakeAudioGuidePlayer())
        advanceUntilIdle()

        viewModel.onCameraPermissionChanged(true)
        viewModel.onFineLocationPermissionChanged(false)

        assertEquals(true, viewModel.uiState.value.cameraPermissionGranted)
        assertEquals(false, viewModel.uiState.value.fineLocationPermissionGranted)
    }

    @Test
    fun geospatialStartUsesLiveViewpointProvider() = runTest {
        val arEngine = FakeArEngine()
        val repository = FakeGeoContentRepository()
        val viewModel = createViewModel(
            arEngine = arEngine,
            repository = repository,
            audioPlayer = FakeAudioGuidePlayer(),
            viewpointProvider = FakeViewpointProvider(
                ViewpointResult.Available(
                    viewpoint = Viewpoint(42.6958, 23.3329, 270f, 5.0),
                    locationAgeMillis = 1_000L,
                    headingAgeMillis = 1_000L
                )
            )
        )
        advanceUntilIdle()

        viewModel.onCameraPermissionChanged(true)
        viewModel.onFineLocationPermissionChanged(true)
        viewModel.startGeospatialSite()
        advanceUntilIdle()

        assertEquals("building_alexander_nevsky_cathedral", arEngine.requestedGeospatialPlacement?.target?.id)
    }

    private fun createViewModel(
        arEngine: ArEngine,
        repository: ContentRepository,
        audioPlayer: AudioPlayer,
        viewpointProvider: ViewpointProvider = FakeViewpointProvider()
    ): ArViewerViewModel {
        val domainRepository = TestDomainContentRepository(repository)
        return ArViewerViewModel(
            arEngine = arEngine,
            audioGuidePlayer = audioPlayer,
            assetDownloadRepository = FakeAssetDownloadRepository(),
            contentRepository = repository,
            viewpointProvider = viewpointProvider,
            resolveTargetUseCase = ResolveTargetUseCase(domainRepository),
            resolveGeospatialCandidateUseCase = ResolveGeospatialCandidateUseCase(domainRepository),
            getStorySceneUseCase = GetStorySceneUseCase(domainRepository),
            getReenactmentConfigUseCase = GetReenactmentConfigUseCase(domainRepository),
            parseReenactmentTimelineUseCase = ParseReenactmentTimelineUseCase(),
            generateAiEnrichmentUseCase = GenerateAiEnrichmentUseCase(
                contentRepository = domainRepository,
                provider = ArViewerTestAiEnrichmentProvider(),
                cache = InMemoryAiEnrichmentCache(),
                safetyPolicy = TargetScopedAiSafetyPolicy(),
                telemetry = ArViewerTestNoOpAiTelemetry(),
                templates = AiPromptTemplates()
            )
        )
    }
}

private class TestDomainContentRepository(
    private val contentRepository: ContentRepository
) : DomainContentRepository {
    override suspend fun getTargets(): List<HeritageTarget> =
        contentRepository.observeTargets().first()

    override suspend fun getTarget(targetId: String): HeritageTarget? =
        contentRepository.getTarget(targetId)

    override suspend fun getStoryScene(sceneId: String): StoryScene? =
        contentRepository.getStoryScene(sceneId)

    override suspend fun getDefaultStoryForTarget(targetId: String): StoryScene? =
        contentRepository.getDefaultStoryForTarget(targetId)

    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule> =
        contentRepository.getRecognitionRulesByType(type)

    override suspend fun getReenactmentConfig(configId: String) =
        contentRepository.getReenactmentConfig(configId)
}

private class FakeViewpointProvider(
    var result: ViewpointResult = ViewpointResult.Unavailable("No fake viewpoint")
) : ViewpointProvider {
    override suspend fun currentViewpoint(
        maxLocationAgeMillis: Long,
        maxHorizontalAccuracyMeters: Double
    ): ViewpointResult = result
}

private class FakeArEngine : ArEngine {
    private val tracking = MutableStateFlow(TrackingState.Tracking)
    private val geo = MutableStateFlow(GeospatialStatus())
    private val diagnostics = MutableStateFlow(ArTrackingDiagnostics(trackingState = TrackingState.Tracking))
    private val internalEvents = MutableSharedFlow<ArEvent>(extraBufferCapacity = 8)
    override val trackingState: StateFlow<TrackingState> = tracking.asStateFlow()
    override val geospatialStatus: StateFlow<GeospatialStatus> = geo.asStateFlow()
    override val trackingDiagnostics: StateFlow<ArTrackingDiagnostics> = diagnostics.asStateFlow()
    override val events = internalEvents.asSharedFlow()
    var configuration: ArSessionConfiguration? = null
    var requestedGeospatialPlacement: GeospatialAnchorRequest? = null
    var loadedModel: ArModelLoadState = ArModelLoadState.Idle

    override fun checkAvailability(context: Context): ArAvailability = ArAvailability.Supported
    override fun resolveInstallState(activity: Activity, userRequestedInstall: Boolean): InstallState = InstallState.UpToDate
    override fun configure(configuration: ArSessionConfiguration) {
        this.configuration = configuration
    }
    override fun attach(activity: Activity, container: ViewGroup) = Unit
    override fun enableAugmentedImages(enabled: Boolean) {
        configuration = configuration?.copy(augmentedImagesEnabled = enabled)
    }
    override fun checkVpsAvailability(latitude: Double, longitude: Double) = Unit
    override fun requestPlanePlacement(target: HeritageTarget) = Unit
    override fun requestGeospatialPlacement(request: GeospatialAnchorRequest) {
        requestedGeospatialPlacement = request
    }
    override fun loadModel(source: ArModelSource, scale: Float): ArModelLoadState =
        ArModelLoadState.Ready(source = source, scale = scale).also {
            loadedModel = it
            diagnostics.value = diagnostics.value.copy(modelReady = true)
        }

    override fun placeLoadedModelOnSurface(targetId: String): PlacementResult =
        PlacementResult(success = loadedModel is ArModelLoadState.Ready)

    override fun placeLoadedModelInFront(targetId: String): PlacementResult =
        PlacementResult(success = loadedModel is ArModelLoadState.Ready)

    override fun resetPlacement() = Unit
    override fun release() = Unit

    suspend fun emit(event: ArEvent) {
        internalEvents.emit(event)
    }
}

private class FakeAssetDownloadRepository : AssetDownloadRepository {
    override val states: Flow<Map<String, AssetCacheState>> = flowOf(emptyMap())
    override suspend fun cachedFile(asset: MediaAsset): File? = null
    override suspend fun isAvailableOffline(asset: MediaAsset): Boolean = false
    override suspend fun download(asset: MediaAsset): AssetCacheState = AssetCacheState(asset.id)
    override suspend fun enforceQuota(maxBytes: Long): Long = 0L
}

private class FakeAudioGuidePlayer : AudioPlayer {
    private val internalState = MutableStateFlow(AudioPlayerState())
    override val state: StateFlow<AudioPlayerState> = internalState
    var playedAssetId: String? = null

    override fun play(asset: MediaAsset) {
        playedAssetId = asset.id
        internalState.value = AudioPlayerState(assetId = asset.id, isPlaying = true)
    }

    override fun stop() {
        internalState.value = internalState.value.copy(isPlaying = false)
    }

    override fun release() = Unit
}

private class FakeArContentRepository : ContentRepository {
    val target = HeritageTarget(
        id = "painting_mona_lisa",
        kind = HeritageTargetKind.Painting,
        displayName = "Mona Lisa",
        subtitle = "Louvre",
        shortDescription = "Known target",
        primaryLocale = "en-GB",
        tags = emptyList(),
        recognitionRuleIds = listOf("rule_mona"),
        defaultSceneId = "scene_mona",
        mapPoint = MapPoint(0.0, 0.0),
        externalReferenceIds = emptyList()
    )
    val listenAction = AppAction("action_listen", AppActionKind.Listen, "Listen", "play_scene_audio")
    private val scene = StoryScene(
        id = "scene_mona",
        targetId = target.id,
        sceneType = StorySceneType.painting_story_overlay,
        title = "The Portrait",
        summary = "Summary",
        bodyBlocks = listOf(BodyBlock(BodyBlockType.Paragraph, "Body", null, null)),
        audioGuideAssetId = "audio_mona",
        videoAssetIds = emptyList(),
        actionIds = listOf("action_listen"),
        reenactmentConfigId = null,
        estimatedDurationSeconds = 90
    )
    private val rule = RecognitionRule(
        id = "rule_mona",
        targetId = target.id,
        type = RecognitionRuleType.AugmentedImage,
        fallbackRuleIds = emptyList(),
        augmentedImageRule = AugmentedImageRule("db", "image", 0.53f, 75f, true)
    )
    private val audio = MediaAsset(
        id = "audio_mona",
        type = MediaAssetType.Audio,
        uri = "https://example.org/audio.mp3",
        cacheKey = "audio.mp3",
        checksum = null,
        mimeType = "audio/mpeg",
        durationMs = 90_000,
        languageTag = "en-GB",
        downloadPolicy = DownloadPolicy.OnDemand
    )

    override fun observeTargets(): Flow<List<HeritageTarget>> = flowOf(listOf(target))
    override fun observeTarget(targetId: String): Flow<HeritageTarget?> = flowOf(target.takeIf { it.id == targetId })
    override suspend fun getTarget(targetId: String): HeritageTarget? = target.takeIf { it.id == targetId }
    override suspend fun getStoryScene(sceneId: String): StoryScene? = scene.takeIf { it.id == sceneId }
    override suspend fun getDefaultStoryForTarget(targetId: String): StoryScene? = scene.takeIf { target.id == targetId }
    override suspend fun getRecognitionRule(ruleId: String): RecognitionRule? = rule.takeIf { it.id == ruleId }
    override suspend fun getRecognitionRulesForTarget(targetId: String): List<RecognitionRule> = listOf(rule)
    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule> = listOf(rule)
    override suspend fun getMediaAsset(assetId: String): MediaAsset? = audio.takeIf { it.id == assetId }
    override suspend fun getMediaAssetsForPolicies(policies: List<String>): List<MediaAsset> = listOf(audio)
    override suspend fun getActions(actionIds: List<String>): List<AppAction> = listOf(listenAction)
    override suspend fun getExternalReference(referenceId: String) = null
    override suspend fun getReenactmentConfig(configId: String) = null
    override suspend fun ensureSeeded() = Unit
}

private class FakeGeoContentRepository : ContentRepository {
    private val target = HeritageTarget(
        id = "building_alexander_nevsky_cathedral",
        kind = HeritageTargetKind.Building,
        displayName = "St Alexander Nevsky Cathedral",
        subtitle = "Sofia",
        shortDescription = "Authored geospatial target",
        primaryLocale = "en-GB",
        tags = listOf("geospatial"),
        recognitionRuleIds = listOf("rule_geo"),
        defaultSceneId = "scene_geo",
        mapPoint = MapPoint(42.6958, 23.3329),
        externalReferenceIds = emptyList()
    )
    private val rule = RecognitionRule(
        id = "rule_geo",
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

    override fun observeTargets(): Flow<List<HeritageTarget>> = flowOf(listOf(target))
    override fun observeTarget(targetId: String): Flow<HeritageTarget?> = flowOf(target.takeIf { it.id == targetId })
    override suspend fun getTarget(targetId: String): HeritageTarget? = target.takeIf { it.id == targetId }
    override suspend fun getStoryScene(sceneId: String): StoryScene? = null
    override suspend fun getDefaultStoryForTarget(targetId: String): StoryScene? = null
    override suspend fun getRecognitionRule(ruleId: String): RecognitionRule? = rule.takeIf { it.id == ruleId }
    override suspend fun getRecognitionRulesForTarget(targetId: String): List<RecognitionRule> = listOf(rule)
    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule> =
        if (type == RecognitionRuleType.GeospatialSite.name) listOf(rule) else emptyList()
    override suspend fun getMediaAsset(assetId: String): MediaAsset? = null
    override suspend fun getMediaAssetsForPolicies(policies: List<String>): List<MediaAsset> = emptyList()
    override suspend fun getActions(actionIds: List<String>): List<AppAction> = emptyList()
    override suspend fun getExternalReference(referenceId: String) = null
    override suspend fun getReenactmentConfig(configId: String) = null
    override suspend fun ensureSeeded() = Unit
}

private class ArViewerTestAiEnrichmentProvider : AiEnrichmentProvider {
    override suspend fun generate(prompt: AiPrompt, request: AiEnrichmentRequest): AiEnrichmentResult =
        AiEnrichmentResult(
            request = request,
            text = "Deterministic response for AR viewer tests.",
            citations = listOf(request.targetId, request.sceneId),
            suggestedActions = prompt.allowedActions.take(1).map {
                AiSuggestedAction(kind = it, label = it.name, payload = it.name)
            },
            safetyState = AiSafetyState.Allowed,
            cacheKey = request.cacheKey()
        )
}

private class ArViewerTestNoOpAiTelemetry : AiTelemetrySink {
    override fun record(event: AiTelemetryEvent) = Unit
}
