package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EnglishLevel
import com.example.data.model.GeneratedLesson
import com.example.data.model.LearningModuleType
import com.example.data.model.LessonProgress
import com.example.data.model.TranslationFeedback
import com.example.ui.components.TutoErrorBanner
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoGradientButton
import com.example.ui.components.TutoSectionHeader
import com.example.ui.state.UiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan

@Composable
fun LearnHubScreen(
    lessonProgressState: UiState<List<LessonProgress>>,
    onOpenModule: (LearningModuleType) -> Unit,
    onOpenGrammarChecker: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenTests: () -> Unit,
    onOpenDailyPractice: () -> Unit,
    onOpenStudyStudio: () -> Unit,
    modifier: Modifier = Modifier
) {
    val progressList = (lessonProgressState as? UiState.Success)?.data.orEmpty()

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("learn_hub_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Learning Center",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Structured courses, daily drills, grammar AI & tests",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Skill Tools Row
            item {
                TutoSectionHeader(title = "Skill Labs")
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TutoGlassCard(
                        onClick = onOpenGrammarChecker,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_grammar_card"),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Spellcheck,
                            contentDescription = "Grammar Checker",
                            tint = ElectricPurple
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Grammar AI", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Error fixer",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TutoGlassCard(
                        onClick = onOpenVocabulary,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_vocab_card"),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Book,
                            contentDescription = "Vocabulary",
                            tint = NeonCyan
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("Vocabulary", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Hindi flashcards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TutoGlassCard(
                        onClick = onOpenTests,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_tests_card"),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Quiz,
                            contentDescription = "MCQ Tests",
                            tint = AmberAccent
                        )
                        Spacer(Modifier.height(8.dp))
                        Text("MCQ Tests", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Score & review",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TutoGlassCard(
                        onClick = onOpenDailyPractice,
                        borderColor = AmberAccent.copy(alpha = 0.45f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_daily_card"),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Daily Practice Hub",
                            tint = AmberAccent
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Daily Hub", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Word & challenge",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TutoGlassCard(
                        onClick = onOpenStudyStudio,
                        borderColor = ElectricPurple.copy(alpha = 0.45f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("learn_studio_card"),
                        contentPadding = PaddingValues(14.dp)
                    ) {
                        Icon(
                            Icons.Rounded.EditNote,
                            contentDescription = "Course Studio",
                            tint = ElectricPurple
                        )
                        Spacer(Modifier.height(6.dp))
                        Text("Study Studio", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Custom topics & stats",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                TutoSectionHeader(
                    title = "Interactive AI Courses",
                    subtitle = "Beginner to Advanced + UP Board Class 10 Mode"
                )
            }

            items(LearningModuleType.entries) { module ->
                val completedCount = progressList.count { it.moduleId == module.id && it.completed }
                TutoGlassCard(
                    onClick = { onOpenModule(module) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("module_${module.id}")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = when (module.targetLevel) {
                                    EnglishLevel.BEGINNER -> EmeraldAccent.copy(alpha = 0.16f)
                                    EnglishLevel.INTERMEDIATE -> BrightBlue.copy(alpha = 0.16f)
                                    EnglishLevel.ADVANCED -> ElectricPurple.copy(alpha = 0.18f)
                                },
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.School,
                                        contentDescription = module.title,
                                        tint = when (module.targetLevel) {
                                            EnglishLevel.BEGINNER -> EmeraldAccent
                                            EnglishLevel.INTERMEDIATE -> BrightBlue
                                            EnglishLevel.ADVANCED -> ElectricPurple
                                        }
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = module.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (completedCount > 0) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "Completed",
                                            tint = EmeraldAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = module.hindiTag,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NeonCyan
                                )
                                Text(
                                    text = module.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open module",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonDetailScreen(
    module: LearningModuleType,
    lessonState: UiState<GeneratedLesson?>,
    practiceFeedbackState: UiState<TranslationFeedback?>,
    onGenerateLesson: (LearningModuleType, EnglishLevel, String) -> Unit,
    onEvaluatePractice: (String, String, EnglishLevel) -> Unit,
    onCompleteLesson: (String, String, EnglishLevel, Int) -> Unit,
    onSpeakText: (String) -> Unit,
    onBack: () -> Unit,
    initialTopic: String? = null,
    modifier: Modifier = Modifier
) {
    val topicPresets = remember(module) {
        when (module) {
            LearningModuleType.BEGINNER -> listOf(
                "Basic Vocabulary",
                "Simple Sentences",
                "Helping Verbs (is/am/are)",
                "Basic Grammar",
                "Daily Conversations"
            )
            LearningModuleType.INTERMEDIATE -> listOf(
                "All Major Tenses",
                "Active & Passive Voice",
                "Direct & Indirect Speech",
                "Paragraph Writing",
                "Sentence Improvement"
            )
            LearningModuleType.ADVANCED -> listOf(
                "Advanced Grammar",
                "Executive Fluency",
                "Professional Communication",
                "Interview English",
                "Public Speaking"
            )
            LearningModuleType.UP_BOARD_10 -> listOf(
                "UP Board Grammar & Transformation",
                "Hindi-English Translation",
                "Essay & Article Writing",
                "Formal & Informal Letters",
                "Paragraph Writing",
                "Unseen Passage Comprehension",
                "Important Q&A + Model Answers",
                "Previous-Year Paper Practice"
            )
            LearningModuleType.GRAMMAR_MASTERY -> listOf(
                "Tenses Mastery",
                "Prepositions (In/On/At)",
                "Articles (A/An/The)",
                "Active & Passive Voice",
                "Sentence Improvement"
            )
            LearningModuleType.TRANSLATION -> listOf(
                "Daily Hindi Sentences",
                "Tense-Based Translation",
                "UP Board Translation Passage",
                "Expressing Opinions"
            )
            LearningModuleType.DAILY_PRACTICE -> listOf(
                "Job Interview",
                "Ordering at a Café",
                "Phone Call Etiquette",
                "Travel & Directions"
            )
        }
    }

    var selectedTopic by remember(module.id, initialTopic) {
        mutableStateOf(initialTopic?.takeIf { it.isNotBlank() } ?: topicPresets.first())
    }
    var selectedLevel by remember(module) { mutableStateOf(module.targetLevel) }
    var customTopicInput by remember(module) { mutableStateOf("") }
    var practiceAnswer by remember { mutableStateOf("") }
    var lessonMarkedComplete by remember { mutableStateOf(false) }

    LaunchedEffect(module.id, initialTopic) {
        onGenerateLesson(module, selectedLevel, selectedTopic)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("lesson_detail_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text(module.title)
                    Text(
                        text = module.hindiTag,
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonCyan
                    )
                }
            },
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
                item {
                    TutoGlassCard {
                        Text(
                            text = "Choose Topic & Difficulty",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topicPresets.forEach { topic ->
                                FilterChip(
                                    selected = selectedTopic == topic,
                                    onClick = {
                                        selectedTopic = topic
                                        lessonMarkedComplete = false
                                        onGenerateLesson(module, selectedLevel, topic)
                                    },
                                    label = { Text(topic, maxLines = 1) }
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EnglishLevel.entries.forEach { lvl ->
                                FilterChip(
                                    selected = selectedLevel == lvl,
                                    onClick = {
                                        selectedLevel = lvl
                                        lessonMarkedComplete = false
                                        onGenerateLesson(module, lvl, selectedTopic)
                                    },
                                    label = { Text(lvl.displayName) }
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customTopicInput,
                                onValueChange = { customTopicInput = it },
                                placeholder = { Text("Custom / editable topic (e.g. Letter to Principal)…") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedButton(
                                onClick = {
                                    val custom = customTopicInput.trim()
                                    if (custom.isNotBlank()) {
                                        selectedTopic = custom
                                        lessonMarkedComplete = false
                                        onGenerateLesson(module, selectedLevel, custom)
                                    }
                                },
                                enabled = customTopicInput.isNotBlank()
                            ) {
                                Text("Load")
                            }
                        }
                    }
                }

                when (lessonState) {
                    is UiState.Loading, is UiState.Idle -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(28.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = NeonCyan)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Preparing your bilingual AI lesson…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            TutoErrorBanner(
                                message = lessonState.message,
                                onRetry = { onGenerateLesson(module, selectedLevel, selectedTopic) }
                            )
                        }
                    }
                    is UiState.Success -> {
                        val lesson = lessonState.data
                        if (lesson != null) {
                            item {
                                TutoGlassCard(borderColor = ElectricPurple.copy(alpha = 0.45f)) {
                                    Text(
                                        text = lesson.title,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "हिन्दी समझ (Concept Overview)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NeonCyan
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = lesson.summaryHindi,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            item {
                                TutoGlassCard {
                                    Text(
                                        text = "Key Rules & Phrases",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    lesson.keyPoints.forEach { point ->
                                        Row(
                                            modifier = Modifier.padding(vertical = 4.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text("• ", color = NeonCyan, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = point,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                TutoGlassCard {
                                    Text(
                                        text = "Real-Life Practice Dialogue",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    lesson.dialogue.forEach { line ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 6.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = line.speaker,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = BrightBlue
                                                )
                                                Text(
                                                    text = line.english,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                Text(
                                                    text = line.hindi,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { onSpeakText(line.english) }) {
                                                Icon(
                                                    Icons.Rounded.VolumeUp,
                                                    contentDescription = "Listen to line",
                                                    tint = NeonCyan
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Interactive Practice & Evaluation
                            item {
                                TutoGlassCard(borderColor = NeonCyan.copy(alpha = 0.45f)) {
                                    Text(
                                        text = "Your Turn to Practice",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NeonCyan
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = lesson.practicePrompt,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = practiceAnswer,
                                        onValueChange = { practiceAnswer = it },
                                        placeholder = { Text("Write your English answer here…") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("lesson_practice_input")
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    TutoGradientButton(
                                        text = if (practiceFeedbackState is UiState.Loading) "Evaluating…"
                                        else "Check My Answer",
                                        onClick = {
                                            onEvaluatePractice(lesson.practicePrompt, practiceAnswer, selectedLevel)
                                        },
                                        enabled = practiceAnswer.isNotBlank() && practiceFeedbackState !is UiState.Loading,
                                        icon = Icons.Rounded.AutoAwesome,
                                        modifier = Modifier.fillMaxWidth()
                                    )

                                    when (practiceFeedbackState) {
                                        is UiState.Error -> {
                                            Spacer(Modifier.height(10.dp))
                                            TutoErrorBanner(message = practiceFeedbackState.message)
                                        }
                                        is UiState.Success -> {
                                            val fb = practiceFeedbackState.data
                                            if (fb != null) {
                                                Spacer(Modifier.height(12.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = EmeraldAccent.copy(alpha = 0.14f)
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text(
                                                            text = "Accuracy: ${fb.accuracyScore}%",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = EmeraldAccent
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = "Ideal Answer: ${fb.idealTranslation}",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = fb.feedbackHindi,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                        if (fb.alternativeWay.isNotBlank()) {
                                                            Spacer(Modifier.height(4.dp))
                                                            Text(
                                                                text = "Also natural: ${fb.alternativeWay}",
                                                                style = MaterialTheme.typography.bodySmall,
                                                                color = NeonCyan
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                            }

                            // Complete Lesson CTA
                            item {
                                val score = (practiceFeedbackState as? UiState.Success)?.data?.accuracyScore ?: 100
                                OutlinedButton(
                                    onClick = {
                                        lessonMarkedComplete = true
                                        onCompleteLesson(module.id, lesson.title, selectedLevel, score)
                                    },
                                    enabled = !lessonMarkedComplete,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("complete_lesson_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = if (lessonMarkedComplete) EmeraldAccent else NeonCyan
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (lessonMarkedComplete) "Lesson Completed (+35 XP)"
                                        else "Mark Lesson Complete (+35 XP)"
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
