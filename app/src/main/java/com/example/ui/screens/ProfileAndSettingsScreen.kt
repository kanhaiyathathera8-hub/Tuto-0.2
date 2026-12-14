package com.example.ui.screens

import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.EnglishLevel
import com.example.data.model.ExplanationMode
import com.example.data.model.UserProfile
import com.example.data.preferences.UserSettings
import com.example.ui.components.TutoGlassCard
import com.example.ui.components.TutoGradientButton
import com.example.ui.state.UiState
import com.example.ui.theme.ElectricPurple
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.RoseError

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    photoUrl: String?,
    onUpdateLevelAndGoal: (EnglishLevel, Int) -> Unit,
    onOpenProgress: () -> Unit,
    onOpenStudyStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val currentLevel = EnglishLevel.fromRaw(profile?.level)
    var selectedLevel by remember(currentLevel) { mutableStateOf(currentLevel) }
    var selectedGoal by remember(profile?.dailyGoalMinutes) {
        mutableIntStateOf((profile?.dailyGoalMinutes ?: 15L).toInt())
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen"),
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
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Student Profile",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = NeonCyan
                        )
                    }
                }
            }

            item {
                TutoGlassCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = photoUrl,
                                contentDescription = "User photo",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.img_tutor_avatar),
                                contentDescription = "Learner avatar",
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile?.displayName ?: "Learner",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!profile?.email.isNullOrBlank()) {
                                Text(
                                    text = profile!!.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${profile?.totalXp ?: 0} XP • ${profile?.streakDays ?: 1} day streak",
                                style = MaterialTheme.typography.labelMedium,
                                color = NeonCyan
                            )
                        }
                    }
                }
            }

            item {
                TutoGlassCard {
                    Text(
                        text = "Learning Level & Daily Goal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnglishLevel.entries.forEach { lvl ->
                            FilterChip(
                                selected = selectedLevel == lvl,
                                onClick = { selectedLevel = lvl },
                                label = { Text(lvl.displayName) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "Daily Goal (minutes)",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 30, 45).forEach { mins ->
                            FilterChip(
                                selected = selectedGoal == mins,
                                onClick = { selectedGoal = mins },
                                label = { Text("${mins}m") }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    TutoGradientButton(
                        text = "Save Learning Preferences",
                        onClick = { onUpdateLevelAndGoal(selectedLevel, selectedGoal) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            item {
                TutoGlassCard(onClick = onOpenProgress) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Insights, contentDescription = null, tint = NeonCyan)
                            Column {
                                Text("Detailed Progress & Analytics", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Charts, test scores & focus areas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text("Open", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                TutoGlassCard(onClick = onOpenStudyStudio) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.EditNote, contentDescription = null, tint = NeonCyan)
                            Column {
                                Text("Course & Study Studio", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Custom topics, UP Board prep & AI usage",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text("Open", color = NeonCyan, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                TutoGlassCard(onClick = onOpenSettings) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, contentDescription = null, tint = ElectricPurple)
                            Column {
                                Text("Tutor & Voice Settings", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Hindi mode, speech speed & theme",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Text("Open", color = ElectricPurple, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button"),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Sign Out")
                }
            }

            item { Spacer(Modifier.height(14.dp)) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    onToggleDarkTheme: (Boolean) -> Unit,
    onSelectExplanationMode: (ExplanationMode) -> Unit,
    onChangeSpeechRate: (Float) -> Unit,
    onToggleAutoSpeak: (Boolean) -> Unit,
    onToggleSpeakHindi: (Boolean) -> Unit,
    onToggleDailyReminder: (Boolean) -> Unit,
    onSignOut: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen")
    ) {
        TopAppBar(
            title = { Text("Settings") },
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
                            text = "AI Tutor Language Style",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        ExplanationMode.entries.forEach { mode ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = settings.explanationMode == mode,
                                    onClick = { onSelectExplanationMode(mode) }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(mode.displayName, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        mode.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    TutoGlassCard {
                        Text(
                            text = "Voice & Audio",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Speaking Speed: ${String.format("%.2fx", settings.speechRate)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = settings.speechRate,
                            onValueChange = onChangeSpeechRate,
                            valueRange = 0.65f..1.35f,
                            colors = SliderDefaults.colors(
                                thumbColor = NeonCyan,
                                activeTrackColor = NeonCyan
                            )
                        )
                        SettingSwitchRow(
                            title = "Auto-Speak Voice Coach Replies",
                            subtitle = "Automatically read English replies aloud",
                            checked = settings.autoSpeakVoiceReplies,
                            onCheckedChange = onToggleAutoSpeak
                        )
                        SettingSwitchRow(
                            title = "Speak Hindi Explanations",
                            subtitle = "Also read Hindi tips aloud after English reply",
                            checked = settings.speakHindiExplanations,
                            onCheckedChange = onToggleSpeakHindi
                        )
                    }
                }

                item {
                    TutoGlassCard {
                        Text(
                            text = "Appearance & Habits",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        SettingSwitchRow(
                            title = "Dark Navy Startup Theme",
                            subtitle = "High-contrast dark navy with purple & cyan glow",
                            checked = settings.darkTheme,
                            onCheckedChange = onToggleDarkTheme
                        )
                        SettingSwitchRow(
                            title = "Daily Practice Goal Tracking",
                            subtitle = "Track daily streak & weekly minutes",
                            checked = settings.dailyReminderEnabled,
                            onCheckedChange = onToggleDailyReminder
                        )
                    }
                }

                item {
                    TutoGlassCard {
                        Text("About #TUTO 0.2", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "AI-Powered English & Hindi Learning Platform built with Jetpack Compose, Firebase Firestore, Credential Manager, and Firebase AI Logic.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoseError)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Sign Out")
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
