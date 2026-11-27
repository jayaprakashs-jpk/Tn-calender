package com.tamilnaatkaatti.pro.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tamilnaatkaatti.pro.engine.panchangam.KalamMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class AppLanguage { TAMIL, ENGLISH }

enum class ThemeChoice { TRADITIONAL_RED_GOLD, TEMPLE_SAFFRON, DARK, CLEAN_GREEN }

data class AppSettings(
    val language: AppLanguage = AppLanguage.TAMIL,
    val theme: ThemeChoice = ThemeChoice.TRADITIONAL_RED_GOLD,
    val locationId: String = "chennai",
    val kalamMode: KalamMode = KalamMode.TRADITIONAL,
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val LOCATION = stringPreferencesKey("location")
        val KALAM_MODE = stringPreferencesKey("kalam_mode")
    }

    val settings: Flow<AppSettings> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { p ->
            val defaults = AppSettings()
            AppSettings(
                language = enumOrDefault(p[Keys.LANGUAGE], defaults.language),
                theme = enumOrDefault(p[Keys.THEME], defaults.theme),
                locationId = p[Keys.LOCATION] ?: defaults.locationId,
                kalamMode = enumOrDefault(p[Keys.KALAM_MODE], defaults.kalamMode),
            )
        }

    suspend fun setLanguage(value: AppLanguage) = store.edit { it[Keys.LANGUAGE] = value.name }
    suspend fun setTheme(value: ThemeChoice) = store.edit { it[Keys.THEME] = value.name }
    suspend fun setLocation(id: String) = store.edit { it[Keys.LOCATION] = id }
    suspend fun setKalamMode(value: KalamMode) = store.edit { it[Keys.KALAM_MODE] = value.name }

    private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, default: E): E =
        raw?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
}
