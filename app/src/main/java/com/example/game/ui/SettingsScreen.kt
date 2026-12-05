package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ai.VoiceCoachStatus
import com.example.game.data.GameSettings
import com.example.game.data.GraphicsQuality
import com.example.game.data.JoystickStyle
import com.example.game.data.VoiceLanguage
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    uiState: GameUiState,
    onBack: () -> Unit,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onTestVoiceCoach: () -> Unit,
    onTestSfx: () -> Unit,
    onResetProgress: () -> Unit
) {
    BackHandler(onBack = onBack)

    val s = uiState.profile.settings
    var showResetDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBg, AbyssBlack)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("settings_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_nav),
                    tint = InkPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column {
                Text("SETTINGS", style = MaterialTheme.typography.headlineLarge, color = ArcaneGold)
                Text("Language, Voice Coach, Audio & Controls", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Natural Voice Coach & Language Selector
            item {
                SettingsGroupCard("VOICE LANGUAGE & TACTICAL COACH") {
                    Text(
                        text = "आफ्नो भाषा छान्नुहोस् (Voice & Callout Language)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = ElectricCyan
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        VoiceLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = s.voiceLanguage == lang.name,
                                onClick = { onUpdateSettings { it.copy(voiceLanguage = lang.name) } },
                                label = {
                                    Text(
                                        text = lang.displayLabel,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                },
                                modifier = Modifier.testTag("lang_chip_${lang.name.lowercase()}")
                            )
                        }
                    }

                    SettingToggleRow(
                        title = "Natural Voice Coach",
                        subtitle = "Human-like real-time callouts in your chosen language",
                        checked = s.voiceCoachEnabled
                    ) { checked ->
                        onUpdateSettings { it.copy(voiceCoachEnabled = checked) }
                    }
                    SettingToggleRow(
                        title = "On-Screen Guidance & Edge Arrows",
                        subtitle = "Show dodge callouts & directional Boss/Destination pointers",
                        checked = s.showTacticalGuidance
                    ) { checked ->
                        onUpdateSettings { it.copy(showTacticalGuidance = checked) }
                    }
                    Text(
                        text = "Voice Coach Volume (${(s.voiceCoachVolume * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary
                    )
                    Slider(
                        value = s.voiceCoachVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(voiceCoachVolume = v) } },
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                    )

                    // Live Voice Coach Status & Authentic Error Display
                    val (statusText, statusColor) = when (val st = uiState.voiceCoachStatus) {
                        is VoiceCoachStatus.Ready -> "Voice Ready · ${st.cachedClips}/${st.totalClips} clips cached offline" to EmeraldHealth
                        is VoiceCoachStatus.Synthesizing -> "Generating natural voice clip (${st.cueLabel})..." to ElectricCyan
                        is VoiceCoachStatus.Speaking -> "Speaking live tactical callout..." to ArcaneGold
                        is VoiceCoachStatus.Error -> "Voice Coach Notice: ${st.message}" to CrimsonDanger
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SlateSurfaceElevated,
                        border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = statusColor, modifier = Modifier.size(20.dp))
                            Text(statusText, style = MaterialTheme.typography.bodySmall, color = statusColor)
                        }
                    }

                    Button(
                        onClick = onTestVoiceCoach,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = AbyssBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_voice_coach_button")
                    ) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("TEST NATURAL VOICE COACH", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }

            // 2. Game Audio
            item {
                SettingsGroupCard("GAME AUDIO & BATTLE SOUND") {
                    Text("SFX Volume (${(s.sfxVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Slider(
                        value = s.sfxVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } },
                        colors = SliderDefaults.colors(thumbColor = ArcaneGold, activeTrackColor = ArcaneGold)
                    )
                    Text("Battle Beat & Music (${(s.musicVolume * 100).toInt()}%)", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Slider(
                        value = s.musicVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } },
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan)
                    )
                    Button(
                        onClick = onTestSfx,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("test_sfx_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("TEST GAME SFX (SOUND CHECK)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                    Text(
                        text = "Tip: Turn up your phone Media Volume to hear crisp bullet SFX, battle beat & natural Nepali/English Voice Coach.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
            }

            // 3. Graphics & Adaptive Performance
            item {
                SettingsGroupCard("PERFORMANCE & GRAPHICS") {
                    Text("Graphics Quality", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            FilterChip(
                                selected = s.graphicsQuality == q.name,
                                onClick = { onUpdateSettings { it.copy(graphicsQuality = q.name) } },
                                label = { Text(q.label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    SettingToggleRow("Adaptive Performance", "Auto-scales particles if FPS dips below 45", s.adaptivePerformance) { checked ->
                        onUpdateSettings { it.copy(adaptivePerformance = checked) }
                    }
                    SettingToggleRow("Damage Numbers", "Show floating hit & critical numbers", s.showDamageNumbers) { checked ->
                        onUpdateSettings { it.copy(showDamageNumbers = checked) }
                    }
                    SettingToggleRow("Screen Shake", "Impact camera shake on meteors & bosses", s.screenShake) { checked ->
                        onUpdateSettings { it.copy(screenShake = checked) }
                    }
                    SettingToggleRow("Arena Mini-Map", "Show tactical enemy & boss radar in HUD", s.showMinimap) { checked ->
                        onUpdateSettings { it.copy(showMinimap = checked) }
                    }
                    SettingToggleRow("Live FPS & Camera Telemetry", "Display FPS, active enemies & dynamic zoom", s.showFpsTelemetry) { checked ->
                        onUpdateSettings { it.copy(showFpsTelemetry = checked) }
                    }
                }
            }

            // 4. Touch Controls
            item {
                SettingsGroupCard("TOUCH CONTROLS") {
                    Text("Virtual Thumbstick Mode", style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        JoystickStyle.entries.forEach { style ->
                            FilterChip(
                                selected = s.joystickStyle == style.name,
                                onClick = { onUpdateSettings { it.copy(joystickStyle = style.name) } },
                                label = { Text(style.label, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                }
            }

            // 5. Offline Save Health & Reset
            item {
                val health = uiState.saveHealth
                SettingsGroupCard("OFFLINE SAVE SYSTEM") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Storage, contentDescription = null, tint = EmeraldHealth)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Versioned JSON v${health.saveVersion} · Atomic Write + Backup",
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldHealth
                        )
                    }
                    Text(
                        text = "Primary Save: ${if (health.primaryExists) "Healthy" else "Initialized"} · Backup Mirror: ${if (health.backupExists) "Protected" else "Pending"} · Saved Run: ${if (health.activeRunSaved) "Available" else "None"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Spacer(Modifier.height(6.dp))
                    Button(
                        onClick = { showResetDialog = true },
                        colors = ButtonDefaults.buttonColors(containerColor = CrimsonDanger, contentColor = InkPrimary),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("reset_save_button")
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset Local Profile & Progress", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Reset All Local Progress?", color = CrimsonDanger) },
            text = { Text("This clears all offline coins, unlocked worlds, heroes, skill ranks, and saved runs.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetProgress()
                    }
                ) {
                    Text("Reset", color = CrimsonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsGroupCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface,
        border = BorderStroke(1.2.dp, SlateBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ArcaneGold)
            content()
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold), color = InkPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
