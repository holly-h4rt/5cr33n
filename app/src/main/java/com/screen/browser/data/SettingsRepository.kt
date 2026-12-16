package com.screen.browser.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SearchEngine(
    val key: String,
    val label: String,
    val queryUrl: String,
    val homeUrl: String,
) {
    DuckDuckGo("duckduckgo", "DuckDuckGo", "https://duckduckgo.com/?q=", "https://duckduckgo.com/"),
    Brave("brave", "Brave", "https://search.brave.com/search?q=", "https://search.brave.com/"),
    Google("google", "Google", "https://www.google.com/search?q=", "https://www.google.com/");

    companion object {
        fun fromKey(key: String?): SearchEngine = entries.firstOrNull { it.key == key } ?: DuckDuckGo
    }
}

enum class AppTheme(val key: String, val label: String) {
    System("system", "System"),
    Dark("dark", "Dark"),
    Light("light", "Light");

    companion object {
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: Dark
    }
}

data class AppSettings(
    val trackerBlocking: Boolean = true,
    val httpsOnly: Boolean = true,
    val searchEngine: SearchEngine = SearchEngine.DuckDuckGo,
    val clearOnExit: Boolean = false,
    val theme: AppTheme = AppTheme.Dark,
    val desktopMode: Boolean = false,
    val webViewDebugging: Boolean = false,
    val logCapture: Boolean = false,
)

private val Context.settingsDataStore by preferencesDataStore(name = "settings")

private val settingsScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

class SettingsRepository(context: Context) {
    private val appContext = context.applicationContext

    val settings: StateFlow<AppSettings> = appContext.settingsDataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map(::toSettings)
        .stateIn(settingsScope, SharingStarted.Eagerly, AppSettings())

    val current: AppSettings get() = settings.value

    fun setTrackerBlocking(enabled: Boolean) = edit { it[TRACKER_BLOCKING] = enabled }

    fun setHttpsOnly(enabled: Boolean) = edit { it[HTTPS_ONLY] = enabled }

    fun setSearchEngine(engine: SearchEngine) = edit { it[SEARCH_ENGINE] = engine.key }

    fun setClearOnExit(enabled: Boolean) = edit { it[CLEAR_ON_EXIT] = enabled }

    fun setTheme(theme: AppTheme) = edit { it[THEME] = theme.key }

    fun setDesktopMode(enabled: Boolean) = edit { it[DESKTOP_MODE] = enabled }

    fun setWebViewDebugging(enabled: Boolean) = edit { it[WEBVIEW_DEBUGGING] = enabled }

    fun setLogCapture(enabled: Boolean) = edit { it[LOG_CAPTURE] = enabled }

    private fun edit(block: (MutablePreferences) -> Unit) {
        settingsScope.launch { appContext.settingsDataStore.edit(block) }
    }

    private fun toSettings(preferences: Preferences): AppSettings =
        AppSettings(
            trackerBlocking = preferences[TRACKER_BLOCKING] ?: true,
            httpsOnly = preferences[HTTPS_ONLY] ?: true,
            searchEngine = SearchEngine.fromKey(preferences[SEARCH_ENGINE]),
            clearOnExit = preferences[CLEAR_ON_EXIT] ?: false,
            theme = AppTheme.fromKey(preferences[THEME]),
            desktopMode = preferences[DESKTOP_MODE] ?: false,
            webViewDebugging = preferences[WEBVIEW_DEBUGGING] ?: false,
            logCapture = preferences[LOG_CAPTURE] ?: false,
        )

    private companion object {
        val TRACKER_BLOCKING = booleanPreferencesKey("tracker_blocking")
        val HTTPS_ONLY = booleanPreferencesKey("https_only")
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val CLEAR_ON_EXIT = booleanPreferencesKey("clear_on_exit")
        val THEME = stringPreferencesKey("theme")
        val DESKTOP_MODE = booleanPreferencesKey("desktop_mode")
        val WEBVIEW_DEBUGGING = booleanPreferencesKey("webview_debugging")
        val LOG_CAPTURE = booleanPreferencesKey("log_capture")
    }
}
