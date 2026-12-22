package com.example.spotit.core.designsystem

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = SpotItGreen,
    onPrimary = Color.White,
    primaryContainer = SpotItGreenContainer,
    onPrimaryContainer = SpotItOnGreenContainer,
    secondary = SpotItWarmSand,
    onSecondary = Color.White,
    secondaryContainer = SpotItWarmSandContainer,
    onSecondaryContainer = SpotItOnWarmSandContainer,
    tertiary = SpotItAmber,
    onTertiary = Color.White,
    tertiaryContainer = SpotItAmberContainer,
    background = SpotItWarmWhite,
    onBackground = SpotItTextPrimary,
    surface = SpotItSurface,
    onSurface = SpotItTextPrimary,
    surfaceVariant = SpotItSurfaceVariant,
    onSurfaceVariant = SpotItTextSecondary,
    surfaceContainerHigh = SpotItSurfaceContainerHigh,
    surfaceContainerLow = SpotItWarmWhite,
    outline = SpotItOutline,
    outlineVariant = SpotItOutlineVariant,
    error = SpotItError,
    onError = Color.White,
    errorContainer = SpotItErrorContainer,
    onErrorContainer = SpotItOnErrorContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = SpotItDarkPrimary,
    onPrimary = SpotItDarkOnPrimary,
    primaryContainer = SpotItDarkPrimaryContainer,
    onPrimaryContainer = SpotItDarkOnPrimaryContainer,
    secondary = SpotItDarkSecondary,
    onSecondary = SpotItDarkOnSecondary,
    secondaryContainer = SpotItDarkSecondaryContainer,
    onSecondaryContainer = SpotItDarkTextPrimary,
    background = SpotItDarkBackground,
    onBackground = SpotItDarkTextPrimary,
    surface = SpotItDarkSurface,
    onSurface = SpotItDarkTextPrimary,
    surfaceVariant = SpotItDarkSurfaceVariant,
    onSurfaceVariant = SpotItDarkTextSecondary,
    outline = SpotItDarkOutline,
    outlineVariant = SpotItDarkSurfaceVariant
)

@Composable
fun SpotItTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = SpotItTypography,
        shapes = SpotItShapes,
        content = content
    )
}
