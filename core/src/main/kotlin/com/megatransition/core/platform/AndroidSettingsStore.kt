package com.megatransition.core.platform

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.megatransition.core.i18n.AppLanguage
import com.megatransition.core.settings.AppSettings
import com.megatransition.core.settings.SettingsStore
import com.megatransition.core.settings.ThemeMode
import com.megatransition.core.transition.RevealStyle
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.megaSettings: DataStore<Preferences> by preferencesDataStore(name = "mega_settings")

/** [SettingsStore] backed by Jetpack DataStore (survives restarts, safe for process death). */
class AndroidSettingsStore(context: Context) : SettingsStore {

    private val dataStore = context.applicationContext.megaSettings

    override suspend fun load(): AppSettings {
        val prefs = dataStore.data
            .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
            .first()
        val defaults = AppSettings()
        return AppSettings(
            themeMode = prefs[THEME]?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } }
                ?: defaults.themeMode,
            language = AppLanguage.fromTag(prefs[LANGUAGE]),
            revealStyle = prefs[REVEAL]?.let { name -> RevealStyle.entries.firstOrNull { it.name == name } },
            accentIndex = prefs[ACCENT] ?: defaults.accentIndex,
            reduceMotion = prefs[REDUCE_MOTION] ?: defaults.reduceMotion,
            haptics = prefs[HAPTICS] ?: defaults.haptics,
            onboardingDone = prefs[ONBOARDING_DONE] ?: defaults.onboardingDone,
        )
    }

    override suspend fun save(settings: AppSettings) {
        dataStore.edit { prefs ->
            prefs[THEME] = settings.themeMode.name
            settings.language?.let { prefs[LANGUAGE] = it.tag } ?: prefs.remove(LANGUAGE)
            settings.revealStyle?.let { prefs[REVEAL] = it.name } ?: prefs.remove(REVEAL)
            prefs[ACCENT] = settings.accentIndex
            prefs[REDUCE_MOTION] = settings.reduceMotion
            prefs[HAPTICS] = settings.haptics
            prefs[ONBOARDING_DONE] = settings.onboardingDone
        }
    }

    private companion object {
        val THEME = stringPreferencesKey("theme_mode")
        val LANGUAGE = stringPreferencesKey("language")
        val REVEAL = stringPreferencesKey("reveal_style")
        val ACCENT = intPreferencesKey("accent_index")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val HAPTICS = booleanPreferencesKey("haptics")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
