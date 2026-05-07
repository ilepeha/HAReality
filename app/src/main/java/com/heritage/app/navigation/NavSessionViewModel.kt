package com.heritage.app.navigation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heritage.data.content.AccessMode
import com.heritage.data.content.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@HiltViewModel
class NavSessionViewModel @Inject constructor(
    userPreferencesStore: UserPreferencesRepository
) : ViewModel() {
    val accessMode: StateFlow<AccessMode?> = userPreferencesStore.preferences
        .map { it.accessMode }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}
