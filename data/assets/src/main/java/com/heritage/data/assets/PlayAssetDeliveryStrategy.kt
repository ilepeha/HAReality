package com.heritage.data.assets

interface PlayAssetDeliveryStrategy {
    fun isEnabledForLargePacks(): Boolean
    suspend fun requestPack(packName: String): Boolean
}

class DisabledPlayAssetDeliveryStrategy : PlayAssetDeliveryStrategy {
    override fun isEnabledForLargePacks(): Boolean = false
    override suspend fun requestPack(packName: String): Boolean = false
}
