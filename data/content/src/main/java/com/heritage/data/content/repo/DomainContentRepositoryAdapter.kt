package com.heritage.data.content.repo

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.RecognitionRule
import com.heritage.core.model.ReenactmentConfig
import com.heritage.core.model.StoryScene
import com.heritage.data.content.ContentRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.first

@Singleton
class DomainContentRepositoryAdapter @Inject constructor(
    private val contentRepository: ContentRepository
) : DomainContentRepository {
    override suspend fun getTargets(): List<HeritageTarget> =
        contentRepository.observeTargets().first()

    override suspend fun getTarget(targetId: String): HeritageTarget? =
        contentRepository.getTarget(targetId)

    override suspend fun getStoryScene(sceneId: String): StoryScene? =
        contentRepository.getStoryScene(sceneId)

    override suspend fun getDefaultStoryForTarget(targetId: String): StoryScene? =
        contentRepository.getDefaultStoryForTarget(targetId)

    override suspend fun getRecognitionRulesByType(type: String): List<RecognitionRule> =
        contentRepository.getRecognitionRulesByType(type)

    override suspend fun getReenactmentConfig(configId: String): ReenactmentConfig? =
        contentRepository.getReenactmentConfig(configId)
}
