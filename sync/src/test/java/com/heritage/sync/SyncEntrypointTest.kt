package com.heritage.sync

import androidx.work.NetworkType
import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.MediaAsset
import com.heritage.core.model.MediaAssetType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SyncEntrypointTest {
    @Test
    fun createPrefetchRequestsBuildsExpectedConstraintsAndTags() {
        val requests = SyncEntrypoint.createPrefetchRequests(
            listOf(
                MediaAsset(
                    id = "asset_1",
                    type = MediaAssetType.Audio,
                    uri = "https://storage.googleapis.com/heritage-assets/audio.mp3",
                    cacheKey = "audio.mp3",
                    checksum = "abc123",
                    mimeType = "audio/mpeg",
                    durationMs = null,
                    languageTag = "en-GB",
                    downloadPolicy = DownloadPolicy.Prefetch
                )
            )
        )

        assertEquals(1, requests.size)
        val request = requests.single()
        assertTrue(request.tags.contains("heritage_prefetch"))
        assertTrue(request.tags.contains("asset:asset_1"))
        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
    }
}
