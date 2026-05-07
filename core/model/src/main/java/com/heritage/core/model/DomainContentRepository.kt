package com.heritage.core.model

interface DomainContentRepository {
    suspend fun getTargets(): List<HeritageTarget>
    suspend fun getTarget(targetId: String): HeritageTarget?
    suspend fun getStoryScene(sceneId: String): StoryScene?
    suspend fun getDefaultStoryForTarget(targetId: String): StoryScene?
    suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule>
    suspend fun getReenactmentConfig(configId: String): ReenactmentConfig?
}
