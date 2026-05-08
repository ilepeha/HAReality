package com.heritage.data.content.scanner

import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.net.toUri
import java.net.URLEncoder
import com.heritage.core.model.ArCatalogItem
import com.heritage.core.model.ArModelFormat
import javax.inject.Inject
import javax.inject.Singleton

data class ArLaunchResult(
    val success: Boolean,
    val reason: String? = null,
    val message: String? = null
)

data class ArAvailabilityResult(
    val canAttemptLaunch: Boolean,
    val reason: String? = null,
    val message: String? = null
)

@Singleton
class ArLaunchService @Inject constructor() {
    private val tag = "ArLaunchService"

    fun canPreviewModel(item: ArCatalogItem): Boolean =
        item.isModelAvailable &&
            !item.modelUrl.isNullOrBlank() &&
            (item.format == null || item.format == ArModelFormat.Glb || item.format == ArModelFormat.Gltf)

    fun canLaunchAr(item: ArCatalogItem): Boolean =
        getArAvailability(item).canAttemptLaunch

    fun getArAvailability(item: ArCatalogItem?): ArAvailabilityResult {
        if (item == null) {
            return ArAvailabilityResult(false, "no_item", "Choose an AR object first.")
        }
        if (!item.isModelAvailable || item.modelUrl.isNullOrBlank()) {
            return ArAvailabilityResult(false, "model_unavailable", "This AR model is not available yet.")
        }
        if (!item.supportsAR) {
            return ArAvailabilityResult(false, "item_ar_disabled", "AR placement is disabled for this model.")
        }
        val hasLaunchableUrl =
            !item.androidSceneViewerUrl.isNullOrBlank() || isRemoteHttpsUrl(item.arModelUrl)
        if (!hasLaunchableUrl) {
            if (!item.arModelUrl.isNullOrBlank() && !isRemoteHttpsUrl(item.arModelUrl)) {
                return ArAvailabilityResult(
                    false,
                    "ar_model_url_not_public_https",
                    "AR placement requires a public HTTPS model URL."
                )
            }
            return ArAvailabilityResult(
                false,
                "missing_ar_model_url",
                "AR placement needs a public AR model URL. You can still preview the 3D model."
            )
        }
        return ArAvailabilityResult(true)
    }

    fun launchAr(context: Context, item: ArCatalogItem): ArLaunchResult {
        val platform = "android"
        val deviceModel = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}"
        val hasGooglePlayServicesForAr = isPackageInstalled(context, "com.google.ar.core")
        logDev(
            "AR launch requested: deviceModel=$deviceModel, platform=$platform, itemId=${item.id}, " +
                "itemName=${item.name}, isModelAvailable=${item.isModelAvailable}, supportsAR=${item.supportsAR}, " +
                "modelUrl=${item.modelUrl}, arModelUrl=${item.arModelUrl}, " +
                "isArModelUrlPublicHttps=${isRemoteHttpsUrl(item.arModelUrl)}, " +
                "androidSceneViewerUrl=${item.androidSceneViewerUrl}, hasGooglePlayServicesForAr=$hasGooglePlayServicesForAr"
        )
        val availability = getArAvailability(item)
        if (!availability.canAttemptLaunch) {
            return when (availability.reason) {
                "model_unavailable" -> fail("missing_model", availability.message.orEmpty())
                "item_ar_disabled" -> fail("item_ar_disabled", availability.message.orEmpty())
                "missing_ar_model_url" -> fail("missing_ar_url", availability.message.orEmpty())
                "ar_model_url_not_public_https" -> fail("ar_model_url_not_public_https", availability.message.orEmpty())
                "no_item" -> fail("missing_model", availability.message.orEmpty())
                else -> fail("unsupported_platform", "AR placement is not supported in this environment.")
            }
        }
        val launchUrl = when {
            !item.androidSceneViewerUrl.isNullOrBlank() -> item.androidSceneViewerUrl
            isRemoteHttpsUrl(item.arModelUrl) -> buildSceneViewerHttpsUrl(item.arModelUrl.orEmpty())
            item.arModelUrl.isNullOrBlank() -> return fail(
                "missing_ar_url",
                "AR placement needs a public AR model URL. You can still preview the 3D model."
            )
            else -> return fail(
                "local_model_not_shareable",
                "AR placement needs a public AR model URL. You can still preview the 3D model."
            )
        }.orEmpty()
        logDev("Generated Scene Viewer launchUrl=$launchUrl launchAttempted=true")
        return runCatching {
            val attempted = launchAndroidSceneViewer(context, launchUrl)
            if (attempted.success) {
                logDev("AR launch result=success")
                attempted
            } else if (!hasGooglePlayServicesForAr) {
                fail(
                    "missing_google_play_services_for_ar",
                    "Google Play Services for AR is required. Install or update it, then try again."
                )
            } else {
                fail(
                    attempted.reason ?: "scene_viewer_unavailable",
                    attempted.message ?: "We couldn't open AR placement. Make sure Google Play Services for AR is installed."
                )
            }
        }.getOrElse {
            logDev("AR launch failed: ${it.message}")
            fail("launch_failed", "We couldn't open AR placement. You can still preview the 3D model.")
        }
    }

    private fun fail(reason: String, message: String): ArLaunchResult {
        logDev("AR launch result=failure reason=$reason message=$message")
        return ArLaunchResult(success = false, reason = reason, message = message)
    }

    private fun isRemoteHttpsUrl(value: String?): Boolean = value?.startsWith("https://") == true

    private fun isPackageInstalled(context: Context, packageName: String): Boolean =
        runCatching {
            context.packageManager.getPackageInfo(packageName, 0)
            true
        }.getOrDefault(false)

    private fun launchAndroidSceneViewer(context: Context, launchUrl: String): ArLaunchResult {
        val primaryIntent = Intent(Intent.ACTION_VIEW, launchUrl.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val primaryResult = runCatching {
            context.startActivity(primaryIntent)
            ArLaunchResult(success = true)
        }.getOrElse {
            logDev("Primary AR launch attempt failed: ${it.message}")
            ArLaunchResult(success = false, reason = "launch_failed")
        }
        if (primaryResult.success) {
            return primaryResult
        }
        val intentFallback = if (launchUrl.startsWith("https://")) {
            buildSceneViewerIntentUrlFromHttps(launchUrl)
        } else {
            launchUrl
        }
        return runCatching {
            val fallbackIntent = Intent.parseUri(intentFallback, Intent.URI_INTENT_SCHEME).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallbackIntent)
            ArLaunchResult(success = true)
        }.getOrElse {
            logDev("Fallback AR launch attempt failed: ${it.message}")
            ArLaunchResult(
                success = false,
                reason = "scene_viewer_unavailable",
                message = "We couldn’t open AR placement. Make sure Google Play Services for AR is installed and updated."
            )
        }
    }

    private fun logDev(message: String) {
        if (android.os.Build.TYPE != "user") {
            Log.d(tag, message)
        }
    }

    private fun buildSceneViewerHttpsUrl(modelUrl: String): String {
        val encodedModelUrl = URLEncoder.encode(modelUrl, Charsets.UTF_8.name())
        return "https://arvr.google.com/scene-viewer/1.0?file=$encodedModelUrl&mode=ar_preferred&resizable=true"
    }

    private fun buildSceneViewerIntentUrlFromHttps(sceneViewerHttpsUrl: String): String {
        val encodedSceneViewerUrl = URLEncoder.encode(sceneViewerHttpsUrl, Charsets.UTF_8.name())
        return "intent://arvr.google.com/scene-viewer/1.0?link=$encodedSceneViewerUrl#Intent;scheme=https;package=com.google.android.googlequicksearchbox;action=android.intent.action.VIEW;end;"
    }

    private fun buildSceneViewerIntentUrl(modelUrl: String): String {
        val encodedModelUrl = URLEncoder.encode(modelUrl, Charsets.UTF_8.name())
        return "intent://arvr.google.com/scene-viewer/1.0?file=$encodedModelUrl&mode=ar_preferred#Intent;scheme=https;package=com.google.android.googlequicksearchbox;action=android.intent.action.VIEW;end;"
    }
}
