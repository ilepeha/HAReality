package com.heritage.feature.home

import com.heritage.core.testing.MainDispatcherRule
import com.heritage.data.content.AuthResult
import com.heritage.data.content.ChatMessageEntry
import com.heritage.data.content.InteractionHistoryEntry
import com.heritage.data.content.UserPreferences
import com.heritage.data.content.UserPreferencesRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AppSettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun settingsSwitchesPersistThroughRepositoryState() = runTest {
        val repository = FakeUserPreferencesRepository()
        val viewModel = AppSettingsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.setDarkThemeEnabled(true)
        viewModel.setNotificationsEnabled(false)
        viewModel.setAnalyticsEnabled(true)
        advanceUntilIdle()

        val prefs = viewModel.uiState.value.preferences
        assertTrue(prefs.darkThemeEnabled)
        assertFalse(prefs.notificationsEnabled)
        assertTrue(prefs.analyticsEnabled)
    }

    @Test
    fun toggleLanguageUsesStableSupportedLocales() = runTest {
        val repository = FakeUserPreferencesRepository()
        val viewModel = AppSettingsViewModel(repository)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect {}
        }

        viewModel.toggleLanguage()
        advanceUntilIdle()
        assertEquals("bg-BG", viewModel.uiState.value.preferences.preferredLanguageTag)

        viewModel.toggleLanguage()
        advanceUntilIdle()
        assertEquals("en-GB", viewModel.uiState.value.preferences.preferredLanguageTag)
    }
}

private class FakeUserPreferencesRepository : UserPreferencesRepository {
    private val preferencesState = MutableStateFlow(UserPreferences())

    override val preferences: Flow<UserPreferences> = preferencesState
    override val interactionHistory: Flow<List<InteractionHistoryEntry>> = MutableStateFlow(emptyList())
    override val savedItems: Flow<List<InteractionHistoryEntry>> = MutableStateFlow(emptyList())
    override val chatMessages: Flow<List<ChatMessageEntry>> = MutableStateFlow(emptyList())

    override suspend fun setPreferredLanguage(languageTag: String) {
        update { copy(preferredLanguageTag = languageTag) }
    }

    override suspend fun setAudioAutoplay(enabled: Boolean) {
        update { copy(audioAutoplay = enabled) }
    }

    override suspend fun setOfflineMode(enabled: Boolean) {
        update { copy(offlineMode = enabled) }
    }

    override suspend fun setScannerDebugEnabled(enabled: Boolean) {
        update { copy(scannerDebugEnabled = enabled) }
    }

    override suspend fun setDarkThemeEnabled(enabled: Boolean) {
        update { copy(darkThemeEnabled = enabled) }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        update { copy(notificationsEnabled = enabled) }
    }

    override suspend fun setAnalyticsEnabled(enabled: Boolean) {
        update { copy(analyticsEnabled = enabled) }
    }

    override suspend fun continueAsAccount(displayName: String) {
        update { copy(accountDisplayName = displayName) }
    }

    override suspend fun updateAccountProfile(
        email: String,
        firstName: String,
        lastName: String,
        birthDate: String
    ): AuthResult = AuthResult.Success

    override suspend fun register(
        username: String,
        password: String,
        firstName: String,
        lastName: String,
        birthDate: String
    ): AuthResult = AuthResult.Success

    override suspend fun verifyEmailCode(email: String, code: String): AuthResult = AuthResult.Success

    override suspend fun login(username: String, password: String): AuthResult = AuthResult.Success

    override suspend fun logout() {
        update { UserPreferences() }
    }

    override suspend fun changePassword(currentPassword: String, newPassword: String): AuthResult = AuthResult.Success

    override suspend fun currentAccountEmail(): String? = preferencesState.value.accountEmail

    override suspend fun addInteractionHistoryEntry(entry: InteractionHistoryEntry) = Unit

    override suspend fun deleteHistoryItem(entry: InteractionHistoryEntry) = Unit

    override suspend fun saveHistoryItem(entry: InteractionHistoryEntry) = Unit

    override suspend fun unsaveHistoryItem(entry: InteractionHistoryEntry) = Unit

    override suspend fun addChatMessage(message: ChatMessageEntry) = Unit

    override suspend fun clearChatMessages() = Unit

    private fun update(block: UserPreferences.() -> UserPreferences) {
        preferencesState.value = preferencesState.value.block()
    }
}
