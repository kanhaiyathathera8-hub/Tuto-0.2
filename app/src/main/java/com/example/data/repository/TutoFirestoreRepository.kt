package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.awaitResult
import com.example.core.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.ChatSession
import com.example.data.model.EnglishLevel
import com.example.data.model.LessonProgress
import com.example.data.model.TestResult
import com.example.data.model.UserProfile
import com.example.data.model.VocabWord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class TutoFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(100)
        return cleaned.ifBlank { "doc_${System.currentTimeMillis()}" }
    }

    private fun todayDateString(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    private fun currentDayIndexMonZero(): Int {
        // Calendar.MONDAY == 2 -> 0, ..., Calendar.SUNDAY == 1 -> 6
        val day = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        return (day + 5) % 7
    }

    // --- User Profile ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String?,
        email: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().awaitResult()
            val safeName = displayName?.trim()?.takeIf { it.isNotBlank() }?.take(80) ?: "Learner"
            val safeEmail = email?.trim()?.take(120)
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "level" to EnglishLevel.BEGINNER.name,
                    "dailyGoalMinutes" to 15L,
                    "streakDays" to 1L,
                    "lastPracticeDay" to todayDateString(),
                    "totalXp" to 0L,
                    "completedLessons" to 0L,
                    "totalMinutes" to 0L,
                    "weeklyMinutes" to listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
                    "weakTopics" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!safeEmail.isNullOrBlank()) {
                    payload["email"] = safeEmail
                }
                docRef.set(payload).awaitResult()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserLevelAndGoal(
        userId: String,
        level: EnglishLevel,
        dailyGoalMinutes: Int,
        displayName: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val updates = mutableMapOf<String, Any>(
                "level" to level.name,
                "dailyGoalMinutes" to dailyGoalMinutes.coerceIn(5, 180).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!displayName.isNullOrBlank()) {
                updates["displayName"] = displayName.trim().take(80)
            }
            db.collection("users").document(uid).update(updates).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordStudyActivity(
        userId: String,
        xpEarned: Int,
        minutesEarned: Int,
        completedLessonDelta: Int = 0,
        weakTopic: String? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().awaitResult()
            val today = todayDateString()
            val yesterday = yesterdayDateString()

            if (!snap.exists()) {
                ensureUserProfile(uid, auth.currentUser?.displayName, auth.currentUser?.email)
            }
            val currentSnap = if (snap.exists()) snap else docRef.get().awaitResult()
            val currentStreak = currentSnap.getLong("streakDays") ?: 0L
            val lastDay = currentSnap.getString("lastPracticeDay").orEmpty()
            val newStreak = when (lastDay) {
                today -> maxOf(1L, currentStreak)
                yesterday -> currentStreak + 1L
                else -> 1L
            }

            val existingWeekly = (currentSnap.get("weeklyMinutes") as? List<*>)
                ?.mapNotNull { (it as? Number)?.toLong() }
                ?.toMutableList()
                ?: MutableList(7) { 0L }
            while (existingWeekly.size < 7) existingWeekly.add(0L)
            val dayIdx = currentDayIndexMonZero()
            existingWeekly[dayIdx] = (existingWeekly[dayIdx] + minutesEarned.coerceAtLeast(1)).coerceAtMost(600L)

            val currentWeak = (currentSnap.get("weakTopics") as? List<*>)
                ?.mapNotNull { it as? String }
                ?.toMutableList()
                ?: mutableListOf()
            val cleanedWeak = weakTopic?.trim()?.takeIf { it.isNotBlank() }?.take(60)
            if (cleanedWeak != null && cleanedWeak !in currentWeak) {
                currentWeak.add(0, cleanedWeak)
                while (currentWeak.size > 10) currentWeak.removeAt(currentWeak.lastIndex)
            }

            val updates = mapOf(
                "streakDays" to newStreak,
                "lastPracticeDay" to today,
                "totalXp" to FieldValue.increment(xpEarned.coerceAtLeast(0).toLong()),
                "totalMinutes" to FieldValue.increment(minutesEarned.coerceAtLeast(0).toLong()),
                "completedLessons" to FieldValue.increment(completedLessonDelta.coerceAtLeast(0).toLong()),
                "weeklyMinutes" to existingWeekly.take(7),
                "weakTopics" to currentWeak,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updates).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Chat Sessions & Messages ---

    fun observeChatSessions(userId: String): Flow<List<ChatSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/chatSessions"
        emitAll(
            db.collection("users").document(uid).collection("chatSessions")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ChatSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createChatSession(
        userId: String,
        title: String,
        topic: String = "General"
    ): Result<String> {
        var path = "users/$userId/chatSessions"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("chatSessions").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to title.trim().ifBlank { "AI Tutor Chat" }.take(100),
                "topic" to topic.trim().take(60),
                "lastMessage" to "",
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).awaitResult()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteChatSession(userId: String, sessionId: String): Result<Unit> {
        val path = "users/$userId/chatSessions/$sessionId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(sessionId.isNotBlank())
            db.collection("users").document(uid)
                .collection("chatSessions").document(sessionId)
                .delete().awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(userId: String, sessionId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        require(sessionId.isNotBlank())
        val path = "users/$uid/chatSessions/$sessionId/messages"
        emitAll(
            db.collection("users").document(uid)
                .collection("chatSessions").document(sessionId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun addChatMessage(
        userId: String,
        sessionId: String,
        role: String,
        text: String,
        hindiNote: String? = null,
        updateSessionTitle: String? = null
    ): Result<Unit> {
        var path = "users/$userId/chatSessions/$sessionId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(sessionId.isNotBlank())
            val validRole = if (role == "model") "model" else "user"
            val cleanText = text.trim().ifBlank { "..." }.take(12000)
            val sessionRef = db.collection("users").document(uid)
                .collection("chatSessions").document(sessionId)
            val msgRef = sessionRef.collection("messages").document()
            path = msgRef.path

            val msgPayload = buildMap<String, Any> {
                put("userId", uid)
                put("role", validRole)
                put("text", cleanText)
                hindiNote?.trim()?.takeIf { it.isNotBlank() }?.take(4000)?.let {
                    put("hindiNote", it)
                }
                put("createdAt", FieldValue.serverTimestamp())
            }

            msgRef.set(msgPayload).awaitResult()

            val sessionUpdates = mutableMapOf<String, Any>(
                "lastMessage" to cleanText.take(280),
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!updateSessionTitle.isNullOrBlank()) {
                sessionUpdates["title"] = updateSessionTitle.trim().take(100)
            }
            sessionRef.update(sessionUpdates).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Vocabulary ---

    fun observeVocabulary(userId: String): Flow<List<VocabWord>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/vocabulary"
        emitAll(
            db.collection("users").document(uid).collection("vocabulary")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(VocabWord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveVocabWord(
        userId: String,
        word: String,
        phonetic: String,
        partOfSpeech: String,
        englishMeaning: String,
        hindiMeaning: String,
        exampleSentence: String,
        level: EnglishLevel
    ): Result<Unit> {
        var path = "users/$userId/vocabulary"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val cleanWord = word.trim().ifBlank { "Word" }.take(80)
            val docId = sanitizeDocId("w_${cleanWord.lowercase(Locale.US)}")
            val docRef = db.collection("users").document(uid).collection("vocabulary").document(docId)
            path = docRef.path
            val existingSnap = docRef.get().awaitResult()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "phonetic" to phonetic.trim().take(80),
                        "partOfSpeech" to partOfSpeech.trim().take(40),
                        "englishMeaning" to englishMeaning.trim().ifBlank { cleanWord }.take(400),
                        "hindiMeaning" to hindiMeaning.trim().ifBlank { cleanWord }.take(400),
                        "exampleSentence" to exampleSentence.trim().take(400),
                        "level" to level.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "word" to cleanWord,
                    "phonetic" to phonetic.trim().take(80),
                    "partOfSpeech" to partOfSpeech.trim().take(40),
                    "englishMeaning" to englishMeaning.trim().ifBlank { cleanWord }.take(400),
                    "hindiMeaning" to hindiMeaning.trim().ifBlank { cleanWord }.take(400),
                    "exampleSentence" to exampleSentence.trim().take(400),
                    "level" to level.name,
                    "mastered" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).awaitResult()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleVocabMastered(userId: String, wordId: String, mastered: Boolean): Result<Unit> {
        val path = "users/$userId/vocabulary/$wordId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(wordId.isNotBlank())
            db.collection("users").document(uid)
                .collection("vocabulary").document(wordId)
                .update(
                    mapOf(
                        "mastered" to mastered,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVocabWord(userId: String, wordId: String): Result<Unit> {
        val path = "users/$userId/vocabulary/$wordId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            require(wordId.isNotBlank())
            db.collection("users").document(uid)
                .collection("vocabulary").document(wordId)
                .delete().awaitResult()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Test Results ---

    fun observeTestResults(userId: String): Flow<List<TestResult>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/testResults"
        emitAll(
            db.collection("users").document(uid).collection("testResults")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(TestResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveTestResult(
        userId: String,
        topic: String,
        level: EnglishLevel,
        score: Int,
        totalQuestions: Int,
        percentage: Int,
        weakArea: String
    ): Result<Unit> {
        var path = "users/$userId/testResults"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("testResults").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "topic" to topic.trim().ifBlank { "General English" }.take(80),
                "level" to level.name,
                "score" to score.coerceIn(0, 100).toLong(),
                "totalQuestions" to totalQuestions.coerceIn(1, 50).toLong(),
                "percentage" to percentage.coerceIn(0, 100).toLong(),
                "weakArea" to weakArea.trim().take(120),
                "createdAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).awaitResult()
            recordStudyActivity(
                userId = uid,
                xpEarned = 20 + (score * 10),
                minutesEarned = 5,
                weakTopic = weakArea.takeIf { percentage < 80 }
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- Lesson Progress ---

    fun observeLessonProgress(userId: String): Flow<List<LessonProgress>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/lessonProgress"
        emitAll(
            db.collection("users").document(uid).collection("lessonProgress")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap -> snap.toObjects(LessonProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val ex = fsError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun saveLessonCompletion(
        userId: String,
        moduleId: String,
        title: String,
        level: EnglishLevel,
        score: Int = 100
    ): Result<Unit> {
        val docId = sanitizeDocId("lesson_${moduleId}_${level.name.lowercase(Locale.US)}")
        val path = "users/$userId/lessonProgress/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid).collection("lessonProgress").document(docId)
            val snap = docRef.get().awaitResult()
            val wasAlreadyCompleted = snap.exists() && (snap.getBoolean("completed") == true)
            if (snap.exists()) {
                docRef.update(
                    mapOf(
                        "title" to title.trim().ifBlank { moduleId }.take(120),
                        "level" to level.name,
                        "completed" to true,
                        "score" to score.coerceIn(0, 100).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "moduleId" to moduleId.trim().take(60),
                        "title" to title.trim().ifBlank { moduleId }.take(120),
                        "level" to level.name,
                        "completed" to true,
                        "score" to score.coerceIn(0, 100).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).awaitResult()
            }
            recordStudyActivity(
                userId = uid,
                xpEarned = 35,
                minutesEarned = 8,
                completedLessonDelta = if (wasAlreadyCompleted) 0 else 1
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
