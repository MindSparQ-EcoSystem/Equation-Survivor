package com.example.game.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.data.ArmorId
import com.example.game.data.GameCatalog
import com.example.game.data.WeaponId
import com.example.game.engine.SurvivalEngine
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val SkinTone = Color(0xFFE5A97C)
private val SkinShadow = Color(0xFFC6865A)
private val BootLeather = Color(0xFF3E2723)
private val TrouserDark = Color(0xFF1E293B)
private val PatukaRed = Color(0xFFDC2626)
private val TopiBase = Color(0xFF991B1B)
private val TopiGold = Color(0xFFF5BC42)
private val TopiTeal = Color(0xFF14B8A6)
private val HairDark = Color(0xFF111827)

/**
 * Renders the animated Mario-style Nepali Strong Man hero with:
 * - Iconic Dhaka Topi, heroic mustache, eye-tracking & animated facial expressions
 * - Muscular torso with Daura tunic, Patuka waist sash & fluttering tails
 * - Snappy Mario-style running leg/arm stride cycle with vertical bounce
 * - Low power-slide tackle pose with speed streaks
 * - 3-hit Fast Strike fist/Khukuri cleave combo arcs
 */
fun DrawScope.drawNepaliStrongmanAndOrbitals(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float
) {
    val px = engine.playerX - camX
    val py = engine.playerY - camY
    val heroPrimary = Color(engine.characterDef.primaryColorHex)
    val heroAccent = Color(engine.characterDef.accentColorHex)

    // 1. Orbiting Magic Orbs (drawn behind/around character)
    engine.activeWeapons.firstOrNull { it.weaponId == WeaponId.MAGIC_ORB }?.let { slot ->
        val def = GameCatalog.weaponById(WeaponId.MAGIC_ORB)
        val orbitR = (def.baseArea + slot.level * 10f) * engine.totalAreaMultiplier() * (if (slot.evolved) 1.25f else 1f)
        val orbCount = def.baseProjectiles + (slot.level / 2) + if (slot.evolved) 3 else 0
        val orbColor = Color(if (slot.evolved) def.evolvedColorHex else def.colorHex)
        drawCircle(orbColor.copy(alpha = 0.14f), orbitR, Offset(px, py), style = Stroke(2f))
        for (i in 0 until orbCount) {
            val a = engine.orbitalAngle + (2f * PI.toFloat() * i / orbCount)
            val ox = px + cos(a) * orbitR
            val oy = py + sin(a) * orbitR
            drawCircle(orbColor.copy(alpha = 0.35f), if (slot.evolved) 20f else 14f, Offset(ox, oy))
            drawCircle(Color.White, if (slot.evolved) 8f else 5.5f, Offset(ox, oy))
        }
    }

    val dir = if (engine.facingRight) 1f else -1f
    val isSliding = engine.slideTimer > 0f
    val isStriking = engine.fastStrikeTimer > 0f
    val hurt = engine.hurtFlashTimer > 0f

    // Running bounce & stride math (Mario-style snappy stride!)
    val stride = if (engine.isMoving && !isSliding) sin(engine.runAnimCycle) * engine.moveSpeedRatio else 0f
    val bounceY = when {
        isSliding -> 8f
        engine.isMoving -> -abs(sin(engine.runAnimCycle)) * 6.5f * engine.moveSpeedRatio
        else -> sin(engine.idleBreathTime * 3.8f) * 1.8f
    }
    val leanDeg = when {
        isSliding -> -26f * dir
        isStriking -> 14f * dir
        engine.isMoving -> 11f * dir * engine.moveSpeedRatio
        else -> 0f
    }

    val isTurbo = engine.turboSpeedTimer > 0f

    // 2. Slide & Turbo Speed lines + invulnerability aura
    if (isSliding) {
        for (i in -1..1) {
            val ly = py + i * 9f + 4f
            drawLine(
                color = ElectricCyan.copy(alpha = 0.78f),
                start = Offset(px - dir * 18f, ly),
                end = Offset(px - dir * (48f + abs(i) * 9f), ly),
                strokeWidth = 3.5f,
                cap = StrokeCap.Round
            )
        }
    } else if (isTurbo) {
        val turboPulse = 0.65f + 0.35f * sin(engine.idleBreathTime * 18f)
        drawCircle(
            color = EmeraldHealth.copy(alpha = 0.24f * turboPulse),
            radius = 38f,
            center = Offset(px, py + 4f)
        )
        drawCircle(
            color = ArcaneGold.copy(alpha = 0.75f * turboPulse),
            radius = 32f,
            center = Offset(px, py + 4f),
            style = Stroke(width = 2.6f)
        )
        if (engine.isMoving) {
            for (i in -2..2) {
                val ly = py + i * 7.5f
                drawLine(
                    color = (if (i % 2 == 0) EmeraldHealth else ArcaneGold).copy(alpha = 0.72f),
                    start = Offset(px - dir * 20f, ly),
                    end = Offset(px - dir * (44f + abs(i) * 7f), ly),
                    strokeWidth = 2.8f,
                    cap = StrokeCap.Round
                )
            }
        }
    }
    if (engine.invulnTimer > 0.45f) {
        drawCircle(ElectricCyan.copy(alpha = 0.18f), 34f, Offset(px, py - 2f))
    }

    // 2b. AAA Power-Up Transformation Light Pillar & Rotating Golden Aura!
    if (engine.powerUpAnimTimer > 0f) {
        val pFrac = (engine.powerUpAnimTimer / engine.powerUpAnimMax.coerceAtLeast(0.1f)).coerceIn(0f, 1f)
        val pColor = Color(engine.powerUpColorHex)
        val beamW = 54f * pFrac + 22f
        // Vertical golden-accent ascension beam shooting up from hero
        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color.Transparent, pColor.copy(alpha = 0.42f * pFrac), ArcaneGold.copy(alpha = 0.65f * pFrac)),
                startY = py - 260f,
                endY = py + 32f
            ),
            topLeft = Offset(px - beamW * 0.5f, py - 260f),
            size = Size(beamW, 292f)
        )
        // Pulsing twin ascension rings around feet
        val ringR = 38f + (1f - pFrac) * 46f
        drawCircle(ArcaneGold.copy(alpha = pFrac * 0.85f), ringR, Offset(px, py + 8f), style = Stroke(width = 4.5f * pFrac + 1.5f))
        drawCircle(pColor.copy(alpha = pFrac * 0.45f), ringR * 0.72f, Offset(px, py), style = Stroke(width = 3f))
    }

    // 2c. Crisp Weapon Muzzle Flash Starburst when auto-firing!
    if (engine.muzzleFlashTimer > 0f) {
        val mf = (engine.muzzleFlashTimer / 0.11f).coerceIn(0f, 1f)
        val fx = px + cos(engine.muzzleFlashAngle) * 32f
        val fy = py - 4f + sin(engine.muzzleFlashAngle) * 28f
        val fc = Color(engine.muzzleFlashColorHex)
        drawCircle(fc.copy(alpha = mf * 0.55f), 20f * mf, Offset(fx, fy))
        drawCircle(Color.White.copy(alpha = mf * 0.92f), 9f * mf, Offset(fx, fy))
    }

    // 3. Ground contact shadow (scaled up for heroic presence)
    val heroScale = 1.34f
    val shadowW = (if (isSliding) 44f else (32f - abs(bounceY) * 0.8f)) * heroScale
    drawOval(
        color = AbyssBlack.copy(alpha = 0.56f),
        topLeft = Offset(px - shadowW * 0.5f, py + 22f),
        size = Size(shadowW, 13f)
    )

    // 4. Layered Strongman Character Body (Bold enlarged heroic scale!)
    withTransform({
        translate(left = px, top = py + bounceY)
        scale(scaleX = heroScale, scaleY = heroScale, pivot = Offset.Zero)
        rotate(degrees = leanDeg, pivot = Offset(0f, 8f))
    }) {
        val tunicColor = if (hurt) CrimsonDanger else heroPrimary
        val sashWave = sin(engine.runAnimCycle * 1.4f + engine.idleBreathTime * 4f) * 4f

        // Fluttering Patuka waist sash tails behind back
        val sashPath = Path().apply {
            moveTo(-dir * 8f, 4f)
            lineTo(-dir * (20f + abs(stride) * 6f), 10f + sashWave)
            lineTo(-dir * (16f + abs(stride) * 4f), 15f + sashWave * 0.6f)
            lineTo(-dir * 6f, 8f)
            close()
        }
        drawPath(sashPath, PatukaRed)

        // Back Arm
        val backArmAngle = if (isSliding) -0.9f else -stride * 0.95f
        val backHandX = -dir * 7f + dir * sin(backArmAngle) * 14f
        val backHandY = -2f + cos(backArmAngle) * 12f
        drawLine(SkinShadow, Offset(-dir * 8f, -6f), Offset(backHandX, backHandY), strokeWidth = 7.5f, cap = StrokeCap.Round)
        drawCircle(ArcaneGold, 3.8f, Offset(backHandX, backHandY))

        // Legs & Strongman Boots
        if (isSliding) {
            // Back bent leg
            drawLine(TrouserDark, Offset(-dir * 4f, 8f), Offset(-dir * 13f, 15f), strokeWidth = 8.5f, cap = StrokeCap.Round)
            drawRoundRect(BootLeather, Offset(-dir * 18f - 4f, 13f), Size(12f, 7f), CornerRadius(3f, 3f))
            // Extended front power-slide leg with bright boot strike!
            drawLine(TrouserDark, Offset(dir * 3f, 8f), Offset(dir * 22f, 13f), strokeWidth = 9f, cap = StrokeCap.Round)
            drawRoundRect(BootLeather, Offset(dir * 22f - 5f, 9f), Size(13f, 8f), CornerRadius(3f, 3f))
            drawCircle(ElectricCyan.copy(alpha = 0.7f), 5f, Offset(dir * 26f, 14f))
        } else {
            val legSwing = stride * 12f
            val backFootX = -dir * 3f - dir * legSwing
            val backFootY = 18f - abs(stride) * 3f
            val frontFootX = dir * 3f + dir * legSwing
            val frontFootY = 18f - abs(stride) * 4f

            // Back leg + boot
            drawLine(TrouserDark.copy(alpha = 0.85f), Offset(-dir * 4f, 7f), Offset(backFootX, backFootY), strokeWidth = 8f, cap = StrokeCap.Round)
            drawRoundRect(BootLeather, Offset(backFootX - 6f + dir * 2f, backFootY - 2f), Size(13f, 7f), CornerRadius(3f, 3f))

            // Front leg + boot
            drawLine(TrouserDark, Offset(dir * 4f, 7f), Offset(frontFootX, frontFootY), strokeWidth = 8.5f, cap = StrokeCap.Round)
            drawRoundRect(BootLeather, Offset(frontFootX - 6f + dir * 2f, frontFootY - 2f), Size(13f, 7f), CornerRadius(3f, 3f))
        }

        // Broad Muscular Strongman Torso (V-taper Daura Vest + Equipped Armor Plate!)
        val hasArmorSuit = engine.equippedArmorDef.id != ArmorId.CLOTH_DAURA
        val armorPlateColor = Color(engine.equippedArmorDef.colorHex)
        val torsoPath = Path().apply {
            moveTo(-14f, -12f)
            lineTo(14f, -12f)
            lineTo(10f, 8f)
            lineTo(-10f, 8f)
            close()
        }
        drawPath(torsoPath, if (hurt) CrimsonDanger else if (hasArmorSuit) armorPlateColor else tunicColor)
        drawPath(torsoPath, AbyssBlack.copy(alpha = 0.65f), style = Stroke(width = 1.8f))

        if (hasArmorSuit) {
            // Sculpted Armored Shoulder Pauldrons & Center Chest Crest
            drawCircle(armorPlateColor, 6.2f, Offset(-12f, -9f))
            drawCircle(ArcaneGold, 6.2f, Offset(-12f, -9f), style = Stroke(1.5f))
            drawCircle(armorPlateColor, 6.2f, Offset(12f, -9f))
            drawCircle(ArcaneGold, 6.2f, Offset(12f, -9f), style = Stroke(1.5f))
            drawCircle(ArcaneGold.copy(alpha = 0.9f), 3.6f, Offset(dir * 2f, -4f))
        }

        // Diagonal golden heroic strap & V-collar detail
        drawLine(heroAccent, Offset(-dir * 10f, -11f), Offset(dir * 8f, 5f), strokeWidth = 3f)
        drawLine(Color.White.copy(alpha = 0.65f), Offset(0f, -11f), Offset(dir * 5f, -4f), strokeWidth = 2f)

        // Nepali Patuka Waist Sash + Golden Emblem Buckle
        drawRoundRect(PatukaRed, Offset(-11f, 3f), Size(22f, 6.5f), CornerRadius(2f, 2f))
        drawCircle(ArcaneGold, 3.2f, Offset(dir * 2f, 6.2f))

        // Expressive Head & Face Movement
        val headY = -20f
        val headX = dir * 1.5f
        // Neck & Jaw
        drawCircle(SkinTone, 11.5f, Offset(headX, headY))
        drawCircle(SkinShadow, 11.5f, Offset(headX, headY), style = Stroke(width = 1.5f))

        // Sideburn & Hair back
        drawArc(
            color = HairDark,
            startAngle = if (engine.facingRight) 125f else -25f,
            sweepAngle = 80f,
            useCenter = false,
            topLeft = Offset(headX - 11f, headY - 11f),
            size = Size(22f, 22f),
            style = Stroke(width = 4.2f, cap = StrokeCap.Round)
        )

        // Face Tracking Offset (eyes & facial features shift with lookDir!)
        val eyeShiftX = (engine.lookDirX * 2.2f).coerceIn(-2.5f, 2.5f)
        val eyeShiftY = (engine.lookDirY * 1.8f).coerceIn(-2f, 2f)
        val faceCenterX = headX + dir * 4.2f + eyeShiftX * 0.45f
        val eyeY = headY - 1.5f + eyeShiftY * 0.5f

        // Occasional natural blink
        val blinking = ((engine.idleBreathTime * 1.1f) % 4.2f) > 4.08f && !isStriking && !isSliding
        if (blinking) {
            drawLine(HairDark, Offset(faceCenterX - 3.5f, eyeY), Offset(faceCenterX + 0.5f, eyeY), 2f)
            drawLine(HairDark, Offset(faceCenterX + 2.2f, eyeY), Offset(faceCenterX + 5.2f, eyeY), 2f)
        } else {
            // Expressive whites + tracking pupils
            drawCircle(Color.White, 2.7f, Offset(faceCenterX - 1.4f, eyeY))
            drawCircle(Color.White, 2.4f, Offset(faceCenterX + 3.8f, eyeY))
            drawCircle(AbyssBlack, 1.4f, Offset(faceCenterX - 1.4f + eyeShiftX * 0.35f, eyeY + eyeShiftY * 0.35f))
            drawCircle(AbyssBlack, 1.3f, Offset(faceCenterX + 3.8f + eyeShiftX * 0.35f, eyeY + eyeShiftY * 0.35f))
        }

        // Determined Strongman Eyebrows (angle fiercer during Strike/Slide)
        val browTilt = if (isStriking || isSliding) 2.2f else 1.0f
        drawLine(
            HairDark,
            Offset(faceCenterX - 4.2f, eyeY - 4.2f - dir * browTilt * 0.5f),
            Offset(faceCenterX + 1.2f, eyeY - 3.2f + dir * browTilt * 0.4f),
            strokeWidth = 2.2f,
            cap = StrokeCap.Round
        )
        drawLine(
            HairDark,
            Offset(faceCenterX + 2.0f, eyeY - 3.4f),
            Offset(faceCenterX + 6.0f, eyeY - 4.5f),
            strokeWidth = 2.0f,
            cap = StrokeCap.Round
        )

        // Proud Heroic Nepali Mustache (जुँगा!)
        val stacheY = headY + 3.6f + eyeShiftY * 0.3f
        val stachePath = Path().apply {
            moveTo(faceCenterX - 5.2f, stacheY + 1.2f)
            quadraticTo(faceCenterX - 1.5f, stacheY - 2.4f, faceCenterX + 1.4f, stacheY + 0.2f)
            quadraticTo(faceCenterX + 4.2f, stacheY - 2.2f, faceCenterX + 7.0f, stacheY + 1.2f)
            quadraticTo(faceCenterX + 2.0f, stacheY + 3.2f, faceCenterX - 5.2f, stacheY + 1.2f)
            close()
        }
        drawPath(stachePath, HairDark)

        // Dynamic Mouth (Battle Shout on Fast Strike, Grin when Running)
        if (isStriking) {
            drawOval(
                color = Color(0xFF7F1D1D),
                topLeft = Offset(faceCenterX - 1.5f, stacheY + 1.8f),
                size = Size(5.5f, 4.8f)
            )
        } else if (isSliding) {
            drawLine(Color.White, Offset(faceCenterX - 1.5f, stacheY + 3.2f), Offset(faceCenterX + 4f, stacheY + 3.2f), 2.2f)
        }

        // Iconic Slanted Nepali Dhaka Topi (ढाका टोपी)
        val topiPath = Path().apply {
            moveTo(headX - 11.5f, headY - 7f)
            lineTo(headX + 11.5f, headY - 7f)
            lineTo(headX + (if (engine.facingRight) 9f else 12f), headY - 19f)
            lineTo(headX + (if (engine.facingRight) -11f else -8f), headY - 16f)
            close()
        }
        drawPath(topiPath, TopiBase)
        // Geometric Dhaka weave stripes (Gold & Teal diamonds)
        drawLine(TopiGold, Offset(headX - 9f, headY - 10.5f), Offset(headX + 9f, headY - 10.5f), 2.4f)
        drawLine(TopiTeal, Offset(headX - 8f, headY - 14f), Offset(headX + 8.5f, headY - 14.5f), 2.2f)
        drawCircle(TopiGold, 1.8f, Offset(headX, headY - 12.2f))
        drawCircle(ElectricCyan, 1.5f, Offset(headX + dir * 4.5f, headY - 12.2f))
        drawPath(topiPath, AbyssBlack.copy(alpha = 0.7f), style = Stroke(width = 1.4f))

        // Front Muscular Arm + Fast Strike Punch / Khukuri Swing!
        val shoulderX = dir * 8f
        val shoulderY = -6f
        val (frontHandX, frontHandY) = when {
            isStriking -> {
                val punchExt = 24f + if (engine.fastStrikeComboStep == 3) 6f else 0f
                Pair(shoulderX + dir * punchExt, shoulderY - 3f + if (engine.fastStrikeComboStep == 2) -8f else 2f)
            }
            isSliding -> Pair(shoulderX + dir * 13f, shoulderY + 6f)
            else -> {
                val armAngle = stride * 1.05f
                Pair(shoulderX + dir * sin(armAngle) * 14f, shoulderY + cos(armAngle) * 12f)
            }
        }
        // Muscular bicep & forearm
        drawLine(SkinTone, Offset(shoulderX, shoulderY), Offset(frontHandX, frontHandY), strokeWidth = 8.5f, cap = StrokeCap.Round)
        // Golden Strongman Bracer & Fist
        drawCircle(ArcaneGold, 4.8f, Offset(frontHandX, frontHandY))
        drawCircle(SkinTone, 3.0f, Offset(frontHandX + dir * 1.5f, frontHandY))

        // Curved Nepali Khukuri Blade held in front hand during Fast Strike!
        if (isStriking) {
            val bladePath = Path().apply {
                moveTo(frontHandX, frontHandY)
                quadraticTo(frontHandX + dir * 12f, frontHandY - 10f, frontHandX + dir * 22f, frontHandY - 3f)
                quadraticTo(frontHandX + dir * 13f, frontHandY + 2f, frontHandX, frontHandY + 2f)
                close()
            }
            drawPath(bladePath, Color(0xFFF8FAFC))
            drawPath(bladePath, ArcaneGold, style = Stroke(width = 1.6f))
        }
    }

    // 5. Fast Strike Explosive Cleave Smear Arc (world-oriented toward aim angle!)
    if (isStriking) {
        val t = (engine.fastStrikeTimer / 0.28f).coerceIn(0f, 1f)
        val isFinisher = engine.fastStrikeComboStep == 3
        val arcR = if (isFinisher) 96f else 72f
        val sweepDeg = if (isFinisher) 210f else 118f
        val centerDeg = (engine.fastStrikeAngle * 180f / PI.toFloat())
        val arcColor = if (isFinisher) ArcaneGold else Color(0xFFFF6B35)

        drawArc(
            color = arcColor.copy(alpha = t * 0.85f),
            startAngle = centerDeg - sweepDeg * 0.5f,
            sweepAngle = sweepDeg,
            useCenter = false,
            topLeft = Offset(px - arcR, py - arcR),
            size = Size(arcR * 2f, arcR * 2f),
            style = Stroke(width = if (isFinisher) 15f * t else 10f * t, cap = StrokeCap.Round)
        )
        drawArc(
            color = Color.White.copy(alpha = t * 0.9f),
            startAngle = centerDeg - sweepDeg * 0.35f,
            sweepAngle = sweepDeg * 0.7f,
            useCenter = false,
            topLeft = Offset(px - arcR * 0.88f, py - arcR * 0.88f),
            size = Size(arcR * 1.76f, arcR * 1.76f),
            style = Stroke(width = 4f * t, cap = StrokeCap.Round)
        )
    }

    // 6. Crisp World-Space HP Bar under Boots
    val hpRatio = (engine.playerHp / engine.playerMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val barW = 58f
    drawRect(AbyssBlack.copy(alpha = 0.85f), Offset(px - barW * 0.5f, py + 39f), Size(barW, 6.5f))
    drawRect(if (hpRatio > 0.3f) EmeraldHealth else CrimsonDanger, Offset(px - barW * 0.5f, py + 39f), Size(barW * hpRatio, 6.5f))
}

/**
 * Renders the live 2-Player Co-op Teammate hero on the same 2D battlefield with
 * cyan ally aura, equipped armor plate, Dhaka Topi, floating name tag, and live HP bar!
 */
fun DrawScope.drawCoopPartnerHero(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    labelPaint: android.graphics.Paint
) {
    if (!engine.coopActive) return
    val px = engine.coopPartnerX - camX
    val py = engine.coopPartnerY - camY
    val dir = if (engine.coopPartnerFacingRight) 1f else -1f
    val partnerArmor = GameCatalog.armorByName(engine.coopPartnerArmorId)
    val armorColor = Color(partnerArmor.colorHex)
    val bounceY = sin(engine.idleBreathTime * 5.2f) * 2.6f

    // Glowing Ally Co-op Ring
    drawCircle(ElectricCyan.copy(alpha = 0.18f), 34f, Offset(px, py + 12f))
    drawCircle(ElectricCyan.copy(alpha = 0.82f), 28f, Offset(px, py + 12f), style = Stroke(width = 2.6f))

    // Shadow
    drawOval(
        color = AbyssBlack.copy(alpha = 0.52f),
        topLeft = Offset(px - 22f, py + 22f),
        size = Size(44f, 12f)
    )

    withTransform({
        translate(left = px, top = py + bounceY)
        scale(scaleX = 1.26f, scaleY = 1.26f, pivot = Offset.Zero)
    }) {
        // Legs & Boots
        drawLine(TrouserDark, Offset(-5f, 7f), Offset(-7f, 18f), strokeWidth = 8f, cap = StrokeCap.Round)
        drawLine(TrouserDark, Offset(5f, 7f), Offset(7f, 18f), strokeWidth = 8f, cap = StrokeCap.Round)
        drawRoundRect(BootLeather, Offset(-12f, 16f), Size(11f, 6.5f), CornerRadius(3f, 3f))
        drawRoundRect(BootLeather, Offset(2f, 16f), Size(11f, 6.5f), CornerRadius(3f, 3f))

        // Muscular Torso with Partner's Armor Plate
        val torso = Path().apply {
            moveTo(-13f, -12f)
            lineTo(13f, -12f)
            lineTo(9f, 8f)
            lineTo(-9f, 8f)
            close()
        }
        drawPath(torso, if (partnerArmor.id == ArmorId.CLOTH_DAURA) ElectricCyan else armorColor)
        drawPath(torso, AbyssBlack.copy(alpha = 0.7f), style = Stroke(width = 1.8f))
        drawRoundRect(PatukaRed, Offset(-10f, 3f), Size(20f, 6f), CornerRadius(2f, 2f))
        drawCircle(ArcaneGold, 3f, Offset(dir * 2f, 6f))

        // Head & Cyan-Gold Dhaka Topi
        val headY = -20f
        drawCircle(SkinTone, 11f, Offset(dir * 1.5f, headY))
        drawCircle(Color.White, 2.3f, Offset(dir * 5f, headY - 1.5f))
        drawCircle(AbyssBlack, 1.2f, Offset(dir * 5.4f, headY - 1.5f))
        val topi = Path().apply {
            moveTo(-10f, headY - 7f)
            lineTo(10f, headY - 7f)
            lineTo(9f, headY - 18f)
            lineTo(-9f, headY - 15f)
            close()
        }
        drawPath(topi, ElectricCyan)
        drawLine(ArcaneGold, Offset(-8f, headY - 11f), Offset(8f, headY - 11f), 2.4f)
        drawPath(topi, AbyssBlack.copy(alpha = 0.7f), style = Stroke(width = 1.4f))

        // Arms
        drawLine(SkinTone, Offset(dir * 8f, -6f), Offset(dir * 17f, 2f), strokeWidth = 7.5f, cap = StrokeCap.Round)
        drawCircle(ArcaneGold, 4.2f, Offset(dir * 17f, 2f))
    }

    // Floating Partner Name Badge
    labelPaint.textSize = 22f
    labelPaint.color = android.graphics.Color.rgb(56, 232, 255)
    drawContext.canvas.nativeCanvas.drawText(
        engine.coopPartnerName.take(14),
        px,
        py - 56f,
        labelPaint
    )

    // Live Partner HP Bar
    val hpRatio = (engine.coopPartnerHp / engine.coopPartnerMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
    val barW = 54f
    drawRect(AbyssBlack.copy(alpha = 0.85f), Offset(px - barW * 0.5f, py + 38f), Size(barW, 6f))
    drawRect(if (hpRatio > 0.3f) ElectricCyan else CrimsonDanger, Offset(px - barW * 0.5f, py + 38f), Size(barW * hpRatio, 6f))
}

