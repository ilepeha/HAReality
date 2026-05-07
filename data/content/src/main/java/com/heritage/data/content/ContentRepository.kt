package com.heritage.data.content

import com.heritage.core.model.AppAction
import com.heritage.core.model.ExternalReference
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.MediaAsset
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.ReenactmentConfig
import com.heritage.core.model.StoryScene
import kotlinx.coroutines.flow.Flow

interface ContentRepository {
    fun observeTargets(): Flow<List<HeritageTarget>>
    fun observeTarget(targetId: String): Flow<HeritageTarget?>
    suspend fun getTarget(targetId: String): HeritageTarget?
    suspend fun getStoryScene(sceneId: String): StoryScene?
    suspend fun getDefaultStoryForTarget(targetId: String): StoryScene?
    suspend fun getRecognitionRule(ruleId: String): RecognitionRule?
    suspend fun getRecognitionRulesForTarget(targetId: String): List<RecognitionRule>
    suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule>
    suspend fun getMediaAsset(assetId: String): MediaAsset?
    suspend fun getMediaAssetsForPolicies(policies: List<String>): List<MediaAsset>
    suspend fun getActions(actionIds: List<String>): List<AppAction>
    suspend fun getExternalReference(referenceId: String): ExternalReference?
    suspend fun getReenactmentConfig(configId: String): ReenactmentConfig?
    suspend fun ensureSeeded()
}
