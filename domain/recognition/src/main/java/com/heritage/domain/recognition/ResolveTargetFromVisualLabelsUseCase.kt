package com.heritage.domain.recognition

import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.HeritageTarget
import javax.inject.Inject

data class VisualTargetMatch(
    val target: HeritageTarget,
    val score: Float
)

class ResolveTargetFromVisualLabelsUseCase @Inject constructor(
    private val contentRepository: DomainContentRepository
) {
    suspend operator fun invoke(labels: List<String>): VisualTargetMatch? {
        val normalizedLabels = labels
            .map { it.lowercase().trim() }
            .filter { it.isNotBlank() }
        if (normalizedLabels.isEmpty()) return null

        val targets = contentRepository.getTargets()
        if (targets.isEmpty()) return null

        return targets
            .map { target ->
                val keywords = buildSet {
                    add(target.displayName.lowercase())
                    add(target.subtitle.lowercase())
                    target.tags.forEach { add(it.lowercase()) }
                }
                val tokenKeywords = keywords.flatMap(::splitTokens).toSet()
                val labelTokens = normalizedLabels.flatMap(::splitTokens)
                val tokenMatches = labelTokens.count { tokenKeywords.contains(it) }
                val phraseMatches = normalizedLabels.count { label ->
                    keywords.any { keyword -> label.contains(keyword) || keyword.contains(label) }
                }
                val score = (tokenMatches * 0.2f + phraseMatches * 0.35f).coerceAtMost(1f)
                VisualTargetMatch(target = target, score = score)
            }
            .sortedByDescending { it.score }
            .firstOrNull()
    }

    private fun splitTokens(value: String): List<String> =
        value.split(Regex("[^a-z0-9]+"))
            .map { it.trim() }
            .filter { it.length >= 3 }
}
