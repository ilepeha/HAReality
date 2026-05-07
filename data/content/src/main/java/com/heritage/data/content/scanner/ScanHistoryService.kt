package com.heritage.data.content.scanner

import com.heritage.core.model.ScanHistoryItem
import kotlinx.coroutines.flow.Flow

interface ScanHistoryService {
    val scanHistoryItems: Flow<List<ScanHistoryItem>>

    suspend fun addScanHistoryItem(item: ScanHistoryItem)
    suspend fun getScanHistoryItems(): List<ScanHistoryItem>
    suspend fun getScanHistoryItemById(id: String): ScanHistoryItem?
    suspend fun clearScanHistory()
    suspend fun removeScanHistoryItem(id: String)
    suspend fun updateScanHistoryItem(id: String, updates: ScanHistoryItem)
}
