package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.data.BestiaryCatalog
import com.example.game.data.ChallengeModifier
import com.example.game.data.CharacterDefinition
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.data.PermanentUpgradeId
import com.example.game.data.PlayerProfile
import com.example.game.data.RunPace
import com.example.game.data.WorldDefinition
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

/**
 * Progressive mode unlock rule: Story Campaign is always first and open;
 * extra modes unlock cleanly as players progress so new players are never overwhelmed.
 */
fun isModeUnlocked(mode: GameMode, profile: PlayerProfile): Boolean = when (mode) {
    GameMode.STORY_CAMPAIGN -> true
    GameMode.TRAINING -> profile.totalRuns >= 1
    GameMode.SURVIVAL -> profile.totalRuns >= 1 || profile.totalVictories >= 1
    GameMode.BOSS_RUSH -> profile.totalBossesDefeated >= 1 || profile.totalVictories >= 1
    GameMode.ENDLESS -> profile.totalVictories >= 1
    GameMode.CHALLENGE -> profile.totalVictories >= 2 || profile.unlockedWorlds.size >= 3
}

fun modeUnlockRequirement(mode: GameMode): String = when (mode) {
    GameMode.STORY_CAMPAIGN -> "Unlocked"
    GameMode.TRAINING -> "Complete 1 run to unlock"
    GameMode.SURVIVAL -> "Play 1 Story mission to unlock"
    GameMode.BOSS_RUSH -> "Defeat 1 Boss to unlock"
    GameMode.ENDLESS -> "Win 1 Story Chapter to unlock"
    GameMode.CHALLENGE -> "Win 2 Story Chapters to unlock"
}

@Composable
fun PreRunSetupScreen(
    uiState: GameUiState,
    onBack: () -> Unit,
    onOpenShop: () -> Unit = {},
    onSelectMode: (GameMode) -> Unit,
    onSelectPace: (RunPace) -> Unit,
    onSelectChallenge: (ChallengeModifier) -> Unit,
    onSelectCharacter: (CharacterDefinition) -> Unit,
    onUnlockCharacter: (CharacterDefinition) -> Unit,
    onSelectWorld: (WorldDefinition) -> Unit,
    onUnlockWorld: (WorldDefinition) -> Unit,
    onLaunchRun: () -> Unit
) {
    BackHandler(onBack = onBack)

    val selectedHero = GameCatalog.characterById(uiState.selectedCharacter)
    val selectedWorld = GameCatalog.worldById(uiState.selectedWorld)
    val finalBoss = BestiaryCatalog.getById(selectedWorld.finalBossId)
    val worldAccent = Color(selectedWorld.accentColorHex)
    val equippedArmor = GameCatalog.armorByName(uiState.profile.equippedArmor)
    val bonusMaxHp = ((uiState.profile.permanentUpgrades[PermanentUpgradeId.VITALITY.name] ?: 0) * 25f) + equippedArmor.bonusMaxHp
    val bonusArmor = ((uiState.profile.permanentUpgrades[PermanentUpgradeId.ARMOR.name] ?: 0) * 2f) + equippedArmor.bonusArmor

    // Keep extra modes neatly tucked in an expandable tray so Story Campaign stays front & center!
    var showExtraModes by remember { mutableStateOf(uiState.selectedMode != GameMode.STORY_CAMPAIGN) }
    val unlockedExtraCount = GameMode.entries.count { it != GameMode.STORY_CAMPAIGN && isModeUnlocked(it, uiState.profile) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(ObsidianBg, AbyssBlack)))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            // Spacious Top Header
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
                        .testTag("setup_back_button")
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
                        text = if (uiState.selectedMode == GameMode.STORY_CAMPAIGN) "STORY CAMPAIGN" else uiState.selectedMode.displayName.uppercase(),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = ArcaneGold
                    )
                    Text(
                        text = "Pick your Chapter & Hero, then enter combat",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                }
                CoinPill(coins = uiState.profile.totalCoins, onClick = onOpenShop)
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 112.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // 1. Active Story Chapter Spotlight Card (Big, Bold & Uncluttered!)
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = SlateSurface,
                        border = BorderStroke(2.dp, worldAccent.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(selectedWorld.groundColorHex),
                                    border = BorderStroke(1.5.dp, worldAccent),
                                    modifier = Modifier.size(64.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "0${selectedWorld.index}",
                                            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                                            color = worldAccent
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = worldAccent.copy(alpha = 0.2f)
                                    ) {
                                        Text(
                                            text = selectedWorld.difficultyLabel.uppercase(),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = worldAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = selectedWorld.name,
                                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                                        color = InkPrimary
                                    )
                                }
                            }

                            Text(
                                text = selectedWorld.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkPrimary.copy(alpha = 0.9f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = worldAccent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(selectedWorld.hazardName, style = MaterialTheme.typography.labelLarge, color = worldAccent)
                                }
                                Text(
                                    text = "Boss: ${finalBoss.name}",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ArcaneGold
                                )
                            }

                            // Session Length Selector (Quick / Standard / Classic)
                            if (uiState.selectedMode in listOf(GameMode.STORY_CAMPAIGN, GameMode.SURVIVAL, GameMode.CHALLENGE)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RunPace.entries.forEach { pace ->
                                        FilterChip(
                                            selected = uiState.selectedPace == pace,
                                            onClick = { onSelectPace(pace) },
                                            label = {
                                                Text(
                                                    text = pace.displayName,
                                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ElectricCyan.copy(alpha = 0.22f),
                                                selectedLabelColor = ElectricCyan
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Clean Horizontal Chapter Selector
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(GameCatalog.worlds) { world ->
                            val unlocked = world.id.name in uiState.profile.unlockedWorlds
                            val selected = uiState.selectedWorld == world.id
                            ChapterPillCard(
                                world = world,
                                unlocked = unlocked,
                                selected = selected,
                                canAfford = uiState.profile.totalCoins >= world.unlockCost,
                                onClick = {
                                    if (unlocked) onSelectWorld(world) else onUnlockWorld(world)
                                }
                            )
                        }
                    }
                }

                // 2. Choose Your Hero (Large Spotlight Cards, Clean 2-Line Identity)
                item {
                    SectionTitle("YOUR HERO", "${uiState.profile.unlockedCharacters.size}/8 Unlocked")
                    Spacer(Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(GameCatalog.characters) { hero ->
                            val unlocked = hero.id.name in uiState.profile.unlockedCharacters
                            val selected = uiState.selectedCharacter == hero.id
                            HeroSpotlightCard(
                                hero = hero,
                                effectiveMaxHp = (hero.baseHp + bonusMaxHp).toInt(),
                                unlocked = unlocked,
                                selected = selected,
                                canAfford = uiState.profile.totalCoins >= hero.unlockCost,
                                onClick = {
                                    if (unlocked) onSelectCharacter(hero) else onUnlockCharacter(hero)
                                }
                            )
                        }
                    }
                }

                // 3. Progressive Extra Modes Expandable Tray (Keeps Story Campaign First!)
                item {
                    Surface(
                        onClick = { showExtraModes = !showExtraModes },
                        shape = RoundedCornerShape(18.dp),
                        color = SlateSurface,
                        border = BorderStroke(1.2.dp, SlateBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("toggle_extra_modes_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Icon(Icons.Filled.SportsEsports, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
                                Column {
                                    Text(
                                        text = "Extra Modes",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "$unlockedExtraCount/5 unlocked · ${uiState.selectedMode.displayName} active",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (showExtraModes) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = InkPrimary
                            )
                        }
                    }

                    AnimatedVisibility(visible = showExtraModes) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            GameMode.entries.forEach { mode ->
                                val unlocked = isModeUnlocked(mode, uiState.profile)
                                val selected = uiState.selectedMode == mode
                                Surface(
                                    onClick = { if (unlocked) onSelectMode(mode) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (selected) ArcaneGold.copy(alpha = 0.16f) else SlateSurfaceElevated,
                                    border = BorderStroke(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) ArcaneGold else SlateBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("mode_${mode.name.lowercase()}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = mode.displayName,
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                                color = if (!unlocked) InkSecondary else if (selected) ArcaneGold else InkPrimary
                                            )
                                            Text(
                                                text = if (unlocked) mode.subtitle else modeUnlockRequirement(mode),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (unlocked) InkSecondary else ArcaneGold.copy(alpha = 0.85f)
                                            )
                                        }
                                        if (!unlocked) {
                                            Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = InkSecondary, modifier = Modifier.size(22.dp))
                                        } else if (selected) {
                                            Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = ArcaneGold, modifier = Modifier.size(24.dp))
                                        }
                                    }
                                }
                            }

                            if (uiState.selectedMode == GameMode.CHALLENGE) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = CrimsonDanger.copy(alpha = 0.12f),
                                    border = BorderStroke(1.2.dp, CrimsonDanger.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("CHALLENGE MUTATOR (2x COINS)", style = MaterialTheme.typography.labelLarge, color = CrimsonDanger)
                                        Spacer(Modifier.height(8.dp))
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(ChallengeModifier.entries) { mod ->
                                                FilterChip(
                                                    selected = uiState.selectedChallenge == mod,
                                                    onClick = { onSelectChallenge(mod) },
                                                    label = { Text(mod.displayName, style = MaterialTheme.typography.labelMedium) }
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Text(uiState.selectedChallenge.description, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bold Fixed Bottom Launch Bar
        Surface(
            color = AbyssBlack.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.7f)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${selectedHero.name} · HP ${(selectedHero.baseHp + bonusMaxHp).toInt()} · ARM ${(selectedHero.armor + bonusArmor).toInt()}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = "${selectedWorld.name} · ${equippedArmor.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = worldAccent,
                        maxLines = 1
                    )
                }
                Button(
                    onClick = onLaunchRun,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ArcaneGold,
                        contentColor = AbyssBlack
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("launch_run_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(26.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "START MISSION",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun ChapterPillCard(
    world: WorldDefinition,
    unlocked: Boolean,
    selected: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(world.accentColorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accent.copy(alpha = 0.2f) else SlateSurface,
        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else SlateBorder),
        modifier = Modifier
            .width(156.dp)
            .testTag("world_${world.id.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CH 0${world.index}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = accent
                )
                if (!unlocked) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = if (canAfford) ArcaneGold else SlateSurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.Lock,
                                contentDescription = "Unlock",
                                tint = if (canAfford) AbyssBlack else ArcaneGold,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = if (canAfford) "UNLOCK ${world.unlockCost}" else "${world.unlockCost}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (canAfford) AbyssBlack else ArcaneGold
                            )
                        }
                    }
                } else if (selected) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = world.name,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = if (unlocked) InkPrimary else InkSecondary,
                maxLines = 1
            )
            Text(
                text = world.difficultyLabel,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary
            )
        }
    }
}

@Composable
private fun HeroSpotlightCard(
    hero: CharacterDefinition,
    effectiveMaxHp: Int,
    unlocked: Boolean,
    selected: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val heroColor = Color(hero.primaryColorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = if (selected) heroColor.copy(alpha = 0.20f) else SlateSurface,
        border = BorderStroke(
            width = if (selected) 2.5.dp else if (!unlocked && canAfford) 1.8.dp else 1.2.dp,
            color = if (selected) heroColor else if (!unlocked && canAfford) ArcaneGold else SlateBorder
        ),
        modifier = Modifier
            .width(172.dp)
            .testTag("hero_${hero.id.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(heroColor.copy(alpha = if (unlocked) 0.28f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                if (unlocked) {
                    Image(
                        painter = painterResource(id = R.drawable.icon_nepali_hero_bold_1796410247642),
                        contentDescription = hero.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                    )
                } else {
                    Icon(Icons.Filled.Lock, contentDescription = "Locked", tint = if (canAfford) ArcaneGold else InkSecondary, modifier = Modifier.size(26.dp))
                }
            }
            Text(
                text = hero.name,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = if (unlocked) InkPrimary else InkSecondary,
                maxLines = 1
            )
            Text(
                text = GameCatalog.weaponById(hero.startingWeapon).name,
                style = MaterialTheme.typography.labelMedium,
                color = heroColor,
                maxLines = 1
            )
            Text(
                text = "HP $effectiveMaxHp · ${hero.specialName}",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = EmeraldHealth,
                maxLines = 1
            )
            if (!unlocked) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (canAfford) ArcaneGold else SlateSurfaceElevated
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = if (canAfford) AbyssBlack else ArcaneGold,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (canAfford) "UNLOCK ${hero.unlockCost}" else "${hero.unlockCost}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (canAfford) AbyssBlack else ArcaneGold
                        )
                    }
                }
            } else if (selected) {
                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldHealth.copy(alpha = 0.2f)) {
                    Text(
                        text = "READY",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = EmeraldHealth,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun SectionTitle(title: String, trailing: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = ArcaneGold)
        Text(trailing, style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
    }
}

@Composable
fun CoinPill(
    coins: Int,
    onClick: (() -> Unit)? = null
) {
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(22.dp),
            color = SlateSurface,
            border = BorderStroke(1.5.dp, ArcaneGold.copy(alpha = 0.8f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = "Open Armory Shop", tint = ArcaneGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("$coins", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ArcaneGold)
            }
        }
    } else {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = SlateSurface,
            border = BorderStroke(1.5.dp, ArcaneGold.copy(alpha = 0.6f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(5.dp))
                Text("$coins", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = ArcaneGold)
            }
        }
    }
}
