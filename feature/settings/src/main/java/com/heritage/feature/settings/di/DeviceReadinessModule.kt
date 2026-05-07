package com.heritage.feature.settings.di

import android.content.Context
import com.heritage.core.ar.AndroidArReadinessChecker
import com.heritage.core.ar.ArReadinessChecker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DeviceReadinessModule {
    @Provides
    @Singleton
    fun provideArReadinessChecker(
        @ApplicationContext context: Context
    ): ArReadinessChecker = AndroidArReadinessChecker(context)
}
