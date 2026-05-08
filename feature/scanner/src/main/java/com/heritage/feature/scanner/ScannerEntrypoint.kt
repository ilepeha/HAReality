package com.heritage.feature.scanner

import android.annotation.SuppressLint
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import com.heritage.core.model.RecognitionSignal
import com.heritage.data.content.InteractionHistoryEntry
import com.heritage.data.content.UserPreferencesRepository
import com.heritage.data.content.scanner.ScannerResultHistoryBridge
import com.heritage.domain.recognition.CameraRecognitionOutcome
import com.heritage.domain.recognition.RecognizeTargetFromCameraUseCase
import com.heritage.domain.recognition.ResolveTargetUseCase
import com.heritage.core.designsystem.AppScreenScaffold
import com.heritage.core.designsystem.InfoCard
import com.heritage.core.designsystem.PrimaryActionButton
import com.heritage.core.designsystem.SecondaryActionButton
import com.heritage.core.designsystem.SectionHeader
import com.heritage.core.model.ScannerResult
import com.heritage.feature.scanner.recognition.ScannerRecognitionTelemetry
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ScannerUiState(
    val qrInput: String = "",
    val loading: Boolean = false,
    val cameraPermissionGranted: Boolean = false,
    val lastDetectedQr: String? = null,
    val lastVisualLabel: String? = null,
    val scannerDebugEnabled: Boolean = false,
    val debugProviderSource: String? = null,
    val debugOutcome: String? = null,
    val debugConfidence: Float? = null,
    val debugLatencyMs: Long? = null,
    val message: String? = null,
    val resolvedTargetId: String? = null,
    val resolvedTargetName: String? = null,
    val resolvedTargetKind: String? = null
)

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val resolveTargetUseCase: ResolveTargetUseCase,
    private val recognizeTargetFromCameraUseCase: RecognizeTargetFromCameraUseCase,
    private val telemetry: ScannerRecognitionTelemetry,
    private val userPreferencesStore: UserPreferencesRepository,
    private val scannerResultHistoryBridge: ScannerResultHistoryBridge
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private var lastResolvedQr: String? = null
    private var lastResolvedTimestampMs: Long = 0L

    init {
        observePreferences()
    }

    fun onCameraPermissionChanged(granted: Boolean) {
        _uiState.update {
            it.copy(
                cameraPermissionGranted = granted,
                message = if (granted) it.message else "Camera permission is required for live QR scanning."
            )
        }
    }

    fun onQrDetected(value: String) {
        _uiState.update { it.copy(lastDetectedQr = value) }
        resolveQr(value)
    }

    fun onVisualLabelsDetected(labels: List<String>) {
        if (labels.isEmpty()) return
        _uiState.update { it.copy(lastVisualLabel = labels.first()) }
        if (uiState.value.loading || uiState.value.resolvedTargetId != null) return

        viewModelScope.launch {
            when (val outcome = recognizeTargetFromCameraUseCase(labels)) {
                is CameraRecognitionOutcome.Suggestion -> {
                    telemetry.onDecision(
                        source = outcome.source.name,
                        outcome = "suggestion",
                        confidence = outcome.confidence,
                        latencyMs = outcome.latencyMs
                    )
                    _uiState.update {
                        it.copy(
                            message = "Possible object: ${outcome.target.displayName}. ${outcome.reason}",
                            debugProviderSource = outcome.source.name,
                            debugOutcome = "suggestion",
                            debugConfidence = outcome.confidence,
                            debugLatencyMs = outcome.latencyMs
                        )
                    }
                }

                is CameraRecognitionOutcome.Unresolved -> {
                    telemetry.onDecision(
                        source = "none",
                        outcome = "unresolved",
                        confidence = null,
                        latencyMs = outcome.latencyMs
                    )
                    _uiState.update {
                        it.copy(
                            debugProviderSource = "none",
                            debugOutcome = "unresolved",
                            debugConfidence = null,
                            debugLatencyMs = outcome.latencyMs
                        )
                    }
                }
            }
        }
    }

    fun onQrInputChanged(value: String) {
        _uiState.update { it.copy(qrInput = value, message = null, resolvedTargetId = null, resolvedTargetName = null, resolvedTargetKind = null) }
    }

    fun resolveQr() {
        val qrCode = uiState.value.qrInput.trim()
        if (qrCode.isEmpty()) {
            _uiState.update { it.copy(message = "Enter or paste a QR value first.") }
            return
        }
        resolveQr(qrCode)
    }

    private fun resolveQr(qrCode: String) {
        if (uiState.value.loading || uiState.value.resolvedTargetId != null) return
        val now = System.currentTimeMillis()
        if (lastResolvedQr == qrCode && now - lastResolvedTimestampMs < 2_500L) return

        viewModelScope.launch {
            _uiState.update { it.copy(loading = true, message = null) }
            val startMs = System.currentTimeMillis()
            val target = resolveTargetUseCase(RecognitionSignal.QrCodeMatched(qrCode))
            val latencyMs = System.currentTimeMillis() - startMs
            lastResolvedQr = qrCode
            lastResolvedTimestampMs = now
            if (target != null) {
                scannerResultHistoryBridge.handleScannerResult(
                    ScannerResult.Qr(
                        payload = qrCode,
                        title = target.displayName
                    )
                )
                userPreferencesStore.addInteractionHistoryEntry(
                    InteractionHistoryEntry(
                        title = target.displayName,
                        category = target.kind.name,
                        timeLabel = "Just now"
                    )
                )
            }
            telemetry.onDecision(
                source = "QrCode",
                outcome = if (target != null) "resolved" else "unresolved",
                confidence = if (target != null) 1f else null,
                latencyMs = latencyMs
            )
            _uiState.update {
                it.copy(
                    loading = false,
                    resolvedTargetId = target?.id,
                    resolvedTargetName = target?.displayName,
                    resolvedTargetKind = target?.kind?.name,
                    debugProviderSource = "QrCode",
                    debugOutcome = if (target != null) "resolved" else "unresolved",
                    debugConfidence = if (target != null) 1f else null,
                    debugLatencyMs = latencyMs,
                    message = if (target == null) {
                        "No target found for this QR code."
                    } else {
                        "Resolved: ${target.displayName}"
                    }
                )
            }
        }
    }

    fun clearResolvedTarget() {
        _uiState.update {
            it.copy(
                resolvedTargetId = null,
                resolvedTargetName = null,
                resolvedTargetKind = null,
                message = "Ready for the next authored QR code."
            )
        }
    }

    private fun observePreferences() {
        viewModelScope.launch {
            userPreferencesStore.preferences.collectLatest { prefs ->
                _uiState.update { it.copy(scannerDebugEnabled = prefs.scannerDebugEnabled) }
            }
        }
    }
}

@Composable
fun ScannerScreen(
    onBack: () -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenAr: (String) -> Unit,
    viewModel: ScannerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var hasRequestedPermission by remember { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onCameraPermissionChanged(granted)
    }
    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onCameraPermissionChanged(granted)
        if (!granted && !hasRequestedPermission) {
            hasRequestedPermission = true
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    AppScreenScaffold(verticalSpacing = 14) {
        SectionHeader(
            title = stringResource(R.string.scanner_title),
            subtitle = stringResource(R.string.scanner_subtitle)
        )

        if (state.cameraPermissionGranted) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp)
                ) {
                    CameraQrPreview(
                        onQrDetected = viewModel::onQrDetected,
                        onVisualLabelsDetected = viewModel::onVisualLabelsDetected,
                        visualSuggestionsEnabled = state.scannerDebugEnabled,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        text = stringResource(R.string.scanner_camera_hint),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(10.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        } else {
            SecondaryActionButton(
                text = stringResource(R.string.scanner_grant_camera),
                onClick = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        state.lastDetectedQr?.let { detected ->
            InfoCard { Text(text = "Detected QR: $detected", style = MaterialTheme.typography.labelMedium) }
        }
        state.lastVisualLabel?.let { label ->
            InfoCard { Text(text = "Visual label: $label", style = MaterialTheme.typography.labelMedium) }
        }
        if (state.scannerDebugEnabled && (state.debugOutcome != null || state.debugProviderSource != null)) {
            InfoCard {
                Text(text = "Recognition Debug", style = MaterialTheme.typography.labelLarge)
                Text("Source: ${state.debugProviderSource ?: "n/a"}")
                Text("Outcome: ${state.debugOutcome ?: "n/a"}")
                Text("Confidence: ${state.debugConfidence?.let { conf -> "${(conf * 100).toInt()}%" } ?: "n/a"}")
                Text("Latency: ${state.debugLatencyMs?.let { "${it}ms" } ?: "n/a"}")
            }
        }

        state.resolvedTargetId?.let { targetId ->
            ScannerResolvedTargetActions(
                targetId = targetId,
                targetName = state.resolvedTargetName,
                targetKind = state.resolvedTargetKind,
                onOpenStory = onOpenStory,
                onOpenAr = onOpenAr,
                onScanAnother = viewModel::clearResolvedTarget
            )
        }

        InfoCard {
            Text(text = stringResource(R.string.scanner_manual_input), style = MaterialTheme.typography.titleSmall)
            OutlinedTextField(
                value = state.qrInput,
                onValueChange = viewModel::onQrInputChanged,
                label = { Text(stringResource(R.string.scanner_qr_value_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = stringResource(R.string.scanner_sample_value),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryActionButton(
                    text = if (state.loading) {
                        stringResource(R.string.scanner_resolving)
                    } else {
                        stringResource(R.string.scanner_resolve_qr)
                    },
                    onClick = viewModel::resolveQr,
                    enabled = !state.loading,
                    modifier = Modifier.weight(1f)
                )
                SecondaryActionButton(
                    text = stringResource(R.string.scanner_use_sample),
                    onClick = { viewModel.onQrInputChanged("EXHIBIT_COIN_001") },
                    enabled = !state.loading,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        state.message?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun ScannerResolvedTargetActions(
    targetId: String,
    targetName: String?,
    targetKind: String?,
    onOpenStory: (String) -> Unit,
    onOpenAr: (String) -> Unit,
    onScanAnother: () -> Unit,
    modifier: Modifier = Modifier
) {
    InfoCard(modifier = modifier) {
        Text(text = stringResource(R.string.scanner_target_resolved), style = MaterialTheme.typography.titleSmall)
        Text(
            text = targetName ?: targetId,
            style = MaterialTheme.typography.titleMedium
        )
        targetKind?.let { kind ->
            Text(
                text = kind,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            PrimaryActionButton(
                text = stringResource(R.string.scanner_open_story),
                onClick = { onOpenStory(targetId) },
                enabled = true,
                modifier = Modifier.weight(1f)
            )
            SecondaryActionButton(
                text = stringResource(R.string.scanner_open_ar),
                onClick = { onOpenAr(targetId) },
                enabled = true,
                modifier = Modifier.weight(1f)
            )
        }
        SecondaryActionButton(
            text = stringResource(R.string.scanner_scan_another),
            onClick = onScanAnother,
            enabled = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CameraQrPreview(
    onQrDetected: (String) -> Unit,
    onVisualLabelsDetected: (List<String>) -> Unit,
    visualSuggestionsEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val scanner = remember {
        BarcodeScanning.getClient(
            BarcodeScannerOptions.Builder()
                .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
                .build()
        )
    }
    val imageLabeler = remember(visualSuggestionsEnabled) {
        if (visualSuggestionsEnabled) ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) else null
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { ProcessCameraProvider.getInstance(context).get().unbindAll() }
            cameraExecutor.shutdown()
            scanner.close()
        }
    }

    DisposableEffect(imageLabeler) {
        onDispose { imageLabeler?.close() }
    }

    key(visualSuggestionsEnabled) {
        AndroidView(
            modifier = modifier,
            factory = { androidContext ->
                PreviewView(androidContext).apply {
                    scaleType = PreviewView.ScaleType.FILL_CENTER
                    bindCameraUseCases(
                        lifecycleOwner = lifecycleOwner,
                        previewView = this,
                        cameraExecutor = cameraExecutor,
                        barcodeScanner = scanner,
                        imageLabeler = imageLabeler,
                        onQrDetected = onQrDetected,
                        onVisualLabelsDetected = onVisualLabelsDetected
                    )
                }
            }
        )
    }
}

private fun bindCameraUseCases(
    lifecycleOwner: LifecycleOwner,
    previewView: PreviewView,
    cameraExecutor: ExecutorService,
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    imageLabeler: com.google.mlkit.vision.label.ImageLabeler?,
    onQrDetected: (String) -> Unit,
    onVisualLabelsDetected: (List<String>) -> Unit
) {
    val cameraProviderFuture = ProcessCameraProvider.getInstance(previewView.context)
    cameraProviderFuture.addListener(
        {
            val cameraProvider = cameraProviderFuture.get()
            val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(
                cameraExecutor,
                MultiSignalAnalyzer(
                    barcodeScanner = barcodeScanner,
                    imageLabeler = imageLabeler,
                    onQrDetected = onQrDetected,
                    onVisualLabelsDetected = onVisualLabelsDetected
                )
            )

            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                CameraSelector.DEFAULT_BACK_CAMERA,
                preview,
                analysis
            )
        },
        ContextCompat.getMainExecutor(previewView.context)
    )
}

private class MultiSignalAnalyzer(
    private val barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    private val imageLabeler: com.google.mlkit.vision.label.ImageLabeler?,
    private val onQrDetected: (String) -> Unit,
    private val onVisualLabelsDetected: (List<String>) -> Unit
) : ImageAnalysis.Analyzer {
    @Volatile
    private var processing = false
    private var lastVisualInferenceMs = 0L

    @SuppressLint("UnsafeOptInUsageError") // ExperimentalGetImage: ML Kit needs MediaImage from ImageProxy.#image.
    override fun analyze(imageProxy: ImageProxy) {
        if (processing) {
            imageProxy.close()
            return
        }
        val mediaImage = imageProxy.image
        if (mediaImage == null) {
            imageProxy.close()
            return
        }
        processing = true
        val inputImage = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        barcodeScanner.process(inputImage)
            .addOnSuccessListener { barcodes ->
                val qrValue = barcodes.firstNotNullOfOrNull { it.rawValue }
                if (qrValue != null) {
                    onQrDetected(qrValue)
                    finishFrame(imageProxy)
                    return@addOnSuccessListener
                }
                val now = System.currentTimeMillis()
                if (now - lastVisualInferenceMs < VISUAL_INFERENCE_INTERVAL_MS) {
                    finishFrame(imageProxy)
                    return@addOnSuccessListener
                }
                val activeLabeler = imageLabeler
                if (activeLabeler == null) {
                    finishFrame(imageProxy)
                    return@addOnSuccessListener
                }
                lastVisualInferenceMs = now
                activeLabeler.process(inputImage)
                    .addOnSuccessListener { labels ->
                        val labelTexts = labels.map { it.text }
                        if (labelTexts.isNotEmpty()) onVisualLabelsDetected(labelTexts)
                    }
                    .addOnCompleteListener { finishFrame(imageProxy) }
            }
            .addOnFailureListener { finishFrame(imageProxy) }
    }

    private fun finishFrame(imageProxy: ImageProxy) {
        imageProxy.close()
        processing = false
    }

    private companion object {
        const val VISUAL_INFERENCE_INTERVAL_MS = 1_500L
    }
}
