package com.example.game.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Games
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Upgrade
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.data.GameMode
import com.example.game.engine.AllyKind
import com.example.game.engine.ChestReward
import com.example.game.engine.ClanArmySystem
import com.example.game.engine.EngineHudSnapshot
import com.example.game.engine.RoundClearedSummary
import com.example.game.engine.RunSummary
import com.example.game.engine.UpgradeCardType
import com.example.game.engine.UpgradeChoice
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
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * AAA Animated Level-Up Power-Up Modal with:
 * - Rotating golden starburst crest & staggered spring card reveals
 * - 10-Stage Visual Progress Bar (Stage 1 -> 10) with pulsing next-stage highlight
 * - Exact Before -> After numerical bullet/damage/rate chips
 * - Complete touch isolation so taps always work instantaneously!
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LevelUpOverlay(
    level: Int,
    choices: List<UpgradeChoice>,
    rerollsLeft: Int,
    isMajorOffer: Boolean = false,
    bankedOffersCount: Int = 1,
    spendableCoins: Int = 0,
    hpCost: Int = 45,
    armorCost: Int = 55,
    weaponCost: Int = 70,
    onBuyHp: (() -> Unit)? = null,
    onBuyArmor: (() -> Unit)? = null,
    onBuyWeapon: (() -> Unit)? = null,
    onSelect: (UpgradeChoice) -> Unit,
    onReroll: () -> Unit,
    onClose: (() -> Unit)? = null
) {
    val blockInteraction = remember { MutableInteractionSource() }
    val infinite = rememberInfiniteTransition(label = "levelup_anim")
    val rayAngle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing), RepeatMode.Restart),
        label = "starburst_rot"
    )
    val pulseGlow by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(650, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "stage_pulse"
    )

    val crestScale = remember(level) { Animatable(0.55f) }
    LaunchedEffect(level) {
        crestScale.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.60f))
            .clickable(
                interactionSource = blockInteraction,
                indication = null,
                onClick = { onClose?.invoke() }
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0E172E).copy(alpha = 0.96f),
            border = BorderStroke(1.6.dp, ArcaneGold.copy(alpha = 0.9f)),
            shadowElevation = 12.dp,
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Compact Top Header Row with Title + Quick Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.graphicsLayer {
                            scaleX = crestScale.value
                            scaleY = crestScale.value
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = ArcaneGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isMajorOffer) "POWER ARMORY ($bankedOffersCount)" else "LV $level POWER UP",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = ArcaneGold
                        )
                    }
                    if (onClose != null) {
                        Surface(
                            onClick = onClose,
                            shape = RoundedCornerShape(8.dp),
                            color = SlateSurface,
                            border = BorderStroke(1.dp, SlateBorder),
                            modifier = Modifier.testTag("close_armory_button")
                        ) {
                            Text(
                                text = "✕ CLOSE",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Compact Spring-Animated Stage 1->10 Offer Rows
                choices.forEachIndexed { idx, choice ->
                    val cardAnim = remember(choice.id, level) { Animatable(0f) }
                    LaunchedEffect(choice.id, level) {
                        delay(idx * 45L)
                        cardAnim.animateTo(
                            1f,
                            spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
                        )
                    }

                    val isEvo = choice.type == UpgradeCardType.EVOLUTION
                    val accent = Color(choice.accentColorHex)
                    val emblemIcon = iconForUpgradeChoice(choice)

                    Surface(
                        onClick = { onSelect(choice) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isEvo) Color(0xFF2B200B) else SlateSurface,
                        border = BorderStroke(
                            width = if (isEvo) 2.dp else 1.4.dp,
                            color = if (isEvo) ArcaneGold else accent.copy(alpha = 0.85f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                alpha = cardAnim.value
                                translationY = (1f - cardAnim.value) * 20f
                            }
                            .testTag("upgrade_choice_$idx")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.24f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = emblemIcon,
                                        contentDescription = choice.title,
                                        tint = if (isEvo) ArcaneGold else accent,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = choice.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (isEvo) ArcaneGold else InkPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            onClick = { onSelect(choice) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isEvo) ArcaneGold else accent,
                                            modifier = Modifier.testTag("upgrade_confirm_$idx")
                                        ) {
                                            Text(
                                                text = if (isEvo) "EVOLVE!" else "UP S${choice.nextStage}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = AbyssBlack,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }

                                    StageTenMeter(
                                        currentStage = choice.currentStage,
                                        nextStage = choice.nextStage,
                                        maxStage = choice.maxStage,
                                        accent = if (isEvo) ArcaneGold else accent,
                                        pulseAlpha = pulseGlow
                                    )
                                }
                            }

                            if (choice.stepDeltas.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    choice.stepDeltas.take(3).forEach { delta ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AbyssBlack.copy(alpha = 0.55f),
                                            border = BorderStroke(0.8.dp, accent.copy(alpha = 0.50f))
                                        ) {
                                            Text(
                                                text = delta,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 10.sp
                                                ),
                                                color = if (delta.startsWith("BULLETS") || delta.startsWith("SHOTS")) ArcaneGold else ElectricCyan,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Sleek 1-Row In-Run Coin Shop (Spend Coins right now on +35 HP, +3 Armor, +WPN!)
                if (onBuyHp != null && onBuyArmor != null && onBuyWeapon != null) {
                    CoinShopQuickRow(
                        spendableCoins = spendableCoins,
                        hpCost = hpCost,
                        armorCost = armorCost,
                        weaponCost = weaponCost,
                        onBuyHp = onBuyHp,
                        onBuyArmor = onBuyArmor,
                        onBuyWeapon = onBuyWeapon
                    )
                }

                // Compact Bottom Action Row (Reroll + Keep Playing side-by-side)
                if (rerollsLeft > 0 || onClose != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (rerollsLeft > 0) {
                            OutlinedButton(
                                onClick = onReroll,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, ElectricCyan.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("reroll_upgrades_button")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Reroll ($rerollsLeft)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan
                                )
                            }
                        }
                        if (onClose != null) {
                            OutlinedButton(
                                onClick = onClose,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, SlateBorder),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Resume",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = InkPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 10-Stage Segmented Bar showing exact Stage 1 -> 10 progression with pulsing next stage!
 */
@Composable
private fun StageTenMeter(
    currentStage: Int,
    nextStage: Int,
    maxStage: Int,
    accent: Color,
    pulseAlpha: Float
) {
    val total = maxStage.coerceIn(1, 10)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "STAGE $currentStage → $nextStage / $total",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ArcaneGold
            )
            Text(
                text = "${((nextStage * 100) / total).coerceIn(0, 100)}% POWER",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = InkSecondary
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            for (seg in 1..total) {
                val segColor = when {
                    seg <= currentStage -> accent
                    seg <= nextStage -> ArcaneGold.copy(alpha = pulseAlpha)
                    else -> AbyssBlack.copy(alpha = 0.65f)
                }
                val borderColor = when {
                    seg in (currentStage + 1)..nextStage -> Color.White.copy(alpha = pulseAlpha)
                    seg <= currentStage -> accent
                    else -> SlateBorder.copy(alpha = 0.6f)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(9.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(segColor)
                ) {
                    if (seg in (currentStage + 1)..nextStage) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(borderColor.copy(alpha = 0.35f))
                        )
                    }
                }
            }
        }
    }
}

/**
 * Ultra-slim single-line floating micro-pill at top edge (never covers playfield!).
 */
@Composable
fun PowerUpCelebrationRibbon(
    title: String,
    detail: String?,
    colorHex: Long,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val accent = Color(colorHex)
    val fade = if (progress < 0.30f) (progress / 0.30f).coerceIn(0f, 1f) else 1f
    val popScale = if (progress > 0.85f) 0.90f + ((1f - progress) / 0.15f) * 0.12f else 1f

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = AbyssBlack.copy(alpha = 0.82f * fade),
        border = BorderStroke(1.3.dp, accent.copy(alpha = fade)),
        shadowElevation = 4.dp,
        modifier = modifier
            .graphicsLayer {
                alpha = fade
                scaleX = popScale
                scaleY = popScale
            }
            .padding(horizontal = 16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(14.dp))
            Text(
                text = if (!detail.isNullOrBlank()) "$title · $detail" else title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = ArcaneGold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Visual Bilingual Nepali + English "HOW TO PLAY / कसरी खेल्ने?" Modal Guide.
 */
@Composable
fun HowToPlayOverlay(
    onDismiss: () -> Unit
) {
    val blockInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.92f))
            .clickable(interactionSource = blockInteraction, indication = null, onClick = {})
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SlateSurface,
            border = BorderStroke(2.dp, ElectricCyan),
            modifier = Modifier
                .widthIn(max = 480.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(30.dp))
                    Column {
                        Text(
                            text = "कसरी खेल्ने? · HOW TO PLAY",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ArcaneGold
                        )
                        Text(
                            text = "4 simple steps to master the Arena!",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }

                GuideStepCard(
                    stepNum = "1",
                    title = "हिँड र बच · Move & Auto-Fire",
                    body = "बायाँतिर औँला तान्दा (Drag) नेपाली हिरो दौडिन्छ। गोलीहरू (Bullets) अटोमेटिक नजिकको Enemy तिर चल्छन्!",
                    icon = Icons.Filled.Games,
                    accent = ElectricCyan
                )
                GuideStepCard(
                    stepNum = "2",
                    title = "SPEED + SLIDE + STRIKE Combos",
                    body = "हरियो SPEED थिचेर Turbo दगुर्न, निलो SLIDE थिचेर छिटो Dodge गर्न, र सुन्तला STRIKE ले 3-Hit खुकुरी हान्न मिल्छ!",
                    icon = Icons.Filled.FlashOn,
                    accent = Color(0xFFFF6B35)
                )
                GuideStepCard(
                    stepNum = "3",
                    title = "कुनै अवरोध छैन · Click Top Offers!",
                    body = "गेम खेल्दा कुनै पप-अप आउँदैन! जम्मा भएका Offers माथिको बारमा खेल्दै ट्याप गर वा Pause गरेर Armory बाट Power बढाऊ!",
                    icon = Icons.Filled.Diamond,
                    accent = ArcaneGold
                )
                GuideStepCard(
                    stepNum = "4",
                    title = "Destination Portal & Strong Duels!",
                    body = "हरियो Arrow (→) तिर बलियो Enemy पार गर्दै Destination Portal पुग। तिम्रो Power बढेसँगै अझ बलियो Enemy सँग लडाइँ हुन्छ!",
                    icon = Icons.Filled.AutoAwesome,
                    accent = EmeraldHealth
                )

                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("close_how_to_play_button")
                ) {
                    Text(
                        text = "बुझेँ! LET'S PLAY!",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideStepCard(
    stepNum: String,
    title: String,
    body: String,
    icon: ImageVector,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SlateSurfaceElevated,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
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
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$stepNum. $title",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = accent
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkPrimary
                )
            }
        }
    }
}

private fun iconForUpgradeChoice(choice: UpgradeChoice): ImageVector = when (choice.type) {
    UpgradeCardType.EVOLUTION -> Icons.Filled.AutoAwesome
    UpgradeCardType.NEW_WEAPON -> Icons.Filled.Whatshot
    UpgradeCardType.UPGRADE_WEAPON -> Icons.Filled.Bolt
    UpgradeCardType.NEW_PASSIVE, UpgradeCardType.UPGRADE_PASSIVE -> Icons.Filled.Shield
    UpgradeCardType.BONUS_HEAL_COINS -> Icons.Filled.Favorite
}

@Composable
fun ChestRewardOverlay(
    reward: ChestReward,
    onClaim: () -> Unit
) {
    val blockInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.88f))
            .clickable(interactionSource = blockInteraction, indication = null, onClick = {})
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SlateSurface,
            border = BorderStroke(2.5.dp, ArcaneGold),
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(ArcaneGold.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = ArcaneGold,
                        modifier = Modifier.size(44.dp)
                    )
                }
                Text(
                    text = if (reward.isEvolution) "SUPER EVOLUTION CHEST!" else "TREASURE CHEST",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = ElectricCyan
                )
                Text(
                    text = reward.title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = ArcaneGold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = reward.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkPrimary,
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("+${reward.bonusCoins} Coins", style = MaterialTheme.typography.titleSmall, color = ArcaneGold)
                    if (reward.healAmount > 0f) {
                        Text("+${reward.healAmount.toInt()} HP", style = MaterialTheme.typography.titleSmall, color = EmeraldHealth)
                    }
                }
                Button(
                    onClick = onClaim,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("claim_chest_button")
                ) {
                    Text("CLAIM & CONTINUE", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                }
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(
    mode: GameMode,
    hud: EngineHudSnapshot,
    bankedOffersCount: Int = 0,
    onOpenArmoryOffers: () -> Unit = {},
    onResume: () -> Unit,
    onShowHowToPlay: () -> Unit,
    onSaveAndExit: () -> Unit,
    onRestart: () -> Unit,
    onAbandon: () -> Unit
) {
    val blockInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.86f))
            .clickable(interactionSource = blockInteraction, indication = null, onClick = {})
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SlateSurface,
            border = BorderStroke(1.5.dp, SlateBorder),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(11.dp)
            ) {
                Text("PAUSED", style = MaterialTheme.typography.headlineLarge, color = ArcaneGold)
                Text(
                    text = "Stage ${hud.stageNumber} · Time ${formatTimer(hud.elapsedSec)} · Lv.${hud.level} · ${hud.kills} Kills",
                    style = MaterialTheme.typography.titleSmall,
                    color = ElectricCyan
                )

                Spacer(Modifier.height(2.dp))

                if (bankedOffersCount > 0) {
                    Button(
                        onClick = onOpenArmoryOffers,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldHealth, contentColor = AbyssBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("pause_open_armory_button")
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "★ SPEND OFFERS ($bankedOffersCount READY)",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }
                }

                Button(
                    onClick = onResume,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("pause_resume_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("RESUME BATTLE", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                    onClick = onShowHowToPlay,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.5.dp, ElectricCyan.copy(alpha = 0.8f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_how_to_play_button")
                ) {
                    Icon(Icons.Filled.HelpOutline, contentDescription = null, tint = ElectricCyan)
                    Spacer(Modifier.width(8.dp))
                    Text("कसरी खेल्ने? (How to Play)", color = ElectricCyan, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                }

                if (mode != GameMode.TRAINING) {
                    Button(
                        onClick = onSaveAndExit,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = AbyssBlack),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("pause_save_exit_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("SAVE & EXIT", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }

                OutlinedButton(
                    onClick = onRestart,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_restart_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Restart Run", style = MaterialTheme.typography.titleSmall)
                }

                OutlinedButton(
                    onClick = onAbandon,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, CrimsonDanger.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pause_abandon_button")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = null, tint = CrimsonDanger)
                    Spacer(Modifier.width(8.dp))
                    Text("Return to Menu", color = CrimsonDanger, style = MaterialTheme.typography.titleSmall)
                }
            }
        }
    }
}

@Composable
fun RunSummaryOverlay(
    summary: RunSummary,
    onPlayAgain: () -> Unit,
    onMainMenu: () -> Unit
) {
    val blockInteraction = remember { MutableInteractionSource() }
    val maxDmg = summary.weaponBreakdown.maxOfOrNull { it.totalDamage }?.coerceAtLeast(1f) ?: 1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.92f))
            .clickable(interactionSource = blockInteraction, indication = null, onClick = {})
            .padding(18.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = SlateSurface,
            border = BorderStroke(2.dp, if (summary.victory) ArcaneGold else CrimsonDanger),
            modifier = Modifier
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(22.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = if (summary.victory) ArcaneGold else CrimsonDanger,
                    modifier = Modifier.size(52.dp)
                )
                Text(
                    text = if (summary.victory) "VICTORY!" else "RUN ENDED",
                    style = MaterialTheme.typography.displayMedium,
                    color = if (summary.victory) ArcaneGold else CrimsonDanger
                )
                Text(
                    text = "${summary.characterName} · ${summary.worldName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SummaryStatBox("TIME", formatTimer(summary.durationSec), ElectricCyan, Modifier.weight(1f))
                    SummaryStatBox("KILLS", "${summary.kills}", CrimsonDanger, Modifier.weight(1f))
                    SummaryStatBox("LEVEL", "${summary.levelReached}", EmeraldHealth, Modifier.weight(1f))
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ArcaneGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.2.dp, ArcaneGold.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "+${summary.coinsEarned} COINS EARNED",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ArcaneGold
                        )
                    }
                }

                summary.newlyUnlockedWorld?.let { unlocked ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldHealth.copy(alpha = 0.18f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "NEW WORLD UNLOCKED: $unlocked!",
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldHealth,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (summary.weaponBreakdown.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("TOP WEAPON DAMAGE", style = MaterialTheme.typography.labelMedium, color = ElectricCyan)
                        summary.weaponBreakdown.take(4).forEach { w ->
                            Column {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${w.displayName} ${if (w.evolved) "★ MAX" else "Stage ${w.level}/10"}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (w.evolved) ArcaneGold else InkPrimary
                                    )
                                    Text(
                                        text = "${w.totalDamage.toInt()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = InkSecondary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (w.totalDamage / maxDmg).coerceIn(0.04f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = Color(w.colorHex),
                                    trackColor = SlateSurfaceElevated
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(4.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = onMainMenu,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_menu_button")
                    ) {
                        Text("Main Menu", style = MaterialTheme.typography.titleSmall)
                    }
                    Button(
                        onClick = onPlayAgain,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("summary_replay_button")
                    ) {
                        Text("Play Again", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStatBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlateSurfaceElevated,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            Spacer(Modifier.height(3.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        }
    }
}

/**
 * Compact 1-row Quick Coin Shop used in Power Armory & Round Finished screens
 * so players can spend Coins immediately on +35 Max HP, +3 Armor, or +1 Weapon Stage!
 */
@Composable
fun CoinShopQuickRow(
    spendableCoins: Int,
    hpCost: Int,
    armorCost: Int,
    weaponCost: Int,
    onBuyHp: () -> Unit,
    onBuyArmor: () -> Unit,
    onBuyWeapon: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AbyssBlack.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, ArcaneGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "COIN SHOP · कोइन अपग्रेड",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                    color = ArcaneGold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "$spendableCoins",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = ArcaneGold
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CoinShopQuickButton(
                    title = "+35 HP",
                    cost = hpCost,
                    canAfford = spendableCoins >= hpCost,
                    accent = EmeraldHealth,
                    onClick = onBuyHp,
                    modifier = Modifier.weight(1f).testTag("coin_shop_buy_hp")
                )
                CoinShopQuickButton(
                    title = "+3 ARMOR",
                    cost = armorCost,
                    canAfford = spendableCoins >= armorCost,
                    accent = ElectricCyan,
                    onClick = onBuyArmor,
                    modifier = Modifier.weight(1f).testTag("coin_shop_buy_armor")
                )
                CoinShopQuickButton(
                    title = "+WPN STG",
                    cost = weaponCost,
                    canAfford = spendableCoins >= weaponCost,
                    accent = ArcaneGold,
                    onClick = onBuyWeapon,
                    modifier = Modifier.weight(1f).testTag("coin_shop_buy_weapon")
                )
            }
        }
    }
}

@Composable
private fun CoinShopQuickButton(
    title: String,
    cost: Int,
    canAfford: Boolean,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(9.dp),
        color = if (canAfford) accent.copy(alpha = 0.22f) else SlateSurface.copy(alpha = 0.55f),
        border = BorderStroke(1.2.dp, if (canAfford) accent else SlateBorder.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                color = if (canAfford) accent else InkSecondary,
                maxLines = 1
            )
            Text(
                text = "🪙 $cost",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                color = if (canAfford) ArcaneGold else InkSecondary.copy(alpha = 0.7f),
                maxLines = 1
            )
        }
    }
}

/**
 * Celebratory "ROUND X FINISHED!" Transition Overlay shown when the hero completes
 * Kills + Coins + Destination Portal — lets player upgrade HP/Armor/Weapon with Coins
 * and launch straight into the NEXT ROUND & NEXT LOCATION BIOME!
 */
@Composable
fun RoundClearedOverlay(
    summary: RoundClearedSummary,
    hud: EngineHudSnapshot,
    onBuyHp: () -> Unit,
    onBuyArmor: () -> Unit,
    onBuyWeapon: () -> Unit,
    onRecruitClanUnit: (AllyKind) -> Unit = {},
    onNextRound: () -> Unit
) {
    val blockInteraction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssBlack.copy(alpha = 0.78f))
            .clickable(interactionSource = blockInteraction, indication = null, onClick = {})
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF0E172E).copy(alpha = 0.97f),
            border = BorderStroke(2.2.dp, EmeraldHealth),
            shadowElevation = 14.dp,
            modifier = Modifier
                .widthIn(max = 440.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Celebratory Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(28.dp))
                    Text(
                        text = "🏰 GATE CLEARED · ROUND ${summary.clearedStage}!",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp
                        ),
                        color = EmeraldHealth
                    )
                }
                Text(
                    text = "${summary.clearedBiomeTitle} · ${summary.clearedBiomeNepali}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )

                // Mission Checkmarks Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MissionDoneBadge("✓ Kills ${summary.stageKills}/${summary.requiredKills}", EmeraldHealth, Modifier.weight(1f))
                    MissionDoneBadge("✓ Coins ${summary.stageCoins}/${summary.requiredCoins}", ArcaneGold, Modifier.weight(1f))
                    MissionDoneBadge("+${summary.stageBonusCoins} Bonus", ElectricCyan, Modifier.weight(1f))
                }

                // Live Upgraded Hero Stats Preview (shows HP & Armor increasing live!)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SlateSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HP: ${hud.hp.toInt()}/${hud.maxHp.toInt()}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = EmeraldHealth
                        )
                        Text(
                            text = "ARMOR: +${hud.armorRating}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ElectricCyan
                        )
                        Text(
                            text = "COINS: ${hud.spendableCoins}",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = ArcaneGold
                        )
                    }
                }

                // Quick Coin Shop right before Next Round!
                CoinShopQuickRow(
                    spendableCoins = hud.spendableCoins,
                    hpCost = hud.coinShopHpCost,
                    armorCost = hud.coinShopArmorCost,
                    weaponCost = hud.coinShopWeaponCost,
                    onBuyHp = onBuyHp,
                    onBuyArmor = onBuyArmor,
                    onBuyWeapon = onBuyWeapon
                )

                // Quick Clan Army Barracks Strip before stepping into Next Castle Stronghold!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AllyKind.entries.forEach { kind ->
                        val canRecruit = hud.spendableCoins >= kind.coinCost && hud.clanArmyCount < ClanArmySystem.MAX_ALLIES
                        val accent = Color(kind.accentColorHex)
                        Surface(
                            onClick = { onRecruitClanUnit(kind) },
                            enabled = canRecruit,
                            shape = RoundedCornerShape(10.dp),
                            color = if (canRecruit) accent.copy(alpha = 0.16f) else SlateSurface,
                            border = BorderStroke(1.dp, if (canRecruit) accent else SlateBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 5.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "+${kind.shortLabel}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                                    color = if (canRecruit) accent else InkSecondary
                                )
                                Text(
                                    text = "🪙 ${kind.coinCost}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                    color = if (canRecruit) ArcaneGold else InkSecondary
                                )
                            }
                        }
                    }
                }

                // Next Location Preview Banner
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (summary.isFinalBossNext) CrimsonDanger.copy(alpha = 0.16f) else ElectricCyan.copy(alpha = 0.14f),
                    border = BorderStroke(1.2.dp, if (summary.isFinalBossNext) CrimsonDanger else ElectricCyan.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (summary.isFinalBossNext) "NEXT: FINAL BOSS BATTLE!" else "NEXT: ROUND ${summary.nextStage} · ${summary.nextBiomeTitle}",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (summary.isFinalBossNext) CrimsonDanger else ElectricCyan
                        )
                        Text(
                            text = summary.nextBiomeNepali,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkPrimary
                        )
                    }
                }

                // Bold Primary CTA: NEXT ROUND
                Button(
                    onClick = onNextRound,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ArcaneGold, contentColor = AbyssBlack),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("next_round_button")
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (summary.isFinalBossNext) "FIGHT FINAL BOSS →" else "NEXT ROUND ${summary.nextStage} →",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun MissionDoneBadge(text: String, tint: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = tint.copy(alpha = 0.15f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 10.sp),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
