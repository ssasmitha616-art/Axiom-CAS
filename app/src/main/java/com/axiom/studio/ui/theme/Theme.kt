package com.axiom.studio.ui.theme

import android.app.Activity
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

@Composable
fun AxiomTheme(
    themeMode: ThemeMode = ThemeSettingsManager.themeMode,
    accentTheme: AccentTheme = ThemeSettingsManager.accentTheme,
    content: @Composable () -> Unit
) {
    val primaryAccent = accentTheme.color

    val colorScheme = when (themeMode) {
        ThemeMode.LIGHT -> lightColorScheme(
            primary = primaryAccent,
            secondary = AmberGold,
            tertiary = DeepViolet,
            background = LightBackground,
            surface = LightSurface,
            surfaceVariant = LightSurfaceVariant,
            onPrimary = Color.White,
            onSecondary = Color.Black,
            onBackground = LightTextPrimary,
            onSurface = LightTextPrimary,
            onSurfaceVariant = LightTextSecondary
        )
        ThemeMode.CYBERPUNK -> darkColorScheme(
            primary = primaryAccent,
            secondary = Color(0xFFFF007F), // Neon Magenta
            tertiary = Color(0xFF76FF03),  // Neon Lime
            background = CyberBackground,
            surface = CyberSurface,
            surfaceVariant = CyberSurfaceVariant,
            onPrimary = Color.Black,
            onSecondary = Color.Black,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            onSurfaceVariant = TextSecondary
        )
        ThemeMode.SOLARIZED -> darkColorScheme(
            primary = primaryAccent,
            secondary = Color(0xFF2AA198), // Cyan/Teal
            tertiary = Color(0xFFCB4B16),  // Orange
            background = SolarBackground,
            surface = SolarSurface,
            surfaceVariant = SolarSurfaceVariant,
            onPrimary = Color.Black,
            onSecondary = Color.White,
            onBackground = Color(0xFF93A1A1),
            onSurface = Color(0xFF839496),
            onSurfaceVariant = Color(0xFF657B83)
        )
        ThemeMode.DARK -> darkColorScheme(
            primary = primaryAccent,
            secondary = AmberGold,
            tertiary = DeepViolet,
            background = DarkBackground,
            surface = DarkSurface,
            surfaceVariant = DarkSurfaceVariant,
            onPrimary = DarkBackground,
            onSecondary = DarkBackground,
            onBackground = TextPrimary,
            onSurface = TextPrimary,
            onSurfaceVariant = TextSecondary
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            val isLight = themeMode == ThemeMode.LIGHT
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = isLight
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
