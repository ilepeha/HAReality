package com.heritage.data.assets

import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.MediaAsset
import com.heritage.core.model.MediaAssetType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AssetStoragePolicyTest {
    @Test
    fun prefetchAssetsAreDownloadableButRemoteOnlyAssetsAreNot() {
        val policy = AssetStoragePolicy(quotaBytes = 10_000)

        assertTrue(policy.shouldDownload(asset(DownloadPolicy.Prefetch), offlineModeEnabled = false))
        assertFalse(policy.shouldDownload(asset(DownloadPolicy.RemoteOnly), offlineModeEnabled = true))
    }

    @Test
    fun onDemandAssetsDownloadOnlyWhenOfflineModeIsEnabled() {
        val policy = AssetStoragePolicy(quotaBytes = 10_000)

        assertFalse(policy.shouldDownload(asset(DownloadPolicy.OnDemand), offlineModeEnabled = false))
        assertTrue(policy.shouldDownload(asset(DownloadPolicy.OnDemand), offlineModeEnabled = true))
    }

    private fun asset(downloadPolicy: DownloadPolicy) =
        MediaAsset(
            id = "asset",
            type = MediaAssetType.Audio,
            uri = "https://storage.googleapis.com/heritage-assets/audio.mp3",
            cacheKey = "audio.mp3",
            checksum = null,
            mimeType = "audio/mpeg",
            durationMs = 1_000,
            languageTag = "en-GB",
            downloadPolicy = downloadPolicy
        )
}
