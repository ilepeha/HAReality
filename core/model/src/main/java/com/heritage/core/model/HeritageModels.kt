package com.heritage.core.model

enum class HeritageTargetKind { Monument, Building, Painting, OldPhoto }

enum class RecognitionRuleType { AugmentedImage, GeospatialSite, PlanePlacement, ManualSelection, QrCode, NfcTag }

enum class StorySceneType {
    monument_battle_reenactment,
    monument_speech_scene,
    building_history_tour,
    painting_story_overlay,
    photo_restoration_scene,
    historical_character_narration
}

enum class BodyBlockType { Paragraph, Quote, FactCard, Timeline, Caption, Quiz }

enum class MediaAssetType { Audio, Video, Image, Model3d, Subtitle, Transcript }

enum class DownloadPolicy { Bundled, Prefetch, OnDemand, RemoteOnly }

enum class AppActionKind {
    LearnMore,
    Listen,
    ShowMap,
    WatchVideo,
    OpenReference,
    ReplayScene,
    ChangeLanguage,
    AskAssistant,
    TakeQuiz,
    AskCustomQuestion
}

enum class PlacementMode {
    PlaneHitTest,
    DepthHitTest,
    GeospatialAnchor,
    TerrainAnchor,
    RooftopAnchor,
    StreetscapeGeometry,
    ManualScreenSpace
}

enum class ReenactmentType { CharacterNarration, PropReconstruction, BattleBeat, GuidedMarker }

enum class LoopPolicy { PlayOnce, Loop, LoopUntilDismissed }

enum class OcclusionMode { None, DepthWhenAvailable, RequiredDepth }

data class MapPoint(
    val latitude: Double,
    val longitude: Double,
    val label: String? = null
)

data class HeritageTarget(
    val id: String,
    val kind: HeritageTargetKind,
    val displayName: String,
    val subtitle: String,
    val shortDescription: String,
    val primaryLocale: String,
    val tags: List<String>,
    val recognitionRuleIds: List<String>,
    val defaultSceneId: String,
    val mapPoint: MapPoint,
    val externalReferenceIds: List<String>
)

data class RecognitionRule(
    val id: String,
    val targetId: String,
    val type: RecognitionRuleType,
    val fallbackRuleIds: List<String>,
    val augmentedImageRule: AugmentedImageRule? = null,
    val geospatialSiteRule: GeospatialSiteRule? = null,
    val planePlacementRule: PlanePlacementRule? = null,
    val qrCodeRule: QrCodeRule? = null
)

data class QrCodeRule(
    val codeValue: String
)

data class AugmentedImageRule(
    val imageDatabaseKey: String,
    val referenceImageName: String,
    val physicalWidthMeters: Float?,
    val minimumQualityScore: Float,
    val fixedImage: Boolean
)

data class GeospatialSiteRule(
    val latitude: Double,
    val longitude: Double,
    val radiusMeters: Float,
    val headingCentreDegrees: Float?,
    val headingToleranceDegrees: Float?,
    val requiresVps: Boolean,
    val preferredPlacementMode: PlacementMode
)

data class PlanePlacementRule(
    val preferredPlacementMode: PlacementMode,
    val allowDepthPoints: Boolean,
    val allowEstimatedPlanes: Boolean,
    val placementInstruction: String
)

data class StoryScene(
    val id: String,
    val targetId: String,
    val sceneType: StorySceneType,
    val title: String,
    val summary: String,
    val bodyBlocks: List<BodyBlock>,
    val audioGuideAssetId: String?,
    val videoAssetIds: List<String>,
    val actionIds: List<String>,
    val reenactmentConfigId: String?,
    val estimatedDurationSeconds: Int
)

data class BodyBlock(
    val type: BodyBlockType,
    val text: String,
    val spokenVariant: String?,
    val audienceVariant: String?,
    val quizBlock: QuizBlock? = null,
    val id: String = ""
)

data class QuizBlock(
    val question: String,
    val options: List<String>,
    val correctOptionIndex: Int,
    val feedbackCorrect: String,
    val feedbackIncorrect: String
)

data class MediaAsset(
    val id: String,
    val type: MediaAssetType,
    val uri: String,
    val cacheKey: String,
    val checksum: String?,
    val mimeType: String,
    val durationMs: Long?,
    val languageTag: String,
    val downloadPolicy: DownloadPolicy
)

data class ExternalReference(
    val id: String,
    val label: String,
    val url: String,
    val sourceName: String,
    val kind: String
)

data class AppAction(
    val id: String,
    val kind: AppActionKind,
    val label: String,
    val payload: String
)

data class ReenactmentConfig(
    val id: String,
    val type: ReenactmentType,
    val placementStrategy: PlacementMode,
    val modelAssetIds: List<String>,
    val animationClipIds: List<String>,
    val timelineSteps: List<String>,
    val loopPolicy: LoopPolicy,
    val occlusionMode: OcclusionMode,
    val safetyRadiusMeters: Float = 1.5f,
    val spatialAudioAssetId: String? = null
)

enum class ArAvailability { Unknown, Checking, Supported, Unsupported }

enum class PermissionState { Unknown, CameraNeeded, CameraDenied, FineLocationNeeded, Granted }

enum class InstallState { Unknown, UpToDate, InstallRequired, UpdateRequired, UserDeclined }

enum class TrackingState { NotStarted, Tracking, Limited, Lost, Paused }

enum class GeospatialSupportState { Unknown, Checking, Supported, Unsupported }

enum class VpsAvailabilityState {
    Unknown,
    Checking,
    Available,
    Unavailable,
    NetworkError,
    NotAuthorised,
    ResourceExhausted,
    Error
}

enum class GeospatialAccuracyState { Unknown, Acquiring, Usable, Weak, Unusable }

enum class AnchorStrategy { Terrain, Rooftop, Wgs84, LocalPlaneFallback }

data class Viewpoint(
    val latitude: Double,
    val longitude: Double,
    val headingDegrees: Float?,
    val horizontalAccuracyMeters: Double? = null
)

data class GeospatialStatus(
    val supportState: GeospatialSupportState = GeospatialSupportState.Unknown,
    val vpsAvailability: VpsAvailabilityState = VpsAvailabilityState.Unknown,
    val accuracyState: GeospatialAccuracyState = GeospatialAccuracyState.Unknown,
    val earthTrackingState: TrackingState = TrackingState.NotStarted,
    val horizontalAccuracyMeters: Double? = null,
    val verticalAccuracyMeters: Double? = null,
    val headingAccuracyDegrees: Double? = null,
    val selectedAnchorStrategy: AnchorStrategy? = null,
    val userMessage: String? = null
)

enum class RecognitionState {
    Idle,
    LoadingDatabase,
    Resolving,
    TargetResolved,
    NoReliableTarget,
    PoorImageTargetQuality
}

enum class FallbackMode { None, NonArDetails, ManualPicker, Offline, UnsupportedDevice }

data class OverlayState(
    val isVisible: Boolean = false,
    val loading: Boolean = false,
    val canReplay: Boolean = true,
    val pinnedToSpace: Boolean = false,
    val detailCardExpanded: Boolean = false
)

enum class ReenactmentPlaybackState { NotLoaded, Ready, Playing, Paused, Completed, Dismissed, Degraded }

data class ReenactmentTimelineStep(
    val id: String,
    val offsetMs: Long,
    val animationClipId: String?,
    val narrationAssetId: String?,
    val caption: String
)

data class ReenactmentRuntimeState(
    val config: ReenactmentConfig? = null,
    val timeline: List<ReenactmentTimelineStep> = emptyList(),
    val playbackState: ReenactmentPlaybackState = ReenactmentPlaybackState.NotLoaded,
    val activeStepIndex: Int = 0,
    val isAnchored: Boolean = false,
    val safetyRadiusSatisfied: Boolean = true,
    val spatialAudioEnabled: Boolean = false,
    val message: String? = null
)

enum class AssetAvailability { Unknown, RemoteOnly, Queued, Downloading, AvailableOffline, Failed, ChecksumMismatch, Evicted }

data class AssetCacheState(
    val assetId: String,
    val availability: AssetAvailability = AssetAvailability.Unknown,
    val bytesDownloaded: Long = 0,
    val totalBytes: Long? = null,
    val retryCount: Int = 0,
    val message: String? = null
)

enum class SyncStatus { Idle, Running, Succeeded, Failed, Offline }

data class ContentSyncState(
    val status: SyncStatus = SyncStatus.Idle,
    val lastSuccessfulSyncEpochMs: Long? = null,
    val storageUsedBytes: Long = 0,
    val storageQuotaBytes: Long = 250L * 1024L * 1024L,
    val message: String? = null
)

enum class AiAudience { General, Children, Expert, Accessibility }

enum class AiEnrichmentKind { Summary, NarrationDraft, Translation, AudienceRewrite, TargetScopedQuestion }

enum class AiSafetyState { Allowed, Blocked, NeedsReview }

enum class AiActionKind { LearnMore, Listen, ShowMap, OpenReference, ReplayScene, ChangeLanguage, AskAssistant }

data class AiEnrichmentRequest(
    val targetId: String,
    val sceneId: String,
    val kind: AiEnrichmentKind,
    val locale: String,
    val audience: AiAudience,
    val question: String? = null
)

data class AiSuggestedAction(
    val kind: AiActionKind,
    val label: String,
    val payload: String
)

data class AiEnrichmentResult(
    val request: AiEnrichmentRequest,
    val text: String,
    val citations: List<String>,
    val suggestedActions: List<AiSuggestedAction>,
    val safetyState: AiSafetyState,
    val cacheKey: String
)

data class AudioPlayerState(
    val assetId: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long? = null,
    val errorMessage: String? = null
)

data class VideoPlayerState(
    val isPlaying: Boolean = false,
    val activeVideoId: String? = null
)

data class ArExperienceUiState(
    val arAvailability: ArAvailability = ArAvailability.Unknown,
    val permissionState: PermissionState = PermissionState.Unknown,
    val cameraPermissionGranted: Boolean = false,
    val fineLocationPermissionGranted: Boolean = false,
    val installState: InstallState = InstallState.Unknown,
    val trackingState: TrackingState = TrackingState.NotStarted,
    val geospatialStatus: GeospatialStatus = GeospatialStatus(),
    val recognitionState: RecognitionState = RecognitionState.Idle,
    val activeTarget: HeritageTarget? = null,
    val activeScene: StoryScene? = null,
    val availableActions: List<AppAction> = emptyList(),
    val overlayState: OverlayState = OverlayState(),
    val audioPlayerState: AudioPlayerState = AudioPlayerState(),
    val videoPlayerState: VideoPlayerState = VideoPlayerState(),
    val reenactmentState: ReenactmentRuntimeState = ReenactmentRuntimeState(),
    val syncState: ContentSyncState = ContentSyncState(),
    val fallbackMode: FallbackMode = FallbackMode.None,
    val manualCandidates: List<HeritageTarget> = emptyList(),
    val userMessage: String? = null
)

sealed interface RecognitionSignal {
    data class AugmentedImageMatched(
        val referenceImageName: String,
        val imageDatabaseKey: String,
        val qualityScore: Float
    ) : RecognitionSignal

    data class QrCodeMatched(
        val codeValue: String
    ) : RecognitionSignal

    data class PlanePlacementRequested(val targetId: String) : RecognitionSignal

    data class GeospatialTargetResolved(
        val targetId: String,
        val anchorStrategy: AnchorStrategy
    ) : RecognitionSignal

    data class ManualTargetSelected(val targetId: String) : RecognitionSignal
}
