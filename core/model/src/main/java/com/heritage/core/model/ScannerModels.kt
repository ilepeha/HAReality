package com.heritage.core.model

enum class ScannerMode(val rawValue: String) {
    Qr("qr"),
    Ar("ar"),
    Object("object");

    companion object {
        fun fromRawValue(rawValue: String): ScannerMode? =
            entries.firstOrNull { it.rawValue.equals(rawValue, ignoreCase = true) }
    }
}

data class ScannerModeUiConfig(
    val label: String,
    val instruction: String,
    val accessibilityLabel: String
)

val SCANNER_MODE_CONFIG: Map<ScannerMode, ScannerModeUiConfig> = mapOf(
    ScannerMode.Qr to ScannerModeUiConfig(
        label = "QR",
        instruction = "QR mode is ready. Align a QR code inside the frame.",
        accessibilityLabel = "QR scanner mode"
    ),
    ScannerMode.Ar to ScannerModeUiConfig(
        label = "AR",
        instruction = "AR mode is ready. Choose an AR object or point at a landmark.",
        accessibilityLabel = "AR scanner mode"
    ),
    ScannerMode.Object to ScannerModeUiConfig(
        label = "Object",
        instruction = "Object mode is ready. Center an object inside the frame.",
        accessibilityLabel = "Object scanner mode"
    )
)

enum class CameraPermissionState {
    Unknown,
    Requesting,
    Granted,
    Denied,
    Unavailable
}

data class ScanLocation(
    val latitude: Double,
    val longitude: Double
)

data class ScanHistoryItem(
    val id: String,
    val type: ScannerMode,
    val title: String,
    val subtitle: String? = null,
    val description: String? = null,
    val payload: String? = null,
    val modelId: String? = null,
    val objectLabel: String? = null,
    val confidence: Double? = null,
    val scannedAt: String,
    val thumbnailUri: String? = null,
    val location: ScanLocation? = null,
    val metadata: Map<String, String> = emptyMap()
)

enum class QrPayloadType(val rawValue: String) {
    Url("url"),
    AppStoryCode("app_story_code"),
    AppDeepLink("app_deep_link"),
    Json("json"),
    Text("text"),
    Unknown("unknown")
}

data class QrScanResult(
    val rawValue: String,
    val format: String? = "QR_CODE",
    val type: QrPayloadType,
    val title: String,
    val description: String? = null,
    val parsedData: Map<String, String> = emptyMap(),
    val routeTargetId: String? = null
)

enum class QrScannerState {
    Idle,
    Scanning,
    Detected,
    Paused,
    Error
}

enum class ArCatalogCategory(val rawValue: String) {
    Landmark("landmark"),
    Artifact("artifact"),
    Scene("scene")
}

enum class ArModelFormat(val rawValue: String) {
    Glb("glb"),
    Gltf("gltf"),
    Obj("obj"),
    Usdz("usdz"),
    Scene("scene")
}

enum class ArModelAvailability {
    Available,
    Unavailable,
    Loading,
    Failed
}

data class ArCatalogItem(
    val id: String,
    val name: String,
    val location: String? = null,
    val description: String,
    val modelUrl: String? = null,
    val arModelUrl: String? = null,
    val inAppModelUrl: String? = null,
    val localModelAsset: String? = null,
    val androidSceneViewerUrl: String? = null,
    val iosQuickLookUrl: String? = null,
    val supportsAR: Boolean = false,
    val thumbnailUrl: String? = null,
    val previewImageUrl: String? = null,
    val format: ArModelFormat? = null,
    val category: ArCatalogCategory,
    val scale: Double? = null,
    val attribution: String? = null,
    val license: String? = null,
    val sourceUrl: String? = null,
    val inAppModelScale: Float = 1f,
    val inAppModelAvailable: Boolean = false,
    val isAvailableOffline: Boolean = false,
    val availability: ArModelAvailability = ArModelAvailability.Unavailable,
    val isModelAvailable: Boolean = false,
    val unavailableReason: String? = null
)

sealed interface ScannerResult {
    val mode: ScannerMode

    data class Qr(
        val payload: String,
        val title: String? = null,
        val description: String? = null,
        val qrType: QrPayloadType = QrPayloadType.Unknown,
        val metadata: Map<String, String> = emptyMap()
    ) : ScannerResult {
        override val mode: ScannerMode = ScannerMode.Qr
    }

    data class Ar(
        val modelId: String,
        val title: String,
        val description: String? = null
    ) : ScannerResult {
        override val mode: ScannerMode = ScannerMode.Ar
    }

    data class Object(
        val label: String,
        val confidence: Double? = null,
        val description: String? = null,
        val metadata: Map<String, String> = emptyMap()
    ) : ScannerResult {
        override val mode: ScannerMode = ScannerMode.Object
    }
}
