package com.heritage.feature.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.heritage.core.model.AssetAvailability
import com.heritage.core.model.HeritageTarget
import com.heritage.data.assets.AssetDownloadRepository
import com.heritage.data.content.ContentRepository
import com.heritage.data.content.UserPreferencesRepository
import com.heritage.core.designsystem.AppScreenScaffold
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

@Immutable
data class HomeUiState(
    val targets: List<HeritageTarget> = emptyList(),
    val isSyncing: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    contentRepository: ContentRepository,
    assetDownloadRepository: AssetDownloadRepository,
    userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    val uiState: StateFlow<HomeUiState> = combine(
        contentRepository.observeTargets(),
        assetDownloadRepository.states,
        userPreferencesStore.preferences
    ) { targets, assetStates, _ ->
        HomeUiState(
            targets = targets,
            isSyncing = assetStates.values.any {
                it.availability == AssetAvailability.Downloading || it.availability == AssetAvailability.Queued
            }
        )
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())
}

@Composable
fun HomeScreen(
    onOpenSearch: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenDeviceReadiness: () -> Unit,
    onOpenCameraAr: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAiChat: () -> Unit,
    onOpenWorldLandmarks: () -> Unit,
    onOpenNearbyMap: (String?) -> Unit,
    onOpenGlobalSearch: () -> Unit,
    onOpenAccountSettings: () -> Unit,
    isActiveHome: Boolean = true,
    viewModel: HomeViewModel = hiltViewModel()
) {
    @Suppress("UNUSED_VARIABLE")
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Box(modifier = Modifier.fillMaxSize()) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = homeScreenBackgroundColor()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                PaperGrainOverlay(modifier = Modifier.fillMaxSize())
                AppScreenScaffold(
                    modifier = Modifier.fillMaxWidth(),
                    verticalSpacing = 20,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = 20.dp,
                        top = 20.dp,
                        end = 20.dp,
                        bottom = 118.dp
                    )
                ) {
                    HomeTopBar(
                        slogan = HeritageBrand.Slogan,
                        onOpenSearch = onOpenSearch,
                        onOpenSettings = onOpenAppSettings
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = homeCardSurfaceColor(),
                        border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = 0.72f)),
                        tonalElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Run device readiness checks before AR sessions.",
                                style = MaterialTheme.typography.bodySmall,
                                color = homeSecondaryTextColor(),
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenDeviceReadiness) {
                                Text("Check now")
                            }
                        }
                    }

                    HomeExploreSectionHeader(onViewAll = onOpenWorldLandmarks)
                    HomeLandmarkCarousel()
                    PlacesNearbySection(onOpenNearbyMap = onOpenNearbyMap)
                }
            }
        }

        MainBottomNavigationBar(
            currentHomeSelected = isActiveHome,
            onHome = {},
            onAiChat = onOpenAiChat,
            onCameraAr = onOpenCameraAr,
            onHistory = onOpenHistory,
            onAccount = onOpenAccountSettings
        )
    }
}
