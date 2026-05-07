package com.heritage.feature.arviewer.di

import android.content.Context
import com.heritage.core.ar.ArCoreEngine
import com.heritage.core.ar.ArEngine
import com.heritage.core.ar.ArModelService
import com.heritage.core.ar.ArPlacementService
import com.heritage.core.ar.ArSessionService
import com.heritage.core.ar.DefaultArModelService
import com.heritage.core.ar.DefaultArPlacementService
import com.heritage.core.ar.DefaultArSessionService
import com.heritage.core.media.AudioPlayer
import com.heritage.core.media.Media3AudioGuidePlayer
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ArViewerModule {
    @Provides
    @Singleton
    fun provideArEngine(@ApplicationContext context: Context): ArEngine =
        ArCoreEngine(appContext = context)

    @Provides
    @Singleton
    fun provideArSessionService(arEngine: ArEngine): ArSessionService =
        DefaultArSessionService(arEngine)

    @Provides
    @Singleton
    fun provideArModelService(): ArModelService = DefaultArModelService()

    @Provides
    @Singleton
    fun provideArPlacementService(arEngine: ArEngine): ArPlacementService =
        DefaultArPlacementService(arEngine)

    @Provides
    fun provideAudioGuidePlayer(@ApplicationContext context: Context): AudioPlayer =
        Media3AudioGuidePlayer(context)
}
