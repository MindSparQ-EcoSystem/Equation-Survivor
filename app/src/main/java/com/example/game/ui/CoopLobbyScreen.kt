package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
fun CoopLobbyScreen(
    uiState: GameUiState,
    onBack: () -> Unit,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onLeaveRoom: () -> Unit,
    onStartCoopMatch: () -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onShowToast: (String) -> Unit
) {
    BackHandler {
        if (uiState.coopRoom != null) {
            onLeaveRoom()
        } else {
            onBack()
        }
    }

    var joinCodeInput by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current
    val room = uiState.coopRoom
    val isHost = room != null && room.hostUid == uiState.userId

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBg, AbyssBlack)))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (room != null) onLeaveRoom() else onBack()
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("coop_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_nav),
                    tint = InkPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "2-PLAYER CO-OP",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ElectricCyan
                )
                Text(
                    text = "दुईजना साथी मिलेर Destination र Big Killer Boss हराउनुहोस्!",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Player Account & Language Selector Strip
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.2.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Filled.Groups, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.userDisplayName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                                Text(
                                    text = uiState.userEmail.ifBlank { "Google Account Connected" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldHealth
                                )
                            }
                        }

                        Text(
                            text = "Voice Language (बोल्ने भाषा छान्नुहोस्)",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VoiceLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = uiState.profile.settings.voiceLanguage == lang.name,
                                    onClick = { onSelectLanguage(lang) },
                                    label = {
                                        Text(
                                            text = lang.shortLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Error notice
            uiState.coopError?.let { err ->
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = CrimsonDanger.copy(alpha = 0.16f),
                        border = BorderStroke(1.2.dp, CrimsonDanger),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = CrimsonDanger,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            if (room == null) {
                // CREATE ROOM CARD
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SlateSurface,
                        border = BorderStroke(1.6.dp, ArcaneGold.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "HOST NEW CO-OP ROOM",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ArcaneGold
                            )
                            Text(
                                text = "नयाँ Room बनाएर ६-अक्षरको Code साथीलाई पठाउनुहोस्। हरेक Stage मा ठूलो Big Killer Boss आउँछ!",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                            Button(
                                onClick = onCreateRoom,
                                enabled = !uiState.coopBusy,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("create_coop_room_button")
                            ) {
                                if (uiState.coopBusy) {
                                    CircularProgressIndicator(color = AbyssBlack, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Icon(Icons.Filled.AddCircle, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text("CREATE 2P ROOM", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                                }
                            }
                        }
                    }
                }

                // JOIN ROOM CARD
                item {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = SlateSurface,
                        border = BorderStroke(1.6.dp, ElectricCyan.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "JOIN FRIEND'S ROOM",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ElectricCyan
                            )
                            OutlinedTextField(
                                value = joinCodeInput,
                                onValueChange = { raw ->
                                    joinCodeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                                },
                                label = { Text("6-Char Room Code (e.g. HIM482)") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricCyan,
                                    unfocusedBorderColor = SlateBorder,
                                    focusedTextColor = InkPrimary,
                                    unfocusedTextColor = InkPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("join_room_code_input")
                            )
                            Button(
                                onClick = { onJoinRoom(joinCodeInput) },
                                enabled = !uiState.coopBusy && joinCodeInput.length == 6,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = AbyssBlack),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("join_coop_room_button")
                            ) {
                                Icon(Icons.Filled.Groups, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("JOIN FRIEND", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                            }
                        }
                    }
                }
            } else {
                // ACTIVE ROOM WAITING LOBBY
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SlateSurface,
                        border = BorderStroke(2.dp, ArcaneGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "ROOM CODE (साथीलाई पठाऊ)",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                            Surface(
                                onClick = {
                                    clipboard.setText(AnnotatedString(room.id))
                                    onShowToast("Room Code ${room.id} copied!")
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = AbyssBlack,
                                border = BorderStroke(1.8.dp, ArcaneGold),
                                modifier = Modifier.testTag("copy_room_code_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = room.id,
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 6.sp
                                        ),
                                        color = ArcaneGold
                                    )
                                    Icon(Icons.Filled.ContentCopy, contentDescription = "Copy room code", tint = ElectricCyan)
                                }
                            }

                            // 2-Player Roster
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PlayerRosterSlot(
                                    role = "PLAYER 1 (HOST)",
                                    name = room.hostName,
                                    ready = true,
                                    accent = ArcaneGold,
                                    modifier = Modifier.weight(1f)
                                )
                                PlayerRosterSlot(
                                    role = "PLAYER 2 (PARTNER)",
                                    name = if (room.hasPartner()) room.guestName else "Waiting for friend...",
                                    ready = room.hasPartner(),
                                    accent = ElectricCyan,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Live Voice Chat & Stage Big Killer Briefing
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SlateSurfaceElevated,
                                border = BorderStroke(1.dp, EmeraldHealth.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Filled.Mic, contentDescription = null, tint = EmeraldHealth, modifier = Modifier.size(22.dp))
                                    Text(
                                        text = "खेलभित्र माइक बटन थिचेर साथीसँग प्रत्यक्ष बोल्न र सँगै Stage Big Killer Boss मार्न मिल्छ!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkPrimary
                                    )
                                }
                            }

                            if (isHost) {
                                Button(
                                    onClick = onStartCoopMatch,
                                    enabled = !uiState.coopBusy,
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldHealth, contentColor = AbyssBlack),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(58.dp)
                                        .testTag("start_coop_mission_button")
                                ) {
                                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(28.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (room.hasPartner()) "START 2P MISSION!" else "START NOW (FRIEND CAN JOIN)",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElectricCyan.copy(alpha = 0.14f),
                                    border = BorderStroke(1.2.dp, ElectricCyan),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Connected! Host ले Start थिच्नेबित्तिकै खेल सुरु हुन्छ...",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = ElectricCyan,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = onLeaveRoom,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, CrimsonDanger.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("leave_coop_room_button")
                            ) {
                                Icon(Icons.Filled.Logout, contentDescription = null, tint = CrimsonDanger)
                                Spacer(Modifier.width(6.dp))
                                Text("LEAVE ROOM", color = CrimsonDanger, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerRosterSlot(
    role: String,
    name: String,
    ready: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurfaceElevated,
        border = BorderStroke(1.3.dp, if (ready) accent else SlateBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = role,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = accent,
                maxLines = 1
            )
            Text(
                text = name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = if (ready) InkPrimary else InkSecondary,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (ready) EmeraldHealth.copy(alpha = 0.2f) else SlateSurface
            ) {
                Text(
                    text = if (ready) "READY" else "WAITING",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                    color = if (ready) EmeraldHealth else InkSecondary,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}
