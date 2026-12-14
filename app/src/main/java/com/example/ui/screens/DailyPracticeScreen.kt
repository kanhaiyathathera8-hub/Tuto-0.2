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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.data.model.DailyPracticePack
import com.example.data.model.EnglishLevel
import com.example.data.model.GeneratedVocabItem
import com.example.data.model.TranslationFeedback
import com.example.data.model.UserProfile
import com.example.ui.components.TutoErrorBanner
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoGradientButton
import com.example.ui.state.UiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyPracticeScreen(
    profile: UserProfile?,
    dailyPackState: UiState<DailyPracticePack?>,
    evalState: UiState<TranslationFeedback?>,
    onLoadPack: (EnglishLevel, List<String>, Boolean) -> Unit,
    onEvaluateTranslation: (String, String, EnglishLevel) -> Unit,
    onSaveWordOfDay: (GeneratedVocabItem, EnglishLevel) -> Unit,
    onSpeakText: (String) -> Unit,
    onOpenVoiceTutor: () -> Unit,
    onOpenDailyQuiz: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = EnglishLevel.fromRaw(profile?.level)
    val weakTopics = profile?.weakTopics.orEmpty()
    var translationInput by remember { mutableStateOf("") }
    var showGrammarAnswer by remember { mutableStateOf(false) }
    var savedWordOfDay by remember { mutableStateOf(false) }

    LaunchedEffect(level) {
        onLoadPack(level, weakTopics, false)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("daily_practice_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("Daily Practice Hub")
                    Text(
                        text = "${profile?.streakDays ?: 1} day streak • ${level.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberAccent
                    )
                }
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            },
            actions = {
                IconButton(
                    onClick = {
                        showGrammarAnswer = false
                        savedWordOfDay = false
                        translationInput = ""
                        onLoadPack(level, weakTopics, true)
                    },
                    modifier = Modifier.testTag("refresh_daily_button")
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh daily pack", tint = NeonCyan)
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
                // Streak Banner
                item {
                    TutoGlassCard(borderColor = AmberAccent.copy(alpha = 0.45f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = AmberAccent.copy(alpha = 0.16f),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Streak",
                                            tint = AmberAccent
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = "${profile?.streakDays ?: 1}-Day Learning Streak",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Complete today's 5 challenges to boost your XP",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Text(
                                text = "${profile?.totalXp ?: 0} XP",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                when (dailyPackState) {
                    is UiState.Idle, is UiState.Loading -> {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = NeonCyan)
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = "Preparing today's personalized English challenges…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            TutoErrorBanner(
                                message = dailyPackState.message,
                                onRetry = { onLoadPack(level, weakTopics, true) }
                            )
                        }
                    }
                    is UiState.Success -> {
                        val pack = dailyPackState.data
                        if (pack != null) {
                            // 1. Word of the Day
                            item {
                                TutoGlassCard(borderColor = NeonCyan.copy(alpha = 0.45f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "WORD OF THE DAY • ${pack.dateLabel}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = pack.wordOfDay,
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (pack.wordPronunciation.isNotBlank()) {
                                                Text(
                                                    text = pack.wordPronunciation,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                        Row {
                                            IconButton(onClick = {
                                                onSpeakText("${pack.wordOfDay}. ${pack.wordExample}")
                                            }) {
                                                Icon(
                                                    Icons.Rounded.VolumeUp,
                                                    contentDescription = "Listen to Word of the Day",
                                                    tint = NeonCyan
                                                )
                                            }
                                            IconButton(
                                                enabled = !savedWordOfDay,
                                                onClick = {
                                                    savedWordOfDay = true
                                                    onSaveWordOfDay(
                                                        GeneratedVocabItem(
                                                            word = pack.wordOfDay,
                                                            phonetic = pack.wordPronunciation,
                                                            partOfSpeech = "Daily Word",
                                                            englishMeaning = pack.wordExample.ifBlank { pack.wordOfDay },
                                                            hindiMeaning = pack.wordHindiMeaning,
                                                            exampleSentence = pack.wordExample
                                                        ),
                                                        level
                                                    )
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.BookmarkAdd,
                                                    contentDescription = "Save Word of the Day",
                                                    tint = if (savedWordOfDay) EmeraldAccent else ElectricPurple
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = pack.wordHindiMeaning,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ElectricPurple
                                    )
                                    if (pack.wordExample.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "\"${pack.wordExample}\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // 2. Sentence of the Day
                            item {
                                TutoGlassCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "SENTENCE OF THE DAY",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BrightBlue
                                        )
                                        IconButton(
                                            onClick = { onSpeakText(pack.sentenceOfDayEnglish) },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.VolumeUp,
                                                contentDescription = "Listen to sentence",
                                                tint = BrightBlue,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = pack.sentenceOfDayEnglish,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = pack.sentenceOfDayHindi,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            // 3. Daily Grammar Challenge
                            item {
                                TutoGlassCard(borderColor = ElectricPurple.copy(alpha = 0.45f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Spellcheck, contentDescription = null, tint = ElectricPurple)
                                        Text(
                                            text = "Daily Grammar Challenge",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "Spot & fix the mistake:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "\"${pack.grammarChallengePrompt}\"",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    if (!showGrammarAnswer) {
                                        TextButton(onClick = { showGrammarAnswer = true }) {
                                            Text("Reveal Correction & Hindi Rule", color = NeonCyan)
                                        }
                                    } else {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = EmeraldAccent.copy(alpha = 0.14f)
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "Correct: ${pack.grammarChallengeFix}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = EmeraldAccent
                                                )
                                                Spacer(Modifier.height(4.dp))
                                                Text(
                                                    text = pack.grammarChallengeHindiTip,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // 4. Daily Speaking Question
                            item {
                                TutoGlassCard {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = NeonCyan)
                                        Text(
                                            text = "Daily Speaking Prompt",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = pack.speakingQuestion,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        OutlinedButton(onClick = { onSpeakText(pack.speakingQuestion) }) {
                                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Hear Prompt")
                                        }
                                        OutlinedButton(onClick = onOpenVoiceTutor) {
                                            Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Answer by Voice")
                                        }
                                    }
                                }
                            }

                            // 5. Daily Translation Exercise
                            item {
                                TutoGlassCard(borderColor = BrightBlue.copy(alpha = 0.45f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.Translate, contentDescription = null, tint = BrightBlue)
                                        Text(
                                            text = "Daily Translation Exercise",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Translate into natural English:",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = pack.translationHindiPrompt,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NeonCyan
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    OutlinedTextField(
                                        value = translationInput,
                                        onValueChange = { translationInput = it },
                                        placeholder = { Text("Type your English translation…") },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("daily_translation_input")
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    TutoGradientButton(
                                        text = if (evalState is UiState.Loading) "Checking…" else "Check Translation (+20 XP)",
                                        onClick = {
                                            onEvaluateTranslation(
                                                "Translate Hindi to English: ${pack.translationHindiPrompt}",
                                                translationInput,
                                                level
                                            )
                                        },
                                        enabled = translationInput.isNotBlank() && evalState !is UiState.Loading,
                                        icon = Icons.Rounded.AutoAwesome,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("check_daily_translation_button")
                                    )

                                    when (evalState) {
                                        is UiState.Error -> {
                                            Spacer(Modifier.height(10.dp))
                                            TutoErrorBanner(message = evalState.message)
                                        }
                                        is UiState.Success -> {
                                            val fb = evalState.data
                                            if (fb != null) {
                                                Spacer(Modifier.height(10.dp))
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = EmeraldAccent.copy(alpha = 0.14f)
                                                ) {
                                                    Column(modifier = Modifier.padding(12.dp)) {
                                                        Text(
                                                            text = "Marks: ${fb.accuracyScore}/100",
                                                            style = MaterialTheme.typography.titleSmall,
                                                            color = EmeraldAccent
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = "Ideal: ${fb.idealTranslation}",
                                                            style = MaterialTheme.typography.bodyMedium,
                                                            color = MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Spacer(Modifier.height(4.dp))
                                                        Text(
                                                            text = fb.feedbackHindi,
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                        else -> Unit
                                    }
                                }
                            }

                            // 6. Daily Quiz CTA
                            item {
                                TutoGlassCard(onClick = onOpenDailyQuiz) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = AmberAccent)
                                            Column {
                                                Text("Take Today's 5-Question Quiz", style = MaterialTheme.typography.titleSmall)
                                                Text(
                                                    "Timed MCQ test with instant Hindi review",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text("Start", color = AmberAccent, style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }

                item { Spacer(Modifier.height(14.dp)) }
            }
        }
    }
}
