package com.heritage.domain.recognition

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.RecognitionRuleType
import com.heritage.core.model.RecognitionSignal
import javax.inject.Inject

class ResolveTargetUseCase @Inject constructor(
    private val contentRepository: DomainContentRepository
) {
    suspend operator fun invoke(signal: RecognitionSignal): HeritageTarget? =
        when (signal) {
            is RecognitionSignal.AugmentedImageMatched -> resolveAugmentedImage(signal)
            is RecognitionSignal.QrCodeMatched -> resolveQrCode(signal)
            is RecognitionSignal.ManualTargetSelected -> contentRepository.getTarget(signal.targetId)
            is RecognitionSignal.PlanePlacementRequested -> contentRepository.getTarget(signal.targetId)
            is RecognitionSignal.GeospatialTargetResolved -> contentRepository.getTarget(signal.targetId)
        }

    suspend fun byTargetId(targetId: String): HeritageTarget? =
        contentRepository.getTarget(targetId)

    private suspend fun resolveAugmentedImage(
        signal: RecognitionSignal.AugmentedImageMatched
    ): HeritageTarget? {
        val rule = contentRepository
            .getRecognitionRulesByType(RecognitionRuleType.AugmentedImage.name)
            .firstOrNull { rule ->
                val image = rule.augmentedImageRule ?: return@firstOrNull false
                image.imageDatabaseKey == signal.imageDatabaseKey &&
                    image.referenceImageName == signal.referenceImageName &&
                    signal.qualityScore >= image.minimumQualityScore
            } ?: return null

        return contentRepository.getTarget(rule.targetId)
    }

    private suspend fun resolveQrCode(
        signal: RecognitionSignal.QrCodeMatched
    ): HeritageTarget? {
        val rule = contentRepository
            .getRecognitionRulesByType(RecognitionRuleType.QrCode.name)
            .firstOrNull { it.qrCodeRule?.codeValue == signal.codeValue } ?: return null

        return contentRepository.getTarget(rule.targetId)
    }
}
