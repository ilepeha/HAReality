package com.heritage.core.ar

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import com.heritage.core.model.ArAvailability
import com.heritage.core.model.AnchorStrategy
import com.heritage.core.model.GeospatialStatus
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.InstallState
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.RecognitionSignal
import com.heritage.core.model.TrackingState
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

data class ArTrackingDiagnostics(
    val trackingState: TrackingState = TrackingState.NotStarted,
    val trackingFailureReason: String? = null,
    val detectedPlaneCount: Int = 0,
    val hasHorizontalPlane: Boolean = false,
    val hitTestAvailable: Boolean = false,
    val planeDetectionEnabled: Boolean = true,
    val modelReady: Boolean = false,
    val canPlaceInFrontOfCamera: Boolean = false
)

data class PlacementResult(
    val success: Boolean,
    val reason: String? = null,
    val message: String? = null
)

sealed class ArModelSource {
    data class LocalAsset(val assetPath: String) : ArModelSource()
    data class RemoteUrl(val url: String) : ArModelSource()
}

sealed class ArModelLoadState {
    data object Idle : ArModelLoadState()
    data object Loading : ArModelLoadState()
    data class Ready(val source: ArModelSource, val scale: Float) : ArModelLoadState()
    data class Failed(val message: String) : ArModelLoadState()
}

data class AugmentedImageBinding(
    val imageDatabaseKey: String,
    val referenceImageName: String,
    val targetId: String
)

data class ArSessionConfiguration(
    val augmentedImagesEnabled: Boolean = false,
    val imageBindings: List<AugmentedImageBinding> = emptyList(),
    val planePlacementTargetId: String? = null,
    val geospatialEnabled: Boolean = false,
    val streetscapeGeometryEnabled: Boolean = false,
    val depthEnabledWhenSupported: Boolean = true,
    val instantPlacementEnabledTemporarily: Boolean = false,
    val qrScanningEnabled: Boolean = false
)

data class GeospatialAnchorRequest(
    val target: HeritageTarget,
    val rule: RecognitionRule,
    val preferredStrategy: AnchorStrategy
)

sealed interface ArEvent {
    data class RecognitionSignalEmitted(val signal: RecognitionSignal) : ArEvent
    data class PlaneAnchorPlaced(val targetId: String, val anchorId: String) : ArEvent
    data class GeospatialAnchorPlaced(
        val targetId: String,
        val anchorId: String,
        val strategy: AnchorStrategy
    ) : ArEvent
    data class CapabilitiesUpdated(val depthSupported: Boolean) : ArEvent
    data class SessionMessage(val message: String) : ArEvent
}

interface ArEngine {
    val trackingState: StateFlow<TrackingState>
    val geospatialStatus: StateFlow<GeospatialStatus>
    val trackingDiagnostics: StateFlow<ArTrackingDiagnostics>
    val events: SharedFlow<ArEvent>

    fun checkAvailability(context: Context): ArAvailability
    fun resolveInstallState(activity: Activity, userRequestedInstall: Boolean): InstallState
    fun configure(configuration: ArSessionConfiguration)
    fun attach(activity: Activity, container: ViewGroup)
    fun enableAugmentedImages(enabled: Boolean)
    fun checkVpsAvailability(latitude: Double, longitude: Double)
    fun requestPlanePlacement(target: HeritageTarget)
    fun requestGeospatialPlacement(request: GeospatialAnchorRequest)
    fun loadModel(source: ArModelSource, scale: Float): ArModelLoadState
    fun placeLoadedModelOnSurface(targetId: String): PlacementResult
    fun placeLoadedModelInFront(targetId: String): PlacementResult
    fun resetPlacement()
    fun release()
}
