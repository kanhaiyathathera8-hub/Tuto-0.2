package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatSession
import com.example.data.model.EnglishLevel
import com.example.data.model.ExplanationMode
import com.example.data.model.GeneratedVocabItem
import com.example.data.model.LessonProgress
import com.example.data.model.TestResult
import com.example.data.model.UserProfile
import com.example.data.model.VocabWord
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.preferences.UserSettings
import com.example.data.repository.TutoFirestoreRepository
import com.example.ui.state.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "TutoMainViewModel"
private const val STOP_TIMEOUT_MS = 5000L

class TutoMainViewModel(
    private val firestoreRepo: TutoFirestoreRepository,
    private val prefsRepo: UserPreferencesRepository,
    private val currentUserId: String,
    initialDisplayName: String?,
    initialEmail: String?
) : ViewModel() {

    private fun <T> Flow<T>.asUiState(errorLabel: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, errorLabel, root)
                emit(UiState.Error(root.localizedMessage ?: errorLabel))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        firestoreRepo.observeUserProfile(currentUserId).asUiState("Failed to load profile")

    val chatSessions: StateFlow<UiState<List<ChatSession>>> =
        firestoreRepo.observeChatSessions(currentUserId).asUiState("Failed to load chat history")

    val vocabulary: StateFlow<UiState<List<VocabWord>>> =
        firestoreRepo.observeVocabulary(currentUserId).asUiState("Failed to load vocabulary")

    val testResults: StateFlow<UiState<List<TestResult>>> =
        firestoreRepo.observeTestResults(currentUserId).asUiState("Failed to load test results")

    val lessonProgress: StateFlow<UiState<List<LessonProgress>>> =
        firestoreRepo.observeLessonProgress(currentUserId).asUiState("Failed to load lesson progress")

    val userSettings: StateFlow<UserSettings> = prefsRepo.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UserSettings()
        )

    private val _actionFeedback = MutableStateFlow<String?>(null)
    val actionFeedback: StateFlow<String?> = _actionFeedback.asStateFlow()

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfile(currentUserId, initialDisplayName, initialEmail)
                .onFailure { e ->
                    Log.w(TAG, "ensureUserProfile failed", e)
                }
        }
    }

    fun clearActionFeedback() {
        _actionFeedback.value = null
    }

    fun updateLevelAndGoal(level: EnglishLevel, dailyGoalMinutes: Int, displayName: String? = null) {
        viewModelScope.launch {
            val res = firestoreRepo.updateUserLevelAndGoal(currentUserId, level, dailyGoalMinutes, displayName)
            _actionFeedback.value = res.fold(
                onSuccess = { "Profile preferences updated" },
                onFailure = { it.localizedMessage ?: "Failed to update profile" }
            )
        }
    }

    fun saveVocabItem(item: GeneratedVocabItem, level: EnglishLevel) {
        viewModelScope.launch {
            val res = firestoreRepo.saveVocabWord(
                userId = currentUserId,
                word = item.word,
                phonetic = item.phonetic,
                partOfSpeech = item.partOfSpeech,
                englishMeaning = item.englishMeaning,
                hindiMeaning = item.hindiMeaning,
                exampleSentence = item.exampleSentence,
                level = level
            )
            _actionFeedback.value = res.fold(
                onSuccess = { "Saved \"${item.word}\" to Vocabulary" },
                onFailure = { it.localizedMessage ?: "Could not save word" }
            )
        }
    }

    fun addCustomVocab(
        word: String,
        englishMeaning: String,
        hindiMeaning: String,
        exampleSentence: String,
        level: EnglishLevel
    ) {
        viewModelScope.launch {
            val res = firestoreRepo.saveVocabWord(
                userId = currentUserId,
                word = word,
                phonetic = "",
                partOfSpeech = "Custom",
                englishMeaning = englishMeaning,
                hindiMeaning = hindiMeaning,
                exampleSentence = exampleSentence,
                level = level
            )
            _actionFeedback.value = res.fold(
                onSuccess = { "Added \"$word\"" },
                onFailure = { it.localizedMessage ?: "Could not add word" }
            )
        }
    }

    fun toggleWordMastered(wordId: String, mastered: Boolean) {
        viewModelScope.launch {
            firestoreRepo.toggleVocabMastered(currentUserId, wordId, mastered)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Update failed" }
        }
    }

    fun deleteWord(wordId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteVocabWord(currentUserId, wordId)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Delete failed" }
        }
    }

    fun deleteChatSession(sessionId: String) {
        viewModelScope.launch {
            firestoreRepo.deleteChatSession(currentUserId, sessionId)
                .onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to delete chat" }
        }
    }

    fun saveTestResult(
        topic: String,
        level: EnglishLevel,
        score: Int,
        totalQuestions: Int,
        percentage: Int,
        weakArea: String
    ) {
        viewModelScope.launch {
            firestoreRepo.saveTestResult(
                userId = currentUserId,
                topic = topic,
                level = level,
                score = score,
                totalQuestions = totalQuestions,
                percentage = percentage,
                weakArea = weakArea
            ).onFailure { _actionFeedback.value = it.localizedMessage ?: "Failed to save test score" }
        }
    }

    fun completeLesson(moduleId: String, title: String, level: EnglishLevel, score: Int = 100) {
        viewModelScope.launch {
            val res = firestoreRepo.saveLessonCompletion(currentUserId, moduleId, title, level, score)
            _actionFeedback.value = res.fold(
                onSuccess = { "Lesson completed! +35 XP" },
                onFailure = { it.localizedMessage ?: "Could not save lesson progress" }
            )
        }
    }

    fun setDarkTheme(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDarkTheme(enabled) }
    }

    fun setExplanationMode(mode: ExplanationMode) {
        viewModelScope.launch { prefsRepo.setExplanationMode(mode) }
    }

    fun setSpeechRate(rate: Float) {
        viewModelScope.launch { prefsRepo.setSpeechRate(rate) }
    }

    fun setAutoSpeakVoiceReplies(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAutoSpeakVoiceReplies(enabled) }
    }

    fun setSpeakHindiExplanations(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setSpeakHindiExplanations(enabled) }
    }

    fun setDailyReminderEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDailyReminderEnabled(enabled) }
    }

    fun addCustomTopic(topic: String) {
        val cleaned = topic.trim()
        if (cleaned.isBlank()) return
        viewModelScope.launch {
            prefsRepo.addCustomStudyTopic(cleaned)
            _actionFeedback.value = "Added custom topic \"$cleaned\""
        }
    }

    fun removeCustomTopic(topic: String) {
        viewModelScope.launch {
            prefsRepo.removeCustomStudyTopic(topic)
        }
    }
}
