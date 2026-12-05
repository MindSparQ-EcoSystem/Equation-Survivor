package com.example.game.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.GameCatalog
import com.example.game.data.VoiceLanguage
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.VoidViolet
import kotlin.math.sin
import kotlin.random.Random

private data class MenuEmber(
    val xFrac: Float,
    val yOffset: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
fun MainMenuScreen(
    uiState: GameUiState,
    claimableAchievements: Int,
    onEnterArena: () -> Unit,
    onOpenCoopLobby: () -> Unit,
    onResumeRun: () -> Unit,
    onOpenSkillTree: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectLanguage: (VoiceLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val embers = remember {
        List(22) { i ->
            val palette = listOf(ArcaneGold, ElectricCyan, VoidViolet)
            MenuEmber(
                xFrac = Random(i * 31 + 7).nextFloat(),
                yOffset = Random(i * 19 + 3).nextFloat(),
                speed = 0.45f + Random(i * 13).nextFloat() * 0.7f,
                radius = 2.2f + Random(i * 41).nextFloat() * 4f,
                color = palette[i % palette.size]
            )
        }
    }
    val infinite = rememberInfiniteTransition(label = "menu_embers")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "ember_phase"
    )

    val selectedHero = GameCatalog.characterById(uiState.selectedCharacter)
    val selectedWorld = GameCatalog.worldById(uiState.selectedWorld)
    var showHowToPlay by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack)
    ) {
        // Full-bleed dark-fantasy key art
        Image(
            painter = painterResource(id = R.drawable.img_title_hero_1796398385959),
            contentDescription = stringResource(R.string.cd_hero_art),
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // Atmospheric scrim for bold, uncluttered readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to AbyssBlack.copy(alpha = 0.68f),
                        0.34f to AbyssBlack.copy(alpha = 0.28f),
                        0.60f to ObsidianBg.copy(alpha = 0.84f),
                        1.0f to AbyssBlack.copy(alpha = 0.98f)
                    )
                )
        )

        // Floating embers
        Canvas(modifier = Modifier.fillMaxSize()) {
            for (e in embers) {
                val yNorm = ((e.yOffset - phase * e.speed) % 1f + 1f) % 1f
                val sway = sin((phase * 6.28f) + e.xFrac * 12f) * 18f
                drawCircle(
                    color = e.color.copy(alpha = (1f - yNorm) * 0.55f),
                    radius = e.radius * density,
                    center = Offset(e.xFrac * size.width + sway, yNorm * size.height)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 16.dp)
                .widthIn(max = 560.dp)
                .align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Clean Bar: Language Selector Pill + How-To-Play Guide + Coin Purse
            val currentLang = VoiceLanguage.fromName(uiState.profile.settings.voiceLanguage)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = {
                        val langs = VoiceLanguage.entries
                        val nextLang = langs[(langs.indexOf(currentLang) + 1) % langs.size]
                        onSelectLanguage(nextLang)
                    },
                    shape = RoundedCornerShape(22.dp),
                    color = SlateSurface.copy(alpha = 0.86f),
                    border = BorderStroke(1.3.dp, ElectricCyan.copy(alpha = 0.8f)),
                    modifier = Modifier.testTag("main_menu_language_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = "Cycle voice language",
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = currentLang.shortLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ElectricCyan,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    onClick = { showHowToPlay = true },
                    shape = RoundedCornerShape(22.dp),
                    color = ArcaneGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.4.dp, ArcaneGold.copy(alpha = 0.85f)),
                    modifier = Modifier.testTag("main_menu_how_to_play_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                            contentDescription = "How to play guide",
                            tint = ArcaneGold,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "कसरी खेल्ने?",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ArcaneGold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.weight(1f))

                Surface(
                    onClick = onOpenSkillTree,
                    shape = RoundedCornerShape(22.dp),
                    color = SlateSurface.copy(alpha = 0.88f),
                    border = BorderStroke(1.5.dp, ArcaneGold.copy(alpha = 0.85f)),
                    modifier = Modifier.testTag("main_menu_coin_shop_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = ArcaneGold,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${uiState.profile.totalCoins}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ArcaneGold
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Compact Google Account Sync Bar with Sign-Out
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SlateSurface.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = null,
                        tint = EmeraldHealth,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = uiState.userDisplayName,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Cloud Sync",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldHealth
                    )
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Logout,
                            contentDescription = "Sign out of Google account",
                            tint = InkSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Bold Nepali Strong Man Hero Emblem Badge
            Surface(
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(2.5.dp, ArcaneGold),
                shadowElevation = 12.dp,
                modifier = Modifier.size(96.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.icon_nepali_hero_bold_1796410247642),
                    contentDescription = "Nepali Strong Man Hero Emblem",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(14.dp))

            // Bold AAA Title Block
            Text(
                text = stringResource(R.string.game_title_top),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 44.sp,
                    letterSpacing = 5.sp
                ),
                color = ArcaneGold,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.game_title_sub),
                style = MaterialTheme.typography.headlineMedium.copy(
                    letterSpacing = 4.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = ElectricCyan,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.weight(1f))

            // Single Spacious Active Story Campaign Spotlight Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SlateSurface.copy(alpha = 0.86f),
                border = BorderStroke(1.5.dp, Color(selectedWorld.accentColorHex).copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CHAPTER 0${selectedWorld.index} · STORY CAMPAIGN",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = selectedWorld.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkPrimary
                        )
                        Text(
                            text = "Hero: ${selectedHero.name} · ${uiState.profile.totalVictories} Wins",
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(selectedWorld.accentColorHex).copy(alpha = 0.18f),
                        modifier = Modifier.size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "0${selectedWorld.index}",
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = Color(selectedWorld.accentColorHex)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Prominent Resume Saved Run Card if an active run exists
            uiState.savedActiveRun?.let { saved ->
                val savedWorld = GameCatalog.worldByName(saved.worldId)
                Surface(
                    onClick = onResumeRun,
                    shape = RoundedCornerShape(18.dp),
                    color = ElectricCyan.copy(alpha = 0.18f),
                    border = BorderStroke(2.dp, ElectricCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("resume_saved_run_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "CONTINUE BATTLE",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = ElectricCyan
                            )
                            Text(
                                text = "${savedWorld.name} · Lv.${saved.playerLevel} (${formatTimer(saved.elapsedSec)})",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = ElectricCyan,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
            }

            // Giant Heroic Primary CTA: PLAY CAMPAIGN
            Button(
                onClick = onEnterArena,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("enter_arena_button"),
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ArcaneGold,
                    contentColor = AbyssBlack
                ),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "PLAY CAMPAIGN",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        letterSpacing = 2.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                )
            }

            Spacer(Modifier.height(10.dp))

            // Prominent 2-Player Co-op Multiplayer Button (Shared Destination + Live Voice Chat + Stage Big Killer!)
            OutlinedButton(
                onClick = onOpenCoopLobby,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("coop_multiplayer_button"),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(2.dp, ElectricCyan),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ElectricCyan.copy(alpha = 0.16f),
                    contentColor = ElectricCyan
                ),
                contentPadding = PaddingValues(horizontal = 18.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(26.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "2P CO-OP MULTIPLAYER · VOICE",
                    style = MaterialTheme.typography.titleMedium.copy(
                        letterSpacing = 1.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = ElectricCyan
                )
            }

            Spacer(Modifier.height(14.dp))

            // 3 Large, Spacious Secondary Tiles (Zero Clutter!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MenuNavTile(
                    title = "Armory",
                    subtitle = "Armor & HP",
                    icon = Icons.Filled.AccountTree,
                    accent = ArcaneGold,
                    badgeCount = 0,
                    onClick = onOpenSkillTree,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("skill_tree_button")
                )
                MenuNavTile(
                    title = "Codex",
                    subtitle = "${uiState.profile.discoveredEvolutions.size}/12 Evos",
                    icon = Icons.Filled.MenuBook,
                    accent = VoidViolet,
                    badgeCount = claimableAchievements,
                    onClick = onOpenCodex,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("codex_button")
                )
                MenuNavTile(
                    title = "Settings",
                    subtitle = "Voice & Audio",
                    icon = Icons.Filled.Settings,
                    accent = EmeraldHealth,
                    badgeCount = 0,
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("settings_button")
                )
            }
        }

        if (showHowToPlay) {
            HowToPlayOverlay(onDismiss = { showHowToPlay = false })
        }
    }
}

@Composable
private fun MenuNavTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    badgeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = SlateSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier.height(92.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (badgeCount > 0) {
                BadgedBox(
                    badge = {
                        Badge(containerColor = ArcaneGold, contentColor = AbyssBlack) {
                            Text("$badgeCount")
                        }
                    }
                ) {
                    Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
                }
            } else {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(28.dp))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary,
                maxLines = 1
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1
            )
        }
    }
}

fun formatTimer(seconds: Float): String {
    val total = seconds.toInt().coerceAtLeast(0)
    val mins = total / 60
    val secs = total % 60
    return "%02d:%02d".format(mins, secs)
}
