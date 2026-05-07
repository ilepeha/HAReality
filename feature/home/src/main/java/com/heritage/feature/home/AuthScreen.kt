package com.heritage.feature.home

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.heritage.data.content.AuthResult
import com.heritage.data.content.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.compose.foundation.shape.RoundedCornerShape

data class AuthUiState(
    val loading: Boolean = true,
    val submitting: Boolean = false,
    val hasSession: Boolean = false,
    val emailInput: String = "",
    val passwordInput: String = "",
    val message: String? = null
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val preferences = userPreferencesStore.preferences.first()
            _uiState.update {
                it.copy(
                    loading = false,
                    hasSession = preferences.accessMode != null,
                    emailInput = ""
                )
            }
        }
    }

    fun onEmailChanged(value: String) {
        _uiState.update { it.copy(emailInput = value, message = null) }
    }

    fun onPasswordChanged(value: String) {
        _uiState.update { it.copy(passwordInput = value, message = null) }
    }

    fun login(onSuccess: () -> Unit) {
        viewModelScope.launch {
            val email = uiState.value.emailInput.trim()
            val password = uiState.value.passwordInput
            if (!email.contains("@")) {
                _uiState.update { it.copy(message = "Please enter a valid email.") }
                return@launch
            }
            _uiState.update { it.copy(submitting = true, message = null) }
            when (val result = userPreferencesStore.login(email, password)) {
                is AuthResult.Success -> {
                    _uiState.update { it.copy(hasSession = true, submitting = false, message = null) }
                    onSuccess()
                }
                is AuthResult.VerificationRequired -> {
                    _uiState.update { it.copy(submitting = false, message = result.message) }
                }
                is AuthResult.Failure -> {
                    _uiState.update { it.copy(submitting = false, message = result.message) }
                }
            }
        }
    }
}

@Composable
fun AuthScreen(
    onAuthenticated: () -> Unit,
    onOpenRegistration: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(state.loading, state.hasSession) {
        if (!state.loading && state.hasSession) {
            onAuthenticated()
        }
    }

    if (state.loading) {
        AuthFlowBackground {
            AuthScrollableScreenColumn {
                Text(
                    text = stringResource(R.string.auth_loading),
                    style = MaterialTheme.typography.bodyLarge,
                    color = homeSecondaryTextColor(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        return
    }

    val sage = HomeDiscoverColors.sage
    AuthFlowBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                AuthBrandBlock()

                PremiumAuthOutlinedTextField(
                    value = state.emailInput,
                    onValueChange = viewModel::onEmailChanged,
                    label = { Text(stringResource(R.string.auth_email_label)) },
                    placeholder = { Text(stringResource(R.string.auth_email_placeholder)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.submitting
                )

                PremiumAuthOutlinedTextField(
                    value = state.passwordInput,
                    onValueChange = viewModel::onPasswordChanged,
                    label = { Text(stringResource(R.string.auth_password_label)) },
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
                                contentDescription = if (passwordVisible) {
                                    stringResource(R.string.auth_cd_hide_password)
                                } else {
                                    stringResource(R.string.auth_cd_show_password)
                                }
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !state.submitting
                )

                state.message?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                SageAuthPrimaryButton(
                    text = if (state.submitting) {
                        stringResource(R.string.auth_signing_in)
                    } else {
                        stringResource(R.string.auth_log_in)
                    },
                    onClick = { viewModel.login(onAuthenticated) },
                    enabled = !state.submitting
                )

                TextButton(
                    onClick = onOpenRegistration,
                    enabled = !state.submitting,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.textButtonColors(contentColor = sage)
                ) {
                    Text(
                        text = stringResource(R.string.auth_create_account),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}
