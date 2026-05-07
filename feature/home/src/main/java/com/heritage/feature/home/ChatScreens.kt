package com.heritage.feature.home

import android.Manifest
import android.app.DatePickerDialog
import android.content.pm.PackageManager
import android.graphics.Rect
import android.location.Location
import android.location.LocationManager
import android.view.ViewTreeObserver
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ripple
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.core.content.ContextCompat
import com.heritage.core.model.ScannerMode
import com.heritage.core.designsystem.AppScreenScaffold
import com.heritage.core.designsystem.InfoCard
import com.heritage.core.designsystem.SecondaryActionButton
import com.heritage.core.designsystem.SectionHeader
import com.heritage.core.model.HeritageTarget
import com.heritage.data.content.AuthResult
import com.heritage.data.content.ChatMessageEntry
import com.heritage.data.content.ContentRepository
import com.heritage.data.content.InteractionHistoryEntry
import com.heritage.data.content.LocalAuthRules
import com.heritage.data.content.UserPreferences
import com.heritage.data.content.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import com.heritage.feature.home.chat.generateAssistantResponse

data class ChatLine(val fromUser: Boolean, val body: String)

data class AiChatUiState(
    val messages: List<ChatLine> = emptyList(),
    val input: String = "",
    val isAwaitingAi: Boolean = false
)

@HiltViewModel
class AiChatViewModel @Inject constructor(
    private val userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AiChatUiState())
    val uiState: StateFlow<AiChatUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            userPreferencesStore.chatMessages.collect { persisted ->
                _uiState.update {
                    it.copy(messages = persisted.map { entry -> ChatLine(entry.fromUser, entry.body) })
                }
            }
        }
    }

    fun onInputChanged(value: String) {
        _uiState.update { it.copy(input = value) }
    }

    fun sendCurrentMessage() {
        sendMessage(uiState.value.input)
    }

    fun sendMessage(raw: String) {
        val question = raw.trim()
        if (question.isBlank() || uiState.value.isAwaitingAi) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            _uiState.update {
                it.copy(
                    input = "",
                    isAwaitingAi = true,
                    messages = it.messages + ChatLine(true, question)
                )
            }
            userPreferencesStore.addChatMessage(
                ChatMessageEntry(
                    fromUser = true,
                    body = question,
                    timestampEpochMs = now
                )
            )
            val reply = generateAssistantResponse(question)
            userPreferencesStore.addChatMessage(
                ChatMessageEntry(
                    fromUser = false,
                    body = reply.text,
                    timestampEpochMs = System.currentTimeMillis()
                )
            )
            _uiState.update { it.copy(isAwaitingAi = false) }
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            userPreferencesStore.clearChatMessages()
            _uiState.update { it.copy(messages = emptyList(), input = "", isAwaitingAi = false) }
        }
    }
}

data class HistoryScanItem(
    val scanHistoryId: String? = null,
    val scanType: ScannerMode? = null,
    val title: String,
    val category: String,
    val timeLabel: String,
    val isSaved: Boolean = false
)

@Composable
fun SearchSuggestionChip(text: String, onClick: () -> Unit) {
    val sage = HomeDiscoverColors.sage
    val borderAlpha = if (isSystemInDarkTheme()) 0.42f else 0.82f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = homeCardSurfaceColor(),
        border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = borderAlpha)),
        modifier = Modifier.semantics {
            role = Role.Button
            contentDescription = text
        }
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Medium,
            color = sage
        )
    }
}

@Composable
private fun ChatBubble(line: ChatLine) {
    val sage = HomeDiscoverColors.sage
    val assistantBlue = Color(0xFFDAEEFF)
    val bubbleBg =
        if (line.fromUser) {
            sage.copy(alpha = 0.14f)
        } else {
            if (isSystemInDarkTheme()) assistantBlue.copy(alpha = 0.2f) else assistantBlue.copy(alpha = 0.58f)
        }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = bubbleBg,
            border = BorderStroke(
                1.dp,
                HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.38f else 0.78f)
            ),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Text(
                text = line.body,
                modifier = Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = homePrimaryTextColor()
            )
        }
    }
}

val LogoutDangerOutline = Color(0xFFC47777)
val LogoutDangerContent = Color(0xFFB84C4C)


@Composable
@OptIn(ExperimentalLayoutApi::class)
fun AiChatScreen(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onCameraAr: () -> Unit,
    onHistory: () -> Unit,
    onAccount: () -> Unit,
    viewModel: AiChatViewModel = hiltViewModel()
) {
    val greeting = "Hi, I can help you explore places, landmarks, history, and app features."
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val displayMessages = when {
        state.messages.isEmpty() && state.isAwaitingAi -> listOf(ChatLine(false, greeting), ChatLine(false, "\u2026"))
        state.messages.isEmpty() -> listOf(ChatLine(false, greeting))
        state.isAwaitingAi -> state.messages + ChatLine(false, "\u2026")
        else -> state.messages
    }
    val sage = HomeDiscoverColors.sage
    val quickPrompts = remember {
        listOf(
            "What can I scan nearby?",
            "Tell me about the Eiffel Tower",
            "How does AR mode work?"
        )
    }
    val hasUserMessage = state.messages.any { it.fromUser }
    val chatListState = rememberLazyListState()
    var inputFocused by remember { mutableStateOf(false) }
    var keyboardVisibleByLayout by remember { mutableStateOf(false) }
    val view = LocalView.current
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0
    val keyboardActive = imeVisible || inputFocused || keyboardVisibleByLayout
    val inputBottomPadding = if (keyboardActive) 8.dp else 72.dp
    val contentBottomPadding = if (keyboardActive) 74.dp else 146.dp
    val dismissKeyboard = {
        keyboardController?.hide()
        focusManager.clearFocus(force = true)
        inputFocused = false
    }
    val dismissOnScroll = remember(keyboardActive) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (keyboardActive && available.y != 0f) dismissKeyboard()
                return Offset.Zero
            }
        }
    }

    DisposableEffect(view) {
        val rect = Rect()
        val listener = ViewTreeObserver.OnGlobalLayoutListener {
            view.getWindowVisibleDisplayFrame(rect)
            val screenHeight = view.rootView.height
            val keypadHeight = screenHeight - rect.bottom
            keyboardVisibleByLayout = keypadHeight > screenHeight * 0.15
        }
        view.viewTreeObserver.addOnGlobalLayoutListener(listener)
        onDispose {
            view.viewTreeObserver.removeOnGlobalLayoutListener(listener)
        }
    }
    Box(modifier = Modifier.fillMaxSize()) {
        AuthFlowBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(start = 20.dp, top = 12.dp, end = 20.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SecondaryScreenHeader(
                    title = "Chat",
                    subtitle = "Ask about places, history, settings, or features.",
                    onBack = {
                        dismissKeyboard()
                        onBack()
                    },
                    centeredTitle = true
                )
                if (state.messages.isNotEmpty()) {
                    TextButton(
                        onClick = viewModel::clearChat,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Clear chat")
                    }
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(keyboardActive) {
                            detectTapGestures(onTap = {
                                if (keyboardActive) dismissKeyboard()
                            })
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = contentBottomPadding),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        LazyColumn(
                            state = chatListState,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .nestedScroll(dismissOnScroll),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(vertical = 4.dp)
                        ) {
                            items(
                                count = displayMessages.size,
                                key = { index -> "$index-${displayMessages[index].body}" }
                            ) { index ->
                                ChatBubble(displayMessages[index])
                            }
                        }
                        if (!hasUserMessage && !keyboardActive) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(quickPrompts) { prompt ->
                                    SearchSuggestionChip(text = prompt, onClick = { viewModel.sendMessage(prompt) })
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(bottom = inputBottomPadding),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PremiumAuthOutlinedTextField(
                            value = state.input,
                            onValueChange = viewModel::onInputChanged,
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { inputFocused = it.isFocused },
                            label = { Text("Message") },
                            placeholder = { Text("Ask anything…") },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send)
                        )
                        Surface(
                            onClick = {
                                viewModel.sendCurrentMessage()
                            },
                            enabled = state.input.isNotBlank() && !state.isAwaitingAi,
                            shape = CircleShape,
                            color = if (state.input.isNotBlank() && !state.isAwaitingAi) sage else sage.copy(alpha = 0.28f),
                            modifier = Modifier.size(52.dp),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Send,
                                    contentDescription = "Send message",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        if (!keyboardActive) {
            MainBottomNavigationBar(
                currentAiSelected = true,
                onHome = onHome,
                onAiChat = {},
                onCameraAr = onCameraAr,
                onHistory = onHistory,
                onAccount = onAccount
            )
        }
    }

    BackHandler(enabled = keyboardActive) {
        dismissKeyboard()
    }

    LaunchedEffect(displayMessages.size, imeVisible) {
        if (displayMessages.isNotEmpty()) {
            chatListState.animateScrollToItem(displayMessages.lastIndex)
        }
    }
}
