package com.heritage.core.ar

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import com.heritage.core.model.ArCatalogItem
import com.heritage.core.model.ArAvailability
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.TrackingState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

data class InAppArAvailabilityResult(
    val canUseInAppAr: Boolean,
    val message: String? = null
)

sealed class ArModelLoadResult {
    data class Available(
        val itemId: String,
        val name: String,
        val source: ArModelSource,
        val scale: Float,
        val attribution: String?
    ) : ArModelLoadResult()

    data class Unavailable(val reason: String) : ArModelLoadResult()
    data class Error(val message: String, val cause: Throwable? = null) : ArModelLoadResult()
}

interface ArSessionService {
    val trackingState: StateFlow<TrackingState>
    val trackingDiagnostics: StateFlow<ArTrackingDiagnostics>
    val events: SharedFlow<ArEvent>
    fun checkAvailability(context: Context): InAppArAvailabilityResult
    fun configureForPlacement(targetId: String)
    fun loadModel(source: ArModelSource, scale: Float): ArModelLoadState
    fun attach(activity: Activity, container: ViewGroup)
    fun resetPlacement()
    fun release()
}

interface ArModelService {
    fun resolveModel(item: ArCatalogItem): ArModelLoadResult
}

interface ArPlacementService {
    fun placeLoadedModelOnSurface(target: HeritageTarget): PlacementResult
    fun placeLoadedModel(target: HeritageTarget): PlacementResult
    fun resetPlacement(target: HeritageTarget)
}

@Singleton
class DefaultArSessionService @Inject constructor(
    private val arEngine: ArEngine
) : ArSessionService {
    override val trackingState: StateFlow<TrackingState> = arEngine.trackingState
    override val trackingDiagnostics: StateFlow<ArTrackingDiagnostics> = arEngine.trackingDiagnostics
    override val events: SharedFlow<ArEvent> = arEngine.events

    override fun checkAvailability(context: Context): InAppArAvailabilityResult {
        val availability = arEngine.checkAvailability(context)
        return when (availability) {
            ArAvailability.Supported -> InAppArAvailabilityResult(true)
            ArAvailability.Checking -> InAppArAvailabilityResult(
                canUseInAppAr = false,
                message = "Checking AR readiness. You can use Google AR Viewer meanwhile."
            )
            ArAvailability.Unknown -> InAppArAvailabilityResult(
                canUseInAppAr = false,
                message = "In-app AR support is still being checked. You can use Google AR Viewer meanwhile."
            )
            ArAvailability.Unsupported -> InAppArAvailabilityResult(
                canUseInAppAr = false,
                message = "In-app AR is unavailable on this device. You can open Google AR Viewer."
            )
        }
    }

    override fun configureForPlacement(targetId: String) {
        arEngine.configure(
            ArSessionConfiguration(
                augmentedImagesEnabled = false,
                planePlacementTargetId = targetId,
                geospatialEnabled = false
            )
        )
    }

    override fun attach(activity: Activity, container: ViewGroup) {
        arEngine.attach(activity, container)
    }

    override fun loadModel(source: ArModelSource, scale: Float): ArModelLoadState =
        arEngine.loadModel(source, scale)

    override fun resetPlacement() {
        arEngine.resetPlacement()
    }

    override fun release() {
        arEngine.release()
    }
}

@Singleton
class DefaultArModelService @Inject constructor() : ArModelService {
    override fun resolveModel(item: ArCatalogItem): ArModelLoadResult {
        if (!item.isModelAvailable || !item.inAppModelAvailable) {
            return ArModelLoadResult.Unavailable("This AR model is not available for in-app placement yet.")
        }
        val localModelAsset = item.localModelAsset
        val inAppModelUrl = item.inAppModelUrl
        return when {
            !localModelAsset.isNullOrBlank() -> ArModelLoadResult.Available(
                itemId = item.id,
                name = item.name,
                source = ArModelSource.LocalAsset(localModelAsset),
                scale = item.inAppModelScale,
                attribution = item.attribution
            )
            !inAppModelUrl.isNullOrBlank() && inAppModelUrl.startsWith("https://") ->
                ArModelLoadResult.Unavailable("In-app AR needs a bundled model. Use Open in AR for remote GLB models.")
            else -> ArModelLoadResult.Unavailable("This AR model is not available for in-app placement yet.")
        }
    }
}

@Singleton
class DefaultArPlacementService @Inject constructor(
    private val arEngine: ArEngine
) : ArPlacementService {
    override fun placeLoadedModelOnSurface(target: HeritageTarget): PlacementResult =
        arEngine.placeLoadedModelOnSurface(target.id)

    override fun placeLoadedModel(target: HeritageTarget): PlacementResult =
        arEngine.placeLoadedModelInFront(target.id)

    override fun resetPlacement(target: HeritageTarget) {
        arEngine.resetPlacement()
        arEngine.requestPlanePlacement(target)
    }
}
