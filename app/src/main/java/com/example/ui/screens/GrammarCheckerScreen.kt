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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.GrammarAnalysis
import com.example.ui.components.TutoErrorBanner
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoGradientButton
import com.example.ui.state.UiState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseError

private val GRAMMAR_SAMPLES = listOf(
    "He don't knows where is the station.",
    "I am go to market yesterday with my friend.",
    "She have two childrens and live in Delhi."
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GrammarCheckerScreen(
    grammarState: UiState<GrammarAnalysis?>,
    onAnalyze: (String) -> Unit,
    onSpeakText: (String) -> Unit,
    onCopiedFeedback: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sentence by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("grammar_checker_screen")
    ) {
        TopAppBar(
            title = { Text("AI Grammar Checker") },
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
                            text = "Paste or type any English sentence",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Get instant corrections, grammar rules, and clear Hindi explanations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedTextField(
                            value = sentence,
                            onValueChange = { sentence = it },
                            placeholder = { Text("e.g. Yesterday I go to office late because rain.") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .testTag("grammar_input_field"),
                            shape = MaterialTheme.shapes.small
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            GRAMMAR_SAMPLES.forEach { sample ->
                                AssistChip(
                                    onClick = { sentence = sample },
                                    label = { Text(sample, maxLines = 1) }
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        TutoGradientButton(
                            text = if (grammarState is UiState.Loading) "Analyzing…" else "Check Grammar with AI",
                            onClick = { onAnalyze(sentence) },
                            enabled = sentence.isNotBlank() && grammarState !is UiState.Loading,
                            icon = Icons.Rounded.Spellcheck,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("check_grammar_button")
                        )
                    }
                }

                when (grammarState) {
                    is UiState.Loading -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = NeonCyan)
                            }
                        }
                    }
                    is UiState.Error -> {
                        item {
                            TutoErrorBanner(
                                message = grammarState.message,
                                onRetry = { onAnalyze(sentence) }
                            )
                        }
                    }
                    is UiState.Success -> {
                        val analysis = grammarState.data
                        if (analysis != null) {
                            item {
                                TutoGlassCard(
                                    borderColor = if (analysis.isCorrect) EmeraldAccent else NeonCyan
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            if (sentence.isNotBlank()) {
                                                Text(
                                                    text = "Original: $sentence",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Spacer(Modifier.height(6.dp))
                                            }
                                            Text(
                                                text = if (analysis.isCorrect) "Great Grammar!" else "Corrected Sentence",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (analysis.isCorrect) EmeraldAccent else NeonCyan
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = analysis.correctedSentence,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = (if (analysis.grammarScore >= 80) EmeraldAccent else AmberAccent)
                                                .copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = "${analysis.grammarScore}/100",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = if (analysis.grammarScore >= 80) EmeraldAccent else AmberAccent,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                            )
                                        }
                                    }

                                    Spacer(Modifier.height(10.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        IconButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(analysis.correctedSentence))
                                                onCopiedFeedback("Copied corrected sentence")
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.ContentCopy,
                                                contentDescription = "Copy corrected sentence",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onSpeakText(analysis.correctedSentence) }) {
                                            Icon(
                                                Icons.Rounded.VolumeUp,
                                                contentDescription = "Listen",
                                                tint = NeonCyan
                                            )
                                        }
                                    }

                                    if (analysis.summaryHindi.isNotBlank()) {
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = "हिन्दी सारांश (Hindi Summary)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricPurple
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = analysis.summaryHindi,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (analysis.mistakes.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "Mistakes & Explanations (${analysis.mistakes.size})",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                                items(analysis.mistakes) { mistake ->
                                    TutoGlassCard(borderColor = RoseError.copy(alpha = 0.4f)) {
                                        Text(
                                            text = mistake.ruleName,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NeonCyan
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = RoseError.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = mistake.original,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = RoseError,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                            Text("→", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = EmeraldAccent.copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = mistake.correction,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = EmeraldAccent,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Text(
                                            text = mistake.explanationHindi,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = mistake.explanationEnglish,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (analysis.naturalAlternatives.isNotEmpty()) {
                                item {
                                    TutoGlassCard {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.size(6.dp))
                                            Text(
                                                text = "Additional Natural Examples",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        analysis.naturalAlternatives.forEach { alt ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = "• $alt",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                IconButton(
                                                    onClick = { onSpeakText(alt) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Rounded.VolumeUp,
                                                        contentDescription = "Speak alternative",
                                                        tint = NeonCyan,
                                                        modifier = Modifier.size(16.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is UiState.Idle -> Unit
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}
