package com.example.spotit

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.spotit.core.designsystem.SpotItLoadingState
import com.example.spotit.core.designsystem.SpotItTheme
import com.example.spotit.core.navigation.SpotItNavHost
import com.example.spotit.core.navigation.SpotItRoutes
import com.example.spotit.data.local.preferences.UserPreferencesDataStore
import com.example.spotit.domain.model.ThemePreference
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    @Inject lateinit var preferencesDataStore: UserPreferencesDataStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val prefs by preferencesDataStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = null)

            val loadedPrefs = prefs
            val darkTheme = when (loadedPrefs?.themePreference) {
                ThemePreference.LIGHT -> false
                ThemePreference.DARK -> true
                else -> isSystemInDarkTheme()
            }

            SpotItTheme(darkTheme = darkTheme) {
                if (loadedPrefs == null) {
                    SpotItLoadingState()
                } else {
                    val startDestination = if (loadedPrefs.onboardingCompleted) {
                        SpotItRoutes.HOME
                    } else {
                        SpotItRoutes.ONBOARDING
                    }
                    SpotItNavHost(startDestination = startDestination)
                }
            }
        }
    }
}
