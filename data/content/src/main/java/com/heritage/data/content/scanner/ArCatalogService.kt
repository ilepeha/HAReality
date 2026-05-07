package com.heritage.data.content.scanner

import com.heritage.core.model.ArCatalogItem

interface ArCatalogService {
    suspend fun getArCatalogItems(): List<ArCatalogItem>
    suspend fun getArCatalogItemById(id: String): ArCatalogItem?
    fun validateArCatalogItem(item: ArCatalogItem): Boolean
}
