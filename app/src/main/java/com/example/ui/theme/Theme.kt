package com.example.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val InsColorScheme = darkColorScheme(
    primary = Accent,
    onPrimary = OnAccent,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Accent,
    secondary = SleekTextPrimary,
    onSecondary = SleekBackground,
    secondaryContainer = SleekSurfaceCardElevated,
    onSecondaryContainer = SleekTextPrimary,
    tertiary = SleekLavender,
    onTertiary = SleekBackground,
    background = SleekBackground,
    onBackground = SleekTextPrimary,
    surface = SleekSurface,
    onSurface = SleekTextPrimary,
    surfaceVariant = SleekSurfaceCard,
    onSurfaceVariant = SleekTextSecondary,
    surfaceContainer = SleekSurfaceCard,
    surfaceContainerHigh = SleekSurfaceCardElevated,
    surfaceContainerLow = SleekSurface,
    outline = SleekBorder,
    outlineVariant = SleekBorderSubtle,
    error = SleekCoral,
    onError = SleekContainerDark
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            @Suppress("DEPRECATION")
            window.statusBarColor = SleekBackground.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = SleekBackground.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = false
        }
    }

    MaterialTheme(
        colorScheme = InsColorScheme,
        typography = Typography,
        content = content
    )
}
