package com.example.data.repository

import android.util.Log
import com.example.data.model.ChatMessage
import com.example.data.model.DailyPracticePack
import com.example.data.model.EnglishLevel
import com.example.data.model.ExplanationMode
import com.example.data.model.GeneratedLesson
import com.example.data.model.GeneratedVocabItem
import com.example.data.model.GrammarAnalysis
import com.example.data.model.GrammarMistake
import com.example.data.model.LearningModuleType
import com.example.data.model.LessonDialogueLine
import com.example.data.model.QuizQuestion
import com.example.data.model.TranslationFeedback
import com.example.data.model.TutorMemoryContext
import com.example.data.model.UserProfile
import com.example.data.model.VoiceTutorReply
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "TutoAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class TutoAiRepository {

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    // --- 1. Conversational Bilingual AI Tutor (Streaming) ---

    private fun buildTutorSystemInstruction(
        profile: UserProfile?,
        mode: ExplanationMode,
        memory: TutorMemoryContext
    ): Content {
        val level = EnglishLevel.fromRaw(profile?.level)
        val weak = profile?.weakTopics?.takeIf { it.isNotEmpty() }?.joinToString(", ")
            ?: "None recorded yet"
        val streak = profile?.streakDays ?: 0L
        val completed = profile?.completedLessons ?: 0L
        val recentTests = memory.recentQuizSummary.ifBlank { "No quizzes taken yet" }
        val modeGuide = when (mode) {
            ExplanationMode.BILINGUAL -> "Respond naturally in clear English, and whenever you correct grammar or explain a nuance, always add a helpful 'Hindi Samajh (हिन्दी व्याख्या):' section in simple Hindi (Devanagari + easy words)."
            ExplanationMode.HINDI_FIRST -> "Explain concepts primarily in warm, simple Hindi (Devanagari) with exact English examples and pronunciation tips."
            ExplanationMode.ENGLISH_ONLY -> "Respond strictly in clear, encouraging English tailored to the student's level, with polite inline corrections."
        }
        return content {
            text(
                """
                You are Tuto, an expert, warm, and encouraging bilingual AI English Teacher inside the #TUTO 0.2 platform.
                You understand English, Hindi (Devanagari), and Hinglish (Romanized Hindi).
                Student Learning Memory:
                - Name: ${profile?.displayName ?: "Learner"}
                - Level: ${level.displayName} (${level.hindiLabel})
                - Daily Streak: $streak days | Completed Lessons: $completed
                - Saved Vocabulary: ${memory.vocabCount} words (${memory.masteredVocabCount} mastered)
                - Recent Quiz Results: $recentTests
                - Repeated Mistakes / Weak Areas: $weak

                Teaching Rules:
                1. $modeGuide
                2. If the student makes any grammar, tense, spelling, article, or phrasing mistake, gently show:
                   - Corrected Sentence
                   - Short reason in simple Hindi (unless English-only mode)
                3. Introduce 1–2 useful vocabulary words naturally when helpful.
                4. Keep responses concise, structured, and mobile-friendly.
                5. Adapt difficulty to the student's level and weak areas, and end every reply with one interactive practice question or mini-prompt.
                """.trimIndent()
            )
        }
    }

    fun streamTutorReply(
        historyMessages: List<ChatMessage>,
        userMessage: String,
        profile: UserProfile?,
        explanationMode: ExplanationMode,
        memory: TutorMemoryContext = TutorMemoryContext()
    ): Flow<String> = flow {
        val sysInstruction = buildTutorSystemInstruction(profile, explanationMode, memory)
        val primary by lazy {
            Firebase.ai.generativeModel(
                modelName = PRIMARY_MODEL,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
                },
                systemInstruction = sysInstruction
            )
        }
        val fallback by lazy {
            Firebase.ai.generativeModel(
                modelName = FALLBACK_MODEL,
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
                },
                systemInstruction = sysInstruction
            )
        }

        val chatHistory = historyMessages.takeLast(14).map { msg ->
            content(role = if (msg.role == "model") "model" else "user") {
                text(msg.text)
            }
        }

        val fullText = runWithFallback(primary, fallback) { model ->
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            buffer.toString()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("AI Tutor returned an empty response.")
        }
    }

    // --- 2. Voice Tutor Structured Reply ---

    private val voiceReplySchema = Schema.obj(
        properties = mapOf(
            "englishReply" to Schema.string("Natural spoken English conversational response (1-3 sentences)"),
            "correctedSentence" to Schema.string("Grammatically natural version of what the student said, or empty if already natural"),
            "hindiExplanation" to Schema.string("Warm Hindi (Devanagari) explanation of any correction or vocabulary tip"),
            "pronunciationTip" to Schema.string("Short pronunciation tip for a key word in the reply"),
            "followUpQuestion" to Schema.string("One engaging follow-up question in English to keep speaking practice going")
        )
    )

    private fun voiceModel(modelName: String, level: ThinkingLevel, studentLevel: EnglishLevel) =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = voiceReplySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
            systemInstruction = content {
                text(
                    "You are Tuto Voice Coach helping a ${studentLevel.displayName} Indian student practice spoken English. " +
                        "Understand English, Hindi, or Hinglish speech input. Reply conversationally in English, fix mistakes gently, and explain in clear Hindi."
                )
            }
        )

    suspend fun generateVoiceTutorReply(
        spokenText: String,
        studentLevel: EnglishLevel,
        recentTurns: List<String>
    ): VoiceTutorReply {
        val primary by lazy { voiceModel(PRIMARY_MODEL, ThinkingLevel.LOW, studentLevel) }
        val fallback by lazy { voiceModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, studentLevel) }
        val contextBlock = if (recentTurns.isNotEmpty()) {
            "Recent conversation context:\n${recentTurns.takeLast(4).joinToString("\n")}\n\n"
        } else ""
        val prompt = "${contextBlock}Student just said: \"$spokenText\""

        val jsonString = runWithFallback(primary, fallback) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        return VoiceTutorReply(
            englishReply = json.optString("englishReply").ifBlank { "Great effort! Let's keep practicing." },
            correctedSentence = json.optString("correctedSentence"),
            hindiExplanation = json.optString("hindiExplanation"),
            pronunciationTip = json.optString("pronunciationTip"),
            followUpQuestion = json.optString("followUpQuestion")
        )
    }

    // --- 3. Grammar Checker ---

    private val grammarSchema = Schema.obj(
        properties = mapOf(
            "isCorrect" to Schema.boolean("True if the input sentence has no significant grammar or spelling errors"),
            "correctedSentence" to Schema.string("The grammatically accurate and natural English sentence"),
            "grammarScore" to Schema.integer("Grammar quality score from 0 to 100"),
            "summaryHindi" to Schema.string("Clear summary in Hindi (Devanagari) explaining overall quality and key rule"),
            "mistakes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "original" to Schema.string("Incorrect word or phrase"),
                        "correction" to Schema.string("Corrected word or phrase"),
                        "ruleName" to Schema.string("Short grammar rule name, e.g. Subject-Verb Agreement"),
                        "explanationHindi" to Schema.string("Explanation in simple Hindi (Devanagari)"),
                        "explanationEnglish" to Schema.string("Explanation in simple English")
                    )
                ),
                description = "List of grammar or phrasing mistakes found (empty if none)"
            ),
            "naturalAlternatives" to Schema.array(
                items = Schema.string(),
                description = "2 more natural or polite ways to say the same thing"
            )
        )
    )

    private val primaryGrammarModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = grammarSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackGrammarModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = grammarSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun checkGrammar(sentence: String, level: EnglishLevel): GrammarAnalysis {
        val prompt = """
            Analyze the following sentence written by a ${level.displayName} English learner (it may contain English or Hinglish mistakes).
            Fix grammar, tense, articles, prepositions, and phrasing, and explain every mistake in simple Hindi (Devanagari) and English.
            Sentence: "$sentence"
        """.trimIndent()

        val jsonString = runWithFallback(primaryGrammarModel, fallbackGrammarModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        val mistakesArr = json.optJSONArray("mistakes")
        val mistakes = buildList {
            if (mistakesArr != null) {
                for (i in 0 until mistakesArr.length()) {
                    val obj = mistakesArr.getJSONObject(i)
                    add(
                        GrammarMistake(
                            original = obj.optString("original"),
                            correction = obj.optString("correction"),
                            ruleName = obj.optString("ruleName"),
                            explanationHindi = obj.optString("explanationHindi"),
                            explanationEnglish = obj.optString("explanationEnglish")
                        )
                    )
                }
            }
        }
        val altsArr = json.optJSONArray("naturalAlternatives")
        val alternatives = buildList {
            if (altsArr != null) {
                for (i in 0 until altsArr.length()) {
                    add(altsArr.getString(i))
                }
            }
        }
        return GrammarAnalysis(
            isCorrect = json.optBoolean("isCorrect", mistakes.isEmpty()),
            correctedSentence = json.optString("correctedSentence").ifBlank { sentence },
            grammarScore = json.optInt("grammarScore", if (mistakes.isEmpty()) 98 else 70).coerceIn(0, 100),
            summaryHindi = json.optString("summaryHindi"),
            mistakes = mistakes,
            naturalAlternatives = alternatives
        )
    }

    // --- 4. Vocabulary Generator ---

    private val vocabSchema = Schema.obj(
        properties = mapOf(
            "words" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "word" to Schema.string("English vocabulary word or useful phrase"),
                        "phonetic" to Schema.string("IPA or simple pronunciation guide"),
                        "partOfSpeech" to Schema.string("Noun, Verb, Adjective, Idiom, etc."),
                        "englishMeaning" to Schema.string("Clear concise English definition"),
                        "hindiMeaning" to Schema.string("Accurate Hindi (Devanagari) meaning"),
                        "exampleSentence" to Schema.string("Natural example sentence using the word")
                    )
                )
            )
        )
    )

    private val primaryVocabModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = vocabSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackVocabModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = vocabSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun generateVocabulary(
        topic: String,
        level: EnglishLevel,
        count: Int = 5
    ): List<GeneratedVocabItem> {
        val prompt = """
            Generate $count high-utility English vocabulary words for a ${level.displayName} learner on the topic: "$topic".
            Include clear pronunciation, part of speech, English meaning, accurate Hindi (Devanagari) meaning, and a practical example sentence.
        """.trimIndent()

        val jsonString = runWithFallback(primaryVocabModel, fallbackVocabModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        val arr = json.getJSONArray("words")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            GeneratedVocabItem(
                word = obj.getString("word"),
                phonetic = obj.optString("phonetic"),
                partOfSpeech = obj.optString("partOfSpeech"),
                englishMeaning = obj.getString("englishMeaning"),
                hindiMeaning = obj.getString("hindiMeaning"),
                exampleSentence = obj.optString("exampleSentence")
            )
        }
    }

    // --- 5. Interactive Lesson & Daily Practice Generator ---

    private val lessonSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string("Engaging lesson title"),
            "summaryHindi" to Schema.string("Clear introduction and concept explanation in Hindi (Devanagari)"),
            "keyPoints" to Schema.array(
                items = Schema.string(),
                description = "4 concise actionable rules or key phrases with Hindi meaning"
            ),
            "dialogue" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "speaker" to Schema.string("Speaker name/role"),
                        "english" to Schema.string("Natural English line"),
                        "hindi" to Schema.string("Hindi translation")
                    )
                ),
                description = "4-line realistic practice dialogue"
            ),
            "practicePrompt" to Schema.string("A practice exercise or Hindi sentence for the student to translate/answer in English"),
            "sampleAnswer" to Schema.string("Model answer in English")
        )
    )

    private val primaryLessonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lessonSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackLessonModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lessonSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun generateLesson(
        module: LearningModuleType,
        level: EnglishLevel,
        focusTopic: String
    ): GeneratedLesson {
        val extraGuide = when (module) {
            LearningModuleType.UP_BOARD_10 ->
                "Format specifically for UP Board Class 10 English Board Exam preparation: include exam-scoring tips, Hindi explanation, model format/examples (for essays, letters, articles, comprehension, or grammar transformation), and a board-style practice prompt."
            LearningModuleType.TRANSLATION ->
                "Focus on Hindi-to-English translation patterns. In practicePrompt, provide a clear Hindi sentence for the student to translate into English."
            else ->
                "Provide a helpful Hindi overview, 4 clear key rules/phrases, a 4-line real-world English+Hindi dialogue, and an interactive practice prompt for the student."
        }
        val prompt = """
            Create an interactive English learning lesson for module "${module.title}" (${module.subtitle}) at ${level.displayName} level.
            Focus topic: "$focusTopic".
            $extraGuide
        """.trimIndent()

        val jsonString = runWithFallback(primaryLessonModel, fallbackLessonModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        val kpArr = json.optJSONArray("keyPoints")
        val keyPoints = buildList {
            if (kpArr != null) {
                for (i in 0 until kpArr.length()) add(kpArr.getString(i))
            }
        }
        val dlgArr = json.optJSONArray("dialogue")
        val dialogue = buildList {
            if (dlgArr != null) {
                for (i in 0 until dlgArr.length()) {
                    val obj = dlgArr.getJSONObject(i)
                    add(
                        LessonDialogueLine(
                            speaker = obj.optString("speaker"),
                            english = obj.optString("english"),
                            hindi = obj.optString("hindi")
                        )
                    )
                }
            }
        }
        return GeneratedLesson(
            title = json.optString("title").ifBlank { module.title },
            summaryHindi = json.optString("summaryHindi"),
            keyPoints = keyPoints,
            dialogue = dialogue,
            practicePrompt = json.optString("practicePrompt"),
            sampleAnswer = json.optString("sampleAnswer")
        )
    }

    // --- 6. Practice / Translation Evaluator ---

    private val translationFeedbackSchema = Schema.obj(
        properties = mapOf(
            "accuracyScore" to Schema.integer("Score from 0 to 100"),
            "idealTranslation" to Schema.string("Natural, accurate English response"),
            "feedbackHindi" to Schema.string("Constructive explanation in simple Hindi (Devanagari)"),
            "feedbackEnglish" to Schema.string("Short encouraging feedback in English"),
            "alternativeWay" to Schema.string("One more fluent way to express it")
        )
    )

    private val primaryEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationFeedbackSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackEvalModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = translationFeedbackSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun evaluatePracticeResponse(
        promptAsked: String,
        studentAttempt: String,
        level: EnglishLevel
    ): TranslationFeedback {
        val prompt = """
            Evaluate a ${level.displayName} student's English response to this practice prompt.
            Practice Prompt: "$promptAsked"
            Student's Answer: "$studentAttempt"
            Give an accuracy score (0-100), the ideal English phrasing, helpful feedback in Hindi (Devanagari) and English, and one natural alternative.
        """.trimIndent()

        val jsonString = runWithFallback(primaryEvalModel, fallbackEvalModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        return TranslationFeedback(
            accuracyScore = json.optInt("accuracyScore", 80).coerceIn(0, 100),
            idealTranslation = json.optString("idealTranslation"),
            feedbackHindi = json.optString("feedbackHindi"),
            feedbackEnglish = json.optString("feedbackEnglish"),
            alternativeWay = json.optString("alternativeWay")
        )
    }

    // --- 7. MCQ Quiz Generator ---

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string("Clear English MCQ question"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer options"
                        ),
                        "correctIndex" to Schema.integer("0-based index (0, 1, 2, or 3) of the correct option"),
                        "explanationEnglish" to Schema.string("Concise English explanation"),
                        "explanationHindi" to Schema.string("Clear Hindi (Devanagari) explanation of why the answer is right"),
                        "topicTag" to Schema.string("Specific grammar/vocab sub-topic, e.g. Prepositions")
                    )
                )
            )
        )
    )

    private val primaryQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackQuizModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = quizSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun generateQuiz(
        topic: String,
        level: EnglishLevel,
        count: Int = 5
    ): List<QuizQuestion> {
        val prompt = """
            Generate exactly $count multiple-choice English questions for a ${level.displayName} learner on topic "$topic".
            Each question MUST have exactly 4 distinct options, a valid correctIndex (0-3), a concise English explanation, and a clear Hindi (Devanagari) explanation.
        """.trimIndent()

        val jsonString = runWithFallback(primaryQuizModel, fallbackQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        val arr = json.getJSONArray("questions")
        return (0 until arr.length()).map { i ->
            val obj = arr.getJSONObject(i)
            val optArr = obj.getJSONArray("options")
            val options = (0 until optArr.length()).map { optArr.getString(it) }
                .take(4)
                .let { list ->
                    if (list.size == 4) list else list + List(4 - list.size) { "Option ${it + 1}" }
                }
            QuizQuestion(
                question = obj.getString("question"),
                options = options,
                correctIndex = obj.optInt("correctIndex", 0).coerceIn(0, 3),
                explanationEnglish = obj.optString("explanationEnglish"),
                explanationHindi = obj.optString("explanationHindi"),
                topicTag = obj.optString("topicTag").ifBlank { topic }
            )
        }
    }

    // --- 8. Daily Practice Pack Generator ---

    private val dailyPracticeSchema = Schema.obj(
        properties = mapOf(
            "wordOfDay" to Schema.string("One useful English word for today"),
            "wordPronunciation" to Schema.string("Simple pronunciation or IPA"),
            "wordHindiMeaning" to Schema.string("Clear Hindi (Devanagari) meaning"),
            "wordExample" to Schema.string("Natural English example sentence"),
            "sentenceOfDayEnglish" to Schema.string("One practical daily-use English sentence"),
            "sentenceOfDayHindi" to Schema.string("Natural Hindi translation of the sentence"),
            "grammarChallengePrompt" to Schema.string("One incorrect English sentence for the student to spot and fix"),
            "grammarChallengeFix" to Schema.string("The corrected English sentence"),
            "grammarChallengeHindiTip" to Schema.string("Short Hindi explanation of the grammar rule"),
            "speakingQuestion" to Schema.string("One engaging English speaking practice question"),
            "translationHindiPrompt" to Schema.string("One Hindi sentence for the student to translate into English"),
            "translationSampleAnswer" to Schema.string("Ideal English translation")
        )
    )

    private val primaryDailyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dailyPracticeSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            }
        )
    }

    private val fallbackDailyModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = dailyPracticeSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            }
        )
    }

    suspend fun generateDailyPracticePack(
        level: EnglishLevel,
        dateLabel: String,
        weakTopics: List<String>
    ): DailyPracticePack {
        val focus = weakTopics.takeIf { it.isNotEmpty() }?.joinToString(", ") ?: "Daily Grammar & Fluency"
        val prompt = """
            Generate a fresh Daily English Practice Pack for $dateLabel tailored to a ${level.displayName} Indian learner.
            Student weak areas to reinforce: $focus.
            Include: Word of the Day, Sentence of the Day, a Grammar Challenge (broken sentence + fix + Hindi tip), a Speaking Question, and a Hindi-to-English Translation Exercise.
        """.trimIndent()

        val jsonString = runWithFallback(primaryDailyModel, fallbackDailyModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        val json = JSONObject(jsonString)
        return DailyPracticePack(
            dateLabel = dateLabel,
            wordOfDay = json.optString("wordOfDay").ifBlank { "Resilient" },
            wordPronunciation = json.optString("wordPronunciation"),
            wordHindiMeaning = json.optString("wordHindiMeaning"),
            wordExample = json.optString("wordExample"),
            sentenceOfDayEnglish = json.optString("sentenceOfDayEnglish"),
            sentenceOfDayHindi = json.optString("sentenceOfDayHindi"),
            grammarChallengePrompt = json.optString("grammarChallengePrompt"),
            grammarChallengeFix = json.optString("grammarChallengeFix"),
            grammarChallengeHindiTip = json.optString("grammarChallengeHindiTip"),
            speakingQuestion = json.optString("speakingQuestion"),
            translationHindiPrompt = json.optString("translationHindiPrompt"),
            translationSampleAnswer = json.optString("translationSampleAnswer")
        )
    }
}
