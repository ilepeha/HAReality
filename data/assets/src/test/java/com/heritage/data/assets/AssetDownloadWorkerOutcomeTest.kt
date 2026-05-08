package com.heritage.data.assets

import com.heritage.core.model.AssetAvailability
import org.junit.Assert.assertEquals
import org.junit.Test

class AssetDownloadWorkerOutcomeTest {
    @Test
    fun mapsPermanentFailuresToFailure() {
        assertEquals(
            WorkerOutcome.Failure,
            AssetDownloadWorker.mapAvailabilityToOutcome(AssetAvailability.Failed)
        )
        assertEquals(
            WorkerOutcome.Failure,
            AssetDownloadWorker.mapAvailabilityToOutcome(AssetAvailability.ChecksumMismatch)
        )
    }

    @Test
    fun mapsAvailableOfflineToSuccess() {
        assertEquals(
            WorkerOutcome.Success,
            AssetDownloadWorker.mapAvailabilityToOutcome(AssetAvailability.AvailableOffline)
        )
    }

    @Test
    fun mapsQueuedAndDownloadingToRetry() {
        assertEquals(
            WorkerOutcome.Retry,
            AssetDownloadWorker.mapAvailabilityToOutcome(AssetAvailability.Queued)
        )
        assertEquals(
            WorkerOutcome.Retry,
            AssetDownloadWorker.mapAvailabilityToOutcome(AssetAvailability.Downloading)
        )
    }
}
