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

@Composable
fun AccountSettingsScreen(
    onBack: () -> Unit,
    onHome: () -> Unit,
    onAiChat: () -> Unit,
    onCameraAr: () -> Unit,
    onHistory: () -> Unit,
    onLoggedOut: () -> Unit,
    onOpenPersonalInfo: () -> Unit,
    onOpenSecurity: () -> Unit,
    onOpenSaved: () -> Unit,
    viewModel: AccountSettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle(initialValue = null)
    val sage = HomeDiscoverColors.sage
    val borderAlpha = if (isSystemInDarkTheme()) 0.4f else 0.82f

    val displayName = prefs?.let { p ->
        "${p.accountFirstName.orEmpty()} ${p.accountLastName.orEmpty()}".trim()
            .ifBlank { p.accountEmail?.substringBefore("@") ?: "Account" }
    } ?: "…"
    val email = prefs?.accountEmail.orEmpty()
    val initials = displayName
        .split(" ")
        .mapNotNull { it.firstOrNull()?.uppercaseChar()?.toString() }
        .take(2)
        .joinToString("")
        .ifBlank { "?" }

    Box(modifier = Modifier.fillMaxSize()) {
        AuthFlowBackground {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 148.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Header: back (left) + logout (right)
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
                        onClick = { viewModel.logout(onLoggedOut) },
                        shape = CircleShape,
                        color = homeCardSurfaceColor(),
                        border = BorderStroke(1.dp, LogoutDangerOutline.copy(alpha = 0.75f)),
                        modifier = Modifier.size(42.dp),
                        shadowElevation = 1.dp,
                        tonalElevation = 0.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Logout,
                                contentDescription = "Log out",
                                tint = LogoutDangerContent
                            )
                        }
                    }
                }

                // Avatar + user info
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = sage.copy(alpha = 0.15f),
                        border = BorderStroke(1.5.dp, sage.copy(alpha = 0.35f)),
                        modifier = Modifier.size(72.dp)
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = sage
                            )
                        }
                    }
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = homePrimaryTextColor(),
                        textAlign = TextAlign.Center
                    )
                    if (email.isNotBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = homeSecondaryTextColor(),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                // Navigation rows
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AccountNavRow(
                        icon = Icons.Outlined.PersonOutline,
                        title = "Personal Information",
                        subtitle = "Name, birthday, and email address",
                        onClick = onOpenPersonalInfo
                    )
                    AccountNavRow(
                        icon = Icons.Outlined.Lock,
                        title = "Security",
                        subtitle = "Password and account security",
                        onClick = onOpenSecurity
                    )
                    AccountNavRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = "Saved",
                        subtitle = "Your saved places and objects",
                        onClick = onOpenSaved
                    )
                }
            }
        }
        MainBottomNavigationBar(
            currentAccountSelected = true,
            onHome = onHome,
            onAiChat = onAiChat,
            onCameraAr = onCameraAr,
            onHistory = onHistory,
            onAccount = {}
        )
    }
}

@HiltViewModel
class AccountSettingsViewModel @Inject constructor(
    private val userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    val preferences: Flow<UserPreferences> = userPreferencesStore.preferences

    fun saveProfile(
        email: String,
        firstName: String,
        lastName: String,
        birthDate: String,
        onResult: (String, Boolean) -> Unit
    ) {
        viewModelScope.launch {
            when (val result = userPreferencesStore.updateAccountProfile(email, firstName, lastName, birthDate)) {
                is AuthResult.Success -> onResult("Profile saved.", true)
                is AuthResult.VerificationRequired -> onResult(result.message, false)
                is AuthResult.Failure -> onResult(result.message, false)
            }
        }
    }

    fun logout(onComplete: () -> Unit) {
        viewModelScope.launch {
            userPreferencesStore.logout()
            onComplete()
        }
    }

    fun changePassword(currentPassword: String, newPassword: String, onResult: (String, Boolean) -> Unit) {
        viewModelScope.launch {
            when (val result = userPreferencesStore.changePassword(currentPassword, newPassword)) {
                is AuthResult.Success -> onResult("Password changed.", true)
                is AuthResult.VerificationRequired -> onResult(result.message, false)
                is AuthResult.Failure -> onResult(result.message, false)
            }
        }
    }
}


@Composable
private fun AccountNavRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val sage = HomeDiscoverColors.sage
    val borderAlpha = if (isSystemInDarkTheme()) 0.4f else 0.82f
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = homeCardSurfaceColor(),
        border = BorderStroke(1.dp, HomeDiscoverColors.borderParchment.copy(alpha = borderAlpha)),
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button },
        tonalElevation = 0.dp,
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = sage.copy(alpha = 0.12f),
                modifier = Modifier.size(42.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = sage,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = homePrimaryTextColor()
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = homeSecondaryTextColor()
                )
            }
            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = sage.copy(alpha = 0.45f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
fun PersonalInformationScreen(
    onBack: () -> Unit,
    viewModel: AccountSettingsViewModel = hiltViewModel()
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle(initialValue = null)
    var email by remember { mutableStateOf("") }
    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var dateOfBirth by remember { mutableStateOf("") }
    var saveMessage by remember { mutableStateOf<String?>(null) }
    var profileBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val calendar = remember { Calendar.getInstance() }
    val sage = HomeDiscoverColors.sage

    val liveEmailError = when {
        email.isBlank() -> "Email is required."
        !LocalAuthRules.isValidEmail(email) -> "Enter a valid email address."
        else -> null
    }
    val liveFirstNameError = LocalAuthRules.validateName("First name", firstName, required = false)?.message
    val liveLastNameError = LocalAuthRules.validateName("Last name", lastName, required = false)?.message
    val liveBirthDateError = LocalAuthRules.validateBirthDate(dateOfBirth)?.message
    val canSave = !profileBusy &&
        liveEmailError == null &&
        liveFirstNameError == null &&
        liveLastNameError == null &&
        liveBirthDateError == null

    LaunchedEffect(
        prefs?.accountEmail,
        prefs?.accountFirstName,
        prefs?.accountLastName,
        prefs?.accountBirthDate
    ) {
        val profile = prefs ?: return@LaunchedEffect
        email = profile.accountEmail.orEmpty()
        firstName = profile.accountFirstName.orEmpty()
        lastName = profile.accountLastName.orEmpty()
        dateOfBirth = profile.accountBirthDate?.let {
            val parsed = LocalAuthRules.parseBirthDateOrNull(it)
            parsed?.let { v -> "%02d.%02d.%04d".format(v.dayOfMonth, v.monthValue, v.year) } ?: ""
        }.orEmpty()
    }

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
                title = "Personal Information",
                subtitle = "Manage your profile details",
                onBack = onBack
            )
            HeritageSectionCard {
                PremiumAuthOutlinedTextField(
                    value = email,
                    onValueChange = { email = it; saveMessage = null },
                    label = { Text("Email") },
                    placeholder = { Text("Account email") },
                    isError = liveEmailError != null,
                    supportingText = if (liveEmailError != null) ({ Text(liveEmailError) }) else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                PremiumAuthOutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it; saveMessage = null },
                    label = { Text("First name") },
                    placeholder = { Text("Optional") },
                    isError = liveFirstNameError != null,
                    supportingText = if (liveFirstNameError != null) ({ Text(liveFirstNameError) }) else null
                )
                PremiumAuthOutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it; saveMessage = null },
                    label = { Text("Last name") },
                    placeholder = { Text("Optional") },
                    isError = liveLastNameError != null,
                    supportingText = if (liveLastNameError != null) ({ Text(liveLastNameError) }) else null
                )
                PremiumAuthOutlinedTextField(
                    value = dateOfBirth,
                    onValueChange = {
                        dateOfBirth = LocalAuthRules.normalizeBirthDateInput(it)
                        saveMessage = null
                    },
                    label = { Text("Date of birth") },
                    placeholder = { Text("Optional (DD.MM.YYYY)") },
                    isError = liveBirthDateError != null,
                    supportingText = if (liveBirthDateError != null) {
                        ({ Text(liveBirthDateError) })
                    } else {
                        ({ Text("Type a date or pick from calendar.") })
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    trailingIcon = {
                        IconButton(onClick = {
                            val selected = LocalAuthRules.parseBirthDateOrNull(dateOfBirth)
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    dateOfBirth = "%02d.%02d.%04d".format(day, month + 1, year)
                                    saveMessage = null
                                },
                                selected?.year ?: calendar.get(Calendar.YEAR),
                                selected?.monthValue?.minus(1) ?: calendar.get(Calendar.MONTH),
                                selected?.dayOfMonth ?: calendar.get(Calendar.DAY_OF_MONTH)
                            ).apply { datePicker.maxDate = System.currentTimeMillis() }.show()
                        }) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = "Pick date of birth",
                                tint = sage
                            )
                        }
                    }
                )
                SageAuthPrimaryButton(
                    text = if (profileBusy) "Saving…" else "Save changes",
                    enabled = canSave,
                    onClick = {
                        profileBusy = true
                        viewModel.saveProfile(email, firstName, lastName, dateOfBirth) { msg, success ->
                            profileBusy = false
                            saveMessage = msg
                            if (success) email = LocalAuthRules.normalizeEmail(email)
                        }
                    }
                )
                saveMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (it.contains("saved", ignoreCase = true)) HomeDiscoverColors.sage
                        else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun SecurityScreen(
    onBack: () -> Unit,
    viewModel: AccountSettingsViewModel = hiltViewModel()
) {
    var currentPassword by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var passwordMessage by remember { mutableStateOf<String?>(null) }
    var passwordBusy by remember { mutableStateOf(false) }
    var currentPasswordVisible by remember { mutableStateOf(false) }
    var newPasswordVisible by remember { mutableStateOf(false) }
    var confirmPasswordVisible by remember { mutableStateOf(false) }
    val sage = HomeDiscoverColors.sage

    val livePasswordError = LocalAuthRules.validateStrongPassword(newPassword)?.message
    val liveConfirmPasswordError = when {
        confirmPassword.isBlank() -> "Confirm your new password."
        confirmPassword != newPassword -> "Passwords do not match."
        else -> null
    }
    val canChange = !passwordBusy &&
        currentPassword.isNotBlank() &&
        livePasswordError == null &&
        liveConfirmPasswordError == null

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
                title = "Security",
                subtitle = "Change your password",
                onBack = onBack
            )
            HeritageSectionCard {
                PremiumAuthOutlinedTextField(
                    value = currentPassword,
                    onValueChange = { currentPassword = it; passwordMessage = null },
                    label = { Text("Current password") },
                    visualTransformation = if (currentPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { currentPasswordVisible = !currentPasswordVisible }) {
                            Icon(
                                imageVector = if (currentPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (currentPasswordVisible) "Hide" else "Show"
                            )
                        }
                    }
                )
                PremiumAuthOutlinedTextField(
                    value = newPassword,
                    onValueChange = { newPassword = it; passwordMessage = null },
                    label = { Text("New password") },
                    visualTransformation = if (newPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { newPasswordVisible = !newPasswordVisible }) {
                            Icon(
                                imageVector = if (newPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (newPasswordVisible) "Hide" else "Show"
                            )
                        }
                    },
                    isError = livePasswordError != null,
                    supportingText = if (livePasswordError != null) {
                        ({ Text(livePasswordError) })
                    } else {
                        ({ Text("8+ chars, uppercase, lowercase, number, and symbol.") })
                    }
                )
                PremiumAuthOutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it; passwordMessage = null },
                    label = { Text("Confirm new password") },
                    visualTransformation = if (confirmPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { confirmPasswordVisible = !confirmPasswordVisible }) {
                            Icon(
                                imageVector = if (confirmPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (confirmPasswordVisible) "Hide" else "Show"
                            )
                        }
                    },
                    isError = liveConfirmPasswordError != null,
                    supportingText = if (liveConfirmPasswordError != null) ({ Text(liveConfirmPasswordError) }) else null
                )
                SageAuthPrimaryButton(
                    text = if (passwordBusy) "Changing…" else "Change password",
                    enabled = canChange,
                    onClick = {
                        passwordBusy = true
                        viewModel.changePassword(currentPassword, newPassword) { msg, success ->
                            passwordBusy = false
                            passwordMessage = msg
                            if (success) {
                                currentPassword = ""
                                newPassword = ""
                                confirmPassword = ""
                            }
                        }
                    }
                )
                passwordMessage?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (it.contains("changed", ignoreCase = true)) sage else MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}
