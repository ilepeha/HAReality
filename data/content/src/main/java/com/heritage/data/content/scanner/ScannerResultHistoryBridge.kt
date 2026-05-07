package com.heritage.data.content.scanner

import com.heritage.core.model.ScanHistoryItem
import com.heritage.core.model.ScannerMode
import com.heritage.core.model.ScannerResult
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ScannerResultHistoryBridge @Inject constructor(
    private val scanHistoryService: ScanHistoryService
) {
    suspend fun handleScannerResult(result: ScannerResult) {
        val historyItem = mapScannerResultToHistoryItem(result)
        scanHistoryService.addScanHistoryItem(historyItem)
    }

    fun mapScannerResultToHistoryItem(result: ScannerResult): ScanHistoryItem {
        val now = Instant.now().toString()
        return when (result) {
            is ScannerResult.Qr -> ScanHistoryItem(
                id = createScanHistoryId(),
                type = ScannerMode.Qr,
                title = result.title?.takeIf { it.isNotBlank() } ?: "QR code",
                subtitle = when (result.qrType.rawValue) {
                    "url" -> "Web link"
                    "app_story_code" -> "Story code"
                    "app_deep_link" -> "App link"
                    else -> "QR scan"
                },
                description = result.description,
                payload = result.payload,
                scannedAt = now,
                metadata = mapOf("qrType" to result.qrType.rawValue) + result.metadata
            )
            is ScannerResult.Ar -> ScanHistoryItem(
                id = createScanHistoryId(),
                type = ScannerMode.Ar,
                title = result.title,
                subtitle = "AR object",
                description = result.description,
                modelId = result.modelId,
                scannedAt = now
            )
            is ScannerResult.Object -> ScanHistoryItem(
                id = createScanHistoryId(),
                type = ScannerMode.Object,
                title = result.label,
                subtitle = "Object recognition",
                description = result.description,
                objectLabel = result.label,
                confidence = result.confidence,
                scannedAt = now,
                metadata = mapOf("eventKind" to "object_recognition") + result.metadata
            )
        }
    }
}
