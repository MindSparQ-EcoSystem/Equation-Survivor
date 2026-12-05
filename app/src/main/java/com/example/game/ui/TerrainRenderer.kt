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
import com.example.game.engine.ObstacleKind
import com.example.game.engine.StageBiome
import com.example.game.engine.SurfaceZoneKind
import com.example.game.engine.SurvivalEngine
import com.example.game.engine.TerrainObstacle
import com.example.game.engine.TerrainSurfaceZone
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.ElectricCyan
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

/**
 * Renders distinct multi-biome floor textures & special interactive surfaces
 * (City Alleys cobblestones, Deep Jungle moss & grass, River water currents & dry stepping stones,
 * Sky drifting clouds & tailwind boost streams, Temple sandstone courtyards).
 */
fun DrawScope.drawBiomeGroundAndSurfaces(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    zoom: Float,
    tick: Long
) {
    val biome = engine.terrain.biome
    val animTime = (tick / 1_000_000_000.0).toFloat()

    // Compute expanded visible world bounds for frustum culling under camera zoom
    val halfW = (size.width * 0.5f) / zoom + 240f
    val halfH = (size.height * 0.5f) / zoom + 240f
    val centerWorldX = camX + size.width * 0.5f
    val centerWorldY = camY + size.height * 0.5f
    val minWorldX = centerWorldX - halfW
    val maxWorldX = centerWorldX + halfW
    val minWorldY = centerWorldY - halfH
    val maxWorldY = centerWorldY + halfH

    // 1. Base Biome Ground Fill (expanded to cover full zoomed viewport)
    val groundColor = Color(biome.groundHex)
    val patternColor = Color(biome.patternHex)
    val accentColor = Color(biome.accentHex)

    drawRect(
        color = groundColor,
        topLeft = Offset(minWorldX - camX, minWorldY - camY),
        size = Size(halfW * 2f, halfH * 2f)
    )

    // 2. Handcrafted Biome Tile Patterns
    val tileSize = when (biome) {
        StageBiome.CITY_ALLEYS -> 88f
        StageBiome.JUNGLE -> 104f
        StageBiome.RIVER_ROCKS -> 96f
        StageBiome.SKY_WIND -> 140f
        StageBiome.TEMPLE_FORTRESS -> 108f
    }
    val startTileX = floor(minWorldX / tileSize).toInt()
    val endTileX = floor(maxWorldX / tileSize).toInt() + 1
    val startTileY = floor(minWorldY / tileSize).toInt()
    val endTileY = floor(maxWorldY / tileSize).toInt() + 1

    when (biome) {
        StageBiome.CITY_ALLEYS -> {
            // Warm Kathmandu brick/cobblestone alley tiles + subtle warm lantern pools
            for (gx in startTileX..endTileX) {
                val sx = gx * tileSize - camX
                drawLine(patternColor.copy(alpha = 0.72f), Offset(sx, minWorldY - camY), Offset(sx, maxWorldY - camY), 2.2f)
            }
            for (gy in startTileY..endTileY) {
                val sy = gy * tileSize - camY
                drawLine(patternColor.copy(alpha = 0.72f), Offset(minWorldX - camX, sy), Offset(maxWorldX - camX, sy), 2.2f)
            }
            for (gx in startTileX..endTileX) {
                for (gy in startTileY..endTileY) {
                    val hash = (gx * 73856093 xor gy * 19349663)
                    val sx = gx * tileSize - camX
                    val sy = gy * tileSize - camY
                    if ((hash and 3) == 0) {
                        drawRoundRect(
                            color = patternColor.copy(alpha = 0.45f),
                            topLeft = Offset(sx + 8f, sy + 8f),
                            size = Size(tileSize - 16f, tileSize - 16f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                    if ((hash and 15) == 5) {
                        // Warm street lantern reflection glow on cobblestones
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(accentColor.copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(sx + tileSize * 0.5f, sy + tileSize * 0.5f),
                                radius = 64f
                            ),
                            radius = 64f,
                            center = Offset(sx + tileSize * 0.5f, sy + tileSize * 0.5f)
                        )
                    }
                }
            }
        }

        StageBiome.JUNGLE -> {
            // Deep Himalayan forest floor with organic moss patches, grass tufts & sunlit clearings
            for (gx in startTileX..endTileX) {
                for (gy in startTileY..endTileY) {
                    val hash = (gx * 83492791 xor gy * 297121507)
                    val sx = gx * tileSize - camX + ((hash and 31) - 16)
                    val sy = gy * tileSize - camY + (((hash shr 5) and 31) - 16)
                    if ((hash and 3) == 0) {
                        drawCircle(patternColor.copy(alpha = 0.55f), 28f + (hash and 15), Offset(sx + 44f, sy + 44f))
                    }
                    // Tiny stylized grass blades
                    val gx0 = sx + 22f
                    val gy0 = sy + 30f
                    drawLine(accentColor.copy(alpha = 0.28f), Offset(gx0, gy0), Offset(gx0 - 5f, gy0 - 11f), 2.2f, StrokeCap.Round)
                    drawLine(accentColor.copy(alpha = 0.34f), Offset(gx0 + 3f, gy0), Offset(gx0 + 7f, gy0 - 13f), 2.2f, StrokeCap.Round)
                    if ((hash and 7) == 2) {
                        // Wild jungle flower dot
                        drawCircle(Color(0xFFFDE047).copy(alpha = 0.48f), 3.2f, Offset(sx + 68f, sy + 64f))
                    }
                }
            }
        }

        StageBiome.RIVER_ROCKS -> {
            // Damp river-bank stone slabs & pebbles between rushing water channels
            for (gx in startTileX..endTileX) {
                for (gy in startTileY..endTileY) {
                    val hash = (gx * 49979687 xor gy * 15485863)
                    val sx = gx * tileSize - camX
                    val sy = gy * tileSize - camY
                    drawRoundRect(
                        color = patternColor.copy(alpha = 0.32f),
                        topLeft = Offset(sx + 6f, sy + 6f),
                        size = Size(tileSize - 12f, tileSize - 12f),
                        cornerRadius = CornerRadius(14f, 14f),
                        style = Stroke(1.4f)
                    )
                    if ((hash and 3) == 1) {
                        drawCircle(Color(0xFF475569).copy(alpha = 0.35f), 7f + (hash and 5), Offset(sx + 38f, sy + 52f))
                    }
                }
            }
        }

        StageBiome.SKY_WIND -> {
            // High-altitude twilight sky with softly drifting translucent clouds & starlight dots
            val driftX = (animTime * 26f) % tileSize
            for (gx in startTileX..endTileX) {
                for (gy in startTileY..endTileY) {
                    val hash = (gx * 67867967 xor gy * 32452843)
                    val sx = gx * tileSize - camX + driftX * (if ((hash and 1) == 0) 1f else 0.55f)
                    val sy = gy * tileSize - camY
                    if ((hash and 3) == 0) {
                        drawOval(
                            color = Color(0xFFBAE6FD).copy(alpha = 0.09f),
                            topLeft = Offset(sx - 20f, sy + 10f),
                            size = Size(125f, 48f)
                        )
                        drawOval(
                            color = Color.White.copy(alpha = 0.07f),
                            topLeft = Offset(sx + 10f, sy - 2f),
                            size = Size(84f, 38f)
                        )
                    }
                    if ((hash and 7) == 3) {
                        drawCircle(ElectricCyan.copy(alpha = 0.30f), 2.5f, Offset(sx + 50f, sy + 72f))
                    }
                }
            }
        }

        StageBiome.TEMPLE_FORTRESS -> {
            // Carved stone pagoda courtyard flagstones with golden temple accents
            for (gx in startTileX..endTileX) {
                val sx = gx * tileSize - camX
                drawLine(patternColor.copy(alpha = 0.8f), Offset(sx, minWorldY - camY), Offset(sx, maxWorldY - camY), 2.6f)
            }
            for (gy in startTileY..endTileY) {
                val sy = gy * tileSize - camY
                drawLine(patternColor.copy(alpha = 0.8f), Offset(minWorldX - camX, sy), Offset(maxWorldX - camX, sy), 2.6f)
            }
            for (gx in startTileX..endTileX) {
                for (gy in startTileY..endTileY) {
                    val hash = (gx * 19349663 xor gy * 83492791)
                    if ((hash and 7) == 0) {
                        val sx = gx * tileSize - camX + tileSize * 0.5f
                        val sy = gy * tileSize - camY + tileSize * 0.5f
                        drawCircle(accentColor.copy(alpha = 0.14f), 24f, Offset(sx, sy), style = Stroke(1.8f))
                        drawCircle(accentColor.copy(alpha = 0.18f), 6f, Offset(sx, sy))
                    }
                }
            }
        }
    }

    // 3. Interactive Surface Zones (Draw Water Channels first, then Dry Stepping Stones & Wind Streams on top!)
    for (z in engine.terrain.surfaceZones) {
        if (z.kind == SurfaceZoneKind.WATER_CHANNEL) {
            drawSurfaceZone(z, camX, camY, animTime)
        }
    }
    for (z in engine.terrain.surfaceZones) {
        if (z.kind != SurfaceZoneKind.WATER_CHANNEL) {
            drawSurfaceZone(z, camX, camY, animTime)
        }
    }
}

private fun DrawScope.drawSurfaceZone(
    z: TerrainSurfaceZone,
    camX: Float,
    camY: Float,
    animTime: Float
) {
    val sx = z.x - camX
    val sy = z.y - camY
    val deg = (z.angleRad * 180f / PI.toFloat())

    withTransform({
        translate(left = sx, top = sy)
        rotate(degrees = deg, pivot = Offset.Zero)
    }) {
        when (z.kind) {
            SurfaceZoneKind.WATER_CHANNEL -> {
                // Deep river bed border + vibrant flowing glacial blue water + animated white ripples
                drawRoundRect(
                    color = Color(0xFF0C4A6E),
                    topLeft = Offset(-z.halfW - 8f, -z.halfH - 8f),
                    size = Size((z.halfW + 8f) * 2f, (z.halfH + 8f) * 2f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(Color(0xFF0284C7), Color(0xFF0EA5E9), Color(0xFF0369A1)),
                        startY = -z.halfH,
                        endY = z.halfH
                    ),
                    topLeft = Offset(-z.halfW, -z.halfH),
                    size = Size(z.halfW * 2f, z.halfH * 2f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                // Animated flowing current lines along river length
                val flowShift = (animTime * 95f) % 90f
                var wx = -z.halfW + flowShift
                var rowIdx = 0
                while (wx < z.halfW - 36f) {
                    val wy = -z.halfH * 0.62f + ((rowIdx % 3) * z.halfH * 0.62f)
                    drawLine(
                        color = Color(0xFFE0F2FE).copy(alpha = 0.42f),
                        start = Offset(wx, wy),
                        end = Offset(wx + 34f, wy + sin(animTime * 4f + rowIdx) * 4f),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round
                    )
                    wx += 62f
                    rowIdx++
                }
                // Foam edges
                drawRoundRect(
                    color = Color(0xFFBAE6FD).copy(alpha = 0.55f),
                    topLeft = Offset(-z.halfW, -z.halfH),
                    size = Size(z.halfW * 2f, z.halfH * 2f),
                    cornerRadius = CornerRadius(18f, 18f),
                    style = Stroke(width = 3f)
                )
            }

            SurfaceZoneKind.STEPPING_STONE -> {
                // Dry elevated rock island / timber bridge pad over water (safe full-speed footing!)
                drawRoundRect(
                    color = AbyssBlack.copy(alpha = 0.42f),
                    topLeft = Offset(-z.halfW + 5f, -z.halfH + 6f),
                    size = Size(z.halfW * 2f, z.halfH * 2f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    color = Color(0xFF78716C),
                    topLeft = Offset(-z.halfW, -z.halfH),
                    size = Size(z.halfW * 2f, z.halfH * 2f),
                    cornerRadius = CornerRadius(18f, 18f)
                )
                drawRoundRect(
                    color = Color(0xFFA8A29E),
                    topLeft = Offset(-z.halfW + 6f, -z.halfH + 6f),
                    size = Size(z.halfW * 2f - 12f, z.halfH * 2f - 12f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color(0xFFD6D3D1).copy(alpha = 0.7f),
                    topLeft = Offset(-z.halfW, -z.halfH),
                    size = Size(z.halfW * 2f, z.halfH * 2f),
                    cornerRadius = CornerRadius(18f, 18f),
                    style = Stroke(width = 2.2f)
                )
            }

            SurfaceZoneKind.WIND_STREAM -> {
                // Glowing cyan tailwind lane with animated forward speed chevrons (+35% speed!)
                drawRoundRect(
                    color = ElectricCyan.copy(alpha = 0.16f),
                    topLeft = Offset(-z.halfW, -z.halfH),
                    size = Size(z.halfW * 2f, z.halfH * 2f),
                    cornerRadius = CornerRadius(24f, 24f)
                )
                drawRoundRect(
                    color = ElectricCyan.copy(alpha = 0.58f),
                    topLeft = Offset(-z.halfW, -z.halfH),
                    size = Size(z.halfW * 2f, z.halfH * 2f),
                    cornerRadius = CornerRadius(24f, 24f),
                    style = Stroke(width = 2.2f)
                )
                val shift = (animTime * 150f) % 64f
                var cx = -z.halfW + 18f + shift
                while (cx < z.halfW - 20f) {
                    val tip = Offset(cx + 16f, 0f)
                    val top = Offset(cx - 4f, -z.halfH * 0.45f)
                    val bot = Offset(cx - 4f, z.halfH * 0.45f)
                    drawLine(Color.White.copy(alpha = 0.65f), top, tip, 3.6f, StrokeCap.Round)
                    drawLine(Color.White.copy(alpha = 0.65f), bot, tip, 3.6f, StrokeCap.Round)
                    cx += 64f
                }
            }
        }
    }
}

/**
 * Renders all physical 2.5D solid obstacles (Houses forming Alleys, Jungle Trees & Boulders,
 * River Rocks with water foam, Floating Sky Pillars, and Temple Pagoda Walls).
 */
fun DrawScope.drawTerrainObstacles(
    engine: SurvivalEngine,
    camX: Float,
    camY: Float,
    zoom: Float,
    tick: Long
) {
    val obstacles = engine.terrain.obstacles
    if (obstacles.isEmpty()) return

    val animTime = (tick / 1_000_000_000.0).toFloat()
    val halfW = (size.width * 0.5f) / zoom + 200f
    val halfH = (size.height * 0.5f) / zoom + 200f
    val centerWorldX = camX + size.width * 0.5f
    val centerWorldY = camY + size.height * 0.5f

    for (i in 0 until obstacles.size) {
        val o = obstacles[i]
        if (o.x < centerWorldX - halfW || o.x > centerWorldX + halfW ||
            o.y < centerWorldY - halfH || o.y > centerWorldY + halfH
        ) continue

        val sx = o.x - camX
        val sy = o.y - camY
        when (o.kind) {
            ObstacleKind.HOUSE -> drawNepaliHouseObstacle(o, sx, sy)
            ObstacleKind.TREE -> drawJungleTreeObstacle(o, sx, sy, animTime)
            ObstacleKind.BOULDER -> drawMossyBoulderObstacle(o, sx, sy)
            ObstacleKind.RIVER_ROCK -> drawRiverRockObstacle(o, sx, sy, animTime)
            ObstacleKind.SKY_PILLAR -> drawSkyPillarObstacle(o, sx, sy, animTime)
            ObstacleKind.TEMPLE_PILLAR -> drawTemplePillarObstacle(o, sx, sy, animTime)
        }
    }
}

private fun DrawScope.drawNepaliHouseObstacle(o: TerrainObstacle, sx: Float, sy: Float) {
    val hw = o.halfW
    val hh = o.halfH
    val roofColor = when (o.variant) {
        0 -> Color(0xFFB45309) // Terracotta clay tiles
        1 -> Color(0xFF991B1B) // Kathmandu red brick roof
        else -> Color(0xFF475569) // Slate Himalayan stone roof
    }
    val roofLight = when (o.variant) {
        0 -> Color(0xFFD97706)
        1 -> Color(0xFFDC2626)
        else -> Color(0xFF64748B)
    }

    // Ground drop shadow
    drawRoundRect(
        color = AbyssBlack.copy(alpha = 0.52f),
        topLeft = Offset(sx - hw + 8f, sy - hh + 10f),
        size = Size(hw * 2f, hh * 2f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    // Brick wall lower facade
    drawRoundRect(
        color = Color(0xFF573B2B),
        topLeft = Offset(sx - hw, sy - hh),
        size = Size(hw * 2f, hh * 2f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Warm glowing front windows on bottom wall edge
    drawRect(Color(0xFFFDE047).copy(alpha = 0.82f), Offset(sx - hw * 0.55f, sy + hh - 10f), Size(14f, 6f))
    drawRect(Color(0xFFFDE047).copy(alpha = 0.82f), Offset(sx + hw * 0.25f, sy + hh - 10f), Size(14f, 6f))

    // Pitched 2.5D overhanging roof
    drawRoundRect(
        color = roofColor,
        topLeft = Offset(sx - hw - 4f, sy - hh - 8f),
        size = Size((hw + 4f) * 2f, (hh * 2f) - 2f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Sunlit upper slope of roof
    drawRoundRect(
        color = roofLight,
        topLeft = Offset(sx - hw - 2f, sy - hh - 6f),
        size = Size((hw + 2f) * 2f, hh - 2f),
        cornerRadius = CornerRadius(5f, 5f)
    )
    // Roof ridge timber beam
    drawLine(
        color = Color(0xFFFEF3C7).copy(alpha = 0.72f),
        start = Offset(sx - hw + 4f, sy - 6f),
        end = Offset(sx + hw - 4f, sy - 6f),
        strokeWidth = 3.5f,
        cap = StrokeCap.Round
    )
    // Crisp dark outline for crystal-clear collision readability
    drawRoundRect(
        color = AbyssBlack.copy(alpha = 0.82f),
        topLeft = Offset(sx - hw - 4f, sy - hh - 8f),
        size = Size((hw + 4f) * 2f, (hh * 2f) - 2f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(width = 2.4f)
    )
}

private fun DrawScope.drawJungleTreeObstacle(o: TerrainObstacle, sx: Float, sy: Float, animTime: Float) {
    val r = o.radius
    val sway = sin(animTime * 2.4f + o.x * 0.03f) * 2.5f
    // Canopy shadow
    drawCircle(AbyssBlack.copy(alpha = 0.48f), r * 1.18f, Offset(sx + 8f, sy + 10f))
    // Solid bark trunk ring (exact physical collision core!)
    drawCircle(Color(0xFF4E342E), r * 0.92f, Offset(sx, sy))
    drawCircle(Color(0xFF3E2723), r * 0.92f, Offset(sx, sy), style = Stroke(2.4f))
    // Layered lush emerald leafy crown
    val baseLeaf = if (o.variant == 0) Color(0xFF15803D) else if (o.variant == 1) Color(0xFF166534) else Color(0xFF047857)
    val hiLeaf = if (o.variant == 0) Color(0xFF22C55E) else if (o.variant == 1) Color(0xFF34D399) else Color(0xFF10B981)
    drawCircle(baseLeaf, r * 1.12f, Offset(sx + sway, sy - 5f))
    drawCircle(hiLeaf, r * 0.76f, Offset(sx - r * 0.24f + sway, sy - r * 0.24f - 5f))
    drawCircle(hiLeaf.copy(alpha = 0.85f), r * 0.56f, Offset(sx + r * 0.30f + sway, sy + r * 0.12f - 4f))
    drawCircle(Color(0xFFBBF7D0).copy(alpha = 0.45f), r * 0.28f, Offset(sx - r * 0.28f + sway, sy - r * 0.34f - 5f))
}

private fun DrawScope.drawMossyBoulderObstacle(o: TerrainObstacle, sx: Float, sy: Float) {
    val r = o.radius
    drawCircle(AbyssBlack.copy(alpha = 0.48f), r * 1.05f, Offset(sx + 6f, sy + 7f))
    drawCircle(Color(0xFF475569), r, Offset(sx, sy))
    drawCircle(Color(0xFF64748B), r * 0.78f, Offset(sx - r * 0.14f, sy - r * 0.16f))
    // Bright moss patch on top
    drawOval(
        color = Color(0xFF22C55E).copy(alpha = 0.78f),
        topLeft = Offset(sx - r * 0.55f, sy - r * 0.72f),
        size = Size(r * 1.05f, r * 0.58f)
    )
    drawCircle(AbyssBlack.copy(alpha = 0.75f), r, Offset(sx, sy), style = Stroke(2.2f))
}

private fun DrawScope.drawRiverRockObstacle(o: TerrainObstacle, sx: Float, sy: Float, animTime: Float) {
    val r = o.radius
    val foamPulse = 1f + 0.08f * sin(animTime * 6f + o.x * 0.05f)
    // Animated white-water foam ring lapping around rock base
    drawCircle(Color(0xFFE0F2FE).copy(alpha = 0.52f), (r + 5f) * foamPulse, Offset(sx, sy), style = Stroke(3.2f))
    drawCircle(AbyssBlack.copy(alpha = 0.45f), r, Offset(sx + 5f, sy + 6f))
    // Wet slate river stone
    drawCircle(Color(0xFF334155), r, Offset(sx, sy))
    drawCircle(Color(0xFF64748B), r * 0.74f, Offset(sx - r * 0.16f, sy - r * 0.18f))
    // Wet specular highlight
    drawOval(
        color = Color(0xFFBAE6FD).copy(alpha = 0.45f),
        topLeft = Offset(sx - r * 0.44f, sy - r * 0.55f),
        size = Size(r * 0.62f, r * 0.30f)
    )
    drawCircle(Color(0xFF0F172A), r, Offset(sx, sy), style = Stroke(2.2f))
}

private fun DrawScope.drawSkyPillarObstacle(o: TerrainObstacle, sx: Float, sy: Float, animTime: Float) {
    val r = o.radius
    val bob = sin(animTime * 3.2f + o.y * 0.04f) * 3.5f
    // Deep shadow beneath floating monolith
    drawCircle(AbyssBlack.copy(alpha = 0.44f), r * 0.92f, Offset(sx + 6f, sy + 14f))
    // Stone monolith body
    drawCircle(Color(0xFF1E293B), r, Offset(sx, sy + bob))
    drawCircle(Color(0xFF334155), r * 0.78f, Offset(sx, sy + bob - 3f))
    // Glowing cyan arcane sky-rune ring
    drawCircle(ElectricCyan.copy(alpha = 0.85f), r, Offset(sx, sy + bob), style = Stroke(2.8f))
    drawCircle(ElectricCyan.copy(alpha = 0.45f), r * 0.42f, Offset(sx, sy + bob), style = Stroke(2.0f))
    drawCircle(Color.White.copy(alpha = 0.85f), 4.5f, Offset(sx, sy + bob))
}

private fun DrawScope.drawTemplePillarObstacle(o: TerrainObstacle, sx: Float, sy: Float, animTime: Float) {
    val hw = o.halfW
    val hh = o.halfH
    drawRoundRect(
        color = AbyssBlack.copy(alpha = 0.55f),
        topLeft = Offset(sx - hw + 7f, sy - hh + 9f),
        size = Size(hw * 2f, hh * 2f),
        cornerRadius = CornerRadius(8f, 8f)
    )
    // Carved sandstone pillar block
    drawRoundRect(
        color = Color(0xFF44324E),
        topLeft = Offset(sx - hw, sy - hh),
        size = Size(hw * 2f, hh * 2f),
        cornerRadius = CornerRadius(6f, 6f)
    )
    // Golden pagoda inner roof tier
    drawRoundRect(
        color = Color(0xFF6B4C7A),
        topLeft = Offset(sx - hw + 7f, sy - hh + 7f),
        size = Size(hw * 2f - 14f, hh * 2f - 14f),
        cornerRadius = CornerRadius(4f, 4f)
    )
    drawRoundRect(
        color = ArcaneGold.copy(alpha = 0.88f),
        topLeft = Offset(sx - hw, sy - hh),
        size = Size(hw * 2f, hh * 2f),
        cornerRadius = CornerRadius(6f, 6f),
        style = Stroke(2.4f)
    )
    // Flickering golden temple brazier in center
    val flame = 6.5f + sin(animTime * 11f + o.x) * 1.8f
    drawCircle(ArcaneGold.copy(alpha = 0.35f), flame * 2.1f, Offset(sx, sy))
    drawCircle(ArcaneGold, flame, Offset(sx, sy))
    drawCircle(Color.White, flame * 0.45f, Offset(sx, sy))
}
