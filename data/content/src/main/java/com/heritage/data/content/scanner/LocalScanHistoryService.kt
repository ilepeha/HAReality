package com.heritage.data.content.scanner

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStoreFile
import com.heritage.data.content.LocalAuthRules
import com.heritage.data.content.UserPreferencesRepository
import com.heritage.core.model.ScanHistoryItem
import com.heritage.core.model.ScanLocation
import com.heritage.core.model.ScannerMode
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

@Singleton
class LocalScanHistoryService @Inject constructor(
    @ApplicationContext context: Context,
    private val userPreferencesRepository: UserPreferencesRepository
) : ScanHistoryService {
    private val dataStore: DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            context.preferencesDataStoreFile("scan_history_store")
        }

    override val scanHistoryItems: Flow<List<ScanHistoryItem>> = combine(
        dataStore.data,
        userPreferencesRepository.preferences
    ) { prefs, userPreferences ->
        val key = userPreferences.accountEmail
            ?.let(LocalAuthRules::normalizeEmail)
            ?.takeIf { it.isNotBlank() }
            ?.let(::historyKeyFor)

        if (key == null) {
            emptyList()
        } else {
            decodeScanHistory(prefs[key] ?: prefs[Keys.LegacyScanHistoryRaw])
                .sortedByDescending { it.scannedAt }
        }
    }

    override suspend fun addScanHistoryItem(item: ScanHistoryItem) {
        runCatching {
            val key = currentAccountHistoryKey() ?: return@runCatching
            dataStore.edit { prefs ->
                val current = decodeScanHistory(prefs[key] ?: prefs[Keys.LegacyScanHistoryRaw])
                val normalized = item.normalizeForStorage()
                if (isDuplicateRecentScan(normalized, current, DEDUPLICATION_WINDOW_MS)) return@edit
                val updated = (listOf(normalized) + current)
                    .sortedByDescending { it.scannedAt }
                    .take(MAX_ITEMS)
                prefs[key] = encodeScanHistory(updated)
                prefs.remove(Keys.LegacyScanHistoryRaw)
            }
        }
    }

    override suspend fun getScanHistoryItems(): List<ScanHistoryItem> =
        runCatching {
            val key = currentAccountHistoryKey() ?: return@runCatching emptyList()
            val prefs = dataStore.data.first()
            decodeScanHistory(prefs[key] ?: prefs[Keys.LegacyScanHistoryRaw])
                .sortedByDescending { it.scannedAt }
        }.getOrDefault(emptyList())

    override suspend fun getScanHistoryItemById(id: String): ScanHistoryItem? =
        getScanHistoryItems().firstOrNull { it.id == id }

    override suspend fun clearScanHistory() {
        runCatching {
            val key = currentAccountHistoryKey() ?: return@runCatching
            dataStore.edit { prefs ->
                prefs.remove(key)
                prefs.remove(Keys.LegacyScanHistoryRaw)
            }
        }
    }

    override suspend fun removeScanHistoryItem(id: String) {
        runCatching {
            val key = currentAccountHistoryKey() ?: return@runCatching
            dataStore.edit { prefs ->
                val updated = decodeScanHistory(prefs[key] ?: prefs[Keys.LegacyScanHistoryRaw]).filterNot { it.id == id }
                prefs[key] = encodeScanHistory(updated)
                prefs.remove(Keys.LegacyScanHistoryRaw)
            }
        }
    }

    override suspend fun updateScanHistoryItem(id: String, updates: ScanHistoryItem) {
        runCatching {
            val key = currentAccountHistoryKey() ?: return@runCatching
            dataStore.edit { prefs ->
                val updatedItems = decodeScanHistory(prefs[key] ?: prefs[Keys.LegacyScanHistoryRaw]).map { existing ->
                    if (existing.id == id) updates.copy(id = id).normalizeForStorage() else existing
                }
                prefs[key] = encodeScanHistory(updatedItems)
                prefs.remove(Keys.LegacyScanHistoryRaw)
            }
        }
    }

    private suspend fun currentAccountHistoryKey(): Preferences.Key<String>? =
        userPreferencesRepository.currentAccountEmail()
            ?.let(LocalAuthRules::normalizeEmail)
            ?.takeIf { it.isNotBlank() }
            ?.let(::historyKeyFor)

    private fun decodeScanHistory(raw: String?): List<ScanHistoryItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val obj = array.optJSONObject(index) ?: continue
                    val mode = ScannerMode.fromRawValue(obj.optString("type")) ?: continue
                    val id = obj.optString("id").ifBlank { createScanHistoryId() }
                    val title = obj.optString("title").ifBlank { "Scan" }
                    val scannedAt = obj.optString("scannedAt").ifBlank { java.time.Instant.now().toString() }
                    val locationObject = obj.optJSONObject("location")
                    val metadataObject = obj.optJSONObject("metadata")
                    add(
                        ScanHistoryItem(
                            id = id,
                            type = mode,
                            title = title,
                            subtitle = obj.optString("subtitle").ifBlank { null },
                            description = obj.optString("description").ifBlank { null },
                            payload = obj.optString("payload").ifBlank { null },
                            modelId = obj.optString("modelId").ifBlank { null },
                            objectLabel = obj.optString("objectLabel").ifBlank { null },
                            confidence = obj.optDouble("confidence", Double.NaN).takeUnless { it.isNaN() },
                            scannedAt = scannedAt,
                            thumbnailUri = obj.optString("thumbnailUri").ifBlank { null },
                            location = locationObject?.let {
                                val lat = it.optDouble("latitude", Double.NaN)
                                val lon = it.optDouble("longitude", Double.NaN)
                                if (lat.isNaN() || lon.isNaN()) null else ScanLocation(lat, lon)
                            },
                            metadata = metadataObject?.toStringMap().orEmpty()
                        )
                    )
                }
            }
        }.getOrElse { emptyList() }
    }

    private fun encodeScanHistory(items: List<ScanHistoryItem>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.rawValue)
                    put("title", item.title)
                    item.subtitle?.let { put("subtitle", it) }
                    item.description?.let { put("description", it) }
                    item.payload?.let { put("payload", it) }
                    item.modelId?.let { put("modelId", it) }
                    item.objectLabel?.let { put("objectLabel", it) }
                    item.confidence?.let { put("confidence", it) }
                    put("scannedAt", item.scannedAt)
                    item.thumbnailUri?.let { put("thumbnailUri", it) }
                    item.location?.let { location ->
                        put(
                            "location",
                            JSONObject()
                                .put("latitude", location.latitude)
                                .put("longitude", location.longitude)
                        )
                    }
                    put("metadata", JSONObject(item.metadata))
                }
            )
        }
        return array.toString()
    }

    private fun ScanHistoryItem.normalizeForStorage(): ScanHistoryItem =
        copy(
            id = id.ifBlank { createScanHistoryId() },
            title = title.ifBlank { "Scan" },
            payload = payload?.trim(),
            modelId = modelId?.trim(),
            objectLabel = objectLabel?.trim()
        )

    private fun JSONObject.toStringMap(): Map<String, String> {
        val map = mutableMapOf<String, String>()
        val keysIterator = keys()
        while (keysIterator.hasNext()) {
            val key = keysIterator.next()
            val value = opt(key)
            if (value != null && value != JSONObject.NULL) {
                map[key] = value.toString()
            }
        }
        return map
    }

    private object Keys {
        val LegacyScanHistoryRaw = stringPreferencesKey("history_in_areality_scan_history")
    }

    private fun historyKeyFor(normalizedEmail: String): Preferences.Key<String> =
        stringPreferencesKey("history_in_areality_scan_history_${safeAccountSuffix(normalizedEmail)}")

    private fun safeAccountSuffix(normalizedEmail: String): String =
        normalizedEmail.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")

    private companion object {
        const val MAX_ITEMS = 500
        const val DEDUPLICATION_WINDOW_MS = 20_000L
    }
}
