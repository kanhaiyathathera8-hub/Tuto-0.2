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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.model.GeneratedVocabItem
import com.example.data.model.VocabWord
import com.example.ui.components.TutoEmptyState
import com.example.ui.components.TutoErrorBanner
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoGradientButton
import com.example.ui.state.UiState
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan

private enum class VocabFilter(val label: String) {
    ALL("All"),
    LEARNING("Learning"),
    MASTERED("Mastered")
}

private val VOCAB_TOPICS = listOf(
    "Daily Conversation",
    "Office & Interview",
    "Travel & Shopping",
    "Emotions & Personality",
    "Idioms & Phrases"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VocabularyScreen(
    savedVocabState: UiState<List<VocabWord>>,
    generatedVocabState: UiState<List<GeneratedVocabItem>>,
    defaultLevel: EnglishLevel,
    onGenerateVocab: (String, EnglishLevel) -> Unit,
    onSaveGeneratedWord: (GeneratedVocabItem, EnglishLevel) -> Unit,
    onAddCustomWord: (String, String, String, String, EnglishLevel) -> Unit,
    onToggleMastered: (String, Boolean) -> Unit,
    onDeleteWord: (String) -> Unit,
    onSpeakWord: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedTopic by remember { mutableStateOf(VOCAB_TOPICS.first()) }
    var selectedLevel by remember(defaultLevel) { mutableStateOf(defaultLevel) }
    var selectedFilter by remember { mutableStateOf(VocabFilter.ALL) }
    var showAddDialog by remember { mutableStateOf(false) }

    val savedWords = (savedVocabState as? UiState.Success)?.data.orEmpty()
    val masteredCount = savedWords.count { it.mastered }
    val filteredWords = remember(savedWords, selectedFilter) {
        when (selectedFilter) {
            VocabFilter.ALL -> savedWords
            VocabFilter.LEARNING -> savedWords.filter { !it.mastered }
            VocabFilter.MASTERED -> savedWords.filter { it.mastered }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("vocabulary_screen")
    ) {
        TopAppBar(
            title = {
                Column {
                    Text("Vocabulary Builder")
                    Text(
                        text = "$masteredCount/${savedWords.size} mastered",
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
            actions = {
                IconButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("add_vocab_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add custom word")
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Saved Deck (${savedWords.size})") }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("AI Word Generator") }
            )
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (selectedTab == 0) {
                    item {
                        TutoGlassCard(
                            onClick = {
                                selectedTopic = "Daily 5-Word Challenge"
                                selectedTab = 1
                                onGenerateVocab("Daily 5-Word Challenge", selectedLevel)
                            },
                            borderColor = NeonCyan.copy(alpha = 0.4f),
                            modifier = Modifier.testTag("daily_five_word_challenge_card")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Daily 5-Word Challenge",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Generate 5 high-impact English words with Hindi meanings",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    Icons.Rounded.AutoAwesome,
                                    contentDescription = "Start Daily 5-Word Challenge",
                                    tint = NeonCyan
                                )
                            }
                        }
                    }

                    if (savedVocabState is UiState.Error) {
                        item { TutoErrorBanner(message = savedVocabState.message) }
                    } else if (savedWords.isEmpty()) {
                        item {
                            TutoEmptyState(
                                icon = Icons.Rounded.MenuBook,
                                title = "Your Vocabulary Deck is Empty",
                                description = "Tap Daily 5-Word Challenge, switch to AI Word Generator, or tap + to add flashcards."
                            )
                        }
                    } else {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VocabFilter.entries.forEach { filter ->
                                    val count = when (filter) {
                                        VocabFilter.ALL -> savedWords.size
                                        VocabFilter.LEARNING -> savedWords.count { !it.mastered }
                                        VocabFilter.MASTERED -> masteredCount
                                    }
                                    FilterChip(
                                        selected = selectedFilter == filter,
                                        onClick = { selectedFilter = filter },
                                        label = { Text("${filter.label} ($count)") },
                                        modifier = Modifier.testTag("vocab_filter_${filter.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        if (filteredWords.isEmpty()) {
                            item {
                                TutoEmptyState(
                                    icon = Icons.Rounded.MenuBook,
                                    title = "No ${selectedFilter.label} Words",
                                    description = "Try switching filters or mark words as mastered as you practice."
                                )
                            }
                        } else {
                            items(filteredWords, key = { it.id }) { word ->
                                TutoGlassCard(
                                    borderColor = if (word.mastered) EmeraldAccent.copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.outlineVariant
                                ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = word.word,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            if (word.partOfSpeech.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = word.partOfSpeech,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (word.phonetic.isNotBlank()) {
                                            Text(
                                                text = word.phonetic,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan
                                            )
                                        }
                                    }

                                    Row {
                                        IconButton(onClick = { onSpeakWord("${word.word}. ${word.exampleSentence}") }) {
                                            Icon(
                                                Icons.Rounded.VolumeUp,
                                                contentDescription = "Pronounce word",
                                                tint = NeonCyan
                                            )
                                        }
                                        IconButton(onClick = { onToggleMastered(word.id, !word.mastered) }) {
                                            Icon(
                                                imageVector = if (word.mastered) Icons.Rounded.CheckCircle
                                                else Icons.Rounded.RadioButtonUnchecked,
                                                contentDescription = "Toggle mastered",
                                                tint = if (word.mastered) EmeraldAccent
                                                else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteWord(word.id) }) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Delete word",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = word.hindiMeaning,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ElectricPurple,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = word.englishMeaning,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (word.exampleSentence.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "\"${word.exampleSentence}\"",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        }
                    }
                } else {
                    // AI Word Generator Tab
                    item {
                        TutoGlassCard {
                            Text(
                                text = "Generate Bilingual Words with AI",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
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
                            Spacer(Modifier.height(6.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                VOCAB_TOPICS.chunked(2).forEach { rowTopics ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        rowTopics.forEach { topic ->
                                            FilterChip(
                                                selected = selectedTopic == topic,
                                                onClick = { selectedTopic = topic },
                                                label = { Text(topic) }
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            TutoGradientButton(
                                text = if (generatedVocabState is UiState.Loading) "Generating Words…"
                                else "Generate 5 Words",
                                onClick = { onGenerateVocab(selectedTopic, selectedLevel) },
                                enabled = generatedVocabState !is UiState.Loading,
                                icon = Icons.Rounded.AutoAwesome,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("generate_vocab_button")
                            )
                        }
                    }

                    when (generatedVocabState) {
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
                                    message = generatedVocabState.message,
                                    onRetry = { onGenerateVocab(selectedTopic, selectedLevel) }
                                )
                            }
                        }
                        is UiState.Success -> {
                            items(generatedVocabState.data) { item ->
                                val alreadySaved = savedWords.any {
                                    it.word.equals(item.word, ignoreCase = true)
                                }
                                TutoGlassCard {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.word,
                                                style = MaterialTheme.typography.titleLarge,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "${item.partOfSpeech} • ${item.phonetic}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NeonCyan
                                            )
                                        }
                                        Row {
                                            IconButton(onClick = { onSpeakWord("${item.word}. ${item.exampleSentence}") }) {
                                                Icon(
                                                    Icons.Rounded.VolumeUp,
                                                    contentDescription = "Speak word",
                                                    tint = NeonCyan
                                                )
                                            }
                                            IconButton(
                                                onClick = { onSaveGeneratedWord(item, selectedLevel) },
                                                enabled = !alreadySaved
                                            ) {
                                                Icon(
                                                    imageVector = if (alreadySaved) Icons.Rounded.CheckCircle
                                                    else Icons.Rounded.BookmarkAdd,
                                                    contentDescription = "Save word to deck",
                                                    tint = if (alreadySaved) EmeraldAccent else ElectricPurple
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = item.hindiMeaning,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = ElectricPurple
                                    )
                                    Text(
                                        text = item.englishMeaning,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (item.exampleSentence.isNotBlank()) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "\"${item.exampleSentence}\"",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        is UiState.Idle -> Unit
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }

    if (showAddDialog) {
        var word by remember { mutableStateOf("") }
        var hindi by remember { mutableStateOf("") }
        var english by remember { mutableStateOf("") }
        var example by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Vocabulary Word") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = word,
                        onValueChange = { word = it },
                        label = { Text("English Word") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = hindi,
                        onValueChange = { hindi = it },
                        label = { Text("Hindi Meaning (हिन्दी अर्थ)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = english,
                        onValueChange = { english = it },
                        label = { Text("English Meaning") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = example,
                        onValueChange = { example = it },
                        label = { Text("Example Sentence (optional)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (word.isNotBlank() && hindi.isNotBlank() && english.isNotBlank()) {
                            onAddCustomWord(word, english, hindi, example, selectedLevel)
                            showAddDialog = false
                        }
                    },
                    enabled = word.isNotBlank() && hindi.isNotBlank() && english.isNotBlank()
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
