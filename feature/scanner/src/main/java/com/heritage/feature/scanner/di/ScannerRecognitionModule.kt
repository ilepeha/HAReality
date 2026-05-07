package com.heritage.feature.scanner.di

import com.heritage.domain.recognition.VisionRecognitionProvider
import com.heritage.domain.recognition.CameraRecognitionThresholds
import com.heritage.domain.recognition.LocalLabelVisionRecognitionProvider
import com.heritage.feature.scanner.BuildConfig
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent

@Module
@InstallIn(ViewModelComponent::class)
abstract class ScannerRecognitionModule {
    @Binds
    abstract fun bindVisionRecognitionProvider(
        implementation: LocalLabelVisionRecognitionProvider
    ): VisionRecognitionProvider

    companion object {
        @Provides
        fun provideCameraRecognitionThresholds(): CameraRecognitionThresholds =
            CameraRecognitionThresholds(
                strongMatchThreshold = BuildConfig.CAMERA_RECOGNITION_STRONG_THRESHOLD.toFloat(),
                softMatchThreshold = BuildConfig.CAMERA_RECOGNITION_SOFT_THRESHOLD.toFloat()
            )
    }
}
