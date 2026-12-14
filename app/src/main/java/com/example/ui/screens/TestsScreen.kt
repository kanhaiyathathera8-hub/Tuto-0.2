package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EnglishLevel
import com.example.data.model.QuizQuestion
import com.example.data.model.TestResult
import com.example.ui.components.TutoErrorBanner
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoGradientButton
import com.example.ui.state.UiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseError
import kotlinx.coroutines.delay

private const val TIMED_QUIZ_SECONDS = 180

private val TEST_TOPICS = listOf(
    "Mixed English",
    "Tenses & Verbs",
    "Articles & Prepositions",
    "Vocabulary & Synonyms",
    "Translation (Hindi → English)",
    "UP Board Class 10 Practice",
    "Business & Interview"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TestsScreen(
    quizState: UiState<List<QuizQuestion>>,
    testResultsState: UiState<List<TestResult>>,
    defaultLevel: EnglishLevel,
    onGenerateQuiz: (String, EnglishLevel, Int) -> Unit,
    onSaveResult: (String, EnglishLevel, Int, Int, Int, String) -> Unit,
    onResetQuiz: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTopic by remember { mutableStateOf(TEST_TOPICS.first()) }
    var selectedLevel by remember(defaultLevel) { mutableStateOf(defaultLevel) }
    var isTimedMode by remember { mutableStateOf(true) }
    var remainingSeconds by remember { mutableIntStateOf(TIMED_QUIZ_SECONDS) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var currentIndex by remember { mutableIntStateOf(0) }
    val selectedAnswers = remember { mutableStateMapOf<Int, Int>() }
    var quizFinished by remember { mutableStateOf(false) }

    val history = (testResultsState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(quizState, quizFinished, isTimedMode) {
        val questions = (quizState as? UiState.Success)?.data.orEmpty()
        if (quizState is UiState.Success && questions.isNotEmpty() && !quizFinished) {
            while (!quizFinished) {
                delay(1000L)
                elapsedSeconds += 1
                if (isTimedMode) {
                    if (remainingSeconds > 1) {
                        remainingSeconds -= 1
                    } else {
                        remainingSeconds = 0
                        val correctCount = questions.indices.count { i ->
                            selectedAnswers[i] == questions[i].correctIndex
                        }
                        val pct = ((correctCount * 100f) / questions.size).toInt()
                        val firstMissedTag = questions.indices
                            .firstOrNull { i -> selectedAnswers[i] != questions[i].correctIndex }
                            ?.let { questions[it].topicTag }
                            .orEmpty()
                        quizFinished = true
                        onSaveResult(
                            selectedTopic,
                            selectedLevel,
                            correctCount,
                            questions.size,
                            pct,
                            firstMissedTag
                        )
                    }
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("tests_screen")
    ) {
        TopAppBar(
            title = { Text("English Quiz Studio") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (quizState) {
                    is UiState.Idle -> {
                        item {
                            TutoGlassCard {
                                Text(
                                    text = "Configure Your AI MCQ Test",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "5 fresh questions with 4 options, automatic scoring & Hindi explanations.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(12.dp))
                                Text("Difficulty Level", style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EnglishLevel.entries.forEach { lvl ->
                                        FilterChip(
                                            selected = selectedLevel == lvl,
                                            onClick = { selectedLevel = lvl },
                                            label = { Text(lvl.displayName) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Text("Topic", style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TEST_TOPICS.forEach { topic ->
                                        FilterChip(
                                            selected = selectedTopic == topic,
                                            onClick = { selectedTopic = topic },
                                            label = { Text(topic) }
                                        )
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Timed Challenge (3 min)",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = "Auto-submits when countdown reaches 00:00",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = isTimedMode,
                                        onCheckedChange = { isTimedMode = it },
                                        modifier = Modifier.testTag("timed_quiz_switch")
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                TutoGradientButton(
                                    text = if (isTimedMode) "Start Timed 5-Question Quiz" else "Start 5-Question Quiz",
                                    onClick = {
                                        currentIndex = 0
                                        selectedAnswers.clear()
                                        quizFinished = false
                                        remainingSeconds = TIMED_QUIZ_SECONDS
                                        elapsedSeconds = 0
                                        onGenerateQuiz(selectedTopic, selectedLevel, 5)
                                    },
                                    icon = Icons.Rounded.Quiz,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("start_quiz_button")
                                )
                            }
                        }

                        if (history.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Saved Test Results",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                            items(history) { res ->
                                TutoGlassCard(contentPadding = PaddingValues(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = res.topic,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${res.level} • Score ${res.score}/${res.totalQuestions}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (res.weakArea.isNotBlank()) {
                                                Text(
                                                    text = "Focus: ${res.weakArea}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AmberAccent
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = (if (res.percentage >= 70) EmeraldAccent else AmberAccent)
                                                .copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "${res.percentage}%",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (res.percentage >= 70) EmeraldAccent else AmberAccent,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    is UiState.Loading -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(36.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = NeonCyan)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Generating $selectedLevel quiz on $selectedTopic…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is UiState.Error -> {
                        item {
                            TutoErrorBanner(
                                message = quizState.message,
                                onRetry = { onGenerateQuiz(selectedTopic, selectedLevel, 5) }
                            )
                        }
                    }

                    is UiState.Success -> {
                        val questions = quizState.data
                        if (questions.isEmpty()) {
                            item {
                                TutoErrorBanner(
                                    message = "No questions generated. Please retry.",
                                    onRetry = { onGenerateQuiz(selectedTopic, selectedLevel, 5) }
                                )
                            }
                        } else if (!quizFinished) {
                            val q = questions[currentIndex.coerceIn(0, questions.lastIndex)]
                            val chosen = selectedAnswers[currentIndex]

                            item {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Question ${currentIndex + 1} of ${questions.size}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = NeonCyan
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (isTimedMode) {
                                                val mins = remainingSeconds / 60
                                                val secs = remainingSeconds % 60
                                                val urgent = remainingSeconds <= 30
                                                Surface(
                                                    shape = RoundedCornerShape(999.dp),
                                                    color = (if (urgent) RoseError else AmberAccent).copy(alpha = 0.16f),
                                                    modifier = Modifier.testTag("quiz_timer_badge")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Timer,
                                                            contentDescription = "Time remaining",
                                                            tint = if (urgent) RoseError else AmberAccent,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                        Text(
                                                            text = String.format("%02d:%02d", mins, secs),
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (urgent) RoseError else AmberAccent,
                                                            fontWeight = FontWeight.Bold
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = q.topicTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ElectricPurple
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = { (currentIndex + 1).toFloat() / questions.size.toFloat() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp)),
                                        color = NeonCyan,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }

                            item {
                                TutoGlassCard {
                                    Text(
                                        text = q.question,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(14.dp))

                                    q.options.forEachIndexed { optIdx, optionText ->
                                        val isSelected = chosen == optIdx
                                        val isCorrectOption = optIdx == q.correctIndex
                                        val revealed = chosen != null

                                        val borderCol = when {
                                            revealed && isCorrectOption -> EmeraldAccent
                                            revealed && isSelected && !isCorrectOption -> RoseError
                                            isSelected -> NeonCyan
                                            else -> MaterialTheme.colorScheme.outlineVariant
                                        }
                                        val bgCol = when {
                                            revealed && isCorrectOption -> EmeraldAccent.copy(alpha = 0.14f)
                                            revealed && isSelected && !isCorrectOption -> RoseError.copy(alpha = 0.14f)
                                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        }
                                        val labelChar = ('A' + optIdx).toString()

                                        Card(
                                            onClick = {
                                                if (chosen == null) {
                                                    selectedAnswers[currentIndex] = optIdx
                                                }
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 5.dp)
                                                .testTag("quiz_option_$optIdx"),
                                            shape = MaterialTheme.shapes.small,
                                            colors = CardDefaults.cardColors(containerColor = bgCol),
                                            border = BorderStroke(1.dp, borderCol)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = borderCol.copy(alpha = 0.22f),
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Text(
                                                            text = labelChar,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = optionText,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (revealed && isCorrectOption) {
                                                    Icon(
                                                        Icons.Rounded.CheckCircle,
                                                        contentDescription = "Correct",
                                                        tint = EmeraldAccent
                                                    )
                                                } else if (revealed && isSelected && !isCorrectOption) {
                                                    Icon(
                                                        Icons.Rounded.Close,
                                                        contentDescription = "Incorrect",
                                                        tint = RoseError
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (chosen != null) {
                                        Spacer(Modifier.height(12.dp))
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = if (chosen == q.correctIndex) "Correct! (सही जवाब)" else "Explanation (व्याख्या)",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = if (chosen == q.correctIndex) EmeraldAccent else NeonCyan
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = q.explanationHindi,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = q.explanationEnglish,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (currentIndex > 0) {
                                        OutlinedButton(
                                            onClick = { currentIndex -= 1 },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(50.dp)
                                        ) {
                                            Text("Previous")
                                        }
                                    }
                                    TutoGradientButton(
                                        text = if (currentIndex == questions.lastIndex) "Finish & Save Score"
                                        else "Next Question",
                                        onClick = {
                                            if (currentIndex < questions.lastIndex) {
                                                currentIndex += 1
                                            } else {
                                                val correctCount = questions.indices.count { i ->
                                                    selectedAnswers[i] == questions[i].correctIndex
                                                }
                                                val pct = ((correctCount * 100f) / questions.size).toInt()
                                                val firstMissedTag = questions.indices
                                                    .firstOrNull { i -> selectedAnswers[i] != questions[i].correctIndex }
                                                    ?.let { questions[it].topicTag }
                                                    .orEmpty()
                                                quizFinished = true
                                                onSaveResult(
                                                    selectedTopic,
                                                    selectedLevel,
                                                    correctCount,
                                                    questions.size,
                                                    pct,
                                                    firstMissedTag
                                                )
                                            }
                                        },
                                        enabled = chosen != null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("quiz_next_button")
                                    )
                                }
                            }
                        } else {
                            // Summary & Review
                            val correctCount = questions.indices.count { i ->
                                selectedAnswers[i] == questions[i].correctIndex
                            }
                            val pct = ((correctCount * 100f) / questions.size).toInt()
                            val missedTopics = questions.indices
                                .filter { i -> selectedAnswers[i] != questions[i].correctIndex }
                                .map { questions[it].topicTag }
                                .filter { it.isNotBlank() }
                                .distinct()
                            val timeMin = elapsedSeconds / 60
                            val timeSec = elapsedSeconds % 60

                            item {
                                TutoGlassCard(borderColor = if (pct >= 70) EmeraldAccent else AmberAccent) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (pct >= 80) "Excellent Work!" else "Good Effort!",
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "$pct%",
                                            style = MaterialTheme.typography.displayLarge,
                                            color = if (pct >= 70) EmeraldAccent else AmberAccent
                                        )
                                        Text(
                                            text = "$correctCount out of ${questions.size} correct • Saved to Progress",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "Time taken: ${String.format("%02d:%02d", timeMin, timeSec)}" +
                                                if (missedTopics.isNotEmpty()) " • Focus: ${missedTopics.joinToString(", ")}" else " • Zero weak spots!",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (missedTopics.isEmpty()) EmeraldAccent else NeonCyan
                                        )
                                        Spacer(Modifier.height(14.dp))
                                        Button(
                                            onClick = {
                                                selectedAnswers.clear()
                                                currentIndex = 0
                                                quizFinished = false
                                                remainingSeconds = TIMED_QUIZ_SECONDS
                                                elapsedSeconds = 0
                                                onResetQuiz()
                                            }
                                        ) {
                                            Icon(Icons.Rounded.Replay, contentDescription = null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Take Another Quiz")
                                        }
                                    }
                                }
                            }

                            items(questions.indices.toList()) { i ->
                                val q = questions[i]
                                val userPick = selectedAnswers[i] ?: -1
                                val isRight = userPick == q.correctIndex
                                TutoGlassCard(
                                    borderColor = if (isRight) EmeraldAccent.copy(alpha = 0.4f)
                                    else RoseError.copy(alpha = 0.4f)
                                ) {
                                    Text(
                                        text = "Q${i + 1}: ${q.question}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "Your Answer: ${q.options.getOrElse(userPick) { "-" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isRight) EmeraldAccent else RoseError
                                    )
                                    if (!isRight) {
                                        Text(
                                            text = "Correct Answer: ${q.options[q.correctIndex]}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = EmeraldAccent
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = q.explanationHindi,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
