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
import androidx.compose.ui.res.stringResource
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

enum class GlobalSearchDestination {
    Story,
    ArViewer,
    Camera,
    Chat,
    History,
    Settings,
    NearbyMap,
    Saved
}

data class GlobalSearchResult(
    val id: String,
    val title: String,
    val subtitle: String,
    val description: String,
    val destination: GlobalSearchDestination,
    val targetId: String? = null
)

data class GlobalSearchUiState(
    val query: String = "",
    val targets: List<HeritageTarget> = emptyList()
) {
    val suggestions: List<String>
        get() {
            val targetSuggestions = targets.take(3).map { it.displayName }
            val baseline = listOf("Camera permissions", "Start AR scan", "My chat history")
            return (targetSuggestions + baseline).distinct().take(5)
        }

    val results: List<GlobalSearchResult>
        get() {
            val queryTokens = query.searchTokens()
            val authoredTargets = targets.map { target ->
                GlobalSearchResult(
                    id = "target_${target.id}",
                    title = target.displayName,
                    subtitle = "${target.kind.name} • ${target.subtitle}",
                    description = target.shortDescription,
                    destination = GlobalSearchDestination.Story,
                    targetId = target.id
                )
            }
            val featureResults = listOf(
                GlobalSearchResult(
                    id = "feature_camera",
                    title = "Camera / AR",
                    subtitle = "Scan, QR, AR placement",
                    description = "Open the live camera with QR, AR and authored visual suggestion modes.",
                    destination = GlobalSearchDestination.Camera
                ),
                GlobalSearchResult(
                    id = "feature_chat",
                    title = "AI Chat",
                    subtitle = "Target-scoped assistant",
                    description = "Ask about app features, deterministic scanning, or resolved heritage stories.",
                    destination = GlobalSearchDestination.Chat
                ),
                GlobalSearchResult(
                    id = "feature_history",
                    title = "Interaction History",
                    subtitle = "Your account data",
                    description = "Review places, QR codes, paintings and authored targets scanned by this account.",
                    destination = GlobalSearchDestination.History
                ),
                GlobalSearchResult(
                    id = "feature_nearby",
                    title = "Places Nearby",
                    subtitle = "Map and handoff",
                    description = "Open the local map view for authored and nearby heritage places.",
                    destination = GlobalSearchDestination.NearbyMap
                ),
                GlobalSearchResult(
                    id = "feature_settings",
                    title = "App Settings",
                    subtitle = "Permissions and preferences",
                    description = "Manage language, camera, notifications, privacy and accessibility options.",
                    destination = GlobalSearchDestination.Settings
                ),
                GlobalSearchResult(
                    id = "feature_saved",
                    title = "Saved",
                    subtitle = "Bookmarked history items",
                    description = "Open the items saved from your own interaction history.",
                    destination = GlobalSearchDestination.Saved
                )
            )
            val all = authoredTargets + featureResults
            if (queryTokens.isEmpty()) return all.take(8)
            return all
                .map { result -> result to result.searchScore(queryTokens) }
                .filter { (_, score) -> score > 0 }
                .sortedByDescending { (_, score) -> score }
                .map { (result, _) -> result }
        }
}

@HiltViewModel
class GlobalSearchViewModel @Inject constructor(
    private val contentRepository: ContentRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(GlobalSearchUiState())
    val uiState: StateFlow<GlobalSearchUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            contentRepository.observeTargets().collect { targets ->
                _uiState.update { it.copy(targets = targets) }
            }
        }
    }

    fun onQueryChanged(value: String) {
        _uiState.update { it.copy(query = value) }
    }
}

@Composable
fun GlobalSearchScreen(
    onBack: () -> Unit,
    onOpenStory: (String) -> Unit,
    onOpenAr: (String?) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNearbyMap: () -> Unit,
    onOpenSaved: () -> Unit,
    viewModel: GlobalSearchViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sage = HomeDiscoverColors.sage

    AuthFlowBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SecondaryScreenHeader(
                title = stringResource(R.string.global_search_title),
                subtitle = stringResource(R.string.global_search_subtitle),
                onBack = onBack
            )
            PremiumAuthOutlinedTextField(
                value = state.query,
                onValueChange = viewModel::onQueryChanged,
                label = { Text(stringResource(R.string.global_search_field_label)) },
                placeholder = { Text(stringResource(R.string.global_search_field_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        tint = sage
                    )
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
            )
            if (state.query.isBlank()) {
                Text(
                    text = stringResource(R.string.global_search_suggestions),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = homePrimaryTextColor()
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(state.suggestions) { label ->
                        SearchSuggestionChip(text = label, onClick = { viewModel.onQueryChanged(label) })
                    }
                }
            }
            if (state.results.isEmpty()) {
                HeritageSectionCard {
                    Text("No results found.", color = homeSecondaryTextColor())
                    Text(
                        stringResource(R.string.global_search_empty_hint),
                        color = homeSecondaryTextColor()
                    )
                }
            } else {
                state.results.forEach { result ->
                    GlobalSearchResultCard(
                        result = result,
                        onOpenStory = onOpenStory,
                        onOpenAr = onOpenAr,
                        onOpenCamera = onOpenCamera,
                        onOpenChat = onOpenChat,
                        onOpenHistory = onOpenHistory,
                        onOpenSettings = onOpenSettings,
                        onOpenNearbyMap = onOpenNearbyMap,
                        onOpenSaved = onOpenSaved
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalSearchResultCard(
    result: GlobalSearchResult,
    onOpenStory: (String) -> Unit,
    onOpenAr: (String?) -> Unit,
    onOpenCamera: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNearbyMap: () -> Unit,
    onOpenSaved: () -> Unit
) {
    HeritageSectionCard {
        Text(
            text = result.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = homePrimaryTextColor()
        )
        Text(
            text = result.subtitle,
            style = MaterialTheme.typography.labelLarge,
            color = HomeDiscoverColors.sage
        )
        Text(
            text = result.description,
            style = MaterialTheme.typography.bodyMedium,
            color = homeSecondaryTextColor()
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            val targetId = result.targetId
            if (targetId != null) {
                SageAuthPrimaryButton(
                    text = stringResource(R.string.global_search_open_story),
                    enabled = true,
                    onClick = { onOpenStory(targetId) },
                    modifier = Modifier.weight(1f)
                )
                OutlinedButton(
                    onClick = { onOpenAr(targetId) },
                    modifier = Modifier.weight(1f)
                ) { Text(stringResource(R.string.global_search_open_ar)) }
            } else {
                SageAuthPrimaryButton(
                    text = stringResource(R.string.global_search_open),
                    enabled = true,
                    onClick = {
                        when (result.destination) {
                            GlobalSearchDestination.Camera -> onOpenCamera()
                            GlobalSearchDestination.Chat -> onOpenChat()
                            GlobalSearchDestination.History -> onOpenHistory()
                            GlobalSearchDestination.Settings -> onOpenSettings()
                            GlobalSearchDestination.NearbyMap -> onOpenNearbyMap()
                            GlobalSearchDestination.Saved -> onOpenSaved()
                            GlobalSearchDestination.ArViewer -> onOpenAr(null)
                            GlobalSearchDestination.Story -> Unit
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun String.searchTokens(): List<String> =
    lowercase()
        .split(Regex("[^a-z0-9а-яё]+"))
        .map { it.trim() }
        .filter { it.length >= 2 }

private fun GlobalSearchResult.searchScore(tokens: List<String>): Int {
    val haystack = listOf(title, subtitle, description).joinToString(" ").lowercase()
    return tokens.sumOf { token ->
        when {
            haystack.contains(token) -> 3
            token.length >= 4 && haystack.split(Regex("[^a-z0-9а-яё]+")).any { it.startsWith(token) } -> 2
            else -> 0
        }
    }
}
