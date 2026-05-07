package com.heritage.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.heritage.app.navigation.AppNavGraph
import com.heritage.core.designsystem.HeritageTheme
import com.heritage.data.content.UserPreferences
import com.heritage.data.content.UserPreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var userPreferencesStore: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val preferences = userPreferencesStore.preferences
                .collectAsStateWithLifecycle(initialValue = UserPreferences())
                .value
            HeritageTheme(darkTheme = preferences.darkThemeEnabled) { AppNavGraph() }
        }
    }
}
