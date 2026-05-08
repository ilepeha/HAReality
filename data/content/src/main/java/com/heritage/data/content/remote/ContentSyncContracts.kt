package com.heritage.data.content.remote

data class ContentSyncRevision(
    val revision: Long,
    val targetsJson: String,
    val scenesJson: String,
    val recognitionRulesJson: String,
    val mediaAssetsJson: String
)

sealed interface ContentSyncResult {
    data class Success(val payload: ContentSyncRevision) : ContentSyncResult
    data class Failure(val message: String) : ContentSyncResult
}

interface ContentSyncRemoteDataSource {
    suspend fun fetchLatestRevision(sinceRevision: Long?): ContentSyncResult
}
