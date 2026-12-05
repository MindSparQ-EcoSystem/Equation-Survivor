package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.AchievementDefinition
import com.example.game.data.BestiaryCatalog
import com.example.game.data.EnemyClass
import com.example.game.data.GameCatalog
import com.example.game.save.AchievementService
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
import com.example.ui.theme.VoidViolet

@Composable
fun CodexScreen(
    uiState: GameUiState,
    achievementService: AchievementService,
    onBack: () -> Unit,
    onClaimAchievement: (AchievementDefinition) -> Unit
) {
    BackHandler(onBack = onBack)

    val tabs = listOf("Weapons & Evos", "Passives", "Bestiary", "Achievements", "Records")
    var selectedTab by remember { mutableIntStateOf(0) }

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
                onClick = onBack,
                modifier = Modifier.testTag("codex_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_nav),
                    tint = InkPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("ARCANE CODEX", style = MaterialTheme.typography.headlineLarge, color = VoidViolet)
                Text("Evolutions, Bestiary, Achievements & Local Records", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
            }
            CoinPill(coins = uiState.profile.totalCoins)
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            containerColor = SlateSurface,
            contentColor = ArcaneGold,
            edgePadding = 12.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(title, style = MaterialTheme.typography.titleSmall) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (selectedTab) {
                0 -> {
                    // Weapons & Evolutions
                    items(GameCatalog.weapons) { w ->
                        val passive = GameCatalog.passiveById(w.evolutionPassive)
                        val discovered = w.evolvedName in uiState.profile.discoveredEvolutions
                        val wColor = Color(w.colorHex)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SlateSurface,
                            border = BorderStroke(1.dp, if (discovered) ArcaneGold else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(wColor)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(w.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    }
                                    Text(w.tag.uppercase(), style = MaterialTheme.typography.labelSmall, color = wColor)
                                }
                                Text(w.description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (discovered) ArcaneGold.copy(alpha = 0.16f) else SlateSurfaceElevated
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "EVOLUTION: ${w.evolvedName}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (discovered) ArcaneGold else ElectricCyan
                                            )
                                            Text(
                                                text = "Lv.5 ${w.name} + ${passive.name}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkSecondary
                                            )
                                        }
                                        if (discovered) {
                                            Icon(Icons.Filled.AutoAwesome, contentDescription = "Discovered", tint = ArcaneGold, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Passives
                    items(GameCatalog.passives) { p ->
                        val pColor = Color(p.colorHex)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SlateSurface,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(pColor.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(p.name.take(2).uppercase(), style = MaterialTheme.typography.labelMedium, color = pColor)
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    Text(p.effectSummary, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                                Text(p.perLevelText, style = MaterialTheme.typography.labelSmall, color = pColor)
                            }
                        }
                    }
                }

                2 -> {
                    // Bestiary: 25 Enemies + 10 Bosses
                    items(BestiaryCatalog.allEntries) { entry ->
                        val slain = uiState.profile.enemyKillsById[entry.id] ?: 0
                        val isBoss = entry.enemyClass == EnemyClass.MINI_BOSS || entry.enemyClass == EnemyClass.FINAL_BOSS
                        val accent = Color(entry.colorHex)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isBoss) CrimsonDanger.copy(alpha = 0.10f) else SlateSurface,
                            border = BorderStroke(1.dp, if (isBoss) ArcaneGold.copy(alpha = 0.55f) else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(accent)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(entry.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isBoss) ArcaneGold.copy(alpha = 0.22f) else SlateSurfaceElevated
                                    ) {
                                        Text(
                                            text = entry.enemyClass.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isBoss) ArcaneGold else ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(entry.lore, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "HP ${entry.maxHp.toInt()} · DMG ${entry.damage.toInt()} · SPD ${entry.speed.toInt()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                    Text("Slain: $slain", style = MaterialTheme.typography.labelSmall, color = ArcaneGold)
                                }
                                if (entry.bossPhases.isNotEmpty()) {
                                    Text(
                                        text = "Phases: ${entry.bossPhases.joinToString(" → ")}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrimsonDanger
                                    )
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Achievements
                    items(GameCatalog.achievements) { ach ->
                        val progress = achievementService.getProgress(uiState.profile, ach)
                        val unlocked = achievementService.isUnlocked(uiState.profile, ach)
                        val claimed = achievementService.isClaimed(uiState.profile, ach)
                        val ratio = (progress.toFloat() / ach.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = SlateSurface,
                            border = BorderStroke(1.dp, if (unlocked && !claimed) ArcaneGold else SlateBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ach.title, style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                        Text(ach.description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    when {
                                        claimed -> Icon(Icons.Filled.CheckCircle, contentDescription = "Claimed", tint = EmeraldHealth)
                                        unlocked -> Button(
                                            onClick = { onClaimAchievement(ach) },
                                            colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            modifier = Modifier.testTag("claim_${ach.id}")
                                        ) {
                                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("+${ach.rewardCoins}", style = MaterialTheme.typography.labelMedium)
                                        }
                                        else -> Text("+${ach.rewardCoins}c", style = MaterialTheme.typography.labelMedium, color = ArcaneGold)
                                    }
                                }
                                LinearProgressIndicator(
                                    progress = { ratio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp)),
                                    color = if (unlocked) EmeraldHealth else ElectricCyan,
                                    trackColor = SlateSurfaceElevated
                                )
                                Text(
                                    text = "${progress.coerceAtMost(ach.targetValue)} / ${ach.targetValue}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }

                4 -> {
                    // Local Records / Offline Leaderboard
                    if (uiState.profile.bestRecords.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SlateSurface,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(40.dp))
                                    Spacer(Modifier.height(10.dp))
                                    Text("No Recorded Runs Yet", style = MaterialTheme.typography.titleMedium, color = InkPrimary)
                                    Text("Complete any arena run to register your offline personal bests!", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                }
                            }
                        }
                    } else {
                        items(uiState.profile.bestRecords) { rec ->
                            val world = GameCatalog.worldByName(rec.worldId)
                            val hero = GameCatalog.characterByName(rec.characterId)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = SlateSurface,
                                border = BorderStroke(1.dp, if (rec.victory) EmeraldHealth.copy(alpha = 0.6f) else SlateBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${if (rec.victory) "VICTORY" else "DEFEAT"} · ${rec.modeName}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (rec.victory) EmeraldHealth else CrimsonDanger
                                        )
                                        Text("${hero.name} · ${world.name}", style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                                        Text(
                                            text = "Time ${formatTimer(rec.durationSec)} · Lv.${rec.levelReached}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = InkSecondary
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("${rec.kills} Kills", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                                        Text("+${rec.coinsEarned} Coins", style = MaterialTheme.typography.labelSmall, color = ArcaneGold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
