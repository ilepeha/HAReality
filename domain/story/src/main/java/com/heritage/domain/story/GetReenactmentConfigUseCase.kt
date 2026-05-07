package com.heritage.domain.story

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.ReenactmentConfig
import com.heritage.core.model.ReenactmentTimelineStep
import javax.inject.Inject

class GetReenactmentConfigUseCase @Inject constructor(
    private val repository: DomainContentRepository
) {
    suspend operator fun invoke(configId: String): ReenactmentConfig? =
        repository.getReenactmentConfig(configId)
}

class ParseReenactmentTimelineUseCase @Inject constructor() {
    operator fun invoke(config: ReenactmentConfig): List<ReenactmentTimelineStep> =
        config.timelineSteps.mapIndexed { index, raw ->
            val parts = raw.split(":", limit = 4)
            if (parts.size == 4) {
                ReenactmentTimelineStep(
                    id = "step_$index",
                    offsetMs = parts[0].toLongOrNull() ?: 0L,
                    animationClipId = parts[1].ifBlank { null },
                    narrationAssetId = parts[2].ifBlank { null },
                    caption = parts[3]
                )
            } else {
                ReenactmentTimelineStep(
                    id = raw,
                    offsetMs = index * 30_000L,
                    animationClipId = raw,
                    narrationAssetId = null,
                    caption = raw.replace('_', ' ')
                )
            }
        }
}
