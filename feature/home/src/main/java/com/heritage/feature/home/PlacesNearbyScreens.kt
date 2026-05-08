package com.heritage.feature.home

import android.Manifest
import android.app.DatePickerDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Rect
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.heritage.core.common.Observability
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
fun PlacesNearbySection(onOpenNearbyMap: (String?) -> Unit) {
    val context = LocalContext.current
    val hasLocationPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val locationManager = context.getSystemService(LocationManager::class.java)
    val location = if (hasLocationPermission) {
        locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
    } else {
        null
    }
    val nearbyPlaces = remember(location, hasLocationPermission) {
        // Home: show only 3 nearest landmarks within 5 km.
        nearbyPlaces(location = location, radiusKm = 5.0, maxItems = 3)
    }

    PlacesNearbySectionHeader(onViewMap = { onOpenNearbyMap(null) })

    val cardShape = RoundedCornerShape(26.dp)
    val mapsOn = rememberMapsApiConfigured()
    LaunchedEffect(mapsOn) {
        Observability.record(
            name = "map_readiness_state",
            attributes = mapOf("ready" to mapsOn.toString(), "surface" to "home_preview")
        )
    }
    val caption = when {
        !hasLocationPermission -> "Enable location to show nearby landmarks"
        location == null -> "Waiting for a recent location fix"
        else -> "${nearbyPlaces.size} curated landmarks nearby · within 5 km"
    }
    val interaction = remember { MutableInteractionSource() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(204.dp)
            .shadow(
                elevation = 5.dp,
                shape = cardShape,
                ambientColor = Color.Black.copy(alpha = 0.05f),
                spotColor = HomeDiscoverColors.sage.copy(alpha = 0.14f)
            )
            .clip(cardShape)
            .border(
                width = 1.dp,
                color = HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.4f else 0.82f),
                shape = cardShape
            )
            .clickable(
                interactionSource = interaction,
                indication = ripple(color = HomeDiscoverColors.sage.copy(alpha = 0.12f)),
                onClick = { onOpenNearbyMap(null) }
            )
            .semantics {
                role = Role.Button
                contentDescription = "Open curated nearby landmarks map"
            }
    ) {
        if (mapsOn) {
            NearbyPlacesGoogleMap(
                modifier = Modifier.fillMaxSize(),
                location = location,
                places = nearbyPlaces,
                hasLocationPermission = hasLocationPermission,
                gestureInteractionEnabled = false
            )
        } else {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = HomeDiscoverColors.parchmentAlt.copy(alpha = 0.94f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Map preview is unavailable until a restricted Maps API key is configured for this build.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = homeSecondaryTextColor(),
                        textAlign = TextAlign.Center
                    )
                    TextButton(
                        onClick = {
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                )
                            )
                        }
                    ) {
                        Text(text = "Open app settings")
                    }
                }
            }
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
            shape = RoundedCornerShape(14.dp),
            color = HomeDiscoverColors.parchmentAlt.copy(alpha = if (isSystemInDarkTheme()) 0.88f else 0.94f),
            border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(0.6f)),
            shadowElevation = 1.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(HomeDiscoverColors.sage, CircleShape)
                )
                Text(
                    text = "Nearby landmarks",
                    style = MaterialTheme.typography.labelLarge,
                    color = HomeDiscoverColors.sage,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
    Text(
        text = caption,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, start = 4.dp),
        style = MaterialTheme.typography.bodySmall,
        color = homeSecondaryTextColor()
    )

    if (!hasLocationPermission) {
        Text(
            text = "Location access is needed to show curated nearby landmarks.",
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, start = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = homeSecondaryTextColor()
        )
    }

    if (nearbyPlaces.isNotEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            nearbyPlaces.take(3).forEach { place ->
                Surface(
                    onClick = { onOpenNearbyMap(place.id) },
                    shape = RoundedCornerShape(16.dp),
                    color = homeCardSurfaceColor(),
                    border = BorderStroke(
                        1.dp,
                        HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.38f else 0.75f)
                    ),
                    shadowElevation = 1.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            role = Role.Button
                            contentDescription = "${place.name}, ${place.description}, ${place.distance}"
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .background(HomeDiscoverColors.sage.copy(alpha = 0.12f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(HomeDiscoverColors.sage, CircleShape)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = place.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = homePrimaryTextColor(),
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = place.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = homeSecondaryTextColor(),
                                maxLines = 1
                            )
                        }
                        Text(
                            text = place.distance,
                            style = MaterialTheme.typography.labelLarge,
                            color = HomeDiscoverColors.sage
                        )
                        Icon(
                            imageVector = Icons.Outlined.ChevronRight,
                            contentDescription = null,
                            tint = homeSecondaryTextColor(),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = homeCardSurfaceColor(),
            border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "No curated nearby landmarks found",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = homePrimaryTextColor()
                )
                Text(
                    text = "Try increasing the search radius.",
                    style = MaterialTheme.typography.bodySmall,
                    color = homeSecondaryTextColor()
                )
            }
        }
    }
}


@Composable
fun NearbyMapScreen(
    onBack: () -> Unit,
    initialSelectedPlaceId: String? = null
) {
    val context = LocalContext.current
    val mapsOn = rememberMapsApiConfigured()
    val hasLocationPermission = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val locationManager = context.getSystemService(LocationManager::class.java)
    val location = if (hasLocationPermission) {
        locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            ?: locationManager?.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
    } else {
        null
    }
    LaunchedEffect(mapsOn, hasLocationPermission, location != null) {
        Observability.record(
            name = "nearby_map_opened",
            attributes = mapOf(
                "mapsReady" to mapsOn.toString(),
                "hasLocationPermission" to hasLocationPermission.toString(),
                "hasLocationFix" to (location != null).toString()
            )
        )
    }
    var selectedRadiusKm by remember { mutableIntStateOf(5) }
    var selectedPlaceId by remember(initialSelectedPlaceId) { mutableStateOf(initialSelectedPlaceId) }
    var refreshTick by remember { mutableIntStateOf(0) }
    val radiusOptions = remember { listOf(1, 3, 5, 10) }
    val markers = remember(location, hasLocationPermission, selectedRadiusKm, refreshTick) {
        // View map: show all landmarks found within selected radius.
        nearbyPlaces(location = location, radiusKm = selectedRadiusKm.toDouble())
    }
    val selectedPlace = remember(markers, selectedPlaceId) {
        markers.firstOrNull { it.id == selectedPlaceId } ?: markers.firstOrNull()
    }

    LaunchedEffect(markers) {
        if (markers.isNotEmpty() && markers.none { it.id == selectedPlaceId }) {
            selectedPlaceId = markers.first().id
        }
        if (markers.isEmpty()) selectedPlaceId = null
    }

    AuthFlowBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SecondaryScreenHeader(
                title = "Nearby places map",
                subtitle = "Pan and zoom through the curated nearby catalog.",
                onBack = onBack
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(radiusOptions) { radius ->
                    val selected = radius == selectedRadiusKm
                    Surface(
                        onClick = { selectedRadiusKm = radius },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) HomeDiscoverColors.sage.copy(alpha = 0.16f) else homeCardSurfaceColor(),
                        border = BorderStroke(
                            1.dp,
                            if (selected) HomeDiscoverColors.sage.copy(alpha = 0.55f)
                            else HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.4f else 0.78f)
                        ),
                        tonalElevation = 0.dp,
                        shadowElevation = if (selected) 1.dp else 0.dp,
                        modifier = Modifier.semantics {
                            contentDescription = "Show places within $radius kilometer"
                        }
                    ) {
                        Text(
                            text = "$radius km",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) HomeDiscoverColors.sage else homeSecondaryTextColor(),
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                        )
                    }
                }
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = homeCardSurfaceColor(),
                border = BorderStroke(
                    1.dp,
                    HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.4f else 0.82f)
                ),
                shadowElevation = 2.dp,
                tonalElevation = 0.dp
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (mapsOn) {
                        NearbyPlacesGoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            location = location,
                            places = markers,
                            hasLocationPermission = hasLocationPermission,
                            gestureInteractionEnabled = true,
                            contentPaddingBottomDp = 96f,
                            selectedPlaceId = selectedPlaceId,
                            onPlaceSelected = { selectedPlaceId = it.id }
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Map is unavailable for this build. Configure a restricted Maps API key and retry.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = homeSecondaryTextColor(),
                                textAlign = TextAlign.Center
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 8.dp)
                            ) {
                                OutlinedButton(onClick = { refreshTick += 1 }) {
                                    Text("Retry")
                                }
                                TextButton(onClick = onBack) {
                                    Text("Back")
                                }
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = HomeDiscoverColors.parchmentAlt.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = 0.62f))
                    ) {
                        Text(
                            text = when {
                                !hasLocationPermission -> "Location needed"
                                location == null -> "Waiting for location"
                                else -> "${markers.size} places · ${selectedRadiusKm} km radius"
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = homeSecondaryTextColor()
                        )
                    }
                }
            }

            if (!hasLocationPermission) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = homeCardSurfaceColor(),
                    border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = 0.72f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Location access is needed to show curated nearby landmarks.",
                            style = MaterialTheme.typography.bodySmall,
                            color = homeSecondaryTextColor()
                        )
                        TextButton(
                            onClick = {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                )
                            }
                        ) {
                            Text("Open app settings")
                        }
                    }
                }
            }

            if (hasLocationPermission && location == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = homeCardSurfaceColor(),
                    border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = 0.72f))
                ) {
                    Text(
                        text = "Waiting for a recent location fix. Move outdoors or open device location settings if this takes too long.",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.bodySmall,
                        color = homeSecondaryTextColor()
                    )
                }
            }

            if (selectedPlace != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = homeCardSurfaceColor(),
                    border = BorderStroke(1.dp, HomeDiscoverColors.sage.copy(alpha = 0.42f)),
                    shadowElevation = 1.dp,
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = selectedPlace.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = homePrimaryTextColor()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = selectedPlace.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = homeSecondaryTextColor()
                            )
                            Text(
                                text = "• ${selectedPlace.distance}",
                                style = MaterialTheme.typography.bodySmall,
                                color = HomeDiscoverColors.sage
                            )
                        }
                    }
                }
            }

            if (markers.isEmpty()) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = homeCardSurfaceColor(),
                    border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = 0.72f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = when {
                                !hasLocationPermission -> "Location access needed"
                                location == null -> "Waiting for location"
                                else -> "No curated nearby landmarks found"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = homePrimaryTextColor()
                        )
                        Text(
                            text = when {
                                !hasLocationPermission -> "Grant fine location access to calculate places near you."
                                location == null -> "The app needs a recent device fix before it can calculate curated nearby landmarks."
                                else -> "Try increasing the search radius or move closer to the curated coverage area."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = homeSecondaryTextColor()
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(bottom = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(markers, key = { it.id }) { place ->
                        val isSelected = place.id == selectedPlaceId
                        Surface(
                            onClick = { selectedPlaceId = place.id },
                            shape = RoundedCornerShape(16.dp),
                            color = homeCardSurfaceColor(),
                            border = BorderStroke(
                                1.dp,
                                if (isSelected) HomeDiscoverColors.sage.copy(alpha = 0.5f)
                                else HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.38f else 0.72f)
                            ),
                            shadowElevation = if (isSelected) 1.dp else 0.dp,
                            tonalElevation = 0.dp,
                            modifier = Modifier.semantics {
                                role = Role.Button
                                contentDescription = "${place.name}, ${place.description}, ${place.distance}"
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(
                                            if (isSelected) HomeDiscoverColors.sage.copy(alpha = 0.2f)
                                            else HomeDiscoverColors.sage.copy(alpha = 0.12f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(if (isSelected) 9.dp else 8.dp)
                                            .background(HomeDiscoverColors.sage, CircleShape)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = homePrimaryTextColor(),
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                                    )
                                    Text(
                                        text = place.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = homeSecondaryTextColor(),
                                        maxLines = 1
                                    )
                                }
                                Text(
                                    text = place.distance,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HomeDiscoverColors.sage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
