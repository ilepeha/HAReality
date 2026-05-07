package com.heritage.data.assets

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import androidx.hilt.work.HiltWorker
import com.heritage.core.model.AssetAvailability
import com.heritage.core.model.AssetCacheState
import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.MediaAsset
import com.heritage.core.model.MediaAssetType
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

interface AssetDownloadRepository {
    val states: Flow<Map<String, AssetCacheState>>
    suspend fun cachedFile(asset: MediaAsset): File?
    suspend fun isAvailableOffline(asset: MediaAsset): Boolean
    suspend fun download(asset: MediaAsset): AssetCacheState
    suspend fun enforceQuota(maxBytes: Long): Long
}

@Singleton
class CdnAssetDownloadRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) : AssetDownloadRepository {
    private val state = MutableStateFlow(readPersistedStates())
    override val states: Flow<Map<String, AssetCacheState>> = state.asStateFlow()

    private val root: File
        get() = File(context.filesDir, "heritage_asset_cache").also { it.mkdirs() }

    override suspend fun cachedFile(asset: MediaAsset): File? {
        if (asset.uri.startsWith("asset:///")) return null
        val file = cacheFileFor(asset) ?: return null
        return file.takeIf { it.exists() && checksumMatches(it, asset.checksum) }
    }

    override suspend fun isAvailableOffline(asset: MediaAsset): Boolean =
        asset.downloadPolicy == DownloadPolicy.Bundled ||
            asset.uri.startsWith("asset:///") ||
            cachedFile(asset) != null

    override suspend fun download(asset: MediaAsset): AssetCacheState {
        if (asset.uri.startsWith("asset:///") || asset.downloadPolicy == DownloadPolicy.Bundled) {
            return update(asset.id, AssetAvailability.AvailableOffline, message = "Bundled asset")
        }
        if (!isAllowedRemoteAssetUri(asset.uri)) {
            return update(asset.id, AssetAvailability.Failed, message = "Asset URI is not in the allowlist")
        }
        if (asset.downloadPolicy == DownloadPolicy.Prefetch && asset.checksum.isNullOrBlank()) {
            return update(
                asset.id,
                AssetAvailability.ChecksumMismatch,
                message = "Prefetch assets require a SHA-256 checksum"
            )
        }

        val destination = cacheFileFor(asset)
            ?: return update(asset.id, AssetAvailability.Failed, message = "Unsafe asset cache key")
        destination.parentFile?.mkdirs()
        val partial = File(destination.absolutePath + ".part")
        var existingBytes = partial.length().takeIf { it > 0 } ?: 0L
        update(asset.id, AssetAvailability.Downloading, bytes = existingBytes)

        var connection: java.net.URLConnection? = null
        return try {
            val activeConnection = URL(asset.uri).openConnection().apply {
                connectTimeout = CONNECT_TIMEOUT_MILLIS
                readTimeout = READ_TIMEOUT_MILLIS
            }
            connection = activeConnection
            val append = prepareConnection(activeConnection, partial, existingBytes).also { shouldAppend ->
                if (!shouldAppend && existingBytes > 0) existingBytes = 0L
            }
            val totalBytes = activeConnection.contentLengthLong
                .takeIf { it > 0 }
                ?.let { length -> if (append) length + existingBytes else length }

            activeConnection.getInputStream().use { input ->
                FileOutputStream(partial, append).buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    var downloaded = existingBytes
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        update(asset.id, AssetAvailability.Downloading, downloaded, totalBytes)
                    }
                }
            }

            if (!checksumMatches(partial, asset.checksum)) {
                partial.delete()
                update(asset.id, AssetAvailability.ChecksumMismatch, message = "Checksum validation failed")
            } else {
                if (destination.exists()) destination.delete()
                check(partial.renameTo(destination)) { "Could not move completed asset into cache" }
                update(asset.id, AssetAvailability.AvailableOffline, bytes = destination.length(), total = destination.length())
            }
        } catch (error: Exception) {
            update(asset.id, AssetAvailability.Failed, bytes = existingBytes, message = error.message)
        } finally {
            (connection as? HttpURLConnection)?.disconnect()
        }
    }

    override suspend fun enforceQuota(maxBytes: Long): Long {
        val files = root.walkTopDown()
            .filter { it.isFile && !it.name.endsWith(".part") && it.name != STATE_FILE_NAME }
            .toList()
            .sortedBy { it.lastModified() }
        var used = files.sumOf { it.length() }
        for (file in files) {
            if (used <= maxBytes) break
            used -= file.length()
            file.delete()
        }
        return used
    }

    private fun update(
        assetId: String,
        availability: AssetAvailability,
        bytes: Long = state.value[assetId]?.bytesDownloaded ?: 0L,
        total: Long? = state.value[assetId]?.totalBytes,
        message: String? = null
    ): AssetCacheState {
        val next = AssetCacheState(
            assetId = assetId,
            availability = availability,
            bytesDownloaded = bytes,
            totalBytes = total,
            retryCount = state.value[assetId]?.retryCount ?: 0,
            message = message
        )
        val updated = state.value + (assetId to next)
        state.value = updated
        persistStates(updated)
        return next
    }

    private fun readPersistedStates(): Map<String, AssetCacheState> =
        runCatching {
            val file = File(root, STATE_FILE_NAME)
            if (!file.exists()) return@runCatching emptyMap()
            val array = JSONArray(file.readText())
            buildMap {
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val assetId = item.optString("assetId").takeIf { it.isNotBlank() } ?: continue
                    val availability = AssetAvailability.entries.firstOrNull {
                        it.name == item.optString("availability")
                    } ?: AssetAvailability.Unknown
                    val total = item.optLong("totalBytes", -1L).takeIf { it >= 0 }
                    put(
                        assetId,
                        AssetCacheState(
                            assetId = assetId,
                            availability = availability,
                            bytesDownloaded = item.optLong("bytesDownloaded", 0L),
                            totalBytes = total,
                            retryCount = item.optInt("retryCount", 0),
                            message = item.optString("message").ifBlank { null }
                        )
                    )
                }
            }
        }.getOrDefault(emptyMap())

    private fun persistStates(states: Map<String, AssetCacheState>) {
        runCatching {
            val array = JSONArray()
            states.values.sortedBy { it.assetId }.forEach { cacheState ->
                array.put(
                    JSONObject()
                        .put("assetId", cacheState.assetId)
                        .put("availability", cacheState.availability.name)
                        .put("bytesDownloaded", cacheState.bytesDownloaded)
                        .put("totalBytes", cacheState.totalBytes ?: -1L)
                        .put("retryCount", cacheState.retryCount)
                        .put("message", cacheState.message)
                )
            }
            val destination = File(root, STATE_FILE_NAME)
            val temp = File(root, "$STATE_FILE_NAME.tmp")
            temp.writeText(array.toString())
            if (destination.exists()) destination.delete()
            check(temp.renameTo(destination)) { "Could not persist asset cache state" }
        }
    }

    private fun checksumMatches(file: File, expectedSha256: String?): Boolean {
        if (expectedSha256.isNullOrBlank()) return true
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }.equals(expectedSha256, ignoreCase = true)
    }

    private fun cacheFileFor(asset: MediaAsset): File? {
        val canonicalRoot = root.canonicalFile
        val file = File(canonicalRoot, asset.cacheKey).canonicalFile
        val rootPath = canonicalRoot.path + File.separator
        return file.takeIf { it.path == canonicalRoot.path || it.path.startsWith(rootPath) }
    }

    private fun prepareConnection(
        connection: java.net.URLConnection,
        partial: File,
        existingBytes: Long
    ): Boolean {
        if (connection !is HttpURLConnection) {
            if (existingBytes > 0) partial.delete()
            return false
        }

        if (existingBytes > 0) connection.setRequestProperty("Range", "bytes=$existingBytes-")
        connection.connect()
        val responseCode = connection.responseCode
        if (responseCode >= 400) error("CDN returned HTTP $responseCode")
        return when {
            existingBytes <= 0 -> false
            responseCode == HttpURLConnection.HTTP_PARTIAL -> true
            responseCode == HttpURLConnection.HTTP_OK -> {
                partial.delete()
                false
            }
            else -> error("Unexpected resume response HTTP $responseCode")
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MILLIS = 15_000
        const val READ_TIMEOUT_MILLIS = 30_000
        const val STATE_FILE_NAME = ".asset_cache_state.json"
        private val AllowedRemoteHosts = setOf(
            "cdn.example.org",
            "storage.googleapis.com",
            "firebasestorage.googleapis.com"
        )
    }

    private fun isAllowedRemoteAssetUri(raw: String): Boolean {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase().orEmpty()
        if (host.isBlank()) return false
        return host in AllowedRemoteHosts
    }
}

@HiltWorker
class AssetDownloadWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParameters: WorkerParameters,
    private val repository: AssetDownloadRepository
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result {
        val asset = inputData.toMediaAsset() ?: return Result.failure()
        setProgress(asset.progressData(AssetAvailability.Downloading))
        val result = repository.download(asset)
        setProgress(asset.progressData(result.availability, result.message))
        return when (result.availability) {
            AssetAvailability.AvailableOffline -> Result.success()
            AssetAvailability.ChecksumMismatch -> Result.failure()
            else -> Result.retry()
        }
    }

    companion object {
        const val KEY_ID = "asset_id"
        const val KEY_TYPE = "asset_type"
        const val KEY_URI = "asset_uri"
        const val KEY_CACHE_KEY = "asset_cache_key"
        const val KEY_CHECKSUM = "asset_checksum"
        const val KEY_MIME = "asset_mime"
        const val KEY_DURATION = "asset_duration"
        const val KEY_LANGUAGE = "asset_language"
        const val KEY_POLICY = "asset_policy"
        const val KEY_AVAILABILITY = "asset_availability"
        const val KEY_MESSAGE = "asset_message"

        fun inputData(asset: MediaAsset): Data =
            Data.Builder()
                .putString(KEY_ID, asset.id)
                .putString(KEY_TYPE, asset.type.name)
                .putString(KEY_URI, asset.uri)
                .putString(KEY_CACHE_KEY, asset.cacheKey)
                .putString(KEY_CHECKSUM, asset.checksum)
                .putString(KEY_MIME, asset.mimeType)
                .putLong(KEY_DURATION, asset.durationMs ?: -1L)
                .putString(KEY_LANGUAGE, asset.languageTag)
                .putString(KEY_POLICY, asset.downloadPolicy.name)
                .build()

        private fun Data.toMediaAsset(): MediaAsset? {
            val id = getString(KEY_ID) ?: return null
            val type = getString(KEY_TYPE) ?: return null
            val uri = getString(KEY_URI) ?: return null
            val cacheKey = getString(KEY_CACHE_KEY) ?: return null
            val mime = getString(KEY_MIME) ?: return null
            val language = getString(KEY_LANGUAGE) ?: "en-GB"
            val policy = getString(KEY_POLICY) ?: DownloadPolicy.OnDemand.name
            val duration = getLong(KEY_DURATION, -1L).takeIf { it >= 0 }
            return MediaAsset(
                id = id,
                type = MediaAssetType.valueOf(type),
                uri = uri,
                cacheKey = cacheKey,
                checksum = getString(KEY_CHECKSUM),
                mimeType = mime,
                durationMs = duration,
                languageTag = language,
                downloadPolicy = DownloadPolicy.valueOf(policy)
            )
        }

        private fun MediaAsset.progressData(availability: AssetAvailability, message: String? = null): Data =
            workDataOf(
                KEY_ID to id,
                KEY_AVAILABILITY to availability.name,
                KEY_MESSAGE to message
            )
    }
}
