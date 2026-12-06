package com.example.nisehaplanner.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.nisehaplanner.R
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

data class CustomReminder(
    val id: Int = 1,
    val name: String = "",
    val message: String = "",
    val enabled: Boolean = false,
    val dayOfWeek: Int = Calendar.SATURDAY, // 0 = Daily, Calendar.SUNDAY(1)..Calendar.SATURDAY(7)
    val hour: Int = 9,
    val minute: Int = 0
) {
    val isRemovable: Boolean
        get() = id != DEFAULT_REMINDER_ID

    companion object {
        const val DEFAULT_REMINDER_ID = 1
    }
}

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
        val CUSTOM_REMINDERS_JSON = stringPreferencesKey("custom_reminders_json")
        val HAS_SEEN_DISCLAIMER = booleanPreferencesKey("has_seen_disclaimer")
        val DISMISSED_UPDATE_VERSION_CODE = intPreferencesKey("dismissed_update_version_code")
        val LAST_NOTIFIED_UPDATE_VERSION_CODE = intPreferencesKey("last_notified_update_version_code")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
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

    val appLanguage: Flow<AppLanguage> = context.dataStore.data.map { preferences ->
        AppLanguage.fromCode(preferences[PreferencesKeys.APP_LANGUAGE])
    }

    val customReminders: Flow<List<CustomReminder>> = context.dataStore.data.map { preferences ->
        parseOrMigrateReminders(preferences)
    }

    val hasSeenDisclaimer: Flow<Boolean> = context.dataStore.data.map { preferences ->
        preferences[PreferencesKeys.HAS_SEEN_DISCLAIMER] ?: false
    }

    suspend fun getAppLanguageSnapshot(): AppLanguage {
        val preferences = context.dataStore.data.first()
        return AppLanguage.fromCode(preferences[PreferencesKeys.APP_LANGUAGE])
    }

    suspend fun setAppLanguage(language: AppLanguage) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.APP_LANGUAGE] = language.code
        }
    }

    suspend fun getCustomRemindersSnapshot(): List<CustomReminder> {
        val preferences = context.dataStore.data.first()
        return parseOrMigrateReminders(preferences)
    }

    private fun buildDefaultReminder(
        localizedContext: Context,
        enabled: Boolean = false,
        dayOfWeek: Int = Calendar.SATURDAY,
        hour: Int = 9,
        minute: Int = 0
    ): CustomReminder = CustomReminder(
        id = CustomReminder.DEFAULT_REMINDER_ID,
        name = localizedContext.getString(R.string.default_reminder_name),
        message = localizedCtxOrNullMessage(localizedContext),
        enabled = enabled,
        dayOfWeek = dayOfWeek,
        hour = hour,
        minute = minute
    )

    private fun localizedCtxOrNullMessage(localizedContext: Context): String {
        return localizedContext.getString(R.string.default_reminder_message)
    }

    private fun parseOrMigrateReminders(preferences: Preferences): List<CustomReminder> {
        val lang = AppLanguage.fromCode(preferences[PreferencesKeys.APP_LANGUAGE])
        val localizedContext = context.localizedContextFor(lang)
        val amContext = context.localizedContextFor(AppLanguage.AMHARIC)
        val tiContext = context.localizedContextFor(AppLanguage.TIGRINYA)
        val knownDefaultNames = setOf(
            amContext.getString(R.string.default_reminder_name),
            tiContext.getString(R.string.default_reminder_name)
        )
        val knownDefaultMessages = setOf(
            amContext.getString(R.string.default_reminder_message),
            tiContext.getString(R.string.default_reminder_message)
        )

        val json = preferences[PreferencesKeys.CUSTOM_REMINDERS_JSON]
        if (!json.isNullOrBlank()) {
            val baseList = ensureDefaultReminder(decodeRemindersJson(json)) {
                buildDefaultReminder(localizedContext)
            }
            return baseList.map { reminder ->
                if (reminder.id != CustomReminder.DEFAULT_REMINDER_ID) {
                    reminder
                } else {
                    reminder.copy(
                        name = if (reminder.name in knownDefaultNames) {
                            localizedContext.getString(R.string.default_reminder_name)
                        } else {
                            reminder.name
                        },
                        message = if (reminder.message in knownDefaultMessages) {
                            localizedContext.getString(R.string.default_reminder_message)
                        } else {
                            reminder.message
                        }
                    )
                }
            }
        }
        return listOf(
            buildDefaultReminder(
                localizedContext = localizedContext,
                enabled = preferences[PreferencesKeys.REMINDER_ENABLED] ?: false,
                dayOfWeek = preferences[PreferencesKeys.CONFESSION_REMINDER_DAY] ?: Calendar.SATURDAY,
                hour = preferences[PreferencesKeys.CONFESSION_REMINDER_HOUR] ?: 9,
                minute = preferences[PreferencesKeys.CONFESSION_REMINDER_MINUTE] ?: 0
            )
        )
    }

    suspend fun saveCustomReminders(reminders: List<CustomReminder>) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.CUSTOM_REMINDERS_JSON] = encodeRemindersJson(reminders)
            preferences.remove(PreferencesKeys.PRAYER_REMINDER_ENABLED)
            preferences.remove(PreferencesKeys.PRAYER_REMINDER_DAY)
            preferences.remove(PreferencesKeys.PRAYER_REMINDER_HOUR)
            preferences.remove(PreferencesKeys.PRAYER_REMINDER_MINUTE)
        }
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

    suspend fun setHasSeenDisclaimer(seen: Boolean) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.HAS_SEEN_DISCLAIMER] = seen
        }
    }

    suspend fun getDismissedUpdateVersionCode(): Int {
        return context.dataStore.data.first()[PreferencesKeys.DISMISSED_UPDATE_VERSION_CODE] ?: 0
    }

    suspend fun setDismissedUpdateVersionCode(versionCode: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.DISMISSED_UPDATE_VERSION_CODE] = versionCode
        }
    }

    suspend fun getLastNotifiedUpdateVersionCode(): Int {
        return context.dataStore.data.first()[PreferencesKeys.LAST_NOTIFIED_UPDATE_VERSION_CODE] ?: 0
    }

    suspend fun setLastNotifiedUpdateVersionCode(versionCode: Int) {
        context.dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_NOTIFIED_UPDATE_VERSION_CODE] = versionCode
        }
    }

    companion object {
        private val gson = Gson()
        private val listType = object : TypeToken<List<CustomReminder>>() {}.type

        fun encodeRemindersJson(reminders: List<CustomReminder>): String {
            return gson.toJson(reminders, listType)
        }

        fun decodeRemindersJson(json: String): List<CustomReminder> {
            return runCatching<List<CustomReminder>> {
                gson.fromJson(json, listType) ?: emptyList()
            }.getOrDefault(emptyList())
        }

        fun ensureDefaultReminder(
            reminders: List<CustomReminder>,
            defaultFactory: () -> CustomReminder
        ): List<CustomReminder> {
            return if (reminders.any { !it.isRemovable }) {
                reminders
            } else {
                listOf(defaultFactory()) + reminders
            }
        }

        fun nextCustomReminderId(reminders: List<CustomReminder>): Int {
            val highestExisting = reminders.maxOfOrNull { it.id } ?: CustomReminder.DEFAULT_REMINDER_ID
            return maxOf(highestExisting, CustomReminder.DEFAULT_REMINDER_ID) + 1
        }
    }
}
