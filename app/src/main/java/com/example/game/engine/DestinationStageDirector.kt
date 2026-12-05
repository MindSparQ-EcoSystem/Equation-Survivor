package com.example.game.engine

import com.example.game.audio.SoundEffect
import com.example.game.audio.SoundEngine
import com.example.game.data.BestiaryCatalog
import com.example.game.data.EnemyClass
import com.example.game.data.GameMode
import com.example.game.data.HazardType
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Drives the Stage-by-Stage Destination Expedition & Biome Progression loop:
 * - Each Round spawns a distinct Location Biome (City Alleys, Deep Jungle, River & Rocks, Sky Wind, Temple)
 * - Each Round requires explicit Mission Objectives (Kills + Coins) to unlock the Destination Portal
 * - Reaching & charging the unlocked Destination triggers "ROUND FINISHED!" so the player can
 *   upgrade Armor/HP with Coins and step into the Next Round / Next Biome!
 */
class DestinationStageDirector(
    private val mode: GameMode
) {
    val isEnabled: Boolean = mode != GameMode.BOSS_RUSH
    val totalStages: Int = when (mode) {
        GameMode.ENDLESS, GameMode.TRAINING -> 0
        else -> 5
    }

    var isActive: Boolean = false
        private set
    var stageNumber: Int = 1
        private set
    var destX: Float = 0f
        private set
    var destY: Float = 0f
        private set
    val portalRadius: Float = 94f

    // Per-Round Mission Objectives (Kills + Coins required to unlock Destination Portal!)
    var stageStartKills: Int = 0
        private set
    var stageStartCoins: Int = 0
        private set
    var requiredKills: Int = 6
        private set
    var requiredCoins: Int = 30
        private set
    private var missionUnlockAnnounced: Boolean = false

    // Every-Stage Big Killer Boss ("ठूलो किलर") — spawns every single stage for epic solo or 2-player takedown!
    var stageBigKillerSpawned: Boolean = false
        private set
    var stageBigKillerDefeated: Boolean = false
        private set
    var stageBigKillerName: String = "Alley Iron Killer"
        private set
    var stageSeedOverride: Int? = null

    var stageOriginX: Float = 0f
        private set
    var stageOriginY: Float = 0f
        private set
    var doorOpenFraction: Float = 0f
        private set

    var captureProgress: Float = 0f
        private set
    var insideDestination: Boolean = false
        private set
    var awaitingFinalBossKill: Boolean = false
        private set

    // Clean "ROUND FINISHED!" pause modal waiting for player to click "NEXT ROUND"
    var pendingRoundClear: RoundClearedSummary? = null
        private set

    var stageClearAnimTimer: Float = 0f
        private set
    val stageClearAnimMax: Float = 2.6f
    var stageClearTitle: String? = null
        private set
    var stageClearSubtitle: String? = null
        private set

    private var lastBearingAngle: Float = -0.65f
    private var initialStageDist: Float = 1000f
    private var midAmbushTriggered: Boolean = false
    private var gateAmbushTriggered: Boolean = false
    private var routeHazardRefreshTimer: Float = 4.5f
    private var portalDefenseTimer: Float = 0f
    private var lastLockedWarnTimer: Float = 0f

    fun currentBiome(): StageBiome = StageBiome.forStage(stageNumber)

    fun phaseNameForStage(stage: Int): String = StageBiome.forStage(stage).titleEn

    fun stageKillsProgress(engine: SurvivalEngine): Int =
        ((engine.kills + if (engine.coopActive) engine.coopPartnerKills else 0) - stageStartKills).coerceAtLeast(0)

    fun stageCoinsProgress(engine: SurvivalEngine): Int =
        ((engine.totalRawCoinsCollected + if (engine.coopActive) engine.coopPartnerCoins else 0) - stageStartCoins).coerceAtLeast(0)

    fun isMissionUnlocked(engine: SurvivalEngine): Boolean =
        mode == GameMode.TRAINING ||
            (stageKillsProgress(engine) >= requiredKills &&
                stageCoinsProgress(engine) >= requiredCoins &&
                stageBigKillerDefeated)

    fun onStageBigKillerKilled(engine: SurvivalEngine) {
        if (stageBigKillerDefeated) return
        stageBigKillerDefeated = true
        engine.showBanner("★ BIG KILLER DEFEATED! अब Destination Portal तिर जा!")
    }

    fun startFirstStage(engine: SurvivalEngine, seed: Int? = null) {
        if (!isEnabled) return
        stageNumber = 1
        stageSeedOverride = seed
        awaitingFinalBossKill = false
        pendingRoundClear = null
        spawnDestinationForStage(engine, announce = true)
    }

    fun syncToStageFromHost(engine: SurvivalEngine, targetStage: Int, targetSeed: Int) {
        if (targetStage <= stageNumber) return
        pendingRoundClear = null
        stageNumber = targetStage
        stageSeedOverride = targetSeed
        for (e in engine.enemies) {
            if (e.active) e.active = false
        }
        for (z in engine.zones) {
            z.active = false
        }
        val nextBiome = StageBiome.forStage(stageNumber)
        stageClearAnimTimer = stageClearAnimMax
        stageClearTitle = "ROUND $stageNumber · ${nextBiome.titleEn}"
        stageClearSubtitle = nextBiome.titleNepali
        spawnDestinationForStage(engine, announce = false)
    }

    fun update(dt: Float, engine: SurvivalEngine, soundEngine: SoundEngine) {
        if (!isEnabled || pendingRoundClear != null) return

        if (stageClearAnimTimer > 0f) {
            stageClearAnimTimer = (stageClearAnimTimer - dt).coerceAtLeast(0f)
            if (stageClearAnimTimer <= 0f) {
                stageClearTitle = null
                stageClearSubtitle = null
            }
        }
        if (lastLockedWarnTimer > 0f) lastLockedWarnTimer -= dt

        if (!isActive || awaitingFinalBossKill) return

        // Announce immediately the moment Kill & Coin & Big Killer objectives finish -> Castle Gate Doors Swing Open!
        val unlocked = isMissionUnlocked(engine)
        if (unlocked) {
            doorOpenFraction = (doorOpenFraction + dt * 1.15f).coerceAtMost(1f)
        } else {
            doorOpenFraction = (doorOpenFraction - dt * 1.5f).coerceAtLeast(0f)
        }
        if (unlocked && !missionUnlockAnnounced) {
            missionUnlockAnnounced = true
            soundEngine.play(SoundEffect.LEVEL_UP)
            engine.spawnShockwave(destX, destY, 240f, 0xFF2ED573L)
            engine.spawnShockwave(destX, destY, 165f, 0xFFF5BC42L)
            engine.showBanner("🏰 किलाको ढोका खुल्यो! ढोकाभित्र पसेर अर्को स्टेजमा जा!")
        }

        val dx = destX - engine.playerX
        val dy = destY - engine.playerY
        val dist = sqrt(dx * dx + dy * dy)
        val travelFraction = (1f - (dist / initialStageDist.coerceAtLeast(1f))).coerceIn(0f, 1f)

        // 1. Mid-route ambush as player weaves around buildings / trees / river rocks
        if (!midAmbushTriggered && travelFraction >= 0.34f) {
            midAmbushTriggered = true
            spawnRouteDifficultyAmbush(engine, distFraction = 0.54f, heavy = false)
            engine.tacticalDirector.onRouteAmbush(stageNumber)
        }

        // 2. Stage Big Killer Boss ("ठूलो किलर") guarding the Destination entrance EVERY STAGE!
        if (!gateAmbushTriggered && (travelFraction >= 0.45f || dist < 520f)) {
            gateAmbushTriggered = true
            spawnStageBigKillerBoss(engine)
            engine.showBanner("⚠ STAGE $stageNumber BIG KILLER: $stageBigKillerName!")
        }

        // 3. Corridor environmental hazards
        routeHazardRefreshTimer -= dt
        if (routeHazardRefreshTimer <= 0f && dist > portalRadius + 80f) {
            routeHazardRefreshTimer = (7.2f - stageNumber * 0.45f).coerceAtLeast(3.8f)
            spawnCorridorHazard(engine, dx, dy, dist)
        }

        // 4. Destination Portal Entry & Capture (Requires Kill + Coin + Big Killer Boss takedown!)
        insideDestination = dist <= portalRadius + 16f
        if (insideDestination) {
            if (!unlocked) {
                captureProgress = (captureProgress - dt * 0.2f).coerceAtLeast(0f)
                if (lastLockedWarnTimer <= 0f) {
                    lastLockedWarnTimer = 2.6f
                    val remKills = (requiredKills - stageKillsProgress(engine)).coerceAtLeast(0)
                    val remCoins = (requiredCoins - stageCoinsProgress(engine)).coerceAtLeast(0)
                    val parts = mutableListOf<String>()
                    if (!stageBigKillerDefeated) parts += "Big Killer"
                    if (remKills > 0) parts += "$remKills Kill"
                    if (remCoins > 0) parts += "$remCoins Coin"
                    engine.showBanner("LOCKED! पहिला ${parts.joinToString(" + ")} पूरा गर!")
                    if (!stageBigKillerSpawned) {
                        gateAmbushTriggered = true
                        spawnStageBigKillerBoss(engine)
                    }
                    // Spawn a nearby challenger + coin stash if player arrived early without enough kills/coins
                    if (remKills > 0 && engine.activeEnemiesCountPublic() < 5) {
                        val defId = engine.worldDef.enemyIds[Random.nextInt(engine.worldDef.enemyIds.size)]
                        val base = BestiaryCatalog.getById(defId)
                        val ang = Random.nextFloat() * 2f * PI.toFloat()
                        engine.spawnEnemyAtPublic(
                            def = base,
                            x = destX + cos(ang) * (portalRadius + 145f),
                            y = destY + sin(ang) * (portalRadius + 145f),
                            isMiniBoss = false,
                            isFinalBoss = false,
                            scaleMult = engine.worldDef.difficultyMultiplier * engine.playerPowerRating()
                        )
                    }
                    if (remCoins > 0) {
                        val cAng = Random.nextFloat() * 2f * PI.toFloat()
                        engine.spawnPickup(
                            PickupKind.COIN,
                            destX + cos(cAng) * (portalRadius + 85f),
                            destY + sin(cAng) * (portalRadius + 85f),
                            value = (12 + stageNumber * 3),
                            announce = false
                        )
                    }
                }
            } else {
                val chargeRate = 1f / (1.85f + (stageNumber - 1) * 0.14f).coerceAtMost(2.55f)
                captureProgress = (captureProgress + dt * chargeRate).coerceIn(0f, 1f)

                portalDefenseTimer -= dt
                if (portalDefenseTimer <= 0f && captureProgress < 0.85f && engine.activeEnemiesCountPublic() < 6) {
                    portalDefenseTimer = 1.85f
                    val defId = engine.worldDef.enemyIds[Random.nextInt(engine.worldDef.enemyIds.size)]
                    val base = BestiaryCatalog.getById(defId)
                    val ang = Random.nextFloat() * 2f * PI.toFloat()
                    engine.spawnEnemyAtPublic(
                        def = base,
                        x = destX + cos(ang) * (portalRadius + 165f),
                        y = destY + sin(ang) * (portalRadius + 165f),
                        isMiniBoss = false,
                        isFinalBoss = false,
                        scaleMult = engine.worldDef.difficultyMultiplier * engine.playerPowerRating()
                    )
                }

                if (captureProgress >= 1f) {
                    completeCurrentStage(engine, soundEngine)
                }
            }
        } else if (captureProgress > 0f) {
            captureProgress = (captureProgress - dt * 0.12f).coerceAtLeast(0f)
        }
    }

    private fun spawnDestinationForStage(engine: SurvivalEngine, announce: Boolean) {
        isActive = true
        captureProgress = 0f
        doorOpenFraction = 0f
        insideDestination = false
        midAmbushTriggered = false
        gateAmbushTriggered = false
        missionUnlockAnnounced = false
        stageBigKillerSpawned = false
        stageBigKillerDefeated = (mode == GameMode.TRAINING)
        stageBigKillerName = com.example.game.firebase.CoopRepository.stageBigKillerName(stageNumber)
        portalDefenseTimer = 0.6f
        routeHazardRefreshTimer = 3.5f

        stageStartKills = engine.kills + if (engine.coopActive) engine.coopPartnerKills else 0
        stageStartCoins = engine.totalRawCoinsCollected + if (engine.coopActive) engine.coopPartnerCoins else 0
        val coopMult = if (engine.coopActive) 1.45f else 1f
        requiredKills = ((5 + (stageNumber - 1) * 3) * coopMult).toInt().coerceAtMost(32)
        requiredCoins = ((25 + (stageNumber - 1) * 20) * coopMult).toInt().coerceAtMost(200)

        val stageRng = if (stageSeedOverride != null) {
            Random(stageSeedOverride!! + stageNumber * 997)
        } else {
            Random.Default
        }
        val deltaAngle = (if (stageRng.nextBoolean()) 1f else -1f) * (1.10f + stageRng.nextFloat() * 1.0f)
        lastBearingAngle = if (stageNumber == 1) {
            -0.55f + (stageRng.nextFloat() - 0.5f) * 0.5f
        } else {
            lastBearingAngle + deltaAngle
        }

        val legDistance = (980f + (stageNumber - 1) * 160f).coerceAtMost(1650f)
        initialStageDist = legDistance
        val originX = if (engine.coopActive && stageNumber == 1) 0f else engine.playerX
        val originY = if (engine.coopActive && stageNumber == 1) 0f else engine.playerY
        stageOriginX = originX
        stageOriginY = originY
        destX = originX + cos(lastBearingAngle) * legDistance
        destY = originY + sin(lastBearingAngle) * legDistance

        // Generate this Stage's handcrafted Biome Obstacles & Surface Zones (Alleys / Jungle / River / Sky / Temple)!
        engine.terrain.generateForStage(
            stageNumber = stageNumber,
            startX = originX,
            startY = originY,
            destX = destX,
            destY = destY
        )

        // Seed glittering Coin Trail clusters along alleys/trees/stepping stones so players collect coins en route!
        val perpAngle = lastBearingAngle + (PI.toFloat() * 0.5f)
        val coinPacks = 6
        for (c in 1..coinPacks) {
            val frac = c.toFloat() / (coinPacks + 1)
            val lat = (if (c % 2 == 0) 1f else -1f) * (75f + (c % 3) * 38f)
            var cx = engine.playerX + cos(lastBearingAngle) * (legDistance * frac) + cos(perpAngle) * lat
            var cy = engine.playerY + sin(lastBearingAngle) * (legDistance * frac) + sin(perpAngle) * lat
            val resolved = FloatArray(2)
            engine.terrain.resolveEntityCollision(cx, cy, 24f, resolved)
            cx = resolved[0]
            cy = resolved[1]
            engine.spawnPickup(
                kind = PickupKind.COIN,
                x = cx,
                y = cy,
                value = (8 + stageNumber * 3),
                announce = false
            )
        }

        // Place initial guarded MAJOR POWER OFFER along the route
        val offerDist = legDistance * 0.48f
        val sideOffset = (if (stageNumber % 2 == 0) 1f else -1f) * 85f
        val offerResolved = FloatArray(2)
        engine.terrain.resolveEntityCollision(
            engine.playerX + cos(lastBearingAngle) * offerDist + cos(perpAngle) * sideOffset,
            engine.playerY + sin(lastBearingAngle) * offerDist + sin(perpAngle) * sideOffset,
            32f,
            offerResolved
        )
        engine.spawnPickup(PickupKind.MAJOR_POWER_OFFER, offerResolved[0], offerResolved[1], stageNumber, announce = false)

        // Seed 2 early corridor hazards
        spawnCorridorHazardAt(engine, legDistance * 0.34f, 30f)
        spawnCorridorHazardAt(engine, legDistance * 0.66f, -35f)

        // Small vanguard squad along the route
        spawnRouteDifficultyAmbush(engine, distFraction = 0.28f, heavy = false)

        if (announce) {
            val biome = currentBiome()
            val (dirNepali, dirArrow) = directionLabelsForAngle(lastBearingAngle)
            engine.tacticalDirector.onDestinationOpened(
                stageNumber = stageNumber,
                phaseName = biome.titleEn,
                directionHint = dirNepali,
                directionArrow = dirArrow
            )
        }
    }

    private fun completeCurrentStage(engine: SurvivalEngine, soundEngine: SoundEngine) {
        val clearedStage = stageNumber
        val clearedBiome = StageBiome.forStage(clearedStage)
        val nextStage = stageNumber + 1
        val nextBiome = StageBiome.forStage(nextStage)

        // Heroic Stage Clear shockwave & VFX!
        engine.spawnShockwave(destX, destY, 340f, 0xFFF5BC42L)
        engine.spawnShockwave(destX, destY, 220f, 0xFF2ED573L)
        engine.spawnParticles(destX, destY, 0xFFF5BC42L, 32)
        engine.spawnParticles(destX, destY, 0xFF38E8FFL, 20)
        engine.damageInCircle(destX, destY, 310f, 180f * engine.totalDamageMultiplier(), null)
        engine.triggerScreenShake(9f)
        soundEngine.play(SoundEffect.EVOLUTION)

        // Stage Clear Rewards: Heal + Bonus Coins + Bank +1 Free Offer
        engine.healPlayer(engine.playerMaxHp * 0.40f)
        val stageCoinBonus = ((65 + clearedStage * 32) * engine.totalCoinMultiplier()).toInt().coerceAtLeast(45)
        engine.awardCoins(stageCoinBonus)
        engine.bankOfferCredits(1, reason = null)

        val isFinalBossNext = totalStages > 0 && clearedStage >= totalStages &&
            (mode == GameMode.STORY_CAMPAIGN || mode == GameMode.CHALLENGE)

        // Pause cleanly on the "ROUND FINISHED!" transition card so player sees FINISHED,
        // can spend Coins on Armor/HP right away, and tap "NEXT ROUND →" to enter the new biome!
        pendingRoundClear = RoundClearedSummary(
            clearedStage = clearedStage,
            clearedBiomeTitle = clearedBiome.titleEn,
            clearedBiomeNepali = clearedBiome.titleNepali,
            nextStage = nextStage,
            nextBiomeTitle = if (isFinalBossNext) "FINAL BOSS ARENA" else nextBiome.titleEn,
            nextBiomeNepali = if (isFinalBossNext) "अन्तिम बोस लडाइँ" else nextBiome.titleNepali,
            stageKills = stageKillsProgress(engine),
            requiredKills = requiredKills,
            stageCoins = stageCoinsProgress(engine),
            requiredCoins = requiredCoins,
            stageBonusCoins = stageCoinBonus,
            isFinalBossNext = isFinalBossNext
        )
    }

    /**
     * Called when the player taps "NEXT ROUND →" on the Round Finished screen!
     */
    fun proceedToNextRound(engine: SurvivalEngine, soundEngine: SoundEngine) {
        val summary = pendingRoundClear ?: return
        pendingRoundClear = null
        soundEngine.play(SoundEffect.POWER_UP_SURGE)

        if (summary.isFinalBossNext) {
            awaitingFinalBossKill = true
            isActive = false
            stageClearAnimTimer = stageClearAnimMax
            stageClearTitle = "FINAL BOSS SUMMONED!"
            stageClearSubtitle = "DEFEAT THE WORLD GUARDIAN"

            if (!engine.finalBossSpawned) {
                engine.finalBossSpawned = true
                val finalBoss = BestiaryCatalog.getById(engine.worldDef.finalBossId)
                engine.spawnEnemyAtPublic(
                    def = finalBoss,
                    x = engine.playerX + cos(lastBearingAngle) * 260f,
                    y = engine.playerY + sin(lastBearingAngle) * 260f,
                    isMiniBoss = false,
                    isFinalBoss = true,
                    scaleMult = 1.0f
                )
                engine.tacticalDirector.onBossSpawned(finalBoss.name)
                soundEngine.play(SoundEffect.BOSS_WARNING)
            }
            return
        }

        // Clear leftover enemies from previous biome cleanly for a fresh new location!
        for (e in engine.enemies) {
            if (e.active && !e.isFinalBoss && !e.isMiniBoss) {
                e.active = false
            }
        }
        for (z in engine.zones) {
            z.active = false
        }

        stageNumber = summary.nextStage
        val nextBiome = StageBiome.forStage(stageNumber)
        stageClearAnimTimer = stageClearAnimMax
        stageClearTitle = "ROUND $stageNumber · ${nextBiome.titleEn}"
        stageClearSubtitle = nextBiome.titleNepali
        engine.tacticalDirector.onStageCleared(summary.clearedStage, nextBiome.titleEn)

        // Mini-boss ambush on Stage 3 transition in Campaign/Challenge
        if (summary.clearedStage == 2 && !engine.miniBossSpawned && (mode == GameMode.STORY_CAMPAIGN || mode == GameMode.CHALLENGE)) {
            engine.miniBossSpawned = true
            val mini = BestiaryCatalog.getById(engine.worldDef.miniBossId)
            engine.spawnEnemyAtPublic(
                def = mini,
                x = engine.playerX + cos(lastBearingAngle + 1.2f) * 290f,
                y = engine.playerY + sin(lastBearingAngle + 1.2f) * 290f,
                isMiniBoss = true,
                isFinalBoss = false,
                scaleMult = 0.95f
            )
            engine.tacticalDirector.onBossSpawned(mini.name)
            soundEngine.play(SoundEffect.BOSS_WARNING)
        }

        spawnDestinationForStage(engine, announce = false)
    }

    private fun spawnRouteDifficultyAmbush(engine: SurvivalEngine, distFraction: Float, heavy: Boolean) {
        val dx = destX - engine.playerX
        val dy = destY - engine.playerY
        val cx = engine.playerX + dx * distFraction
        val cy = engine.playerY + dy * distFraction
        val scale = engine.worldDef.difficultyMultiplier * engine.playerPowerRating() * (if (heavy) 1.25f else 1.08f)

        val worldDefs = engine.worldDef.enemyIds.map { BestiaryCatalog.getById(it) }
        val tankDef = worldDefs.firstOrNull { it.enemyClass == EnemyClass.TANK } ?: worldDefs.last()
        val rangedDef = worldDefs.firstOrNull { it.enemyClass == EnemyClass.RANGED } ?: worldDefs.first()
        val exploderDef = worldDefs.firstOrNull { it.enemyClass == EnemyClass.EXPLODER } ?: worldDefs.first()
        val perp = lastBearingAngle + PI.toFloat() * 0.5f

        val strongTank = tankDef.copy(
            maxHp = tankDef.maxHp * 1.45f,
            radius = tankDef.radius * 1.15f
        )
        engine.spawnEnemyAtPublic(
            def = strongTank,
            x = cx,
            y = cy,
            isMiniBoss = false,
            isFinalBoss = false,
            scaleMult = scale
        )

        val wingCount = (1 + (stageNumber / 2)).coerceIn(1, 3)
        for (k in 0 until wingCount) {
            val side = if (k % 2 == 0) 1f else -1f
            val chosen = when (k) {
                0 -> rangedDef
                1 -> exploderDef
                else -> worldDefs.last()
            }
            engine.spawnEnemyAtPublic(
                def = chosen,
                x = cx + cos(perp) * (72f * side),
                y = cy + sin(perp) * (72f * side),
                isMiniBoss = false,
                isFinalBoss = false,
                scaleMult = scale
            )
        }
    }

    private fun spawnStageBigKillerBoss(engine: SurvivalEngine) {
        if (stageBigKillerSpawned) return
        stageBigKillerSpawned = true
        val scale = engine.worldDef.difficultyMultiplier * engine.playerPowerRating()
        val baseDef = BestiaryCatalog.getById(engine.worldDef.miniBossId)
        val killerMaxHp = if (engine.coopActive) {
            com.example.game.firebase.CoopRepository.stageBigKillerMaxHp(stageNumber)
        } else {
            (460f + (stageNumber - 1) * 290f) * scale.coerceIn(1f, 2.4f)
        }
        val killerDef = baseDef.copy(
            name = stageBigKillerName,
            enemyClass = EnemyClass.MINI_BOSS,
            maxHp = killerMaxHp,
            speed = (baseDef.speed * (0.95f + stageNumber * 0.04f)).coerceAtMost(135f),
            damage = baseDef.damage * (0.9f + stageNumber * 0.14f),
            radius = 38f,
            xpValue = 90 + stageNumber * 25,
            coinChance = 1.0f
        )
        engine.spawnStageBigKillerPublic(
            def = killerDef,
            x = destX,
            y = destY
        )
        engine.tacticalDirector.onBossSpawned(stageBigKillerName)
        val guards = (2 + (stageNumber / 3)).coerceAtMost(3)
        for (i in 0 until guards) {
            val a = i * (2f * PI.toFloat() / guards)
            val def = BestiaryCatalog.getById(engine.worldDef.enemyIds[(i + 1) % engine.worldDef.enemyIds.size])
            engine.spawnEnemyAtPublic(
                def = def,
                x = destX + cos(a) * (portalRadius + 28f),
                y = destY + sin(a) * (portalRadius + 28f),
                isMiniBoss = false,
                isFinalBoss = false,
                scaleMult = scale
            )
        }
    }

    private fun spawnCorridorHazard(engine: SurvivalEngine, dx: Float, dy: Float, dist: Float) {
        val aheadDist = (155f + Random.nextFloat() * 145f).coerceAtMost(dist - 85f)
        if (aheadDist < 90f) return
        val dirAngle = atan2(dy, dx)
        val lateral = (Random.nextFloat() - 0.5f) * 140f
        val perp = dirAngle + PI.toFloat() * 0.5f
        val hx = engine.playerX + cos(dirAngle) * aheadDist + cos(perp) * lateral
        val hy = engine.playerY + sin(dirAngle) * aheadDist + sin(perp) * lateral
        spawnHazardZone(engine, hx, hy, duration = 6.2f)
    }

    private fun spawnCorridorHazardAt(engine: SurvivalEngine, alongDist: Float, lateral: Float) {
        val perp = lastBearingAngle + PI.toFloat() * 0.5f
        val hx = engine.playerX + cos(lastBearingAngle) * alongDist + cos(perp) * lateral
        val hy = engine.playerY + sin(lastBearingAngle) * alongDist + sin(perp) * lateral
        spawnHazardZone(engine, hx, hy, duration = 12f)
    }

    private fun spawnHazardZone(engine: SurvivalEngine, hx: Float, hy: Float, duration: Float) {
        val (kind, color, rad) = when (engine.worldDef.hazardType) {
            HazardType.POISON_SPORES -> Triple(ZoneKind.WORLD_POISON_VENT, 0xFF4ADE80L, 76f)
            HazardType.LAVA_FISSURES -> Triple(ZoneKind.WORLD_LAVA_FISSURE, 0xFFFF6B35L, 80f)
            HazardType.BLIZZARD_CHILL -> Triple(ZoneKind.WORLD_BLIZZARD, 0xFF60A5FAL, 105f)
            HazardType.EMP_PULSE -> Triple(ZoneKind.WORLD_EMP, 0xFF22D3EEL, 90f)
            HazardType.VOID_RIFT -> Triple(ZoneKind.WORLD_VOID_RIFT, 0xFFC084FCL, 96f)
        }
        engine.spawnZone(
            kind = kind,
            weaponId = null,
            evolved = false,
            x = hx,
            y = hy,
            radius = rad,
            damage = (9f + stageNumber * 2.5f) * engine.worldDef.difficultyMultiplier,
            duration = duration,
            colorHex = color
        )
    }

    fun directionToDestination(playerX: Float, playerY: Float): DestinationBearing {
        val dx = destX - playerX
        val dy = destY - playerY
        val distWorld = sqrt(dx * dx + dy * dy)
        val angle = atan2(dy, dx)
        val meters = (distWorld / 24f).toInt().coerceAtLeast(0)
        val (nepali, shortArrow) = directionLabelsForAngle(angle)
        return DestinationBearing(
            distanceMeters = meters,
            angleRad = angle,
            directionNepali = nepali,
            directionShort = shortArrow
        )
    }

    private fun directionLabelsForAngle(angleRad: Float): Pair<String, String> {
        val deg = ((angleRad * 180.0 / PI) + 360.0) % 360.0
        return when {
            deg < 22.5 || deg >= 337.5 -> "दायाँतिर जा!" to "→"
            deg < 67.5 -> "तल-दायाँ जा!" to "↘"
            deg < 112.5 -> "तलतिर जा!" to "↓"
            deg < 157.5 -> "तल-बायाँ जा!" to "↙"
            deg < 202.5 -> "बायाँतिर जा!" to "←"
            deg < 247.5 -> "माथि-बायाँ जा!" to "↖"
            deg < 292.5 -> "माथितिर जा!" to "↑"
            else -> "माथि-दायाँ जा!" to "↗"
        }
    }
}

data class DestinationBearing(
    val distanceMeters: Int,
    val angleRad: Float,
    val directionNepali: String,
    val directionShort: String
)
