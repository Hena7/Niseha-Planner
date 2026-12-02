package com.example.nisehaplanner.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

data class ReminderSchedule(
    val enabled: Boolean = false,
    val dayOfWeek: Int = 0, // 0 = Daily, Calendar.SUNDAY(1)..Calendar.SATURDAY(7)
    val hour: Int = 9,
    val minute: Int = 0
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user_preferences")

class UserPreferencesRepository(private val context: Context) {

    private object PreferencesKeys {
        val BIOMETRIC_ENABLED = booleanPreferencesKey("biometric_enabled")
        val FLAG_SECURE_ENABLED = booleanPreferencesKey("flag_secure_enabled")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val THEME_MODE = intPreferencesKey("theme_mode") // 0 = System, 1 = Light, 2 = Dark
        val DYNAMIC_COLOR_ENABLED = booleanPreferencesKey("dynamic_color_enabled")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val CONFESSION_REMINDER_DAY = intPreferencesKey("confession_reminder_day")
        val CONFESSION_REMINDER_HOUR = intPreferencesKey("confession_reminder_hour")
        val CONFESSION_REMINDER_MINUTE = intPreferencesKey("confession_reminder_minute")
        val PRAYER_REMINDER_ENABLED = booleanPreferencesKey("prayer_reminder_enabled")
        val PRAYER_REMINDER_DAY = intPreferencesKey("prayer_reminder_day")
        val PRAYER_REMINDER_HOUR = intPreferencesKey("prayer_reminder_hour")
        val PRAYER_REMINDER_MINUTE = intPreferencesKey("prayer_reminder_minute")
        val HAS_SEEN_DISCLAIMER = booleanPreferencesKey("has_seen_disclaimer")
    }

    val isBiometricEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.BIOMETRIC_ENABLED] ?: false
    }

    val isFlagSecureEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.FLAG_SECURE_ENABLED] ?: true
    }

    val fontScale: Flow<Float> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.FONT_SCALE] ?: 1.0f
    }

    val themeMode: Flow<Int> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.THEME_MODE] ?: 0
    }

    val isDynamicColorEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.DYNAMIC_COLOR_ENABLED] ?: false
    }

    val isReminderEnabled: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.REMINDER_ENABLED] ?: false
    }

    val confessionReminder: Flow<ReminderSchedule> = context.dataStore.data.map { preferences ->
        ReminderSchedule(
            enabled = preferences[PreferencesKeys.REMINDER_ENABLED] ?: false,
            dayOfWeek = preferences[PreferencesKeys.CONFESSION_REMINDER_DAY] ?: Calendar.SATURDAY,
            hour = preferences[PreferencesKeys.CONFESSION_REMINDER_HOUR] ?: 9,
            minute = preferences[PreferencesKeys.CONFESSION_REMINDER_MINUTE] ?: 0
        )
    }

    val prayerReminder: Flow<ReminderSchedule> = context.dataStore.data.map { preferences ->
        ReminderSchedule(
            enabled = preferences[PreferencesKeys.PRAYER_REMINDER_ENABLED] ?: false,
            dayOfWeek = preferences[PreferencesKeys.PRAYER_REMINDER_DAY] ?: 0,
            hour = preferences[PreferencesKeys.PRAYER_REMINDER_HOUR] ?: 6,
            minute = preferences[PreferencesKeys.PRAYER_REMINDER_MINUTE] ?: 0
        )
    }

    val hasSeenDisclaimer: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.HAS_SEEN_DISCLAIMER] ?: false
    }

    suspend fun setBiometricEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.BIOMETRIC_ENABLED] = enabled
        }
    }

    suspend fun setFlagSecureEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FLAG_SECURE_ENABLED] = enabled
        }
    }

    suspend fun setFontScale(scale: Float) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.FONT_SCALE] = scale
        }
    }

    suspend fun setThemeMode(mode: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.THEME_MODE] = mode
        }
    }

    suspend fun setDynamicColorEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DYNAMIC_COLOR_ENABLED] = enabled
        }
    }

    suspend fun setReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.REMINDER_ENABLED] = enabled
        }
    }

    suspend fun setConfessionReminder(schedule: ReminderSchedule) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.REMINDER_ENABLED] = schedule.enabled
            preferences[PreferencesKeys.CONFESSION_REMINDER_DAY] = schedule.dayOfWeek
            preferences[PreferencesKeys.CONFESSION_REMINDER_HOUR] = schedule.hour
            preferences[PreferencesKeys.CONFESSION_REMINDER_MINUTE] = schedule.minute
        }
    }

    suspend fun setPrayerReminder(schedule: ReminderSchedule) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.PRAYER_REMINDER_ENABLED] = schedule.enabled
            preferences[PreferencesKeys.PRAYER_REMINDER_DAY] = schedule.dayOfWeek
            preferences[PreferencesKeys.PRAYER_REMINDER_HOUR] = schedule.hour
            preferences[PreferencesKeys.PRAYER_REMINDER_MINUTE] = schedule.minute
        }
    }

    suspend fun setHasSeenDisclaimer(seen: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAS_SEEN_DISCLAIMER] = seen
        }
    }
}
