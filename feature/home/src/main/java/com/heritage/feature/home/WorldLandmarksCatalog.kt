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

data class WorldLandmark(
    val id: String,
    val name: String,
    val location: String,
    val description: String,
    val imageUrl: String
)

private fun top30WorldLandmarks(): List<WorldLandmark> = listOf(
    WorldLandmark("1", "Eiffel Tower", "Paris, France", "An iconic iron tower and one of the most recognizable landmarks in the world.", "https://upload.wikimedia.org/wikipedia/commons/8/85/Tour_Eiffel_Wikimedia_Commons_%28cropped%29.jpg"),
    WorldLandmark("2", "Colosseum", "Rome, Italy", "An ancient Roman amphitheater known for its architecture and imperial history.", "https://upload.wikimedia.org/wikipedia/commons/thumb/d/de/Colosseo_2020.jpg/3840px-Colosseo_2020.jpg"),
    WorldLandmark("3", "Great Wall of China", "China", "A historic defensive structure stretching across mountains, deserts, and plains.", "https://upload.wikimedia.org/wikipedia/commons/thumb/2/23/The_Great_Wall_of_China_at_Jinshanling-edit.jpg/3840px-The_Great_Wall_of_China_at_Jinshanling-edit.jpg"),
    WorldLandmark("4", "Taj Mahal", "Agra, India", "A white marble mausoleum and one of the most famous symbols of love.", "https://upload.wikimedia.org/wikipedia/commons/1/1d/Taj_Mahal_%28Edited%29.jpeg"),
    WorldLandmark("5", "Pyramids of Giza", "Giza, Egypt", "Ancient monuments that remain among the world’s most fascinating archaeological wonders.", "https://upload.wikimedia.org/wikipedia/commons/thumb/9/96/Pyramids_of_the_Giza_Necropolis.jpg/3840px-Pyramids_of_the_Giza_Necropolis.jpg"),
    WorldLandmark("6", "Statue of Liberty", "New York, USA", "A monumental symbol of freedom standing at the entrance to New York Harbor.", "https://upload.wikimedia.org/wikipedia/commons/8/89/Front_view_of_Statue_of_Liberty_%28cropped%29.jpg"),
    WorldLandmark("7", "Machu Picchu", "Peru", "An ancient Incan citadel located high in the Andes Mountains.", "https://upload.wikimedia.org/wikipedia/commons/thumb/b/bb/Machu_Picchu%2C_2023_%28012%29.jpg/3840px-Machu_Picchu%2C_2023_%28012%29.jpg"),
    WorldLandmark("8", "Sagrada Familia", "Barcelona, Spain", "A unique basilica designed by Antoni Gaudí, known for its organic forms and rich details.", "https://upload.wikimedia.org/wikipedia/commons/2/26/%CE%A3%CE%B1%CE%B3%CF%81%CE%AC%CE%B4%CE%B1_%CE%A6%CE%B1%CE%BC%CE%AF%CE%BB%CE%B9%CE%B1_2941.jpg"),
    WorldLandmark("9", "Big Ben", "London, United Kingdom", "A famous clock tower and one of London’s most recognized architectural symbols.", "https://upload.wikimedia.org/wikipedia/commons/4/43/Elizabeth_Tower%2C_June_2022.jpg"),
    WorldLandmark("10", "Petra", "Jordan", "An ancient city carved into rose-colored rock, once a major trading hub.", "https://upload.wikimedia.org/wikipedia/commons/thumb/e/e8/Al_Deir_Petra.JPG/3840px-Al_Deir_Petra.JPG"),
    WorldLandmark("11", "Sydney Opera House", "Sydney, Australia", "A modern architectural icon known for its sail-like design.", "https://upload.wikimedia.org/wikipedia/commons/a/a0/Sydney_Australia._%2821339175489%29.jpg"),
    WorldLandmark("12", "Louvre Museum", "Paris, France", "One of the world’s largest museums, home to masterpieces from many civilizations.", "https://upload.wikimedia.org/wikipedia/commons/thumb/6/66/Louvre_Museum_Wikimedia_Commons.jpg/3840px-Louvre_Museum_Wikimedia_Commons.jpg"),
    WorldLandmark("13", "Acropolis of Athens", "Athens, Greece", "An ancient citadel containing some of the most important monuments of classical Greece.", "https://upload.wikimedia.org/wikipedia/commons/thumb/2/2c/1029_Acropolis_of_Athens_in_Greece_at_night_Photo_by_Giles_Laurent.jpg/3840px-1029_Acropolis_of_Athens_in_Greece_at_night_Photo_by_Giles_Laurent.jpg"),
    WorldLandmark("14", "Tower Bridge", "London, United Kingdom", "A historic bascule and suspension bridge crossing the River Thames.", "https://upload.wikimedia.org/wikipedia/commons/thumb/5/59/Tower_Bridge_at_Dawn.jpg/3840px-Tower_Bridge_at_Dawn.jpg"),
    WorldLandmark("15", "Neuschwanstein Castle", "Bavaria, Germany", "A romantic 19th-century castle set among mountains and forests.", "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f8/Schloss_Neuschwanstein_2013.jpg/3840px-Schloss_Neuschwanstein_2013.jpg"),
    WorldLandmark("16", "Christ the Redeemer", "Rio de Janeiro, Brazil", "A massive Art Deco statue overlooking Rio de Janeiro from Mount Corcovado.", "https://upload.wikimedia.org/wikipedia/commons/4/4f/Christ_the_Redeemer_-_Cristo_Redentor.jpg"),
    WorldLandmark("17", "Angkor Wat", "Siem Reap, Cambodia", "A vast temple complex and one of the most important archaeological sites in Southeast Asia.", "https://upload.wikimedia.org/wikipedia/commons/f/f5/Buddhist_monks_in_front_of_the_Angkor_Wat.jpg"),
    WorldLandmark("18", "Chichen Itza", "Yucatán, Mexico", "A major Mayan city known for its stepped pyramid and astronomical significance.", "https://upload.wikimedia.org/wikipedia/commons/thumb/5/51/Chichen_Itza_3.jpg/3840px-Chichen_Itza_3.jpg"),
    WorldLandmark("19", "Stonehenge", "Wiltshire, United Kingdom", "A prehistoric stone circle surrounded by mystery and ancient ritual meaning.", "https://upload.wikimedia.org/wikipedia/commons/3/3c/Stonehenge2007_07_30.jpg"),
    WorldLandmark("20", "Burj Khalifa", "Dubai, United Arab Emirates", "The world’s tallest skyscraper and a symbol of modern architectural ambition.", "https://upload.wikimedia.org/wikipedia/commons/thumb/9/90/Burj_Khalifa_%28worlds_tallest_building%29_and_the_Dubai_skyline_%2825781049892%29.jpg/3840px-Burj_Khalifa_%28worlds_tallest_building%29_and_the_Dubai_skyline_%2825781049892%29.jpg"),
    WorldLandmark("21", "Golden Gate Bridge", "San Francisco, USA", "A famous suspension bridge known for its distinctive color and dramatic setting.", "https://upload.wikimedia.org/wikipedia/commons/thumb/b/bf/Golden_Gate_Bridge_as_seen_from_Battery_East.jpg/3840px-Golden_Gate_Bridge_as_seen_from_Battery_East.jpg"),
    WorldLandmark("22", "Mount Rushmore", "South Dakota, USA", "A monumental sculpture carved into granite, depicting four U.S. presidents.", "https://upload.wikimedia.org/wikipedia/commons/thumb/8/87/Mount_Rushmore_detail_view_%28100MP%29.jpg/3840px-Mount_Rushmore_detail_view_%28100MP%29.jpg"),
    WorldLandmark("23", "Hagia Sophia", "Istanbul, Turkey", "A historic architectural masterpiece that has served as a church, mosque, and museum.", "https://upload.wikimedia.org/wikipedia/commons/4/4a/Hagia_Sophia_%28228968325%29.jpeg"),
    WorldLandmark("24", "The Forbidden City", "Beijing, China", "A vast imperial palace complex that served Chinese emperors for centuries.", "https://upload.wikimedia.org/wikipedia/commons/thumb/e/ef/The_Forbidden_City_-_View_from_Coal_Hill.jpg/3840px-The_Forbidden_City_-_View_from_Coal_Hill.jpg"),
    WorldLandmark("25", "St. Basil's Cathedral", "Moscow, Russia", "A colorful cathedral famous for its onion domes and unique architectural style.", "https://upload.wikimedia.org/wikipedia/commons/1/18/Saint_Basil%27s_Cathedral_in_Moscow.jpg"),
    WorldLandmark("26", "Alhambra", "Granada, Spain", "A palace and fortress complex known for Islamic architecture, gardens, and intricate decoration.", "https://upload.wikimedia.org/wikipedia/commons/thumb/d/de/Dawn_Charles_V_Palace_Alhambra_Granada_Andalusia_Spain.jpg/3840px-Dawn_Charles_V_Palace_Alhambra_Granada_Andalusia_Spain.jpg"),
    WorldLandmark("27", "Leaning Tower of Pisa", "Pisa, Italy", "A freestanding bell tower famous worldwide for its unintended tilt.", "https://upload.wikimedia.org/wikipedia/commons/4/4b/Italy_-_Pisa_-_Leaning_Tower.jpg"),
    WorldLandmark("28", "Notre-Dame Cathedral", "Paris, France", "A Gothic cathedral known for its towers, sculptures, stained glass, and cultural history.", "https://upload.wikimedia.org/wikipedia/commons/thumb/f/f7/Notre-Dame_de_Paris%2C_4_October_2017.jpg/3840px-Notre-Dame_de_Paris%2C_4_October_2017.jpg"),
    WorldLandmark("29", "Palace of Versailles", "Versailles, France", "A grand royal palace known for its gardens, Hall of Mirrors, and French history.", "https://upload.wikimedia.org/wikipedia/commons/d/d2/Versailles-Chateau-Jardins02.jpg"),
    WorldLandmark("30", "Moai Statues", "Easter Island, Chile", "Large stone figures created by the Rapa Nui people, facing across the island landscape.", "https://upload.wikimedia.org/wikipedia/commons/5/50/AhuTongariki.JPG")
)

@Composable
fun WorldLandmarksCatalogScreen(onBack: () -> Unit) {
    val landmarks = remember { top30WorldLandmarks() }
    AuthFlowBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            SecondaryScreenHeader(
                title = "Explore iconic places",
                subtitle = "Discover some of the world’s most recognizable landmarks.",
                onBack = onBack
            )
            landmarks.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = homeCardSurfaceColor(),
                    border = BorderStroke(
                        1.dp,
                        HomeDiscoverColors.borderParchment.copy(alpha = if (isSystemInDarkTheme()) 0.42f else 0.82f)
                    ),
                    shadowElevation = 2.dp,
                    tonalElevation = 0.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(14.dp)
                    ) {
                        LandmarkCardImage(item = item)
                        Text(
                            text = item.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = homePrimaryTextColor()
                        )
                        Text(
                            text = item.location,
                            style = MaterialTheme.typography.bodySmall,
                            color = HomeDiscoverColors.sage.copy(alpha = 0.85f)
                        )
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = homeSecondaryTextColor()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LandmarkCardImage(item: WorldLandmark) {
    Image(
        painter = painterResource(id = worldLandmarkDrawable(item.id)),
        contentDescription = item.name,
        modifier = Modifier
            .fillMaxWidth()
            .height(176.dp)
            .clip(RoundedCornerShape(20.dp)),
        contentScale = ContentScale.Crop,
        alignment = Alignment.Center
    )
}

private fun worldLandmarkDrawable(id: String): Int = when (id) {
    "1" -> R.drawable.world_01
    "2" -> R.drawable.world_02
    "3" -> R.drawable.world_03
    "4" -> R.drawable.world_04
    "5" -> R.drawable.world_05
    "6" -> R.drawable.world_06
    "7" -> R.drawable.world_07
    "8" -> R.drawable.world_08
    "9" -> R.drawable.world_09
    "10" -> R.drawable.world_10
    "11" -> R.drawable.world_11
    "12" -> R.drawable.world_12
    "13" -> R.drawable.world_13
    "14" -> R.drawable.world_14
    "15" -> R.drawable.world_15
    "16" -> R.drawable.world_16
    "17" -> R.drawable.world_17
    "18" -> R.drawable.world_18
    "19" -> R.drawable.world_19
    "20" -> R.drawable.world_20
    "21" -> R.drawable.world_21
    "22" -> R.drawable.world_22
    "23" -> R.drawable.world_23
    "24" -> R.drawable.world_24
    "25" -> R.drawable.world_25
    "26" -> R.drawable.world_26
    "27" -> R.drawable.world_27
    "28" -> R.drawable.world_28
    "29" -> R.drawable.world_29
    "30" -> R.drawable.world_30
    else -> R.drawable.world_01
}
