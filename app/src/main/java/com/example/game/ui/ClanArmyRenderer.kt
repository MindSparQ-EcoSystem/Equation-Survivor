package com.example.game.ui

import android.graphics.Paint
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import com.example.game.engine.AllyKind
import com.example.game.engine.SurvivalEngine
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders the player's live Clash/Clan Army Squad on the 2D battlefield:
 * - War Clone (glowing cyan hologram Nepali strongman with Khukuri slash arc)
 * - Royal Archer (emerald hooded marksman with glowing recurve bow)
 * - Iron Titan (heavy gold-armored castle-breaker with tower shield & warhammer)
 */
fun DrawScope.drawClanArmyUnits(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    labelPaint: Paint
) {
    val rallyActive = engine.clanArmy.rallyCryTimer > 0f
    for (u in engine.clanArmy.units) {
        if (!u.active) continue
        val sx = u.x - camX
        val sy = u.y - camY
        val accent = Color(u.kind.accentColorHex)
        val dir = if (u.facingRight) 1f else -1f
        val bounceY = -abs(sin(u.animCycle)) * 4.5f
        val unitScale = when (u.kind) {
            AllyKind.IRON_TITAN -> 1.32f
            AllyKind.CLONE_WARRIOR -> 1.02f
            AllyKind.ARCHER_SQUAD -> 0.96f
        }

        // Ground shadow & Clan Ally aura ring
        drawOval(
            color = AbyssBlack.copy(alpha = 0.45f),
            topLeft = Offset(sx - 18f * unitScale, sy + 14f * unitScale),
            size = Size(36f * unitScale, 10f * unitScale)
        )
        drawCircle(
            color = (if (rallyActive) ArcaneGold else accent).copy(alpha = if (rallyActive) 0.34f else 0.18f),
            radius = 24f * unitScale,
            center = Offset(sx, sy + 6f)
        )
        drawCircle(
            color = if (rallyActive) ArcaneGold else accent.copy(alpha = 0.85f),
            radius = 20f * unitScale,
            center = Offset(sx, sy + 6f),
            style = Stroke(width = if (rallyActive) 2.8f else 2f)
        )

        withTransform({
            translate(left = sx, top = sy + bounceY)
            scale(scaleX = unitScale, scaleY = unitScale, pivot = Offset.Zero)
        }) {
            when (u.kind) {
                AllyKind.CLONE_WARRIOR -> {
                    // Legs
                    drawLine(Color(0xFF0E7490), Offset(-4f, 6f), Offset(-6f, 16f), 6.5f, StrokeCap.Round)
                    drawLine(Color(0xFF0E7490), Offset(4f, 6f), Offset(6f, 16f), 6.5f, StrokeCap.Round)
                    // Glowing Hologram Daura Torso
                    val torso = Path().apply {
                        moveTo(-11f, -10f)
                        lineTo(11f, -10f)
                        lineTo(8f, 7f)
                        lineTo(-8f, 7f)
                        close()
                    }
                    drawPath(torso, ElectricCyan.copy(alpha = 0.85f))
                    drawPath(torso, Color.White.copy(alpha = 0.7f), style = Stroke(1.6f))
                    drawRoundRect(ArcaneGold, Offset(-8f, 2f), Size(16f, 4.5f), CornerRadius(2f, 2f))
                    // Head & Dhaka Topi
                    drawCircle(Color(0xFFE0F2FE), 9f, Offset(dir * 1f, -17f))
                    val topi = Path().apply {
                        moveTo(-8f, -22f)
                        lineTo(8f, -22f)
                        lineTo(7f, -31f)
                        lineTo(-7f, -29f)
                        close()
                    }
                    drawPath(topi, Color(0xFF0284C7))
                    drawLine(ArcaneGold, Offset(-6f, -26f), Offset(6f, -26f), 2f)
                    // Glowing Khukuri Sword
                    drawLine(Color.White, Offset(dir * 9f, -2f), Offset(dir * 20f, -9f), 4f, StrokeCap.Round)
                }
                AllyKind.ARCHER_SQUAD -> {
                    // Emerald Ranger Cloak & Legs
                    drawLine(Color(0xFF14532D), Offset(-4f, 6f), Offset(-5f, 16f), 5.5f, StrokeCap.Round)
                    drawLine(Color(0xFF14532D), Offset(4f, 6f), Offset(5f, 16f), 5.5f, StrokeCap.Round)
                    val cloak = Path().apply {
                        moveTo(-10f, -10f)
                        lineTo(10f, -10f)
                        lineTo(12f, 9f)
                        lineTo(-12f, 9f)
                        close()
                    }
                    drawPath(cloak, EmeraldHealth)
                    drawPath(cloak, AbyssBlack.copy(alpha = 0.65f), style = Stroke(1.5f))
                    // Head & Emerald Hood
                    drawCircle(Color(0xFFE5A97C), 8.2f, Offset(dir * 1f, -16f))
                    val hood = Path().apply {
                        moveTo(-9f, -17f)
                        lineTo(0f, -29f)
                        lineTo(9f, -17f)
                        close()
                    }
                    drawPath(hood, Color(0xFF15803D))
                    // Glowing Recurve Bow
                    drawArc(
                        color = ArcaneGold,
                        startAngle = if (dir > 0f) -75f else 105f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(dir * 6f - 10f, -14f),
                        size = Size(20f, 24f),
                        style = Stroke(width = 3.2f, cap = StrokeCap.Round)
                    )
                }
                AllyKind.IRON_TITAN -> {
                    // Armored Heavy Legs
                    drawRoundRect(Color(0xFF334155), Offset(-10f, 5f), Size(8f, 13f), CornerRadius(3f, 3f))
                    drawRoundRect(Color(0xFF334155), Offset(2f, 5f), Size(8f, 13f), CornerRadius(3f, 3f))
                    // Heavy Golden-Steel Plate Chest
                    drawRoundRect(Color(0xFF475569), Offset(-15f, -13f), Size(30f, 21f), CornerRadius(6f, 6f))
                    drawRoundRect(ArcaneGold, Offset(-15f, -13f), Size(30f, 21f), CornerRadius(6f, 6f), style = Stroke(2.4f))
                    // Horned Royal Helmet
                    drawCircle(Color(0xFF94A3B8), 10f, Offset(0f, -20f))
                    drawRect(ArcaneGold, Offset(-7f, -22f), Size(14f, 4f))
                    // Massive Tower Shield & Warhammer
                    drawRoundRect(
                        color = ArcaneGold,
                        topLeft = Offset(dir * 11f - 5f, -12f),
                        size = Size(10f, 22f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawLine(Color(0xFFCBD5E1), Offset(-dir * 10f, -4f), Offset(-dir * 21f, -15f), 4.5f, StrokeCap.Round)
                    drawRoundRect(ArcaneGold, Offset(-dir * 25f - 5f, -21f), Size(11f, 9f), CornerRadius(2f, 2f))
                }
            }
        }

        // Attack slash flash arc
        if (u.slashFlashTimer > 0f) {
            val ax = sx + cos(u.slashAngle) * 26f
            val ay = sy + sin(u.slashAngle) * 26f
            drawCircle(accent.copy(alpha = 0.65f), 16f, Offset(ax, ay), style = Stroke(3.2f))
        }

        // Crisp Troop Tag + Mini Life Bar
        labelPaint.textSize = 15f
        labelPaint.color = android.graphics.Color.WHITE
        drawContext.canvas.nativeCanvas.drawText(u.kind.shortLabel, sx, sy - 34f * unitScale, labelPaint)

        val lifeFrac = (u.lifeLeft / u.maxLife.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val barW = 34f
        drawRect(AbyssBlack.copy(alpha = 0.8f), Offset(sx - barW * 0.5f, sy + 24f * unitScale), Size(barW, 4f))
        drawRect(accent, Offset(sx - barW * 0.5f, sy + 24f * unitScale), Size(barW * lifeFrac, 4f))
    }
}
