package com.lalusic.data.prefs

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "lalusic_prefs")

enum class ThemeMode { DARK, SYSTEM, LIGHT }

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: String = "#A855F7",
    val excludedFolders: Set<String> = emptySet(),
    val eqPreset: String = "Normal",
    val bassBoost: Boolean = false,
    val virtualizer: Boolean = false,
    val resumeOnStart: Boolean = false,
    val gapless: Boolean = true,
    val skipSilence: Boolean = false
)

class SettingsStore(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme")
        val ACCENT = stringPreferencesKey("accent_color")
        val EXCLUDED = stringPreferencesKey("excluded_folders")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val BASS_BOOST = booleanPreferencesKey("bass_boost")
        val VIRTUALIZER = booleanPreferencesKey("virtualizer")
        val RESUME = booleanPreferencesKey("resume_on_start")
        val GAPLESS = booleanPreferencesKey("gapless")
        val SKIP_SILENCE = booleanPreferencesKey("skip_silence")
        val ONBOARDED = booleanPreferencesKey("onboarded")
        val LAST_SEARCH = stringPreferencesKey("last_search")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    }

    val prefs: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            themeMode = runCatching { ThemeMode.valueOf(p[Keys.THEME] ?: "DARK") }.getOrDefault(ThemeMode.DARK),
            accentColor = p[Keys.ACCENT] ?: "#A855F7",
            excludedFolders = p[Keys.EXCLUDED].orEmpty()
                .split('\n').filter { it.isNotBlank() }.toSet(),
            eqPreset = p[Keys.EQ_PRESET] ?: "Normal",
            bassBoost = p[Keys.BASS_BOOST] ?: false,
            virtualizer = p[Keys.VIRTUALIZER] ?: false,
            resumeOnStart = p[Keys.RESUME] ?: false,
            gapless = p[Keys.GAPLESS] ?: true,
            skipSilence = p[Keys.SKIP_SILENCE] ?: false
        )
    }

    val onboarded: Flow<Boolean> = context.dataStore.data.map { it[Keys.ONBOARDED] ?: false }

    suspend fun setTheme(mode: ThemeMode) = context.dataStore.edit { it[Keys.THEME] = mode.name }
    suspend fun setAccent(color: String) = context.dataStore.edit { it[Keys.ACCENT] = color }
    suspend fun setExcludedFolders(folders: Set<String>) =
        context.dataStore.edit { it[Keys.EXCLUDED] = folders.joinToString("\n") }

    suspend fun setEqPreset(preset: String) = context.dataStore.edit { it[Keys.EQ_PRESET] = preset }
    suspend fun setBassBoost(enabled: Boolean) = context.dataStore.edit { it[Keys.BASS_BOOST] = enabled }
    suspend fun setVirtualizer(enabled: Boolean) = context.dataStore.edit { it[Keys.VIRTUALIZER] = enabled }
    suspend fun setResumeOnStart(enabled: Boolean) = context.dataStore.edit { it[Keys.RESUME] = enabled }
    suspend fun setGapless(enabled: Boolean) = context.dataStore.edit { it[Keys.GAPLESS] = enabled }
    suspend fun setSkipSilence(enabled: Boolean) = context.dataStore.edit { it[Keys.SKIP_SILENCE] = enabled }
    suspend fun setOnboarded(value: Boolean) = context.dataStore.edit { it[Keys.ONBOARDED] = value }

    suspend fun addRecentSearch(query: String) {
        context.dataStore.edit { p ->
            val current = p[Keys.RECENT_SEARCHES].orEmpty()
                .split('\n').filter { it.isNotBlank() }.toMutableList()
            current.removeAll { it.equals(query, ignoreCase = true) }
            current.add(0, query)
            p[Keys.RECENT_SEARCHES] = current.take(12).joinToString("\n")
        }
    }

    val recentSearches: Flow<List<String>> = context.dataStore.data.map { p ->
        p[Keys.RECENT_SEARCHES].orEmpty().split('\n').filter { it.isNotBlank() }
    }

    suspend fun clearRecentSearches() = context.dataStore.edit { it[Keys.RECENT_SEARCHES] = "" }

    suspend fun resetPreferences() {
        context.dataStore.edit { it.clear() }
    }
}
