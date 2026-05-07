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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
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
        if (asset.checksum.isNullOrBlank()) {
            return update(
                asset.id,
                AssetAvailability.ChecksumMismatch,
                message = "Remote assets require a SHA-256 checksum"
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
            withContext(Dispatchers.IO) {
                val prepared = openValidatedConnection(asset.uri, partial, existingBytes)
                val activeConnection = prepared.connection
                connection = activeConnection
                val append = prepared.append.also { shouldAppend ->
                    if (!shouldAppend && existingBytes > 0) existingBytes = 0L
                }
                val totalBytes = activeConnection.contentLengthLong
                    .takeIf { it > 0 }
                    ?.let { length -> if (append) length + existingBytes else length }
                if ((totalBytes ?: 0L) > MAX_ASSET_BYTES) {
                    partial.delete()
                    error("Asset exceeds max allowed size")
                }

                activeConnection.getInputStream().buffered().use { input ->
                    FileOutputStream(partial, append).buffered().use { output ->
                        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                        var downloaded = existingBytes
                        var lastPersistedBytes = existingBytes
                        var lastPersistedAt = System.currentTimeMillis()
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            output.write(buffer, 0, read)
                            downloaded += read
                            if (downloaded > MAX_ASSET_BYTES) {
                                partial.delete()
                                error("Asset exceeds max allowed size")
                            }
                            val now = System.currentTimeMillis()
                            val shouldPersist = downloaded - lastPersistedBytes >= PROGRESS_PERSIST_INTERVAL_BYTES ||
                                now - lastPersistedAt >= PROGRESS_PERSIST_INTERVAL_MILLIS
                            update(
                                asset.id,
                                AssetAvailability.Downloading,
                                downloaded,
                                totalBytes,
                                persist = shouldPersist
                            )
                            if (shouldPersist) {
                                lastPersistedBytes = downloaded
                                lastPersistedAt = now
                            }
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
            }
        } catch (error: Exception) {
            val safeMessage = error::class.simpleName ?: "Download failed"
            update(asset.id, AssetAvailability.Failed, bytes = existingBytes, message = safeMessage)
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
        message: String? = null,
        persist: Boolean = true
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
        if (persist) persistStates(updated)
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
        connection: HttpURLConnection,
        partial: File,
        existingBytes: Long,
        responseCode: Int
    ): Boolean {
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

    private fun openValidatedConnection(rawUri: String, partial: File, existingBytes: Long): PreparedConnection {
        var currentUrl = URL(rawUri)
        var redirects = 0
        while (true) {
            require(isAllowedRemoteHost(currentUrl.host)) {
                "Asset redirect target is not in the allowlist"
            }
            val http = (currentUrl.openConnection() as? HttpURLConnection)?.apply {
                connectTimeout = CONNECT_TIMEOUT_MILLIS
                readTimeout = READ_TIMEOUT_MILLIS
                instanceFollowRedirects = false
                if (existingBytes > 0) setRequestProperty("Range", "bytes=$existingBytes-")
            } ?: error("Only HTTP(S) connections are supported")

            http.connect()
            val responseCode = http.responseCode
            val redirect = responseCode in HttpURLConnection.HTTP_MULT_CHOICE..HttpURLConnection.HTTP_SEE_OTHER ||
                responseCode == 307 ||
                responseCode == 308
            if (redirect) {
                if (redirects >= MAX_REDIRECTS) {
                    http.disconnect()
                    error("Too many redirects while downloading asset")
                }
                val location = http.getHeaderField("Location")
                http.disconnect()
                if (location.isNullOrBlank()) error("Redirect response missing Location header")
                currentUrl = URL(currentUrl, location)
                redirects += 1
                continue
            }
            val append = prepareConnection(http, partial, existingBytes, responseCode)
            return PreparedConnection(connection = http, append = append)
        }
    }

    private companion object {
        const val CONNECT_TIMEOUT_MILLIS = 15_000
        const val READ_TIMEOUT_MILLIS = 30_000
        const val STATE_FILE_NAME = ".asset_cache_state.json"
        const val PROGRESS_PERSIST_INTERVAL_BYTES = 256 * 1024L
        const val PROGRESS_PERSIST_INTERVAL_MILLIS = 1_000L
        const val MAX_REDIRECTS = 5
        const val MAX_ASSET_BYTES = 200L * 1024L * 1024L
        private val AllowedRemoteHosts = setOf(
            "storage.googleapis.com",
            "firebasestorage.googleapis.com"
        )
    }

    private fun isAllowedRemoteAssetUri(raw: String): Boolean {
        val uri = runCatching { URI(raw.trim()) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase().orEmpty()
        if (host.isBlank()) return false
        return isAllowedRemoteHost(host)
    }

    private fun isAllowedRemoteHost(host: String): Boolean = host.lowercase() in AllowedRemoteHosts

    private data class PreparedConnection(
        val connection: HttpURLConnection,
        val append: Boolean
    )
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
        return when (mapAvailabilityToOutcome(result.availability)) {
            WorkerOutcome.Success -> Result.success()
            WorkerOutcome.Failure -> Result.failure()
            WorkerOutcome.Retry -> Result.retry()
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

        internal fun mapAvailabilityToOutcome(availability: AssetAvailability): WorkerOutcome =
            when (availability) {
                AssetAvailability.AvailableOffline -> WorkerOutcome.Success
                AssetAvailability.Downloading, AssetAvailability.Queued -> WorkerOutcome.Retry
                AssetAvailability.Unknown,
                AssetAvailability.RemoteOnly,
                AssetAvailability.ChecksumMismatch,
                AssetAvailability.Failed,
                AssetAvailability.Evicted -> WorkerOutcome.Failure
            }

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

internal enum class WorkerOutcome {
    Success,
    Failure,
    Retry
}
