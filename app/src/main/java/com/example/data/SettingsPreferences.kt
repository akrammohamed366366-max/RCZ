package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rcz_settings")

class SettingsPreferences(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val FONT_SIZE_STEP = intPreferencesKey("font_size_step")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val REMINDER_TIME = stringPreferencesKey("reminder_time")
        val COMPETITION_ALERTS = booleanPreferencesKey("competition_alerts")
        val MARKETPLACE_UPDATES = booleanPreferencesKey("marketplace_updates")
        val CARDS_PER_SESSION = intPreferencesKey("cards_per_session")
        val SOUND_ON_RATING = booleanPreferencesKey("sound_on_rating")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            isDarkTheme = prefs[Keys.DARK_THEME] ?: true,
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "ar",
            fontSizeStep = prefs[Keys.FONT_SIZE_STEP] ?: 2,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: true,
            reminderTime = prefs[Keys.REMINDER_TIME] ?: "20:00",
            competitionAlertsEnabled = prefs[Keys.COMPETITION_ALERTS] ?: true,
            marketplaceUpdatesEnabled = prefs[Keys.MARKETPLACE_UPDATES] ?: false,
            cardsPerSession = prefs[Keys.CARDS_PER_SESSION] ?: 20,
            soundOnRating = prefs[Keys.SOUND_ON_RATING] ?: true,
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguageCode(code: String) {
        val normalized = if (code == "en") "en" else "ar"
        context.dataStore.edit { it[Keys.LANGUAGE_CODE] = normalized }
    }

    suspend fun setFontSizeStep(step: Int) {
        context.dataStore.edit { it[Keys.FONT_SIZE_STEP] = step.coerceIn(1, 3) }
    }

    suspend fun setDailyReminder(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_REMINDER] = enabled }
    }

    suspend fun setReminderTime(time: String) {
        context.dataStore.edit { it[Keys.REMINDER_TIME] = time }
    }

    suspend fun setCompetitionAlerts(enabled: Boolean) {
        context.dataStore.edit { it[Keys.COMPETITION_ALERTS] = enabled }
    }

    suspend fun setMarketplaceUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.MARKETPLACE_UPDATES] = enabled }
    }

    suspend fun setCardsPerSession(count: Int) {
        context.dataStore.edit { it[Keys.CARDS_PER_SESSION] = count.coerceIn(5, 100) }
    }

    suspend fun setSoundOnRating(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUND_ON_RATING] = enabled }
    }
}
