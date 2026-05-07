package com.heritage.feature.arviewer.vm

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heritage.core.ar.ArEngine
import com.heritage.core.ar.ArEvent
import com.heritage.core.ar.ArSessionConfiguration
import com.heritage.core.ar.AugmentedImageBinding
import com.heritage.core.ar.GeospatialAnchorRequest
import com.heritage.core.media.AudioPlayer
import com.heritage.core.model.AnchorStrategy
import com.heritage.core.model.AppAction
import com.heritage.core.model.AppActionKind
import com.heritage.core.model.ArAvailability
import com.heritage.core.model.ArExperienceUiState
import com.heritage.core.model.AiAudience
import com.heritage.core.model.AiEnrichmentKind
import com.heritage.core.model.AiEnrichmentRequest
import com.heritage.core.model.FallbackMode
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.InstallState
import com.heritage.core.model.PlacementMode
import com.heritage.core.model.PermissionState
import com.heritage.core.model.RecognitionRuleType
import com.heritage.core.model.RecognitionSignal
import com.heritage.core.model.RecognitionState
import com.heritage.core.model.ReenactmentPlaybackState
import com.heritage.core.model.ReenactmentRuntimeState
import com.heritage.core.model.TrackingState
import com.heritage.core.model.Viewpoint
import com.heritage.data.assets.AssetDownloadRepository
import com.heritage.data.content.ContentRepository
import com.heritage.data.location.ViewpointProvider
import com.heritage.data.location.ViewpointResult
import com.heritage.domain.recognition.GeospatialCandidateResult
import com.heritage.domain.recognition.ResolveGeospatialCandidateUseCase
import com.heritage.domain.recognition.ResolveTargetUseCase
import com.heritage.domain.story.GetStorySceneUseCase
import com.heritage.domain.story.GetReenactmentConfigUseCase
import com.heritage.domain.story.ParseReenactmentTimelineUseCase
import com.heritage.domain.story.ai.GenerateAiEnrichmentUseCase
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class ArViewerViewModel @Inject constructor(
    @param:ApplicationContext private val appContext: Context? = null,
    private val arEngine: ArEngine,
    private val audioGuidePlayer: AudioPlayer,
    private val assetDownloadRepository: AssetDownloadRepository,
    private val contentRepository: ContentRepository,
    private val viewpointProvider: ViewpointProvider,
    private val resolveTargetUseCase: ResolveTargetUseCase,
    private val resolveGeospatialCandidateUseCase: ResolveGeospatialCandidateUseCase,
    private val getStorySceneUseCase: GetStorySceneUseCase,
    private val getReenactmentConfigUseCase: GetReenactmentConfigUseCase,
    private val parseReenactmentTimelineUseCase: ParseReenactmentTimelineUseCase,
    private val generateAiEnrichmentUseCase: GenerateAiEnrichmentUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(ArExperienceUiState())
    val uiState: StateFlow<ArExperienceUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ArViewerEffect>(extraBufferCapacity = 8)
    val effects: SharedFlow<ArViewerEffect> = _effects.asSharedFlow()

    init {
        observeArSignals()
        observeAudioState()
        loadManualCandidates()
        configureAuthoredArRules()
    }

    fun onCameraPermissionChanged(granted: Boolean) {
        _uiState.update {
            it.copy(
                permissionState = if (granted) PermissionState.Granted else PermissionState.CameraDenied,
                cameraPermissionGranted = granted,
                fallbackMode = if (granted) it.fallbackMode else FallbackMode.NonArDetails,
                userMessage = if (granted) null else "Camera permission denied. You can still browse the authored stories."
            )
        }
    }

    fun onFineLocationPermissionChanged(granted: Boolean) {
        _uiState.update {
            it.copy(
                fineLocationPermissionGranted = granted,
                fallbackMode = if (granted) it.fallbackMode else FallbackMode.ManualPicker,
                userMessage = if (granted) {
                    "Location permission granted. Geospatial site matching can run."
                } else {
                    "Fine location is needed for geospatial experiences. You can still use manual selection."
                }
            )
        }
    }

    fun evaluateArAvailability(context: Context) {
        onArAvailabilityChecked(arEngine.checkAvailability(context))
    }

    fun resolveArInstall(activity: Activity, userRequestedInstall: Boolean) {
        onInstallStateEvaluated(arEngine.resolveInstallState(activity, userRequestedInstall))
    }

    fun onArAvailabilityChecked(availability: ArAvailability) {
        _uiState.update {
            it.copy(
                arAvailability = availability,
                fallbackMode = if (availability == ArAvailability.Unsupported) {
                    FallbackMode.UnsupportedDevice
                } else {
                    it.fallbackMode
                },
                userMessage = if (availability == ArAvailability.Unsupported) {
                    "AR is not supported on this device. Non-AR details remain available."
                } else {
                    it.userMessage
                }
            )
        }
    }

    fun onInstallStateEvaluated(installState: InstallState) {
        _uiState.update {
            it.copy(
                installState = installState,
                fallbackMode = if (installState == InstallState.UpToDate) it.fallbackMode else FallbackMode.NonArDetails,
                userMessage = when (installState) {
                    InstallState.Unknown, InstallState.UpToDate -> it.userMessage
                    InstallState.InstallRequired -> "ARCore must be installed before AR mode can start."
                    InstallState.UpdateRequired -> "ARCore needs an update before AR mode can start."
                    InstallState.UserDeclined -> "ARCore installation was declined. Non-AR mode is available."
                }
            )
        }
    }

    fun attachArSurface(activity: Activity, container: ViewGroup) {
        if (uiState.value.permissionState != PermissionState.Granted) return
        if (uiState.value.installState != InstallState.UpToDate) return
        arEngine.attach(activity, container)
    }

    fun startPaintingScan() {
        if (!isPaintingDatabaseBundled()) {
            _uiState.update {
                it.copy(
                    recognitionState = RecognitionState.NoReliableTarget,
                    fallbackMode = FallbackMode.ManualPicker,
                    userMessage = "Painting scan needs app/src/main/assets/ar/louvre_paintings_m1.imgdb. Add the image database and rebuild."
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                recognitionState = RecognitionState.LoadingDatabase,
                userMessage = "Point the camera at the curated painting reference.",
                fallbackMode = FallbackMode.None
            )
        }
        arEngine.enableAugmentedImages(true)
    }

    fun startMonumentPlacement() {
        viewModelScope.launch {
            val monument = contentRepository.observeTargets()
                .first()
                .firstOrNull { it.kind == HeritageTargetKind.Monument }
            if (monument == null) {
                _uiState.update { it.copy(userMessage = "No authored monument target is available.") }
                return@launch
            }
            arEngine.requestPlanePlacement(monument)
            _uiState.update {
                it.copy(
                    recognitionState = RecognitionState.Resolving,
                    userMessage = "Tap a stable surface to place the monument story marker.",
                    fallbackMode = FallbackMode.None
                )
            }
        }
    }

    fun startGeospatialSite() {
        if (!uiState.value.fineLocationPermissionGranted) {
            _uiState.update {
                it.copy(
                    fallbackMode = FallbackMode.ManualPicker,
                    userMessage = "Fine location lets the app compare your position and heading with authored outdoor sites."
                )
            }
            return
        }
        viewModelScope.launch {
            when (val result = viewpointProvider.currentViewpoint()) {
                is ViewpointResult.Available -> resolveGeospatialCandidate(result.viewpoint)
                is ViewpointResult.Unavailable -> _uiState.update {
                    it.copy(
                        fallbackMode = FallbackMode.ManualPicker,
                        recognitionState = RecognitionState.NoReliableTarget,
                        userMessage = result.reason
                    )
                }
            }
        }
    }

    fun resolveGeospatialCandidate(viewpoint: Viewpoint) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    recognitionState = RecognitionState.Resolving,
                    userMessage = "Filtering authored outdoor targets by location and heading..."
                )
            }
            when (val result = resolveGeospatialCandidateUseCase(viewpoint)) {
                is GeospatialCandidateResult.Resolved -> {
                    val candidate = result.candidate
                    val site = candidate.rule.geospatialSiteRule
                    if (site != null) {
                        arEngine.requestGeospatialPlacement(
                            GeospatialAnchorRequest(
                                target = candidate.target,
                                rule = candidate.rule,
                                preferredStrategy = site.preferredPlacementMode.toAnchorStrategy()
                            )
                        )
                        _uiState.update {
                            it.copy(
                                fallbackMode = FallbackMode.None,
                                userMessage = "Candidate resolved: ${candidate.target.displayName}. Waiting for VPS and accuracy."
                            )
                        }
                    }
                }
                is GeospatialCandidateResult.Weak -> {
                    _uiState.update {
                        it.copy(
                            fallbackMode = FallbackMode.ManualPicker,
                            manualCandidates = result.candidates.map { candidate -> candidate.target }
                                .ifEmpty { it.manualCandidates },
                            recognitionState = RecognitionState.NoReliableTarget,
                            userMessage = result.reason
                        )
                    }
                }
                is GeospatialCandidateResult.Unavailable -> {
                    _uiState.update {
                        it.copy(
                            fallbackMode = FallbackMode.ManualPicker,
                            recognitionState = RecognitionState.NoReliableTarget,
                            userMessage = result.reason
                        )
                    }
                }
            }
        }
    }

    fun selectManualTarget(targetId: String) {
        viewModelScope.launch {
            resolveTarget(RecognitionSignal.ManualTargetSelected(targetId))
        }
    }

    fun openAuthoredTarget(targetId: String) {
        if (uiState.value.activeTarget?.id == targetId && uiState.value.activeScene != null) return
        viewModelScope.launch {
            val target = resolveTarget(RecognitionSignal.ManualTargetSelected(targetId)) ?: return@launch
            preparePlacementForResolvedTarget(target)
        }
    }

    fun onAction(action: AppAction) {
        when (action.kind) {
            AppActionKind.LearnMore -> openDetail()
            AppActionKind.Listen -> playAudioGuide()
            AppActionKind.ShowMap -> openMap()
            AppActionKind.OpenReference -> openPrimaryReference()
            AppActionKind.AskAssistant -> askAssistant()
            else -> Unit
        }
    }

    fun dismissOverlay() {
        _uiState.update {
            it.copy(
                overlayState = it.overlayState.copy(isVisible = false, detailCardExpanded = false),
                userMessage = null
            )
        }
    }

    fun replayScene() {
        val scene = uiState.value.activeScene ?: return
        _uiState.update {
            it.copy(
                overlayState = it.overlayState.copy(isVisible = true),
                reenactmentState = it.reenactmentState.copy(
                    playbackState = if (it.reenactmentState.config != null) {
                        ReenactmentPlaybackState.Playing
                    } else {
                        it.reenactmentState.playbackState
                    },
                    activeStepIndex = 0,
                    message = "Replaying character scene."
                ),
                userMessage = "Replaying ${scene.title}."
            )
        }
    }

    fun dismissReenactment() {
        _uiState.update {
            it.copy(
                reenactmentState = it.reenactmentState.copy(
                    playbackState = ReenactmentPlaybackState.Dismissed,
                    message = "Character scene dismissed."
                )
            )
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    fun releaseArSession() {
        arEngine.release()
    }

    override fun onCleared() {
        arEngine.release()
        audioGuidePlayer.release()
        super.onCleared()
    }

    private fun observeArSignals() {
        viewModelScope.launch {
            arEngine.trackingState.collect { tracking ->
                _uiState.update {
                    it.copy(
                        trackingState = tracking,
                        userMessage = when (tracking) {
                            TrackingState.Lost -> "Tracking lost. Move slowly and reframe the target."
                            TrackingState.Limited -> "Tracking is limited. Keep the device steady."
                            else -> it.userMessage
                        },
                        fallbackMode = if (tracking == TrackingState.Lost) FallbackMode.NonArDetails else it.fallbackMode,
                        reenactmentState = if (tracking == TrackingState.Lost && it.reenactmentState.config != null) {
                            it.reenactmentState.copy(
                                playbackState = ReenactmentPlaybackState.Degraded,
                                message = "Character scene paused while tracking recovers."
                            )
                        } else {
                            it.reenactmentState
                        }
                    )
                }
            }
        }

        viewModelScope.launch {
            arEngine.geospatialStatus.collect { geospatialStatus ->
                _uiState.update {
                    it.copy(
                        geospatialStatus = geospatialStatus,
                        userMessage = geospatialStatus.userMessage ?: it.userMessage
                    )
                }
            }
        }

        viewModelScope.launch {
            arEngine.events.collect { event ->
                when (event) {
                    is ArEvent.RecognitionSignalEmitted -> resolveTarget(event.signal)
                    is ArEvent.PlaneAnchorPlaced -> _uiState.update {
                        it.copy(
                            overlayState = it.overlayState.copy(pinnedToSpace = true),
                            reenactmentState = it.reenactmentState.copy(isAnchored = true),
                            userMessage = "Story marker pinned."
                        )
                    }
                    is ArEvent.GeospatialAnchorPlaced -> _uiState.update {
                        it.copy(
                            overlayState = it.overlayState.copy(pinnedToSpace = true),
                            reenactmentState = it.reenactmentState.copy(isAnchored = true),
                            userMessage = "Geospatial ${event.strategy.name.lowercase()} anchor placed."
                        )
                    }
                    is ArEvent.CapabilitiesUpdated -> {
                        if (!event.depthSupported) {
                            _uiState.update {
                                it.copy(userMessage = "Depth is unavailable. Plane placement will still work when surfaces are tracked.")
                            }
                        }
                    }
                    is ArEvent.SessionMessage -> _uiState.update { it.copy(userMessage = event.message) }
                }
            }
        }
    }

    private fun observeAudioState() {
        viewModelScope.launch {
            audioGuidePlayer.state.collect { playerState ->
                _uiState.update { it.copy(audioPlayerState = playerState) }
            }
        }
    }

    private fun loadManualCandidates() {
        viewModelScope.launch {
            contentRepository.observeTargets().collect { targets ->
                _uiState.update { it.copy(manualCandidates = targets) }
            }
        }
    }

    private fun configureAuthoredArRules() {
        viewModelScope.launch {
            val targets = contentRepository.observeTargets().first()
            val bindings = targets
                .flatMap { target -> contentRepository.getRecognitionRulesForTarget(target.id) }
                .filter { it.type == RecognitionRuleType.AugmentedImage }
                .mapNotNull { rule ->
                    val image = rule.augmentedImageRule ?: return@mapNotNull null
                    AugmentedImageBinding(
                        imageDatabaseKey = image.imageDatabaseKey,
                        referenceImageName = image.referenceImageName,
                        targetId = rule.targetId
                    )
                }
            arEngine.configure(
                ArSessionConfiguration(
                    augmentedImagesEnabled = false,
                    imageBindings = bindings,
                    geospatialEnabled = false,
                    depthEnabledWhenSupported = true
                )
            )
        }
    }

    private suspend fun resolveTarget(signal: RecognitionSignal): HeritageTarget? {
        _uiState.update {
            it.copy(
                recognitionState = RecognitionState.Resolving,
                overlayState = it.overlayState.copy(loading = true),
                userMessage = "Loading the authored story..."
            )
        }
        val target = resolveTargetUseCase(signal)
        val scene = target?.let { getStorySceneUseCase(it.defaultSceneId) }
        val actions = scene?.let { contentRepository.getActions(it.actionIds) }.orEmpty()
        val reenactment = scene?.reenactmentConfigId?.let { configId ->
            getReenactmentConfigUseCase(configId)?.let { config ->
                ReenactmentRuntimeState(
                    config = config,
                    timeline = parseReenactmentTimelineUseCase(config),
                    playbackState = ReenactmentPlaybackState.Ready,
                    isAnchored = uiState.value.overlayState.pinnedToSpace,
                    safetyRadiusSatisfied = true,
                    spatialAudioEnabled = config.spatialAudioAssetId != null,
                    message = "Living-history scene ready."
                )
            }
        } ?: ReenactmentRuntimeState()
        _uiState.update {
            it.copy(
                recognitionState = if (target != null && scene != null) {
                    RecognitionState.TargetResolved
                } else {
                    RecognitionState.NoReliableTarget
                },
                activeTarget = target,
                activeScene = scene,
                availableActions = actions,
                reenactmentState = reenactment,
                overlayState = it.overlayState.copy(
                    isVisible = scene != null,
                    loading = false
                ),
                fallbackMode = if (scene == null) FallbackMode.ManualPicker else FallbackMode.None,
                userMessage = if (scene == null) {
                    "No reliable target was resolved. Choose the authored target manually."
                } else {
                    null
                }
            )
        }
        return target
    }

    private fun preparePlacementForResolvedTarget(target: HeritageTarget) {
        when (target.kind) {
            HeritageTargetKind.Monument,
            HeritageTargetKind.Building -> {
                arEngine.requestPlanePlacement(target)
                _uiState.update {
                    it.copy(
                        overlayState = it.overlayState.copy(pinnedToSpace = false),
                        userMessage = if (it.cameraPermissionGranted && it.installState == InstallState.UpToDate) {
                            "Story loaded. Tap a stable surface to pin ${target.displayName} in AR."
                        } else {
                            "Story loaded. Grant camera access and install/update ARCore to pin it in AR."
                        }
                    )
                }
            }
            HeritageTargetKind.Painting,
            HeritageTargetKind.OldPhoto -> {
                _uiState.update {
                    it.copy(
                        userMessage = "Story loaded. Use painting scan for image-anchored AR, or read the screen-space story now."
                    )
                }
            }
        }
    }

    private fun openDetail() {
        val targetId = uiState.value.activeTarget?.id ?: return
        _effects.tryEmit(ArViewerEffect.OpenDetail(targetId))
    }

    private fun playAudioGuide() {
        viewModelScope.launch {
            val scene = uiState.value.activeScene ?: return@launch
            val assetId = scene.audioGuideAssetId ?: return@launch
            val asset = contentRepository.getMediaAsset(assetId) ?: return@launch
            val offlineFile = assetDownloadRepository.cachedFile(asset)
            audioGuidePlayer.play(
                if (offlineFile != null) {
                    asset.copy(uri = offlineFile.toURI().toString())
                } else {
                    asset
                }
            )
        }
    }

    private fun openMap() {
        val target = uiState.value.activeTarget ?: return
        _effects.tryEmit(
            ArViewerEffect.OpenMap(
                latitude = target.mapPoint.latitude,
                longitude = target.mapPoint.longitude,
                label = target.mapPoint.label ?: target.displayName
            )
        )
    }

    private fun openPrimaryReference() {
        viewModelScope.launch {
            val referenceId = uiState.value.activeTarget?.externalReferenceIds?.firstOrNull() ?: return@launch
            val reference = contentRepository.getExternalReference(referenceId) ?: return@launch
            _effects.tryEmit(ArViewerEffect.OpenExternalReference(reference.url))
        }
    }

    private fun askAssistant() {
        viewModelScope.launch {
            val target = uiState.value.activeTarget ?: return@launch
            val scene = uiState.value.activeScene ?: return@launch
            val result = generateAiEnrichmentUseCase(
                AiEnrichmentRequest(
                    targetId = target.id,
                    sceneId = scene.id,
                    kind = AiEnrichmentKind.TargetScopedQuestion,
                    locale = target.primaryLocale,
                    audience = AiAudience.General,
                    question = "What should I notice first at this site?"
                )
            )
            _uiState.update { it.copy(userMessage = result.text) }
        }
    }

    private fun isPaintingDatabaseBundled(): Boolean =
        appContext?.let { context ->
        runCatching {
                context.assets.open(MILESTONE_IMAGE_DB_ASSET_PATH).use { true }
            }.getOrDefault(false)
        } ?: true

    private companion object {
        const val MILESTONE_IMAGE_DB_ASSET_PATH = "ar/louvre_paintings_m1.imgdb"
    }
}

private fun PlacementMode.toAnchorStrategy(): AnchorStrategy =
    when (this) {
        PlacementMode.TerrainAnchor -> AnchorStrategy.Terrain
        PlacementMode.RooftopAnchor -> AnchorStrategy.Rooftop
        PlacementMode.GeospatialAnchor -> AnchorStrategy.Wgs84
        else -> AnchorStrategy.LocalPlaneFallback
    }
