package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.EnglishLevel
import com.example.data.model.LessonProgress
import com.example.data.model.TestResult
import com.example.data.model.UserProfile
import com.example.data.model.VocabWord
import com.example.ui.components.TutoErrorBanner
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoPrimaryGradient
import com.example.ui.components.TutoSectionHeader
import com.example.ui.components.TutoStatTile
import com.example.ui.components.WeeklyProgressChart
import com.example.ui.state.UiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan

@Composable
fun DashboardScreen(
    profileState: UiState<UserProfile?>,
    vocabState: UiState<List<VocabWord>>,
    testResultsState: UiState<List<TestResult>>,
    lessonProgressState: UiState<List<LessonProgress>>,
    photoUrl: String?,
    onOpenAiTutor: () -> Unit,
    onOpenVoiceTutor: () -> Unit,
    onOpenGrammarChecker: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onOpenDailyPractice: () -> Unit,
    onOpenTests: () -> Unit,
    onOpenUpBoard: () -> Unit,
    onOpenStudyStudio: () -> Unit,
    onOpenProgress: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val vocabList = (vocabState as? UiState.Success)?.data.orEmpty()
    val testList = (testResultsState as? UiState.Success)?.data.orEmpty()
    val lessonList = (lessonProgressState as? UiState.Success)?.data.orEmpty()

    val level = EnglishLevel.fromRaw(profile?.level)
    val avgQuizPct = if (testList.isNotEmpty()) {
        testList.map { it.percentage }.average().toInt()
    } else 0
    val weeklyList = profile?.weeklyMinutes ?: listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L)
    val todayMinutes = weeklyList.lastOrNull() ?: 0L
    val goalMinutes = (profile?.dailyGoalMinutes ?: 15L).coerceAtLeast(5L)

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (profileState is UiState.Error) {
                item {
                    TutoErrorBanner(message = profileState.message)
                }
            }

            // Header Greeting Card
            item {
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
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "User profile photo",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.img_tutor_avatar),
                                contentDescription = "Learner avatar",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Column {
                            Text(
                                text = "Namaste, ${profile?.displayName ?: "Learner"}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "${level.displayName} • ${profile?.totalXp ?: 0} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = AmberAccent.copy(alpha = 0.16f),
                        modifier = Modifier.testTag("streak_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = "Daily streak",
                                tint = AmberAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${profile?.streakDays ?: 1}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Hero AI Tutor Call-to-Action Banner
            item {
                TutoGlassCard(
                    onClick = onOpenAiTutor,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("hero_ai_tutor_card"),
                    borderColor = ElectricPurple.copy(alpha = 0.45f),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        ElectricPurple.copy(alpha = 0.25f),
                                        BrightBlue.copy(alpha = 0.16f),
                                        NeonCyan.copy(alpha = 0.12f)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Image(
                                painter = painterResource(R.drawable.img_tutor_avatar),
                                contentDescription = "Tuto AI Tutor",
                                modifier = Modifier
                                    .size(60.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Ask #TUTO 0.2 AI Tutor",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = "Practice English in Hindi or Hinglish with instant grammar fixes",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(TutoPrimaryGradient, CircleShape)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open AI Tutor",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4 KPI Stats Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TutoStatTile(
                            label = "Lessons Done",
                            value = "${profile?.completedLessons ?: lessonList.count { it.completed }}",
                            icon = Icons.Rounded.CheckCircle,
                            accentColor = EmeraldAccent,
                            modifier = Modifier.weight(1f)
                        )
                        TutoStatTile(
                            label = "Vocabulary",
                            value = "${vocabList.size}",
                            icon = Icons.Rounded.Book,
                            accentColor = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TutoStatTile(
                            label = "Quiz Avg",
                            value = if (testList.isEmpty()) "--" else "$avgQuizPct%",
                            icon = Icons.Rounded.Quiz,
                            accentColor = ElectricPurple,
                            modifier = Modifier.weight(1f)
                        )
                        TutoStatTile(
                            label = "Study Time",
                            value = "${profile?.totalMinutes ?: 0}m",
                            icon = Icons.Rounded.Insights,
                            accentColor = BrightBlue,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Weekly Progress Card
            item {
                TutoGlassCard(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TutoSectionHeader(
                        title = "Weekly Progress",
                        subtitle = "Daily goal: $goalMinutes min • ${profile?.totalMinutes ?: 0} min total",
                        actionText = "Full Analytics",
                        onActionClick = onOpenProgress
                    )
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { (todayMinutes.toFloat() / goalMinutes.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = NeonCyan,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    WeeklyProgressChart(
                        weeklyMinutes = weeklyList,
                        dailyGoalMinutes = goalMinutes
                    )
                }
            }

            // Recommended Next Step (personalized from learning memory)
            item {
                val topWeakTopic = profile?.weakTopics?.firstOrNull()
                val recTitle = if (!topWeakTopic.isNullOrBlank()) {
                    "Recommended: Fix \"$topWeakTopic\""
                } else {
                    "Recommended: ${level.displayName} Daily Practice"
                }
                val recSub = if (!topWeakTopic.isNullOrBlank()) {
                    "Based on your recent grammar & quiz checks — practice now with Tuto AI"
                } else {
                    "Complete today's Word, Sentence, Speaking & Translation drills"
                }
                TutoGlassCard(
                    onClick = if (!topWeakTopic.isNullOrBlank()) onOpenGrammarChecker else onOpenDailyPractice,
                    borderColor = NeonCyan.copy(alpha = 0.4f),
                    modifier = Modifier.testTag("recommended_next_card")
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "RECOMMENDED NEXT LESSON",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = recTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = recSub,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Start recommended lesson",
                            tint = NeonCyan
                        )
                    }
                }
            }

            // Quick Tools Grid
            item {
                TutoSectionHeader(
                    title = "Practice Studios",
                    subtitle = "Jump straight into any skill"
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "Voice Tutor",
                            hindiSub = "बोलकर अभ्यास करें",
                            icon = Icons.Rounded.GraphicEq,
                            accent = NeonCyan,
                            onClick = onOpenVoiceTutor,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_voice_tutor")
                        )
                        QuickActionCard(
                            title = "Grammar AI",
                            hindiSub = "गलतियाँ सुधारें",
                            icon = Icons.Rounded.Spellcheck,
                            accent = ElectricPurple,
                            onClick = onOpenGrammarChecker,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_grammar_checker")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "Vocabulary",
                            hindiSub = "नए शब्द सीखें",
                            icon = Icons.Rounded.Translate,
                            accent = BrightBlue,
                            onClick = onOpenVocabulary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_vocabulary")
                        )
                        QuickActionCard(
                            title = "Daily Practice",
                            hindiSub = "दैनिक अभ्यास हब",
                            icon = Icons.Rounded.School,
                            accent = EmeraldAccent,
                            onClick = onOpenDailyPractice,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_daily_practice")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "MCQ Tests",
                            hindiSub = "टेस्ट और स्कोर",
                            icon = Icons.Rounded.Quiz,
                            accent = AmberAccent,
                            onClick = onOpenTests,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_tests")
                        )
                        QuickActionCard(
                            title = "UP Board 10",
                            hindiSub = "कक्षा 10 परीक्षा मोड",
                            icon = Icons.Rounded.AutoAwesome,
                            accent = ElectricPurple,
                            onClick = onOpenUpBoard,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_up_board")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        QuickActionCard(
                            title = "Study Studio",
                            hindiSub = "कस्टम पाठ्यक्रम",
                            icon = Icons.Rounded.EditNote,
                            accent = NeonCyan,
                            onClick = onOpenStudyStudio,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_study_studio")
                        )
                        QuickActionCard(
                            title = "AI Chat",
                            hindiSub = "द्विभाषी ट्यूटर",
                            icon = Icons.Rounded.AutoAwesome,
                            accent = BrightBlue,
                            onClick = onOpenAiTutor,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("quick_ai_chat")
                        )
                    }
                }
            }

            // Recent Quiz Results
            if (testList.isNotEmpty()) {
                item {
                    TutoSectionHeader(
                        title = "Recent Quiz Performance",
                        actionText = "Take Quiz",
                        onActionClick = onOpenTests
                    )
                }
                items(minOf(3, testList.size)) { idx ->
                    val res = testList[idx]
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
                                    text = "${res.level} • ${res.score}/${res.totalQuestions} correct",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (res.percentage >= 70) EmeraldAccent.copy(alpha = 0.16f)
                                else AmberAccent.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${res.percentage}%",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (res.percentage >= 70) EmeraldAccent else AmberAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    hindiSub: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TutoGlassCard(
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.16f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = hindiSub,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
