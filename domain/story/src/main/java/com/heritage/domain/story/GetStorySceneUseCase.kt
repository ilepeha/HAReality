package com.heritage.domain.story

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.StoryScene
import javax.inject.Inject

class GetStorySceneUseCase @Inject constructor(
    private val repository: DomainContentRepository
) {
    suspend operator fun invoke(sceneId: String): StoryScene? =
        repository.getStoryScene(sceneId)

    suspend fun forTarget(targetId: String): StoryScene? =
        repository.getDefaultStoryForTarget(targetId)
}
