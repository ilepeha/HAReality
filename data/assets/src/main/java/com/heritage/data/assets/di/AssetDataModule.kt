package com.heritage.data.assets.di

import com.heritage.data.assets.AssetDownloadRepository
import com.heritage.data.assets.CdnAssetDownloadRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AssetDataModule {
    @Binds
    @Singleton
    abstract fun bindAssetDownloadRepository(
        repository: CdnAssetDownloadRepository
    ): AssetDownloadRepository
}
