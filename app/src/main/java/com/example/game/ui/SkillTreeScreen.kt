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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.data.ArmorDefinition
import com.example.game.data.GameCatalog
import com.example.game.data.PermanentUpgradeDefinition
import com.example.game.data.PermanentUpgradeId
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

private val CORE_UPGRADE_IDS = setOf(
    PermanentUpgradeId.VITALITY,
    PermanentUpgradeId.ARMOR,
    PermanentUpgradeId.MIGHT
)

@Composable
fun SkillTreeScreen(
    uiState: GameUiState,
    onBack: () -> Unit,
    onBuyOrEquipArmor: (ArmorDefinition) -> Unit,
    onBuyUpgrade: (PermanentUpgradeDefinition) -> Unit,
    onRefundAll: () -> Unit
) {
    BackHandler(onBack = onBack)

    val profile = uiState.profile
    val selectedHero = GameCatalog.characterById(uiState.selectedCharacter)
    val equippedArmor = GameCatalog.armorByName(profile.equippedArmor)
    val vitRanks = profile.permanentUpgrades[PermanentUpgradeId.VITALITY.name] ?: 0
    val armRanks = profile.permanentUpgrades[PermanentUpgradeId.ARMOR.name] ?: 0
    val mightRanks = profile.permanentUpgrades[PermanentUpgradeId.MIGHT.name] ?: 0

    // Exact live starting stats that the player will enter combat with!
    val liveStartHp = (selectedHero.baseHp + vitRanks * 25f + equippedArmor.bonusMaxHp).toInt()
    val liveStartArmor = (selectedHero.armor + armRanks * 2f + equippedArmor.bonusArmor).toInt()
    val liveDmgBonusPct = ((mightRanks * 10) + (equippedArmor.bonusDamagePct * 100f).toInt())

    val totalRanks = profile.permanentUpgrades.values.sum()
    val coreUpgrades = GameCatalog.permanentUpgrades.filter { it.id in CORE_UPGRADE_IDS }
    val minorPerks = GameCatalog.permanentUpgrades.filter { it.id !in CORE_UPGRADE_IDS }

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
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("skill_tree_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back_nav),
                    tint = InkPrimary
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ARMORY & SHOP",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = ArcaneGold
                )
                Text(
                    text = "आर्मर, HP र शक्ति अपग्रेड गर!",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary
                )
            }
            CoinPill(coins = profile.totalCoins)
        }

        // LIVE HERO POWER STRIP — Immediately proves HP & Armor upgrades work!
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SlateSurface,
            border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.65f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LiveStatBadge(
                    icon = Icons.Filled.Favorite,
                    label = "START HP",
                    value = "$liveStartHp",
                    tint = EmeraldHealth
                )
                LiveStatBadge(
                    icon = Icons.Filled.Shield,
                    label = "ARMOR",
                    value = "+$liveStartArmor",
                    tint = ElectricCyan
                )
                LiveStatBadge(
                    icon = Icons.Filled.Whatshot,
                    label = "DAMAGE",
                    value = "+$liveDmgBonusPct%",
                    tint = ArcaneGold
                )
                OutlinedButton(
                    onClick = onRefundAll,
                    enabled = totalRanks > 0,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("refund_all_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Refund upgrades", modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // SECTION 1 (HIGHLIGHTED): ARMOR SUITS SHOP
            item {
                SectionTitle(
                    title = "★ ARMOR SUITS (आर्मर पसल)",
                    trailing = "${profile.ownedArmors.size}/${GameCatalog.armors.size} Owned"
                )
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(GameCatalog.armors) { armor ->
                        val owned = armor.id.name in profile.ownedArmors
                        val equipped = profile.equippedArmor == armor.id.name
                        val canAfford = profile.totalCoins >= armor.cost
                        ArmorShopCard(
                            armor = armor,
                            owned = owned,
                            equipped = equipped,
                            canAfford = canAfford,
                            onClick = { onBuyOrEquipArmor(armor) }
                        )
                    }
                }
            }

            // SECTION 2 (HIGHLIGHTED): ESSENTIAL COMBAT UPGRADES (HP, Armor, Damage)
            item {
                SectionTitle(
                    title = "★ CORE POWER (मुख्य अपग्रेड)",
                    trailing = "Tap to Upgrade"
                )
            }
            items(coreUpgrades) { def ->
                val currentRank = profile.permanentUpgrades[def.id.name] ?: 0
                val isMax = currentRank >= def.maxRank
                val nextCost = GameCatalog.upgradeCost(def, currentRank)
                val canAfford = profile.totalCoins >= nextCost && !isMax
                HighlightedCoreUpgradeCard(
                    def = def,
                    currentRank = currentRank,
                    isMax = isMax,
                    nextCost = nextCost,
                    canAfford = canAfford,
                    onClick = { onBuyUpgrade(def) }
                )
            }

            // SECTION 3 (COMPACT / SMALLER): BONUS SECONDARY PERKS
            item {
                Spacer(Modifier.height(4.dp))
                SectionTitle(
                    title = "BONUS PERKS (साना सुविधाहरू)",
                    trailing = "Optional"
                )
            }
            items(minorPerks.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { def ->
                        val currentRank = profile.permanentUpgrades[def.id.name] ?: 0
                        val isMax = currentRank >= def.maxRank
                        val nextCost = GameCatalog.upgradeCost(def, currentRank)
                        val canAfford = profile.totalCoins >= nextCost && !isMax
                        CompactPerkCard(
                            def = def,
                            currentRank = currentRank,
                            isMax = isMax,
                            nextCost = nextCost,
                            canAfford = canAfford,
                            onClick = { onBuyUpgrade(def) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStatBadge(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = InkSecondary)
            Text(value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = tint)
        }
    }
}

@Composable
private fun ArmorShopCard(
    armor: ArmorDefinition,
    owned: Boolean,
    equipped: Boolean,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(armor.colorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = when {
            equipped -> accent.copy(alpha = 0.22f)
            owned -> SlateSurfaceElevated
            else -> SlateSurface
        },
        border = BorderStroke(
            width = if (equipped) 2.5.dp else if (canAfford && !owned) 1.8.dp else 1.dp,
            color = when {
                equipped -> ArcaneGold
                canAfford && !owned -> accent
                owned -> EmeraldHealth.copy(alpha = 0.65f)
                else -> SlateBorder
            }
        ),
        modifier = Modifier
            .width(196.dp)
            .testTag("armor_${armor.id.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.24f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.Shield, contentDescription = armor.name, tint = accent, modifier = Modifier.size(22.dp))
                }
                if (equipped) {
                    Surface(shape = RoundedCornerShape(8.dp), color = EmeraldHealth) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = AbyssBlack, modifier = Modifier.size(12.dp))
                            Text("EQUIPPED", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp), color = AbyssBlack)
                        }
                    }
                } else if (owned) {
                    Surface(shape = RoundedCornerShape(8.dp), color = ElectricCyan) {
                        Text(
                            text = "EQUIP",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                            color = AbyssBlack,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (canAfford) ArcaneGold else SlateSurfaceElevated
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = if (canAfford) AbyssBlack else ArcaneGold,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "BUY ${armor.cost}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                color = if (canAfford) AbyssBlack else InkSecondary
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = armor.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = armor.subtitleNepali,
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    maxLines = 1
                )
            }

            // Bold Stat Bonus Chips
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                if (armor.bonusMaxHp > 0f) {
                    StatChip("+${armor.bonusMaxHp.toInt()} HP", EmeraldHealth)
                }
                if (armor.bonusArmor > 0f) {
                    StatChip("+${armor.bonusArmor.toInt()} ARM", ElectricCyan)
                }
                if (armor.bonusDamagePct > 0f) {
                    StatChip("+${(armor.bonusDamagePct * 100).toInt()}% DMG", ArcaneGold)
                }
                if (armor.bonusMaxHp <= 0f && armor.bonusArmor <= 0f) {
                    StatChip("Starter", InkSecondary)
                }
            }
        }
    }
}

@Composable
private fun StatChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
            color = color,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

/**
 * Prominent full-width card for essential upgrades: Max HP (Vitality), Armor Plating, Might Damage!
 */
@Composable
private fun HighlightedCoreUpgradeCard(
    def: PermanentUpgradeDefinition,
    currentRank: Int,
    isMax: Boolean,
    nextCost: Int,
    canAfford: Boolean,
    onClick: () -> Unit
) {
    val accent = Color(def.colorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (currentRank > 0) accent.copy(alpha = 0.14f) else SlateSurface,
        border = BorderStroke(
            width = if (isMax) 2.dp else if (canAfford) 1.8.dp else 1.dp,
            color = when {
                isMax -> ArcaneGold
                canAfford -> accent
                else -> SlateBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("skill_${def.id.name.lowercase()}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (def.id) {
                        PermanentUpgradeId.VITALITY -> Icons.Filled.Favorite
                        PermanentUpgradeId.ARMOR -> Icons.Filled.Shield
                        else -> Icons.Filled.Whatshot
                    },
                    contentDescription = def.name,
                    tint = accent,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = def.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = InkPrimary
                    )
                    StatChip(def.bonusPerRankLabel, accent)
                }
                Text(
                    text = def.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (r in 1..def.maxRank) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (r <= currentRank) accent else SlateSurfaceElevated)
                        )
                    }
                }
            }

            if (isMax) {
                Surface(shape = RoundedCornerShape(10.dp), color = EmeraldHealth.copy(alpha = 0.2f)) {
                    Text(
                        text = "MAX",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = EmeraldHealth,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (canAfford) ArcaneGold else SlateSurfaceElevated
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = if (canAfford) AbyssBlack else ArcaneGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "$nextCost",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (canAfford) AbyssBlack else InkSecondary
                            )
                        }
                        Text(
                            text = "Lv $currentRank/${def.maxRank}",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                            color = if (canAfford) AbyssBlack.copy(alpha = 0.8f) else InkSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Smaller, compact 2-column tile for secondary convenience perks (Magnet, Luck, Greed, etc.).
 */
@Composable
private fun CompactPerkCard(
    def: PermanentUpgradeDefinition,
    currentRank: Int,
    isMax: Boolean,
    nextCost: Int,
    canAfford: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(def.colorHex)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (currentRank > 0) accent.copy(alpha = 0.10f) else SlateSurface.copy(alpha = 0.82f),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                isMax -> ArcaneGold
                canAfford -> accent.copy(alpha = 0.6f)
                else -> SlateBorder.copy(alpha = 0.6f)
            }
        ),
        modifier = modifier.testTag("skill_${def.id.name.lowercase()}")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = def.name,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = def.bonusPerRankLabel,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                    color = accent
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lv $currentRank/${def.maxRank}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    color = InkSecondary
                )
                if (isMax) {
                    Text("MAX", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold), color = EmeraldHealth)
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (canAfford) ArcaneGold else SlateSurfaceElevated
                    ) {
                        Text(
                            text = "🪙 $nextCost",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                            color = if (canAfford) AbyssBlack else InkSecondary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
