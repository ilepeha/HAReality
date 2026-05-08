package com.heritage.feature.arviewer

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ElevatedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heritage.feature.arviewer.R
import com.heritage.core.model.ArAvailability
import com.heritage.core.model.FallbackMode
import com.heritage.core.model.GeospatialStatus
import com.heritage.core.model.GeospatialSupportState
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.InstallState
import com.heritage.core.model.PermissionState
import com.heritage.core.model.RecognitionState
import com.heritage.feature.arviewer.ui.StoryOverlay
import com.heritage.feature.arviewer.vm.ArViewerEffect
import com.heritage.feature.arviewer.vm.ArViewerViewModel

@Composable
fun ArViewerScreen(
    onOpenDetail: (targetId: String) -> Unit,
    initialTargetId: String? = null,
    viewModel: ArViewerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context.findActivity()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onCameraPermissionChanged(granted)
        if (granted && activity != null) {
            viewModel.evaluateArAvailability(context)
            viewModel.resolveArInstall(activity, userRequestedInstall = false)
        }
    }

    val fineLocationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onFineLocationPermissionChanged(granted)
        if (granted) viewModel.startGeospatialSite()
    }

    LaunchedEffect(Unit) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        val fineLocationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        viewModel.onCameraPermissionChanged(granted)
        if (fineLocationGranted) viewModel.onFineLocationPermissionChanged(true)
        viewModel.evaluateArAvailability(context)
        if (granted && activity != null) {
            viewModel.resolveArInstall(activity, userRequestedInstall = false)
        } else if (!granted) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(initialTargetId) {
        initialTargetId?.takeIf { it.isNotBlank() }?.let(viewModel::openAuthoredTarget)
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is ArViewerEffect.OpenDetail ->
                    onOpenDetail(effect.targetId)
                is ArViewerEffect.OpenMap -> context.openMap(effect.latitude, effect.longitude, effect.label)
                is ArViewerEffect.OpenExternalReference -> context.openReference(effect.url)
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        val canAttachAr = uiState.cameraPermissionGranted &&
            uiState.installState == InstallState.UpToDate &&
            uiState.arAvailability != ArAvailability.Unsupported

        if (canAttachAr && activity != null) {
            AndroidView(
                factory = {
                    FrameLayout(it).also { container ->
                        viewModel.attachArSurface(activity, container)
                    }
                },
                update = { container -> viewModel.attachArSurface(activity, container) },
                modifier = Modifier.fillMaxSize()
            )
            DisposableEffect(Unit) {
                onDispose { viewModel.releaseArSession() }
            }
        } else {
            ArFallbackSurface(
                permissionState = uiState.permissionState,
                installState = uiState.installState,
                availability = uiState.arAvailability,
                fallbackMode = uiState.fallbackMode,
                showBrowseStories = true,
                onGrantCamera = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onInstallArCore = {
                    if (activity != null) viewModel.resolveArInstall(activity, userRequestedInstall = true)
                },
                onOpenFirstDetail = {
                    uiState.manualCandidates.firstOrNull()?.let { onOpenDetail(it.id) }
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        ScannerStatus(
            message = when {
                uiState.recognitionState == RecognitionState.LoadingDatabase ->
                    stringResource(R.string.ar_status_initializing_scanner)
                uiState.recognitionState == RecognitionState.Resolving && uiState.activeTarget != null ->
                    stringResource(
                        R.string.ar_status_matching_target,
                        uiState.activeTarget?.displayName.orEmpty()
                    )
                uiState.recognitionState == RecognitionState.Resolving ->
                    stringResource(R.string.ar_status_scanning_targets)
                uiState.recognitionState == RecognitionState.TargetResolved ->
                    stringResource(
                        R.string.ar_status_target_resolved,
                        uiState.activeTarget?.displayName.orEmpty()
                    )
                uiState.userMessage != null -> uiState.userMessage
                else -> null
            },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp)
        )

        GeospatialStatusPanel(
            status = uiState.geospatialStatus,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = 12.dp, top = 72.dp, end = 12.dp)
        )

        val activeScene = uiState.activeScene
        if (uiState.overlayState.isVisible && activeScene != null) {
            StoryOverlay(
                scene = activeScene,
                actions = uiState.availableActions,
                audioPlayerState = uiState.audioPlayerState,
                reenactmentState = uiState.reenactmentState,
                loading = uiState.overlayState.loading,
                pinnedToSpace = uiState.overlayState.pinnedToSpace,
                onAction = viewModel::onAction,
                onDismiss = viewModel::dismissOverlay,
                onReplay = viewModel::replayScene,
                onDismissReenactment = viewModel::dismissReenactment,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        } else {
            ScannerControls(
                candidates = uiState.manualCandidates,
                onStartPaintingScan = viewModel::startPaintingScan,
                onPlaceMonument = viewModel::startMonumentPlacement,
                onGeospatialSite = {
                    if (uiState.fineLocationPermissionGranted) {
                        viewModel.startGeospatialSite()
                    } else {
                        fineLocationLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    }
                },
                onManualTarget = viewModel::selectManualTarget,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun GeospatialStatusPanel(status: GeospatialStatus, modifier: Modifier = Modifier) {
    if (status.supportState == GeospatialSupportState.Unknown) return
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        shape = MaterialTheme.shapes.small,
        tonalElevation = 3.dp
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                stringResource(R.string.ar_geospatial_support, status.supportState),
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                stringResource(R.string.ar_geospatial_vps, status.vpsAvailability),
                style = MaterialTheme.typography.labelSmall
            )
            Text(
                stringResource(R.string.ar_geospatial_accuracy, status.accuracyState),
                style = MaterialTheme.typography.labelSmall
            )
            status.selectedAnchorStrategy?.let {
                Text(
                    stringResource(R.string.ar_geospatial_anchor, it),
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }
    }
}

@Composable
private fun ScannerControls(
    candidates: List<HeritageTarget>,
    onStartPaintingScan: () -> Unit,
    onPlaceMonument: () -> Unit,
    onGeospatialSite: () -> Unit,
    onManualTarget: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 6.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onStartPaintingScan, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ar_action_scan_painting))
                }
                Button(onClick = onPlaceMonument, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ar_action_place_monument))
                }
            }
            Button(onClick = onGeospatialSite, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.ar_action_outdoor_geospatial))
            }
            if (candidates.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.ar_browse_catalogue),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    candidates.take(2).forEach { target ->
                        OutlinedButton(
                            onClick = { onManualTarget(target.id) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = target.displayName,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScannerStatus(message: String?, modifier: Modifier = Modifier) {
    if (message == null) return
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = 0.9f),
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            color = MaterialTheme.colorScheme.inverseOnSurface,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ArFallbackSurface(
    permissionState: PermissionState,
    installState: InstallState,
    availability: ArAvailability,
    fallbackMode: FallbackMode,
    showBrowseStories: Boolean,
    onGrantCamera: () -> Unit,
    onInstallArCore: () -> Unit,
    onOpenFirstDetail: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium
            )
            Text(
                text = when {
                    availability == ArAvailability.Unsupported ->
                        stringResource(R.string.ar_fallback_unsupported)
                    permissionState == PermissionState.CameraDenied ->
                        stringResource(R.string.ar_fallback_camera_permission)
                    permissionState == PermissionState.FineLocationNeeded ->
                        stringResource(R.string.ar_fallback_fine_location)
                    installState == InstallState.InstallRequired ->
                        stringResource(R.string.ar_fallback_install_required)
                    installState == InstallState.UpdateRequired ->
                        stringResource(R.string.ar_fallback_update_required)
                    fallbackMode == FallbackMode.NonArDetails ->
                        stringResource(R.string.ar_fallback_temporarily_unavailable)
                    else -> stringResource(R.string.ar_fallback_preparing)
                },
                modifier = Modifier.padding(top = 8.dp),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(
                modifier = Modifier.padding(top = 20.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                if (permissionState == PermissionState.CameraDenied) {
                    ElevatedButton(onClick = onGrantCamera) {
                        Text(stringResource(R.string.ar_action_grant_camera))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                if (installState == InstallState.InstallRequired || installState == InstallState.UpdateRequired) {
                    ElevatedButton(onClick = onInstallArCore) {
                        Text(stringResource(R.string.ar_action_enable_ar_mode))
                    }
                    Spacer(Modifier.width(8.dp))
                }
                if (showBrowseStories) {
                    TextButton(onClick = onOpenFirstDetail) {
                        Text(stringResource(R.string.ar_action_browse_stories))
                    }
                }
            }
        }
    }
}

private fun Context.openMap(latitude: Double, longitude: Double, label: String) {
    val uri = "geo:$latitude,$longitude?q=${Uri.encode(label)}".toUri()
    val intent = Intent(Intent.ACTION_VIEW, uri)
    if (intent.resolveActivity(packageManager) != null) {
        startActivity(intent)
    }
}

private fun Context.openReference(url: String) {
    val uri = runCatching { url.trim().toUri() }
        .getOrNull()
        ?.takeIf {
            it.scheme.equals("https", ignoreCase = true) &&
                isAllowedReferenceHost(it.host.orEmpty())
        }
        ?: return
    try {
        CustomTabsIntent.Builder().build().launchUrl(this, uri)
    } catch (_: ActivityNotFoundException) {
        val fallbackIntent = Intent(Intent.ACTION_VIEW, uri)
        if (fallbackIntent.resolveActivity(packageManager) != null) {
            startActivity(fallbackIntent)
        }
    }
}

private fun isAllowedReferenceHost(host: String): Boolean {
    val normalized = host.lowercase()
    return AllowedReferenceHosts.any { allowed ->
        normalized == allowed || normalized.endsWith(".$allowed")
    }
}

private val AllowedReferenceHosts = setOf(
    "collections.louvre.fr",
    "paris-arc-de-triomphe.fr",
    "cathedral.bg"
)

private fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
