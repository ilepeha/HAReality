package com.heritage.feature.home

import android.annotation.SuppressLint
import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.net.Uri
import androidx.core.net.toUri
import android.util.Log
import android.webkit.ConsoleMessage
import android.webkit.WebSettings
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.barcode.BarcodeScanner
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabel
import com.google.mlkit.vision.label.ImageLabeler
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.google.mlkit.vision.objects.DetectedObject
import com.google.mlkit.vision.objects.ObjectDetection
import com.google.mlkit.vision.objects.ObjectDetector
import com.google.mlkit.vision.objects.defaults.ObjectDetectorOptions
import com.heritage.core.model.CameraPermissionState
import com.heritage.core.model.ArCatalogItem
import com.heritage.core.model.ArModelFormat
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.QrPayloadType
import com.heritage.core.model.QrScanResult
import com.heritage.core.model.QrScannerState
import com.heritage.core.model.RecognitionSignal
import com.heritage.core.model.SCANNER_MODE_CONFIG
import com.heritage.core.model.ScannerMode
import com.heritage.core.model.ScannerResult
import com.heritage.data.content.ContentRepository
import com.heritage.data.content.InteractionHistoryEntry
import com.heritage.data.content.UserPreferencesRepository
import com.heritage.data.content.scanner.ArInteractionHistoryService
import com.heritage.data.content.scanner.ArAvailabilityResult
import com.heritage.data.content.scanner.ArLaunchService
import com.heritage.data.content.scanner.ArCatalogService
import com.heritage.data.content.scanner.ScannerResultHistoryBridge
import com.heritage.domain.recognition.ResolveTargetUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val ENABLE_EXPERIMENTAL_IN_APP_AR = true
private const val OBJECT_DETECTION_LABEL_CONFIDENCE_THRESHOLD = 0.35f
private const val IMAGE_LABEL_CONFIDENCE_THRESHOLD = 0.35f
private const val HIGH_CONFIDENCE_THRESHOLD = 0.60f
private const val OBJECT_STABILITY_HITS_REQUIRED = 2
private const val STABLE_RESULT_MIN_DURATION_MS = 500L
private const val OBJECT_DETECTION_THROTTLE_MS = 280L

private fun ArCatalogItem.canUseInAppArModel(): Boolean =
    isModelAvailable &&
        inAppModelAvailable &&
        !localModelAsset.isNullOrBlank()

data class ObjectDetectionCandidate(
    val label: String,
    val confidence: Float?,
    val boundingBox: Rect?,
    val source: String
)

data class ObjectDebugState(
    val frameReceived: Boolean = false,
    val detectorRunning: Boolean = false,
    val frameWidth: Int = 0,
    val frameHeight: Int = 0,
    val rotationDegrees: Int = 0,
    val lastObjectCount: Int = 0,
    val lastImageLabels: List<String> = emptyList(),
    val selectedLabel: String? = null,
    val selectedSource: String? = null
)

sealed class ObjectDetectionState {
    data object Idle : ObjectDetectionState()
    data object Starting : ObjectDetectionState()
    data object Scanning : ObjectDetectionState()
    data object NoObjectFound : ObjectDetectionState()
    data class ObjectFoundUnclassified(
        val boundingBox: Rect?,
        val message: String
    ) : ObjectDetectionState()
    data class ObjectClassified(
        val label: String,
        val confidence: Float?,
        val boundingBox: Rect?,
        val description: String,
        val category: String?,
        val saveAllowed: Boolean,
        val source: String
    ) : ObjectDetectionState()
    data class AnalyzerError(val message: String) : ObjectDetectionState()
    data class Unsupported(val message: String) : ObjectDetectionState()
}

@Immutable
data class CameraArUiState(
    val mode: ScannerMode = ScannerMode.Qr,
    val cameraPermissionState: CameraPermissionState = CameraPermissionState.Unknown,
    val cameraPermissionGranted: Boolean = false,
    val targets: List<HeritageTarget> = emptyList(),
    val arCatalogItems: List<ArCatalogItem> = emptyList(),
    val selectedArItem: ArCatalogItem? = null,
    val isArCatalogOpen: Boolean = false,
    val isArModelViewerOpen: Boolean = false,
    val isArLaunchInProgress: Boolean = false,
    val arModelLoadError: String? = null,
    val arModelSavedToHistory: Boolean = false,
    val resolvedTarget: HeritageTarget? = null,
    val suggestedTarget: HeritageTarget? = null,
    val lastQrValue: String? = null,
    val qrScannerState: QrScannerState = QrScannerState.Idle,
    val qrResult: QrScanResult? = null,
    val qrResultSaved: Boolean = false,
    val qrResultMessage: String? = null,
    val objectDetectionState: ObjectDetectionState = ObjectDetectionState.Idle,
    val objectSavedMessage: String? = null,
    val objectDebugState: ObjectDebugState = ObjectDebugState(),
    val experimentalObjectModeEnabled: Boolean = false,
    val message: String = SCANNER_MODE_CONFIG.getValue(ScannerMode.Qr).instruction
)

@HiltViewModel
class CameraArViewModel @Inject constructor(
    private val contentRepository: ContentRepository,
    private val arCatalogService: ArCatalogService,
    private val arInteractionHistoryService: ArInteractionHistoryService,
    private val arLaunchService: ArLaunchService,
    private val resolveTargetUseCase: ResolveTargetUseCase,
    private val userPreferencesStore: UserPreferencesRepository,
    private val scannerResultHistoryBridge: ScannerResultHistoryBridge
) : ViewModel() {
    private val _uiState = MutableStateFlow(CameraArUiState())
    val uiState: StateFlow<CameraArUiState> = _uiState.asStateFlow()

    private var lastQrValue: String? = null
    private var lastQrResolvedAtMs: Long = 0L
    private var lastObjectCandidateLabel: String? = null
    private var lastObjectCandidateStreak = 0
    private var lastObjectCandidateFirstSeenAtMs = 0L
    private var lastObjectSaveTimestamps = mutableMapOf<String, Long>()

    init {
        viewModelScope.launch {
            contentRepository.observeTargets().collect { targets ->
                _uiState.update { it.copy(targets = targets) }
            }
        }
        viewModelScope.launch {
            val items = runCatching { arCatalogService.getArCatalogItems() }.getOrDefault(emptyList())
            _uiState.update { it.copy(arCatalogItems = items) }
        }
        viewModelScope.launch {
            userPreferencesStore.preferences.collect { preferences ->
                _uiState.update { state ->
                    if (!preferences.scannerDebugEnabled && state.mode == ScannerMode.Object) {
                        state.copy(
                            mode = ScannerMode.Qr,
                            qrScannerState = if (state.cameraPermissionGranted) QrScannerState.Scanning else state.qrScannerState,
                            objectDetectionState = ObjectDetectionState.Idle,
                            objectSavedMessage = null,
                            experimentalObjectModeEnabled = false,
                            message = "Object lab is disabled. QR and authored AR modes remain available."
                        )
                    } else {
                        state.copy(experimentalObjectModeEnabled = preferences.scannerDebugEnabled)
                    }
                }
            }
        }
    }

    fun onCameraPermissionRequestStarted() {
        _uiState.update { it.copy(cameraPermissionState = CameraPermissionState.Requesting) }
    }

    fun onCameraPermissionChanged(granted: Boolean) {
        _uiState.update {
            it.copy(
                cameraPermissionState = if (granted) CameraPermissionState.Granted else CameraPermissionState.Denied,
                cameraPermissionGranted = granted,
                qrScannerState = when {
                    !granted -> QrScannerState.Idle
                    it.mode == ScannerMode.Qr && it.qrResult == null -> QrScannerState.Scanning
                    it.mode == ScannerMode.Qr -> QrScannerState.Paused
                    else -> QrScannerState.Idle
                },
                message = if (granted) {
                    modeMessage(it.mode)
                } else {
                    "Camera access is required to scan QR codes and place authored AR objects."
                }
            )
        }
    }

    fun setMode(mode: ScannerMode) {
        if (mode == ScannerMode.Object && !uiState.value.experimentalObjectModeEnabled) {
            _uiState.update {
                it.copy(message = "Object lab is available only when scanner diagnostics are enabled in Settings.")
            }
            return
        }
        val previousMode = uiState.value.mode
        if (previousMode == mode) return
        runCatching {
            stopScannerMode(previousMode)
            clearModeTransientState(previousMode)
            startScannerMode(mode)
        }.onFailure {
            android.util.Log.w("CameraArViewModel", "Mode lifecycle transition failed for ${mode.rawValue}", it)
        }
        _uiState.update {
            it.copy(
                mode = mode,
                resolvedTarget = null,
                suggestedTarget = null,
                qrResult = null,
                qrResultSaved = false,
                qrResultMessage = null,
                qrScannerState = if (mode == ScannerMode.Qr && it.cameraPermissionGranted) {
                    QrScannerState.Scanning
                } else {
                    QrScannerState.Idle
                },
                objectDetectionState = if (mode == ScannerMode.Object) {
                    ObjectDetectionState.Starting
                } else {
                    ObjectDetectionState.Idle
                },
                objectSavedMessage = null,
                message = modeMessage(mode)
            )
        }
    }

    fun openArCatalog() {
        if (uiState.value.mode != ScannerMode.Ar) {
            setMode(ScannerMode.Ar)
        }
        _uiState.update {
            it.copy(
                isArCatalogOpen = true,
                qrResult = null,
                qrResultSaved = false,
                qrResultMessage = null,
                isArModelViewerOpen = false
            )
        }
    }

    fun closeArCatalog() {
        _uiState.update { it.copy(isArCatalogOpen = false) }
    }

    fun selectArCatalogItem(itemId: String) {
        val item = uiState.value.arCatalogItems.firstOrNull { it.id == itemId } ?: return
        _uiState.update {
            it.copy(
                mode = ScannerMode.Ar,
                selectedArItem = item,
                isArCatalogOpen = false,
                isArModelViewerOpen = false,
                arModelLoadError = null,
                arModelSavedToHistory = false,
                message = "${item.name} is selected for AR."
            )
        }
    }

    fun openSelectedArModelViewer() {
        val selected = uiState.value.selectedArItem ?: return
        openArModelViewer(selected.id)
    }

    fun openArModelViewer(itemId: String) {
        val item = uiState.value.arCatalogItems.firstOrNull { it.id == itemId } ?: return
        if (!canOpenArModel(item)) {
            _uiState.update {
                it.copy(
                    isArModelViewerOpen = false,
                    arModelLoadError = item.unavailableReason ?: "This AR model is not available yet.",
                    arModelSavedToHistory = false
                )
            }
            return
        }
        _uiState.update {
            it.copy(
                mode = ScannerMode.Ar,
                selectedArItem = item,
                isArCatalogOpen = false,
                isArModelViewerOpen = true,
                arModelLoadError = null,
                arModelSavedToHistory = false
            )
        }
    }

    fun closeArModelViewer() {
        _uiState.update { it.copy(isArModelViewerOpen = false) }
    }

    fun onArModelLoaded() {
        val item = uiState.value.selectedArItem ?: return
        if (!canOpenArModel(item)) return
        if (uiState.value.arModelSavedToHistory) return
        viewModelScope.launch {
            val saved = runCatching {
                arInteractionHistoryService.saveArInteractionToHistory(item, action = "viewed")
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = item.name,
                        category = "AR object",
                        timeLabel = "Just now"
                    )
                )
            }.isSuccess
            _uiState.update {
                it.copy(
                    arModelSavedToHistory = saved,
                    arModelLoadError = if (saved) null else "We couldn't save this scan. Please try again."
                )
            }
        }
    }

    fun onArModelLoadFailed(message: String) {
        _uiState.update { it.copy(arModelLoadError = message) }
    }

    fun launchSelectedItemInAr(context: android.content.Context) {
        val item = uiState.value.selectedArItem ?: return
        launchItemInAr(context, item)
    }

    fun launchCatalogItemInAr(context: android.content.Context, itemId: String) {
        val item = uiState.value.arCatalogItems.firstOrNull { it.id == itemId } ?: return
        _uiState.update { it.copy(selectedArItem = item, mode = ScannerMode.Ar) }
        launchItemInAr(context, item)
    }

    fun getArAvailability(item: ArCatalogItem?): ArAvailabilityResult =
        arLaunchService.getArAvailability(item)

    private fun launchItemInAr(context: android.content.Context, item: ArCatalogItem) {
        val availability = arLaunchService.getArAvailability(item)
        if (!availability.canAttemptLaunch) {
            _uiState.update {
                it.copy(arModelLoadError = availability.message ?: "AR placement is not available.")
            }
            return
        }
        _uiState.update { it.copy(isArLaunchInProgress = true, arModelLoadError = "Opening AR…") }
        val result = arLaunchService.launchAr(context, item)
        if (!result.success) {
            _uiState.update {
                it.copy(
                    isArLaunchInProgress = false,
                    arModelLoadError = result.message
                        ?: "We couldn't open AR placement. You can still preview the 3D model."
                )
            }
            return
        }
        viewModelScope.launch {
            runCatching {
                arInteractionHistoryService.saveArInteractionToHistory(item, action = "external_placed")
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = item.name,
                        category = "AR object",
                        timeLabel = "Just now"
                    )
                )
            }.onSuccess {
                _uiState.update {
                    it.copy(
                        isArLaunchInProgress = false,
                        arModelSavedToHistory = true,
                        arModelLoadError = null
                    )
                }
            }.onFailure {
                _uiState.update {
                    it.copy(
                        isArLaunchInProgress = false,
                        arModelLoadError = "We couldn't save this scan. Please try again."
                    )
                }
            }
        }
    }

    private fun canOpenArModel(item: ArCatalogItem): Boolean =
        arLaunchService.canPreviewModel(item)

    fun onQrDetected(value: String) {
        val currentState = uiState.value
        if (currentState.mode != ScannerMode.Qr || currentState.qrScannerState != QrScannerState.Scanning) return
        val clean = value.trim()
        if (clean.isBlank()) return
        val now = System.currentTimeMillis()
        if (clean == lastQrValue && now - lastQrResolvedAtMs < 2_500L) return
        lastQrValue = clean
        lastQrResolvedAtMs = now

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    qrScannerState = QrScannerState.Paused,
                    qrResultSaved = false,
                    qrResultMessage = null,
                    lastQrValue = clean
                )
            }
            val parsedResult = parseQrPayload(clean)
            val target = resolveTargetUseCase(RecognitionSignal.QrCodeMatched(clean))
            val finalResult = parsedResult.enrichWithTarget(target)
            val saveSucceeded = runCatching {
                scannerResultHistoryBridge.handleScannerResult(
                    ScannerResult.Qr(
                        payload = clean,
                        title = finalResult.title,
                        description = finalResult.description,
                        qrType = finalResult.type,
                        metadata = finalResult.parsedData + mapOf(
                            "format" to (finalResult.format ?: "QR_CODE"),
                            "routeTargetId" to finalResult.routeTargetId.orEmpty()
                        )
                    )
                )
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = finalResult.title,
                        category = "QR scan",
                        timeLabel = "Just now"
                    )
                )
            }.isSuccess
            _uiState.update {
                it.copy(
                    resolvedTarget = null,
                    suggestedTarget = null,
                    qrResult = finalResult,
                    qrResultSaved = saveSucceeded,
                    qrResultMessage = if (saveSucceeded) "Scan saved locally." else "We couldn't save this scan. Please try again.",
                    qrScannerState = QrScannerState.Detected,
                    message = modeMessage(it.mode)
                )
            }
        }
    }

    fun dismissQrResult() {
        _uiState.update {
            it.copy(
                qrResult = null,
                qrResultSaved = false,
                qrResultMessage = null,
                qrScannerState = if (it.mode == ScannerMode.Qr && it.cameraPermissionGranted) {
                    QrScannerState.Scanning
                } else {
                    QrScannerState.Idle
                },
                message = modeMessage(it.mode)
            )
        }
    }

    fun saveCurrentQrResult() {
        val result = uiState.value.qrResult ?: return
        viewModelScope.launch {
            val saveSucceeded = runCatching {
                scannerResultHistoryBridge.handleScannerResult(
                    ScannerResult.Qr(
                        payload = result.rawValue,
                        title = result.title,
                        description = result.description,
                        qrType = result.type,
                        metadata = result.parsedData + mapOf(
                            "format" to (result.format ?: "QR_CODE"),
                            "routeTargetId" to result.routeTargetId.orEmpty()
                        )
                    )
                )
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = result.title,
                        category = "QR scan",
                        timeLabel = "Just now"
                    )
                )
            }.isSuccess
            _uiState.update {
                it.copy(
                    qrResultSaved = saveSucceeded,
                    qrResultMessage = if (saveSucceeded) "Scan saved locally." else "We couldn't save this scan. Please try again."
                )
            }
        }
    }

    fun onQrScannerError() {
        _uiState.update {
            it.copy(
                qrScannerState = QrScannerState.Error,
                qrResultMessage = "We couldn't start the QR scanner."
            )
        }
    }

    fun onObjectDetectionStarting() {
        if (uiState.value.mode != ScannerMode.Object) return
        _uiState.update {
            it.copy(
                objectDetectionState = ObjectDetectionState.Scanning,
                objectSavedMessage = null,
                message = "Object mode is ready. Center an object inside the frame."
            )
        }
    }

    fun onObjectDetectionUnsupported(message: String) {
        if (uiState.value.mode != ScannerMode.Object) return
        _uiState.update {
            it.copy(
                objectDetectionState = ObjectDetectionState.Unsupported(message),
                objectSavedMessage = null,
                message = "Object recognition is not available on this device yet."
            )
        }
    }

    fun onObjectDetectionError(message: String) {
        if (uiState.value.mode != ScannerMode.Object) return
        _uiState.update {
            it.copy(
                objectDetectionState = ObjectDetectionState.AnalyzerError(message),
                objectSavedMessage = null,
                message = "We couldn’t analyze this frame."
            )
        }
    }

    fun onObjectFoundUnclassified(boundingBox: Rect?, message: String) {
        if (uiState.value.mode != ScannerMode.Object) return
        _uiState.update {
            it.copy(
                objectDetectionState = ObjectDetectionState.ObjectFoundUnclassified(
                    boundingBox = boundingBox,
                    message = message
                ),
                objectSavedMessage = null,
                message = "Object detected. Identifying…"
            )
        }
    }

    fun onObjectDebugUpdate(update: ObjectDebugState) {
        if (uiState.value.mode != ScannerMode.Object) return
        _uiState.update { it.copy(objectDebugState = update) }
    }

    fun onObjectDetectionsDetected(candidates: List<ObjectDetectionCandidate>) {
        if (uiState.value.mode != ScannerMode.Object) return
        if (candidates.isEmpty()) {
            _uiState.update {
                it.copy(
                    objectDetectionState = ObjectDetectionState.NoObjectFound,
                    objectSavedMessage = null,
                    message = "Center an object inside the frame."
                )
            }
            return
        }

        val rankedBest = ObjectRecognitionRanker.rank(candidates).firstOrNull() ?: return
        val best = rankedBest.candidate

        val threshold = if (best.source == "object_detection") {
            OBJECT_DETECTION_LABEL_CONFIDENCE_THRESHOLD
        } else {
            IMAGE_LABEL_CONFIDENCE_THRESHOLD
        }
        if (best.confidence != null && best.confidence < threshold && rankedBest.score < threshold + 0.08f) {
            _uiState.update {
                it.copy(
                    objectDetectionState = ObjectDetectionState.ObjectFoundUnclassified(
                        boundingBox = best.boundingBox,
                        message = "Object detected. Move closer or improve lighting for a better match."
                    ),
                    objectSavedMessage = null,
                    message = "Try moving closer or improving lighting."
                )
            }
            return
        }

        val normalizedLabel = best.label.trim().ifBlank { "Object" }
        if (normalizedLabel.equals("object", ignoreCase = true)) {
            onObjectFoundUnclassified(
                boundingBox = best.boundingBox,
                message = "Object detected. Move closer or improve lighting for a better match."
            )
            return
        }
        val now = System.currentTimeMillis()
        if (normalizedLabel.equals(lastObjectCandidateLabel, ignoreCase = true)) {
            lastObjectCandidateStreak += 1
        } else {
            lastObjectCandidateLabel = normalizedLabel
            lastObjectCandidateStreak = 1
            lastObjectCandidateFirstSeenAtMs = now
        }
        val stableEnough = lastObjectCandidateStreak >= OBJECT_STABILITY_HITS_REQUIRED ||
            (now - lastObjectCandidateFirstSeenAtMs >= STABLE_RESULT_MIN_DURATION_MS)
        if (!stableEnough) {
            _uiState.update {
                it.copy(
                    objectDetectionState = ObjectDetectionState.Scanning,
                    message = "Looking for objects…"
                )
            }
            return
        }

        val info = ObjectInfoResolver.resolveObjectInfo(normalizedLabel)
        val isPerson = normalizedLabel.equals("person", ignoreCase = true) || info.title.equals("Person detected", ignoreCase = true)
        if (android.os.Build.TYPE != "user") {
            Log.d(
                "CameraArViewModel",
                "selectedLabel=${info.title} selectedConfidence=${best.confidence} " +
                    "rankScore=${rankedBest.score} source=${best.source} heritageHint=${rankedBest.heritageHint}"
            )
        }
        _uiState.update {
            it.copy(
                objectDetectionState = ObjectDetectionState.ObjectClassified(
                    label = info.title,
                    confidence = best.confidence,
                    boundingBox = best.boundingBox,
                    description = info.shortDescription,
                    category = info.category,
                    saveAllowed = !isPerson,
                    source = best.source
                ),
                objectSavedMessage = null,
                objectDebugState = it.objectDebugState.copy(
                    selectedLabel = info.title,
                    selectedSource = best.source
                ),
                message = "Object detected"
            )
        }
    }

    fun saveDetectedObject() {
        if (!uiState.value.experimentalObjectModeEnabled) {
            _uiState.update { it.copy(objectSavedMessage = "Object lab is disabled in production scanning.") }
            return
        }
        val detected = uiState.value.objectDetectionState as? ObjectDetectionState.ObjectClassified ?: return
        if (!detected.saveAllowed) {
            _uiState.update { it.copy(objectSavedMessage = "For privacy, person detections are not saved.") }
            return
        }
        val now = System.currentTimeMillis()
        val lastSavedAt = lastObjectSaveTimestamps[detected.label]
        if (lastSavedAt != null && now - lastSavedAt < 30_000L) {
            _uiState.update { it.copy(objectSavedMessage = "This object was saved recently.") }
            return
        }
        viewModelScope.launch {
            val metadata = buildMap<String, String> {
                put("eventKind", "object_recognition")
                put("category", detected.category.orEmpty())
                put("detectorSource", detected.source)
                put("recognitionMode", "local_on_device")
                put("rawLabel", detected.label)
                put("boundingBox", detected.boundingBox?.let { "${it.left},${it.top},${it.right},${it.bottom}" }.orEmpty())
            }
            val saved = runCatching {
                scannerResultHistoryBridge.handleScannerResult(
                    ScannerResult.Object(
                        label = detected.label,
                        confidence = detected.confidence?.toDouble(),
                        description = detected.description,
                        metadata = metadata
                    )
                )
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = detected.label,
                        category = "Object recognition",
                        timeLabel = "Just now"
                    )
                )
            }.isSuccess
            if (saved) {
                lastObjectSaveTimestamps[detected.label] = now
            }
            _uiState.update {
                it.copy(
                    objectSavedMessage = if (saved) "Saved to Interaction History" else "We couldn't save this object right now."
                )
            }
        }
    }

    fun clearDetectedObject() {
        if (uiState.value.mode != ScannerMode.Object) return
        lastObjectCandidateLabel = null
        lastObjectCandidateStreak = 0
        lastObjectCandidateFirstSeenAtMs = 0L
        _uiState.update {
            it.copy(
                objectDetectionState = ObjectDetectionState.Scanning,
                objectSavedMessage = null,
                message = "Looking for objects…"
            )
        }
    }

    fun selectTarget(targetId: String) {
        val target = uiState.value.targets.firstOrNull { it.id == targetId } ?: return
        viewModelScope.launch {
            scannerResultHistoryBridge.handleScannerResult(
                ScannerResult.Object(
                    label = target.displayName,
                    description = target.shortDescription
                )
            )
            userPreferencesStore.addInteractionHistoryEntry(
                InteractionHistoryEntry(
                    title = target.displayName,
                    category = target.kind.name,
                    timeLabel = "Just now"
                )
            )
            _uiState.update {
                it.copy(
                    resolvedTarget = target,
                    suggestedTarget = null,
                    message = "${target.displayName} selected for story and AR."
                )
            }
        }
    }

    fun clearTarget() {
        _uiState.update {
            it.copy(
                resolvedTarget = null,
                suggestedTarget = null,
                message = modeMessage(it.mode)
            )
        }
    }

    private fun modeMessage(mode: ScannerMode): String =
        if (mode == ScannerMode.Ar) {
            uiState.value.selectedArItem?.let { "${it.name} is selected for AR." }
                ?: SCANNER_MODE_CONFIG.getValue(mode).instruction
        } else {
            SCANNER_MODE_CONFIG.getValue(mode).instruction
        }

    private fun clearModeTransientState(previousMode: ScannerMode) {
        if (previousMode == ScannerMode.Qr) {
            _uiState.update { state ->
                state.copy(qrResult = null, qrResultSaved = false, qrResultMessage = null)
            }
        }
    }

    private fun stopScannerMode(mode: ScannerMode) {
        when (mode) {
            ScannerMode.Qr -> _uiState.update { it.copy(qrScannerState = QrScannerState.Idle) }
            ScannerMode.Ar -> Unit // future: stop AR mode session/placement
            ScannerMode.Object -> {
                lastObjectCandidateLabel = null
                lastObjectCandidateStreak = 0
                _uiState.update {
                    it.copy(
                        objectDetectionState = ObjectDetectionState.Idle,
                        objectSavedMessage = null
                    )
                }
            }
        }
    }

    private fun startScannerMode(mode: ScannerMode) {
        when (mode) {
            ScannerMode.Qr -> _uiState.update {
                if (it.cameraPermissionGranted) it.copy(qrScannerState = QrScannerState.Scanning) else it
            }
            ScannerMode.Ar -> Unit // future: prepare AR mode processor
            ScannerMode.Object -> {
                lastObjectCandidateLabel = null
                lastObjectCandidateStreak = 0
                _uiState.update {
                    it.copy(
                        objectDetectionState = ObjectDetectionState.Starting,
                        objectSavedMessage = null
                    )
                }
            }
        }
    }
}

@Composable
fun CameraArScreen(
    onHome: () -> Unit,
    onAiChat: () -> Unit,
    onOpenArViewer: (String?) -> Unit,
    onOpenInAppAr: (String) -> Unit,
    onOpenStory: (String) -> Unit,
    onHistory: () -> Unit,
    onAccount: () -> Unit,
    viewModel: CameraArViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> viewModel.onCameraPermissionChanged(granted) }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onCameraPermissionChanged(granted)
        if (!granted) {
            viewModel.onCameraPermissionRequestStarted()
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        if (state.cameraPermissionGranted) {
            LiveHeritageCameraPreview(
                mode = state.mode,
                onQrDetected = viewModel::onQrDetected,
                onObjectDetectionStarting = viewModel::onObjectDetectionStarting,
                onObjectDetectionUnsupported = viewModel::onObjectDetectionUnsupported,
                onObjectFoundUnclassified = viewModel::onObjectFoundUnclassified,
                onObjectDetectionsDetected = viewModel::onObjectDetectionsDetected,
                onObjectDetectionError = viewModel::onObjectDetectionError,
                onObjectDebugUpdate = viewModel::onObjectDebugUpdate,
                onScannerError = viewModel::onQrScannerError,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            CameraPermissionPrompt(
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxSize()
            )
        }
        CameraOverlay(mode = state.mode, message = state.message)
        CameraTopActions(
            mode = state.mode,
            onHome = onHome,
            onArCatalog = viewModel::openArCatalog,
            onAiChat = onAiChat,
            onHistory = onHistory,
            onAccount = onAccount
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val selectedArItem = state.selectedArItem
            if (state.mode == ScannerMode.Ar && selectedArItem != null) {
                SelectedArItemPill(
                    item = selectedArItem,
                    availability = viewModel.getArAvailability(selectedArItem),
                    onChange = viewModel::openArCatalog,
                    onViewModel = viewModel::openSelectedArModelViewer,
                    onViewInAr = { viewModel.launchSelectedItemInAr(context) },
                    onTryInAppAr = { onOpenInAppAr(selectedArItem.id) },
                    showExperimentalInAppAr = ENABLE_EXPERIMENTAL_IN_APP_AR
                )
            }
            state.qrResult?.let { result ->
                QrResultPanel(
                    result = result,
                    saved = state.qrResultSaved,
                    statusMessage = state.qrResultMessage,
                    onCopy = {
                        clipboardManager.setText(AnnotatedString(result.rawValue))
                    },
                    onOpen = {
                        handleQrOpenAction(
                            context = context,
                            result = result,
                            onOpenStory = onOpenStory
                        )
                    },
                    onSave = viewModel::saveCurrentQrResult,
                    onClose = viewModel::dismissQrResult
                )
            } ?: if (state.mode == ScannerMode.Object) {
                ObjectDetectionPanel(
                    state = state.objectDetectionState,
                    savedMessage = state.objectSavedMessage,
                    debugState = state.objectDebugState,
                    onSave = viewModel::saveDetectedObject,
                    onClear = viewModel::clearDetectedObject
                )
            } else state.resolvedTarget?.let { target ->
                CameraTargetPanel(
                    title = target.displayName,
                    subtitle = "${target.kind.name} • ${target.subtitle}",
                    description = target.shortDescription,
                    primaryAction = "Open story",
                    onPrimary = { onOpenStory(target.id) },
                    secondaryAction = "Open AR",
                    onSecondary = { onOpenArViewer(target.id) },
                    onDismiss = viewModel::clearTarget
                )
            } ?: state.suggestedTarget?.let { target ->
                CameraTargetPanel(
                    title = target.displayName,
                    subtitle = "Suggested ${target.kind.name.lowercase()}",
                    description = "Visual labels suggest this authored target. Confirm before opening.",
                    primaryAction = "Confirm",
                    onPrimary = { viewModel.selectTarget(target.id) },
                    secondaryAction = "Story",
                    onSecondary = { onOpenStory(target.id) },
                    onDismiss = viewModel::clearTarget
                )
            }
            CameraModeSelector(
                selected = state.mode,
                showObjectMode = state.experimentalObjectModeEnabled,
                onSelect = viewModel::setMode
            )
        }
        if (state.isArCatalogOpen) {
            ArCatalogOverlay(
                items = state.arCatalogItems,
                selectedItemId = state.selectedArItem?.id,
                onClose = viewModel::closeArCatalog,
                onSelect = viewModel::selectArCatalogItem,
                onOpenModel = viewModel::openArModelViewer,
                getAvailability = viewModel::getArAvailability,
                onViewInAr = { id -> viewModel.launchCatalogItemInAr(context, id) },
                onTryInAppAr = onOpenInAppAr,
                showExperimentalInAppAr = ENABLE_EXPERIMENTAL_IN_APP_AR
            )
        }
        val arViewerItem = state.selectedArItem
        if (state.isArModelViewerOpen && arViewerItem != null) {
            ArModelViewerOverlay(
                item = arViewerItem,
                saveSucceeded = state.arModelSavedToHistory,
                saveError = state.arModelLoadError,
                arLaunchInProgress = state.isArLaunchInProgress,
                onClose = viewModel::closeArModelViewer,
                onModelLoaded = viewModel::onArModelLoaded,
                onModelLoadFailed = viewModel::onArModelLoadFailed,
                onViewInAr = { viewModel.launchSelectedItemInAr(context) },
                onTryInAppAr = { onOpenInAppAr(arViewerItem.id) },
                showExperimentalInAppAr = ENABLE_EXPERIMENTAL_IN_APP_AR
            )
        }
    }
}

@Composable
private fun CameraTopActions(
    mode: ScannerMode,
    onHome: () -> Unit,
    onArCatalog: () -> Unit,
    onAiChat: () -> Unit,
    onHistory: () -> Unit,
    onAccount: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CameraRoundIconButton(
            icon = Icons.Outlined.Home,
            contentDescription = "Return home",
            onClick = onHome
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CameraRoundIconButton(
                icon = Icons.Outlined.ViewInAr,
                contentDescription = "Open AR catalog",
                onClick = onArCatalog,
                emphasized = mode == ScannerMode.Ar
            )
            CameraRoundIconButton(
                icon = Icons.Outlined.AutoAwesome,
                contentDescription = "Open AI chat",
                onClick = onAiChat
            )
            CameraRoundIconButton(
                icon = Icons.Outlined.History,
                contentDescription = "Open scan history",
                onClick = onHistory
            )
            CameraRoundIconButton(
                icon = Icons.Outlined.AccountCircle,
                contentDescription = "Open account",
                onClick = onAccount
            )
        }
    }
}

@Composable
private fun CameraRoundIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    emphasized: Boolean = false
) {
    Surface(
        shape = CircleShape,
        color = if (emphasized) Color(0xFFEAF4F1).copy(alpha = 0.9f) else Color(0xFFFAF7F0).copy(alpha = 0.78f),
        border = BorderStroke(
            1.dp,
            if (emphasized) Color(0xFF405C53).copy(alpha = 0.42f) else Color(0xFFD8D0C3).copy(alpha = 0.65f)
        ),
        modifier = Modifier
            .size(46.dp)
            .shadow(8.dp, CircleShape, ambientColor = Color(0x33405C53), spotColor = Color(0x33405C53))
    ) {
        IconButton(onClick = onClick) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = Color(0xFF405C53),
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun CameraModeSelector(
    selected: ScannerMode,
    showObjectMode: Boolean,
    onSelect: (ScannerMode) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(28.dp), ambientColor = Color(0x22405C53), spotColor = Color(0x22405C53))
            .clip(RoundedCornerShape(28.dp))
            .background(Color(0xFFFAF7F0).copy(alpha = 0.78f))
            .border(1.dp, Color(0xFFD8D0C3).copy(alpha = 0.7f), RoundedCornerShape(28.dp))
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CameraModeButton(
            mode = ScannerMode.Qr,
            selected = selected == ScannerMode.Qr,
            text = SCANNER_MODE_CONFIG.getValue(ScannerMode.Qr).label,
            icon = { Icon(Icons.Outlined.QrCodeScanner, contentDescription = null) },
            modifier = Modifier
                .weight(1f)
                .testTag("camera_mode_qr"),
            onClick = onSelect
        )
        CameraModeButton(
            mode = ScannerMode.Ar,
            selected = selected == ScannerMode.Ar,
            text = SCANNER_MODE_CONFIG.getValue(ScannerMode.Ar).label,
            icon = { Icon(Icons.Outlined.ViewInAr, contentDescription = null) },
            modifier = Modifier
                .weight(1f)
                .testTag("camera_mode_ar"),
            onClick = onSelect
        )
        if (showObjectMode) {
            CameraModeButton(
                mode = ScannerMode.Object,
                selected = selected == ScannerMode.Object,
                text = "Object lab",
                icon = { Icon(Icons.Outlined.CenterFocusStrong, contentDescription = null) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("camera_mode_object"),
                onClick = onSelect
            )
        }
    }
}

@Composable
private fun CameraModeButton(
    mode: ScannerMode,
    selected: Boolean,
    text: String,
    icon: @Composable () -> Unit,
    modifier: Modifier,
    onClick: (ScannerMode) -> Unit
) {
    val accessibilityLabel = SCANNER_MODE_CONFIG.getValue(mode).accessibilityLabel
    Surface(
        onClick = { onClick(mode) },
        modifier = modifier.semantics { contentDescription = accessibilityLabel },
        shape = RoundedCornerShape(22.dp),
        color = if (selected) Color(0xFF405C53) else Color.White.copy(alpha = 0.24f),
        contentColor = if (selected) Color.White else Color(0xFF405C53).copy(alpha = 0.9f),
        border = BorderStroke(
            1.dp,
            if (selected) Color(0xFF405C53).copy(alpha = 0.8f) else Color(0xFFD8D0C3).copy(alpha = 0.55f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) { icon() }
            Text(
                text = text,
                modifier = Modifier.padding(start = 6.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else Color(0xFF405C53).copy(alpha = 0.9f),
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun CameraOverlay(mode: ScannerMode, message: String) {
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFAF7F0).copy(alpha = 0.28f),
                            Color.Transparent
                        )
                    )
                )
                .padding(bottom = 88.dp)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color(0xFFFAF7F0).copy(alpha = 0.34f)
                        )
                    )
                )
                .padding(top = 108.dp)
        )
        val frameSize = if (mode == ScannerMode.Ar) 246.dp else 224.dp
        val frameShape = when (mode) {
            ScannerMode.Qr -> RoundedCornerShape(30.dp)
            ScannerMode.Ar -> RoundedCornerShape(120.dp)
            ScannerMode.Object -> RoundedCornerShape(34.dp)
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(frameSize)
                .border(
                    width = 1.5.dp,
                    color = Color(0xFFFFFBF2).copy(alpha = 0.9f),
                    shape = frameShape
                )
                .padding(10.dp)
                .border(
                    width = 1.dp,
                    color = Color(0xFF405C53).copy(alpha = 0.22f),
                    shape = frameShape
                )
        )
        Surface(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = -(frameSize / 2) - 30.dp)
                .padding(horizontal = 16.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            shape = RoundedCornerShape(999.dp),
            color = Color(0xFFFAF7F0).copy(alpha = 0.82f),
            border = BorderStroke(1.dp, Color(0xFFD8D0C3).copy(alpha = 0.65f))
        ) {
            Text(
                text = message,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFF405C53),
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CameraPermissionPrompt(onRequest: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.padding(22.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(
                imageVector = Icons.Outlined.CenterFocusStrong,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(46.dp)
            )
            Text(
                text = "Camera access is required to scan QR codes.",
                color = Color.White,
                textAlign = TextAlign.Center
            )
            SageAuthPrimaryButton(text = "Grant camera access", enabled = true, onClick = onRequest)
        }
    }
}

@Composable
private fun SelectedArItemPill(
    item: ArCatalogItem,
    availability: ArAvailabilityResult,
    onChange: () -> Unit,
    onViewModel: () -> Unit,
    onViewInAr: () -> Unit,
    onTryInAppAr: () -> Unit,
    showExperimentalInAppAr: Boolean
) {
    val modelAvailable = item.isModelAvailable && !item.modelUrl.isNullOrBlank()
    val arAvailable = availability.canAttemptLaunch
    val inAppArAvailable = item.canUseInAppArModel()
    LaunchedEffect(item.id, arAvailable, inAppArAvailable, availability.reason) {
        if (android.os.Build.TYPE != "user") {
            Log.d(
                "CameraArScreen",
                "AR button state itemId=${item.id}, name=${item.name}, " +
                    "isModelAvailable=${item.isModelAvailable}, supportsAR=${item.supportsAR}, " +
                    "modelUrl=${item.modelUrl}, arModelUrl=${item.arModelUrl}, localModelAsset=${item.localModelAsset}, " +
                    "androidSceneViewerUrl=${item.androidSceneViewerUrl}, canPreview=$modelAvailable, " +
                    "canLaunchExternal=$arAvailable, canUseInApp=$inAppArAvailable, disabledReason=${availability.reason}"
            )
        }
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFFAF7F0).copy(alpha = 0.88f),
        border = BorderStroke(1.dp, Color(0xFFD8D0C3).copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Selected AR object",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF405C53)
                )
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1F2522)
                )
                item.location?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF405C53)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (arAvailable) "Open in AR" else "AR unavailable",
                    color = if (arAvailable) Color(0xFF405C53) else Color(0xFF7A5D36),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = arAvailable, onClick = onViewInAr)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                Text(
                    text = if (modelAvailable) "View model" else "Model unavailable",
                    color = if (modelAvailable) Color(0xFF405C53) else Color(0xFF7A5D36),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = modelAvailable, onClick = onViewModel)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
                if (showExperimentalInAppAr && inAppArAvailable) {
                    Text(
                        text = "In-app AR",
                        color = Color(0xFF405C53),
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(onClick = onTryInAppAr)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
                Text(
                    text = "Change",
                    color = Color(0xFF405C53),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onChange)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
            if (!arAvailable) {
                Text(
                    text = availability.message ?: "AR placement is not available for this object.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF7A5D36)
                )
            }
        }
    }
}

@Composable
private fun ArCatalogOverlay(
    items: List<ArCatalogItem>,
    selectedItemId: String?,
    onClose: () -> Unit,
    onSelect: (String) -> Unit,
    onOpenModel: (String) -> Unit,
    getAvailability: (ArCatalogItem?) -> ArAvailabilityResult,
    onViewInAr: (String) -> Unit,
    onTryInAppAr: (String) -> Unit,
    showExperimentalInAppAr: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.35f))
            .padding(top = 96.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = Color(0xFFF6F0E6),
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.BottomCenter)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 196.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .size(width = 42.dp, height = 5.dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFFD8D0C3))
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "AR Catalog",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color(0xFF1F2522),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Choose an object to preview or place in AR.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFF405C53)
                        )
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.semantics { contentDescription = "Close AR catalog" }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = null,
                            tint = Color(0xFF405C53)
                        )
                    }
                }

                items.forEach { item ->
                    val itemModelAvailable = item.isModelAvailable && !item.modelUrl.isNullOrBlank()
                    val itemInAppArAvailable = item.canUseInAppArModel()
                    val itemHasAnyModel = itemModelAvailable || itemInAppArAvailable
                    val itemArAvailability = getAvailability(item)
                    val itemArAvailable = itemArAvailability.canAttemptLaunch
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = homeCardSurfaceColor(),
                        border = BorderStroke(1.dp, Color(0xFFD8D0C3).copy(alpha = 0.8f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics {
                                contentDescription = "${item.name}, ${item.location.orEmpty()}, AR catalog item"
                            }
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = item.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1F2522)
                            )
                            item.location?.let {
                                Text(
                                    text = it,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF405C53)
                                )
                            }
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF405C53)
                            )
                            Text(
                                text = when {
                                    itemModelAvailable -> "Preview model available"
                                    itemInAppArAvailable -> "In-app AR model available"
                                    else -> "Model unavailable"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (itemHasAnyModel) {
                                    Color(0xFF2F6C58)
                                } else {
                                    Color(0xFF7A5D36)
                                }
                            )
                            if (!itemHasAnyModel) {
                                Text(
                                    text = item.unavailableReason ?: "This AR model is not available yet.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF7A5D36)
                                )
                            } else if (!itemArAvailable && !itemInAppArAvailable) {
                                Text(
                                    text = itemArAvailability.message ?: "AR placement is not available for this model.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF7A5D36)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        onSelect(item.id)
                                        onViewInAr(item.id)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { contentDescription = "View model in augmented reality" },
                                    enabled = itemArAvailable
                                ) {
                                    Text("Open in AR")
                                }
                                OutlinedButton(
                                    onClick = {
                                        onSelect(item.id)
                                        onOpenModel(item.id)
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .semantics { contentDescription = "Preview 3D model" }
                                        .testTag("ar_catalog_open_${item.id}"),
                                    enabled = itemModelAvailable
                                ) {
                                    Text(if (itemModelAvailable) "View model" else "Model unavailable")
                                }
                            }
                            if (showExperimentalInAppAr && itemInAppArAvailable) {
                                OutlinedButton(
                                    onClick = {
                                        onSelect(item.id)
                                        onTryInAppAr(item.id)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Place in app AR") }
                            }
                            OutlinedButton(
                                onClick = { onSelect(item.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = "Change AR object" }
                            ) {
                                Text(if (selectedItemId == item.id) "Selected" else "Select")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArModelViewerOverlay(
    item: ArCatalogItem,
    saveSucceeded: Boolean,
    saveError: String?,
    arLaunchInProgress: Boolean,
    onClose: () -> Unit,
    onModelLoaded: () -> Unit,
    onModelLoadFailed: (String) -> Unit,
    onViewInAr: () -> Unit,
    onTryInAppAr: () -> Unit,
    showExperimentalInAppAr: Boolean
) {
    val context = LocalContext.current
    val webViewHolder = remember { arrayOfNulls<WebView>(1) }
    val arAvailable = item.isModelAvailable &&
        !item.modelUrl.isNullOrBlank() &&
        item.supportsAR &&
        (!item.androidSceneViewerUrl.isNullOrBlank() || item.arModelUrl.orEmpty().startsWith("https://"))
    val inAppArAvailable = item.canUseInAppArModel()
    val safeViewerModelUrl = remember(item.id, item.modelUrl) {
        safeModelViewerUrl(item.modelUrl.orEmpty())?.toString()
    }
    var isLoading by remember(item.id) { mutableStateOf(true) }
    var hasViewerError by remember(item.id) { mutableStateOf(false) }
    var errorMessage by remember(item.id) { mutableStateOf<String?>(null) }
    var hasReportedSuccess by remember(item.id) { mutableStateOf(false) }
    LaunchedEffect(item.id, safeViewerModelUrl) {
        if (safeViewerModelUrl == null) {
            isLoading = false
            hasViewerError = true
            errorMessage = "This model source is not allowed."
            onModelLoadFailed("This model source is not allowed.")
        }
    }
    LaunchedEffect(item.id) {
        kotlinx.coroutines.delay(12_000L)
        if (isLoading && !hasViewerError) {
            isLoading = false
            hasViewerError = true
            errorMessage = "We couldn't load this 3D model."
            onModelLoadFailed("We couldn't load this 3D model.")
        }
    }
    DisposableEffect(item.id) {
        onDispose {
            webViewHolder[0]?.destroy()
            webViewHolder[0] = null
        }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .padding(top = 52.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
            color = Color(0xFFF6F0E6),
            modifier = Modifier
                .fillMaxSize()
                .align(Alignment.BottomCenter)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF1F2522)
                        )
                        item.location?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF405C53)
                            )
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.semantics { contentDescription = "Close AR model viewer" }) {
                        Icon(Icons.Outlined.Close, contentDescription = null, tint = Color(0xFF405C53))
                    }
                }

                if (safeViewerModelUrl != null) {
                    @SuppressLint("SetJavaScriptEnabled") // Trusted https model-viewer document only; hardened WebSettings below.
                    AndroidView(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        factory = { androidContext ->
                            WebView(androidContext).apply {
                            webViewHolder[0] = this
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.javaScriptCanOpenWindowsAutomatically = false
                            settings.setSupportMultipleWindows(false)
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                                settings.safeBrowsingEnabled = true
                            }
                            webChromeClient = object : WebChromeClient() {
                                override fun onConsoleMessage(consoleMessage: ConsoleMessage): Boolean {
                                    val message = consoleMessage.message()
                                    if (message.contains("Failed to load", ignoreCase = true) ||
                                        message.contains("model-viewer", ignoreCase = true) && message.contains("error", ignoreCase = true)
                                    ) {
                                        isLoading = false
                                        hasViewerError = true
                                        errorMessage = "We couldn't load this 3D model."
                                        onModelLoadFailed("We couldn't load this 3D model.")
                                    }
                                    return super.onConsoleMessage(consoleMessage)
                                }
                            }
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: android.webkit.WebResourceRequest?
                                ): Boolean {
                                    val url = request?.url?.toString().orEmpty()
                                    val uri = request?.url
                                    if (uri == null || !uri.isAllowedModelViewerNavigation()) {
                                        return true
                                    }
                                    if (url.startsWith("intent://", ignoreCase = true) ||
                                        url.startsWith("market://", ignoreCase = true)
                                    ) return true
                                    return false
                                }

                                override fun onReceivedError(
                                    view: WebView?,
                                    request: android.webkit.WebResourceRequest?,
                                    error: android.webkit.WebResourceError?
                                ) {
                                    if (request?.isForMainFrame == false) {
                                        super.onReceivedError(view, request, error)
                                        return
                                    }
                                    isLoading = false
                                    hasViewerError = true
                                    errorMessage = "We couldn't load this 3D model."
                                    onModelLoadFailed("We couldn't load this 3D model.")
                                    super.onReceivedError(view, request, error)
                                }

                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)
                                    if (!hasViewerError && !hasReportedSuccess) {
                                        hasReportedSuccess = true
                                        isLoading = false
                                        errorMessage = null
                                        onModelLoaded()
                                    }
                                }
                            }
                                loadDataWithBaseURL(
                                    "https://modelviewer.dev/",
                                    buildModelViewerHtml(item, safeViewerModelUrl),
                                    "text/html",
                                    "utf-8",
                                    null
                                )
                            }
                        },
                        update = { webView ->
                            if (webView.url == null) {
                                webView.loadDataWithBaseURL(
                                    "https://modelviewer.dev/",
                                    buildModelViewerHtml(item, safeViewerModelUrl),
                                    "text/html",
                                    "utf-8",
                                    null
                                )
                            }
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "This model source is not allowed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF7A3E33),
                            modifier = Modifier.padding(16.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                if (isLoading) {
                    Text(
                        text = stringResource(R.string.camera_ar_loading_model, item.name),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF405C53),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
                if (saveSucceeded) {
                    Text(
                        text = stringResource(R.string.camera_ar_saved_to_history),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF2F6C58),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                if (arLaunchInProgress) {
                    Text(
                        text = stringResource(R.string.camera_ar_opening_ar),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF405C53),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                (errorMessage ?: saveError)?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF7A3E33),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                if (hasViewerError) {
                    Text(
                        text = stringResource(R.string.camera_ar_model_error_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFF7A3E33),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onViewInAr,
                        enabled = arAvailable,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(stringResource(R.string.camera_ar_open_in_ar))
                    }
                    if (showExperimentalInAppAr) {
                        OutlinedButton(onClick = onTryInAppAr, modifier = Modifier.weight(1f), enabled = inAppArAvailable) {
                            Text(stringResource(R.string.camera_ar_in_app_ar))
                        }
                    }
                    OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.camera_ar_close))
                    }
                }
            }
        }
    }
}

private fun buildModelViewerHtml(item: ArCatalogItem, modelUrl: String): String {
    val safeModelUrl = safeModelViewerUrl(modelUrl)?.toString().orEmpty()
    val modelUrlAttribute = safeModelUrl.htmlAttribute()
    val altAttribute = "3D model of ${item.name}".htmlAttribute()
    return """
    <!doctype html>
    <html>
      <head>
        <meta charset="utf-8" />
        <meta name="viewport" content="width=device-width, initial-scale=1" />
        <meta
          http-equiv="Content-Security-Policy"
          content="default-src 'none'; script-src https://unpkg.com; connect-src https://modelviewer.dev https://*.modelviewer.dev https://storage.googleapis.com https://firebasestorage.googleapis.com; img-src data: https:; style-src 'unsafe-inline'; worker-src blob:;">
        <script
          type="module"
          src="https://unpkg.com/@google/model-viewer@4.2.0/dist/model-viewer.min.js"
          integrity="sha384-vxk4VLyK9yGAWdkf1mZ5Mps7pXW5Zfa3RypRIxvYNM9A9dhz44mM3mfIN1Bajb3B"
          crossorigin="anonymous"
          referrerpolicy="no-referrer"></script>
        <style>
          html, body { margin: 0; padding: 0; width: 100%; height: 100%; background: #f6f0e6; }
          model-viewer { width: 100%; height: 100%; min-height: 320px; --poster-color: transparent; background: #efe9dc; }
        </style>
      </head>
      <body>
        <model-viewer
          src="$modelUrlAttribute"
          alt="$altAttribute"
          camera-controls
          auto-rotate
          exposure="1"
          shadow-intensity="1"
          interaction-prompt="none">
        </model-viewer>
      </body>
    </html>
    """.trimIndent()
}

private fun safeModelViewerUrl(raw: String): Uri? =
    safeHttpsUri(raw)?.takeIf { uri ->
        val host = uri.host?.lowercase().orEmpty()
        host == "modelviewer.dev" ||
            host.endsWith(".modelviewer.dev") ||
            host == "storage.googleapis.com" ||
            host == "firebasestorage.googleapis.com"
    }

private fun Uri.isAllowedModelViewerNavigation(): Boolean {
    if (scheme.equals("about", ignoreCase = true)) return true
    val host = host?.lowercase().orEmpty()
    return scheme.equals("https", ignoreCase = true) &&
        (host == "modelviewer.dev" || host.endsWith(".modelviewer.dev") || host == "unpkg.com")
}

private fun safeHttpsUri(raw: String): Uri? =
    runCatching { raw.trim().toUri() }
        .getOrNull()
        ?.takeIf { uri -> uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() }

private fun String.htmlAttribute(): String =
    replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

@Composable
private fun QrResultPanel(
    result: QrScanResult,
    saved: Boolean,
    statusMessage: String?,
    onCopy: () -> Unit,
    onOpen: () -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFFFAF7F0).copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color(0xFFD8D0C3).copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "QR code detected",
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFF405C53),
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = result.title,
                style = MaterialTheme.typography.bodyLarge,
                color = Color(0xFF1F2522),
                fontWeight = FontWeight.Medium
            )
            result.description?.takeIf { it.isNotBlank() }?.let { description ->
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF405C53)
                )
            }
            statusMessage?.let { status ->
                Text(
                    text = status,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (saved) Color(0xFF2F6C58) else Color(0xFF7A3E33)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (result.type == QrPayloadType.Url || result.type == QrPayloadType.AppDeepLink || result.routeTargetId != null) {
                    OutlinedButton(
                        onClick = onOpen,
                        modifier = Modifier.weight(1f).semantics { contentDescription = "Open QR result" }
                    ) { Text("Open") }
                }
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Copy QR content" }
                ) { Text("Copy") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = onSave,
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Save QR scan" },
                    enabled = !saved
                ) {
                    Text(if (saved) "Saved" else "Save")
                }
                OutlinedButton(
                    onClick = onClose,
                    modifier = Modifier.weight(1f).semantics { contentDescription = "Close QR result" }
                ) { Text("Close") }
            }
        }
    }
}

private fun handleQrOpenAction(
    context: android.content.Context,
    result: QrScanResult,
    onOpenStory: (String) -> Unit
) {
    val routeTargetId = result.routeTargetId
    when {
        routeTargetId != null -> onOpenStory(routeTargetId)
        result.type == QrPayloadType.Url -> {
            val safeUri = safeHttpsUri(result.rawValue) ?: return
            runCatching {
                val intent = Intent(Intent.ACTION_VIEW, safeUri).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
        result.type == QrPayloadType.AppDeepLink -> {
            val sceneId = parseSceneIdFromDeepLink(result.rawValue)
            if (!sceneId.isNullOrBlank()) onOpenStory(sceneId)
        }
        else -> Unit
    }
}

@Composable
private fun ObjectDetectionPanel(
    state: ObjectDetectionState,
    savedMessage: String?,
    debugState: ObjectDebugState,
    onSave: () -> Unit,
    onClear: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFFAF7F0).copy(alpha = 0.9f),
        border = BorderStroke(1.dp, Color(0xFFD8D0C3).copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (state) {
                ObjectDetectionState.Idle,
                ObjectDetectionState.Starting -> {
                    Text(stringResource(R.string.camera_ar_object_mode_title), style = MaterialTheme.typography.titleMedium, color = Color(0xFF405C53), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.camera_ar_object_mode_subtitle_ready), style = MaterialTheme.typography.bodySmall, color = Color(0xFF405C53))
                }
                ObjectDetectionState.Scanning -> {
                    Text(stringResource(R.string.camera_ar_object_mode_scanning), style = MaterialTheme.typography.titleMedium, color = Color(0xFF405C53), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.camera_ar_object_mode_center_hint), style = MaterialTheme.typography.bodySmall, color = Color(0xFF405C53))
                }
                ObjectDetectionState.NoObjectFound -> {
                    Text(stringResource(R.string.camera_ar_object_mode_no_object), style = MaterialTheme.typography.titleMedium, color = Color(0xFF405C53), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.camera_ar_object_mode_center_hint), style = MaterialTheme.typography.bodySmall, color = Color(0xFF405C53))
                }
                is ObjectDetectionState.ObjectFoundUnclassified -> {
                    Text(stringResource(R.string.camera_ar_object_mode_detected), style = MaterialTheme.typography.titleMedium, color = Color(0xFF405C53), fontWeight = FontWeight.SemiBold)
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF405C53))
                }
                is ObjectDetectionState.ObjectClassified -> {
                    val title = if ((state.confidence ?: 0f) >= HIGH_CONFIDENCE_THRESHOLD) {
                        "${state.label} detected"
                    } else {
                        stringResource(R.string.camera_ar_possible_object, state.label)
                    }
                    Text(title, style = MaterialTheme.typography.titleMedium, color = Color(0xFF1F2522), fontWeight = FontWeight.SemiBold)
                    val subtitleParts = buildList {
                        state.category?.takeIf { it.isNotBlank() }?.let(::add)
                        add(if (state.confidence != null && state.confidence >= HIGH_CONFIDENCE_THRESHOLD) {
                            state.sourceLabel()
                        } else {
                            stringResource(R.string.camera_ar_possible_match)
                        })
                        state.confidence?.let { add("${(it * 100).toInt()}%") }
                    }
                    if (subtitleParts.isNotEmpty()) {
                        Text(subtitleParts.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = Color(0xFF405C53))
                    }
                    Text(state.description, style = MaterialTheme.typography.bodySmall, color = Color(0xFF405C53))
                    if (!state.saveAllowed) {
                        Text(stringResource(R.string.camera_ar_privacy_not_saved), style = MaterialTheme.typography.bodySmall, color = Color(0xFF7A5D36))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = onSave,
                            enabled = state.saveAllowed,
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.camera_ar_save)) }
                        OutlinedButton(
                            onClick = onClear,
                            modifier = Modifier.weight(1f)
                        ) { Text(stringResource(R.string.camera_ar_scan_again)) }
                    }
                }
                is ObjectDetectionState.AnalyzerError -> {
                    Text(stringResource(R.string.camera_ar_object_recognition_error), style = MaterialTheme.typography.titleMedium, color = Color(0xFF7A3E33), fontWeight = FontWeight.SemiBold)
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF7A3E33))
                }
                is ObjectDetectionState.Unsupported -> {
                    Text(stringResource(R.string.camera_ar_object_recognition_unavailable), style = MaterialTheme.typography.titleMedium, color = Color(0xFF7A5D36), fontWeight = FontWeight.SemiBold)
                    Text(state.message, style = MaterialTheme.typography.bodySmall, color = Color(0xFF7A5D36))
                }
            }
            savedMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (it.contains("Saved")) Color(0xFF2F6C58) else Color(0xFF7A3E33)
                )
            }
            if (android.os.Build.TYPE != "user") {
                Text(
                    text = "Debug: frames=${debugState.frameReceived}, detectorRunning=${debugState.detectorRunning}, " +
                        "objects=${debugState.lastObjectCount}, labels=${debugState.lastImageLabels.joinToString()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6F746E)
                )
                Text(
                    text = "Debug: selected=${debugState.selectedLabel ?: "-"} source=${debugState.selectedSource ?: "-"} " +
                        "frame=${debugState.frameWidth}x${debugState.frameHeight} rot=${debugState.rotationDegrees}",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF6F746E)
                )
            }
        }
    }
}

@Composable
private fun CameraTargetPanel(
    title: String,
    subtitle: String,
    description: String,
    primaryAction: String,
    onPrimary: () -> Unit,
    secondaryAction: String,
    onSecondary: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Black.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.labelLarge, color = HomeDiscoverColors.sage)
            Text(description, style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.78f))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                SageAuthPrimaryButton(text = primaryAction, enabled = true, onClick = onPrimary, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = onSecondary, modifier = Modifier.weight(1f)) { Text(secondaryAction) }
            }
            OutlinedButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.camera_ar_dismiss)) }
        }
    }
}

private fun parseQrPayload(payload: String): QrScanResult {
    val trimmed = payload.trim()
    if (trimmed.isBlank()) {
        return QrScanResult(
            rawValue = payload,
            type = QrPayloadType.Unknown,
            title = "QR code",
            description = "QR code detected, but we couldn't read its content."
        )
    }
    parseUrl(trimmed)?.let { url ->
        val host = url.host?.takeIf { it.isNotBlank() } ?: "Web link"
        return QrScanResult(
            rawValue = trimmed,
            type = QrPayloadType.Url,
            title = host,
            description = trimmed
        )
    }
    if (trimmed.startsWith("historyinareality://", ignoreCase = true)) {
        val routeId = parseSceneIdFromDeepLink(trimmed)
        return QrScanResult(
            rawValue = trimmed,
            type = QrPayloadType.AppDeepLink,
            title = routeId?.let(::resolveKnownStoryTitle) ?: "History in AReality link",
            description = trimmed,
            routeTargetId = routeId,
            parsedData = mapOf("scheme" to "historyinareality")
        )
    }
    parseStoryCode(trimmed)?.let { storyCode ->
        val readableTitle = resolveKnownStoryTitle(storyCode.id)
        return QrScanResult(
            rawValue = trimmed,
            type = QrPayloadType.AppStoryCode,
            title = readableTitle,
            description = "Scanned authored History in AReality story code.",
            routeTargetId = storyCode.id,
            parsedData = mapOf(
                "kind" to storyCode.kind,
                "id" to storyCode.id
            )
        )
    }
    parseJsonPayload(trimmed)?.let { jsonMap ->
        val title = jsonMap["title"] ?: jsonMap["name"] ?: jsonMap["sceneId"] ?: jsonMap["landmarkId"] ?: "QR data"
        val routeTargetId = jsonMap["id"] ?: jsonMap["sceneId"] ?: jsonMap["landmarkId"]
        return QrScanResult(
            rawValue = trimmed,
            type = QrPayloadType.Json,
            title = title,
            description = jsonMap["type"] ?: "JSON payload",
            parsedData = jsonMap,
            routeTargetId = routeTargetId
        )
    }
    return QrScanResult(
        rawValue = trimmed,
        type = QrPayloadType.Text,
        title = trimmed.take(40).ifBlank { "Text QR code" },
        description = trimmed
    )
}

private fun QrScanResult.enrichWithTarget(target: HeritageTarget?): QrScanResult {
    if (target == null) return this
    return copy(
        title = target.displayName,
        description = target.shortDescription,
        routeTargetId = target.id,
        parsedData = parsedData + mapOf("targetKind" to target.kind.name)
    )
}

private fun parseUrl(value: String): Uri? =
    runCatching { value.toUri() }
        .getOrNull()
        ?.takeIf { uri -> (uri.scheme == "http" || uri.scheme == "https") && !uri.host.isNullOrBlank() }

private fun parseSceneIdFromDeepLink(value: String): String? {
    val uri = runCatching { value.toUri() }.getOrNull() ?: return null
    val pathSegments = uri.pathSegments
    return when {
        uri.host.equals("scene", ignoreCase = true) && pathSegments.isNotEmpty() -> pathSegments.first()
        uri.host.equals("landmark", ignoreCase = true) && pathSegments.isNotEmpty() -> pathSegments.first()
        else -> null
    }
}

private data class StoryCode(val kind: String, val id: String)

private fun parseStoryCode(value: String): StoryCode? {
    val parts = value.split(":")
    if (parts.size < 3 || !parts[0].equals("HIA", ignoreCase = true)) return null
    val id = parts.drop(2).joinToString(":").trim()
    if (id.isBlank()) return null
    return StoryCode(kind = parts[1].uppercase(), id = id)
}

private fun parseJsonPayload(value: String): Map<String, String>? {
    return runCatching {
        val json = org.json.JSONObject(value)
        val map = mutableMapOf<String, String>()
        val keys = json.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            map[key] = json.opt(key)?.toString().orEmpty()
        }
        map
    }.getOrNull()
}

private fun resolveKnownStoryTitle(id: String): String =
    when (id.lowercase()) {
        "varna_roman_thermae_001" -> "Roman Thermae Varna"
        "eiffel_tower" -> "Eiffel Tower"
        "colosseum" -> "Colosseum"
        else -> "Story code"
    }

@Composable
private fun LiveHeritageCameraPreview(
    mode: ScannerMode,
    onQrDetected: (String) -> Unit,
    onObjectDetectionStarting: () -> Unit,
    onObjectDetectionUnsupported: (String) -> Unit,
    onObjectFoundUnclassified: (Rect?, String) -> Unit,
    onObjectDetectionsDetected: (List<ObjectDetectionCandidate>) -> Unit,
    onObjectDetectionError: (String) -> Unit,
    onObjectDebugUpdate: (ObjectDebugState) -> Unit,
    onScannerError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }
    val objectDetector = remember(mode) {
        if (mode != ScannerMode.Object) {
            null
        } else {
            runCatching {
                ObjectDetection.getClient(
                    ObjectDetectorOptions.Builder()
                        .setDetectorMode(ObjectDetectorOptions.STREAM_MODE)
                        .enableClassification()
                        .enableMultipleObjects()
                        .build()
                )
            }.getOrNull()
        }
    }
    val imageLabeler = remember(mode) {
        if (mode != ScannerMode.Object) null
        else runCatching { ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) }.getOrNull()
    }

    LaunchedEffect(mode, objectDetector) {
        if (mode == ScannerMode.Object) {
            if (objectDetector == null) {
                onObjectDetectionUnsupported("Object recognition is not available on this device yet.")
            } else {
                onObjectDetectionStarting()
                if (android.os.Build.TYPE != "user") {
                    Log.d("HomeCameraAnalyzer", "Object mode started")
                }
            }
        }
    }

    DisposableEffect(mode, objectDetector, imageLabeler) {
        onDispose {
            if (mode == ScannerMode.Object) {
                objectDetector?.close()
                imageLabeler?.close()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            cameraExecutor.shutdown()
            barcodeScanner.close()
            objectDetector?.close()
            imageLabeler?.close()
        }
    }

    key(mode) {
        AndroidView(
            modifier = modifier,
            factory = { androidContext ->
                PreviewView(androidContext).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    bindHomeCameraUseCases(
                        lifecycleOwner = lifecycleOwner,
                        previewView = this,
                        cameraExecutor = cameraExecutor,
                        mode = mode,
                        barcodeScanner = barcodeScanner,
                        objectDetector = objectDetector,
                        imageLabeler = imageLabeler,
                        onQrDetected = onQrDetected,
                        onObjectFoundUnclassified = onObjectFoundUnclassified,
                        onObjectDetectionsDetected = onObjectDetectionsDetected,
                        onObjectDetectionError = onObjectDetectionError,
                        onObjectDebugUpdate = onObjectDebugUpdate,
                        onScannerError = onScannerError
                    )
                }
            }
        )
    }
}

private fun bindHomeCameraUseCases(
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    cameraExecutor: ExecutorService,
    mode: ScannerMode,
    barcodeScanner: BarcodeScanner,
    objectDetector: ObjectDetector?,
    imageLabeler: ImageLabeler?,
    onQrDetected: (String) -> Unit,
    onObjectFoundUnclassified: (Rect?, String) -> Unit,
    onObjectDetectionsDetected: (List<ObjectDetectionCandidate>) -> Unit,
    onObjectDetectionError: (String) -> Unit,
    onObjectDebugUpdate: (ObjectDebugState) -> Unit,
    onScannerError: () -> Unit
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(previewView.context)
    cameraProviderFuture.addListener(
        {
            runCatching {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                analysis.setAnalyzer(
                    cameraExecutor,
                    HomeCameraAnalyzer(
                        mode = mode,
                        barcodeScanner = barcodeScanner,
                        objectDetector = objectDetector,
                        imageLabeler = imageLabeler,
                        onQrDetected = onQrDetected,
                        onObjectFoundUnclassified = onObjectFoundUnclassified,
                        onObjectDetectionsDetected = onObjectDetectionsDetected,
                        onObjectDetectionError = onObjectDetectionError,
                        onObjectDebugUpdate = onObjectDebugUpdate
                    )
                )
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            }.onFailure {
                onScannerError()
            }
        },
        ContextCompat.getMainExecutor(previewView.context)
    )
}

private class HomeCameraAnalyzer(
    private val mode: ScannerMode,
    private val barcodeScanner: BarcodeScanner,
    private val objectDetector: ObjectDetector?,
    private val imageLabeler: ImageLabeler?,
    private val onQrDetected: (String) -> Unit,
    private val onObjectFoundUnclassified: (Rect?, String) -> Unit,
    private val onObjectDetectionsDetected: (List<ObjectDetectionCandidate>) -> Unit,
    private val onObjectDetectionError: (String) -> Unit,
    private val onObjectDebugUpdate: (ObjectDebugState) -> Unit
) : ImageAnalysis.Analyzer {
    @Volatile
    private var processing = false
    private var lastObjectInferenceAtMs = 0L
    private var lastLogAtMs = 0L

    @SuppressLint("UnsafeOptInUsageError") // ExperimentalGetImage: stable ML Kit analyzer contract for ImageProxy.#image.
    override fun analyze(imageProxy: ImageProxy) {
        if (processing || mode == ScannerMode.Ar) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        processing = true
        if (mode == ScannerMode.Object) {
            val now = System.currentTimeMillis()
            onObjectDebugUpdate(
                ObjectDebugState(
                    frameReceived = true,
                    detectorRunning = true,
                    frameWidth = imageProxy.width,
                    frameHeight = imageProxy.height,
                    rotationDegrees = imageProxy.imageInfo.rotationDegrees
                )
            )
            if (android.os.Build.TYPE != "user" && now - lastLogAtMs > 1200L) {
                lastLogAtMs = now
                Log.d(
                    "HomeCameraAnalyzer",
                    "frame mode=${mode.rawValue} frameReceived=true width=${imageProxy.width} " +
                        "height=${imageProxy.height} rotation=${imageProxy.imageInfo.rotationDegrees} timestamp=$now"
                )
            }
        }
        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        when (mode) {
            ScannerMode.Qr -> barcodeScanner.process(inputImage)
                .addOnSuccessListener { barcodes ->
                    barcodes.firstNotNullOfOrNull { it.rawValue }?.let(onQrDetected)
                }
                .addOnCompleteListener { finishFrame(imageProxy) }

            ScannerMode.Object -> {
                val now = System.currentTimeMillis()
                if (now - lastObjectInferenceAtMs < OBJECT_DETECTION_THROTTLE_MS) {
                    finishFrame(imageProxy)
                    return
                }
                lastObjectInferenceAtMs = now
                val detector = objectDetector
                if (detector == null) {
                    onObjectDetectionError("Object recognition is unavailable.")
                    finishFrame(imageProxy)
                    return
                }
                val frameStart = System.currentTimeMillis()
                var fallbackStarted = false
                detector.process(inputImage)
                    .addOnSuccessListener { objects ->
                        val candidates = objects.mapNotNull { detected ->
                            val firstLabel = detected.labels.maxByOrNull { it.confidence }
                            firstLabel?.let {
                                ObjectDetectionCandidate(
                                    label = normalizeObjectLabel(it.text),
                                    confidence = it.confidence,
                                    boundingBox = detected.boundingBox,
                                    source = "object_detection"
                                )
                            }
                        }
                        if (android.os.Build.TYPE != "user") {
                            Log.d(
                                "HomeCameraAnalyzer",
                                "detectorRunning=true processingTimeMs=${System.currentTimeMillis() - frameStart} " +
                                    "detectedObjectCount=${objects.size} objects=${objects.describeForLog()}"
                            )
                        }
                        if (candidates.isNotEmpty()) {
                            onObjectDetectionsDetected(candidates)
                            onObjectDebugUpdate(
                                ObjectDebugState(
                                    frameReceived = true,
                                    detectorRunning = false,
                                    frameWidth = imageProxy.width,
                                    frameHeight = imageProxy.height,
                                    rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                                    lastObjectCount = objects.size
                                )
                            )
                            finishFrame(imageProxy)
                            return@addOnSuccessListener
                        }
                        if (objects.isNotEmpty()) {
                            onObjectFoundUnclassified(
                                objects.first().boundingBox,
                                "Object detected. Identifying…"
                            )
                        }
                        fallbackStarted = true
                        runImageLabelFallback(
                            inputImage = inputImage,
                            imageWidth = imageProxy.width,
                            imageHeight = imageProxy.height,
                            rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                            onComplete = { finishFrame(imageProxy) }
                        )
                    }
                    .addOnFailureListener {
                        fallbackStarted = true
                        runImageLabelFallback(
                            inputImage = inputImage,
                            imageWidth = imageProxy.width,
                            imageHeight = imageProxy.height,
                            rotationDegrees = imageProxy.imageInfo.rotationDegrees,
                            onComplete = { finishFrame(imageProxy) }
                        )
                    }
                    .addOnCompleteListener {
                        if (!fallbackStarted) finishFrame(imageProxy)
                    }
            }

            ScannerMode.Ar -> finishFrame(imageProxy)
        }
    }

    private fun runImageLabelFallback(
        inputImage: InputImage,
        imageWidth: Int,
        imageHeight: Int,
        rotationDegrees: Int,
        onComplete: () -> Unit
    ) {
        val labeler = imageLabeler ?: run {
            onObjectFoundUnclassified(
                null,
                "Object detected. Move closer or improve lighting for a better match."
            )
            onComplete()
            return
        }
        labeler.process(inputImage)
            .addOnSuccessListener { labels ->
                if (android.os.Build.TYPE != "user") {
                    Log.d(
                        "HomeCameraAnalyzer",
                        "imageLabels=${labels.take(3).map { "${it.text}:${it.confidence}" }}"
                    )
                }
                val normalized = labels
                    .sortedByDescending { it.confidence }
                    .take(3)
                    .map {
                        ObjectDetectionCandidate(
                            label = normalizeObjectLabel(it.text),
                            confidence = it.confidence,
                            boundingBox = null,
                            source = "image_labeling"
                        )
                    }
                onObjectDebugUpdate(
                    ObjectDebugState(
                        frameReceived = true,
                        detectorRunning = false,
                        frameWidth = imageWidth,
                        frameHeight = imageHeight,
                        rotationDegrees = rotationDegrees,
                        lastImageLabels = normalized.map { it.label }
                    )
                )
                if (normalized.isNotEmpty()) {
                    onObjectDetectionsDetected(normalized)
                }
            }
            .addOnFailureListener {
                onObjectFoundUnclassified(
                    null,
                    "I found an object, but I’m not confident what it is. Try moving closer or improving lighting."
                )
            }
            .addOnCompleteListener { onComplete() }
    }

    private fun normalizeObjectLabel(raw: String): String {
        val label = raw.trim().lowercase()
        return when {
            label.contains("mobile phone") || label.contains("cell phone") -> "Phone"
            label.contains("phone") -> "Phone"
            label.contains("computer") || label.contains("laptop") -> "Laptop"
            label.contains("potted plant") || label.contains("plant") -> "Plant"
            label.contains("drinkware") || label.contains("mug") || label.contains("cup") -> "Cup"
            label.contains("bottle") -> "Bottle"
            label.contains("chair") -> "Chair"
            label.contains("book") -> "Book"
            else -> raw.replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
        }
    }

    private fun List<DetectedObject>.describeForLog(): String =
        joinToString(prefix = "[", postfix = "]") { detected ->
            val labels = detected.labels.joinToString { "${it.text}:${it.confidence}" }
            "{boundingBox=${detected.boundingBox},trackingId=${detected.trackingId},labels=[$labels]}"
        }

    private fun finishFrame(imageProxy: ImageProxy) {
        if (!processing) return
        imageProxy.close()
        processing = false
    }
}

private fun ObjectDetectionState.ObjectClassified.sourceLabel(): String =
    when (source) {
        "object_detection" -> "Object detection"
        "image_labeling" -> "Image labeling"
        else -> "Object recognition"
    }
