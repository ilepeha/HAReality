package com.heritage.app

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.heritage.core.common.LogcatObservabilitySink
import com.heritage.core.common.Observability
import com.heritage.sync.SyncEntrypoint
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class HeritageApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var syncEntrypoint: SyncEntrypoint

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        Observability.sink = LogcatObservabilitySink()
        appScope.launch {
            runCatching { syncEntrypoint.prefetchAuthoredAssets() }
                .onFailure { error ->
                    Log.e(TAG, "Failed to schedule authored asset prefetch", error)
                }
        }
    }

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    private companion object {
        const val TAG = "HeritageApp"
    }
}
