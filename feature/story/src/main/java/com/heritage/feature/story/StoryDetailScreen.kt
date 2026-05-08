package com.heritage.feature.story

import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.compose.runtime.getValue
import com.heritage.core.model.AiAudience
import com.heritage.core.model.AiEnrichmentKind
import com.heritage.core.model.AiEnrichmentRequest
import com.heritage.core.model.AppAction
import com.heritage.core.model.AppActionKind
import com.heritage.core.model.BodyBlockType
import com.heritage.core.model.ExternalReference
import com.heritage.core.model.HeritageTarget
import com.heritage.core.model.StoryScene
import com.heritage.data.content.ContentRepository
import com.heritage.domain.story.GetStorySceneUseCase
import com.heritage.domain.story.ai.GenerateAiEnrichmentUseCase
import com.heritage.core.designsystem.AppScreenScaffold
import com.heritage.core.designsystem.InfoCard
import com.heritage.core.designsystem.PrimaryActionButton
import com.heritage.core.designsystem.SecondaryActionButton
import com.heritage.core.designsystem.SectionHeader
import com.heritage.feature.story.R
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class ChatTurn(
    val question: String,
    val answer: String,
    val citations: List<String> = emptyList()
)

@Immutable
data class StoryDetailUiState(
    val loading: Boolean = true,
    val target: HeritageTarget? = null,
    val scene: StoryScene? = null,
    val actions: List<AppAction> = emptyList(),
    val references: List<ExternalReference> = emptyList(),
    val aiConversation: List<ChatTurn> = emptyList(),
    val aiDraftQuestion: String = "",
    val aiLoading: Boolean = false,
    val quizAnswers: Map<String, Int> = emptyMap() // blockId -> selectedIndex
)

@HiltViewModel
class StoryDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val contentRepository: ContentRepository,
    private val getStorySceneUseCase: GetStorySceneUseCase,
    private val generateAiEnrichmentUseCase: GenerateAiEnrichmentUseCase
) : ViewModel() {
    private val targetId: String? = savedStateHandle["targetId"]
    private val _uiState = MutableStateFlow(StoryDetailUiState())
    val uiState: StateFlow<StoryDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            if (targetId.isNullOrBlank()) {
                _uiState.update { it.copy(loading = false) }
                return@launch
            }
            val target = contentRepository.getTarget(targetId)
            val scene = target?.let { getStorySceneUseCase(it.defaultSceneId) }
            val actions = scene?.let { contentRepository.getActions(it.actionIds) }.orEmpty()
            val references = target?.externalReferenceIds
                ?.mapNotNull { contentRepository.getExternalReference(it) }
                .orEmpty()
            _uiState.update {
                it.copy(
                    loading = false,
                    target = target,
                    scene = scene,
                    actions = actions,
                    references = references
                )
            }
        }
    }

    fun onAction(action: AppAction) {
        when (action.kind) {
            AppActionKind.AskAssistant -> askAssistant("What should I notice first at this site?")
            else -> Unit
        }
    }

    fun onAiQuestionChanged(question: String) {
        _uiState.update { it.copy(aiDraftQuestion = question) }
    }

    fun askCustomQuestion() {
        val question = uiState.value.aiDraftQuestion.trim()
        if (question.isEmpty()) return
        askAssistant(question)
    }

    fun onQuizAnswer(blockId: String, index: Int) {
        _uiState.update {
            it.copy(quizAnswers = it.quizAnswers + (blockId to index))
        }
    }

    private fun askAssistant(question: String) {
        val target = uiState.value.target ?: return
        val scene = uiState.value.scene ?: return

        viewModelScope.launch {
            _uiState.update { it.copy(aiLoading = true) }
            val result = generateAiEnrichmentUseCase(
                AiEnrichmentRequest(
                    targetId = target.id,
                    sceneId = scene.id,
                    kind = AiEnrichmentKind.TargetScopedQuestion,
                    locale = target.primaryLocale,
                    audience = AiAudience.General,
                    question = question
                )
            )
            _uiState.update {
                it.copy(
                    aiLoading = false,
                    aiDraftQuestion = "",
                    aiConversation = it.aiConversation + ChatTurn(
                        question = question,
                        answer = result.text,
                        citations = result.citations
                    )
                )
            }
        }
    }
}

@Composable
private fun QuizBlockUI(
    blockId: String,
    quiz: com.heritage.core.model.QuizBlock,
    selectedAnswer: Int?,
    onAnswerSelected: (Int) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.story_quiz_prefix, quiz.question),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            quiz.options.forEachIndexed { index, option ->
                val isSelected = selectedAnswer == index
                
                SecondaryActionButton(
                    text = option,
                    onClick = { if (selectedAnswer == null) onAnswerSelected(index) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = selectedAnswer == null || isSelected
                )
            }

            if (selectedAnswer != null) {
                val isCorrect = selectedAnswer == quiz.correctOptionIndex
                Text(
                    text = if (isCorrect) quiz.feedbackCorrect else quiz.feedbackIncorrect,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun StoryDetailScreen(
    onBack: () -> Unit,
    viewModel: StoryDetailViewModel = hiltViewModel()
) {
    val state = viewModel.uiState.collectAsStateWithLifecycle().value
    val uriHandler = LocalUriHandler.current
    AppScreenScaffold(verticalSpacing = 16) {
        if (state.loading) {
            CircularProgressIndicator()
            Text(stringResource(R.string.story_loading))
            return@AppScreenScaffold
        }

        val target = state.target
        val scene = state.scene
        if (target == null || scene == null) {
            Text(stringResource(R.string.story_unavailable))
            SecondaryActionButton(
                text = stringResource(R.string.story_go_back),
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            )
            return@AppScreenScaffold
        }

        SectionHeader(title = target.displayName, subtitle = target.subtitle)

        InfoCard { Text(text = scene.summary, style = MaterialTheme.typography.bodyLarge) }

        scene.bodyBlocks.forEach { block ->
            val quizBlock = block.quizBlock
            val blockId = block.id.ifBlank { block.text }
            if (block.type == BodyBlockType.Quiz && quizBlock != null) {
                QuizBlockUI(
                    blockId = blockId,
                    quiz = quizBlock,
                    selectedAnswer = state.quizAnswers[blockId],
                    onAnswerSelected = { viewModel.onQuizAnswer(blockId, it) }
                )
            } else {
                InfoCard {
                    Text(
                        text = block.type.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = block.text,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        if (state.aiConversation.isNotEmpty()) {
            InfoCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = stringResource(R.string.story_ai_chat),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    state.aiConversation.takeLast(3).forEach { turn ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.story_ai_question_prefix, turn.question),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = turn.answer,
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (turn.citations.isNotEmpty()) {
                                Text(
                                    text = stringResource(
                                        R.string.story_ai_sources_prefix,
                                        turn.citations.take(2).joinToString()
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        val assistantEnabled = state.actions.any {
            it.kind == AppActionKind.AskAssistant || it.kind == AppActionKind.AskCustomQuestion
        }
        if (assistantEnabled) {
            OutlinedTextField(
                value = state.aiDraftQuestion,
                onValueChange = viewModel::onAiQuestionChanged,
                label = { Text(stringResource(R.string.story_ask_ai_label)) },
                modifier = Modifier.fillMaxWidth()
            )

            PrimaryActionButton(
                text = if (state.aiLoading) stringResource(R.string.story_ai_thinking) else stringResource(R.string.story_ask_ai),
                onClick = viewModel::askCustomQuestion,
                enabled = !state.aiLoading && state.aiDraftQuestion.isNotBlank()
            )
        }

        if (state.actions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.actions.forEach { action ->
                    if (action.kind == AppActionKind.AskAssistant && state.aiLoading) {
                        CircularProgressIndicator()
                    } else {
                        SecondaryActionButton(
                            text = action.label,
                            onClick = {
                                if (action.kind == AppActionKind.ShowMap) {
                                    val label = state.target.mapPoint.label ?: state.target.displayName
                                    uriHandler.openUri("geo:${state.target.mapPoint.latitude},${state.target.mapPoint.longitude}?q=${Uri.encode(label)}")
                                } else {
                                    viewModel.onAction(action)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (state.references.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.story_references),
                    style = MaterialTheme.typography.titleSmall
                )
                state.references.forEach { reference ->
                    SecondaryActionButton(
                        text = "${reference.label} (${reference.sourceName})",
                        onClick = { uriHandler.openUri(reference.url) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
