package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.AiTone
import com.example.data.model.PlanTier
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.ComingSoonModuleCard
import com.example.ui.components.NexoraCard
import com.example.ui.components.nexoraFilterChipBorder
import com.example.ui.components.nexoraFilterChipColors
import com.example.ui.theme.NexoraTheme
import java.util.Locale

@Composable
fun ProfileSettingsScreen(
    profileState: UiState<UserProfile?>,
    googleDisplayName: String,
    googleEmail: String,
    onSaveProfile: (displayName: String, roleTitle: String, tone: AiTone, compactMode: Boolean) -> Unit,
    onSignOut: () -> Unit,
    onSaveProfileFull: ((displayName: String, roleTitle: String, tone: AiTone, compactMode: Boolean, darkModeEnabled: Boolean, speechRate: Double, autoSpeakAi: Boolean) -> Unit)? = null,
    onUpdatePlanTier: (PlanTier) -> Unit = {}
) {
    val colors = NexoraTheme.colors
    val profile = (profileState as? UiState.Success)?.data
    var displayName by remember { mutableStateOf(googleDisplayName) }
    var roleTitle by remember { mutableStateOf("Intelligence Workspace") }
    var selectedTone by remember { mutableStateOf(AiTone.Balanced) }
    var compactMode by remember { mutableStateOf(false) }
    var darkModeEnabled by remember { mutableStateOf(true) }
    var speechRate by remember { mutableFloatStateOf(1.0f) }
    var autoSpeakAi by remember { mutableStateOf(false) }

    LaunchedEffect(profile) {
        if (profile != null) {
            displayName = profile.displayName.ifBlank { googleDisplayName }
            roleTitle = profile.roleTitle
            selectedTone = AiTone.fromRaw(profile.defaultAiTone)
            compactMode = profile.compactMode
            darkModeEnabled = profile.darkModeEnabled
            speechRate = profile.speechRate.toFloat().coerceIn(0.5f, 2.0f)
            autoSpeakAi = profile.autoSpeakAi
        }
    }

    val currentTier = PlanTier.fromRaw(profile?.planTier)
    val aiRuns = profile?.aiQueriesCount ?: 0L

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("profile_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            NexoraCard(
                highlightAccent = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val initials = displayName
                        .trim()
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "NX" }
                    Surface(
                        shape = CircleShape,
                        color = colors.blueContainer,
                        border = BorderStroke(1.dp, colors.electricBlue),
                        modifier = Modifier.size(58.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initials,
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.electricBlue
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayName.ifBlank { "Nexora Explorer" },
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.silver
                        )
                        Text(
                            text = googleEmail.ifBlank { "Google Authenticated" },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.silverMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$aiRuns / ${currentTier.dailyAiQuota} Gemini AI runs (${currentTier.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.electricBlue
                        )
                    }
                }
            }
        }

        if (profileState is UiState.Error) {
            item {
                NexoraCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 860.dp)
                ) {
                    Text(
                        text = "Profile sync notice: ${profileState.message}",
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.rose
                    )
                }
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Text(
                    text = "WORKSPACE IDENTITY & AI TONE",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricBlue
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = roleTitle,
                    onValueChange = { roleTitle = it },
                    label = { Text("Workspace Role / Focus") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.electricBlue,
                        unfocusedBorderColor = colors.slateBorder,
                        focusedTextColor = colors.silver,
                        unfocusedTextColor = colors.silver,
                        focusedContainerColor = colors.abyss,
                        unfocusedContainerColor = colors.abyss
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Default AI Response Tone",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.silverMuted
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AiTone.entries) { tone ->
                        val active = selectedTone == tone
                        FilterChip(
                            selected = active,
                            onClick = { selectedTone = tone },
                            label = { Text(tone.label) },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active)
                        )
                    }
                }
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Text(
                    text = "THEME & DENSITY",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricBlue
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Dark Mode Theme (Default)",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.silver
                        )
                        Text(
                            text = if (darkModeEnabled) "Obsidian & electric-blue dark palette" else "Platinum & crisp slate light palette",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.silverMuted
                        )
                    }
                    Switch(
                        checked = darkModeEnabled,
                        onCheckedChange = { darkModeEnabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.electricBlue
                        ),
                        modifier = Modifier.testTag("theme_mode_switch")
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Compact Telemetry Density",
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.silver
                        )
                        Text(
                            text = "Prefer tighter layout spacing across workspace cards",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.silverMuted
                        )
                    }
                    Switch(
                        checked = compactMode,
                        onCheckedChange = { compactMode = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.electricBlue
                        )
                    )
                }
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Text(
                    text = "VOICE ASSISTANT PREFERENCES",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.electricBlue
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Outlined.RecordVoiceOver, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                        Column {
                            Text(
                                text = "Auto-Speak AI Replies",
                                style = MaterialTheme.typography.titleSmall,
                                color = colors.silver
                            )
                            Text(
                                text = "Read completed Gemini replies aloud via TTS",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.silverMuted
                            )
                        }
                    }
                    Switch(
                        checked = autoSpeakAi,
                        onCheckedChange = { autoSpeakAi = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = colors.onAccent,
                            checkedTrackColor = colors.electricBlue
                        ),
                        modifier = Modifier.testTag("auto_speak_switch")
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Voice Speech Speed", style = MaterialTheme.typography.labelSmall, color = colors.silverMuted)
                    Text(String.format(Locale.US, "%.2fx", speechRate), style = MaterialTheme.typography.labelSmall, color = colors.electricBlue)
                }
                Slider(
                    value = speechRate,
                    onValueChange = { speechRate = it },
                    valueRange = 0.75f..1.75f,
                    steps = 3,
                    colors = SliderDefaults.colors(
                        thumbColor = colors.electricBlue,
                        activeTrackColor = colors.electricBlue
                    )
                )
            }
        }

        item {
            Button(
                onClick = {
                    if (onSaveProfileFull != null) {
                        onSaveProfileFull(
                            displayName,
                            roleTitle,
                            selectedTone,
                            compactMode,
                            darkModeEnabled,
                            speechRate.toDouble(),
                            autoSpeakAi
                        )
                    } else {
                        onSaveProfile(displayName, roleTitle, selectedTone, compactMode)
                    }
                },
                enabled = displayName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = colors.electricBlue,
                    contentColor = colors.onAccent
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .height(48.dp)
                    .testTag("save_profile_button")
            ) {
                Icon(Icons.Outlined.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Preferences")
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .testTag("subscription_tier_card")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.WorkspacePremium, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = "SUBSCRIPTION TIER PREVIEW & USAGE QUOTA",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.electricBlue
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                val usageProgress = (aiRuns.toFloat() / currentTier.dailyAiQuota.toFloat()).coerceIn(0f, 1f)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(currentTier.label, style = MaterialTheme.typography.titleSmall, color = colors.silver)
                    Text("$aiRuns / ${currentTier.dailyAiQuota} runs", style = MaterialTheme.typography.labelMedium, color = colors.electricBlue)
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { usageProgress },
                    color = if (usageProgress >= 0.9f) colors.amber else colors.electricBlue,
                    trackColor = colors.abyss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(99.dp))
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PlanTier.entries) { tier ->
                        val active = currentTier == tier
                        FilterChip(
                            selected = active,
                            onClick = { onUpdatePlanTier(tier) },
                            label = { Text("${tier.label} (${tier.dailyAiQuota})") },
                            colors = nexoraFilterChipColors(),
                            border = nexoraFilterChipBorder(active),
                            modifier = Modifier.testTag("tier_chip_${tier.name.lowercase()}")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Switch between ${PlanTier.FREE.label} (${PlanTier.FREE.dailyAiQuota} runs) and ${PlanTier.NEXORA_PRO.label} (${PlanTier.NEXORA_PRO.dailyAiQuota} runs) locally in Firestore. Commercial Play Billing subscriptions are Coming Soon.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.silverMuted
                )
            }
        }

        item {
            NexoraCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, tint = colors.electricBlue, modifier = Modifier.size(18.dp))
                    Text(
                        text = "PLATFORM SECURITY & AUTHENTICATION",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.electricBlue
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Authentication uses Google Sign-In exclusively via Jetpack Credential Manager. Email/password login is intentionally disabled on this Firebase backend for zero-trust security.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.silverMuted
                )
            }
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "ADVANCED MODULES ROADMAP",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.silverMuted
                )
                ComingSoonModuleCard(
                    title = "Play Billing Subscriptions & Team Workspaces",
                    description = "Commercial paid plan checkout, multi-seat shared documents, and role-based permissions are marked Coming Soon."
                )
                ComingSoonModuleCard(
                    title = "Automated Calendar & Webhook Integrations",
                    description = "Two-way calendar sync and custom automation pipelines will arrive in a future phase."
                )
            }
        }

        item {
            OutlinedButton(
                onClick = onSignOut,
                border = BorderStroke(1.dp, colors.rose.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 860.dp)
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "Sign out",
                    tint = colors.rose,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = colors.rose)
            }
        }
    }
}
