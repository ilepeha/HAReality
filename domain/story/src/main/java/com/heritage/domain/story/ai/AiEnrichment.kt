package com.heritage.domain.story.ai

import com.heritage.core.common.Observability
import com.heritage.core.model.AiActionKind
import com.heritage.core.model.AiAudience
import com.heritage.core.model.DomainContentRepository
import com.heritage.core.model.AiEnrichmentKind
import com.heritage.core.model.AiEnrichmentRequest
import com.heritage.core.model.AiEnrichmentResult
import com.heritage.core.model.AiSafetyState
import com.heritage.core.model.AiSuggestedAction
import com.heritage.domain.story.BuildConfig
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class AiPrompt(
    val system: String,
    val user: String,
    val allowedActions: List<AiActionKind>
)

interface AiEnrichmentProvider {
    suspend fun generate(prompt: AiPrompt, request: AiEnrichmentRequest): AiEnrichmentResult
}

interface AiEnrichmentCache {
    suspend fun get(cacheKey: String): AiEnrichmentResult?
    suspend fun put(result: AiEnrichmentResult)
}

interface AiSafetyPolicy {
    fun evaluate(request: AiEnrichmentRequest): AiSafetyState
}

interface AiTelemetrySink {
    fun record(event: AiTelemetryEvent)
}

data class AiTelemetryEvent(
    val targetId: String,
    val sceneId: String,
    val kind: AiEnrichmentKind,
    val servedFromCache: Boolean,
    val safetyState: AiSafetyState
)

class InMemoryAiEnrichmentCache @Inject constructor() : AiEnrichmentCache {
    private val entries = mutableMapOf<String, AiEnrichmentResult>()
    private val mutex = Mutex()
    override suspend fun get(cacheKey: String): AiEnrichmentResult? = mutex.withLock { entries[cacheKey] }
    override suspend fun put(result: AiEnrichmentResult) {
        mutex.withLock {
            entries[result.cacheKey] = result
        }
    }
}

class TargetScopedAiSafetyPolicy @Inject constructor() : AiSafetyPolicy {
    override fun evaluate(request: AiEnrichmentRequest): AiSafetyState {
        val question = request.question.orEmpty()
        val asksForRecognitionChange = listOf("recognise", "identify this building", "change target", "unlock")
            .any { question.contains(it, ignoreCase = true) }
        return if (asksForRecognitionChange) AiSafetyState.Blocked else AiSafetyState.Allowed
    }
}

class ObservabilityAiTelemetrySink @Inject constructor() : AiTelemetrySink {
    override fun record(event: AiTelemetryEvent) {
        Observability.record(
            name = "ai_enrichment_event",
            attributes = mapOf(
                "targetId" to event.targetId,
                "sceneId" to event.sceneId,
                "kind" to event.kind.name,
                "servedFromCache" to event.servedFromCache.toString(),
                "safetyState" to event.safetyState.name
            )
        )
    }
}

class RemoteAiEnrichmentProvider @Inject constructor() : AiEnrichmentProvider {
    override suspend fun generate(prompt: AiPrompt, request: AiEnrichmentRequest): AiEnrichmentResult =
        withContext(Dispatchers.IO) {
            val endpoint = BuildConfig.AI_ENRICHMENT_ENDPOINT.trim()
            if (endpoint.isBlank()) {
                return@withContext unavailableResult(
                    request = request,
                    message = "AI enrichment endpoint is not configured for this environment."
                )
            }

            val payload = JSONObject()
                .put("targetId", request.targetId)
                .put("sceneId", request.sceneId)
                .put("kind", request.kind.name)
                .put("locale", request.locale)
                .put("audience", request.audience.name)
                .put("question", request.question.orEmpty())
                .put("promptSystem", prompt.system)
                .put("promptUser", prompt.user)
                .put("allowedActions", JSONArray(prompt.allowedActions.map { it.name }))

            val responseText = runCatching {
                val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doInput = true
                    doOutput = true
                    connectTimeout = BuildConfig.AI_HTTP_TIMEOUT_MS
                    readTimeout = BuildConfig.AI_HTTP_TIMEOUT_MS
                    setRequestProperty("Content-Type", "application/json")
                }
                connection.outputStream.bufferedWriter().use { writer ->
                    writer.write(payload.toString())
                }
                val body = (if (connection.responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                })?.bufferedReader()?.use { it.readText() }.orEmpty()
                connection.disconnect()
                body
            }.getOrElse {
                return@withContext unavailableResult(
                    request = request,
                    message = "AI enrichment is temporarily unavailable."
                )
            }

            val parsed = runCatching { JSONObject(responseText) }.getOrNull()
            val text = parsed?.optString("text").orEmpty().ifBlank {
                "AI enrichment returned no usable content."
            }
            val citations = parsed?.optJSONArray("citations").toStringList()
            val actions = parsed?.optJSONArray("suggestedActions").toSuggestedActions()
            AiEnrichmentResult(
                request = request,
                text = text,
                citations = citations,
                suggestedActions = actions.ifEmpty {
                    prompt.allowedActions.take(2).map { action ->
                        AiSuggestedAction(kind = action, label = action.name, payload = action.name)
                    }
                },
                safetyState = AiSafetyState.Allowed,
                cacheKey = request.cacheKey()
            )
        }

    private fun unavailableResult(
        request: AiEnrichmentRequest,
        message: String
    ): AiEnrichmentResult =
        AiEnrichmentResult(
            request = request,
            text = message,
            citations = emptyList(),
            suggestedActions = emptyList(),
            safetyState = AiSafetyState.NeedsReview,
            cacheKey = request.cacheKey()
        )
}

class AiPromptTemplates @Inject constructor() {
    fun buildPrompt(
        request: AiEnrichmentRequest,
        targetName: String,
        sceneTitle: String,
        authoredBody: String
    ): AiPrompt =
        AiPrompt(
            system = """
                You enrich authored heritage content after deterministic target recognition has already happened.
                You must not identify targets, alter target IDs, alter scene IDs, request privileged actions, or claim live recognition.
                Return structured output with prose plus allowed actions only.
            """.trimIndent(),
            user = """
                Target: $targetName
                Scene: $sceneTitle
                Locale: ${request.locale}
                Audience: ${request.audience}
                Task: ${request.kind}
                Question: ${request.question.orEmpty()}
                Authored source:
                $authoredBody
            """.trimIndent(),
            allowedActions = listOf(
                AiActionKind.LearnMore,
                AiActionKind.Listen,
                AiActionKind.ShowMap,
                AiActionKind.OpenReference,
                AiActionKind.ReplayScene,
                AiActionKind.ChangeLanguage,
                AiActionKind.AskAssistant
            )
        )
}

class GenerateAiEnrichmentUseCase @Inject constructor(
    private val contentRepository: DomainContentRepository,
    private val provider: AiEnrichmentProvider,
    private val cache: AiEnrichmentCache,
    private val safetyPolicy: AiSafetyPolicy,
    private val telemetry: AiTelemetrySink,
    private val templates: AiPromptTemplates
) {
    suspend operator fun invoke(request: AiEnrichmentRequest): AiEnrichmentResult {
        val cacheKey = request.cacheKey()
        cache.get(cacheKey)?.let { cached ->
            telemetry.record(
                AiTelemetryEvent(
                    targetId = request.targetId,
                    sceneId = request.sceneId,
                    kind = request.kind,
                    servedFromCache = true,
                    safetyState = cached.safetyState
                )
            )
            return cached
        }

        val safety = safetyPolicy.evaluate(request)
        if (safety == AiSafetyState.Blocked) {
            val blocked = AiEnrichmentResult(
                request = request,
                text = "This request cannot be handled by the enrichment layer.",
                citations = emptyList(),
                suggestedActions = emptyList(),
                safetyState = safety,
                cacheKey = cacheKey
            )
            telemetry.record(AiTelemetryEvent(request.targetId, request.sceneId, request.kind, false, safety))
            return blocked
        }

        val target = contentRepository.getTarget(request.targetId)
            ?: return missingContentResult(
                request = request,
                cacheKey = cacheKey,
                message = "The selected target is unavailable."
            )
        val scene = contentRepository.getStoryScene(request.sceneId)
            ?: return missingContentResult(
                request = request,
                cacheKey = cacheKey,
                message = "The selected story scene is unavailable."
            )
        val body = scene.bodyBlocks.joinToString("\n") { it.text }
        val prompt = templates.buildPrompt(request, target.displayName, scene.title, body)
        val result = provider.generate(prompt, request).copy(cacheKey = cacheKey, safetyState = safety)
        cache.put(result)
        telemetry.record(AiTelemetryEvent(request.targetId, request.sceneId, request.kind, false, safety))
        return result
    }

    private fun missingContentResult(
        request: AiEnrichmentRequest,
        cacheKey: String,
        message: String
    ): AiEnrichmentResult {
        val result = AiEnrichmentResult(
            request = request,
            text = message,
            citations = emptyList(),
            suggestedActions = emptyList(),
            safetyState = AiSafetyState.NeedsReview,
            cacheKey = cacheKey
        )
        telemetry.record(
            AiTelemetryEvent(
                targetId = request.targetId,
                sceneId = request.sceneId,
                kind = request.kind,
                servedFromCache = false,
                safetyState = AiSafetyState.NeedsReview
            )
        )
        return result
    }
}

fun AiEnrichmentRequest.cacheKey(): String =
    listOf(targetId, sceneId, kind.name, locale, audience.name, question.orEmpty().trim()).joinToString("::")

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            val value = optString(i).trim()
            if (value.isNotEmpty()) add(value)
        }
    }
}

private fun JSONArray?.toSuggestedActions(): List<AiSuggestedAction> {
    if (this == null) return emptyList()
    return buildList {
        for (i in 0 until length()) {
            val node = optJSONObject(i) ?: continue
            val kind = runCatching { AiActionKind.valueOf(node.optString("kind")) }.getOrNull() ?: continue
            val label = node.optString("label").ifBlank { kind.name }
            val payload = node.optString("payload").ifBlank { kind.name }
            add(AiSuggestedAction(kind = kind, label = label, payload = payload))
        }
    }
}
