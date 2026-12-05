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
import com.example.game.data.EnemyClass
import com.example.game.engine.PickupKind
import com.example.game.engine.ProjectileKind
import com.example.game.engine.SurvivalEngine
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.CrimsonDanger
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldHealth
import com.example.ui.theme.VoidViolet
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Renders unmistakable, animated, role-distinct enemies so players immediately recognize
 * Swarmers, Armored Tanks, Ranged Shooters, Explosive Bombers, Summoners, Elites & Bosses.
 */
fun DrawScope.drawExpressiveEnemies(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    zoom: Float,
    tick: Long,
    rolePaint: Paint
) {
    val halfW = (size.width * 0.5f) / zoom + 110f
    val halfH = (size.height * 0.5f) / zoom + 110f
    val animTime = (tick / 1_000_000_000.0).toFloat()

    for (e in engine.enemies) {
        if (!e.active) continue
        if (abs(e.x - engine.playerX) > halfW || abs(e.y - engine.playerY) > halfH) continue

        val sx = e.x - camX
        val sy = e.y - camY
        val r = e.radius
        val bob = sin(animTime * 9f + e.aiFrameOffset * 2.1f) * (if (e.isFinalBoss || e.isMiniBoss) 3.5f else 2.4f)
        val bodyY = sy + bob

        val baseColor = when {
            e.hitFlashTimer > 0f -> Color.White
            e.chillTimer > 0f -> Color(0xFF7DD3FC)
            else -> Color(e.colorHex)
        }
        val trimColor = Color(e.trimColorHex)
        val ang = atan2(engine.playerY - e.y, engine.playerX - e.x)
        val dirX = cos(ang)
        val dirY = sin(ang)

        // Ground shadow for crisp 3D depth separation from floor
        drawOval(
            color = AbyssBlack.copy(alpha = 0.48f),
            topLeft = Offset(sx - r * 0.92f, sy + r * 0.68f),
            size = Size(r * 1.84f, r * 0.52f)
        )

        // Special aura under Elites & Bosses
        if (e.isFinalBoss || e.isMiniBoss) {
            val pulse = 1f + 0.14f * sin(animTime * 6f)
            drawCircle(CrimsonDanger.copy(alpha = 0.22f), (r + 18f) * pulse, Offset(sx, bodyY))
            drawCircle(ArcaneGold.copy(alpha = 0.72f), r + 9f, Offset(sx, bodyY), style = Stroke(width = 3.2f))
        } else if (e.enemyClass == EnemyClass.ELITE) {
            val pulse = 1f + 0.12f * sin(animTime * 8f)
            drawCircle(ArcaneGold.copy(alpha = 0.24f), (r + 12f) * pulse, Offset(sx, bodyY))
            drawCircle(ArcaneGold, r + 5f, Offset(sx, bodyY), style = Stroke(width = 2.4f))
        }

        when (e.enemyClass) {
            EnemyClass.FINAL_BOSS, EnemyClass.MINI_BOSS -> {
                // Massive Horned Armored Titan Silhouette
                // Curved boss horns
                val leftHorn = Path().apply {
                    moveTo(sx - r * 0.65f, bodyY - r * 0.55f)
                    quadraticTo(sx - r * 1.25f, bodyY - r * 1.15f, sx - r * 0.75f, bodyY - r * 1.45f)
                    lineTo(sx - r * 0.35f, bodyY - r * 0.78f)
                    close()
                }
                val rightHorn = Path().apply {
                    moveTo(sx + r * 0.65f, bodyY - r * 0.55f)
                    quadraticTo(sx + r * 1.25f, bodyY - r * 1.15f, sx + r * 0.75f, bodyY - r * 1.45f)
                    lineTo(sx + r * 0.35f, bodyY - r * 0.78f)
                    close()
                }
                drawPath(leftHorn, ArcaneGold)
                drawPath(rightHorn, ArcaneGold)

                // Heavy armored torso
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(sx - r, bodyY - r * 0.92f),
                    size = Size(r * 2f, r * 1.84f),
                    cornerRadius = CornerRadius(r * 0.42f, r * 0.42f)
                )
                drawRoundRect(
                    color = ArcaneGold,
                    topLeft = Offset(sx - r, bodyY - r * 0.92f),
                    size = Size(r * 2f, r * 1.84f),
                    cornerRadius = CornerRadius(r * 0.42f, r * 0.42f),
                    style = Stroke(width = if (e.isFinalBoss) 4.5f else 3.2f)
                )
                // Shoulder armor plates
                drawCircle(trimColor, r * 0.42f, Offset(sx - r * 0.85f, bodyY - r * 0.25f))
                drawCircle(trimColor, r * 0.42f, Offset(sx + r * 0.85f, bodyY - r * 0.25f))

                // Fierce glowing twin boss eyes + jagged mouth
                val ex = sx + dirX * r * 0.22f
                val ey = bodyY - r * 0.18f + dirY * r * 0.14f
                drawCircle(Color(0xFFFFF176), r * 0.17f, Offset(ex - r * 0.26f, ey))
                drawCircle(Color(0xFFFFF176), r * 0.17f, Offset(ex + r * 0.26f, ey))
                drawCircle(CrimsonDanger, r * 0.08f, Offset(ex - r * 0.26f, ey))
                drawCircle(CrimsonDanger, r * 0.08f, Offset(ex + r * 0.26f, ey))
                // Jagged grin
                drawLine(AbyssBlack, Offset(ex - r * 0.35f, ey + r * 0.36f), Offset(ex + r * 0.35f, ey + r * 0.36f), strokeWidth = 4.5f)
            }

            EnemyClass.TANK -> {
                // Heavy Armored Brute with Shoulder Shields & Visor Slit
                drawRoundRect(
                    color = baseColor,
                    topLeft = Offset(sx - r * 1.05f, bodyY - r * 0.95f),
                    size = Size(r * 2.1f, r * 1.9f),
                    cornerRadius = CornerRadius(r * 0.35f, r * 0.35f)
                )
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.72f),
                    topLeft = Offset(sx - r * 1.05f, bodyY - r * 0.95f),
                    size = Size(r * 2.1f, r * 1.9f),
                    cornerRadius = CornerRadius(r * 0.35f, r * 0.35f),
                    style = Stroke(width = 3.2f)
                )
                // Shield crest on chest
                drawRoundRect(
                    color = trimColor,
                    topLeft = Offset(sx - r * 0.52f, bodyY - r * 0.2f),
                    size = Size(r * 1.04f, r * 0.85f),
                    cornerRadius = CornerRadius(5f, 5f)
                )
                // Glowing dark visor slit
                drawRoundRect(
                    color = AbyssBlack,
                    topLeft = Offset(sx - r * 0.62f, bodyY - r * 0.56f),
                    size = Size(r * 1.24f, r * 0.28f),
                    cornerRadius = CornerRadius(4f, 4f)
                )
                drawCircle(CrimsonDanger, r * 0.11f, Offset(sx - r * 0.24f + dirX * 2f, bodyY - r * 0.42f))
                drawCircle(CrimsonDanger, r * 0.11f, Offset(sx + r * 0.24f + dirX * 2f, bodyY - r * 0.42f))
            }

            EnemyClass.EXPLODER -> {
                // Pulsing Spiked Bomb Fiend (impossible to mistake!)
                val flash = 0.55f + 0.45f * sin(animTime * 16f)
                // Danger blast preview ring
                drawCircle(CrimsonDanger.copy(alpha = 0.20f * flash), r * 1.65f, Offset(sx, bodyY), style = Stroke(width = 2.2f))
                // 8 warning spikes rotating
                val rot = animTime * 3.5f
                for (k in 0 until 8) {
                    val sa = rot + k * (PI.toFloat() / 4f)
                    drawLine(
                        color = ArcaneGold,
                        start = Offset(sx + cos(sa) * r * 0.7f, bodyY + sin(sa) * r * 0.7f),
                        end = Offset(sx + cos(sa) * r * 1.32f, bodyY + sin(sa) * r * 1.32f),
                        strokeWidth = 3.5f,
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(baseColor, r, Offset(sx, bodyY))
                drawCircle(CrimsonDanger.copy(alpha = flash), r * 0.56f, Offset(sx, bodyY))
                drawCircle(Color.White, r * 0.24f, Offset(sx, bodyY))
            }

            EnemyClass.RANGED -> {
                // Floating Shooter Crystal/Drone with Rotating Ring & Aim Barrel
                val rot = animTime * 4f
                drawCircle(trimColor.copy(alpha = 0.55f), r * 1.28f, Offset(sx, bodyY), style = Stroke(width = 2f))
                drawEnemyDiamond(Offset(sx, bodyY), r * 1.18f, baseColor)
                drawEnemyDiamond(Offset(sx, bodyY), r * 1.18f, Color.White.copy(alpha = 0.6f), strokeWidth = 2f)
                // Aiming laser cannon barrel pointed at player
                drawLine(
                    color = trimColor,
                    start = Offset(sx, bodyY),
                    end = Offset(sx + dirX * r * 1.35f, bodyY + dirY * r * 1.35f),
                    strokeWidth = 4.5f,
                    cap = StrokeCap.Round
                )
                drawCircle(Color.White, r * 0.28f, Offset(sx + cos(rot) * 2f, bodyY + sin(rot) * 2f))
            }

            EnemyClass.SUMMONER -> {
                // Hooded Mystic with Orbiting Runes
                val cloak = Path().apply {
                    moveTo(sx, bodyY - r * 1.25f)
                    lineTo(sx + r * 0.95f, bodyY + r * 0.85f)
                    lineTo(sx - r * 0.95f, bodyY + r * 0.85f)
                    close()
                }
                drawPath(cloak, baseColor)
                drawPath(cloak, VoidViolet, style = Stroke(width = 2.5f))
                // Orbiting 3 purple runes
                for (k in 0 until 3) {
                    val ra = animTime * 4.5f + k * (2f * PI.toFloat() / 3f)
                    drawCircle(Color(0xFFE879F9), 3.6f, Offset(sx + cos(ra) * (r + 7f), bodyY + sin(ra) * (r + 7f)))
                }
                // Glowing mystic eyes
                drawCircle(ElectricCyan, 2.8f, Offset(sx - 4f, bodyY - 2f))
                drawCircle(ElectricCyan, 2.8f, Offset(sx + 4f, bodyY - 2f))
            }

            else -> {
                // Expressive Swarm Beast / Wolf / Imp / Elite with Ears/Horns, Angry Eyes & Fangs!
                val earPath = Path().apply {
                    // Left pointed ear/horn
                    moveTo(sx - r * 0.65f, bodyY - r * 0.45f)
                    lineTo(sx - r * 0.92f, bodyY - r * 1.22f)
                    lineTo(sx - r * 0.18f, bodyY - r * 0.78f)
                    // Right pointed ear/horn
                    moveTo(sx + r * 0.65f, bodyY - r * 0.45f)
                    lineTo(sx + r * 0.92f, bodyY - r * 1.22f)
                    lineTo(sx + r * 0.18f, bodyY - r * 0.78f)
                }
                drawPath(earPath, trimColor)

                // Main creature body with crisp rim highlight
                drawCircle(baseColor, r, Offset(sx, bodyY))
                drawCircle(Color.White.copy(alpha = 0.55f), r, Offset(sx, bodyY), style = Stroke(width = 2.0f))

                // Fierce tracking twin eyes + angry eyebrows + fangs
                val faceX = sx + dirX * r * 0.25f
                val faceY = bodyY - r * 0.08f + dirY * r * 0.16f
                val eyeSpan = r * 0.30f
                val eyeR = (r * 0.20f).coerceAtLeast(2.6f)
                drawCircle(Color(0xFFFEF08A), eyeR, Offset(faceX - eyeSpan, faceY))
                drawCircle(Color(0xFFFEF08A), eyeR, Offset(faceX + eyeSpan, faceY))
                drawCircle(AbyssBlack, eyeR * 0.52f, Offset(faceX - eyeSpan + dirX * 1.2f, faceY + dirY * 1.0f))
                drawCircle(AbyssBlack, eyeR * 0.52f, Offset(faceX + eyeSpan + dirX * 1.2f, faceY + dirY * 1.0f))

                // Angry V-eyebrows
                drawLine(AbyssBlack, Offset(faceX - eyeSpan - 3f, faceY - eyeR - 2f), Offset(faceX - 1f, faceY - eyeR + 1.5f), 2.2f)
                drawLine(AbyssBlack, Offset(faceX + eyeSpan + 3f, faceY - eyeR - 2f), Offset(faceX + 1f, faceY - eyeR + 1.5f), 2.2f)

                // White jagged teeth under mouth
                drawLine(Color.White, Offset(faceX - r * 0.22f, faceY + r * 0.36f), Offset(faceX + r * 0.22f, faceY + r * 0.36f), 2.2f)
            }
        }

        // Elite golden crown icon above head
        if (e.enemyClass == EnemyClass.ELITE) {
            val cy = bodyY - r - 12f
            val crown = Path().apply {
                moveTo(sx - 9f, cy + 5f)
                lineTo(sx - 11f, cy - 4f)
                lineTo(sx - 4f, cy + 1f)
                lineTo(sx, cy - 6f)
                lineTo(sx + 4f, cy + 1f)
                lineTo(sx + 11f, cy - 4f)
                lineTo(sx + 9f, cy + 5f)
                close()
            }
            drawPath(crown, ArcaneGold)
        }

        // Crisp Enemy Role Tag for Special Enemies (Tank / Bomber / Shooter / Elite / Boss)
        val roleLabel = when {
            e.isFinalBoss -> "BOSS"
            e.isMiniBoss -> "MINI-BOSS"
            e.enemyClass == EnemyClass.ELITE -> "ELITE ★"
            e.enemyClass == EnemyClass.TANK -> "TANK"
            e.enemyClass == EnemyClass.EXPLODER -> "BOOM!"
            e.enemyClass == EnemyClass.RANGED -> "SHOOTER"
            e.enemyClass == EnemyClass.SUMMONER -> "SUMMONER"
            else -> null
        }
        if (roleLabel != null) {
            rolePaint.textSize = if (e.isFinalBoss || e.isMiniBoss) 21f else 15f
            rolePaint.color = when {
                e.isFinalBoss || e.isMiniBoss -> android.graphics.Color.rgb(245, 188, 66)
                e.enemyClass == EnemyClass.ELITE -> android.graphics.Color.rgb(253, 224, 71)
                e.enemyClass == EnemyClass.EXPLODER -> android.graphics.Color.rgb(255, 107, 53)
                else -> android.graphics.Color.rgb(226, 232, 240)
            }
            drawContext.canvas.nativeCanvas.drawText(roleLabel, sx, bodyY - r - (if (e.enemyClass == EnemyClass.ELITE) 21f else 13f), rolePaint)
        }

        // Visible HP Bar on EVERY damaged enemy (and always on Tank/Elite/Boss)
        if (e.hp < e.maxHp || e.enemyClass == EnemyClass.TANK || e.enemyClass == EnemyClass.ELITE) {
            val bw = (r * 2.15f).coerceAtLeast(24f)
            val bx = sx - bw * 0.5f
            val by = bodyY - r - 8f
            drawRoundRect(AbyssBlack.copy(alpha = 0.85f), Offset(bx - 1f, by - 1f), Size(bw + 2f, 6.5f), CornerRadius(3f, 3f))
            val frac = (e.hp / e.maxHp).coerceIn(0f, 1f)
            val hpColor = when {
                e.isFinalBoss || e.isMiniBoss -> ArcaneGold
                e.enemyClass == EnemyClass.ELITE -> Color(0xFFFDE047)
                else -> CrimsonDanger
            }
            drawRoundRect(hpColor, Offset(bx, by), Size(bw * frac, 4.5f), CornerRadius(2f, 2f))
        }
    }
}

/**
 * Renders glowing, unmissable loot drops (XP Crystals, Gold Coins, Med-Heal Orbs,
 * Magnets & Light-Beam Evolution Chests) with floating animation and magnet comet trails!
 */
fun DrawScope.drawVibrantPickups(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    tick: Long,
    zoom: Float,
    labelPaint: Paint
) {
    val animTime = (tick / 1_000_000_000.0).toFloat()
    val pulse = 1f + 0.18f * sin(animTime * 8.5f)
    val halfW = (size.width * 0.5f) / zoom + 70f
    val halfH = (size.height * 0.5f) / zoom + 70f

    for (g in engine.pickups) {
        if (!g.active) continue
        if (abs(g.x - engine.playerX) > halfW || abs(g.y - engine.playerY) > halfH) continue

        val sx = g.x - camX
        val bob = sin(animTime * 6f + g.x * 0.05f) * 3.2f
        val sy = g.y - camY + bob

        // Glowing magnet energy streak pulling toward hero!
        if (g.magnetized) {
            val px = engine.playerX - camX
            val py = engine.playerY - camY
            val ang = atan2(py - sy, px - sx)
            val tailX = sx - cos(ang) * 26f
            val tailY = sy - sin(ang) * 26f
            val trailColor = when (g.kind) {
                PickupKind.COIN -> ArcaneGold
                PickupKind.HEAL_ORB -> EmeraldHealth
                else -> ElectricCyan
            }
            drawLine(trailColor.copy(alpha = 0.65f), Offset(tailX, tailY), Offset(sx, sy), strokeWidth = 4.5f, cap = StrokeCap.Round)
        }

        when (g.kind) {
            PickupKind.XP_SMALL -> {
                // Bright Glowing Cyan XP Crystal (much larger & unmissable!)
                drawCircle(ElectricCyan.copy(alpha = 0.28f), 14f * pulse, Offset(sx, sy))
                drawEnemyDiamond(Offset(sx, sy), 10.5f, ElectricCyan)
                drawEnemyDiamond(Offset(sx, sy), 10.5f, Color.White.copy(alpha = 0.85f), strokeWidth = 1.6f)
                drawCircle(Color.White, 3.2f, Offset(sx, sy - 2f))
            }
            PickupKind.XP_MEDIUM -> {
                // Radiant Emerald XP Crystal
                drawCircle(EmeraldHealth.copy(alpha = 0.30f), 17f * pulse, Offset(sx, sy))
                drawEnemyDiamond(Offset(sx, sy), 13.5f, EmeraldHealth)
                drawEnemyDiamond(Offset(sx, sy), 13.5f, Color.White, strokeWidth = 1.8f)
                drawCircle(Color.White, 4.2f, Offset(sx, sy - 2.5f))
            }
            PickupKind.XP_LARGE -> {
                // Epic Violet-Gold Mega XP Crystal
                drawCircle(VoidViolet.copy(alpha = 0.36f), 22f * pulse, Offset(sx, sy))
                drawEnemyDiamond(Offset(sx, sy), 17f, VoidViolet)
                drawEnemyDiamond(Offset(sx, sy), 17f, ArcaneGold, strokeWidth = 2.4f)
                drawCircle(Color.White, 5.2f, Offset(sx, sy - 3f))
            }
            PickupKind.COIN -> {
                // Gleaming Spinning Gold Coin
                val spinW = (0.55f + 0.45f * abs(cos(animTime * 5f + g.x * 0.02f))) * 10.5f
                drawCircle(ArcaneGold.copy(alpha = 0.26f), 15f * pulse, Offset(sx, sy))
                drawOval(
                    color = ArcaneGold,
                    topLeft = Offset(sx - spinW, sy - 10.5f),
                    size = Size(spinW * 2f, 21f)
                )
                drawOval(
                    color = Color(0xFFFFFBEB),
                    topLeft = Offset(sx - spinW * 0.65f, sy - 7f),
                    size = Size(spinW * 1.3f, 14f),
                    style = Stroke(width = 1.6f)
                )
            }
            PickupKind.HEAL_ORB -> {
                // Pulsing Med-Kit Heal Orb with bright white cross
                drawCircle(EmeraldHealth.copy(alpha = 0.34f), 20f * pulse, Offset(sx, sy))
                drawCircle(EmeraldHealth, 13.5f * pulse, Offset(sx, sy))
                drawCircle(Color.White, 13.5f * pulse, Offset(sx, sy), style = Stroke(width = 2.2f))
                drawLine(Color.White, Offset(sx - 6.5f, sy), Offset(sx + 6.5f, sy), 3.6f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(sx, sy - 6.5f), Offset(sx, sy + 6.5f), 3.6f, cap = StrokeCap.Round)
            }
            PickupKind.MAGNET_ORB -> {
                // Electric Magnet Power-Up Orb
                drawCircle(VoidViolet.copy(alpha = 0.35f), 21f * pulse, Offset(sx, sy))
                drawCircle(VoidViolet, 13.5f * pulse, Offset(sx, sy))
                drawCircle(ElectricCyan, 9.5f, Offset(sx, sy), style = Stroke(width = 3f))
                drawCircle(Color.White, 4f, Offset(sx, sy))
            }
            PickupKind.EVOLUTION_CHEST -> {
                // Radiant Golden Evolution Chest with Vertical Sky Light Beam!
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, ArcaneGold.copy(alpha = 0.35f)),
                        startY = sy - 140f,
                        endY = sy
                    ),
                    topLeft = Offset(sx - 18f, sy - 140f),
                    size = Size(36f, 140f)
                )
                drawCircle(ArcaneGold.copy(alpha = 0.36f), 32f * pulse, Offset(sx, sy))
                drawRoundRect(
                    color = ArcaneGold,
                    topLeft = Offset(sx - 17f, sy - 14f),
                    size = Size(34f, 28f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(sx - 17f, sy - 14f),
                    size = Size(34f, 28f),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 2.4f)
                )
                drawLine(AbyssBlack, Offset(sx - 17f, sy), Offset(sx + 17f, sy), 3.5f)
                drawCircle(ElectricCyan, 5.5f, Offset(sx, sy))

                labelPaint.textSize = 18f
                labelPaint.color = android.graphics.Color.rgb(253, 224, 71)
                drawContext.canvas.nativeCanvas.drawText("CHEST!", sx, sy - 22f, labelPaint)
            }
            PickupKind.MAJOR_POWER_OFFER -> {
                // Monumental Golden-Cyan Mega Power Offer Relic (the ONLY pickup that opens the Choice Popup!)
                val offerPulse = 1f + 0.16f * sin(animTime * 9.5f)
                val rot = animTime * 2.8f
                // Towering golden-cyan sky beacon
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, ArcaneGold.copy(alpha = 0.45f)),
                        startY = sy - 175f,
                        endY = sy
                    ),
                    topLeft = Offset(sx - 22f, sy - 175f),
                    size = Size(44f, 175f)
                )
                // Expanding double halo
                drawCircle(ArcaneGold.copy(alpha = 0.34f), 38f * offerPulse, Offset(sx, sy))
                drawCircle(ElectricCyan.copy(alpha = 0.72f), 26f * offerPulse, Offset(sx, sy), style = Stroke(width = 3.0f))
                // 6 orbiting golden sparks
                for (k in 0 until 6) {
                    val sa = rot + k * (PI.toFloat() / 3f)
                    drawCircle(
                        color = if (k % 2 == 0) ArcaneGold else Color.White,
                        radius = 4f,
                        center = Offset(sx + cos(sa) * 26f, sy + sin(sa) * 26f)
                    )
                }
                // Radiant Golden Star Core
                val starR = 20f * offerPulse
                val star = Path().apply {
                    moveTo(sx, sy - starR)
                    lineTo(sx + starR * 0.38f, sy - starR * 0.38f)
                    lineTo(sx + starR, sy)
                    lineTo(sx + starR * 0.38f, sy + starR * 0.38f)
                    lineTo(sx, sy + starR)
                    lineTo(sx - starR * 0.38f, sy + starR * 0.38f)
                    lineTo(sx - starR, sy)
                    lineTo(sx - starR * 0.38f, sy - starR * 0.38f)
                    close()
                }
                drawPath(star, ArcaneGold)
                drawPath(star, Color.White, style = Stroke(width = 2.2f))
                drawCircle(ElectricCyan, 6.5f, Offset(sx, sy))
                drawCircle(Color.White, 3.2f, Offset(sx, sy))

                labelPaint.textSize = 19f
                labelPaint.color = android.graphics.Color.rgb(253, 224, 71)
                drawContext.canvas.nativeCanvas.drawText("★ BIG OFFER!", sx, sy - 30f, labelPaint)
            }
        }
    }
}

/**
 * Renders juicy, high-visibility AAA projectiles with motion comet trails,
 * outer neon bloom, bright white cores, and visible Stage 1 -> 10 intensity scaling!
 */
fun DrawScope.drawJuicyProjectiles(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    zoom: Float
) {
    val halfW = (size.width * 0.5f) / zoom + 80f
    val halfH = (size.height * 0.5f) / zoom + 80f

    for (p in engine.projectiles) {
        if (!p.active) continue
        if (abs(p.x - engine.playerX) > halfW || abs(p.y - engine.playerY) > halfH) continue

        val sx = p.x - camX
        val sy = p.y - camY
        val c = Color(p.colorHex)
        val stageBoost = 1f + ((p.weaponLevel - 1).coerceAtLeast(0) * 0.08f)

        if (p.fromEnemy) {
            // Unmistakable Bright Danger Enemy Orb
            drawCircle(CrimsonDanger.copy(alpha = 0.35f), p.radius * 2.0f, Offset(sx, sy))
            drawCircle(CrimsonDanger, p.radius * 1.15f, Offset(sx, sy))
            drawCircle(Color.White, p.radius * 0.52f, Offset(sx, sy))
            continue
        }

        val cosR = cos(p.rotation)
        val sinR = sin(p.rotation)

        when (p.kind) {
            ProjectileKind.ARROW -> {
                val len = (28f + p.weaponLevel * 2.2f) * (if (p.evolved) 1.35f else 1f)
                val tx = sx - cosR * len
                val ty = sy - sinR * len
                // Outer glowing neon energy trail
                drawLine(c.copy(alpha = 0.38f), Offset(tx, ty), Offset(sx, sy), strokeWidth = 11f * stageBoost, cap = StrokeCap.Round)
                drawLine(c, Offset(tx * 0.5f + sx * 0.5f, ty * 0.5f + sy * 0.5f), Offset(sx, sy), strokeWidth = 6f * stageBoost, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(sx - cosR * len * 0.4f, sy - sinR * len * 0.4f), Offset(sx, sy), strokeWidth = 2.8f, cap = StrokeCap.Round)
                // Bright arrowhead tip
                drawCircle(Color.White, 4.2f * stageBoost, Offset(sx, sy))
            }

            ProjectileKind.FIREBALL -> {
                val tailLen = 26f * stageBoost
                val tx = sx - cosR * tailLen
                val ty = sy - sinR * tailLen
                // Blazing comet tail + outer fire halo + molten core
                drawLine(c.copy(alpha = 0.38f), Offset(tx, ty), Offset(sx, sy), strokeWidth = p.radius * 1.65f, cap = StrokeCap.Round)
                drawCircle(c.copy(alpha = 0.34f), p.radius * 1.75f, Offset(sx, sy))
                drawCircle(c, p.radius * 1.08f, Offset(sx, sy))
                drawCircle(Color(0xFFFEF08A), p.radius * 0.62f, Offset(sx, sy))
                drawCircle(Color.White, p.radius * 0.32f, Offset(sx, sy))
            }

            ProjectileKind.PLASMA_BEAM -> {
                val len = 42f * stageBoost
                val tx = sx - cosR * len
                val ty = sy - sinR * len
                drawLine(c.copy(alpha = 0.32f), Offset(tx, ty), Offset(sx, sy), strokeWidth = p.radius * 2.1f, cap = StrokeCap.Round)
                drawLine(c, Offset(tx, ty), Offset(sx, sy), strokeWidth = p.radius * 1.25f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(tx, ty), Offset(sx, sy), strokeWidth = p.radius * 0.55f, cap = StrokeCap.Round)
            }

            ProjectileKind.SHADOW_BLADE -> {
                val len = 26f * stageBoost
                val tx = sx - cosR * len
                val ty = sy - sinR * len
                drawLine(c.copy(alpha = 0.40f), Offset(tx, ty), Offset(sx, sy), strokeWidth = 10f * stageBoost, cap = StrokeCap.Round)
                drawCircle(c, p.radius * 0.9f, Offset(sx, sy))
                drawLine(Color.White, Offset(tx * 0.35f + sx * 0.65f, ty * 0.35f + sy * 0.65f), Offset(sx, sy), strokeWidth = 3.2f, cap = StrokeCap.Round)
            }

            ProjectileKind.HOLY_CROSS -> {
                val r = p.radius * 1.15f
                drawCircle(c.copy(alpha = 0.25f), r * 1.3f, Offset(sx, sy))
                drawLine(c, Offset(sx - cosR * r, sy - sinR * r), Offset(sx + cosR * r, sy + sinR * r), 7f, StrokeCap.Round)
                drawLine(c, Offset(sx + sinR * r, sy - cosR * r), Offset(sx - sinR * r, sy + cosR * r), 7f, StrokeCap.Round)
                drawLine(Color.White, Offset(sx - cosR * r * 0.7f, sy - sinR * r * 0.7f), Offset(sx + cosR * r * 0.7f, sy + sinR * r * 0.7f), 2.8f, StrokeCap.Round)
                drawLine(Color.White, Offset(sx + sinR * r * 0.7f, sy - cosR * r * 0.7f), Offset(sx - sinR * r * 0.7f, sy + cosR * r * 0.7f), 2.8f, StrokeCap.Round)
            }

            ProjectileKind.VOID_ORB -> {
                drawCircle(c.copy(alpha = 0.24f), p.splashRadius * 0.6f, Offset(sx, sy))
                drawCircle(AbyssBlack, p.radius * 0.75f, Offset(sx, sy))
                drawCircle(c, p.radius * 1.05f, Offset(sx, sy), style = Stroke(4.2f))
                drawCircle(Color.White.copy(alpha = 0.7f), p.radius * 0.35f, Offset(sx, sy), style = Stroke(2f))
            }

            else -> {
                val tx = sx - cosR * 22f
                val ty = sy - sinR * 22f
                drawLine(c.copy(alpha = 0.42f), Offset(tx, ty), Offset(sx, sy), strokeWidth = p.radius * 1.3f, cap = StrokeCap.Round)
                drawCircle(c.copy(alpha = 0.35f), p.radius * 1.65f, Offset(sx, sy))
                drawCircle(c, p.radius, Offset(sx, sy))
                drawCircle(Color.White, p.radius * 0.48f, Offset(sx, sy))
            }
        }
    }
}

private fun DrawScope.drawEnemyDiamond(
    center: Offset,
    r: Float,
    color: Color,
    strokeWidth: Float = 0f
) {
    val path = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r * 0.80f, center.y)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r * 0.80f, center.y)
        close()
    }
    if (strokeWidth > 0f) {
        drawPath(path, color, style = Stroke(width = strokeWidth))
    } else {
        drawPath(path, color)
    }
}
