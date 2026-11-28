package com.tamilnaatkaatti.pro.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tamilnaatkaatti.pro.engine.panchangam.KalamMode
import com.tamilnaatkaatti.pro.engine.panchangam.Rasi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class AppLanguage { TAMIL, ENGLISH }

enum class ThemeChoice { TRADITIONAL_RED_GOLD, TEMPLE_SAFFRON, DARK, CLEAN_GREEN }

data class AppSettings(
    val language: AppLanguage = AppLanguage.TAMIL,
    val theme: ThemeChoice = ThemeChoice.TRADITIONAL_RED_GOLD,
    val locationId: String = "chennai",
    val kalamMode: KalamMode = KalamMode.TRADITIONAL,
    /** The user's birth (Moon) rasi for rasipalan. Null until they pick one. */
    val myRasi: Rasi? = null,
    val dailyNotification: Boolean = false,
    val notificationHour: Int = 6,
    val notificationMinute: Int = 0,
    val waterReminder: Boolean = false,
    val waterIntervalMinutes: Int = 60,
    val waterStartHour: Int = 7,
    val waterEndHour: Int = 21,
    val waterGoalMl: Int = 2500,
    val expiryAlerts: Boolean = true,
    /** Printed at the top of invoices. */
    val businessName: String = "",
)

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsRepository(context: Context) {
    private val store = context.applicationContext.settingsStore

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME = stringPreferencesKey("theme")
        val LOCATION = stringPreferencesKey("location")
        val KALAM_MODE = stringPreferencesKey("kalam_mode")
        val MY_RASI = stringPreferencesKey("my_rasi")
        val NOTIFY = booleanPreferencesKey("daily_notification")
        val NOTIFY_HOUR = intPreferencesKey("notification_hour")
        val NOTIFY_MINUTE = intPreferencesKey("notification_minute")
        val WATER = booleanPreferencesKey("water_reminder")
        val WATER_INTERVAL = intPreferencesKey("water_interval")
        val WATER_START = intPreferencesKey("water_start")
        val WATER_END = intPreferencesKey("water_end")
        val WATER_GOAL = intPreferencesKey("water_goal")
        val EXPIRY = booleanPreferencesKey("expiry_alerts")
        val BUSINESS = stringPreferencesKey("business_name")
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
                myRasi = p[Keys.MY_RASI]?.let { name -> Rasi.entries.firstOrNull { it.name == name } },
                dailyNotification = p[Keys.NOTIFY] ?: defaults.dailyNotification,
                notificationHour = (p[Keys.NOTIFY_HOUR] ?: defaults.notificationHour).coerceIn(0, 23),
                notificationMinute = (p[Keys.NOTIFY_MINUTE] ?: defaults.notificationMinute).coerceIn(0, 59),
                waterReminder = p[Keys.WATER] ?: defaults.waterReminder,
                waterIntervalMinutes = (p[Keys.WATER_INTERVAL] ?: defaults.waterIntervalMinutes).coerceIn(15, 240),
                waterStartHour = (p[Keys.WATER_START] ?: defaults.waterStartHour).coerceIn(0, 23),
                waterEndHour = (p[Keys.WATER_END] ?: defaults.waterEndHour).coerceIn(0, 23),
                waterGoalMl = (p[Keys.WATER_GOAL] ?: defaults.waterGoalMl).coerceIn(500, 6000),
                expiryAlerts = p[Keys.EXPIRY] ?: defaults.expiryAlerts,
                businessName = p[Keys.BUSINESS] ?: defaults.businessName,
            )
        }

    /** The current settings, read once. */
    suspend fun settingsOnce(): AppSettings = settings.first()

    suspend fun setLanguage(value: AppLanguage) = store.edit { it[Keys.LANGUAGE] = value.name }
    suspend fun setTheme(value: ThemeChoice) = store.edit { it[Keys.THEME] = value.name }
    suspend fun setLocation(id: String) = store.edit { it[Keys.LOCATION] = id }
    suspend fun setKalamMode(value: KalamMode) = store.edit { it[Keys.KALAM_MODE] = value.name }
    suspend fun setMyRasi(value: Rasi) = store.edit { it[Keys.MY_RASI] = value.name }

    suspend fun setDailyNotification(enabled: Boolean, hour: Int, minute: Int) = store.edit {
        it[Keys.NOTIFY] = enabled
        it[Keys.NOTIFY_HOUR] = hour.coerceIn(0, 23)
        it[Keys.NOTIFY_MINUTE] = minute.coerceIn(0, 59)
    }

    suspend fun setWater(enabled: Boolean, intervalMinutes: Int, startHour: Int, endHour: Int, goalMl: Int) = store.edit {
        it[Keys.WATER] = enabled
        it[Keys.WATER_INTERVAL] = intervalMinutes.coerceIn(15, 240)
        it[Keys.WATER_START] = startHour.coerceIn(0, 23)
        it[Keys.WATER_END] = endHour.coerceIn(0, 23)
        it[Keys.WATER_GOAL] = goalMl.coerceIn(500, 6000)
    }

    suspend fun setExpiryAlerts(enabled: Boolean) = store.edit { it[Keys.EXPIRY] = enabled }
    suspend fun setBusinessName(name: String) = store.edit { it[Keys.BUSINESS] = name.take(80) }

    private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, default: E): E =
        raw?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
}
