package com.heritage.feature.arviewer

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import android.util.Log
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.heritage.core.common.Observability
import com.heritage.core.ar.ArEvent
import com.heritage.core.ar.ArModelLoadResult
import com.heritage.core.ar.ArModelLoadState
import com.heritage.core.ar.ArModelSource
import com.heritage.core.ar.ArModelService
import com.heritage.core.ar.ArPlacementService
import com.heritage.core.ar.PlacementResult
import com.heritage.core.ar.ArSessionService
import com.heritage.core.model.ArCatalogItem
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.HeritageTargetKind
import com.heritage.core.model.MapPoint
import com.heritage.core.model.TrackingState
import com.heritage.data.content.InteractionHistoryEntry
import com.heritage.data.content.UserPreferencesRepository
import com.heritage.data.content.scanner.ArCatalogService
import com.heritage.data.content.scanner.ArInteractionHistoryService
import com.heritage.data.content.scanner.ArLaunchService
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

sealed class PlacementReadiness {
    data object LoadingModel : PlacementReadiness()
    data object ImprovingTracking : PlacementReadiness()
    data object SearchingSurface : PlacementReadiness()
    data object ReadyOnPlane : PlacementReadiness()
    data object FallbackAvailable : PlacementReadiness()
    data object Placed : PlacementReadiness()
    data class Error(val message: String) : PlacementReadiness()
}

data class InAppArUiState(
    val item: ArCatalogItem? = null,
    val isLoading: Boolean = true,
    val inAppArReady: Boolean = false,
    val modelState: ArModelLoadState = ArModelLoadState.Idle,
    val message: String? = null,
    val placementRequested: Boolean = false,
    val placementCompleted: Boolean = false,
    val savedToHistory: Boolean = false,
    val trackingState: TrackingState = TrackingState.NotStarted,
    val canOpenExternalFallback: Boolean = false,
    val canPlace: Boolean = false,
    val canPlaceOnSurface: Boolean = false,
    val canPlaceInFrontOfCamera: Boolean = false,
    val placementReadiness: PlacementReadiness = PlacementReadiness.LoadingModel,
    val showStabilityFallback: Boolean = false,
    val statusBadgeLabel: String = "Loading model",
    val statusBadgeColor: Color = Color(0xFF8A6E45)
)

@HiltViewModel
class InAppArViewModel @Inject constructor(
    private val arCatalogService: ArCatalogService,
    private val arSessionService: ArSessionService,
    private val arModelService: ArModelService,
    private val arPlacementService: ArPlacementService,
    private val arLaunchService: ArLaunchService,
    private val arInteractionHistoryService: ArInteractionHistoryService,
    private val userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(InAppArUiState())
    val uiState: StateFlow<InAppArUiState> = _uiState.asStateFlow()

    private var currentTarget: HeritageTarget? = null
    private var modelReadyAtMs: Long? = null
    private var fallbackEnabledAtMs: Long? = null
    private val fallbackDelayMs = 6_000L
    private var lastPlacementMode: String = "unknown"
    private var failedPlacementAttempts: Int = 0
    private val modelLoadTimeoutMs = 5_000L
    private val maxLocalModelBytes = 4 * 1024 * 1024

    init {
        viewModelScope.launch {
            arSessionService.events.collect { event ->
                if (event is ArEvent.PlaneAnchorPlaced) {
                    val itemName = _uiState.value.item?.name ?: "Object"
                    _uiState.update {
                        it.copy(
                            placementCompleted = true,
                            placementRequested = false,
                            message = "$itemName placed in AR.",
                            placementReadiness = PlacementReadiness.Placed,
                            statusBadgeLabel = "Placed",
                            statusBadgeColor = Color(0xFF405C53)
                        )
                    }
                    savePlacementHistory()
                }
            }
        }
        viewModelScope.launch {
            arSessionService.trackingDiagnostics.collect { diagnostics ->
                _uiState.update {
                    val modelReady = it.modelState is ArModelLoadState.Ready
                    val now = System.currentTimeMillis()
                    val canPlaceOnSurface =
                        it.inAppArReady &&
                            modelReady &&
                            diagnostics.hasHorizontalPlane &&
                            diagnostics.trackingState == TrackingState.Tracking
                    val fallbackActive =
                        modelReady &&
                            diagnostics.canPlaceInFrontOfCamera &&
                            !canPlaceOnSurface &&
                        modelReadyAtMs != null && now - (modelReadyAtMs ?: now) >= fallbackDelayMs
                    if (android.os.Build.TYPE != "user") {
                        Log.d(
                            "InAppArScreen",
                            "AR debug: trackingState=${diagnostics.trackingState}, " +
                                "trackingFailureReason=${diagnostics.trackingFailureReason}, " +
                                "detectedPlaneCount=${diagnostics.detectedPlaneCount}, " +
                                "hasHorizontalPlane=${diagnostics.hasHorizontalPlane}, " +
                                "hitTestAvailable=${diagnostics.hitTestAvailable}, " +
                                "planeDetectionEnabled=${diagnostics.planeDetectionEnabled}, " +
                                "modelReady=$modelReady, canPlaceOnPlane=$canPlaceOnSurface, " +
                                "canPlaceInFrontFallback=$fallbackActive"
                        )
                    }
                    if (fallbackActive && fallbackEnabledAtMs == null) {
                        fallbackEnabledAtMs = now
                    }
                    val readiness = when {
                        it.placementCompleted -> PlacementReadiness.Placed
                        !modelReady -> PlacementReadiness.LoadingModel
                        canPlaceOnSurface -> PlacementReadiness.ReadyOnPlane
                        fallbackActive -> PlacementReadiness.FallbackAvailable
                        diagnostics.trackingState != TrackingState.Tracking -> PlacementReadiness.ImprovingTracking
                        else -> PlacementReadiness.SearchingSurface
                    }
                    val badge = when (readiness) {
                        PlacementReadiness.Placed -> "Placed" to Color(0xFF405C53)
                        PlacementReadiness.ReadyOnPlane -> "Ready" to Color(0xFF405C53)
                        PlacementReadiness.FallbackAvailable -> "Preview placement" to Color(0xFF8A6E45)
                        PlacementReadiness.ImprovingTracking -> "Tracking limited" to Color(0xFF8A6E45)
                        PlacementReadiness.SearchingSurface -> "Finding surface" to Color(0xFF8A6E45)
                        PlacementReadiness.LoadingModel -> "Loading model" to Color(0xFF8A6E45)
                        is PlacementReadiness.Error -> "Error" to Color(0xFF8A6E45)
                    }
                    val message = when (readiness) {
                        PlacementReadiness.ReadyOnPlane ->
                            "Surface found. Place ${it.item?.name ?: "object"}."
                        PlacementReadiness.FallbackAvailable ->
                            "Still finding a surface. You can place a preview in front of you."
                        PlacementReadiness.ImprovingTracking ->
                            diagnostics.trackingFailureReason?.ifBlank { "Move slowly and point at a textured, well-lit surface." }
                                ?: "Move slowly and point at a textured, well-lit surface."
                        PlacementReadiness.SearchingSurface -> "Move your phone slowly to find a surface."
                        else -> it.message
                    }
                    it.copy(
                        trackingState = diagnostics.trackingState,
                        canPlaceOnSurface = canPlaceOnSurface,
                        canPlaceInFrontOfCamera = readiness == PlacementReadiness.FallbackAvailable,
                        canPlace = !it.showStabilityFallback && (canPlaceOnSurface || readiness == PlacementReadiness.FallbackAvailable),
                        placementReadiness = readiness,
                        statusBadgeLabel = badge.first,
                        statusBadgeColor = badge.second,
                        message = message
                    )
                }
            }
        }
    }

    fun loadItem(context: Context, itemId: String) {
        viewModelScope.launch {
            val item = arCatalogService.getArCatalogItemById(itemId)
            if (item == null) {
                _uiState.update {
                    it.copy(isLoading = false, message = "AR object not found.")
                }
                return@launch
            }
            val availability = arSessionService.checkAvailability(context)
            val resolvedModel = arModelService.resolveModel(item)
            currentTarget = item.toPlacementTarget()
            val modelState = when (resolvedModel) {
                is ArModelLoadResult.Available -> {
                    val budgetFailure = localModelBudgetFailureMessage(context, resolvedModel.source)
                    if (budgetFailure != null) {
                        ArModelLoadState.Failed(budgetFailure)
                    } else {
                        withTimeoutOrNull(modelLoadTimeoutMs) {
                            withContext(Dispatchers.Default) {
                                arSessionService.loadModel(resolvedModel.source, resolvedModel.scale)
                            }
                        } ?: ArModelLoadState.Failed(
                            "Model loading timed out. Try again or open Google AR Viewer."
                        )
                    }
                }
                is ArModelLoadResult.Unavailable -> ArModelLoadState.Failed(resolvedModel.reason)
                is ArModelLoadResult.Error -> ArModelLoadState.Failed(resolvedModel.message)
            }
            val canInAppPlace = availability.canUseInAppAr && modelState is ArModelLoadState.Ready
            Observability.record(
                name = "in_app_ar_model_load",
                attributes = mapOf(
                    "itemId" to item.id,
                    "status" to modelState::class.simpleName.orEmpty(),
                    "inAppReady" to canInAppPlace.toString()
                )
            )
            if (modelState is ArModelLoadState.Ready) {
                modelReadyAtMs = System.currentTimeMillis()
                fallbackEnabledAtMs = null
            }
            val badge = when {
                modelState is ArModelLoadState.Failed -> "Model unavailable" to Color(0xFF8A6E45)
                modelState is ArModelLoadState.Loading -> "Loading model" to Color(0xFF8A6E45)
                !availability.canUseInAppAr -> "AR unavailable" to Color(0xFF8A6E45)
                _uiState.value.trackingState != TrackingState.Tracking -> "Tracking limited" to Color(0xFF8A6E45)
                else -> "Ready to place" to Color(0xFF405C53)
            }
            _uiState.update {
                it.copy(
                    item = item,
                    isLoading = false,
                    inAppArReady = canInAppPlace,
                    modelState = modelState,
                    canOpenExternalFallback = !item.arModelUrl.isNullOrBlank(),
                    canPlace = false,
                    canPlaceOnSurface = false,
                    canPlaceInFrontOfCamera = false,
                    placementReadiness = if (modelState is ArModelLoadState.Failed) {
                        PlacementReadiness.Error(modelState.message)
                    } else {
                        PlacementReadiness.LoadingModel
                    },
                    statusBadgeLabel = badge.first,
                    statusBadgeColor = badge.second,
                    message = when {
                        modelState is ArModelLoadState.Loading -> "Loading ${item.name}…"
                        modelState is ArModelLoadState.Ready && availability.canUseInAppAr ->
                            "Move your phone to find a surface, then place ${item.name}."
                        modelState is ArModelLoadState.Failed -> modelState.message
                        else -> availability.message ?: "In-app AR is not ready for this model."
                    }
                )
            }
            if (availability.canUseInAppAr) {
                arSessionService.configureForPlacement(item.id)
            }
        }
    }

    fun requestPlacement() {
        val target = currentTarget ?: return
        val state = _uiState.value
        if (state.showStabilityFallback) return
        if (android.os.Build.TYPE != "user") {
            val diagnostics = arSessionService.trackingDiagnostics.value
            Log.d(
                "InAppArScreen",
                "placement_attempt ts=${System.currentTimeMillis()} itemId=${state.item?.id} " +
                    "trackingState=${state.trackingState} planeCount=${diagnostics.detectedPlaneCount} " +
                    "canPlaceOnSurface=${state.canPlaceOnSurface} canPlaceInFront=${state.canPlaceInFrontOfCamera} " +
                    "readiness=${state.placementReadiness}"
            )
        }
        if (state.modelState !is ArModelLoadState.Ready) {
            _uiState.update {
                it.copy(
                    message = "Loading model…",
                    statusBadgeLabel = "Loading model",
                    statusBadgeColor = Color(0xFF8A6E45)
                )
            }
            return
        }
        if (state.trackingState != TrackingState.Tracking) {
            if (state.canPlaceInFrontOfCamera) {
                placeInFrontOfCamera(target)
                return
            }
            _uiState.update {
                it.copy(
                    message = "Move slowly and point at a textured, well-lit surface.",
                    statusBadgeLabel = "Tracking limited",
                    statusBadgeColor = Color(0xFF8A6E45),
                    placementReadiness = PlacementReadiness.ImprovingTracking
                )
            }
            return
        }
        if (state.canPlaceOnSurface) {
            placeOnSurface(target)
            return
        }
        _uiState.update {
            it.copy(
                message = "Move your phone slowly to find a surface.",
                placementReadiness = PlacementReadiness.SearchingSurface,
                statusBadgeLabel = "Finding surface",
                statusBadgeColor = Color(0xFF8A6E45)
            )
        }
    }

    private fun placeOnSurface(target: HeritageTarget) {
        _uiState.update { it.copy(placementRequested = true, message = "Placing ${target.displayName} on surface…") }
        lastPlacementMode = "plane_anchor"
        val result = arPlacementService.placeLoadedModelOnSurface(target)
        if (android.os.Build.TYPE != "user") {
            Log.d("InAppArScreen", "place_on_surface result=$result")
        }
        if (!result.success) {
            handlePlacementFailure(result, PlacementReadiness.SearchingSurface)
        } else {
            Observability.record(
                name = "in_app_ar_placement",
                attributes = mapOf("mode" to "surface", "result" to "success")
            )
        }
    }

    private fun placeInFrontOfCamera(target: HeritageTarget) {
        _uiState.update {
            it.copy(
                placementRequested = true,
                placementCompleted = false,
                message = "Placing ${target.displayName} in front of you…"
            )
        }
        lastPlacementMode = "front_of_camera_preview"
        val result = arPlacementService.placeLoadedModel(target)
        if (android.os.Build.TYPE != "user") {
            Log.d("InAppArScreen", "place_in_front result=$result")
        }
        if (!result.success) {
            handlePlacementFailure(result, PlacementReadiness.FallbackAvailable)
            return
        }
        Observability.record(
            name = "in_app_ar_placement",
            attributes = mapOf("mode" to "front_of_camera", "result" to "success")
        )
        _uiState.update {
            it.copy(
                placementRequested = true,
                placementCompleted = false,
                message = "Placed in front of you. Move around to inspect it.",
                placementReadiness = PlacementReadiness.FallbackAvailable,
                statusBadgeLabel = "Placed",
                statusBadgeColor = Color(0xFF405C53),
                showStabilityFallback = false
            )
        }
    }

    private fun handlePlacementFailure(
        result: PlacementResult,
        readiness: PlacementReadiness
    ) {
        failedPlacementAttempts += 1
        val message = when (result.reason) {
            "model_not_loaded" -> "Model is still loading. Try again in a moment."
            "session_not_ready" -> "AR session is still starting. Try again shortly."
            "tracking_limited" -> "Tracking is limited. Move slowly and improve lighting."
            "no_plane" -> "No surface found yet. Point at a textured floor or table."
            "hit_test_failed" -> "Surface detection is unstable. Try a nearby area."
            "fallback_pose_unavailable" -> "We couldn’t estimate a safe placement position."
            "renderer_error" -> "In-app AR preview could not render this model."
            else -> result.message ?: "We couldn’t place this model. Try again."
        }
        val shouldEnterStabilityMode = failedPlacementAttempts >= 2
        _uiState.update {
            it.copy(
                placementRequested = false,
                message = if (shouldEnterStabilityMode) {
                    "Google AR Viewer works better on this device for now."
                } else {
                    message
                },
                statusBadgeLabel = if (shouldEnterStabilityMode) "In-app AR unstable" else "Placement failed",
                statusBadgeColor = Color(0xFF8A6E45),
                placementReadiness = readiness,
                showStabilityFallback = shouldEnterStabilityMode,
                canPlace = !shouldEnterStabilityMode && it.canPlace
            )
        }
        if (android.os.Build.TYPE != "user") {
            Log.d(
                "InAppArScreen",
                "placement_attempt failed reason=${result.reason} message=${result.message} " +
                    "attempts=$failedPlacementAttempts showStabilityMode=$shouldEnterStabilityMode"
            )
        }
        Observability.record(
            name = "in_app_ar_placement",
            attributes = mapOf(
                "mode" to lastPlacementMode,
                "result" to "failure",
                "reason" to (result.reason ?: "unknown")
            )
        )
    }

    fun resetPlacement() {
        val target = currentTarget ?: return
        arPlacementService.resetPlacement(target)
        failedPlacementAttempts = 0
        _uiState.update {
            it.copy(
                placementRequested = true,
                placementCompleted = false,
                savedToHistory = false,
                message = "Placement reset. Move your phone slowly to find a surface.",
                statusBadgeLabel = "Finding surface",
                statusBadgeColor = Color(0xFF8A6E45),
                placementReadiness = PlacementReadiness.SearchingSurface,
                showStabilityFallback = false
            )
        }
    }

    fun clearStabilityFallback() {
        failedPlacementAttempts = 0
        _uiState.update {
            it.copy(
                showStabilityFallback = false,
                message = "Trying in-app AR again. Move slowly to find a surface."
            )
        }
    }

    fun releaseSession() {
        arSessionService.release()
    }

    fun attachSession(activity: Activity, container: FrameLayout) {
        arSessionService.attach(activity, container)
    }

    fun openExternalFallback(context: Context) {
        val item = uiState.value.item ?: return
        val result = arLaunchService.launchAr(context, item)
        _uiState.update {
            it.copy(message = result.message ?: "Opening Google AR Viewer…")
        }
        if (result.success) {
            viewModelScope.launch {
                arInteractionHistoryService.saveArInteractionToHistory(item, action = "external_placed")
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = item.name,
                        category = "AR object",
                        timeLabel = "Just now"
                    )
                )
            }
        }
    }

    private fun savePlacementHistory() {
        val item = uiState.value.item ?: return
        if (uiState.value.savedToHistory) return
        val modelState = uiState.value.modelState
        val modelSource = if (modelState is ArModelLoadState.Ready) {
            when (val source = modelState.source) {
                is ArModelSource.LocalAsset -> "asset:${source.assetPath}"
                is ArModelSource.RemoteUrl -> source.url
            }
        } else {
            ""
        }
        viewModelScope.launch {
            runCatching {
                arInteractionHistoryService.saveArInteractionToHistory(
                    item = item,
                    action = "in_app_placed",
                    extraMetadata = mapOf(
                        "eventKind" to "in_app_ar_placement",
                        "modelSource" to modelSource,
                        "inApp" to "true",
                        "trackingState" to uiState.value.trackingState.name,
                        "placementMode" to lastPlacementMode
                    )
                )
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = item.name,
                        category = "In-app AR placement",
                        timeLabel = "Just now"
                    )
                )
            }.onSuccess {
                _uiState.update { it.copy(savedToHistory = true) }
            }.onFailure {
                _uiState.update { it.copy(message = "Object placed, but saving history failed.") }
            }
        }
    }

    private fun ArCatalogItem.toPlacementTarget(): HeritageTarget =
        HeritageTarget(
            id = id,
            kind = HeritageTargetKind.Monument,
            displayName = name,
            subtitle = location ?: "AR object",
            shortDescription = description,
            primaryLocale = "en",
            tags = listOf("camera_ar"),
            recognitionRuleIds = emptyList(),
            defaultSceneId = "in_app_ar_$id",
            mapPoint = MapPoint(0.0, 0.0, location ?: name),
            externalReferenceIds = emptyList()
        )

    private fun localModelBudgetFailureMessage(
        context: Context,
        source: ArModelSource
    ): String? {
        val localSource = source as? ArModelSource.LocalAsset ?: return null
        val sizeBytes = runCatching {
            context.assets.open(localSource.assetPath).use { it.available() }
        }.getOrElse {
            return "Model asset could not be read from this build."
        }
        if (sizeBytes <= maxLocalModelBytes) return null
        return "Model is too large for reliable in-app placement on this device build."
    }
}

@Composable
fun InAppArScreen(
    itemId: String,
    onBack: () -> Unit,
    viewModel: InAppArViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.loadItem(context, itemId)
        }
    }

    LaunchedEffect(itemId) {
        val cameraGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (cameraGranted) {
            viewModel.loadItem(context, itemId)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (state.inAppArReady && activity != null) {
            AndroidView(
                factory = { FrameLayout(it).also { container -> viewModel.attachSession(activity, container) } },
                update = { container -> viewModel.attachSession(activity, container) },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(Unit) {
                onDispose { viewModel.releaseSession() }
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 12.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFFFAF7F0).copy(alpha = 0.88f),
            shadowElevation = 10.dp,
            tonalElevation = 4.dp
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .border(1.dp, Color(0xFFD8D0C3).copy(alpha = 0.75f), RoundedCornerShape(22.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = state.item?.name ?: "In-app AR",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1F2522),
                            fontWeight = FontWeight.SemiBold
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFF8A6E45).copy(alpha = 0.18f),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF8A6E45).copy(alpha = 0.35f))
                        ) {
                            Text(
                                text = "Experimental",
                                color = Color(0xFF8A6E45),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = state.statusBadgeColor.copy(alpha = 0.18f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, state.statusBadgeColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = state.statusBadgeLabel,
                            color = state.statusBadgeColor,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = state.message ?: "Preparing AR session…",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6F746E)
                )
                Text(
                    text = "In-app AR is experimental. If placement is unstable, use Google AR Viewer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7A5D36)
                )
                Text(
                    text = when (state.placementReadiness) {
                        PlacementReadiness.ReadyOnPlane -> "Surface placement ready."
                        PlacementReadiness.FallbackAvailable -> "Preview placement available."
                        else -> "Tracking: ${state.trackingState}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6F746E)
                )
                if (state.showStabilityFallback) {
                    Text(
                        text = "In-app AR preview is not ready. Google AR Viewer works better on this device for now.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF7A5D36)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = viewModel::requestPlacement,
                        modifier = Modifier.weight(1f),
                        enabled = state.canPlace && !state.showStabilityFallback,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF405C53),
                            contentColor = Color.White,
                            disabledContainerColor = Color(0xFFE7DED0),
                            disabledContentColor = Color(0xFF7F776C)
                        )
                    ) {
                        Text(
                            when (state.placementReadiness) {
                                PlacementReadiness.ReadyOnPlane -> "Place on surface"
                                PlacementReadiness.FallbackAvailable -> "Place in front of me"
                                else -> "Place ${state.item?.name ?: "object"}"
                            }
                        )
                    }
                    OutlinedButton(
                        onClick = viewModel::resetPlacement,
                        modifier = Modifier.weight(1f),
                        enabled = state.placementCompleted || state.placementRequested
                    ) { Text("Reset") }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { viewModel.openExternalFallback(context) },
                        modifier = Modifier.weight(1f),
                        enabled = state.canOpenExternalFallback
                    ) { Text("Open in Google AR Viewer") }
                    OutlinedButton(
                        onClick = if (state.showStabilityFallback) viewModel::clearStabilityFallback else onBack,
                        modifier = Modifier.weight(1f)
                    ) { Text(if (state.showStabilityFallback) "Try again" else "Close") }
                }
                if (state.showStabilityFallback) {
                    OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Close") }
                }
            }
        }
    }
}

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
