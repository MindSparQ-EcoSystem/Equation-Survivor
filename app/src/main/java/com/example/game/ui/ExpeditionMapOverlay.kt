package com.example.game.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Castle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.data.ArmorId
import com.example.game.data.GameCatalog
import com.example.game.engine.AllyKind
import com.example.game.engine.ClanArmySystem
import com.example.game.engine.EngineHudSnapshot
import com.example.game.engine.StageBiome
import com.example.game.engine.SurvivalEngine
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import com.example.ui.theme.SlateSurfaceElevated
import kotlin.math.max

/**
 * Pro Clash / Castle-Clan style Interactive War Map & Clan Barracks Overlay:
 * - 5-Stronghold Expedition Campaign Trail (Cleared / Active / Locked Castles)
 * - Live Stage Tactical Battlefield Radar showing Hero, Clan Army, Boss, Enemies & Castle Gate
 * - One-Tap Clan Army Barracks (Deploy War Clone / Royal Archer / Iron Titan + Rally Cry)
 * - Live Armor Design-Shot Switcher so clicking Armor shoots different geometric bullet bursts!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExpeditionMapOverlay(
    engine: SurvivalEngine,
    hud: EngineHudSnapshot,
    ownedArmors: List<String>,
    onRecruitUnit: (AllyKind) -> Unit,
    onRallyArmy: () -> Unit,
    onSelectArmor: (ArmorId) -> Unit,
    onBuyArmorUpgrade: () -> Unit,
    onClose: () -> Unit
) {
    val blockTap = remember { MutableInteractionSource() }
    val dest = engine.destinationDirector

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.72f))
            .clickable(interactionSource = blockTap, indication = null, onClick = onClose)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0D1528).copy(alpha = 0.97f),
            border = BorderStroke(1.8.dp, ArcaneGold),
            shadowElevation = 14.dp,
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .testTag("expedition_war_map_overlay")
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header: Clan Rank + Coins + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.Map, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "WAR MAP & CLAN COMMAND",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = ArcaneGold
                            )
                            Text(
                                text = "CLAN RANK: ${hud.clanRankTitle} · Army ${hud.clanArmyCount}/${hud.clanArmyMax}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ArcaneGold.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, ArcaneGold)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "${hud.spendableCoins}",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ArcaneGold
                                )
                            }
                        }
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("close_war_map_button")
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Close War Map", tint = InkPrimary)
                        }
                    }
                }

                // 1. 5-Stage Castle Campaign Route Strip (Clash/Expedition Trail)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.dp, SlateBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "EXPEDITION STRONGHOLDS (किला अभियान)",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = InkSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            for (st in 1..5) {
                                val biome = StageBiome.forStage(st)
                                val cleared = st < hud.stageNumber
                                val current = st == hud.stageNumber
                                val nodeColor = when {
                                    cleared -> EmeraldHealth
                                    current -> ArcaneGold
                                    else -> SlateBorder
                                }
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = nodeColor.copy(alpha = if (current) 0.28f else 0.16f),
                                        border = BorderStroke(if (current) 2.dp else 1.2.dp, nodeColor),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = when {
                                                    cleared -> Icons.Filled.CheckCircle
                                                    current -> Icons.Filled.Castle
                                                    else -> Icons.Filled.Lock
                                                },
                                                contentDescription = biome.titleEn,
                                                tint = nodeColor,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "R$st",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (current) ArcaneGold else if (cleared) EmeraldHealth else InkSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Live Stage Tactical Battlefield Map Canvas (Start -> Hero -> Castle Gate)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AbyssBlack,
                    border = BorderStroke(1.4.dp, if (hud.destinationUnlocked) EmeraldHealth else ElectricCyan.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ROUND ${hud.stageNumber}: ${hud.stageBiomeNepali}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkPrimary
                            )
                            Text(
                                text = if (hud.destinationUnlocked) "🏰 GATE OPEN (${hud.destinationDistanceMeters}m)" else "🔒 GATE LOCKED (${hud.destinationDistanceMeters}m)",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (hud.destinationUnlocked) EmeraldHealth else ArcaneGold
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(138.dp)
                        ) {
                            val minX = minOf(dest.stageOriginX, dest.destX, engine.playerX) - 240f
                            val maxX = maxOf(dest.stageOriginX, dest.destX, engine.playerX) + 240f
                            val minY = minOf(dest.stageOriginY, dest.destY, engine.playerY) - 240f
                            val maxY = maxOf(dest.stageOriginY, dest.destY, engine.playerY) + 240f
                            val spanX = max(480f, maxX - minX)
                            val spanY = max(320f, maxY - minY)

                            fun toMap(wx: Float, wy: Float): Offset {
                                val nx = ((wx - minX) / spanX).coerceIn(0.06f, 0.94f)
                                val ny = ((wy - minY) / spanY).coerceIn(0.08f, 0.92f)
                                return Offset(nx * size.width, ny * size.height)
                            }

                            // Grid lines
                            for (g in 1..3) {
                                val gx = size.width * g / 4f
                                drawLine(SlateBorder.copy(alpha = 0.35f), Offset(gx, 0f), Offset(gx, size.height), 1f)
                                val gy = size.height * g / 4f
                                drawLine(SlateBorder.copy(alpha = 0.35f), Offset(0f, gy), Offset(size.width, gy), 1f)
                            }

                            val startPt = toMap(dest.stageOriginX, dest.stageOriginY)
                            val heroPt = toMap(engine.playerX, engine.playerY)
                            val gatePt = toMap(dest.destX, dest.destY)

                            // Dashed Road from Start Camp -> Castle Gate + Live Line Hero -> Gate
                            drawLine(
                                color = SlateBorder.copy(alpha = 0.7f),
                                start = startPt,
                                end = gatePt,
                                strokeWidth = 3f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                            )
                            drawLine(
                                color = if (hud.destinationUnlocked) EmeraldHealth else ArcaneGold,
                                start = heroPt,
                                end = gatePt,
                                strokeWidth = 2.6f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                            )

                            // Enemies & Big Killer Boss
                            for (e in engine.enemies) {
                                if (!e.active) continue
                                val ep = toMap(e.x, e.y)
                                if (e.isStageBigKiller || e.isFinalBoss || e.isMiniBoss) {
                                    drawCircle(CrimsonDanger.copy(alpha = 0.32f), 11f, ep)
                                    drawCircle(CrimsonDanger, 6.2f, ep)
                                    drawCircle(ArcaneGold, 2.5f, ep)
                                } else {
                                    drawCircle(CrimsonDanger.copy(alpha = 0.75f), 2.5f, ep)
                                }
                            }

                            // Clan Army Units (Cyan/Gold dots!)
                            for (u in engine.clanArmy.units) {
                                if (!u.active) continue
                                val up = toMap(u.x, u.y)
                                drawCircle(Color(u.kind.accentColorHex), 4.5f, up)
                                drawCircle(Color.White, 1.8f, up)
                            }

                            // Co-op Partner
                            if (engine.coopActive) {
                                val pp = toMap(engine.coopPartnerX, engine.coopPartnerY)
                                drawCircle(ElectricCyan.copy(alpha = 0.45f), 8f, pp)
                                drawCircle(Color.White, 4.2f, pp)
                            }

                            // Start Flag
                            drawCircle(InkSecondary, 4.5f, startPt)

                            // Castle Gate Destination Icon
                            val gateColor = if (hud.destinationUnlocked) EmeraldHealth else Color(0xFFF59E0B)
                            drawCircle(gateColor.copy(alpha = 0.28f), 14f, gatePt)
                            drawCircle(gateColor, 8.5f, gatePt, style = Stroke(3f))
                            drawCircle(ArcaneGold, 4f, gatePt)

                            // Hero Marker
                            drawCircle(ElectricCyan.copy(alpha = 0.35f), 10f, heroPt)
                            drawCircle(ElectricCyan, 5.5f, heroPt)
                            drawCircle(Color.White, 2.2f, heroPt)
                        }

                        // Compact Objective Checklist
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Boss: ${if (hud.stageBigKillerDefeated) "✓" else "ALIVE"}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (hud.stageBigKillerDefeated) EmeraldHealth else CrimsonDanger
                            )
                            Text(
                                text = "Kills: ${hud.stageKillsProgress}/${hud.stageKillsRequired}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (hud.stageKillsProgress >= hud.stageKillsRequired) EmeraldHealth else ArcaneGold
                            )
                            Text(
                                text = "Coins: ${hud.stageCoinsProgress}/${hud.stageCoinsRequired}",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (hud.stageCoinsProgress >= hud.stageCoinsRequired) EmeraldHealth else ArcaneGold
                            )
                        }
                    }
                }

                // 3. CLAN ARMY BARRACKS (Deploy War Clone / Royal Archer / Iron Titan!)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Groups, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "CLAN ARMY BARRACKS (${hud.clanArmyCount}/${ClanArmySystem.MAX_ALLIES})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ElectricCyan
                                )
                            }
                            if (hud.clanArmyCount > 0) {
                                Surface(
                                    onClick = onRallyArmy,
                                    shape = RoundedCornerShape(8.dp),
                                    color = ArcaneGold.copy(alpha = 0.22f),
                                    border = BorderStroke(1.dp, ArcaneGold),
                                    modifier = Modifier.testTag("map_rally_army_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Filled.Flag, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "RALLY HEAL",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = ArcaneGold
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            AllyKind.entries.forEach { kind ->
                                val canAfford = hud.spendableCoins >= kind.coinCost && hud.clanArmyCount < ClanArmySystem.MAX_ALLIES
                                val accent = Color(kind.accentColorHex)
                                Surface(
                                    onClick = { onRecruitUnit(kind) },
                                    enabled = canAfford,
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (canAfford) accent.copy(alpha = 0.16f) else SlateSurfaceElevated,
                                    border = BorderStroke(1.3.dp, if (canAfford) accent else SlateBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("recruit_${kind.name.lowercase()}_button")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = kind.shortLabel,
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (canAfford) accent else InkSecondary,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = kind.nepaliName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${kind.coinCost}c",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (canAfford) ArcaneGold else InkSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. ACTIVE ARMOR DESIGN-SHOT SWITCHER (Tap unlocked armor to change bullet design!)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SlateSurface,
                    border = BorderStroke(1.2.dp, ArcaneGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Filled.Shield, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(17.dp))
                                Text(
                                    text = "ARMOR CANNON SUITS (डिजाइन शूट)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = ArcaneGold
                                )
                            }
                            Surface(
                                onClick = onBuyArmorUpgrade,
                                enabled = hud.spendableCoins >= hud.coinShopArmorCost,
                                shape = RoundedCornerShape(8.dp),
                                color = if (hud.spendableCoins >= hud.coinShopArmorCost) ElectricCyan.copy(alpha = 0.22f) else SlateSurfaceElevated,
                                border = BorderStroke(1.dp, if (hud.spendableCoins >= hud.coinShopArmorCost) ElectricCyan else SlateBorder)
                            ) {
                                Text(
                                    text = "+ARMOR (${hud.coinShopArmorCost}c)",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (hud.spendableCoins >= hud.coinShopArmorCost) ElectricCyan else InkSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GameCatalog.armors.forEach { armor ->
                                val unlocked = armor.id == ArmorId.CLOTH_DAURA ||
                                    ownedArmors.contains(armor.id.name) ||
                                    engine.coinShopArmorBuys >= armor.id.ordinal
                                val equipped = engine.equippedArmorDef.id == armor.id
                                val ac = Color(armor.colorHex)
                                Surface(
                                    onClick = { if (unlocked) onSelectArmor(armor.id) },
                                    enabled = unlocked,
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        equipped -> ac.copy(alpha = 0.30f)
                                        unlocked -> SlateSurfaceElevated
                                        else -> AbyssBlack.copy(alpha = 0.6f)
                                    },
                                    border = BorderStroke(
                                        width = if (equipped) 2.dp else 1.dp,
                                        color = if (equipped) ac else if (unlocked) ac.copy(alpha = 0.55f) else SlateBorder
                                    )
                                ) {
                                    Text(
                                        text = if (equipped) "★ ${armor.name}" else if (unlocked) armor.name else "🔒 ${armor.name}",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (equipped) FontWeight.ExtraBold else FontWeight.SemiBold,
                                            fontSize = 10.sp
                                        ),
                                        color = if (equipped) ac else if (unlocked) InkPrimary else InkSecondary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = onClose,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldHealth, contentColor = AbyssBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("resume_from_war_map_button")
                ) {
                    Text("RETURN TO BATTLE", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                }
            }
        }
    }
}
