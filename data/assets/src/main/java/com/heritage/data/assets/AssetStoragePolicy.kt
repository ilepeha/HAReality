package com.heritage.data.assets

import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.MediaAsset

class AssetStoragePolicy(
    private val quotaBytes: Long
) {
    fun shouldDownload(asset: MediaAsset, offlineModeEnabled: Boolean): Boolean =
        when (asset.downloadPolicy) {
            DownloadPolicy.Bundled -> false
            DownloadPolicy.RemoteOnly -> false
            DownloadPolicy.Prefetch -> true
            DownloadPolicy.OnDemand -> offlineModeEnabled
        }

    fun isQuotaExceeded(currentBytes: Long): Boolean = currentBytes > quotaBytes
}
