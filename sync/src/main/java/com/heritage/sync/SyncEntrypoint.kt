package com.heritage.sync

import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkManager
import com.heritage.core.model.DownloadPolicy
import com.heritage.core.model.MediaAsset
import com.heritage.data.assets.AssetDownloadWorker
import com.heritage.data.content.ContentRepository
import javax.inject.Inject

class SyncEntrypoint @Inject constructor(
    private val workManager: WorkManager,
    private val contentRepository: ContentRepository
) {
    suspend fun prefetchAuthoredAssets() {
        val assets = contentRepository.getMediaAssetsForPolicies(listOf(DownloadPolicy.Prefetch.name))
        val requests = createPrefetchRequests(assets)
        if (requests.isNotEmpty()) {
            workManager
                .beginUniqueWork(PREFETCH_WORK_NAME, ExistingWorkPolicy.KEEP, requests)
                .enqueue()
        }
    }

    companion object {
        const val PREFETCH_WORK_NAME = "heritage_prefetch_assets"

        internal fun createPrefetchRequests(assets: List<MediaAsset>): List<OneTimeWorkRequest> {
            val networkConstraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            return assets.map { asset ->
                OneTimeWorkRequestBuilder<AssetDownloadWorker>()
                    .setInputData(AssetDownloadWorker.inputData(asset))
                    .setConstraints(networkConstraints)
                    .addTag("asset:${asset.id}")
                    .addTag("heritage_prefetch")
                    .build()
            }
        }
    }
}
