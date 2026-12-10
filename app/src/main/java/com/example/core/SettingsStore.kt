package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "fake_news_detector_prefs")

enum class ThemeMode { DARK, LIGHT, SYSTEM }

data class AppPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val defaultRegion: String = "North America",
    val showMlSignalBreakdown: Boolean = true,
    val autoSaveAnalyses: Boolean = true
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DEFAULT_REGION = stringPreferencesKey("default_region")
        val SHOW_ML_BREAKDOWN = booleanPreferencesKey("show_ml_breakdown")
        val AUTO_SAVE = booleanPreferencesKey("auto_save_analyses")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val theme = ThemeMode.entries.firstOrNull { it.name == themeStr } ?: ThemeMode.DARK
        AppPreferences(
            themeMode = theme,
            defaultRegion = prefs[Keys.DEFAULT_REGION] ?: "North America",
            showMlSignalBreakdown = prefs[Keys.SHOW_ML_BREAKDOWN] ?: true,
            autoSaveAnalyses = prefs[Keys.AUTO_SAVE] ?: true
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDefaultRegion(region: String) {
        context.dataStore.edit { it[Keys.DEFAULT_REGION] = region }
    }

    suspend fun setShowMlSignalBreakdown(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_ML_BREAKDOWN] = enabled }
    }

    suspend fun setAutoSaveAnalyses(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SAVE] = enabled }
    }
}
