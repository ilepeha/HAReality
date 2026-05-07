package com.heritage.feature.home

import android.app.DatePickerDialog
import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.heritage.data.content.AuthResult
import com.heritage.data.content.LocalAuthRules
import com.heritage.data.content.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RegistrationUiState(
    val email: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val firstName: String = "",
    val lastName: String = "",
    val birthDate: String = "",
    val verificationCode: String = "",
    val awaitingVerification: Boolean = false,
    val submitting: Boolean = false,
    val emailError: String? = null,
    val passwordError: String? = null,
    val confirmPasswordError: String? = null,
    val firstNameError: String? = null,
    val lastNameError: String? = null,
    val birthDateError: String? = null,
    val verificationCodeError: String? = null,
    val message: String? = null
)

@HiltViewModel
class RegistrationViewModel @Inject constructor(
    private val userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(RegistrationUiState())
    val uiState: StateFlow<RegistrationUiState> = _uiState.asStateFlow()

    fun updateEmail(value: String) = _uiState.update {
        it.copy(email = value, emailError = null, message = null)
    }

    fun updatePassword(value: String) = _uiState.update {
        it.copy(password = value, passwordError = null, confirmPasswordError = null, message = null)
    }

    fun updateConfirmPassword(value: String) = _uiState.update {
        it.copy(confirmPassword = value, confirmPasswordError = null, message = null)
    }

    fun updateFirstName(value: String) = _uiState.update { it.copy(firstName = value, firstNameError = null, message = null) }
    fun updateLastName(value: String) = _uiState.update { it.copy(lastName = value, lastNameError = null, message = null) }
    fun updateBirthDate(value: String) = _uiState.update { it.copy(birthDate = value, birthDateError = null, message = null) }
    fun updateVerificationCode(value: String) = _uiState.update {
        it.copy(
            verificationCode = value.filter(Char::isDigit).take(6),
            verificationCodeError = null,
            message = null
        )
    }

    fun register(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val email = LocalAuthRules.normalizeEmail(snapshot.email)
            val password = snapshot.password
            val confirmPassword = snapshot.confirmPassword
            val firstName = snapshot.firstName
            val lastName = snapshot.lastName
            val birthDate = snapshot.birthDate

            val emailError = when {
                email.isBlank() -> "Email is required."
                !Patterns.EMAIL_ADDRESS.matcher(email).matches() -> "Enter a valid email address."
                else -> null
            }
            val passwordError = LocalAuthRules.validateStrongPassword(password)?.message
            val confirmPasswordError = when {
                confirmPassword.isBlank() -> "Confirm your password."
                confirmPassword != password -> "Passwords do not match."
                else -> null
            }
            val firstNameError = LocalAuthRules.validateName("First name", firstName, required = false)?.message
            val lastNameError = LocalAuthRules.validateName("Last name", lastName, required = false)?.message
            val birthDateError = LocalAuthRules.validateBirthDate(birthDate)?.message
            if (
                emailError != null ||
                passwordError != null ||
                confirmPasswordError != null ||
                firstNameError != null ||
                lastNameError != null ||
                birthDateError != null
            ) {
                _uiState.update {
                    it.copy(
                        emailError = emailError,
                        passwordError = passwordError,
                        confirmPasswordError = confirmPasswordError,
                        firstNameError = firstNameError,
                        lastNameError = lastNameError,
                        birthDateError = birthDateError,
                        message = null
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    email = email,
                    submitting = true,
                    message = null,
                    emailError = null,
                    passwordError = null,
                    confirmPasswordError = null,
                    firstNameError = null,
                    lastNameError = null,
                    birthDateError = null
                )
            }
            when (val result = userPreferencesStore.register(email, password, firstName, lastName, birthDate)) {
                is AuthResult.Success -> {
                    _uiState.update { it.copy(submitting = false, message = null) }
                    onSuccess()
                }
                is AuthResult.VerificationRequired -> {
                    _uiState.update {
                        it.copy(
                            submitting = false,
                            awaitingVerification = true,
                            message = result.message
                        )
                    }
                }
                is AuthResult.Failure -> {
                    _uiState.update { it.copy(submitting = false, message = result.message) }
                }
            }
        }
    }

    fun verifyCode(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val snapshot = uiState.value
            val code = snapshot.verificationCode
            if (code.length != 6) {
                _uiState.update { it.copy(verificationCodeError = "Enter the 6-digit verification code.") }
                return@launch
            }
            _uiState.update { it.copy(submitting = true, verificationCodeError = null, message = null) }
            when (val result = userPreferencesStore.verifyEmailCode(snapshot.email, code)) {
                is AuthResult.Success -> {
                    _uiState.update { it.copy(submitting = false, awaitingVerification = false, message = null) }
                    onSuccess()
                }
                is AuthResult.VerificationRequired -> {
                    _uiState.update { it.copy(submitting = false, message = result.message) }
                }
                is AuthResult.Failure -> {
                    _uiState.update { it.copy(submitting = false, verificationCodeError = result.message) }
                }
            }
        }
    }
}

@Composable
fun RegistrationScreen(
    onBackToSignIn: () -> Unit,
    onRegistered: () -> Unit,
    viewModel: RegistrationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val calendar = Calendar.getInstance()
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var confirmPasswordVisible by rememberSaveable { mutableStateOf(false) }

    val normalizedEmail = LocalAuthRules.normalizeEmail(state.email)
    val emailErrorLive = when {
        normalizedEmail.isBlank() -> "Email is required."
        !LocalAuthRules.isValidEmail(normalizedEmail) -> "Enter a valid email address."
        else -> null
    }
    val passwordErrorLive = LocalAuthRules.validateStrongPassword(state.password)?.message
    val confirmPasswordErrorLive = when {
        state.confirmPassword.isBlank() -> "Confirm your password."
        state.confirmPassword != state.password -> "Passwords do not match."
        else -> null
    }
    val firstNameErrorLive = LocalAuthRules.validateName("First name", state.firstName, required = false)?.message
    val lastNameErrorLive = LocalAuthRules.validateName("Last name", state.lastName, required = false)?.message
    val birthDateErrorLive = LocalAuthRules.validateBirthDate(state.birthDate)?.message
    val passwordStrength = listOf(
        state.password.length >= 8,
        state.password.any(Char::isUpperCase),
        state.password.any(Char::isLowerCase),
        state.password.any(Char::isDigit),
        state.password.any { !it.isLetterOrDigit() }
    ).count { it }
    val passwordReady = passwordStrength == 5
    val canSubmit = !state.submitting &&
        !state.awaitingVerification &&
        emailErrorLive == null &&
        passwordErrorLive == null &&
        confirmPasswordErrorLive == null
    val canVerify = !state.submitting && state.awaitingVerification && state.verificationCode.length == 6

    AuthFlowBackground {
        AuthScrollableScreenColumn(verticalSpacingDp = 16) {
            IconButton(
                onClick = onBackToSignIn,
                enabled = !state.submitting,
                modifier = Modifier
                    .align(Alignment.Start)
                    .semantics {
                        contentDescription = "Back to sign in"
                    }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                    contentDescription = null,
                    tint = HomeDiscoverColors.sage
                )
            }

            AuthBrandBlock(titleStyleSize = BrandTitleSize.Small)

            Text(
                text = "Create your account",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = homePrimaryTextColor(),
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                text = "Use your email as your username. You can add personal details now or complete them later.",
                style = MaterialTheme.typography.bodyMedium,
                color = homeSecondaryTextColor(),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            PremiumAuthOutlinedTextField(
                value = state.email,
                onValueChange = viewModel::updateEmail,
                label = { Text("Email") },
                placeholder = { Text("you@example.com") },
                isError = state.emailError != null,
                supportingText = if (state.emailError != null || emailErrorLive != null) {
                    { Text(state.emailError ?: emailErrorLive.orEmpty()) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.submitting
            )

            PremiumAuthOutlinedTextField(
                value = state.password,
                onValueChange = viewModel::updatePassword,
                label = { Text("Password") },
                placeholder = { Text("Create a password") },
                visualTransformation = if (passwordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { passwordVisible = !passwordVisible },
                        enabled = !state.submitting
                    ) {
                        Icon(
                            imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (passwordVisible) "Hide password" else "Show password"
                        )
                    }
                },
                isError = state.passwordError != null,
                supportingText = {
                    when {
                        state.passwordError != null -> Text(state.passwordError!!)
                        passwordErrorLive != null -> Text(passwordErrorLive)
                        else -> Text("Use at least 8 characters, one uppercase, one lowercase, one number, and one symbol.")
                    }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.submitting
            )
            Text(
                text = when (passwordStrength) {
                    0, 1 -> "Password strength: weak"
                    2, 3 -> "Password strength: medium"
                    4 -> "Password strength: good"
                    else -> "Password strength: strong"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (passwordReady) HomeDiscoverColors.sage else homeSecondaryTextColor(),
                modifier = Modifier.fillMaxWidth()
            )
            PremiumAuthOutlinedTextField(
                value = state.confirmPassword,
                onValueChange = viewModel::updateConfirmPassword,
                label = { Text("Confirm password") },
                placeholder = { Text("Re-enter your password") },
                visualTransformation = if (confirmPasswordVisible) {
                    VisualTransformation.None
                } else {
                    PasswordVisualTransformation()
                },
                trailingIcon = {
                    IconButton(
                        onClick = { confirmPasswordVisible = !confirmPasswordVisible },
                        enabled = !state.submitting
                    ) {
                        Icon(
                            imageVector = if (confirmPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = if (confirmPasswordVisible) "Hide confirm password" else "Show confirm password"
                        )
                    }
                },
                isError = state.confirmPasswordError != null,
                supportingText = if (state.confirmPasswordError != null || confirmPasswordErrorLive != null) {
                    { Text(state.confirmPasswordError ?: confirmPasswordErrorLive.orEmpty()) }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.submitting
            )

            AuthOptionalSectionDividerLabel("Optional profile details")

            PremiumAuthOutlinedTextField(
                value = state.firstName,
                onValueChange = viewModel::updateFirstName,
                label = { Text("First name") },
                placeholder = { Text("Optional") },
                isError = state.firstNameError != null || firstNameErrorLive != null,
                supportingText = if (state.firstNameError != null || firstNameErrorLive != null) {
                    ({ Text(state.firstNameError ?: firstNameErrorLive.orEmpty()) })
                } else null,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.submitting
            )
            PremiumAuthOutlinedTextField(
                value = state.lastName,
                onValueChange = viewModel::updateLastName,
                label = { Text("Last name") },
                placeholder = { Text("Optional") },
                isError = state.lastNameError != null || lastNameErrorLive != null,
                supportingText = if (state.lastNameError != null || lastNameErrorLive != null) {
                    ({ Text(state.lastNameError ?: lastNameErrorLive.orEmpty()) })
                } else null,
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.submitting
            )
            PremiumAuthOutlinedTextField(
                value = state.birthDate,
                onValueChange = { viewModel.updateBirthDate(LocalAuthRules.normalizeBirthDateInput(it)) },
                label = { Text("Date of birth") },
                placeholder = { Text("Optional (DD.MM.YYYY)") },
                isError = state.birthDateError != null || birthDateErrorLive != null,
                supportingText = if (state.birthDateError != null || birthDateErrorLive != null) {
                    ({ Text(state.birthDateError ?: birthDateErrorLive.orEmpty()) })
                } else {
                    ({ Text("You can type a date or pick from calendar.") })
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                trailingIcon = {
                    IconButton(
                        enabled = !state.submitting,
                        onClick = {
                            val selected = LocalAuthRules.parseBirthDateOrNull(state.birthDate)
                            val initialYear = selected?.year ?: calendar.get(Calendar.YEAR)
                            val initialMonth = selected?.monthValue?.minus(1) ?: calendar.get(Calendar.MONTH)
                            val initialDay = selected?.dayOfMonth ?: calendar.get(Calendar.DAY_OF_MONTH)
                            DatePickerDialog(
                                context,
                                { _, year, month, day ->
                                    viewModel.updateBirthDate("%02d.%02d.%04d".format(day, month + 1, year))
                                },
                                initialYear,
                                initialMonth,
                                initialDay
                            ).apply {
                                datePicker.maxDate = System.currentTimeMillis()
                            }.show()
                        },
                        modifier = Modifier.semantics { contentDescription = "Pick date of birth" }
                    ) {
                        Icon(Icons.Outlined.CalendarToday, contentDescription = null)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { focus ->
                        if (!focus.isFocused && state.birthDate.isNotBlank()) {
                            viewModel.updateBirthDate(state.birthDate.trim())
                        }
                    },
                enabled = !state.submitting
            )

            Spacer(modifier = Modifier.height(12.dp))

            SageAuthPrimaryButton(
                text = if (state.submitting) "Creating account…" else "Create account",
                onClick = { viewModel.register(onRegistered) },
                enabled = canSubmit
            )
            if (state.awaitingVerification) {
                PremiumAuthOutlinedTextField(
                    value = state.verificationCode,
                    onValueChange = viewModel::updateVerificationCode,
                    label = { Text("Verification code") },
                    placeholder = { Text("Enter 6-digit code") },
                    isError = state.verificationCodeError != null,
                    supportingText = if (state.verificationCodeError != null) {
                        { Text(state.verificationCodeError!!) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.submitting
                )
                SageAuthPrimaryButton(
                    text = if (state.submitting) "Verifying…" else "Verify email",
                    onClick = { viewModel.verifyCode(onRegistered) },
                    enabled = canVerify
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Already have an account? ",
                    style = MaterialTheme.typography.bodyMedium,
                    color = homeSecondaryTextColor()
                )
                TextButton(
                    onClick = onBackToSignIn,
                    colors = ButtonDefaults.textButtonColors(contentColor = HomeDiscoverColors.sage),
                    modifier = Modifier
                        .semantics { contentDescription = "Already have an account? Sign in" },
                    enabled = !state.submitting
                ) {
                    Text(
                        text = "Sign in",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            state.message?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.fillMaxWidth(),
                    fontWeight = FontWeight.Medium
                )
            }

            AuthTrustNote(
                "You can update your personal details anytime in Account settings. " +
                    "Your information helps personalize your historical discoveries."
            )
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
