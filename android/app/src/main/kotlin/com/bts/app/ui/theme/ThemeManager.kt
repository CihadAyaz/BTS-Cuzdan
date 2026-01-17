package com.bts.app.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.appcompat.app.AppCompatDelegate
import com.bts.app.R

object ThemeManager {
    private const val PREFS_NAME = "theme_prefs"
    private const val KEY_THEME_MODE = "theme_mode"
    private const val KEY_COLOR_THEME = "color_theme"

    enum class ThemeMode {
        LIGHT, DARK, SYSTEM
    }

    enum class ColorTheme {
        BLUE, GREEN, PURPLE, ORANGE, RED
    }

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun applyTheme(context: Context) {
        when (getThemeMode(context)) {
            ThemeMode.LIGHT -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
            ThemeMode.DARK -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            ThemeMode.SYSTEM -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM)
        }
    }

    fun getThemeResId(context: Context): Int {
        return when (getColorTheme(context)) {
            ColorTheme.BLUE -> R.style.AppTheme_Blue
            ColorTheme.GREEN -> R.style.AppTheme_Green
            ColorTheme.PURPLE -> R.style.AppTheme_Purple
            ColorTheme.ORANGE -> R.style.AppTheme_Orange
            ColorTheme.RED -> R.style.AppTheme_Red
        }
    }

    fun setThemeMode(context: Context, mode: ThemeMode) {
        getPrefs(context).edit().putString(KEY_THEME_MODE, mode.name).apply()
        applyTheme(context)
    }

    fun getThemeMode(context: Context): ThemeMode {
        val modeName = getPrefs(context).getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return ThemeMode.valueOf(modeName ?: ThemeMode.SYSTEM.name)
    }

    fun setColorTheme(context: Context, theme: ColorTheme) {
        getPrefs(context).edit().putString(KEY_COLOR_THEME, theme.name).commit()
    }

    fun getColorTheme(context: Context): ColorTheme {
        val themeName = getPrefs(context).getString(KEY_COLOR_THEME, ColorTheme.BLUE.name)
        return ColorTheme.valueOf(themeName ?: ColorTheme.BLUE.name)
    }
}
