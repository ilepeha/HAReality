package com.heritage.core.ar

import android.app.Activity
import android.content.Context
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import android.view.MotionEvent
import android.view.Surface
import android.view.ViewGroup
import android.widget.FrameLayout
import com.google.ar.core.Anchor
import com.google.ar.core.ArCoreApk
import com.google.ar.core.AugmentedImage
import com.google.ar.core.AugmentedImageDatabase
import com.google.ar.core.Config
import com.google.ar.core.Coordinates2d
import com.google.ar.core.DepthPoint
import com.google.ar.core.Earth
import com.google.ar.core.Frame
import com.google.ar.core.HitResult
import com.google.ar.core.Plane
import com.google.ar.core.Pose
import com.google.ar.core.Session
import com.google.ar.core.TrackingState as ArCoreTrackingState
import com.google.ar.core.TrackingFailureReason
import com.google.ar.core.VpsAvailability
import com.google.ar.core.exceptions.CameraNotAvailableException
import com.google.ar.core.exceptions.NotYetAvailableException
import com.google.ar.core.exceptions.UnavailableApkTooOldException
import com.google.ar.core.exceptions.UnavailableArcoreNotInstalledException
import com.google.ar.core.exceptions.UnavailableDeviceNotCompatibleException
import com.google.ar.core.exceptions.UnavailableSdkTooOldException
import com.google.ar.core.exceptions.UnavailableUserDeclinedInstallationException
import com.google.mlkit.vision.barcode.BarcodeScannerOptions
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.heritage.core.model.ArAvailability
import com.heritage.core.model.AnchorStrategy
import com.heritage.core.model.GeospatialAccuracyState
import com.heritage.core.model.GeospatialStatus
import com.heritage.core.model.GeospatialSupportState
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.InstallState
import com.heritage.core.model.RecognitionSignal
import com.heritage.core.model.TrackingState
import com.heritage.core.model.VpsAvailabilityState
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.UUID
import java.util.function.BiConsumer
import java.util.function.Consumer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

class ArCoreEngine(
    private val appContext: Context
) : ArEngine {
    private val _trackingState = MutableStateFlow(TrackingState.NotStarted)
    override val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

    private val _geospatialStatus = MutableStateFlow(GeospatialStatus())
    override val geospatialStatus: StateFlow<GeospatialStatus> = _geospatialStatus.asStateFlow()

    private val _trackingDiagnostics = MutableStateFlow(ArTrackingDiagnostics())
    override val trackingDiagnostics: StateFlow<ArTrackingDiagnostics> = _trackingDiagnostics.asStateFlow()

    private val _events = MutableSharedFlow<ArEvent>(extraBufferCapacity = 32)
    override val events: SharedFlow<ArEvent> = _events.asSharedFlow()

    private var configuration = ArSessionConfiguration()
    private var session: Session? = null
    private var sceneView: ArCoreSceneView? = null
    private var targetForNextTap: HeritageTarget? = null
    private var pendingGeospatialAnchor: GeospatialAnchorRequest? = null
    private val emittedImageNames = mutableSetOf<String>()
    private val activeAnchors = mutableMapOf<String, Anchor>()
    private var currentModelLoadState: ArModelLoadState = ArModelLoadState.Idle
    private var currentModelScale: Float = 1f
    private var currentModelColor: FloatArray = floatArrayOf(0.15f, 0.35f, 0.3f, 1.0f)
    private var currentRenderableModel: RenderableModel = RenderableModel.defaultMarker()
    private var lastCameraPose: Pose? = null
    private var modelLoadCompletedAtMs: Long = 0L
    private var lastDiagnosticsEmitAtMs: Long = 0L
    private var lastEmittedDiagnostics = ArTrackingDiagnostics()
    private var frameStatsWindowStartMs: Long = System.currentTimeMillis()
    private var frameStatsCount: Int = 0
    private var trackingUpdateCount: Int = 0
    private var planeUpdateCount: Int = 0
    
    private val barcodeScanner = BarcodeScanning.getClient(
        BarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .build()
    )
    private var lastQrScanTimestamp = 0L
    private val qrEdgeTriggerGate = QrEdgeTriggerGate(QR_EMIT_COOLDOWN_MS)
    @Volatile
    private var qrScanInFlight = false

    override fun checkAvailability(context: Context): ArAvailability {
        val availability = ArCoreApk.getInstance().checkAvailability(context)
        return when {
            availability.isTransient -> ArAvailability.Checking
            availability.isSupported -> ArAvailability.Supported
            else -> ArAvailability.Unsupported
        }
    }

    override fun resolveInstallState(activity: Activity, userRequestedInstall: Boolean): InstallState =
        try {
            when (ArCoreApk.getInstance().requestInstall(activity, userRequestedInstall)) {
                ArCoreApk.InstallStatus.INSTALLED -> InstallState.UpToDate
                ArCoreApk.InstallStatus.INSTALL_REQUESTED -> InstallState.InstallRequired
            }
        } catch (_: UnavailableUserDeclinedInstallationException) {
            InstallState.UserDeclined
        } catch (_: UnavailableArcoreNotInstalledException) {
            InstallState.InstallRequired
        } catch (_: UnavailableApkTooOldException) {
            InstallState.UpdateRequired
        } catch (_: UnavailableSdkTooOldException) {
            InstallState.UpdateRequired
        } catch (_: UnavailableDeviceNotCompatibleException) {
            InstallState.UpdateRequired
        }

    override fun configure(configuration: ArSessionConfiguration) {
        this.configuration = configuration
        emittedImageNames.clear()
        qrEdgeTriggerGate.reset()
        activeAnchors.clear()
        session?.let(::configureSession)
    }

    override fun attach(activity: Activity, container: ViewGroup) {
        if (checkAvailability(activity) == ArAvailability.Unsupported) {
            _trackingState.value = TrackingState.NotStarted
            _events.tryEmit(ArEvent.SessionMessage("AR is unsupported on this device."))
            return
        }

        val view = sceneView ?: ArCoreSceneView(activity, this).also { sceneView = it }
        if (view.parent !== container) {
            (view.parent as? ViewGroup)?.removeView(view)
            container.removeAllViews()
            container.addView(
                view,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
            )
        }

        try {
            val activeSession = session ?: Session(activity).also {
                session = it
                configureSession(it)
            }
            activeSession.resume()
            view.setSession(activeSession)
            view.onResume()
            _trackingState.value = TrackingState.Tracking
        } catch (_: CameraNotAvailableException) {
            _trackingState.value = TrackingState.Lost
            _events.tryEmit(ArEvent.SessionMessage("Camera is unavailable. Close other camera apps and try again."))
        } catch (_: UnavailableDeviceNotCompatibleException) {
            _trackingState.value = TrackingState.NotStarted
            _events.tryEmit(ArEvent.SessionMessage("This device is not compatible with ARCore."))
        } catch (_: UnavailableArcoreNotInstalledException) {
            _events.tryEmit(ArEvent.SessionMessage("ARCore is not installed."))
        } catch (_: UnavailableApkTooOldException) {
            _events.tryEmit(ArEvent.SessionMessage("ARCore needs to be updated."))
        } catch (_: UnavailableSdkTooOldException) {
            _events.tryEmit(ArEvent.SessionMessage("This app needs a newer ARCore SDK."))
        }
    }

    override fun enableAugmentedImages(enabled: Boolean) {
        configure(configuration.copy(augmentedImagesEnabled = enabled))
    }

    override fun checkVpsAvailability(latitude: Double, longitude: Double) {
        val activeSession = session
        if (activeSession == null) {
            _geospatialStatus.value = _geospatialStatus.value.copy(
                vpsAvailability = VpsAvailabilityState.Unknown,
                userMessage = "Start AR before checking VPS availability."
            )
            return
        }
        _geospatialStatus.value = _geospatialStatus.value.copy(vpsAvailability = VpsAvailabilityState.Checking)
        activeSession.checkVpsAvailabilityAsync(
            latitude,
            longitude,
            Consumer { availability ->
                _geospatialStatus.value = _geospatialStatus.value.copy(
                    vpsAvailability = availability.toModelState(),
                    userMessage = when (availability) {
                        VpsAvailability.AVAILABLE -> "VPS is available for this authored site."
                        VpsAvailability.UNAVAILABLE -> "VPS is unavailable here. Terrain/rooftop or local placement fallback may be used."
                        VpsAvailability.ERROR_NETWORK_CONNECTION -> "VPS check failed because the network is unavailable."
                        VpsAvailability.ERROR_NOT_AUTHORIZED -> "VPS check is not authorised for this API key or project."
                        else -> _geospatialStatus.value.userMessage
                    }
                )
            }
        )
    }

    override fun requestPlanePlacement(target: HeritageTarget) {
        targetForNextTap = target
        configure(
            configuration.copy(
                augmentedImagesEnabled = false,
                planePlacementTargetId = target.id,
                instantPlacementEnabledTemporarily = false
            )
        )
        _events.tryEmit(ArEvent.SessionMessage("Scan the area near ${target.displayName}. Tap a detected surface to pin the story."))
    }

    override fun requestGeospatialPlacement(request: GeospatialAnchorRequest) {
        pendingGeospatialAnchor = request
        targetForNextTap = null
        configure(
            configuration.copy(
                augmentedImagesEnabled = false,
                geospatialEnabled = true,
                streetscapeGeometryEnabled = false,
                planePlacementTargetId = null
            )
        )
        val site = request.rule.geospatialSiteRule
        if (site != null) checkVpsAvailability(site.latitude, site.longitude)
        _geospatialStatus.value = _geospatialStatus.value.copy(
            selectedAnchorStrategy = request.preferredStrategy,
            userMessage = "Acquiring geospatial pose for ${request.target.displayName}."
        )
    }

    override fun loadModel(source: ArModelSource, scale: Float): ArModelLoadState {
        val start = System.currentTimeMillis()
        currentModelLoadState = ArModelLoadState.Loading
        val approximateSizeBytes = when (source) {
            is ArModelSource.LocalAsset -> runCatching {
                appContext.assets.open(source.assetPath).use { it.available() }
            }.getOrNull()
            is ArModelSource.RemoteUrl -> null
        }
        if (scale <= 0f) {
            currentModelLoadState = ArModelLoadState.Failed("Invalid model scale.")
            return currentModelLoadState
        }
        val renderableModel = when (source) {
            is ArModelSource.LocalAsset -> loadLocalRenderableModel(source)
            is ArModelSource.RemoteUrl -> Result.failure(
                IllegalArgumentException("In-app AR currently supports bundled OBJ assets. Use Open in AR for remote GLB models.")
            )
        }.getOrElse { error ->
            currentModelLoadState = ArModelLoadState.Failed(error.message ?: "Model source is not loadable for in-app AR.")
            return currentModelLoadState
        }
        currentRenderableModel = renderableModel
        currentModelScale = scale.coerceIn(0.2f, 3.0f)
        val hashSeed = source.toString().hashCode()
        currentModelColor = floatArrayOf(
            0.2f + (kotlin.math.abs(hashSeed % 37) / 100f),
            0.35f + (kotlin.math.abs(hashSeed % 23) / 100f),
            0.25f + (kotlin.math.abs(hashSeed % 31) / 100f),
            1.0f
        )
        currentModelLoadState = ArModelLoadState.Ready(source = source, scale = currentModelScale)
        modelLoadCompletedAtMs = System.currentTimeMillis()
        logDev(
            "Model loaded sourceType=${source::class.simpleName}, " +
                "elapsedMs=${modelLoadCompletedAtMs - start}, scale=$currentModelScale, " +
                "approximateSizeBytes=${approximateSizeBytes ?: -1}"
        )
        _events.tryEmit(ArEvent.SessionMessage("Selected AR model loaded."))
        return currentModelLoadState
    }

    private fun loadLocalRenderableModel(source: ArModelSource.LocalAsset): Result<RenderableModel> = runCatching {
        val extension = source.assetPath.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        require(extension == "obj") {
            "In-app AR currently supports bundled OBJ assets. Use Open in AR for GLB models."
        }
        val approximateSize = appContext.assets.open(source.assetPath).use { it.available() }
        require(approximateSize <= MAX_OBJ_MODEL_BYTES) {
            "Model is too large for in-app AR runtime budget."
        }
        val text = appContext.assets.open(source.assetPath).bufferedReader().use { it.readText() }
        ObjModelParser.parse(text)
    }

    override fun resetPlacement() {
        synchronized(activeAnchors) {
            activeAnchors.values.forEach { anchor -> runCatching { anchor.detach() } }
            activeAnchors.clear()
        }
        targetForNextTap?.let {
            _events.tryEmit(ArEvent.SessionMessage("Placement reset. Tap a surface to place again."))
        }
    }

    override fun placeLoadedModelInFront(targetId: String): PlacementResult {
        val activeSession = session
        val cameraPose = lastCameraPose
        val modelReady = currentModelLoadState is ArModelLoadState.Ready
        if (activeSession == null || cameraPose == null || !modelReady) {
            return placementFail(
                reason = if (!modelReady) "model_not_loaded" else "fallback_pose_unavailable",
                message = if (!modelReady) "Model is still loading. Try again in a moment." else "We couldn’t estimate a safe placement position."
            )
        }
        if (_trackingState.value != TrackingState.Tracking) {
            return placementFail("tracking_limited", "Tracking is limited. Move slowly and improve lighting.")
        }
        return runCatching {
            val forwardPose = cameraPose.compose(Pose.makeTranslation(0f, -0.15f, -1.2f))
            val anchor = activeSession.createAnchor(forwardPose)
            onPlaneAnchorPlaced(targetId, anchor)
            _events.tryEmit(ArEvent.SessionMessage("Placed in front of you. Move around to inspect it."))
            PlacementResult(success = true)
        }.getOrElse {
            placementFail("renderer_error", "In-app AR preview could not render this model.")
        }
    }

    override fun placeLoadedModelOnSurface(targetId: String): PlacementResult {
        val activeSession = session
        val modelReady = currentModelLoadState is ArModelLoadState.Ready
        if (activeSession == null || !modelReady) {
            return placementFail(
                reason = if (!modelReady) "model_not_loaded" else "session_not_ready",
                message = if (!modelReady) "Model is still loading. Try again in a moment." else "AR session is still starting."
            )
        }
        if (_trackingState.value != TrackingState.Tracking) {
            return placementFail("tracking_limited", "Tracking is limited. Move slowly and improve lighting.")
        }
        val horizontalPlane = runCatching {
            activeSession.getAllTrackables(Plane::class.java).firstOrNull { plane ->
                plane.trackingState == ArCoreTrackingState.TRACKING &&
                    (plane.type == Plane.Type.HORIZONTAL_UPWARD_FACING || plane.type == Plane.Type.HORIZONTAL_DOWNWARD_FACING)
            }
        }.getOrNull()
        if (horizontalPlane == null) {
            return placementFail("no_plane", "No surface found yet. Point at a textured floor or table.")
        }
        return runCatching {
            val anchor = horizontalPlane.createAnchor(horizontalPlane.centerPose)
            onPlaneAnchorPlaced(targetId, anchor)
            _events.tryEmit(ArEvent.SessionMessage("Placed on surface."))
            PlacementResult(success = true)
        }.getOrElse {
            placementFail("renderer_error", "In-app AR preview could not render this model.")
        }
    }

    override fun release() {
        sceneView?.onPause()
        sceneView?.setSession(null)
        sceneView = null
        session?.pause()
        session?.close()
        session = null
        targetForNextTap = null
        pendingGeospatialAnchor = null
        activeAnchors.clear()
        qrEdgeTriggerGate.reset()
        qrScanInFlight = false
        _trackingState.value = TrackingState.Paused
    }

    private fun configureSession(session: Session) {
        val config = Config(session).apply {
            updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
            planeFindingMode = Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL
            focusMode = Config.FocusMode.AUTO
            instantPlacementMode = if (configuration.instantPlacementEnabledTemporarily) {
                Config.InstantPlacementMode.LOCAL_Y_UP
            } else {
                Config.InstantPlacementMode.DISABLED
            }

            val depthSupported = session.isDepthModeSupported(Config.DepthMode.AUTOMATIC)
            val geospatialSupported = session.isGeospatialModeSupported(Config.GeospatialMode.ENABLED)
            depthMode = if (configuration.depthEnabledWhenSupported && depthSupported) {
                Config.DepthMode.AUTOMATIC
            } else {
                Config.DepthMode.DISABLED
            }
            geospatialMode = if (configuration.geospatialEnabled && geospatialSupported) {
                Config.GeospatialMode.ENABLED
            } else {
                Config.GeospatialMode.DISABLED
            }
            streetscapeGeometryMode = if (configuration.streetscapeGeometryEnabled && geospatialSupported) {
                Config.StreetscapeGeometryMode.ENABLED
            } else {
                Config.StreetscapeGeometryMode.DISABLED
            }
            _geospatialStatus.value = _geospatialStatus.value.copy(
                supportState = if (geospatialSupported) GeospatialSupportState.Supported else GeospatialSupportState.Unsupported
            )
            _events.tryEmit(ArEvent.CapabilitiesUpdated(depthSupported = depthSupported))

            if (configuration.augmentedImagesEnabled) {
                loadAugmentedImageDatabase(session, configuration.imageBindings.firstOrNull()?.imageDatabaseKey)?.let {
                    augmentedImageDatabase = it
                }
            }
        }
        session.configure(config)
    }

    private fun loadAugmentedImageDatabase(
        session: Session,
        imageDatabaseKey: String?
    ): AugmentedImageDatabase? {
        if (imageDatabaseKey.isNullOrBlank()) return null
        val path = "ar/$imageDatabaseKey.imgdb"
        return try {
            appContext.assets.open(path).use { AugmentedImageDatabase.deserialize(session, it) }
        } catch (_: IOException) {
            _events.tryEmit(
                ArEvent.SessionMessage(
                    "Augmented Image database '$path' is not bundled yet. Use the manual fallback or add the arcoreimg output."
                )
            )
            null
        }
    }

    private fun onTap(x: Float, y: Float) {
        val target = targetForNextTap ?: return
        sceneView?.queueTap(x, y, target.id)
    }

    private fun onFrame(frame: Frame) {
        frameStatsCount += 1
        lastCameraPose = frame.camera.displayOrientedPose
        val cameraTracking = frame.camera.trackingState
        val previousTracking = _trackingState.value
        val currentTracking = when (cameraTracking) {
            ArCoreTrackingState.TRACKING -> TrackingState.Tracking
            ArCoreTrackingState.PAUSED -> TrackingState.Limited
            ArCoreTrackingState.STOPPED -> TrackingState.Lost
        }
        _trackingState.value = currentTracking
        trackingUpdateCount += 1
        val planes = frame.getUpdatedTrackables(Plane::class.java)
        val horizontalPlaneCount = planes.count {
            it.trackingState == ArCoreTrackingState.TRACKING &&
                (it.type == Plane.Type.HORIZONTAL_UPWARD_FACING || it.type == Plane.Type.HORIZONTAL_DOWNWARD_FACING)
        }
        planeUpdateCount += 1
        val trackingFailureReason = if (cameraTracking == ArCoreTrackingState.PAUSED) {
            frame.camera.trackingFailureReason.toUserReason()
        } else {
            null
        }
        val diagnostics = ArTrackingDiagnostics(
            trackingState = currentTracking,
            trackingFailureReason = trackingFailureReason,
            detectedPlaneCount = horizontalPlaneCount,
            hasHorizontalPlane = horizontalPlaneCount > 0,
            hitTestAvailable = currentTracking == TrackingState.Tracking && horizontalPlaneCount > 0,
            planeDetectionEnabled = true,
            modelReady = currentModelLoadState is ArModelLoadState.Ready,
            canPlaceInFrontOfCamera = lastCameraPose != null && session != null && currentTracking == TrackingState.Tracking
        )
        val now = System.currentTimeMillis()
        val shouldEmitDiagnostics =
            now - lastDiagnosticsEmitAtMs >= 200L || diagnostics != lastEmittedDiagnostics
        if (shouldEmitDiagnostics) {
            _trackingDiagnostics.value = diagnostics
            lastDiagnosticsEmitAtMs = now
            lastEmittedDiagnostics = diagnostics
        }
        maybeLogFrameStats(now, diagnostics)

        if (currentTracking == TrackingState.Tracking && previousTracking != TrackingState.Tracking) {
            _events.tryEmit(ArEvent.SessionMessage("Tracking established. You can now scan paintings or place markers."))
        }

        if (configuration.augmentedImagesEnabled) {
            emitAugmentedImageMatches(frame)
        }
        
        if (configuration.qrScanningEnabled) {
            val now = System.currentTimeMillis()
            if (now - lastQrScanTimestamp > 500L) {
                lastQrScanTimestamp = now
                scanForQrCodes(frame)
            }
        }

        if (configuration.geospatialEnabled) {
            updateGeospatialStatus()
            maybeCreatePendingGeospatialAnchor()
        }
    }

    private fun updateGeospatialStatus() {
        val earth = session?.earth
        if (earth == null) {
            _geospatialStatus.value = _geospatialStatus.value.copy(
                accuracyState = GeospatialAccuracyState.Unusable,
                earthTrackingState = TrackingState.NotStarted,
                userMessage = "Geospatial Earth tracking is unavailable."
            )
            return
        }
        val earthTracking = earth.trackingState.toModelTrackingState()
        val pose = if (earth.trackingState == ArCoreTrackingState.TRACKING) earth.cameraGeospatialPose else null
        val horizontal = pose?.horizontalAccuracy
        val vertical = pose?.verticalAccuracy
        val heading = pose?.orientationYawAccuracy
        val accuracy = when {
            earth.earthState != Earth.EarthState.ENABLED -> GeospatialAccuracyState.Unusable
            pose == null -> GeospatialAccuracyState.Acquiring
            horizontal != null && heading != null && horizontal <= 8.0 && heading <= 25.0 -> GeospatialAccuracyState.Usable
            horizontal != null && horizontal <= 20.0 -> GeospatialAccuracyState.Weak
            else -> GeospatialAccuracyState.Acquiring
        }
        _geospatialStatus.value = _geospatialStatus.value.copy(
            accuracyState = accuracy,
            earthTrackingState = earthTracking,
            horizontalAccuracyMeters = horizontal,
            verticalAccuracyMeters = vertical,
            headingAccuracyDegrees = heading,
            userMessage = if (accuracy == GeospatialAccuracyState.Weak) {
                "Geospatial accuracy is weak. Move slowly and keep the target area in view."
            } else {
                _geospatialStatus.value.userMessage
            }
        )
    }

    private fun maybeCreatePendingGeospatialAnchor() {
        val request = pendingGeospatialAnchor ?: return
        val site = request.rule.geospatialSiteRule ?: return
        val earth = session?.earth ?: return
        if (earth.trackingState != ArCoreTrackingState.TRACKING) return
        if (site.requiresVps) {
            when (_geospatialStatus.value.vpsAvailability) {
                VpsAvailabilityState.Available -> Unit
                VpsAvailabilityState.Unknown,
                VpsAvailabilityState.Checking -> return
                VpsAvailabilityState.Unavailable -> {
                    fallbackToLocalPlacement(request.target, "VPS is unavailable for this site. Use local placement instead.")
                    return
                }
                VpsAvailabilityState.NetworkError -> {
                    fallbackToLocalPlacement(request.target, "Network is unavailable for VPS. Use local placement instead.")
                    return
                }
                VpsAvailabilityState.NotAuthorised,
                VpsAvailabilityState.ResourceExhausted,
                VpsAvailabilityState.Error -> {
                    fallbackToLocalPlacement(request.target, "VPS cannot be used right now. Use local placement instead.")
                    return
                }
            }
        }
        if (_geospatialStatus.value.accuracyState == GeospatialAccuracyState.Unusable) {
            fallbackToLocalPlacement(request.target, "Geospatial is unavailable. Use local placement instead.")
            return
        }
        if (_geospatialStatus.value.accuracyState != GeospatialAccuracyState.Usable) return

        pendingGeospatialAnchor = null
        val strategy = request.preferredStrategy
        when (strategy) {
            AnchorStrategy.Terrain -> earth.resolveAnchorOnTerrainAsync(
                site.latitude,
                site.longitude,
                0.0,
                0f,
                0f,
                0f,
                1f,
                BiConsumer { anchor, state ->
                    if (state == Anchor.TerrainAnchorState.SUCCESS && anchor != null) {
                        emitGeospatialAnchor(request.target.id, anchor, strategy)
                    } else if (state?.isError == true) {
                        fallbackToLocalPlacement(request.target, "Terrain anchor failed. Use local placement instead.")
                    }
                }
            )
            AnchorStrategy.Rooftop -> earth.resolveAnchorOnRooftopAsync(
                site.latitude,
                site.longitude,
                0.0,
                0f,
                0f,
                0f,
                1f,
                BiConsumer { anchor, state ->
                    if (state == Anchor.RooftopAnchorState.SUCCESS && anchor != null) {
                        emitGeospatialAnchor(request.target.id, anchor, strategy)
                    } else if (state?.isError == true) {
                        fallbackToLocalPlacement(request.target, "Rooftop anchor failed. Use local placement instead.")
                    }
                }
            )
            AnchorStrategy.Wgs84 -> {
                val altitude = earth.cameraGeospatialPose.altitude
                val anchor = earth.createAnchor(site.latitude, site.longitude, altitude, 0f, 0f, 0f, 1f)
                emitGeospatialAnchor(request.target.id, anchor, strategy)
            }
            AnchorStrategy.LocalPlaneFallback -> fallbackToLocalPlacement(
                request.target,
                "Use local placement to pin this authored site."
            )
        }
    }

    private fun fallbackToLocalPlacement(target: HeritageTarget, message: String) {
        pendingGeospatialAnchor = null
        _geospatialStatus.value = _geospatialStatus.value.copy(
            selectedAnchorStrategy = AnchorStrategy.LocalPlaneFallback,
            userMessage = message
        )
        requestPlanePlacement(target)
    }

    private fun emitGeospatialAnchor(targetId: String, anchor: Anchor, strategy: AnchorStrategy) {
        activeAnchors[targetId] = anchor
        _geospatialStatus.value = _geospatialStatus.value.copy(
            selectedAnchorStrategy = strategy,
            userMessage = "Geospatial anchor placed."
        )
        _events.tryEmit(
            ArEvent.GeospatialAnchorPlaced(
                targetId = targetId,
                anchorId = UUID.randomUUID().toString(),
                strategy = strategy
            )
        )
        _events.tryEmit(
            ArEvent.RecognitionSignalEmitted(
                RecognitionSignal.GeospatialTargetResolved(targetId, strategy)
            )
        )
    }

    private fun emitAugmentedImageMatches(frame: Frame) {
        for (image in frame.getUpdatedTrackables(AugmentedImage::class.java)) {
            if (image.trackingState != ArCoreTrackingState.TRACKING) continue
            if (image.trackingMethod == AugmentedImage.TrackingMethod.LAST_KNOWN_POSE) continue
            if (!emittedImageNames.add(image.name)) continue
            val binding = configuration.imageBindings.firstOrNull { it.referenceImageName == image.name } ?: continue
            activeAnchors[binding.targetId] = image.createAnchor(image.centerPose)
            _events.tryEmit(
                ArEvent.RecognitionSignalEmitted(
                    RecognitionSignal.AugmentedImageMatched(
                        referenceImageName = binding.referenceImageName,
                        imageDatabaseKey = binding.imageDatabaseKey,
                        qualityScore = 100f
                    )
                )
            )
        }
    }

    private fun scanForQrCodes(frame: Frame) {
        if (qrScanInFlight) return
        var image: android.media.Image? = null
        try {
            image = frame.acquireCameraImage()
            val inputImage = InputImage.fromMediaImage(image, sceneView?.displayRotation() ?: 0)
            qrScanInFlight = true
            barcodeScanner.process(inputImage)
                .addOnSuccessListener { barcodes ->
                    val now = System.currentTimeMillis()
                    val detectedValues = barcodes.mapNotNull { it.rawValue }.toSet()
                    val valuesToEmit = qrEdgeTriggerGate.updateAndGetNewEdges(
                        detectedValues = detectedValues,
                        nowMs = now
                    )
                    for (value in valuesToEmit) {
                        _events.tryEmit(
                            ArEvent.RecognitionSignalEmitted(
                                RecognitionSignal.QrCodeMatched(value)
                            )
                        )
                    }
                }
                .addOnCompleteListener {
                    qrScanInFlight = false
                    image?.close()
                    image = null
                }
        } catch (_: NotYetAvailableException) {
            // Frame not ready
        } catch (_: IllegalStateException) {
            qrScanInFlight = false
            image?.close()
        } catch (_: Exception) {
            qrScanInFlight = false
            image?.close()
            // Log error or ignore
        }
    }

    private fun onPlaneAnchorPlaced(targetId: String, anchor: Anchor) {
        activeAnchors[targetId] = anchor
        targetForNextTap = null
        _events.tryEmit(ArEvent.PlaneAnchorPlaced(targetId = targetId, anchorId = UUID.randomUUID().toString()))
        _events.tryEmit(ArEvent.RecognitionSignalEmitted(RecognitionSignal.PlanePlacementRequested(targetId)))
    }

    private fun placementFail(reason: String, message: String): PlacementResult {
        _events.tryEmit(ArEvent.SessionMessage(message))
        logDev("placement_failed reason=$reason message=$message")
        return PlacementResult(success = false, reason = reason, message = message)
    }

    private fun maybeLogFrameStats(now: Long, diagnostics: ArTrackingDiagnostics) {
        if (android.os.Build.TYPE == "user") return
        val elapsed = now - frameStatsWindowStartMs
        if (elapsed < 2_000L) return
        val fps = (frameStatsCount * 1000f) / elapsed.toFloat()
        logDev(
            "perf windowMs=$elapsed fps=${"%.1f".format(fps)} " +
                "trackingUpdates=$trackingUpdateCount planeUpdates=$planeUpdateCount " +
                "trackingState=${diagnostics.trackingState} planeCount=${diagnostics.detectedPlaneCount} " +
                "modelReady=${diagnostics.modelReady} canPlaceInFront=${diagnostics.canPlaceInFrontOfCamera} " +
                "modelLoadedSinceMs=${if (modelLoadCompletedAtMs > 0) now - modelLoadCompletedAtMs else -1}"
        )
        frameStatsWindowStartMs = now
        frameStatsCount = 0
        trackingUpdateCount = 0
        planeUpdateCount = 0
    }

    private fun logDev(message: String) {
        if (android.os.Build.TYPE != "user") {
            Log.d("ArCoreEngine", message)
        }
    }

    private class ArCoreSceneView(
        context: Context,
        private val engine: ArCoreEngine
    ) : FrameLayout(context) {
        private val renderer = ArRenderer(this, engine)
        private val glSurfaceView = GLSurfaceView(context)

        init {
            glSurfaceView.setEGLContextClientVersion(2)
            glSurfaceView.preserveEGLContextOnPause = true
            glSurfaceView.setRenderer(renderer)
            glSurfaceView.renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            addView(
                glSurfaceView,
                LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
            )
            setOnTouchListener { _, event ->
                if (event.action == MotionEvent.ACTION_UP) {
                    engine.onTap(event.x, event.y)
                    performClick()
                }
                true
            }
        }

        override fun performClick(): Boolean {
            super.performClick()
            return true
        }

        fun setSession(session: Session?) {
            renderer.session = session
        }

        fun queueTap(x: Float, y: Float, targetId: String) {
            renderer.queueTap(x, y, targetId)
        }

        fun onResume() {
            glSurfaceView.onResume()
        }

        fun onPause() {
            glSurfaceView.onPause()
        }

        fun displayRotation(): Int =
            display?.rotation ?: Surface.ROTATION_0
    }

    private class ArRenderer(
        private val view: ArCoreSceneView,
        private val engine: ArCoreEngine
    ) : GLSurfaceView.Renderer {
        @Volatile var session: Session? = null
        private val backgroundRenderer = CameraBackgroundRenderer()
        private val virtualObjectRenderer = VirtualObjectRenderer()
        private val pendingTaps = ArrayDeque<PendingTap>()
        private var viewportWidth = 1
        private var viewportHeight = 1

        fun queueTap(x: Float, y: Float, targetId: String) {
            synchronized(pendingTaps) {
                pendingTaps.add(PendingTap(x, y, targetId))
            }
        }

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0f, 0f, 0f, 1f)
            backgroundRenderer.createOnGlThread()
            virtualObjectRenderer.createOnGlThread()
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            viewportWidth = width.coerceAtLeast(1)
            viewportHeight = height.coerceAtLeast(1)
            GLES20.glViewport(0, 0, viewportWidth, viewportHeight)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            val activeSession = session ?: return
            try {
                activeSession.setCameraTextureName(backgroundRenderer.cameraTextureId)
                activeSession.setDisplayGeometry(view.displayRotation(), viewportWidth, viewportHeight)
                val frame = activeSession.update()
                backgroundRenderer.draw(frame)
                engine.onFrame(frame)
                
                val camera = frame.camera
                val projectionMatrix = FloatArray(16)
                camera.getProjectionMatrix(projectionMatrix, 0, 0.1f, 100.0f)
                val viewMatrix = FloatArray(16)
                camera.getViewMatrix(viewMatrix, 0)
                
                synchronized(engine.activeAnchors) {
                    engine.activeAnchors.values.forEach { anchor ->
                        if (anchor.trackingState == ArCoreTrackingState.TRACKING) {
                            val modelMatrix = FloatArray(16)
                            anchor.pose.toMatrix(modelMatrix, 0)
                            virtualObjectRenderer.draw(
                                viewMatrix = viewMatrix,
                                projectionMatrix = projectionMatrix,
                                modelMatrix = modelMatrix,
                                model = engine.currentRenderableModel,
                                color = engine.currentModelColor,
                                scale = engine.currentModelScale
                            )
                        }
                    }
                }

                consumeTaps(frame)
            } catch (_: CameraNotAvailableException) {
                engine._trackingState.value = TrackingState.Lost
                engine._events.tryEmit(ArEvent.SessionMessage("Camera became unavailable during AR rendering."))
            } catch (error: RuntimeException) {
                engine._trackingState.value = TrackingState.Lost
                engine._events.tryEmit(ArEvent.SessionMessage(error.message ?: "AR frame update failed."))
            }
        }

        private fun consumeTaps(frame: Frame) {
            val tap = synchronized(pendingTaps) {
                if (pendingTaps.isEmpty()) null else pendingTaps.removeFirst()
            } ?: return
            val hit = frame.hitTest(tap.x, tap.y).firstOrNull(::isUsableHit) ?: run {
                engine._events.tryEmit(ArEvent.SessionMessage("No stable surface found. Move slowly and try another nearby surface."))
                return
            }
            engine.onPlaneAnchorPlaced(tap.targetId, hit.createAnchor())
        }

        private fun isUsableHit(hitResult: HitResult): Boolean {
            val trackable = hitResult.trackable
            return when (trackable) {
                is Plane -> trackable.isPoseInPolygon(hitResult.hitPose)
                is DepthPoint -> true
                else -> false
            }
        }

        private data class PendingTap(val x: Float, val y: Float, val targetId: String)
    }

    private class CameraBackgroundRenderer {
        private val quadCoords = floatBufferOf(
            -1f, -1f,
            1f, -1f,
            -1f, 1f,
            1f, 1f
        )
        private val quadTexCoords = floatBufferOf(
            0f, 1f,
            1f, 1f,
            0f, 0f,
            1f, 0f
        )
        private val transformedTexCoords = floatBufferOf(
            0f, 0f,
            0f, 0f,
            0f, 0f,
            0f, 0f
        )

        var cameraTextureId: Int = -1
            private set

        private var program = 0
        private var positionAttribute = 0
        private var texCoordAttribute = 0
        private var textureUniform = 0

        fun createOnGlThread() {
            val textures = IntArray(1)
            GLES20.glGenTextures(1, textures, 0)
            cameraTextureId = textures[0]
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
            GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)

            program = createProgram(VERTEX_SHADER, FRAGMENT_SHADER)
            positionAttribute = GLES20.glGetAttribLocation(program, "a_Position")
            texCoordAttribute = GLES20.glGetAttribLocation(program, "a_TexCoord")
            textureUniform = GLES20.glGetUniformLocation(program, "u_Texture")
        }

        fun draw(frame: Frame) {
            if (cameraTextureId == -1 || program == 0) return
            quadCoords.position(0)
            transformedTexCoords.position(0)
            frame.transformCoordinates2d(
                Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,
                quadCoords,
                Coordinates2d.TEXTURE_NORMALIZED,
                transformedTexCoords
            )

            GLES20.glDisable(GLES20.GL_DEPTH_TEST)
            GLES20.glDepthMask(false)
            GLES20.glUseProgram(program)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId)
            GLES20.glUniform1i(textureUniform, 0)

            quadCoords.position(0)
            GLES20.glVertexAttribPointer(positionAttribute, 2, GLES20.GL_FLOAT, false, 0, quadCoords)
            GLES20.glEnableVertexAttribArray(positionAttribute)

            transformedTexCoords.position(0)
            GLES20.glVertexAttribPointer(texCoordAttribute, 2, GLES20.GL_FLOAT, false, 0, transformedTexCoords)
            GLES20.glEnableVertexAttribArray(texCoordAttribute)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)

            GLES20.glDisableVertexAttribArray(positionAttribute)
            GLES20.glDisableVertexAttribArray(texCoordAttribute)
            GLES20.glDepthMask(true)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        }

        private fun createProgram(vertexSource: String, fragmentSource: String): Int {
            val vertexShader = loadShader(GLES20.GL_VERTEX_SHADER, vertexSource)
            val fragmentShader = loadShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
            return GLES20.glCreateProgram().also { program ->
                GLES20.glAttachShader(program, vertexShader)
                GLES20.glAttachShader(program, fragmentShader)
                GLES20.glLinkProgram(program)
            }
        }

        private fun loadShader(type: Int, source: String): Int =
            GLES20.glCreateShader(type).also { shader ->
                GLES20.glShaderSource(shader, source)
                GLES20.glCompileShader(shader)
            }

        private companion object {
            private const val VERTEX_SHADER = """
                attribute vec4 a_Position;
                attribute vec2 a_TexCoord;
                varying vec2 v_TexCoord;
                void main() {
                    gl_Position = a_Position;
                    v_TexCoord = a_TexCoord;
                }
            """

            private const val FRAGMENT_SHADER = """
                #extension GL_OES_EGL_image_external : require
                precision mediump float;
                varying vec2 v_TexCoord;
                uniform samplerExternalOES u_Texture;
                void main() {
                    gl_FragColor = texture2D(u_Texture, v_TexCoord);
                }
            """
        }
    }
}

private fun TrackingFailureReason.toUserReason(): String =
    when (this) {
        TrackingFailureReason.BAD_STATE -> "Session is recovering."
        TrackingFailureReason.INSUFFICIENT_LIGHT -> "Try moving to a brighter area."
        TrackingFailureReason.EXCESSIVE_MOTION -> "Move your phone more slowly."
        TrackingFailureReason.INSUFFICIENT_FEATURES -> "Point your camera at a textured surface."
        TrackingFailureReason.CAMERA_UNAVAILABLE -> "Camera is unavailable. Try restarting AR."
        TrackingFailureReason.NONE -> ""
    }

private fun VpsAvailability.toModelState(): VpsAvailabilityState =
    when (this) {
        VpsAvailability.UNKNOWN -> VpsAvailabilityState.Unknown
        VpsAvailability.AVAILABLE -> VpsAvailabilityState.Available
        VpsAvailability.UNAVAILABLE -> VpsAvailabilityState.Unavailable
        VpsAvailability.ERROR_NETWORK_CONNECTION -> VpsAvailabilityState.NetworkError
        VpsAvailability.ERROR_NOT_AUTHORIZED -> VpsAvailabilityState.NotAuthorised
        VpsAvailability.ERROR_RESOURCE_EXHAUSTED -> VpsAvailabilityState.ResourceExhausted
        VpsAvailability.ERROR_INTERNAL -> VpsAvailabilityState.Error
    }

private fun ArCoreTrackingState.toModelTrackingState(): TrackingState =
    when (this) {
        ArCoreTrackingState.TRACKING -> TrackingState.Tracking
        ArCoreTrackingState.PAUSED -> TrackingState.Limited
        ArCoreTrackingState.STOPPED -> TrackingState.Lost
    }

private fun floatBufferOf(vararg values: Float): FloatBuffer =
    ByteBuffer.allocateDirect(values.size * Float.SIZE_BYTES)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply {
            put(values)
            position(0)
        }

internal class QrEdgeTriggerGate(
    private val emitCooldownMs: Long
) {
    private var previouslyVisibleValues: Set<String> = emptySet()
    private val lastEmitTimestamps = mutableMapOf<String, Long>()

    fun reset() {
        previouslyVisibleValues = emptySet()
        lastEmitTimestamps.clear()
    }

    fun updateAndGetNewEdges(
        detectedValues: Set<String>,
        nowMs: Long
    ): Set<String> {
        val enteringValues = detectedValues - previouslyVisibleValues
        val emitValues = linkedSetOf<String>()
        for (value in enteringValues) {
            val lastEmit = lastEmitTimestamps[value]
            if (lastEmit == null || nowMs - lastEmit >= emitCooldownMs) {
                lastEmitTimestamps[value] = nowMs
                emitValues += value
            }
        }
        previouslyVisibleValues = detectedValues
        return emitValues
    }
}

private const val QR_EMIT_COOLDOWN_MS = 3_000L
private const val MAX_OBJ_MODEL_BYTES = 4 * 1024 * 1024
