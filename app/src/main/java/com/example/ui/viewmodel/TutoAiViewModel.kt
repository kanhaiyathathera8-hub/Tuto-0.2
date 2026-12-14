package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.ChatMessage
import com.example.data.model.DailyPracticePack
import com.example.data.model.EnglishLevel
import com.example.data.model.ExplanationMode
import com.example.data.model.GeneratedLesson
import com.example.data.model.GeneratedVocabItem
import com.example.data.model.GrammarAnalysis
import com.example.data.model.LearningModuleType
import com.example.data.model.QuizQuestion
import com.example.data.model.TranslationFeedback
import com.example.data.model.TutorMemoryContext
import com.example.data.model.UserProfile
import com.example.data.model.VoiceTutorReply
import com.example.data.repository.TutoAiRepository
import com.example.data.repository.TutoFirestoreRepository
import com.example.ui.state.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "TutoAiViewModel"

data class VoiceTurn(
    val id: String,
    val userSpoken: String,
    val reply: VoiceTutorReply
)

class TutoAiViewModel(
    private val aiRepo: TutoAiRepository,
    private val firestoreRepo: TutoFirestoreRepository,
    private val currentUserId: String
) : ViewModel() {

    // --- 1. AI Tutor Chat ---
    private val _activeSessionId = MutableStateFlow<String?>(null)
    val activeSessionId: StateFlow<String?> = _activeSessionId.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val chatMessages: StateFlow<List<ChatMessage>> = _activeSessionId
        .flatMapLatest { sessionId ->
            if (sessionId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                firestoreRepo.observeMessages(currentUserId, sessionId)
                    .catch { error ->
                        val fsError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (fsError == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing chat messages", fsError ?: error)
                        _chatError.value = (fsError ?: error).localizedMessage ?: "Failed to load messages"
                        emit(emptyList())
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList()
        )

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _isChatLoading = MutableStateFlow(false)
    val isChatLoading: StateFlow<Boolean> = _isChatLoading.asStateFlow()

    private val _chatError = MutableStateFlow<String?>(null)
    val chatError: StateFlow<String?> = _chatError.asStateFlow()

    fun selectChatSession(sessionId: String?) {
        _activeSessionId.value = sessionId
        _chatError.value = null
        _streamingReply.value = ""
    }

    fun startNewChat() {
        _activeSessionId.value = null
        _chatError.value = null
        _streamingReply.value = ""
    }

    fun sendChatMessage(
        rawText: String,
        profile: UserProfile?,
        explanationMode: ExplanationMode,
        memory: TutorMemoryContext = TutorMemoryContext()
    ) {
        val text = rawText.trim()
        if (text.isBlank() || _isChatLoading.value) return

        viewModelScope.launch {
            _isChatLoading.value = true
            _chatError.value = null
            _streamingReply.value = ""
            try {
                var sessionId = _activeSessionId.value
                var isFirstMessage = false
                if (sessionId.isNullOrBlank()) {
                    val created = firestoreRepo.createChatSession(
                        userId = currentUserId,
                        title = text.take(48),
                        topic = "English Tutor"
                    )
                    sessionId = created.getOrThrow()
                    _activeSessionId.value = sessionId
                    isFirstMessage = true
                }

                val historySnapshot = chatMessages.value
                firestoreRepo.addChatMessage(
                    userId = currentUserId,
                    sessionId = sessionId,
                    role = "user",
                    text = text,
                    updateSessionTitle = if (isFirstMessage) text.take(48) else null
                ).getOrThrow()

                var finalReply = ""
                aiRepo.streamTutorReply(
                    historyMessages = historySnapshot,
                    userMessage = text,
                    profile = profile,
                    explanationMode = explanationMode,
                    memory = memory
                ).collect { partial ->
                    finalReply = partial
                    _streamingReply.value = partial
                }

                if (finalReply.isNotBlank()) {
                    firestoreRepo.addChatMessage(
                        userId = currentUserId,
                        sessionId = sessionId,
                        role = "model",
                        text = finalReply
                    )
                    firestoreRepo.recordStudyActivity(
                        userId = currentUserId,
                        xpEarned = 10,
                        minutesEarned = 2
                    )
                }
                _streamingReply.value = ""
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Tutor chat timed out", e)
                _chatError.value = "AI Tutor timed out. Please check your connection and try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Tutor chat failed", e)
                _chatError.value = e.localizedMessage ?: "Failed to get response from AI Tutor."
            } finally {
                _isChatLoading.value = false
                _streamingReply.value = ""
            }
        }
    }

    // --- 2. Voice Tutor ---
    private val _voiceTurns = MutableStateFlow<List<VoiceTurn>>(emptyList())
    val voiceTurns: StateFlow<List<VoiceTurn>> = _voiceTurns.asStateFlow()

    private val _voiceState = MutableStateFlow<UiState<VoiceTutorReply?>>(UiState.Idle)
    val voiceState: StateFlow<UiState<VoiceTutorReply?>> = _voiceState.asStateFlow()

    fun submitVoiceTranscript(
        spokenText: String,
        level: EnglishLevel,
        onReplyReady: (VoiceTutorReply) -> Unit = {}
    ) {
        val cleaned = spokenText.trim()
        if (cleaned.isBlank()) return

        viewModelScope.launch {
            _voiceState.value = UiState.Loading
            try {
                val recentContext = _voiceTurns.value.takeLast(3).flatMap {
                    listOf("Student: ${it.userSpoken}", "Tuto: ${it.reply.englishReply}")
                }
                val reply = aiRepo.generateVoiceTutorReply(cleaned, level, recentContext)
                _voiceTurns.value = _voiceTurns.value + VoiceTurn(
                    id = "turn_${System.currentTimeMillis()}",
                    userSpoken = cleaned,
                    reply = reply
                )
                _voiceState.value = UiState.Success(reply)
                firestoreRepo.recordStudyActivity(
                    userId = currentUserId,
                    xpEarned = 15,
                    minutesEarned = 2
                )
                onReplyReady(reply)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice tutor timed out", e)
                _voiceState.value = UiState.Error("Voice Tutor timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice tutor failed", e)
                _voiceState.value = UiState.Error(e.localizedMessage ?: "Voice Tutor failed to respond.")
            }
        }
    }

    fun clearVoiceConversation() {
        _voiceTurns.value = emptyList()
        _voiceState.value = UiState.Idle
    }

    // --- 3. Grammar Checker ---
    private val _grammarState = MutableStateFlow<UiState<GrammarAnalysis?>>(UiState.Idle)
    val grammarState: StateFlow<UiState<GrammarAnalysis?>> = _grammarState.asStateFlow()

    fun checkGrammar(sentence: String, level: EnglishLevel) {
        val cleaned = sentence.trim()
        if (cleaned.isBlank()) return

        viewModelScope.launch {
            _grammarState.value = UiState.Loading
            try {
                val result = aiRepo.checkGrammar(cleaned, level)
                _grammarState.value = UiState.Success(result)
                val weakTag = result.mistakes.firstOrNull()?.ruleName
                firestoreRepo.recordStudyActivity(
                    userId = currentUserId,
                    xpEarned = 12,
                    minutesEarned = 2,
                    weakTopic = weakTag
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Grammar check timed out", e)
                _grammarState.value = UiState.Error("Grammar check timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Grammar check failed", e)
                _grammarState.value = UiState.Error(e.localizedMessage ?: "Grammar check failed.")
            }
        }
    }

    // --- 4. Vocabulary Generator ---
    private val _generatedVocabState = MutableStateFlow<UiState<List<GeneratedVocabItem>>>(UiState.Idle)
    val generatedVocabState: StateFlow<UiState<List<GeneratedVocabItem>>> = _generatedVocabState.asStateFlow()

    fun generateVocabulary(topic: String, level: EnglishLevel) {
        viewModelScope.launch {
            _generatedVocabState.value = UiState.Loading
            try {
                val items = aiRepo.generateVocabulary(topic.ifBlank { "Daily Conversation" }, level, 5)
                _generatedVocabState.value = UiState.Success(items)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vocab generation timed out", e)
                _generatedVocabState.value = UiState.Error("Vocabulary generation timed out. Try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vocab generation failed", e)
                _generatedVocabState.value = UiState.Error(e.localizedMessage ?: "Could not generate words.")
            }
        }
    }

    // --- 5. Learning Modules & Daily Practice ---
    private val _lessonState = MutableStateFlow<UiState<GeneratedLesson?>>(UiState.Idle)
    val lessonState: StateFlow<UiState<GeneratedLesson?>> = _lessonState.asStateFlow()

    private val _practiceFeedbackState = MutableStateFlow<UiState<TranslationFeedback?>>(UiState.Idle)
    val practiceFeedbackState: StateFlow<UiState<TranslationFeedback?>> = _practiceFeedbackState.asStateFlow()

    fun loadLesson(module: LearningModuleType, level: EnglishLevel, focusTopic: String) {
        viewModelScope.launch {
            _lessonState.value = UiState.Loading
            _practiceFeedbackState.value = UiState.Idle
            try {
                val lesson = aiRepo.generateLesson(module, level, focusTopic)
                _lessonState.value = UiState.Success(lesson)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Lesson generation timed out", e)
                _lessonState.value = UiState.Error("Lesson generation timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Lesson generation failed", e)
                _lessonState.value = UiState.Error(e.localizedMessage ?: "Failed to generate lesson.")
            }
        }
    }

    fun evaluatePractice(promptAsked: String, studentAttempt: String, level: EnglishLevel) {
        val attempt = studentAttempt.trim()
        if (attempt.isBlank()) return
        viewModelScope.launch {
            _practiceFeedbackState.value = UiState.Loading
            try {
                val feedback = aiRepo.evaluatePracticeResponse(promptAsked, attempt, level)
                _practiceFeedbackState.value = UiState.Success(feedback)
                firestoreRepo.recordStudyActivity(
                    userId = currentUserId,
                    xpEarned = 15,
                    minutesEarned = 3
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Practice evaluation timed out", e)
                _practiceFeedbackState.value = UiState.Error("Evaluation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Practice evaluation failed", e)
                _practiceFeedbackState.value = UiState.Error(e.localizedMessage ?: "Failed to evaluate answer.")
            }
        }
    }

    // --- 6. Quiz / Test Generator ---
    private val _quizState = MutableStateFlow<UiState<List<QuizQuestion>>>(UiState.Idle)
    val quizState: StateFlow<UiState<List<QuizQuestion>>> = _quizState.asStateFlow()

    fun generateQuiz(topic: String, level: EnglishLevel, count: Int = 5) {
        viewModelScope.launch {
            _quizState.value = UiState.Loading
            try {
                val questions = aiRepo.generateQuiz(topic, level, count)
                _quizState.value = UiState.Success(questions)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Quiz generation timed out", e)
                _quizState.value = UiState.Error("Quiz generation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = UiState.Error(e.localizedMessage ?: "Failed to generate quiz.")
            }
        }
    }

    fun resetQuiz() {
        _quizState.value = UiState.Idle
    }

    // --- 7. Daily Practice Pack ---
    private val _dailyPracticeState = MutableStateFlow<UiState<DailyPracticePack?>>(UiState.Idle)
    val dailyPracticeState: StateFlow<UiState<DailyPracticePack?>> = _dailyPracticeState.asStateFlow()

    private val _dailyEvalState = MutableStateFlow<UiState<TranslationFeedback?>>(UiState.Idle)
    val dailyEvalState: StateFlow<UiState<TranslationFeedback?>> = _dailyEvalState.asStateFlow()

    fun loadDailyPracticePack(level: EnglishLevel, weakTopics: List<String>, forceRefresh: Boolean = false) {
        if (!forceRefresh && _dailyPracticeState.value is UiState.Success) return
        viewModelScope.launch {
            _dailyPracticeState.value = UiState.Loading
            _dailyEvalState.value = UiState.Idle
            try {
                val dateLabel = SimpleDateFormat("MMM dd, yyyy", Locale.US).format(Date())
                val pack = aiRepo.generateDailyPracticePack(level, dateLabel, weakTopics)
                _dailyPracticeState.value = UiState.Success(pack)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily practice generation timed out", e)
                _dailyPracticeState.value = UiState.Error("Daily practice timed out. Please retry.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily practice generation failed", e)
                _dailyPracticeState.value = UiState.Error(e.localizedMessage ?: "Failed to load daily practice.")
            }
        }
    }

    fun evaluateDailyPractice(promptAsked: String, studentAttempt: String, level: EnglishLevel) {
        val attempt = studentAttempt.trim()
        if (attempt.isBlank()) return
        viewModelScope.launch {
            _dailyEvalState.value = UiState.Loading
            try {
                val feedback = aiRepo.evaluatePracticeResponse(promptAsked, attempt, level)
                _dailyEvalState.value = UiState.Success(feedback)
                firestoreRepo.recordStudyActivity(
                    userId = currentUserId,
                    xpEarned = 20,
                    minutesEarned = 4
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Daily evaluation timed out", e)
                _dailyEvalState.value = UiState.Error("Evaluation timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Daily evaluation failed", e)
                _dailyEvalState.value = UiState.Error(e.localizedMessage ?: "Failed to evaluate answer.")
            }
        }
    }
}
