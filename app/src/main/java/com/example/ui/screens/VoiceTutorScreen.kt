package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.EnglishLevel
import com.example.data.model.VoiceTutorReply
import com.example.ui.components.TutoErrorBanner
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoPrimaryGradient
import com.example.ui.state.UiState
import com.example.ui.theme.BrightBlue
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseError
import com.example.ui.viewmodel.VoiceTurn
import com.example.voice.VoiceAudioController

@Composable
fun VoiceTutorScreen(
    voiceController: VoiceAudioController,
    voiceTurns: List<VoiceTurn>,
    voiceState: UiState<VoiceTutorReply?>,
    studentLevel: EnglishLevel,
    autoSpeak: Boolean,
    speakHindi: Boolean,
    onSubmitTranscript: (String, (VoiceTutorReply) -> Unit) -> Unit,
    onClearConversation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isListening by voiceController.isListening.collectAsStateWithLifecycle()
    val isSpeaking by voiceController.isSpeaking.collectAsStateWithLifecycle()
    val partialTranscript by voiceController.partialTranscript.collectAsStateWithLifecycle()
    val audioLevel by voiceController.audioLevel.collectAsStateWithLifecycle()
    val speechError by voiceController.speechError.collectAsStateWithLifecycle()

    var selectedLangTag by remember { mutableStateOf("en-IN") }
    var typedFallback by remember { mutableStateOf("") }
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        if (granted) {
            voiceController.startListening(selectedLangTag) { spoken ->
                onSubmitTranscript(spoken) { reply ->
                    if (autoSpeak) {
                        voiceController.speakEnglish("${reply.englishReply} ${reply.followUpQuestion}")
                        if (speakHindi && reply.hindiExplanation.isNotBlank()) {
                            voiceController.speakHindi(reply.hindiExplanation, queueAdd = true)
                        }
                    }
                }
            }
        }
    }

    val orbScale by animateFloatAsState(
        targetValue = when {
            isListening -> 1.08f + (audioLevel * 0.25f)
            isSpeaking -> 1.12f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "voice_orb_scale"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .testTag("voice_tutor_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Voice Studio Header Banner with Animated Orb
            item {
                TutoGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp),
                    borderColor = NeonCyan.copy(alpha = 0.35f)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(230.dp)
                    ) {
                        Image(
                            painter = painterResource(R.drawable.img_voice_wave_bg),
                            contentDescription = "Voice background",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color.Black.copy(alpha = 0.25f),
                                            MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "AI Voice Coach",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Row {
                                    if (isSpeaking) {
                                        IconButton(onClick = { voiceController.stopSpeaking() }) {
                                            Icon(
                                                imageVector = Icons.Rounded.VolumeOff,
                                                contentDescription = "Stop speaking",
                                                tint = RoseError
                                            )
                                        }
                                    }
                                    if (voiceTurns.isNotEmpty()) {
                                        IconButton(onClick = onClearConversation) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteSweep,
                                                contentDescription = "Clear voice conversation",
                                                tint = Color.White.copy(alpha = 0.85f)
                                            )
                                        }
                                    }
                                }
                            }

                            // Pulsing Mic Button Orb
                            Box(contentAlignment = Alignment.Center) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .scale(orbScale)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(
                                                    if (isListening) RoseError.copy(alpha = 0.45f)
                                                    else NeonCyan.copy(alpha = 0.38f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                                Surface(
                                    onClick = {
                                        if (isListening) {
                                            voiceController.stopListening()
                                        } else if (!hasMicPermission) {
                                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        } else {
                                            voiceController.startListening(selectedLangTag) { spoken ->
                                                onSubmitTranscript(spoken) { reply ->
                                                    if (autoSpeak) {
                                                        voiceController.speakEnglish("${reply.englishReply} ${reply.followUpQuestion}")
                                                        if (speakHindi && reply.hindiExplanation.isNotBlank()) {
                                                            voiceController.speakHindi(reply.hindiExplanation, queueAdd = true)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    shape = CircleShape,
                                    color = Color.Transparent,
                                    modifier = Modifier
                                        .size(76.dp)
                                        .minimumInteractiveComponentSize()
                                        .background(
                                            brush = if (isListening) Brush.linearGradient(listOf(RoseError, ElectricPurple))
                                            else TutoPrimaryGradient,
                                            shape = CircleShape
                                        )
                                        .testTag("voice_mic_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        when {
                                            voiceState is UiState.Loading -> CircularProgressIndicator(
                                                modifier = Modifier.size(28.dp),
                                                color = Color.White,
                                                strokeWidth = 2.5.dp
                                            )
                                            isListening -> Icon(
                                                imageVector = Icons.Rounded.Stop,
                                                contentDescription = "Stop listening",
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp)
                                            )
                                            else -> Icon(
                                                imageVector = Icons.Rounded.Mic,
                                                contentDescription = "Tap to speak",
                                                tint = Color.White,
                                                modifier = Modifier.size(32.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Text(
                                text = when {
                                    isListening -> if (partialTranscript.isNotBlank()) "\"$partialTranscript\"" else "Listening… Speak in English or Hindi"
                                    voiceState is UiState.Loading -> "Thinking of your reply & Hindi tip…"
                                    isSpeaking -> "Speaking reply aloud…"
                                    else -> "Tap the microphone to practice speaking"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Speech Language & Speaking Prompt Controls
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedLangTag == "en-IN",
                            onClick = { selectedLangTag = "en-IN" },
                            label = { Text("English (en-IN)") },
                            leadingIcon = {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                        FilterChip(
                            selected = selectedLangTag == "hi-IN",
                            onClick = { selectedLangTag = "hi-IN" },
                            label = { Text("Hindi / Hinglish") },
                            leadingIcon = {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "Introduce yourself" to "Hello, I want to introduce myself in English.",
                            "Daily routine" to "Let us practice talking about my daily routine.",
                            "Job interview" to "Ask me a job interview question in English."
                        ).forEach { (label, promptText) ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    if (voiceState !is UiState.Loading) {
                                        onSubmitTranscript(promptText) { reply ->
                                            if (autoSpeak) {
                                                voiceController.speakEnglish("${reply.englishReply} ${reply.followUpQuestion}")
                                                if (speakHindi && reply.hindiExplanation.isNotBlank()) {
                                                    voiceController.speakHindi(reply.hindiExplanation, queueAdd = true)
                                                }
                                            }
                                        }
                                    }
                                },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            if (!hasMicPermission) {
                item {
                    TutoGlassCard(borderColor = ElectricPurple.copy(alpha = 0.5f)) {
                        Text(
                            text = "Microphone Permission",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Allow microphone access for live English & Hindi speech recognition, or type below to practice with Voice Coach playback.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }
                        ) {
                            Text("Allow Microphone")
                        }
                    }
                }
            }

            if (!speechError.isNullOrBlank()) {
                item {
                    TutoErrorBanner(
                        message = speechError!!,
                        onRetry = { voiceController.clearSpeechError() }
                    )
                }
            }

            if (voiceState is UiState.Error) {
                item {
                    TutoErrorBanner(message = voiceState.message)
                }
            }

            // Type-to-Speak Fallback Input (great for quiet rooms or emulators)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedFallback,
                        onValueChange = { typedFallback = it },
                        placeholder = { Text("Or type what you want to say…") },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_text_fallback"),
                        singleLine = true,
                        shape = MaterialTheme.shapes.small
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(48.dp)
                    ) {
                        IconButton(
                            onClick = {
                                val text = typedFallback.trim()
                                if (text.isNotBlank() && voiceState !is UiState.Loading) {
                                    typedFallback = ""
                                    onSubmitTranscript(text) { reply ->
                                        if (autoSpeak) {
                                            voiceController.speakEnglish("${reply.englishReply} ${reply.followUpQuestion}")
                                            if (speakHindi && reply.hindiExplanation.isNotBlank()) {
                                                voiceController.speakHindi(reply.hindiExplanation, queueAdd = true)
                                            }
                                        }
                                    }
                                }
                            },
                            enabled = typedFallback.isNotBlank() && voiceState !is UiState.Loading,
                            modifier = Modifier.testTag("voice_send_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = "Send to Voice Coach",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            // Conversation Turns
            if (voiceTurns.isEmpty()) {
                item {
                    TutoGlassCard {
                        Text(
                            text = "Try saying one of these:",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        listOf(
                            "Hello, I want to practice English for a job interview.",
                            "Main kal apne dost ke saath market gaya tha.",
                            "Can you help me order food politely in a restaurant?"
                        ).forEach { sample ->
                            TextButton(
                                onClick = {
                                    onSubmitTranscript(sample) { reply ->
                                        if (autoSpeak) {
                                            voiceController.speakEnglish("${reply.englishReply} ${reply.followUpQuestion}")
                                        }
                                    }
                                }
                            ) {
                                Text("• $sample", color = MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
            } else {
                items(voiceTurns.reversed(), key = { it.id }) { turn ->
                    TutoGlassCard(borderColor = BrightBlue.copy(alpha = 0.35f)) {
                        Text(
                            text = "You said:",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "\"${turn.userSpoken}\"",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Medium
                        )

                        if (turn.reply.correctedSentence.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = EmeraldAccent.copy(alpha = 0.14f)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = "Natural Correction",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldAccent
                                    )
                                    Text(
                                        text = turn.reply.correctedSentence,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tuto Reply",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan
                            )
                            IconButton(
                                onClick = {
                                    voiceController.speakEnglish("${turn.reply.englishReply} ${turn.reply.followUpQuestion}")
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VolumeUp,
                                    contentDescription = "Speak English reply",
                                    tint = NeonCyan,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Text(
                            text = turn.reply.englishReply,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (turn.reply.followUpQuestion.isNotBlank()) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = turn.reply.followUpQuestion,
                                style = MaterialTheme.typography.titleSmall,
                                color = BrightBlue
                            )
                        }

                        if (turn.reply.hindiExplanation.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "हिन्दी व्याख्या (Hindi Tip)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ElectricPurple
                                )
                                IconButton(
                                    onClick = { voiceController.speakHindi(turn.reply.hindiExplanation) },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.VolumeUp,
                                        contentDescription = "Speak Hindi explanation",
                                        tint = ElectricPurple,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(
                                text = turn.reply.hindiExplanation,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (turn.reply.pronunciationTip.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "Pronunciation: ${turn.reply.pronunciationTip}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
