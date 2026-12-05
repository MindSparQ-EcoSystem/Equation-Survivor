package com.example.game.ui

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Paint
import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.DoubleArrow
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.game.data.ArmorId
import com.example.game.data.GameMode
import com.example.game.data.JoystickStyle
import com.example.game.engine.AllyKind
import com.example.game.engine.EdgePointer
import com.example.game.engine.EdgePointerKind
import com.example.game.engine.EngineHudSnapshot
import com.example.game.engine.OnboardingStep
import com.example.game.engine.PickupKind
import com.example.game.engine.SurvivalEngine
import com.example.game.engine.TacticalCallout
import com.example.game.engine.UpgradeChoice
import com.example.game.engine.ZoneKind
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.SlateBorder
import com.example.ui.theme.SlateSurface
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

@Composable
fun GameArenaScreen(
    engine: SurvivalEngine,
    uiState: GameUiState,
    onSyncHud: () -> Unit,
    onTogglePause: (Boolean) -> Unit,
    onToggleAudioQuick: () -> Unit,
    onChooseUpgrade: (UpgradeChoice) -> Unit,
    onOpenArmoryOffers: () -> Unit,
    onCloseArmoryOffers: () -> Unit,
    onRerollUpgrades: () -> Unit,
    onClaimChest: () -> Unit,
    onBuyInRunHp: () -> Unit = {},
    onBuyInRunArmor: () -> Unit = {},
    onBuyInRunWeapon: () -> Unit = {},
    onProceedNextRound: () -> Unit = {},
    onTriggerSpecial: () -> Unit,
    onTriggerSlide: () -> Unit,
    onTriggerSpeedBoost: () -> Unit,
    onTriggerFastStrike: () -> Unit,
    onTriggerArmorShot: () -> Unit = {},
    onTriggerMissileLaunch: () -> Unit = {},
    onRecruitClanUnit: (AllyKind?) -> Unit = {},
    onRallyClanArmy: () -> Unit = {},
    onSelectInRunArmor: (ArmorId) -> Unit = {},
    onToggleCoopMic: () -> Unit = {},
    onSendCoopCallout: (String) -> Unit = {},
    onSaveAndExit: () -> Unit,
    onRestart: () -> Unit,
    onAbandon: () -> Unit
) {
    var showHowToPlay by remember { mutableStateOf(false) }
    var showWarMap by remember { mutableStateOf(false) }

    BackHandler {
        when {
            showWarMap -> showWarMap = false
            showHowToPlay -> showHowToPlay = false
            uiState.upgradeChoices.isNotEmpty() -> onCloseArmoryOffers()
            uiState.hud.pendingRoundClear != null -> {}
            uiState.runSummary == null && uiState.chestReward == null ->
                onTogglePause(!uiState.isPaused)
        }
    }

    var frameTick by remember { mutableLongStateOf(0L) }
    var joyActive by remember { mutableStateOf(false) }
    var joyOrigin by remember { mutableStateOf(Offset.Zero) }
    var joyKnob by remember { mutableStateOf(Offset.Zero) }
    var hasEverMoved by remember { mutableStateOf(false) }

    val overlayActive = uiState.upgradeChoices.isNotEmpty() ||
        uiState.chestReward != null ||
        uiState.hud.pendingRoundClear != null ||
        uiState.isPaused ||
        showHowToPlay ||
        showWarMap ||
        uiState.runSummary != null

    // Immediately release virtual joystick whenever an overlay opens (fixes stuck stick / blocked taps!)
    LaunchedEffect(overlayActive) {
        if (overlayActive) {
            joyActive = false
            engine.inputX = 0f
            engine.inputY = 0f
        }
    }

    val dmgPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
    }

    val roleLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
        }
    }

    val pointerLabelPaint = remember {
        Paint().apply {
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textSize = 26f
            setShadowLayer(4f, 0f, 1.5f, android.graphics.Color.BLACK)
        }
    }

    // 60 FPS Simulation Loop
    LaunchedEffect(engine) {
        var lastNanos = 0L
        var hudAccum = 0f
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    engine.step(dt)
                    hudAccum += dt
                    if (hudAccum >= 0.055f ||
                        engine.awaitingLevelUp ||
                        engine.isFinished ||
                        engine.pendingChestReward != null ||
                        engine.destinationDirector.pendingRoundClear != null
                    ) {
                        hudAccum = 0f
                        onSyncHud()
                    }
                }
                lastNanos = now
                frameTick = now
            }
        }
    }

    val hud = uiState.hud
    val settings = uiState.profile.settings
    val fixedJoystick = settings.joystickStyle == JoystickStyle.FIXED.name
    val audioOn = settings.sfxVolume > 0.05f || settings.voiceCoachEnabled

    // IMPORTANT: Outer Box does NOT attach pointerInput so overlays & buttons ALWAYS receive taps cleanly!
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(engine.terrain.biome.groundHex))
    ) {
        // 60 FPS 2D World & Combat Canvas (Joystick gesture isolated strictly to this layer!)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .testTag("game_arena_canvas")
                .pointerInput(engine, fixedJoystick, overlayActive) {
                    if (overlayActive) return@pointerInput
                    val maxRadius = 122f
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = true)
                        if (engine.awaitingLevelUp ||
                            engine.isPaused ||
                            engine.pendingChestReward != null ||
                            engine.destinationDirector.pendingRoundClear != null ||
                            engine.isFinished
                        ) {
                            return@awaitEachGesture
                        }
                        val origin = if (fixedJoystick) {
                            Offset(165f, size.height - 205f)
                        } else {
                            down.position
                        }
                        joyOrigin = origin
                        joyKnob = down.position
                        joyActive = true
                        hasEverMoved = true

                        fun updateStick(pos: Offset) {
                            val dx = pos.x - origin.x
                            val dy = pos.y - origin.y
                            val dist = sqrt(dx * dx + dy * dy)
                            if (dist > 4f) {
                                val clamped = min(dist, maxRadius)
                                joyKnob = Offset(origin.x + (dx / dist) * clamped, origin.y + (dy / dist) * clamped)
                                engine.inputX = (dx / dist) * (clamped / maxRadius)
                                engine.inputY = (dy / dist) * (clamped / maxRadius)
                            } else {
                                joyKnob = origin
                                engine.inputX = 0f
                                engine.inputY = 0f
                            }
                        }

                        updateStick(down.position)
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change != null && change.pressed && !engine.awaitingLevelUp && !engine.isPaused) {
                                updateStick(change.position)
                                change.consume()
                            } else {
                                break
                            }
                        } while (true)

                        joyActive = false
                        engine.inputX = 0f
                        engine.inputY = 0f
                    }
                }
        ) {
            val tick = frameTick
            val zoom = engine.cameraZoom.coerceIn(0.95f, 1.85f)
            val shakeX = if (engine.screenShakeAmount > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShakeAmount * 2f else 0f
            val shakeY = if (engine.screenShakeAmount > 0.2f) (Random.nextFloat() - 0.5f) * engine.screenShakeAmount * 2f else 0f
            val camX = engine.playerX - size.width * 0.5f + shakeX
            val camY = engine.playerY - size.height * 0.5f + shakeY

            // Dynamic Action Camera Zoom Transform centered on hero!
            withTransform({
                scale(scaleX = zoom, scaleY = zoom, pivot = Offset(size.width * 0.5f, size.height * 0.5f))
            }) {
                drawBiomeGroundAndSurfaces(engine, camX, camY, zoom, tick)
                drawZones(engine, camX, camY, zoom)
                drawDestinationPortalAndGuideTrail(engine, camX, camY, tick, roleLabelPaint)
                drawVibrantPickups(engine, camX, camY, tick, zoom, roleLabelPaint)
                drawTerrainObstacles(engine, camX, camY, zoom, tick)
                drawTurrets(engine, camX, camY)
                drawExpressiveEnemies(engine, camX, camY, zoom, tick, roleLabelPaint)
                drawClanArmyUnits(engine, camX, camY, roleLabelPaint)
                drawCoopPartnerHero(engine, camX, camY, roleLabelPaint)
                drawNepaliStrongmanAndOrbitals(engine, camX, camY)
                drawJuicyProjectiles(engine, camX, camY, zoom)
                drawLightningAndShockwaves(engine, camX, camY)
                drawParticlesAndNumbers(engine, camX, camY, dmgPaint, zoom)
            }

            // Glowing Screen-Edge Directional Guidance Arrows (drawn in screen space!)
            if (settings.showTacticalGuidance && engine.tacticalDirector.edgePointers.isNotEmpty()) {
                drawEdgeDirectionalPointers(
                    engine = engine,
                    pointers = engine.tacticalDirector.edgePointers,
                    zoom = zoom,
                    tick = tick,
                    labelPaint = pointerLabelPaint
                )
            }

            // Virtual Thumbstick Overlay (plus pulsing "DRAG TO MOVE" hint before first touch!)
            val showMoveHint = !hasEverMoved && engine.elapsedSec < 5.5f && !overlayActive
            if ((joyActive || fixedJoystick || showMoveHint) && !overlayActive) {
                val baseCenter = if (joyActive) joyOrigin else Offset(168f, size.height - 210f)
                val knobCenter = if (joyActive) joyKnob else baseCenter
                val hintPulse = if (showMoveHint) 1f + 0.14f * sin(tick / 120_000_000.0).toFloat() else 1f
                drawCircle(
                    color = Color.White.copy(alpha = if (joyActive) 0.16f else 0.10f),
                    radius = 110f * hintPulse,
                    center = baseCenter
                )
                drawCircle(
                    color = ElectricCyan.copy(alpha = if (joyActive || showMoveHint) 0.72f else 0.28f),
                    radius = 110f * hintPulse,
                    center = baseCenter,
                    style = Stroke(width = if (showMoveHint) 4.5f else 3.5f)
                )
                drawCircle(
                    color = ArcaneGold.copy(alpha = if (joyActive) 0.92f else 0.55f),
                    radius = 40f,
                    center = knobCenter
                )
                if (showMoveHint) {
                    pointerLabelPaint.color = android.graphics.Color.rgb(56, 232, 255)
                    drawContext.canvas.nativeCanvas.drawText("DRAG TO MOVE", baseCenter.x, baseCenter.y - 128f, pointerLabelPaint)
                }
            }
        }

        // Spacious, Bold AAA Combat HUD Layer (with Non-Blocking Top Live Clickable Offer Bar!)
        GameHudOverlay(
            engine = engine,
            hud = hud,
            audioOn = audioOn,
            voiceSpeaking = uiState.voiceCoachSpeaking,
            coopMicRecording = uiState.coopMicRecording,
            coopPartnerSpeakingBanner = uiState.coopPartnerSpeakingBanner,
            showGuidance = settings.showTacticalGuidance,
            showTelemetry = settings.showFpsTelemetry,
            showMinimap = settings.showMinimap,
            onToggleAudio = onToggleAudioQuick,
            onPauseClick = { onTogglePause(true) },
            onQuickOfferClick = onChooseUpgrade,
            onOpenArmoryClick = onOpenArmoryOffers,
            onBuyInRunHp = onBuyInRunHp,
            onBuyInRunArmor = onBuyInRunArmor,
            onBuyInRunWeapon = onBuyInRunWeapon,
            onSpecialClick = onTriggerSpecial,
            onSlideClick = onTriggerSlide,
            onSpeedBoostClick = onTriggerSpeedBoost,
            onFastStrikeClick = onTriggerFastStrike,
            onArmorShotClick = onTriggerArmorShot,
            onMissileLaunchClick = onTriggerMissileLaunch,
            onQuickRecruitClan = { onRecruitClanUnit(null) },
            onOpenWarMap = { showWarMap = true },
            onToggleCoopMic = onToggleCoopMic,
            onSendCoopCallout = onSendCoopCallout
        )

        // Armory Offer Selection Overlay (ONLY opens when player explicitly clicks OPEN / Pause Armory!)
        if (uiState.upgradeChoices.isNotEmpty() && uiState.runSummary == null) {
            LevelUpOverlay(
                level = hud.level,
                choices = uiState.upgradeChoices,
                rerollsLeft = hud.rerollsLeft,
                isMajorOffer = hud.isMajorOfferModal,
                bankedOffersCount = hud.bankedOffersCount,
                spendableCoins = hud.spendableCoins,
                hpCost = hud.coinShopHpCost,
                armorCost = hud.coinShopArmorCost,
                weaponCost = hud.coinShopWeaponCost,
                onBuyHp = onBuyInRunHp,
                onBuyArmor = onBuyInRunArmor,
                onBuyWeapon = onBuyInRunWeapon,
                onSelect = onChooseUpgrade,
                onReroll = onRerollUpgrades,
                onClose = onCloseArmoryOffers
            )
        }

        // Celebratory "ROUND X FINISHED!" Transition Overlay -> Spend Coins, Deploy Clan & Enter Next Biome!
        hud.pendingRoundClear?.let { roundSummary ->
            if (uiState.runSummary == null && uiState.upgradeChoices.isEmpty()) {
                RoundClearedOverlay(
                    summary = roundSummary,
                    hud = hud,
                    onBuyHp = onBuyInRunHp,
                    onBuyArmor = onBuyInRunArmor,
                    onBuyWeapon = onBuyInRunWeapon,
                    onRecruitClanUnit = { kind -> onRecruitClanUnit(kind) },
                    onNextRound = onProceedNextRound
                )
            }
        }

        // Interactive Clash-Style Expedition War Map & Clan Barracks Overlay
        if (showWarMap && uiState.runSummary == null) {
            ExpeditionMapOverlay(
                engine = engine,
                hud = hud,
                ownedArmors = uiState.profile.ownedArmors,
                onRecruitUnit = { kind -> onRecruitClanUnit(kind) },
                onRallyArmy = onRallyClanArmy,
                onSelectArmor = onSelectInRunArmor,
                onBuyArmorUpgrade = onBuyInRunArmor,
                onClose = { showWarMap = false }
            )
        }

        // Evolution / Treasure Chest Reward Modal
        uiState.chestReward?.let { chest ->
            ChestRewardOverlay(
                reward = chest,
                onClaim = onClaimChest
            )
        }

        // Pause Menu Overlay (includes direct access to Collected Offers Armory!)
        if (uiState.isPaused && !showHowToPlay && uiState.runSummary == null) {
            PauseMenuOverlay(
                mode = engine.mode,
                hud = hud,
                bankedOffersCount = hud.bankedOffersCount,
                onOpenArmoryOffers = onOpenArmoryOffers,
                onResume = { onTogglePause(false) },
                onShowHowToPlay = { showHowToPlay = true },
                onSaveAndExit = onSaveAndExit,
                onRestart = onRestart,
                onAbandon = onAbandon
            )
        }

        // Visual Bilingual How-To-Play Modal
        if (showHowToPlay) {
            HowToPlayOverlay(onDismiss = { showHowToPlay = false })
        }

        // Victory / Game Over Run Summary
        uiState.runSummary?.let { summary ->
            RunSummaryOverlay(
                summary = summary,
                onPlayAgain = onRestart,
                onMainMenu = onAbandon
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GameHudOverlay(
    engine: SurvivalEngine,
    hud: EngineHudSnapshot,
    audioOn: Boolean,
    voiceSpeaking: Boolean,
    coopMicRecording: Boolean,
    coopPartnerSpeakingBanner: String?,
    showGuidance: Boolean,
    showTelemetry: Boolean,
    showMinimap: Boolean,
    onToggleAudio: () -> Unit,
    onPauseClick: () -> Unit,
    onQuickOfferClick: (UpgradeChoice) -> Unit,
    onOpenArmoryClick: () -> Unit,
    onBuyInRunHp: () -> Unit,
    onBuyInRunArmor: () -> Unit,
    onBuyInRunWeapon: () -> Unit,
    onSpecialClick: () -> Unit,
    onSlideClick: () -> Unit,
    onSpeedBoostClick: () -> Unit,
    onFastStrikeClick: () -> Unit,
    onArmorShotClick: () -> Unit,
    onMissileLaunchClick: () -> Unit,
    onQuickRecruitClan: () -> Unit,
    onOpenWarMap: () -> Unit,
    onToggleCoopMic: () -> Unit,
    onSendCoopCallout: (String) -> Unit
) {
    val context = LocalContext.current
    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onToggleCoopMic()
        }
    }

    // Collapsible dropdowns: hidden by default so 85%+ of the playfield stays completely open!
    var hudDetailsExpanded by remember { mutableStateOf(false) }
    var offersDropdownExpanded by remember { mutableStateOf(false) }

    // Auto-collapse offers dropdown once all banked offers are spent
    LaunchedEffect(hud.bankedOffersCount) {
        if (hud.bankedOffersCount <= 0) {
            offersDropdownExpanded = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            // Razor-thin XP Hairline across the top edge
            val xpFrac = (hud.xp / hud.xpToNext.coerceAtLeast(1f)).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { xpFrac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
                color = ElectricCyan,
                trackColor = AbyssBlack.copy(alpha = 0.75f)
            )

            // ULTRA-MINIMAL SINGLE-ROW TOP STRIP (~44dp tall)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Left: Compact LV + Slim HP Bar Pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AbyssBlack.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, SlateBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.weight(1.0f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ArcaneGold,
                            contentColor = AbyssBlack
                        ) {
                            Text(
                                text = "L${hud.level}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp
                                ),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            val hpFrac = (hud.hp / hud.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { hpFrac },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = if (hpFrac > 0.32f) EmeraldHealth else CrimsonDanger,
                                trackColor = SlateSurface
                            )
                        }
                        Text(
                            text = "${hud.hp.toInt()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            ),
                            color = InkPrimary
                        )
                    }
                }

                // Center: Ultra-Compact Mission & Stage Direction Pill (expands dropdown on tap!)
                Surface(
                    onClick = { hudDetailsExpanded = !hudDetailsExpanded },
                    shape = RoundedCornerShape(12.dp),
                    color = AbyssBlack.copy(alpha = 0.72f),
                    border = BorderStroke(
                        1.dp,
                        when {
                            hud.activeBossName != null -> CrimsonDanger
                            hud.insideDestination && hud.destinationUnlocked -> ArcaneGold
                            hud.destinationActive && hud.destinationUnlocked -> EmeraldHealth.copy(alpha = 0.9f)
                            hud.destinationActive -> Color(0xFFF59E0B).copy(alpha = 0.85f)
                            else -> SlateBorder.copy(alpha = 0.7f)
                        }
                    ),
                    modifier = Modifier.testTag("hud_info_dropdown_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = formatTimer(hud.elapsedSec),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 11.sp
                            ),
                            color = InkPrimary
                        )
                        if (hud.destinationActive && hud.activeBossName == null) {
                            val destColor = when {
                                !hud.destinationUnlocked -> Color(0xFFFBBF24)
                                hud.insideDestination -> ArcaneGold
                                else -> EmeraldHealth
                            }
                            val destLabel = when {
                                !hud.destinationUnlocked -> {
                                    val killerTag = if (!hud.stageBigKillerDefeated) " · BOSS" else ""
                                    "R${hud.stageNumber} K:${hud.stageKillsProgress}/${hud.stageKillsRequired} C:${hud.stageCoinsProgress}/${hud.stageCoinsRequired}$killerTag"
                                }
                                hud.insideDestination ->
                                    "★${(hud.destinationCaptureProgress * 100).toInt()}%"
                                else ->
                                    "R${hud.stageNumber} GO ${hud.destinationDirectionShort}${hud.destinationDistanceMeters}m"
                            }
                            Text(
                                text = "· $destLabel",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = destColor,
                                maxLines = 1
                            )
                        }
                        Icon(
                            imageVector = if (hudDetailsExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = "Toggle HUD stats dropdown",
                            tint = InkSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                // Compact War Map & Clan Barracks Button right in top bar!
                Surface(
                    onClick = onOpenWarMap,
                    shape = RoundedCornerShape(12.dp),
                    color = ElectricCyan.copy(alpha = 0.20f),
                    border = BorderStroke(1.2.dp, ElectricCyan),
                    modifier = Modifier.testTag("open_war_map_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Map,
                            contentDescription = "Open Expedition War Map and Clan Barracks",
                            tint = ElectricCyan,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "MAP",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = ElectricCyan
                        )
                    }
                }

                // Right: Offers Dropdown Badge (only when Offers > 0) + Compact Pause Button
                if (hud.bankedOffersCount > 0 && hud.liveOfferChoices.isNotEmpty()) {
                    Surface(
                        onClick = {
                            offersDropdownExpanded = !offersDropdownExpanded
                            if (offersDropdownExpanded) hudDetailsExpanded = false
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = if (offersDropdownExpanded) ArcaneGold else ArcaneGold.copy(alpha = 0.24f),
                        border = BorderStroke(1.5.dp, ArcaneGold),
                        modifier = Modifier.testTag("offers_dropdown_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Toggle power offers dropdown",
                                tint = if (offersDropdownExpanded) AbyssBlack else ArcaneGold,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "${hud.bankedOffersCount}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = if (offersDropdownExpanded) AbyssBlack else ArcaneGold
                            )
                            Icon(
                                imageVector = if (offersDropdownExpanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                                contentDescription = null,
                                tint = if (offersDropdownExpanded) AbyssBlack else ArcaneGold,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = onPauseClick,
                    shape = CircleShape,
                    color = SlateSurface.copy(alpha = 0.82f),
                    border = BorderStroke(1.2.dp, SlateBorder),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(38.dp)
                        .testTag("pause_game_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.cd_pause_game),
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // SLEEK MINIMAL TOP CO-OP SCOREBOARD (~24dp tall — non-blocking, live partner kills & HP!)
            if (hud.coopActive) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AbyssBlack.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .testTag("coop_top_scoreboard")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "${hud.coopMyName.take(8)}: ${hud.kills}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = ArcaneGold,
                                maxLines = 1
                            )
                        }

                        Text(
                            text = "CO-OP [${hud.coopRoomCode}]",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 9.sp
                            ),
                            color = InkSecondary,
                            maxLines = 1
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = "${hud.coopPartnerName.take(8)}: ${hud.coopPartnerKills}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = ElectricCyan,
                                maxLines = 1
                            )
                            val pHpFrac = (hud.coopPartnerHp / hud.coopPartnerMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                            LinearProgressIndicator(
                                progress = { pHpFrac },
                                modifier = Modifier
                                    .width(34.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = if (pHpFrac > 0.3f) EmeraldHealth else CrimsonDanger,
                                trackColor = SlateSurface
                            )
                        }
                    }
                }
            }

            // LIVE PARTNER VOICE CONVERSATION BANNER (only visible for ~3.5s when partner speaks!)
            AnimatedVisibility(
                visible = coopPartnerSpeakingBanner != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 }
            ) {
                coopPartnerSpeakingBanner?.let { banner ->
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElectricCyan.copy(alpha = 0.22f),
                            border = BorderStroke(1.2.dp, ElectricCyan)
                        ) {
                            Text(
                                text = banner,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = InkPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // COLLAPSIBLE HUD DETAILS DROPDOWN (Weapons X/10, Stage Info, Kills/Coins, Audio, MiniMap)
            // Completely hidden until player taps the center pill!
            AnimatedVisibility(
                visible = hudDetailsExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = AbyssBlack.copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, SlateBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .testTag("hud_details_dropdown_panel")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            // Biome, Armor, Kills, Spendable Coins & Audio toggle in one slim row
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Text(
                                    text = "R${hud.stageNumber} · ${hud.stageBiomeNepali}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = EmeraldHealth,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Text(
                                    text = "ARM +${hud.armorRating}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = ElectricCyan
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = ArcaneGold, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(2.dp))
                                    Text("${hud.spendableCoins}", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = ArcaneGold)
                                }
                                Surface(
                                    onClick = onToggleAudio,
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (audioOn) ElectricCyan.copy(alpha = 0.22f) else SlateSurface,
                                    border = BorderStroke(1.dp, if (audioOn) ElectricCyan else SlateBorder),
                                    modifier = Modifier.testTag("arena_audio_toggle")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (audioOn) Icons.Filled.VolumeUp else Icons.Filled.VolumeOff,
                                            contentDescription = "Toggle game audio",
                                            tint = if (audioOn) ElectricCyan else InkSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (audioOn) "ON" else "OFF",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                                            color = if (audioOn) ElectricCyan else InkSecondary
                                        )
                                    }
                                }
                            }

                            // Instant Coin Upgrade Strip right inside Dropdown!
                            CoinShopQuickRow(
                                spendableCoins = hud.spendableCoins,
                                hpCost = hud.coinShopHpCost,
                                armorCost = hud.coinShopArmorCost,
                                weaponCost = hud.coinShopWeaponCost,
                                onBuyHp = onBuyInRunHp,
                                onBuyArmor = onBuyInRunArmor,
                                onBuyWeapon = onBuyInRunWeapon
                            )

                            // Weapon Stage X/10 chips cleanly wrapped
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                hud.weapons.forEach { w ->
                                    val c = Color(w.colorHex)
                                    Surface(
                                        shape = RoundedCornerShape(7.dp),
                                        color = SlateSurface.copy(alpha = 0.9f),
                                        border = BorderStroke(if (w.evolved) 1.5.dp else 1.dp, if (w.evolved) ArcaneGold else c)
                                    ) {
                                        Text(
                                            text = "${w.name.take(4).uppercase()} ${if (w.evolved) "★MAX" else "${w.level}/10"}",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 10.sp
                                            ),
                                            color = if (w.evolved) ArcaneGold else c,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            if (hud.destinationActive && hud.activeBossName == null) {
                                Text(
                                    text = when {
                                        !hud.destinationUnlocked && !hud.stageBigKillerDefeated ->
                                            "Mission: Big Killer Boss + Kills ${hud.stageKillsProgress}/${hud.stageKillsRequired} · Coins ${hud.stageCoinsProgress}/${hud.stageCoinsRequired}"
                                        !hud.destinationUnlocked ->
                                            "Mission: Kills ${hud.stageKillsProgress}/${hud.stageKillsRequired} · Coins ${hud.stageCoinsProgress}/${hud.stageCoinsRequired} -> Portal (${hud.destinationDirectionShort}${hud.destinationDistanceMeters}m)"
                                        hud.insideDestination ->
                                            "★ Portal Charging ${(hud.destinationCaptureProgress * 100).toInt()}% — भित्रै बस्!"
                                        else ->
                                            "★ UNLOCKED! ${hud.destinationDirectionShort} ${hud.destinationDirectionNepali} (${hud.destinationDistanceMeters}m)"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hud.destinationUnlocked) EmeraldHealth else ArcaneGold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (showTelemetry) {
                                Text(
                                    text = "${hud.fps} FPS · ${hud.activeEnemiesCount} FOES · HP ${hud.hp.toInt()}/${hud.maxHp.toInt()} · ${"%.1f".format(hud.cameraZoom)}x",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = ElectricCyan.copy(alpha = 0.85f)
                                )
                            }
                        }

                        if (showMinimap) {
                            Spacer(Modifier.width(8.dp))
                            MiniMapRadar(engine = engine)
                        }
                    }
                }
            }

            // COLLAPSIBLE LIVE OFFERS DROPDOWN (only opens when player taps ★ badge!)
            AnimatedVisibility(
                visible = offersDropdownExpanded && hud.bankedOffersCount > 0 && hud.liveOfferChoices.isNotEmpty(),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                LiveClickableOfferBar(
                    bankedCount = hud.bankedOffersCount,
                    choices = hud.liveOfferChoices,
                    onQuickSelect = { choice ->
                        onQuickOfferClick(choice)
                        if (hud.bankedOffersCount <= 1) {
                            offersDropdownExpanded = false
                        }
                    },
                    onOpenFullArmory = {
                        offersDropdownExpanded = false
                        onOpenArmoryClick()
                    }
                )
            }

            // Ultra-Slim Boss Bar (only when Boss is active — ~26dp tall!)
            if (hud.activeBossName != null) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = AbyssBlack.copy(alpha = 0.82f),
                    border = BorderStroke(1.4.dp, CrimsonDanger),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "BOSS ${hud.activeBossName.uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = ArcaneGold,
                            maxLines = 1
                        )
                        val bFrac = (hud.activeBossHp / hud.activeBossMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        LinearProgressIndicator(
                            progress = { bFrac },
                            modifier = Modifier
                                .weight(1f)
                                .height(7.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = CrimsonDanger,
                            trackColor = SlateSurface
                        )
                        Text(
                            text = "${(bFrac * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = CrimsonDanger
                        )
                    }
                }
            }

            // Slim Portal Capture Progress Hairline (only while standing inside Destination Portal!)
            if (hud.insideDestination && hud.destinationCaptureProgress > 0.01f && hud.activeBossName == null) {
                LinearProgressIndicator(
                    progress = { hud.destinationCaptureProgress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = ArcaneGold,
                    trackColor = AbyssBlack.copy(alpha = 0.7f)
                )
            }

            // SINGLE SLIM FLOATING TOP MICRO-TOAST (~28dp tall — never stacks or blocks playfield!)
            if (hud.stageClearTitle != null && hud.stageClearProgress > 0.01f) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PowerUpCelebrationRibbon(
                        title = hud.stageClearTitle,
                        detail = hud.stageClearSubtitle,
                        colorHex = 0xFF2ED573L,
                        progress = hud.stageClearProgress
                    )
                }
            } else if (hud.powerUpBannerTitle != null && hud.powerUpBannerProgress > 0.01f) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    PowerUpCelebrationRibbon(
                        title = hud.powerUpBannerTitle,
                        detail = hud.powerUpBannerDetail,
                        colorHex = hud.powerUpBannerColorHex,
                        progress = hud.powerUpBannerProgress
                    )
                }
            } else if (showGuidance) {
                AnimatedVisibility(
                    visible = hud.tacticalCallout != null && !hudDetailsExpanded && !offersDropdownExpanded,
                    enter = fadeIn() + slideInVertically { -it / 2 },
                    exit = fadeOut() + slideOutVertically { -it / 2 }
                ) {
                    hud.tacticalCallout?.let { callout ->
                        TacticalCoachBanner(
                            callout = callout,
                            voiceSpeaking = voiceSpeaking
                        )
                    }
                }
            }

            // Secondary Event Micro-Pill (only when no other top toast or dropdown is showing)
            if (hud.stageClearTitle == null &&
                hud.powerUpBannerTitle == null &&
                hud.tacticalCallout == null &&
                !hudDetailsExpanded &&
                !offersDropdownExpanded
            ) {
                hud.bannerMessage?.let { msg ->
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AbyssBlack.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, ArcaneGold.copy(alpha = 0.75f))
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ArcaneGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // Training Mode Sandbox Toolbar
        if (engine.mode == GameMode.TRAINING) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SandboxChip("+LV") { engine.trainingInstantLevelUp() }
                SandboxChip("BOSS") { engine.trainingSpawnBoss() }
                SandboxChip("HEAL") { engine.trainingFullHeal() }
            }
        }

        // LIVE 2-PLAYER VOICE CONVERSATION DOCK (Tucked cleanly on mid-left so joystick stays clear!)
        if (hud.coopActive) {
            Column(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 8.dp),
                horizontalAlignment = Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Surface(
                    onClick = {
                        if (coopMicRecording) {
                            onToggleCoopMic()
                        } else {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                onToggleCoopMic()
                            } else {
                                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    },
                    shape = CircleShape,
                    color = if (coopMicRecording) CrimsonDanger else ElectricCyan.copy(alpha = 0.24f),
                    border = BorderStroke(
                        width = if (coopMicRecording) 2.5.dp else 1.5.dp,
                        color = if (coopMicRecording) Color.White else ElectricCyan
                    ),
                    shadowElevation = if (coopMicRecording) 8.dp else 3.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("coop_voice_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (coopMicRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (coopMicRecording) "Stop and send voice message" else "Record voice message to partner",
                            tint = if (coopMicRecording) Color.White else ElectricCyan,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Text(
                    text = if (coopMicRecording) "REC ●" else "बोल",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 10.sp
                    ),
                    color = if (coopMicRecording) CrimsonDanger else ElectricCyan
                )
                CoopQuickCalloutChip("यता आऊ!") { onSendCoopCallout("यता आऊ! Follow me!") }
                CoopQuickCalloutChip("बोस मार!") { onSendCoopCallout("बोसलाई मार! Attack Boss!") }
                CoopQuickCalloutChip("हेल्प!") { onSendCoopCallout("हेल्प चाहियो! Need help!") }
            }
        }

        // Sleek, Responsive Bottom-Right Active Tactical Combat & Clan Launch Pad!
        val armorShotReady = hud.armorShotCooldownLeft <= 0.05f
        val missileReady = hud.missileLaunchCooldownLeft <= 0.05f
        val armyFull = hud.clanArmyCount >= hud.clanArmyMax
        val armyAffordable = hud.spendableCoins >= hud.nextAllyCost || armyFull
        val turboActive = hud.turboSpeedLeft > 0.05f
        val turboReady = hud.turboCooldownLeft <= 0.05f && !turboActive
        val slideReady = hud.slideCooldownLeft <= 0.05f
        val strikeReady = hud.fastStrikeCooldownLeft <= 0.04f
        val highlightStrike = hud.onboardingStep == OnboardingStep.FAST_STRIKE
        val highlightSlide = hud.onboardingStep == OnboardingStep.SLIDE

        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 10.dp),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Row 1: Active Clan Army Summon + Armor Design-Shot Cannon + Heavy Missile Launch!
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                ActionCircleButton(
                    label = if (armyFull) "RALLY ${hud.clanArmyCount}/${hud.clanArmyMax}" else "+${hud.nextAllyLabel} ${hud.nextAllyCost}c",
                    ready = armyAffordable,
                    highlighted = armyAffordable && hud.clanArmyCount == 0,
                    activeColor = if (armyFull) ArcaneGold else ElectricCyan,
                    sizeDp = 50,
                    testTag = "clan_army_summon_button",
                    onClick = onQuickRecruitClan
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.Groups,
                            contentDescription = "Summon or Rally Clan Army",
                            tint = if (armyAffordable) AbyssBlack else ElectricCyan,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "${hud.clanArmyCount}/${hud.clanArmyMax}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold, fontSize = 9.sp),
                            color = if (armyAffordable) AbyssBlack else InkPrimary
                        )
                    }
                }

                ActionCircleButton(
                    label = if (armorShotReady) "ARMOR" else "%.1fs".format(hud.armorShotCooldownLeft),
                    ready = armorShotReady,
                    highlighted = false,
                    activeColor = Color(hud.activeArmorColorHex),
                    sizeDp = 52,
                    testTag = "armor_design_shot_button",
                    onClick = onArmorShotClick
                ) {
                    if (armorShotReady) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = "Fire Armor Design-Shot Barrage",
                            tint = AbyssBlack,
                            modifier = Modifier.size(25.dp)
                        )
                    } else {
                        Text(
                            text = "%.1f".format(hud.armorShotCooldownLeft),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(hud.activeArmorColorHex)
                        )
                    }
                }

                ActionCircleButton(
                    label = if (missileReady) "LAUNCH" else "%.1fs".format(hud.missileLaunchCooldownLeft),
                    ready = missileReady,
                    highlighted = false,
                    activeColor = Color(0xFFFF6B35),
                    sizeDp = 54,
                    testTag = "missile_launch_button",
                    onClick = onMissileLaunchClick
                ) {
                    if (missileReady) {
                        Icon(
                            imageVector = Icons.Filled.RocketLaunch,
                            contentDescription = "Launch Homing Missiles and Meteor",
                            tint = AbyssBlack,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Text(
                            text = "%.1f".format(hud.missileLaunchCooldownLeft),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFF6B35)
                        )
                    }
                }
            }

            // Row 2: Speed Turbo + Power Slide + Fast Khukuri Strike
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                ActionCircleButton(
                    label = when {
                        turboActive -> "%.1fs".format(hud.turboSpeedLeft)
                        turboReady -> "SPEED"
                        else -> "%.1fs".format(hud.turboCooldownLeft)
                    },
                    ready = turboReady || turboActive,
                    highlighted = turboActive,
                    activeColor = if (turboActive) ArcaneGold else EmeraldHealth,
                    sizeDp = 50,
                    testTag = "speed_boost_button",
                    onClick = onSpeedBoostClick
                ) {
                    if (turboReady || turboActive) {
                        Icon(
                            imageVector = Icons.Filled.Speed,
                            contentDescription = "Turbo Speed Boost",
                            tint = AbyssBlack,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(
                            text = "%.1f".format(hud.turboCooldownLeft),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = EmeraldHealth
                        )
                    }
                }

                ActionCircleButton(
                    label = if (hud.isSliding) "SLIDE!" else if (slideReady) "SLIDE" else "%.1fs".format(hud.slideCooldownLeft),
                    ready = slideReady,
                    highlighted = highlightSlide,
                    activeColor = ElectricCyan,
                    sizeDp = 54,
                    testTag = "slide_action_button",
                    onClick = onSlideClick
                ) {
                    if (slideReady) {
                        Icon(
                            imageVector = Icons.Filled.DoubleArrow,
                            contentDescription = "Slide dash",
                            tint = AbyssBlack,
                            modifier = Modifier.size(26.dp)
                        )
                    } else {
                        Text(
                            text = "%.1f".format(hud.slideCooldownLeft),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan
                        )
                    }
                }

                ActionCircleButton(
                    label = if (hud.fastStrikeComboStep > 0) "x${hud.fastStrikeComboStep}" else "STRIKE",
                    ready = strikeReady,
                    highlighted = highlightStrike,
                    activeColor = ArcaneGold,
                    sizeDp = 64,
                    testTag = "fast_strike_button",
                    onClick = onFastStrikeClick
                ) {
                    Icon(
                        imageVector = Icons.Filled.FlashOn,
                        contentDescription = "Fast strike attack",
                        tint = if (strikeReady) AbyssBlack else ArcaneGold,
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact Collapsible Offers Dropdown Strip:
 * Only visible when tapped on the top ★ badge! Lets you tap any upgrade inline or open full Armory.
 */
@Composable
private fun LiveClickableOfferBar(
    bankedCount: Int,
    choices: List<UpgradeChoice>,
    onQuickSelect: (UpgradeChoice) -> Unit,
    onOpenFullArmory: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AbyssBlack.copy(alpha = 0.90f),
        border = BorderStroke(1.4.dp, ArcaneGold),
        shadowElevation = 5.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .testTag("live_offer_bar")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            choices.take(3).forEachIndexed { idx, choice ->
                val accent = Color(choice.accentColorHex)
                val shortTitle = choice.title.split(" ").firstOrNull()?.take(7) ?: choice.title.take(7)
                Surface(
                    onClick = { onQuickSelect(choice) },
                    shape = RoundedCornerShape(9.dp),
                    color = accent.copy(alpha = 0.20f),
                    border = BorderStroke(1.1.dp, accent),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("quick_offer_chip_$idx")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = shortTitle.uppercase(),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "S${choice.nextStage}/${choice.maxStage}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            ),
                            color = accent,
                            maxLines = 1
                        )
                    }
                }
            }

            Surface(
                onClick = onOpenFullArmory,
                shape = RoundedCornerShape(9.dp),
                color = ElectricCyan.copy(alpha = 0.22f),
                border = BorderStroke(1.1.dp, ElectricCyan),
                modifier = Modifier.testTag("open_armory_button")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "ALL",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 10.sp
                        ),
                        color = ElectricCyan
                    )
                    Text(
                        text = "($bankedCount)↗",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = ArcaneGold
                    )
                }
            }
        }
    }
}

/**
 * Slim Single-Line Top Tactical Callout Pill (~28dp tall — tucked cleanly near top edge!)
 */
@Composable
private fun TacticalCoachBanner(
    callout: TacticalCallout,
    voiceSpeaking: Boolean
) {
    val accent = Color(callout.accentHex)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = AbyssBlack.copy(alpha = 0.78f),
            border = BorderStroke(1.2.dp, accent.copy(alpha = 0.9f)),
            shadowElevation = 3.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.RecordVoiceOver,
                    contentDescription = "Tactical Voice Coach",
                    tint = if (voiceSpeaking) ArcaneGold else accent,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = callout.headline,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                callout.directionTag?.let { tag ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = accent
                    ) {
                        Text(
                            text = tag,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp
                            ),
                            color = AbyssBlack,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCircleButton(
    label: String,
    ready: Boolean,
    highlighted: Boolean,
    activeColor: Color,
    sizeDp: Int,
    testTag: String,
    onClick: () -> Unit,
    iconContent: @Composable () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = if (ready) activeColor else SlateSurface.copy(alpha = 0.80f),
            border = BorderStroke(
                width = if (highlighted) 3.5.dp else 2.dp,
                color = if (highlighted) ArcaneGold else if (ready) Color.White else activeColor.copy(alpha = 0.50f)
            ),
            shadowElevation = if (ready) 6.dp else 2.dp,
            modifier = Modifier
                .size(sizeDp.dp)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                iconContent()
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp
            ),
            color = if (highlighted) ArcaneGold else if (ready) activeColor else InkSecondary
        )
    }
}

@Composable
private fun SandboxChip(label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = SlateSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.2.dp, ElectricCyan)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = ElectricCyan,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun MiniMapRadar(engine: SurvivalEngine) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = AbyssBlack.copy(alpha = 0.80f),
        border = BorderStroke(1.dp, SlateBorder),
        modifier = Modifier.size(58.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f
            val scale = 0.052f
            for (e in engine.enemies) {
                if (!e.active) continue
                val rx = cx + (e.x - engine.playerX) * scale
                val ry = cy + (e.y - engine.playerY) * scale
                if (rx in 3f..(size.width - 3f) && ry in 3f..(size.height - 3f)) {
                    val isBoss = e.isMiniBoss || e.isFinalBoss
                    drawCircle(
                        color = if (isBoss) ArcaneGold else CrimsonDanger.copy(alpha = 0.82f),
                        radius = if (isBoss) 4.2f else 1.8f,
                        center = Offset(rx, ry)
                    )
                }
            }
            for (g in engine.pickups) {
                if (!g.active) continue
                if (g.kind != PickupKind.EVOLUTION_CHEST && g.kind != PickupKind.MAJOR_POWER_OFFER) continue
                val rx = cx + (g.x - engine.playerX) * scale
                val ry = cy + (g.y - engine.playerY) * scale
                if (rx in 3f..(size.width - 3f) && ry in 3f..(size.height - 3f)) {
                    drawCircle(ArcaneGold, radius = 4.2f, center = Offset(rx, ry))
                }
            }
            // Destination Portal Beacon on MiniMap (clamped to radar edge so bearing is always visible!)
            val dest = engine.destinationDirector
            if (dest.isActive && !dest.awaitingFinalBossKill) {
                val rawDx = (dest.destX - engine.playerX) * scale
                val rawDy = (dest.destY - engine.playerY) * scale
                val maxR = (size.width * 0.5f) - 6f
                val d = sqrt(rawDx * rawDx + rawDy * rawDy).coerceAtLeast(0.01f)
                val clamped = min(d, maxR)
                val bx = cx + (rawDx / d) * clamped
                val by = cy + (rawDy / d) * clamped
                drawCircle(EmeraldHealth.copy(alpha = 0.35f), radius = 7.5f, center = Offset(bx, by))
                drawCircle(EmeraldHealth, radius = 4.6f, center = Offset(bx, by))
                drawCircle(ArcaneGold, radius = 2.1f, center = Offset(bx, by))
            }
            // Clan Army Squad Beacons on MiniMap
            for (u in engine.clanArmy.units) {
                if (!u.active) continue
                val ux = cx + (u.x - engine.playerX) * scale
                val uy = cy + (u.y - engine.playerY) * scale
                if (ux in 3f..(size.width - 3f) && uy in 3f..(size.height - 3f)) {
                    drawCircle(Color(u.kind.accentColorHex), radius = 2.6f, center = Offset(ux, uy))
                }
            }
            // Co-op Partner Beacon on MiniMap (clamped to radar edge so you never lose your friend!)
            if (engine.coopActive) {
                val rawPx = (engine.coopPartnerX - engine.playerX) * scale
                val rawPy = (engine.coopPartnerY - engine.playerY) * scale
                val maxR = (size.width * 0.5f) - 5f
                val d = sqrt(rawPx * rawPx + rawPy * rawPy).coerceAtLeast(0.01f)
                val clamped = min(d, maxR)
                val px = cx + (rawPx / d) * clamped
                val py = cy + (rawPy / d) * clamped
                drawCircle(ElectricCyan.copy(alpha = 0.4f), radius = 6.2f, center = Offset(px, py))
                drawCircle(Color.White, radius = 3.2f, center = Offset(px, py))
            }
            drawCircle(ElectricCyan, radius = 3.6f, center = Offset(cx, cy))
        }
    }
}

@Composable
private fun CoopQuickCalloutChip(
    label: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(8.dp),
        color = AbyssBlack.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.65f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp
            ),
            color = InkPrimary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        )
    }
}

// --- Screen-Edge Glowing Directional Arrows (for Destination, Major Offers, Bosses, Chests, Heals, Swarms) ---
private fun DrawScope.drawEdgeDirectionalPointers(
    engine: SurvivalEngine,
    pointers: List<EdgePointer>,
    zoom: Float,
    tick: Long,
    labelPaint: Paint
) {
    val cx = size.width * 0.5f
    val cy = size.height * 0.5f
    val padX = 56f
    val padTop = 148f
    val padBottom = 165f
    val pulse = 1f + 0.16f * sin(tick / 85_000_000.0).toFloat()

    for (ptr in pointers) {
        val dxWorld = ptr.worldX - engine.playerX
        val dyWorld = ptr.worldY - engine.playerY
        val screenX = cx + dxWorld * zoom
        val screenY = cy + dyWorld * zoom

        if (screenX in padX..(size.width - padX) && screenY in padTop..(size.height - padBottom)) {
            continue
        }

        val angle = atan2(dyWorld, dxWorld)
        val distMeters = (sqrt(dxWorld * dxWorld + dyWorld * dyWorld) / 24f).toInt().coerceAtLeast(1)
        val cosA = cos(angle)
        val sinA = sin(angle)

        val maxRx = (cx - padX).coerceAtLeast(40f)
        val maxRyTop = (cy - padTop).coerceAtLeast(40f)
        val maxRyBottom = (size.height - padBottom - cy).coerceAtLeast(40f)
        val tX = if (kotlin.math.abs(cosA) > 0.001f) maxRx / kotlin.math.abs(cosA) else Float.MAX_VALUE
        val tY = if (kotlin.math.abs(sinA) > 0.001f) {
            (if (sinA < 0f) maxRyTop else maxRyBottom) / kotlin.math.abs(sinA)
        } else Float.MAX_VALUE
        val t = min(tX, tY)

        val ax = cx + cosA * t
        val ay = cy + sinA * t
        val c = Color(ptr.colorHex)
        val isDest = ptr.kind == EdgePointerKind.DESTINATION || ptr.kind == EdgePointerKind.MAJOR_OFFER
        val ringR = if (isDest) 25f else 20f

        drawCircle(c.copy(alpha = if (isDest) 0.34f else 0.26f), (ringR + 10f) * pulse, Offset(ax, ay))
        drawCircle(AbyssBlack.copy(alpha = 0.88f), ringR, Offset(ax, ay))
        drawCircle(c, ringR, Offset(ax, ay), style = Stroke(width = if (isDest) 4.2f else 3.2f))

        val tipDist = (ringR + 10f) * pulse
        val tipX = ax + cosA * tipDist
        val tipY = ay + sinA * tipDist
        val leftX = ax + cos(angle + 2.45f) * (ringR * 0.72f)
        val leftY = ay + sin(angle + 2.45f) * (ringR * 0.72f)
        val rightX = ax + cos(angle - 2.45f) * (ringR * 0.72f)
        val rightY = ay + sin(angle - 2.45f) * (ringR * 0.72f)
        val arrowPath = Path().apply {
            moveTo(tipX, tipY)
            lineTo(leftX, leftY)
            lineTo(rightX, rightY)
            close()
        }
        drawPath(arrowPath, if (ptr.kind == EdgePointerKind.DESTINATION) ArcaneGold else c)

        labelPaint.color = if (isDest) android.graphics.Color.rgb(253, 224, 71) else android.graphics.Color.WHITE
        drawContext.canvas.nativeCanvas.drawText("${ptr.label} ${distMeters}m", ax, ay + ringR + 24f, labelPaint)
    }
}

private fun DrawScope.drawWorldGround(engine: SurvivalEngine, camX: Float, camY: Float, zoom: Float) {
    val tile = 112f
    val gridColor = Color(engine.worldDef.gridColorHex)
    val accent = Color(engine.worldDef.accentColorHex).copy(alpha = 0.14f)

    val halfW = (size.width * 0.5f) / zoom + tile
    val halfH = (size.height * 0.5f) / zoom + tile
    val minX = engine.playerX - halfW
    val maxX = engine.playerX + halfW
    val minY = engine.playerY - halfH
    val maxY = engine.playerY + halfH

    val startX = floor(minX / tile) * tile
    val startY = floor(minY / tile) * tile

    var wx = startX
    while (wx <= maxX) {
        val sx = wx - camX
        drawLine(gridColor, Offset(sx, minY - camY), Offset(sx, maxY - camY), strokeWidth = 1.5f)
        wx += tile
    }
    var wy = startY
    while (wy <= maxY) {
        val sy = wy - camY
        drawLine(gridColor, Offset(minX - camX, sy), Offset(maxX - camX, sy), strokeWidth = 1.5f)
        wy += tile
    }

    val txStart = floor(minX / tile).toInt()
    val txEnd = floor(maxX / tile).toInt()
    val tyStart = floor(minY / tile).toInt()
    val tyEnd = floor(maxY / tile).toInt()
    for (ty in tyStart..tyEnd) {
        for (tx in txStart..txEnd) {
            val h = ((tx * 73856093) xor (ty * 19349663)) and 0xF
            if (h == 3 || h == 11) {
                val sx = tx * tile - camX + tile * 0.5f
                val sy = ty * tile - camY + tile * 0.5f
                drawCircle(accent, radius = if (h == 3) 14f else 6f, center = Offset(sx, sy), style = Stroke(width = 2f))
            }
        }
    }
}

private fun DrawScope.drawZones(engine: SurvivalEngine, camX: Float, camY: Float, zoom: Float) {
    val halfW = (size.width * 0.5f) / zoom + 160f
    val halfH = (size.height * 0.5f) / zoom + 160f
    for (z in engine.zones) {
        if (!z.active) continue
        if (kotlin.math.abs(z.x - engine.playerX) > halfW + z.radius ||
            kotlin.math.abs(z.y - engine.playerY) > halfH + z.radius
        ) continue
        val sx = z.x - camX
        val sy = z.y - camY
        val c = Color(z.colorHex)
        val progress = 1f - (z.timer / z.maxTimer).coerceIn(0f, 1f)

        when (z.kind) {
            ZoneKind.ENEMY_TELEGRAPH_SLAM, ZoneKind.ENEMY_TELEGRAPH_METEOR, ZoneKind.PLAYER_METEOR_TARGET -> {
                drawCircle(c.copy(alpha = 0.22f), z.radius, Offset(sx, sy))
                drawCircle(c.copy(alpha = 0.42f), z.radius * progress, Offset(sx, sy))
                drawCircle(c.copy(alpha = 0.92f), z.radius, Offset(sx, sy), style = Stroke(width = 3.5f))
            }
            ZoneKind.PLAYER_BLACK_HOLE, ZoneKind.WORLD_VOID_RIFT -> {
                drawCircle(Color.Black.copy(alpha = 0.65f), z.radius * 0.45f, Offset(sx, sy))
                drawCircle(c.copy(alpha = 0.24f), z.radius, Offset(sx, sy))
                drawCircle(c.copy(alpha = 0.72f), z.radius * (0.55f + 0.4f * sin(z.timer * 6f)), Offset(sx, sy), style = Stroke(width = 3f))
            }
            else -> {
                drawCircle(c.copy(alpha = 0.22f), z.radius, Offset(sx, sy))
                drawCircle(c.copy(alpha = 0.58f), z.radius, Offset(sx, sy), style = Stroke(width = 2.5f))
            }
        }
    }
}

private fun DrawScope.drawTurrets(engine: SurvivalEngine, camX: Float, camY: Float) {
    for (t in engine.turrets) {
        if (!t.active) continue
        val sx = t.x - camX
        val sy = t.y - camY
        val c = if (t.evolved) CrimsonDanger else ArcaneGold
        drawCircle(c.copy(alpha = 0.14f), t.range * 0.35f, Offset(sx, sy), style = Stroke(1.5f))
        drawCircle(SlateSurface, 15f, Offset(sx, sy))
        drawCircle(c, 15f, Offset(sx, sy), style = Stroke(3.2f))
        drawLine(
            color = c,
            start = Offset(sx, sy),
            end = Offset(sx + cos(t.angle) * 22f, sy + sin(t.angle) * 22f),
            strokeWidth = if (t.evolved) 6.5f else 5f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawLightningAndShockwaves(engine: SurvivalEngine, camX: Float, camY: Float) {
    for (arc in engine.lightningArcs) {
        if (!arc.active) continue
        val alpha = (arc.life / arc.maxLife).coerceIn(0f, 1f)
        val c = Color(arc.colorHex).copy(alpha = alpha)
        val x1 = arc.x1 - camX
        val y1 = arc.y1 - camY
        val x2 = arc.x2 - camX
        val y2 = arc.y2 - camY
        val midX = (x1 + x2) * 0.5f + (Random.nextFloat() - 0.5f) * 24f
        val midY = (y1 + y2) * 0.5f + (Random.nextFloat() - 0.5f) * 24f
        val strokeW = if (arc.thick) 7f else 4f
        drawLine(c, Offset(x1, y1), Offset(midX, midY), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(c, Offset(midX, midY), Offset(x2, y2), strokeWidth = strokeW, cap = StrokeCap.Round)
        drawLine(Color.White.copy(alpha = alpha), Offset(x1, y1), Offset(midX, midY), strokeWidth = 2f)
        drawLine(Color.White.copy(alpha = alpha), Offset(midX, midY), Offset(x2, y2), strokeWidth = 2f)
    }

    for (s in engine.shockwaves) {
        if (!s.active) continue
        val alpha = (s.life / s.maxLife).coerceIn(0f, 1f)
        val c = Color(s.colorHex).copy(alpha = alpha * 0.88f)
        drawCircle(c, s.currentRadius, Offset(s.x - camX, s.y - camY), style = Stroke(width = 6f * alpha + 1.8f))
    }
}

private fun DrawScope.drawParticlesAndNumbers(engine: SurvivalEngine, camX: Float, camY: Float, paint: Paint, zoom: Float) {
    val halfW = (size.width * 0.5f) / zoom + 60f
    val halfH = (size.height * 0.5f) / zoom + 60f
    for (p in engine.particles) {
        if (!p.active) continue
        if (kotlin.math.abs(p.x - engine.playerX) > halfW || kotlin.math.abs(p.y - engine.playerY) > halfH) continue
        val sx = p.x - camX
        val sy = p.y - camY
        val alpha = (p.life / p.maxLife).coerceIn(0f, 1f)
        drawCircle(Color(p.colorHex).copy(alpha = alpha), p.radius * alpha * 1.25f, Offset(sx, sy))
    }

    val canvas = drawContext.canvas.nativeCanvas
    for (dn in engine.damageNumbers) {
        if (!dn.active) continue
        if (kotlin.math.abs(dn.x - engine.playerX) > halfW || kotlin.math.abs(dn.y - engine.playerY) > halfH) continue
        val sx = dn.x - camX
        val sy = dn.y - camY
        val alpha = ((dn.life / dn.maxLife).coerceIn(0f, 1f) * 255).toInt()
        paint.textSize = if (dn.isCrit) 28f else 21f
        paint.color = when {
            dn.isHeal -> android.graphics.Color.argb(alpha, 46, 213, 115)
            dn.isCrit -> android.graphics.Color.argb(alpha, 245, 188, 66)
            else -> android.graphics.Color.argb(alpha, 241, 245, 251)
        }
        val label = if (dn.isHeal) "+${dn.value}" else if (dn.isCrit) "${dn.value}!" else "${dn.value}"
        canvas.drawText(label, sx, sy, paint)
    }
}
