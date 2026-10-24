package com.axiom.studio.ui.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class ThemeMode(val title: String) {
    DARK("OLED Dark"),
    LIGHT("Clean Light"),
    CYBERPUNK("Cyberpunk Neon"),
    SOLARIZED("Solarized Dark")
}

enum class AccentTheme(val title: String, val color: Color) {
    CYAN("Neon Cyan", Color(0xFF00E5FF)),
    AMBER("Amber Gold", Color(0xFFFFB300)),
    EMERALD("Emerald Green", Color(0xFF00E676)),
    VIOLET("Deep Violet", Color(0xFFB388FF)),
    ROSE("Coral Rose", Color(0xFFFF5252))
}

object ThemeSettingsManager {
    var themeMode by mutableStateOf(ThemeMode.DARK)
    var accentTheme by mutableStateOf(AccentTheme.CYAN)

    private const val PREFS_NAME = "axiom_theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_ACCENT_THEME = "accent_theme"

    fun init(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedMode = prefs.getString(KEY_THEME_MODE, ThemeMode.DARK.name)
        val savedAccent = prefs.getString(KEY_ACCENT_THEME, AccentTheme.CYAN.name)

        themeMode = try { ThemeMode.valueOf(savedMode ?: ThemeMode.DARK.name) } catch (e: Exception) { ThemeMode.DARK }
        accentTheme = try { AccentTheme.valueOf(savedAccent ?: AccentTheme.CYAN.name) } catch (e: Exception) { AccentTheme.CYAN }
    }

    fun updateThemeMode(context: Context, mode: ThemeMode) {
        themeMode = mode
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun updateAccentTheme(context: Context, accent: AccentTheme) {
        accentTheme = accent
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_ACCENT_THEME, accent.name).apply()
    }
}
