package com.example.game.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Distinct Location Biomes progressed step-by-step across Rounds / Stages:
 * 1. City Alleys & Houses (शहरको गल्ली र घरहरू)
 * 2. Deep Himalayan Jungle (घना जंगल)
 * 3. River Crossing & Rocks (नदी र ढुङ्गाहरू)
 * 4. Sky Wind Bridges (हावा र आकाशको बाटो)
 * 5. Temple Citadel (मन्दिर र किल्ला)
 */
enum class StageBiome(
    val titleEn: String,
    val titleNepali: String,
    val groundHex: Long,
    val patternHex: Long,
    val accentHex: Long
) {
    CITY_ALLEYS(
        titleEn = "CITY ALLEYS",
        titleNepali = "शहरको गल्ली र घरहरू",
        groundHex = 0xFF231F20,
        patternHex = 0xFF332D2E,
        accentHex = 0xFFF59E0B
    ),
    JUNGLE(
        titleEn = "DEEP JUNGLE",
        titleNepali = "घना जंगलको बाटो",
        groundHex = 0xFF102218,
        patternHex = 0xFF1B3A28,
        accentHex = 0xFF34D399
    ),
    RIVER_ROCKS(
        titleEn = "RIVER & ROCKS",
        titleNepali = "नदी र ढुङ्गाहरू",
        groundHex = 0xFF0D2538,
        patternHex = 0xFF16415E,
        accentHex = 0xFF38BDF8
    ),
    SKY_WIND(
        titleEn = "SKY WIND PATH",
        titleNepali = "हावा र आकाशको बाटो",
        groundHex = 0xFF131D3B,
        patternHex = 0xFF213566,
        accentHex = 0xFF67E8F9
    ),
    TEMPLE_FORTRESS(
        titleEn = "TEMPLE CITADEL",
        titleNepali = "मन्दिर र किल्ला",
        groundHex = 0xFF1F1624,
        patternHex = 0xFF34243D,
        accentHex = 0xFFF5BC42
    );

    companion object {
        fun forStage(stageNumber: Int): StageBiome = when (((stageNumber - 1) % 5) + 1) {
            1 -> CITY_ALLEYS
            2 -> JUNGLE
            3 -> RIVER_ROCKS
            4 -> SKY_WIND
            else -> TEMPLE_FORTRESS
        }
    }
}

enum class ObstacleKind {
    HOUSE,          // Solid Nepali brick house with terracotta roof (AABB)
    TREE,           // Solid giant jungle tree trunk + wide leafy canopy (Circle)
    BOULDER,        // Solid mossy jungle boulder (Circle)
    RIVER_ROCK,     // Solid wet river rock boulder (Circle)
    SKY_PILLAR,     // Solid floating sky monolith / wind barrier (Circle)
    TEMPLE_PILLAR   // Solid stone pagoda wall / fortress pillar (AABB)
}

data class TerrainObstacle(
    val kind: ObstacleKind,
    val x: Float,
    val y: Float,
    val halfW: Float,
    val halfH: Float,
    val radius: Float,
    val isRect: Boolean,
    val variant: Int = 0
)

enum class SurfaceZoneKind {
    WATER_CHANNEL,   // Shallow flowing river water (splashes + slight drag)
    STEPPING_STONE,  // Dry rock island / wooden bridge over water (full speed)
    WIND_STREAM      // Sky tailwind corridor (+35% speed boost!)
}

data class TerrainSurfaceZone(
    val kind: SurfaceZoneKind,
    val x: Float,
    val y: Float,
    val halfW: Float,
    val halfH: Float,
    val angleRad: Float = 0f
)

/**
 * Generates navigable step-by-step obstacles & special terrain surfaces along the route
 * from the Hero's starting location to the Stage Destination, and performs zero-GC collision
 * push-out so players & enemies weave around houses, alleys, trees, river rocks, and sky pillars.
 */
class StageTerrain {
    var biome: StageBiome = StageBiome.CITY_ALLEYS
        private set

    val obstacles = mutableListOf<TerrainObstacle>()
    val surfaceZones = mutableListOf<TerrainSurfaceZone>()

    var routeAngleRad: Float = 0f
        private set
    var routeStartX: Float = 0f
        private set
    var routeStartY: Float = 0f
        private set
    var routeDestX: Float = 960f
        private set
    var routeDestY: Float = 0f
        private set

    fun generateForStage(
        stageNumber: Int,
        startX: Float,
        startY: Float,
        destX: Float,
        destY: Float
    ) {
        biome = StageBiome.forStage(stageNumber)
        obstacles.clear()
        surfaceZones.clear()

        routeStartX = startX
        routeStartY = startY
        routeDestX = destX
        routeDestY = destY

        val dx = destX - startX
        val dy = destY - startY
        val legDist = sqrt(dx * dx + dy * dy).coerceAtLeast(300f)
        routeAngleRad = atan2(dy, dx)
        val dirX = dx / legDist
        val dirY = dy / legDist
        val perpX = -dirY
        val perpY = dirX

        val rng = Random(stageNumber * 7919 + startX.toInt() * 31 + destY.toInt() * 17)

        fun isClearOfEndpoints(cx: Float, cy: Float, pad: Float): Boolean {
            val dStart = sqrt((cx - startX) * (cx - startX) + (cy - startY) * (cy - startY))
            val dDest = sqrt((cx - destX) * (cx - destX) + (cy - destY) * (cy - destY))
            return dStart > (165f + pad) && dDest > (175f + pad)
        }

        fun overlapsExisting(cx: Float, cy: Float, minClearance: Float): Boolean {
            for (o in obstacles) {
                val ox = cx - o.x
                val oy = cy - o.y
                val minGap = (if (o.isRect) max(o.halfW, o.halfH) else o.radius) + minClearance
                if (ox * ox + oy * oy < minGap * minGap) return true
            }
            return false
        }

        when (biome) {
            StageBiome.CITY_ALLEYS -> {
                // Staggered Nepali Houses along both sides + chicane center buildings forming real alleys (गल्ली)!
                val steps = (legDist / 165f).toInt().coerceIn(5, 11)
                for (i in 1 until steps) {
                    val along = (i.toFloat() / steps) * legDist
                    val bx = startX + dirX * along
                    val by = startY + dirY * along

                    // Alternating center-lane house forces S-curve alley weaving!
                    if (i % 2 == 1) {
                        val shift = (if ((i / 2) % 2 == 0) 1f else -1f) * 38f
                        val hx = bx + perpX * shift
                        val hy = by + perpY * shift
                        val hw = 54f + rng.nextFloat() * 18f
                        val hh = 44f + rng.nextFloat() * 16f
                        if (isClearOfEndpoints(hx, hy, hw) && !overlapsExisting(hx, hy, hw + 76f)) {
                            obstacles += TerrainObstacle(ObstacleKind.HOUSE, hx, hy, hw, hh, max(hw, hh), true, i % 3)
                        }
                    }

                    // Flanking street houses forming alley walls left & right
                    for (side in listOf(-1f, 1f)) {
                        val lateral = side * (225f + rng.nextFloat() * 85f)
                        val hx = bx + perpX * lateral
                        val hy = by + perpY * lateral
                        val hw = 62f + rng.nextFloat() * 24f
                        val hh = 50f + rng.nextFloat() * 20f
                        if (isClearOfEndpoints(hx, hy, hw) && !overlapsExisting(hx, hy, hw + 66f)) {
                            obstacles += TerrainObstacle(ObstacleKind.HOUSE, hx, hy, hw, hh, max(hw, hh), true, (i + if (side > 0) 1 else 2) % 3)
                        }
                    }
                }
            }

            StageBiome.JUNGLE -> {
                // Winding forest glade with giant trees & mossy boulders scattered through & around the route!
                val count = 26
                for (i in 0 until count) {
                    val along = (-120f) + rng.nextFloat() * (legDist + 260f)
                    val lateral = (rng.nextFloat() - 0.5f) * 760f
                    val cx = startX + dirX * along + perpX * lateral
                    val cy = startY + dirY * along + perpY * lateral
                    val isTree = rng.nextFloat() < 0.68f
                    val rad = if (isTree) (30f + rng.nextFloat() * 12f) else (28f + rng.nextFloat() * 16f)
                    if (isClearOfEndpoints(cx, cy, rad) && !overlapsExisting(cx, cy, rad + 84f)) {
                        obstacles += TerrainObstacle(
                            kind = if (isTree) ObstacleKind.TREE else ObstacleKind.BOULDER,
                            x = cx,
                            y = cy,
                            halfW = rad,
                            halfH = rad,
                            radius = rad,
                            isRect = false,
                            variant = i % 3
                        )
                    }
                }
            }

            StageBiome.RIVER_ROCKS -> {
                // Wide flowing river bands across the path with dry stepping stones + solid river boulders!
                val riverBands = listOf(0.28f, 0.54f, 0.78f)
                for ((bIdx, frac) in riverBands.withIndex()) {
                    val along = legDist * frac
                    val cx = startX + dirX * along
                    val cy = startY + dirY * along
                    surfaceZones += TerrainSurfaceZone(
                        kind = SurfaceZoneKind.WATER_CHANNEL,
                        x = cx,
                        y = cy,
                        halfW = 480f,
                        halfH = 98f,
                        angleRad = routeAngleRad + (PI.toFloat() * 0.5f)
                    )
                    // Place 3 dry stepping stone islands across the river band for agile crossing
                    for (s in -1..1) {
                        val lat = s * 135f + (if (bIdx % 2 == 0) 30f else -30f)
                        val sx = cx + perpX * lat
                        val sy = cy + perpY * lat
                        surfaceZones += TerrainSurfaceZone(
                            kind = SurfaceZoneKind.STEPPING_STONE,
                            x = sx,
                            y = sy,
                            halfW = 54f,
                            halfH = 44f,
                            angleRad = routeAngleRad
                        )
                    }
                }
                // Solid river rocks jutting out of the water and banks
                val rockCount = 22
                for (i in 0 until rockCount) {
                    val along = (-80f) + rng.nextFloat() * (legDist + 200f)
                    val lateral = (rng.nextFloat() - 0.5f) * 700f
                    val rx = startX + dirX * along + perpX * lateral
                    val ry = startY + dirY * along + perpY * lateral
                    val rad = 28f + rng.nextFloat() * 18f
                    if (isClearOfEndpoints(rx, ry, rad) && !overlapsExisting(rx, ry, rad + 86f)) {
                        obstacles += TerrainObstacle(
                            kind = ObstacleKind.RIVER_ROCK,
                            x = rx,
                            y = ry,
                            halfW = rad,
                            halfH = rad,
                            radius = rad,
                            isRect = false,
                            variant = i % 3
                        )
                    }
                }
            }

            StageBiome.SKY_WIND -> {
                // High-altitude Wind Streams (tailwind speed lanes!) + floating Sky Monolith pillars!
                val windFracs = listOf(0.24f, 0.52f, 0.78f)
                for ((wIdx, frac) in windFracs.withIndex()) {
                    val along = legDist * frac
                    val lat = (if (wIdx % 2 == 0) 85f else -85f)
                    val wx = startX + dirX * along + perpX * lat
                    val wy = startY + dirY * along + perpY * lat
                    surfaceZones += TerrainSurfaceZone(
                        kind = SurfaceZoneKind.WIND_STREAM,
                        x = wx,
                        y = wy,
                        halfW = 145f,
                        halfH = 56f,
                        angleRad = routeAngleRad
                    )
                }
                val pillarCount = 20
                for (i in 0 until pillarCount) {
                    val along = (-60f) + rng.nextFloat() * (legDist + 180f)
                    val lateral = (rng.nextFloat() - 0.5f) * 720f
                    val px = startX + dirX * along + perpX * lateral
                    val py = startY + dirY * along + perpY * lateral
                    val rad = 32f + rng.nextFloat() * 14f
                    if (isClearOfEndpoints(px, py, rad) && !overlapsExisting(px, py, rad + 92f)) {
                        obstacles += TerrainObstacle(
                            kind = ObstacleKind.SKY_PILLAR,
                            x = px,
                            y = py,
                            halfW = rad,
                            halfH = rad,
                            radius = rad,
                            isRect = false,
                            variant = i % 3
                        )
                    }
                }
            }

            StageBiome.TEMPLE_FORTRESS -> {
                // Monumental Courtyard Pagoda Pillars & Stone Walls creating tactical choke lanes!
                val rows = (legDist / 195f).toInt().coerceIn(4, 9)
                for (i in 1 until rows) {
                    val along = (i.toFloat() / rows) * legDist
                    val bx = startX + dirX * along
                    val by = startY + dirY * along
                    val pattern = if (i % 2 == 0) listOf(-170f, 170f) else listOf(-250f, 0f, 250f)
                    for (lat in pattern) {
                        val px = bx + perpX * lat
                        val py = by + perpY * lat
                        val hw = if (lat == 0f) 56f else 42f
                        val hh = 42f
                        if (isClearOfEndpoints(px, py, hw) && !overlapsExisting(px, py, hw + 80f)) {
                            obstacles += TerrainObstacle(ObstacleKind.TEMPLE_PILLAR, px, py, hw, hh, max(hw, hh), true, i % 2)
                        }
                    }
                }
            }
        }
    }

    /**
     * Pushes a circular entity (Hero or Enemy) cleanly outside all solid terrain obstacles.
     * Writes resolved (x, y) into [outXY] (size >= 2) with zero heap allocations.
     */
    fun resolveEntityCollision(x: Float, y: Float, entityRadius: Float, outXY: FloatArray) {
        var rx = x
        var ry = y
        for (i in 0 until obstacles.size) {
            val o = obstacles[i]
            if (o.isRect) {
                val minX = o.x - o.halfW
                val maxX = o.x + o.halfW
                val minY = o.y - o.halfH
                val maxY = o.y + o.halfH
                val closestX = rx.coerceIn(minX, maxX)
                val closestY = ry.coerceIn(minY, maxY)
                val dx = rx - closestX
                val dy = ry - closestY
                val distSq = dx * dx + dy * dy
                if (distSq < entityRadius * entityRadius) {
                    if (distSq > 0.0001f) {
                        val d = sqrt(distSq)
                        val push = entityRadius - d
                        rx += (dx / d) * push
                        ry += (dy / d) * push
                    } else {
                        // Entity center inside rect: push out along nearest edge
                        val penL = abs(rx - minX)
                        val penR = abs(maxX - rx)
                        val penT = abs(ry - minY)
                        val penB = abs(maxY - ry)
                        val minPen = min(min(penL, penR), min(penT, penB))
                        when (minPen) {
                            penL -> rx = minX - entityRadius
                            penR -> rx = maxX + entityRadius
                            penT -> ry = minY - entityRadius
                            else -> ry = maxY + entityRadius
                        }
                    }
                }
            } else {
                val dx = rx - o.x
                val dy = ry - o.y
                val minDist = o.radius + entityRadius
                val distSq = dx * dx + dy * dy
                if (distSq < minDist * minDist) {
                    if (distSq > 0.0001f) {
                        val d = sqrt(distSq)
                        val push = minDist - d
                        rx += (dx / d) * push
                        ry += (dy / d) * push
                    } else {
                        rx += minDist
                    }
                }
            }
        }
        outXY[0] = rx
        outXY[1] = ry
    }

    /**
     * Checks if a point/projectile hits any solid obstacle (houses, boulders, pillars).
     */
    fun hitsSolidObstacle(x: Float, y: Float, radius: Float): Boolean {
        for (i in 0 until obstacles.size) {
            val o = obstacles[i]
            if (o.isRect) {
                val closestX = x.coerceIn(o.x - o.halfW, o.x + o.halfW)
                val closestY = y.coerceIn(o.y - o.halfH, o.y + o.halfH)
                val dx = x - closestX
                val dy = y - closestY
                if (dx * dx + dy * dy < radius * radius) return true
            } else {
                val dx = x - o.x
                val dy = y - o.y
                val lim = o.radius + radius
                if (dx * dx + dy * dy < lim * lim) return true
            }
        }
        return false
    }

    /**
     * Evaluates special ground zones (Water slows unless on Stepping Stone; Wind Stream speeds up!).
     * Returns speed multiplier & flags: 0 = normal, 1 = water, 2 = wind boost.
     */
    fun sampleSurfaceType(x: Float, y: Float): Int {
        var inWater = false
        var onSteppingStone = false
        for (i in 0 until surfaceZones.size) {
            val z = surfaceZones[i]
            val dx = x - z.x
            val dy = y - z.y
            val cosA = cos(-z.angleRad)
            val sinA = sin(-z.angleRad)
            val lx = dx * cosA - dy * sinA
            val ly = dx * sinA + dy * cosA
            if (abs(lx) <= z.halfW && abs(ly) <= z.halfH) {
                when (z.kind) {
                    SurfaceZoneKind.WIND_STREAM -> return SURFACE_WIND
                    SurfaceZoneKind.STEPPING_STONE -> onSteppingStone = true
                    SurfaceZoneKind.WATER_CHANNEL -> inWater = true
                }
            }
        }
        return if (inWater && !onSteppingStone) SURFACE_WATER else SURFACE_NORMAL
    }

    companion object {
        const val SURFACE_NORMAL = 0
        const val SURFACE_WATER = 1
        const val SURFACE_WIND = 2
    }
}
