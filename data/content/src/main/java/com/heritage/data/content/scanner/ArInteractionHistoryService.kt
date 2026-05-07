package com.heritage.data.content.scanner

import com.heritage.core.model.ArCatalogItem
import com.heritage.core.model.ScanHistoryItem
import com.heritage.core.model.ScannerMode
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ArInteractionHistoryService @Inject constructor(
    private val scanHistoryService: ScanHistoryService
) {
    suspend fun saveArInteractionToHistory(
        item: ArCatalogItem,
        action: String,
        extraMetadata: Map<String, String> = emptyMap()
    ) {
        val subtitle = when (action) {
            "viewed" -> "3D model preview"
            "in_app_placed" -> "In-app AR placement"
            else -> "AR object"
        }
        val eventKind = when (action) {
            "viewed" -> "model_preview"
            "in_app_placed" -> "in_app_ar_placement"
            "external_placed" -> "external_ar_launch"
            else -> "ar_launch"
        }
        val historyItem = ScanHistoryItem(
            id = createScanHistoryId(),
            type = ScannerMode.Ar,
            title = item.name,
            subtitle = subtitle,
            description = item.description,
            modelId = item.id,
            scannedAt = Instant.now().toString(),
            thumbnailUri = item.thumbnailUrl,
            metadata = mapOf(
                "category" to item.category.rawValue,
                "modelUrl" to item.modelUrl.orEmpty(),
                "arModelUrl" to item.arModelUrl.orEmpty(),
                "inAppModelUrl" to item.inAppModelUrl.orEmpty(),
                "license" to (item.license ?: ""),
                "attribution" to (item.attribution ?: ""),
                "action" to action,
                "eventKind" to eventKind,
                "launchResult" to "success"
            ) + extraMetadata
        )
        scanHistoryService.addScanHistoryItem(historyItem)
    }
}
