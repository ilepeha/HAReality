package com.heritage.data.content.scanner

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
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
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject

@Singleton
class LocalScanHistoryService @Inject constructor(
    @ApplicationContext context: Context,
    private val userPreferencesRepository: UserPreferencesRepository
) : ScanHistoryService {
    private val appContext = context.applicationContext
    private val revision = MutableStateFlow(0)
    private val secureHistoryPrefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(appContext)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            appContext,
            SECURE_SCAN_HISTORY_STORE,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }
    private val legacyDataStore: DataStore<Preferences> =
        PreferenceDataStoreFactory.create {
            appContext.preferencesDataStoreFile("scan_history_store")
        }

    override val scanHistoryItems: Flow<List<ScanHistoryItem>> = combine(
        userPreferencesRepository.preferences,
        revision
    ) { userPreferences, _ ->
        val normalizedEmail = userPreferences.accountEmail
            ?.let(LocalAuthRules::normalizeEmail)
            ?.takeIf { it.isNotBlank() }
        if (normalizedEmail == null) {
            emptyList()
        } else {
            decodeScanHistory(readOrMigrateRawHistory(normalizedEmail))
                .sortedByDescending { it.scannedAt }
        }
    }

    override suspend fun addScanHistoryItem(item: ScanHistoryItem) {
        runCatching {
            val normalizedEmail = currentAccountEmail() ?: return@runCatching
            val key = historyKeyFor(normalizedEmail)
            val current = decodeScanHistory(readOrMigrateRawHistory(normalizedEmail))
            val normalized = item.normalizeForStorage()
            if (isDuplicateRecentScan(normalized, current, DEDUPLICATION_WINDOW_MS)) return@runCatching
            val updated = (listOf(normalized) + current)
                .sortedByDescending { it.scannedAt }
                .take(MAX_ITEMS)
            secureHistoryPrefs.edit().putString(key, encodeScanHistory(updated)).apply()
            revision.value += 1
        }
    }

    override suspend fun getScanHistoryItems(): List<ScanHistoryItem> =
        runCatching {
            val normalizedEmail = currentAccountEmail() ?: return@runCatching emptyList()
            decodeScanHistory(readOrMigrateRawHistory(normalizedEmail))
                .sortedByDescending { it.scannedAt }
        }.getOrDefault(emptyList())

    override suspend fun getScanHistoryItemById(id: String): ScanHistoryItem? =
        getScanHistoryItems().firstOrNull { it.id == id }

    override suspend fun clearScanHistory() {
        runCatching {
            val normalizedEmail = currentAccountEmail() ?: return@runCatching
            secureHistoryPrefs.edit()
                .remove(historyKeyFor(normalizedEmail))
                .apply()
            clearLegacyHistory(normalizedEmail)
            revision.value += 1
        }
    }

    override suspend fun removeScanHistoryItem(id: String) {
        runCatching {
            val normalizedEmail = currentAccountEmail() ?: return@runCatching
            val key = historyKeyFor(normalizedEmail)
            val updated = decodeScanHistory(readOrMigrateRawHistory(normalizedEmail)).filterNot { it.id == id }
            secureHistoryPrefs.edit()
                .putString(key, encodeScanHistory(updated))
                .apply()
            revision.value += 1
        }
    }

    override suspend fun updateScanHistoryItem(id: String, updates: ScanHistoryItem) {
        runCatching {
            val normalizedEmail = currentAccountEmail() ?: return@runCatching
            val key = historyKeyFor(normalizedEmail)
            val updatedItems = decodeScanHistory(readOrMigrateRawHistory(normalizedEmail)).map { existing ->
                if (existing.id == id) updates.copy(id = id).normalizeForStorage() else existing
            }
            secureHistoryPrefs.edit()
                .putString(key, encodeScanHistory(updatedItems))
                .apply()
            revision.value += 1
        }
    }

    private suspend fun currentAccountEmail(): String? =
        userPreferencesRepository.currentAccountEmail()
            ?.let(LocalAuthRules::normalizeEmail)
            ?.takeIf { it.isNotBlank() }

    private suspend fun readOrMigrateRawHistory(normalizedEmail: String): String {
        val key = historyKeyFor(normalizedEmail)
        secureHistoryPrefs.getString(key, null)?.let { return it }

        val legacyPrefs = legacyDataStore.data.first()
        val migrated = legacyPrefs[legacyHistoryKeyFor(normalizedEmail)] ?: legacyPrefs[Keys.LegacyScanHistoryRaw]
        if (!migrated.isNullOrBlank()) {
            secureHistoryPrefs.edit().putString(key, migrated).apply()
            clearLegacyHistory(normalizedEmail)
            revision.value += 1
            return migrated
        }
        return ""
    }

    private suspend fun clearLegacyHistory(normalizedEmail: String) {
        legacyDataStore.edit { prefs ->
            prefs.remove(legacyHistoryKeyFor(normalizedEmail))
            prefs.remove(Keys.LegacyScanHistoryRaw)
        }
    }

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

    private fun historyKeyFor(normalizedEmail: String): String =
        "history_in_areality_scan_history_${safeAccountSuffix(normalizedEmail)}"

    private fun legacyHistoryKeyFor(normalizedEmail: String): Preferences.Key<String> =
        stringPreferencesKey(historyKeyFor(normalizedEmail))

    private fun safeAccountSuffix(normalizedEmail: String): String =
        normalizedEmail.map { if (it.isLetterOrDigit()) it else '_' }.joinToString("")

    private companion object {
        const val MAX_ITEMS = 500
        const val DEDUPLICATION_WINDOW_MS = 20_000L
        const val SECURE_SCAN_HISTORY_STORE = "heritage_secure_scan_history"
    }
}
