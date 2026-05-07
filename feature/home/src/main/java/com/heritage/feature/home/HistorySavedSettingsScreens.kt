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
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ViewInAr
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
import com.heritage.data.content.scanner.ScanHistoryService
import com.heritage.core.model.ScannerMode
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
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun InteractionHistoryScreen(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onAiChat: () -> Unit,
    onCameraAr: () -> Unit,
    onAccount: () -> Unit,
    onOpenSaved: () -> Unit,
    viewModel: InteractionHistoryViewModel = hiltViewModel()
) {
    val recentScans by viewModel.history.collectAsStateWithLifecycle(initialValue = emptyList())
    val sage = HomeDiscoverColors.sage
    val borderAlpha = if (isSystemInDarkTheme()) 0.4f else 0.82f

    Box(modifier = Modifier.fillMaxSize()) {
        AuthFlowBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .imePadding()
                    .navigationBarsPadding()
                    .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 132.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Custom header: back arrow (left) + circular saved button (right)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.semantics { contentDescription = "Go back" }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = null,
                            tint = sage
                        )
                    }
                    Surface(
                        onClick = onOpenSaved,
                        shape = CircleShape,
                        color = homeCardSurfaceColor(),
                        border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = borderAlpha)),
                        modifier = Modifier.size(48.dp),
                        shadowElevation = 1.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.FavoriteBorder,
                                contentDescription = "Saved items",
                                tint = sage,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "Interaction History",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = homePrimaryTextColor(),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Your previous scanned objects and places",
                    style = MaterialTheme.typography.bodyMedium,
                    color = homeSecondaryTextColor(),
                    modifier = Modifier.fillMaxWidth()
                )

                if (recentScans.isEmpty()) {
                    HeritageSectionCard {
                        Text(
                            text = "No history yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = homePrimaryTextColor()
                        )
                        Text(
                            text = "Scanned QR codes, AR objects, and recognized objects will appear here.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = homeSecondaryTextColor()
                        )
                        SageAuthPrimaryButton(text = "Open camera", enabled = true, onClick = onCameraAr)
                    }
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        recentScans.forEach { item ->
                            Surface(
                                onClick = {},
                                shape = RoundedCornerShape(18.dp),
                                color = homeCardSurfaceColor(),
                                border = BorderStroke(
                                    1.dp,
                                    HomeDiscoverColors.borderParchment.copy(alpha = borderAlpha)
                                ),
                                modifier = Modifier.fillMaxWidth(),
                                tonalElevation = 0.dp,
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Icon(
                                        imageVector = when (item.scanType) {
                                            ScannerMode.Qr -> Icons.Outlined.QrCodeScanner
                                            ScannerMode.Ar -> Icons.Outlined.ViewInAr
                                            ScannerMode.Object -> Icons.Outlined.CenterFocusStrong
                                            null -> Icons.Outlined.History
                                        },
                                        contentDescription = null,
                                        tint = sage,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = homePrimaryTextColor()
                                        )
                                        Text(
                                            text = "${item.category} • ${item.timeLabel}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = homeSecondaryTextColor()
                                        )
                                    }
                                    // Delete button
                                    IconButton(
                                        onClick = { viewModel.deleteItem(item) },
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = "Delete",
                                            tint = homeSecondaryTextColor().copy(alpha = 0.7f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    // Heart / save button
                                    Surface(
                                        onClick = {
                                            if (item.isSaved) viewModel.unsaveItem(item)
                                            else viewModel.saveItem(item)
                                        },
                                        shape = CircleShape,
                                        color = if (item.isSaved) sage.copy(alpha = 0.14f) else homeCardSurfaceColor(),
                                        border = BorderStroke(
                                            1.dp,
                                            if (item.isSaved) sage.copy(alpha = 0.55f)
                                            else HomeDiscoverColors.borderParchment.copy(alpha = borderAlpha)
                                        ),
                                        modifier = Modifier.size(48.dp),
                                        tonalElevation = 0.dp,
                                        shadowElevation = 0.dp
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (item.isSaved) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                                contentDescription = if (item.isSaved) "Remove from saved" else "Save item",
                                                tint = if (item.isSaved) sage else homeSecondaryTextColor().copy(alpha = 0.7f),
                                                modifier = Modifier.size(17.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        MainBottomNavigationBar(
            currentHistorySelected = true,
            onHome = onHome,
            onAiChat = onAiChat,
            onCameraAr = onCameraAr,
            onHistory = {},
            onAccount = onAccount
        )
    }
}

@HiltViewModel
class InteractionHistoryViewModel @Inject constructor(
    private val userPreferencesStore: UserPreferencesRepository,
    private val scanHistoryService: ScanHistoryService
) : ViewModel() {
    val history: Flow<List<HistoryScanItem>> = combine(
        scanHistoryService.scanHistoryItems,
        userPreferencesStore.savedItems
    ) { scans, saved ->
        val savedKeys = saved.map { "${it.title}||${it.category}" }.toSet()
        scans.map { scan ->
            val category = when (scan.type) {
                ScannerMode.Qr -> "QR scan"
                ScannerMode.Ar -> "AR object"
                ScannerMode.Object -> "Object recognition"
            }
            val timeLabel = formatScanTimestamp(scan.scannedAt)
            HistoryScanItem(
                scanHistoryId = scan.id,
                scanType = scan.type,
                title = scan.title.ifBlank {
                    when (scan.type) {
                        ScannerMode.Qr -> "QR code"
                        ScannerMode.Ar -> "AR object"
                        ScannerMode.Object -> scan.objectLabel ?: "Object"
                    }
                },
                category = category,
                timeLabel = timeLabel,
                isSaved = "${scan.title}||$category" in savedKeys
            )
        }
    }

    fun saveItem(item: HistoryScanItem) {
        viewModelScope.launch {
            userPreferencesStore.saveHistoryItem(
                InteractionHistoryEntry(item.title, item.category, item.timeLabel)
            )
        }
    }

    fun unsaveItem(item: HistoryScanItem) {
        viewModelScope.launch {
            userPreferencesStore.unsaveHistoryItem(
                InteractionHistoryEntry(item.title, item.category, item.timeLabel)
            )
        }
    }

    fun deleteItem(item: HistoryScanItem) {
        viewModelScope.launch {
            item.scanHistoryId?.let { scanHistoryService.removeScanHistoryItem(it) }
            userPreferencesStore.deleteHistoryItem(
                InteractionHistoryEntry(item.title, item.category, item.timeLabel)
            )
        }
    }

    private fun formatScanTimestamp(scannedAt: String): String =
        runCatching {
            val instant = Instant.parse(scannedAt)
            TimeFormatter.formatDateTime(instant)
        }.getOrDefault("Unknown time")
}

private object TimeFormatter {
    private val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm")
    fun formatDateTime(instant: Instant): String =
        formatter.format(instant.atZone(ZoneId.systemDefault()))
}


@Composable
fun SavedScreen(
    onBack: () -> Unit,
    viewModel: SavedViewModel = hiltViewModel()
) {
    val saved by viewModel.savedItems.collectAsStateWithLifecycle(initialValue = emptyList())
    val sage = HomeDiscoverColors.sage
    val borderAlpha = if (isSystemInDarkTheme()) 0.4f else 0.82f

    AuthFlowBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SecondaryScreenHeader(
                title = "Saved",
                subtitle = "Your saved places and objects",
                onBack = onBack
            )
            if (saved.isEmpty()) {
                HeritageSectionCard {
                    Text(
                        text = "Nothing saved yet",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = homePrimaryTextColor()
                    )
                    Text(
                        text = "Tap the heart icon on history items to save them here.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = homeSecondaryTextColor()
                    )
                }
            } else {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    saved.forEach { item ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = homeCardSurfaceColor(),
                            border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = borderAlpha)),
                            modifier = Modifier.fillMaxWidth(),
                            tonalElevation = 0.dp,
                            shadowElevation = 1.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = sage.copy(alpha = 0.12f),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Favorite,
                                            contentDescription = null,
                                            tint = sage,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = homePrimaryTextColor()
                                    )
                                    Text(
                                        text = "${item.category} • ${item.timeLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = homeSecondaryTextColor()
                                    )
                                }
                                IconButton(
                                    onClick = { viewModel.unsaveItem(item) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = "Remove from saved",
                                        tint = homeSecondaryTextColor().copy(alpha = 0.7f),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@HiltViewModel
class SavedViewModel @Inject constructor(
    private val userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    val savedItems: Flow<List<HistoryScanItem>> = userPreferencesStore.savedItems.map { entries ->
        entries.map {
            HistoryScanItem(
                title = it.title,
                category = it.category,
                timeLabel = it.timeLabel,
                isSaved = true
            )
        }
    }

    fun unsaveItem(item: HistoryScanItem) {
        viewModelScope.launch {
            userPreferencesStore.unsaveHistoryItem(
                InteractionHistoryEntry(item.title, item.category, item.timeLabel)
            )
        }
    }
}

data class AppSettingsUiState(
    val preferences: UserPreferences = UserPreferences()
)

@HiltViewModel
class AppSettingsViewModel @Inject constructor(
    private val userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    val uiState: StateFlow<AppSettingsUiState> = userPreferencesStore.preferences
        .map { AppSettingsUiState(preferences = it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettingsUiState())

    fun setDarkThemeEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferencesStore.setDarkThemeEnabled(enabled) }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferencesStore.setNotificationsEnabled(enabled) }
    }

    fun setAudioAutoplay(enabled: Boolean) {
        viewModelScope.launch { userPreferencesStore.setAudioAutoplay(enabled) }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch { userPreferencesStore.setOfflineMode(enabled) }
    }

    fun setScannerDebugEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferencesStore.setScannerDebugEnabled(enabled) }
    }

    fun setAnalyticsEnabled(enabled: Boolean) {
        viewModelScope.launch { userPreferencesStore.setAnalyticsEnabled(enabled) }
    }

    fun toggleLanguage() {
        val current = uiState.value.preferences.preferredLanguageTag
        val next = if (current.equals("bg-BG", ignoreCase = true)) "en-GB" else "bg-BG"
        viewModelScope.launch { userPreferencesStore.setPreferredLanguage(next) }
    }
}

@Composable
fun AppSettingsScreen(
    onBack: () -> Unit,
    onOpenScanner: () -> Unit = {},
    onOpenDeviceReadiness: () -> Unit = {},
    viewModel: AppSettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val preferences = state.preferences
    val sage = HomeDiscoverColors.sage
    val switchColors = SwitchDefaults.colors(
        checkedThumbColor = sage,
        checkedTrackColor = sage.copy(alpha = 0.42f),
        uncheckedThumbColor = homeSecondaryTextColor().copy(alpha = 0.85f),
        uncheckedTrackColor = homeSecondaryTextColor().copy(alpha = 0.28f),
        uncheckedBorderColor = HomeDiscoverColors.borderParchment.copy(alpha = 0.65f)
    )

    AuthFlowBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SecondaryScreenHeader(
                title = stringResource(R.string.settings_title),
                subtitle = stringResource(R.string.settings_subtitle),
                onBack = onBack
            )
            HeritageSectionCard {
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_theme_title),
                    valueLabel = if (preferences.darkThemeEnabled) {
                        stringResource(R.string.settings_value_dark)
                    } else {
                        stringResource(R.string.settings_value_light)
                    },
                    checked = preferences.darkThemeEnabled,
                    onCheckedChange = viewModel::setDarkThemeEnabled,
                    switchColors = switchColors
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_language_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = homePrimaryTextColor()
                    )
                    Text(
                        text = preferences.preferredLanguageTag,
                        style = MaterialTheme.typography.bodyMedium,
                        color = sage,
                        fontWeight = FontWeight.Medium
                    )
                }
                OutlinedButton(
                    onClick = viewModel::toggleLanguage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (preferences.preferredLanguageTag.equals("bg-BG", ignoreCase = true)) {
                            stringResource(R.string.settings_switch_to_english)
                        } else {
                            stringResource(R.string.settings_switch_to_bulgarian)
                        }
                    )
                }
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_audio_autoplay_title),
                    valueLabel = if (preferences.audioAutoplay) {
                        stringResource(R.string.settings_value_enabled)
                    } else {
                        stringResource(R.string.settings_value_off)
                    },
                    checked = preferences.audioAutoplay,
                    onCheckedChange = viewModel::setAudioAutoplay,
                    switchColors = switchColors
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_offline_mode_title),
                    valueLabel = if (preferences.offlineMode) {
                        stringResource(R.string.settings_value_prefer_cached)
                    } else {
                        stringResource(R.string.settings_value_online_first)
                    },
                    checked = preferences.offlineMode,
                    onCheckedChange = viewModel::setOfflineMode,
                    switchColors = switchColors
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_scanner_diagnostics_title),
                    valueLabel = if (preferences.scannerDebugEnabled) {
                        stringResource(R.string.settings_value_visible)
                    } else {
                        stringResource(R.string.settings_value_hidden)
                    },
                    checked = preferences.scannerDebugEnabled,
                    onCheckedChange = viewModel::setScannerDebugEnabled,
                    switchColors = switchColors
                )
                SettingsSwitchRow(
                    title = stringResource(R.string.settings_privacy_analytics_title),
                    valueLabel = stringResource(R.string.settings_value_unavailable),
                    checked = preferences.analyticsEnabled,
                    onCheckedChange = {},
                    switchColors = switchColors,
                    enabled = false,
                    supportingText = stringResource(R.string.settings_privacy_analytics_supporting)
                )
                OutlinedButton(
                    onClick = onOpenScanner,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.settings_open_scanner))
                }
                OutlinedButton(
                    onClick = onOpenDeviceReadiness,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.settings_open_device_readiness))
                }
            }
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    valueLabel: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    switchColors: androidx.compose.material3.SwitchColors,
    enabled: Boolean = true,
    supportingText: String? = null
) {
    val sage = HomeDiscoverColors.sage
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            color = homePrimaryTextColor()
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) sage else homeSecondaryTextColor(),
                fontWeight = FontWeight.Medium
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = switchColors,
                enabled = enabled
            )
        }
    }
    supportingText?.let {
        Text(
            text = it,
            style = MaterialTheme.typography.bodySmall,
            color = homeSecondaryTextColor()
        )
    }
}
