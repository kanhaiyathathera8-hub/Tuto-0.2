package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.UserProfile
import com.example.ui.components.TutoEmptyState
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoGradientButton
import com.example.ui.components.TutoStatTile
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyStudioScreen(
    profile: UserProfile?,
    customTopics: List<String>,
    chatSessionCount: Int,
    vocabCount: Int,
    testCount: Int,
    completedLessonsCount: Int,
    onAddCustomTopic: (String) -> Unit,
    onRemoveCustomTopic: (String) -> Unit,
    onLaunchTopicLesson: (String) -> Unit,
    onLaunchTopicQuiz: (String) -> Unit,
    onOpenUpBoard: () -> Unit,
    onOpenVocabulary: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var topicInput by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("study_studio_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("Course & Study Studio")
                    Text(
                        text = "Personal curriculum, custom topics & AI usage",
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
                    Text(
                        text = "Your Learning & AI Usage",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TutoStatTile(
                                label = "AI Chats",
                                value = "$chatSessionCount",
                                icon = Icons.Rounded.AutoAwesome,
                                accentColor = ElectricPurple,
                                modifier = Modifier.weight(1f)
                            )
                            TutoStatTile(
                                label = "Lessons Done",
                                value = "${profile?.completedLessons ?: completedLessonsCount}",
                                icon = Icons.Rounded.School,
                                accentColor = EmeraldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TutoStatTile(
                                label = "Saved Words",
                                value = "$vocabCount",
                                icon = Icons.Rounded.Book,
                                accentColor = NeonCyan,
                                modifier = Modifier.weight(1f)
                            )
                            TutoStatTile(
                                label = "Tests & Time",
                                value = "$testCount • ${profile?.totalMinutes ?: 0}m",
                                icon = Icons.Rounded.Insights,
                                accentColor = BrightBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Custom Topic Editor
                item {
                    TutoGlassCard(borderColor = ElectricPurple.copy(alpha = 0.45f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = ElectricPurple)
                            Text(
                                text = "Custom Study & UP Board Topics",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Add custom grammar, essay, letter, or exam topics and launch an AI lesson or 5-question quiz anytime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            placeholder = { Text("e.g., UP Board Formal Letter to Principal") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_study_topic_input")
                        )
                        Spacer(Modifier.height(10.dp))
                        TutoGradientButton(
                            text = "Add Custom Topic",
                            onClick = {
                                val trimmed = topicInput.trim()
                                if (trimmed.isNotBlank()) {
                                    onAddCustomTopic(trimmed)
                                    topicInput = ""
                                }
                            },
                            enabled = topicInput.isNotBlank(),
                            icon = Icons.Rounded.Add,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("add_custom_study_topic_button")
                        )
                    }
                }

                if (customTopics.isEmpty()) {
                    item {
                        TutoEmptyState(
                            icon = Icons.Rounded.MenuBook,
                            title = "No Custom Topics Yet",
                            description = "Add any syllabus topic above to build your personal expandable study list."
                        )
                    }
                } else {
                    items(customTopics, key = { it }) { topic ->
                        TutoGlassCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = topic,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { onRemoveCustomTopic(topic) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Remove topic",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onLaunchTopicLesson(topic) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.School, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("AI Lesson")
                                }
                                OutlinedButton(
                                    onClick = { onLaunchTopicQuiz(topic) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("5-Q Quiz")
                                }
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "Quick Content Launchers",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        TutoGlassCard(
                            onClick = onOpenUpBoard,
                            modifier = Modifier.weight(1f),
                            borderColor = AmberAccent.copy(alpha = 0.4f),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Icon(Icons.Rounded.School, contentDescription = "UP Board Class 10", tint = AmberAccent)
                            Spacer(Modifier.height(6.dp))
                            Text("UP Board 10", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Essays, letters & PYQs",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TutoGlassCard(
                            onClick = onOpenVocabulary,
                            modifier = Modifier.weight(1f),
                            borderColor = NeonCyan.copy(alpha = 0.4f),
                            contentPadding = PaddingValues(14.dp)
                        ) {
                            Icon(Icons.Rounded.Book, contentDescription = "Vocabulary Builder", tint = NeonCyan)
                            Spacer(Modifier.height(6.dp))
                            Text("Add Vocab", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Custom words & deck",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }
}
