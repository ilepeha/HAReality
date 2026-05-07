package com.heritage.core.ar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.ar.core.ArCoreApk

enum class ArReadinessStatus { Ready, ActionNeeded, Warning, Unknown }

data class ArReadinessCheck(
    val id: String,
    val label: String,
    val status: ArReadinessStatus,
    val detail: String,
    val nextStep: String? = null
)

data class ArReadinessReport(
    val checks: List<ArReadinessCheck>,
    val generatedAtMillis: Long = System.currentTimeMillis()
)

interface ArReadinessChecker {
    fun check(): ArReadinessReport
}

class AndroidArReadinessChecker(
    private val context: Context
) : ArReadinessChecker {
    override fun check(): ArReadinessReport =
        ArReadinessReport(
            checks = listOf(
                arCoreAvailabilityCheck(),
                cameraPermissionCheck(),
                fineLocationPermissionCheck(),
                geospatialApiKeyCheck(),
                networkCheck(),
                augmentedImageDatabaseCheck()
            )
        )

    private fun arCoreAvailabilityCheck(): ArReadinessCheck {
        val availability = ArCoreApk.getInstance().checkAvailability(context)
        return when (availability) {
            ArCoreApk.Availability.SUPPORTED_INSTALLED -> ArReadinessCheck(
                id = "arcore",
                label = "ARCore runtime",
                status = ArReadinessStatus.Ready,
                detail = "Google Play Services for AR is installed and this device is supported."
            )

            ArCoreApk.Availability.SUPPORTED_NOT_INSTALLED -> ArReadinessCheck(
                id = "arcore",
                label = "ARCore runtime",
                status = ArReadinessStatus.ActionNeeded,
                detail = "This device supports ARCore, but Google Play Services for AR is not installed.",
                nextStep = "Open the AR viewer and install ARCore when prompted."
            )

            ArCoreApk.Availability.SUPPORTED_APK_TOO_OLD -> ArReadinessCheck(
                id = "arcore",
                label = "ARCore runtime",
                status = ArReadinessStatus.ActionNeeded,
                detail = "Google Play Services for AR is installed but needs an update.",
                nextStep = "Update Google Play Services for AR before testing AR scenes."
            )

            ArCoreApk.Availability.UNKNOWN_CHECKING,
            ArCoreApk.Availability.UNKNOWN_TIMED_OUT -> ArReadinessCheck(
                id = "arcore",
                label = "ARCore runtime",
                status = ArReadinessStatus.Unknown,
                detail = "ARCore availability is still being resolved by Google Play Services.",
                nextStep = "Refresh this screen in a moment, or open the AR viewer to trigger the runtime check."
            )

            ArCoreApk.Availability.UNKNOWN_ERROR -> ArReadinessCheck(
                id = "arcore",
                label = "ARCore runtime",
                status = ArReadinessStatus.Warning,
                detail = "ARCore availability could not be checked on this device.",
                nextStep = "Try again after updating Google Play Services."
            )

            else -> ArReadinessCheck(
                id = "arcore",
                label = "ARCore runtime",
                status = ArReadinessStatus.ActionNeeded,
                detail = "This device does not report ARCore support. Non-AR catalogue and story details remain usable.",
                nextStep = "Use an ARCore-certified physical device for camera AR testing."
            )
        }
    }

    private fun cameraPermissionCheck(): ArReadinessCheck =
        permissionCheck(
            id = "camera_permission",
            label = "Camera permission",
            permission = Manifest.permission.CAMERA,
            readyDetail = "Camera permission is granted for scanner and AR viewer tests.",
            missingDetail = "Camera permission has not been granted yet.",
            nextStep = "Open the AR viewer and grant camera permission."
        )

    private fun fineLocationPermissionCheck(): ArReadinessCheck =
        permissionCheck(
            id = "fine_location_permission",
            label = "Fine location permission",
            permission = Manifest.permission.ACCESS_FINE_LOCATION,
            readyDetail = "Fine location is granted for authored Geospatial site matching.",
            missingDetail = "Fine location has not been granted. Painting scan and local placement still work.",
            nextStep = "Start the Geospatial site flow and grant fine location when prompted."
        )

    private fun permissionCheck(
        id: String,
        label: String,
        permission: String,
        readyDetail: String,
        missingDetail: String,
        nextStep: String
    ): ArReadinessCheck {
        val granted = ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        return ArReadinessCheck(
            id = id,
            label = label,
            status = if (granted) ArReadinessStatus.Ready else ArReadinessStatus.ActionNeeded,
            detail = if (granted) readyDetail else missingDetail,
            nextStep = if (granted) null else nextStep
        )
    }

    private fun geospatialApiKeyCheck(): ArReadinessCheck {
        val key = manifestStringMetadata(ARCORE_API_KEY_METADATA)
        val configured = key?.isRealApiKey() == true
        return ArReadinessCheck(
            id = "geospatial_api_key",
            label = "Geospatial API key",
            status = if (configured) ArReadinessStatus.Ready else ArReadinessStatus.ActionNeeded,
            detail = if (configured) {
                "The ARCore Geospatial API key manifest entry is configured."
            } else {
                "The ARCore Geospatial API key manifest entry is missing or still using a placeholder."
            },
            nextStep = if (configured) null else "Set HERITAGE_ARCORE_API_KEY before building a Geospatial test APK."
        )
    }

    private fun networkCheck(): ArReadinessCheck {
        val connected = context.getSystemService(ConnectivityManager::class.java)
            ?.let { connectivity ->
                val network = connectivity.activeNetwork ?: return@let false
                val capabilities = connectivity.getNetworkCapabilities(network) ?: return@let false
                capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            } == true
        return ArReadinessCheck(
            id = "network",
            label = "Network",
            status = if (connected) ArReadinessStatus.Ready else ArReadinessStatus.Warning,
            detail = if (connected) {
                "A network with internet capability is currently available."
            } else {
                "No internet-capable network is currently active. Bundled stories still work, but VPS and remote assets may not."
            },
            nextStep = if (connected) null else "Connect to mobile data or Wi-Fi before testing VPS."
        )
    }

    private fun augmentedImageDatabaseCheck(): ArReadinessCheck {
        val bundled = runCatching {
            context.assets.open(MILESTONE_IMAGE_DATABASE_PATH).use { true }
        }.getOrDefault(false)
        return ArReadinessCheck(
            id = "augmented_image_database",
            label = "Mona Lisa image database",
            status = if (bundled) ArReadinessStatus.Ready else ArReadinessStatus.ActionNeeded,
            detail = if (bundled) {
                "$MILESTONE_IMAGE_DATABASE_PATH is bundled for the sample painting target."
            } else {
                "$MILESTONE_IMAGE_DATABASE_PATH is not bundled yet, so Mona Lisa recognition will fall back to manual selection."
            },
            nextStep = if (bundled) null else "Build louvre_paintings_m1.imgdb with arcoreimg and place it in app/src/main/assets/ar/."
        )
    }

    private fun manifestStringMetadata(name: String): String? {
        val applicationInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
        }
        return applicationInfo.metaData?.getString(name)
    }

    private fun String.isRealApiKey(): Boolean {
        val trimmed = trim()
        return trimmed.isNotEmpty() &&
            !trimmed.equals("PLACEHOLDER_API_KEY", ignoreCase = true) &&
            !trimmed.startsWith("\$") &&
            !trimmed.equals("debug", ignoreCase = true)
    }

    companion object {
        const val ARCORE_API_KEY_METADATA = "com.google.android.ar.API_KEY"
        const val MILESTONE_IMAGE_DATABASE_PATH = "ar/louvre_paintings_m1.imgdb"
    }
}
