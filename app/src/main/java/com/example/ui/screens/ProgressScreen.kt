package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.LessonProgress
import com.example.data.model.TestResult
import com.example.data.model.UserProfile
import com.example.data.model.VocabWord
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoSectionHeader
import com.example.ui.components.TutoStatTile
import com.example.ui.components.WeeklyProgressChart
import com.example.ui.state.UiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProgressScreen(
    profileState: UiState<UserProfile?>,
    vocabState: UiState<List<VocabWord>>,
    testResultsState: UiState<List<TestResult>>,
    lessonProgressState: UiState<List<LessonProgress>>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val vocab = (vocabState as? UiState.Success)?.data.orEmpty()
    val tests = (testResultsState as? UiState.Success)?.data.orEmpty()
    val lessons = (lessonProgressState as? UiState.Success)?.data.orEmpty()
    val avgQuiz = if (tests.isNotEmpty()) tests.map { it.percentage }.average().toInt() else 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("progress_screen")
    ) {
        TopAppBar(
            title = { Text("Progress & Analytics") },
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TutoStatTile(
                            label = "Total XP",
                            value = "${profile?.totalXp ?: 0}",
                            icon = Icons.Rounded.AutoAwesome,
                            accentColor = ElectricPurple,
                            modifier = Modifier.weight(1f)
                        )
                        TutoStatTile(
                            label = "Daily Streak",
                            value = "${profile?.streakDays ?: 1}d",
                            icon = Icons.Rounded.LocalFireDepartment,
                            accentColor = AmberAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TutoStatTile(
                            label = "Words Mastered",
                            value = "${vocab.count { it.mastered }}/${vocab.size}",
                            icon = Icons.Rounded.Book,
                            accentColor = NeonCyan,
                            modifier = Modifier.weight(1f)
                        )
                        TutoStatTile(
                            label = "Avg Quiz Score",
                            value = if (tests.isEmpty()) "--" else "$avgQuiz%",
                            icon = Icons.Rounded.Quiz,
                            accentColor = EmeraldAccent,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item {
                    TutoGlassCard {
                        TutoSectionHeader(
                            title = "Weekly Study Minutes",
                            subtitle = "Total: ${profile?.totalMinutes ?: 0} mins • Goal: ${profile?.dailyGoalMinutes ?: 15} mins/day"
                        )
                        Spacer(Modifier.height(12.dp))
                        WeeklyProgressChart(
                            weeklyMinutes = profile?.weeklyMinutes ?: listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
                            dailyGoalMinutes = (profile?.dailyGoalMinutes ?: 15L).coerceAtLeast(5L)
                        )
                    }
                }

                val weakTopics = profile?.weakTopics.orEmpty()
                if (weakTopics.isNotEmpty()) {
                    item {
                        TutoGlassCard {
                            Text(
                                text = "AI Tutor Focus Areas",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tuto remembers these areas from your grammar checks & quizzes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                weakTopics.forEach { topic ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = AmberAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = topic,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = AmberAccent,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (lessons.isNotEmpty()) {
                    item {
                        Text(
                            text = "Completed Lessons (${lessons.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(lessons) { lesson ->
                        TutoGlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = EmeraldAccent
                                    )
                                    Column {
                                        Text(lesson.title, style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            text = lesson.level,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "${lesson.score}%",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = NeonCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (tests.isNotEmpty()) {
                    item {
                        Text(
                            text = "Quiz History (${tests.size})",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    items(tests) { test ->
                        TutoGlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(test.topic, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = "${test.level} • ${test.score}/${test.totalQuestions} correct",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "${test.percentage}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (test.percentage >= 70) EmeraldAccent else AmberAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
