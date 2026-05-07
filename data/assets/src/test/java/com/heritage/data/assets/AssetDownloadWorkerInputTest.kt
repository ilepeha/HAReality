package com.heritage.data.assets

import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.MediaAsset
import com.heritage.core.model.MediaAssetType
import org.junit.Assert.assertEquals
import org.junit.Test

class AssetDownloadWorkerInputTest {
    @Test
    fun writesStableWorkerInputKeys() {
        val input = AssetDownloadWorker.inputData(
            MediaAsset(
                id = "audio",
                type = MediaAssetType.Audio,
                uri = "https://storage.googleapis.com/heritage-assets/audio.mp3",
                cacheKey = "audio.mp3",
                checksum = "abc",
                mimeType = "audio/mpeg",
                durationMs = 2_000,
                languageTag = "en-GB",
                downloadPolicy = DownloadPolicy.Prefetch
            )
        )

        assertEquals("audio", input.getString(AssetDownloadWorker.KEY_ID))
        assertEquals("Prefetch", input.getString(AssetDownloadWorker.KEY_POLICY))
    }
}
