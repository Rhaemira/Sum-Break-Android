package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.engine.SolverTelemetry
import com.example.ui.theme.AppThemeOption
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "sumbreak_settings")

data class PlayerSettings(
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showValidTargets: Boolean = true,
    val showWorkerBadge: Boolean = true,
    val liveActivityEnabled: Boolean = true,
    val workerCount: Int = SolverTelemetry.defaultWorkerCount(),
    val themeOption: AppThemeOption = AppThemeOption.OBSIDIAN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val iconThemeOption: AppThemeOption = AppThemeOption.OBSIDIAN,
    val syncIconWithTheme: Boolean = true,
)

class SettingsRepository(private val context: Context) {
    private object Keys {
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHOW_VALID_TARGETS = booleanPreferencesKey("show_valid_targets")
        val SHOW_WORKER_BADGE = booleanPreferencesKey("show_worker_badge")
        val LIVE_ACTIVITY_ENABLED = booleanPreferencesKey("live_activity_enabled")
        val WORKER_COUNT = intPreferencesKey("worker_count")
        val APP_THEME = stringPreferencesKey("app_theme")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ICON_THEME = stringPreferencesKey("icon_theme")
        val SYNC_ICON_WITH_THEME = booleanPreferencesKey("sync_icon_with_theme")
    }

    val settingsFlow: Flow<PlayerSettings> = context.settingsDataStore.data.map { prefs ->
        val rawTheme = prefs[Keys.APP_THEME]
        val defaultMode = if (rawTheme == "frost") ThemeMode.LIGHT else ThemeMode.SYSTEM
        val themeOpt = AppThemeOption.fromId(rawTheme)
        val syncIcon = prefs[Keys.SYNC_ICON_WITH_THEME] ?: true
        val iconOpt = if (syncIcon) {
            themeOpt
        } else {
            AppThemeOption.fromId(prefs[Keys.ICON_THEME] ?: rawTheme)
        }
        PlayerSettings(
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            showValidTargets = prefs[Keys.SHOW_VALID_TARGETS] ?: true,
            showWorkerBadge = prefs[Keys.SHOW_WORKER_BADGE] ?: true,
            liveActivityEnabled = prefs[Keys.LIVE_ACTIVITY_ENABLED] ?: true,
            workerCount = (prefs[Keys.WORKER_COUNT] ?: SolverTelemetry.defaultWorkerCount()).coerceIn(1, 8),
            themeOption = themeOpt,
            themeMode = prefs[Keys.THEME_MODE]?.let { ThemeMode.fromId(it) } ?: defaultMode,
            iconThemeOption = iconOpt,
            syncIconWithTheme = syncIcon,
        )
    }

    suspend fun setSoundEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SOUND_ENABLED] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setShowValidTargets(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_VALID_TARGETS] = enabled }
    }

    suspend fun setShowWorkerBadge(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.SHOW_WORKER_BADGE] = enabled }
    }

    suspend fun setLiveActivityEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.LIVE_ACTIVITY_ENABLED] = enabled }
    }

    suspend fun setWorkerCount(count: Int) {
        context.settingsDataStore.edit { it[Keys.WORKER_COUNT] = count.coerceIn(1, 8) }
    }

    suspend fun setThemeOption(option: AppThemeOption) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.APP_THEME] = option.id
            if (prefs[Keys.SYNC_ICON_WITH_THEME] ?: true) {
                prefs[Keys.ICON_THEME] = option.id
            }
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setIconThemeOption(option: AppThemeOption) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SYNC_ICON_WITH_THEME] = false
            prefs[Keys.ICON_THEME] = option.id
        }
    }

    suspend fun setSyncIconWithTheme(sync: Boolean, currentTheme: AppThemeOption) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.SYNC_ICON_WITH_THEME] = sync
            if (sync) {
                prefs[Keys.ICON_THEME] = currentTheme.id
            } else if (prefs[Keys.ICON_THEME] == null) {
                prefs[Keys.ICON_THEME] = currentTheme.id
            }
        }
    }
}
