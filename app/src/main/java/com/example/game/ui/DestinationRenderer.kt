package com.example.game.ui

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.SurvivalEngine
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Renders the Monumental Castle Fortress Gate (किलाको महाद्वार) at the Stage Destination:
 * - Twin stone fortress towers with burning torches & royal clan banners
 * - Heavy iron-bound double doors that physically swing open as missions complete
 * - Glowing inner sanctuary corridor that opens up so the hero walks through into the Next Stage!
 */
fun DrawScope.drawDestinationPortalAndGuideTrail(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    tick: Long,
    labelPaint: Paint
) {
    val dest = engine.destinationDirector
    if (!dest.isActive || dest.awaitingFinalBossKill) return

    val animTime = (tick / 1_000_000_000.0).toFloat()
    val pulse = 1f + 0.08f * sin(animTime * 5.2f)
    val dx = dest.destX - engine.playerX
    val dy = dest.destY - engine.playerY
    val dist = sqrt(dx * dx + dy * dy)
    val angle = atan2(dy, dx)

    val unlocked = dest.isMissionUnlocked(engine)
    val openFrac = dest.doorOpenFraction.coerceIn(0f, 1f)
    val killsNow = dest.stageKillsProgress(engine)
    val coinsNow = dest.stageCoinsProgress(engine)
    val lockedAmber = Color(0xFFF59E0B)

    // 1. Marching Glowing Guide Chevrons leading from Hero's feet toward the Castle Gate!
    if (dist > dest.portalRadius + 24f) {
        val dirX = cos(angle)
        val dirY = sin(angle)
        val perpX = -dirY
        val perpY = dirX
        val flowShift = (animTime * 90f) % 52f

        for (step in 0 until 4) {
            val along = 62f + step * 52f + flowShift
            if (along >= dist - dest.portalRadius) break
            val wx = engine.playerX + dirX * along
            val wy = engine.playerY + dirY * along
            val sx = wx - camX
            val sy = wy - camY
            val fade = (1f - step * 0.20f).coerceIn(0.22f, 0.90f)
            val chevLen = 13f
            val chevHalfW = 14f

            val tip = Offset(sx + dirX * chevLen, sy + dirY * chevLen)
            val left = Offset(sx - dirX * 5f + perpX * chevHalfW, sy - dirY * 5f + perpY * chevHalfW)
            val right = Offset(sx - dirX * 5f - perpX * chevHalfW, sy - dirY * 5f - perpY * chevHalfW)

            val chevColor = when {
                !unlocked -> if (step % 2 == 0) lockedAmber else ArcaneGold
                step % 2 == 0 -> EmeraldHealth
                else -> ElectricCyan
            }
            drawLine(chevColor.copy(alpha = fade * 0.42f), left, tip, strokeWidth = 8.5f, cap = StrokeCap.Round)
            drawLine(chevColor.copy(alpha = fade * 0.42f), right, tip, strokeWidth = 8.5f, cap = StrokeCap.Round)
            drawLine(chevColor.copy(alpha = fade), left, tip, strokeWidth = 3.6f, cap = StrokeCap.Round)
            drawLine(chevColor.copy(alpha = fade), right, tip, strokeWidth = 3.6f, cap = StrokeCap.Round)
        }
    }

    // 2. Monumental Castle Gate Courtyard & Sky Beacon
    val sx = dest.destX - camX
    val sy = dest.destY - camY
    val r = dest.portalRadius
    val inside = dest.insideDestination && unlocked
    val primaryColor = when {
        !unlocked -> lockedAmber
        inside -> ArcaneGold
        else -> EmeraldHealth
    }

    // Towering sky light beam rising above the Fortress Arch
    drawRect(
        brush = Brush.verticalGradient(
            listOf(Color.Transparent, primaryColor.copy(alpha = if (inside) 0.45f else if (unlocked) 0.30f else 0.14f)),
            startY = sy - 270f,
            endY = sy - 20f
        ),
        topLeft = Offset(sx - r * 0.56f, sy - 270f),
        size = Size(r * 1.12f, 250f)
    )

    // Royal stone entry courtyard mat & glowing threshold ring
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryColor.copy(alpha = if (inside) 0.40f else if (unlocked) 0.25f else 0.14f),
                primaryColor.copy(alpha = 0.06f),
                Color.Transparent
            ),
            center = Offset(sx, sy + 18f),
            radius = r * 1.32f * pulse
        ),
        radius = r * 1.32f * pulse,
        center = Offset(sx, sy + 18f)
    )
    drawCircle(primaryColor.copy(alpha = 0.78f), r * 0.96f, Offset(sx, sy + 14f), style = Stroke(width = 3.2f))

    // 3. Fortress Castle Gate Architecture (Stone Arch + Twin Swinging Double Doors!)
    val gateW = 104f
    val gateH = 92f
    val gateLeft = sx - gateW * 0.5f
    val gateTop = sy - gateH * 0.68f
    val gateBottom = gateTop + gateH
    val stoneDark = Color(0xFF1E293B)
    val stoneMid = Color(0xFF334155)
    val stoneLight = Color(0xFF64748B)
    val doorWood = Color(0xFF5C3A21)
    val doorIron = Color(0xFF94A3B8)

    // Inner Glowing Sanctuary Corridor revealed behind the doors as they swing open!
    val innerGlowAlpha = (0.18f + openFrac * 0.82f).coerceIn(0f, 1f)
    drawRoundRect(
        brush = Brush.verticalGradient(
            listOf(
                if (unlocked) ElectricCyan.copy(alpha = innerGlowAlpha) else AbyssBlack,
                if (unlocked) ArcaneGold.copy(alpha = innerGlowAlpha * 0.92f) else Color(0xFF0F172A),
                if (unlocked) EmeraldHealth.copy(alpha = innerGlowAlpha * 0.72f) else AbyssBlack
            ),
            startY = gateTop,
            endY = gateBottom
        ),
        topLeft = Offset(gateLeft + 6f, gateTop + 6f),
        size = Size(gateW - 12f, gateH - 6f),
        cornerRadius = CornerRadius(42f, 42f)
    )

    // Swirling step-through light rings inside the open doorway
    if (openFrac > 0.15f) {
        val doorwayCx = sx
        val doorwayCy = gateTop + gateH * 0.54f
        drawCircle(Color.White.copy(alpha = 0.55f * openFrac), 18f * pulse * openFrac, Offset(doorwayCx, doorwayCy))
        drawCircle(ArcaneGold.copy(alpha = 0.85f * openFrac), 30f * openFrac, Offset(doorwayCx, doorwayCy), style = Stroke(width = 3.2f))
        // Light spill carpet onto the ground outside the opened door!
        val spill = Path().apply {
            moveTo(gateLeft + 12f, gateBottom)
            lineTo(gateLeft + gateW - 12f, gateBottom)
            lineTo(sx + 68f * openFrac, gateBottom + 54f)
            lineTo(sx - 68f * openFrac, gateBottom + 54f)
            close()
        }
        drawPath(
            path = spill,
            brush = Brush.verticalGradient(
                listOf(ArcaneGold.copy(alpha = 0.42f * openFrac), Color.Transparent),
                startY = gateBottom,
                endY = gateBottom + 54f
            )
        )
    }

    // Twin Heavy Iron-Bound Castle Doors that smoothly swing/part outward as openFrac goes 0 -> 1!
    val halfDoorW = (gateW - 14f) * 0.5f
    val visiblePanelW = (halfDoorW * (1f - openFrac * 0.84f)).coerceAtLeast(6f)
    val doorH = gateH - 14f
    val doorTopY = gateTop + 14f

    // Left Door Leaf
    val leftDoorX = gateLeft + 7f
    drawRoundRect(
        color = doorWood,
        topLeft = Offset(leftDoorX, doorTopY),
        size = Size(visiblePanelW, doorH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = doorIron,
        topLeft = Offset(leftDoorX, doorTopY),
        size = Size(visiblePanelW, doorH),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 2.6f)
    )
    // Iron cross bands on left door
    drawLine(doorIron, Offset(leftDoorX + 2f, doorTopY + doorH * 0.30f), Offset(leftDoorX + visiblePanelW - 2f, doorTopY + doorH * 0.30f), 3f)
    drawLine(doorIron, Offset(leftDoorX + 2f, doorTopY + doorH * 0.72f), Offset(leftDoorX + visiblePanelW - 2f, doorTopY + doorH * 0.72f), 3f)
    drawCircle(ArcaneGold, 3.6f, Offset(leftDoorX + visiblePanelW - 7f, doorTopY + doorH * 0.52f))

    // Right Door Leaf
    val rightDoorX = gateLeft + gateW - 7f - visiblePanelW
    drawRoundRect(
        color = doorWood,
        topLeft = Offset(rightDoorX, doorTopY),
        size = Size(visiblePanelW, doorH),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = doorIron,
        topLeft = Offset(rightDoorX, doorTopY),
        size = Size(visiblePanelW, doorH),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 2.6f)
    )
    drawLine(doorIron, Offset(rightDoorX + 2f, doorTopY + doorH * 0.30f), Offset(rightDoorX + visiblePanelW - 2f, doorTopY + doorH * 0.30f), 3f)
    drawLine(doorIron, Offset(rightDoorX + 2f, doorTopY + doorH * 0.72f), Offset(rightDoorX + visiblePanelW - 2f, doorTopY + doorH * 0.72f), 3f)
    drawCircle(ArcaneGold, 3.6f, Offset(rightDoorX + 7f, doorTopY + doorH * 0.52f))

    // Heavy Stone Battlement Pillars Left & Right + Royal Arch Crest
    val pillarW = 24f
    val pillarH = gateH + 22f
    val leftPillarX = gateLeft - pillarW + 4f
    val rightPillarX = gateLeft + gateW - 4f
    val pillarTopY = gateTop - 16f

    // Arch Lintel across top
    drawRoundRect(
        color = stoneMid,
        topLeft = Offset(leftPillarX, pillarTopY + 4f),
        size = Size(gateW + pillarW * 2f - 8f, 22f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    drawRoundRect(
        color = primaryColor.copy(alpha = 0.85f),
        topLeft = Offset(leftPillarX, pillarTopY + 4f),
        size = Size(gateW + pillarW * 2f - 8f, 22f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 2.2f)
    )

    // Left & Right Fortress Towers with battlements & glowing braziers
    for (px in listOf(leftPillarX, rightPillarX)) {
        drawRoundRect(stoneDark, Offset(px, pillarTopY), Size(pillarW, pillarH), CornerRadius(5f, 5f))
        drawRoundRect(stoneLight, Offset(px, pillarTopY), Size(pillarW, pillarH), CornerRadius(5f, 5f), style = Stroke(2f))
        // Battlement crenellations
        drawRect(stoneMid, Offset(px - 2f, pillarTopY - 8f), Size(9f, 10f))
        drawRect(stoneMid, Offset(px + pillarW - 7f, pillarTopY - 8f), Size(9f, 10f))
        // Flickering Torch Fire atop each tower!
        val torchX = px + pillarW * 0.5f
        val torchY = pillarTopY - 12f
        val flameR = 8f + 2.5f * sin(animTime * 14f + px)
        drawCircle(primaryColor.copy(alpha = 0.45f), flameR * 1.6f, Offset(torchX, torchY))
        drawCircle(if (unlocked) EmeraldHealth else Color(0xFFFF6B35), flameR, Offset(torchX, torchY))
        drawCircle(ArcaneGold, flameR * 0.52f, Offset(torchX, torchY - 1.5f))
    }

    // Royal Crest Emblem atop the Archway
    drawCircle(AbyssBlack, 15f, Offset(sx, pillarTopY + 14f))
    drawCircle(ArcaneGold, 15f, Offset(sx, pillarTopY + 14f), style = Stroke(2.6f))
    drawCircle(primaryColor, 7f * pulse, Offset(sx, pillarTopY + 14f))

    // Locked Chains & Padlock across the closed Castle Doors when objectives aren't done yet
    if (!unlocked) {
        drawLine(lockedAmber.copy(alpha = 0.9f), Offset(gateLeft + 8f, doorTopY + 16f), Offset(gateLeft + gateW - 8f, doorTopY + doorH - 16f), 4.2f)
        drawLine(lockedAmber.copy(alpha = 0.9f), Offset(gateLeft + gateW - 8f, doorTopY + 16f), Offset(gateLeft + 8f, doorTopY + doorH - 16f), 4.2f)
        val lockY = doorTopY + doorH * 0.50f
        drawArc(
            color = Color.White,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(sx - 9f, lockY - 17f),
            size = Size(18f, 18f),
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
        drawRoundRect(lockedAmber, Offset(sx - 12f, lockY - 6f), Size(24f, 19f), CornerRadius(4f, 4f))
        drawCircle(AbyssBlack, 3.2f, Offset(sx, lockY + 3f))
    }

    // Live 360-degree Walk-Through Progress Ring while hero is stepping into the open Castle Gate!
    if (dest.captureProgress > 0.01f) {
        drawArc(
            color = ArcaneGold,
            startAngle = -90f,
            sweepAngle = 360f * dest.captureProgress.coerceIn(0f, 1f),
            useCenter = false,
            topLeft = Offset(sx - (r + 10f), sy - (r + 10f) + 14f),
            size = Size((r + 10f) * 2f, (r + 10f) * 2f),
            style = Stroke(width = 8.5f, cap = StrokeCap.Round)
        )
    }

    // Crisp floating label above the Castle Gate
    labelPaint.textSize = 20f
    labelPaint.color = when {
        !unlocked -> android.graphics.Color.rgb(251, 191, 36)
        inside -> android.graphics.Color.rgb(253, 224, 71)
        else -> android.graphics.Color.rgb(74, 222, 128)
    }
    val bossTag = if (!dest.stageBigKillerDefeated) " · BOSS" else ""
    val labelText = when {
        !unlocked -> "CASTLE GATE LOCKED · K:$killsNow/${dest.requiredKills} · C:$coinsNow/${dest.requiredCoins}$bossTag"
        inside -> "ENTERING GATE ${(dest.captureProgress * 100).toInt()}% · भित्र पस्दै!"
        else -> "🏰 GATE OPEN · ढोकाभित्र पस् (ROUND ${dest.stageNumber})!"
    }
    drawContext.canvas.nativeCanvas.drawText(labelText, sx, pillarTopY - 26f, labelPaint)
}
