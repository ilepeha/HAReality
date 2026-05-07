package com.heritage.data.content.scanner

import com.heritage.core.model.ScanHistoryItem
import java.time.Instant
import java.time.format.DateTimeParseException
import java.util.UUID

fun createScanHistoryId(): String = UUID.randomUUID().toString()

fun normalizeScanPayload(payload: String?): String =
    payload.orEmpty().trim().lowercase()

fun isDuplicateRecentScan(
    newItem: ScanHistoryItem,
    existingItems: List<ScanHistoryItem>,
    windowMs: Long
): Boolean {
    val newTimestamp = parseInstantMillis(newItem.scannedAt) ?: return false
    val newKey = duplicateKey(newItem)
    return existingItems.any { existing ->
        if (existing.type != newItem.type) return@any false
        val existingTimestamp = parseInstantMillis(existing.scannedAt) ?: return@any false
        val closeInTime = kotlin.math.abs(newTimestamp - existingTimestamp) <= windowMs
        closeInTime && duplicateKey(existing) == newKey
    }
}

private fun duplicateKey(item: ScanHistoryItem): String =
    listOf(
        normalizeScanPayload(item.payload),
        normalizeScanPayload(item.modelId),
        normalizeScanPayload(item.objectLabel),
        normalizeScanPayload(item.title)
    ).joinToString("|")

private fun parseInstantMillis(value: String): Long? =
    try {
        Instant.parse(value).toEpochMilli()
    } catch (_: DateTimeParseException) {
        null
    }
