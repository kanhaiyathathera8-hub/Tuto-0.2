package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.ExplanationMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tuto_settings")

data class UserSettings(
    val darkTheme: Boolean = true,
    val explanationMode: ExplanationMode = ExplanationMode.BILINGUAL,
    val speechRate: Float = 0.95f,
    val autoSpeakVoiceReplies: Boolean = true,
    val speakHindiExplanations: Boolean = false,
    val dailyReminderEnabled: Boolean = true,
    val customStudyTopics: List<String> = emptyList()
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val EXPLANATION_MODE = stringPreferencesKey("explanation_mode")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val AUTO_SPEAK_VOICE = booleanPreferencesKey("auto_speak_voice")
        val SPEAK_HINDI_EXPLANATIONS = booleanPreferencesKey("speak_hindi_explanations")
        val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
        val CUSTOM_TOPICS = stringSetPreferencesKey("custom_study_topics")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        val modeRaw = prefs[Keys.EXPLANATION_MODE]
        val mode = ExplanationMode.entries.firstOrNull { it.name == modeRaw }
            ?: ExplanationMode.BILINGUAL
        val customTopics = prefs[Keys.CUSTOM_TOPICS]?.toList()?.sorted() ?: emptyList()
        UserSettings(
            darkTheme = prefs[Keys.DARK_THEME] ?: true,
            explanationMode = mode,
            speechRate = (prefs[Keys.SPEECH_RATE] ?: 0.95f).coerceIn(0.6f, 1.4f),
            autoSpeakVoiceReplies = prefs[Keys.AUTO_SPEAK_VOICE] ?: true,
            speakHindiExplanations = prefs[Keys.SPEAK_HINDI_EXPLANATIONS] ?: false,
            dailyReminderEnabled = prefs[Keys.DAILY_REMINDER] ?: true,
            customStudyTopics = customTopics
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setExplanationMode(mode: ExplanationMode) {
        context.dataStore.edit { it[Keys.EXPLANATION_MODE] = mode.name }
    }

    suspend fun setSpeechRate(rate: Float) {
        context.dataStore.edit { it[Keys.SPEECH_RATE] = rate.coerceIn(0.6f, 1.4f) }
    }

    suspend fun setAutoSpeakVoiceReplies(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SPEAK_VOICE] = enabled }
    }

    suspend fun setSpeakHindiExplanations(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SPEAK_HINDI_EXPLANATIONS] = enabled }
    }

    suspend fun setDailyReminderEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DAILY_REMINDER] = enabled }
    }

    suspend fun addCustomStudyTopic(topic: String) {
        val cleaned = topic.trim().take(80)
        if (cleaned.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TOPICS]?.toMutableSet() ?: mutableSetOf()
            current.add(cleaned)
            prefs[Keys.CUSTOM_TOPICS] = current
        }
    }

    suspend fun removeCustomStudyTopic(topic: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CUSTOM_TOPICS]?.toMutableSet() ?: return@edit
            current.remove(topic)
            prefs[Keys.CUSTOM_TOPICS] = current
        }
    }
}
