package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class EnglishLevel(val displayName: String, val hindiLabel: String) {
    BEGINNER("Beginner", "शुरुआती (A1–A2)"),
    INTERMEDIATE("Intermediate", "मध्यम (B1–B2)"),
    ADVANCED("Advanced", "उन्नत (C1–C2)");

    companion object {
        fun fromRaw(raw: String?): EnglishLevel =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BEGINNER
    }
}

enum class ExplanationMode(val displayName: String, val description: String) {
    BILINGUAL("English + Hindi", "English answers with clear Hindi explanations"),
    HINDI_FIRST("Hindi Guided", "Detailed Hindi breakdown for every English concept"),
    ENGLISH_ONLY("English Immersion", "Pure English responses with advanced tips")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val email: String = "",
    val level: String = EnglishLevel.BEGINNER.name,
    val dailyGoalMinutes: Long = 15L,
    val streakDays: Long = 0L,
    val lastPracticeDay: String = "",
    val totalXp: Long = 0L,
    val completedLessons: Long = 0L,
    val totalMinutes: Long = 0L,
    val weeklyMinutes: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
    val weakTopics: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Tutor Chat",
    val topic: String = "General",
    val lastMessage: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val hindiNote: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabWord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val word: String = "",
    val phonetic: String = "",
    val partOfSpeech: String = "",
    val englishMeaning: String = "",
    val hindiMeaning: String = "",
    val exampleSentence: String = "",
    val level: String = EnglishLevel.BEGINNER.name,
    val mastered: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TestResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val level: String = EnglishLevel.BEGINNER.name,
    val score: Long = 0L,
    val totalQuestions: Long = 5L,
    val percentage: Long = 0L,
    val weakArea: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LessonProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val moduleId: String = "",
    val title: String = "",
    val level: String = EnglishLevel.BEGINNER.name,
    val completed: Boolean = false,
    val score: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

// AI Domain Models
data class GrammarMistake(
    val original: String,
    val correction: String,
    val ruleName: String,
    val explanationHindi: String,
    val explanationEnglish: String
)

data class GrammarAnalysis(
    val isCorrect: Boolean,
    val correctedSentence: String,
    val grammarScore: Int,
    val summaryHindi: String,
    val mistakes: List<GrammarMistake>,
    val naturalAlternatives: List<String>
)

data class GeneratedVocabItem(
    val word: String,
    val phonetic: String,
    val partOfSpeech: String,
    val englishMeaning: String,
    val hindiMeaning: String,
    val exampleSentence: String
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanationEnglish: String,
    val explanationHindi: String,
    val topicTag: String
)

data class LessonDialogueLine(
    val speaker: String,
    val english: String,
    val hindi: String
)

data class GeneratedLesson(
    val title: String,
    val summaryHindi: String,
    val keyPoints: List<String>,
    val dialogue: List<LessonDialogueLine>,
    val practicePrompt: String,
    val sampleAnswer: String
)

data class VoiceTutorReply(
    val englishReply: String,
    val correctedSentence: String,
    val hindiExplanation: String,
    val pronunciationTip: String,
    val followUpQuestion: String
)

data class TranslationFeedback(
    val accuracyScore: Int,
    val idealTranslation: String,
    val feedbackHindi: String,
    val feedbackEnglish: String,
    val alternativeWay: String
)

data class DailyPracticePack(
    val dateLabel: String,
    val wordOfDay: String,
    val wordPronunciation: String,
    val wordHindiMeaning: String,
    val wordExample: String,
    val sentenceOfDayEnglish: String,
    val sentenceOfDayHindi: String,
    val grammarChallengePrompt: String,
    val grammarChallengeFix: String,
    val grammarChallengeHindiTip: String,
    val speakingQuestion: String,
    val translationHindiPrompt: String,
    val translationSampleAnswer: String
)

data class TutorMemoryContext(
    val vocabCount: Int = 0,
    val masteredVocabCount: Int = 0,
    val recentQuizSummary: String = ""
)

enum class LearningModuleType(
    val id: String,
    val title: String,
    val subtitle: String,
    val hindiTag: String,
    val targetLevel: EnglishLevel
) {
    BEGINNER(
        id = "beginner_english",
        title = "Beginner English",
        subtitle = "Basic vocabulary, helping verbs, simple sentences & daily talk",
        hindiTag = "शुरुआती अंग्रेजी",
        targetLevel = EnglishLevel.BEGINNER
    ),
    INTERMEDIATE(
        id = "intermediate_english",
        title = "Intermediate English",
        subtitle = "Tenses, active/passive voice, direct/indirect speech & writing",
        hindiTag = "मध्यम स्तर",
        targetLevel = EnglishLevel.INTERMEDIATE
    ),
    ADVANCED(
        id = "advanced_english",
        title = "Advanced English",
        subtitle = "Fluency, interview English, public speaking & executive skills",
        hindiTag = "उन्नत अंग्रेजी",
        targetLevel = EnglishLevel.ADVANCED
    ),
    UP_BOARD_10(
        id = "up_board_class_10",
        title = "UP Board Class 10",
        subtitle = "Grammar, essays, letters, articles, unseen passages & PYQs",
        hindiTag = "यूपी बोर्ड कक्षा 10",
        targetLevel = EnglishLevel.INTERMEDIATE
    ),
    GRAMMAR_MASTERY(
        id = "grammar_mastery",
        title = "Grammar Mastery",
        subtitle = "Tenses, articles, prepositions, sentence improvement & voice",
        hindiTag = "व्याकरण अभ्यास",
        targetLevel = EnglishLevel.INTERMEDIATE
    ),
    TRANSLATION(
        id = "hindi_english_translation",
        title = "Hindi ↔ English",
        subtitle = "Translate real-life Hindi thoughts into natural English",
        hindiTag = "अनुवाद अभ्यास",
        targetLevel = EnglishLevel.BEGINNER
    ),
    DAILY_PRACTICE(
        id = "daily_practice",
        title = "Daily Practice",
        subtitle = "Real-world scenarios: café, interview, travel & phone calls",
        hindiTag = "दैनिक बातचीत",
        targetLevel = EnglishLevel.INTERMEDIATE
    )
}
