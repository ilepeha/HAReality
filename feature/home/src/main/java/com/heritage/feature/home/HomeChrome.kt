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
import androidx.compose.ui.graphics.luminance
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

@Composable
fun HomeTopBar(
    slogan: String,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val sage = HomeDiscoverColors.sage
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val iconSurface = homeCardSurfaceColor().copy(alpha = if (darkTheme) 0.5f else 0.72f)
    val border = HomeDiscoverColors.borderParchment.copy(alpha = if (darkTheme) 0.4f else 0.72f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = FontFamily.Cursive,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.2.sp
                ),
                fontWeight = FontWeight.Medium,
                color = sage,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp),
                textAlign = TextAlign.Start
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            HomeTopBarIconCircle(
                iconSurface = iconSurface,
                border = border,
                onClick = onOpenSearch,
                contentDescription = stringResource(R.string.home_cd_open_search)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = sage
                )
            }
            HomeTopBarIconCircle(
                iconSurface = iconSurface,
                border = border,
                onClick = onOpenSettings,
                contentDescription = stringResource(R.string.home_cd_open_app_settings)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(21.dp),
                    tint = sage
                )
            }
            }
        }
        Text(
            text = slogan,
            style = MaterialTheme.typography.titleLarge.copy(
                fontFamily = FontFamily.Cursive,
                fontStyle = FontStyle.Italic
            ),
            color = sage.copy(alpha = 0.92f),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 2.dp),
            textAlign = TextAlign.Start
        )
    }
}

@Composable
private fun HomeTopBarIconCircle(
    iconSurface: Color,
    border: Color,
    onClick: () -> Unit,
    contentDescription: String,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    icon: @Composable () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier
            .size(48.dp)
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
            },
        shape = CircleShape,
        color = iconSurface,
        border = BorderStroke(1.dp, border),
        interactionSource = interactionSource,
        shadowElevation = 1.dp,
        tonalElevation = 0.dp
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            icon()
        }
    }
}


@Composable
fun MainBottomNavigationBar(
    currentHomeSelected: Boolean = false,
    currentAiSelected: Boolean = false,
    currentCameraSelected: Boolean = false,
    currentHistorySelected: Boolean = false,
    currentAccountSelected: Boolean = false,
    onHome: () -> Unit,
    onAiChat: () -> Unit,
    onCameraAr: () -> Unit,
    onHistory: () -> Unit,
    onAccount: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        val sage = HomeDiscoverColors.sage
        val bronze = HomeDiscoverColors.bronze
        val unselected = homeSecondaryTextColor()
        val navBorder = homeNavBarBorderColor()
        val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
        val indicator = bronze.copy(alpha = if (darkTheme) 0.32f else 0.26f)
        val itemColors = NavigationBarItemDefaults.colors(
            selectedIconColor = sage,
            selectedTextColor = sage,
            unselectedIconColor = unselected.copy(alpha = 0.92f),
            unselectedTextColor = unselected,
            indicatorColor = indicator,
            disabledIconColor = unselected.copy(alpha = 0.38f),
            disabledTextColor = unselected.copy(alpha = 0.38f)
        )
        NavigationBar(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind {
                    val stroke = 1.dp.toPx()
                    drawLine(
                        brush = Brush.horizontalGradient(listOf(navBorder.copy(alpha = 0.4f), navBorder, navBorder.copy(alpha = 0.4f))),
                        start = Offset(0f, 0f),
                        end = Offset(size.width, 0f),
                        strokeWidth = stroke
                    )
                },
            containerColor = homeNavBarContainerColor(),
            contentColor = sage,
            tonalElevation = 0.dp
        ) {
            NavigationBarItem(
                selected = currentHomeSelected,
                onClick = onHome,
                icon = { Icon(Icons.Outlined.Home, contentDescription = stringResource(R.string.home_nav_home), modifier = Modifier.size(23.dp)) },
                label = { Text(stringResource(R.string.home_nav_home), style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
                alwaysShowLabel = true
            )
            NavigationBarItem(
                selected = currentAiSelected,
                onClick = onAiChat,
                icon = {
                    Icon(
                        Icons.Outlined.ChatBubbleOutline,
                        contentDescription = stringResource(R.string.home_nav_chat),
                        modifier = Modifier.size(23.dp)
                    )
                },
                label = { Text(stringResource(R.string.home_nav_chat), style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
                alwaysShowLabel = true
            )
            NavigationBarItem(
                selected = currentCameraSelected,
                onClick = onCameraAr,
                icon = {
                    Surface(
                        modifier = Modifier
                            .size(56.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = CircleShape,
                                ambientColor = sage.copy(alpha = 0.28f),
                                spotColor = Color.Black.copy(alpha = 0.12f)
                            ),
                        shape = CircleShape,
                        color = sage,
                        border = BorderStroke(1.5.dp, bronze.copy(alpha = 0.58f)),
                        shadowElevation = 0.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.CameraAlt,
                                contentDescription = stringResource(R.string.home_nav_camera),
                                tint = Color.White,
                                modifier = Modifier.size(27.dp)
                            )
                        }
                    }
                },
                label = { Text(stringResource(R.string.home_nav_camera), style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
                alwaysShowLabel = true
            )
            NavigationBarItem(
                selected = currentHistorySelected,
                onClick = onHistory,
                icon = { Icon(Icons.Outlined.History, contentDescription = stringResource(R.string.home_nav_history), modifier = Modifier.size(23.dp)) },
                label = { Text(stringResource(R.string.home_nav_history), style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
                alwaysShowLabel = true
            )
            NavigationBarItem(
                selected = currentAccountSelected,
                onClick = onAccount,
                icon = { Icon(Icons.Outlined.PersonOutline, contentDescription = stringResource(R.string.home_nav_account), modifier = Modifier.size(23.dp)) },
                label = { Text(stringResource(R.string.home_nav_account), style = MaterialTheme.typography.labelMedium) },
                colors = itemColors,
                alwaysShowLabel = true
            )
        }
    }
}
