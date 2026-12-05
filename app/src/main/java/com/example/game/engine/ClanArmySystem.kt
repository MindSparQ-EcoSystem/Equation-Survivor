package com.example.game.engine

import com.example.game.audio.SoundEffect
import com.example.game.audio.SoundEngine
import com.example.game.data.ArmorId
import com.example.game.data.GameCatalog
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Clash/Castle-Clan inspired recruitable troop classes that fight alongside the hero!
 */
enum class AllyKind(
    val displayName: String,
    val nepaliName: String,
    val shortLabel: String,
    val coinCost: Int,
    val baseHp: Float,
    val moveSpeed: Float,
    val attackRange: Float,
    val attackCooldown: Float,
    val baseDamage: Float,
    val accentColorHex: Long
) {
    CLONE_WARRIOR(
        displayName = "War Clone",
        nepaliName = "क्लोन योद्धा",
        shortLabel = "CLONE",
        coinCost = 35,
        baseHp = 135f,
        moveSpeed = 198f,
        attackRange = 215f,
        attackCooldown = 0.62f,
        baseDamage = 28f,
        accentColorHex = 0xFF38E8FFL
    ),
    ARCHER_SQUAD(
        displayName = "Royal Archer",
        nepaliName = "तीरन्दाज सेना",
        shortLabel = "ARCHER",
        coinCost = 55,
        baseHp = 105f,
        moveSpeed = 185f,
        attackRange = 340f,
        attackCooldown = 0.44f,
        baseDamage = 24f,
        accentColorHex = 0xFF2ED573L
    ),
    IRON_TITAN(
        displayName = "Iron Titan",
        nepaliName = "लौह महायोद्धा",
        shortLabel = "TITAN",
        coinCost = 80,
        baseHp = 270f,
        moveSpeed = 165f,
        attackRange = 96f,
        attackCooldown = 0.85f,
        baseDamage = 52f,
        accentColorHex = 0xFFF5BC42L
    )
}

class PooledAllyUnit {
    var active: Boolean = false
    var kind: AllyKind = AllyKind.CLONE_WARRIOR
    var x: Float = 0f
    var y: Float = 0f
    var hp: Float = 120f
    var maxHp: Float = 120f
    var facingRight: Boolean = true
    var attackTimer: Float = 0.25f
    var animCycle: Float = 0f
    var slashFlashTimer: Float = 0f
    var slashAngle: Float = 0f
    var formationSlot: Int = 0
    var lifeLeft: Float = 55f
    var maxLife: Float = 55f
}

/**
 * Manages the player's live Clan Army (War Clones, Royal Archers, Iron Titans)
 * plus Active Clickable Armor Design-Shots and Heavy Missile Launches!
 */
class ClanArmySystem {
    val units = Array(MAX_ALLIES) { PooledAllyUnit() }

    var activeUnitCount: Int = 0
        private set
    var totalRecruitedInRun: Int = 0
        private set

    // Active clickable weapon cooldowns
    var armorShotCooldownLeft: Float = 0f
    val armorShotCooldownMax: Float = 1.65f

    var missileLaunchCooldownLeft: Float = 0f
    val missileLaunchCooldownMax: Float = 3.2f

    var rallyCryTimer: Float = 0f

    fun clanRankTitle(stageNumber: Int): String = when {
        totalRecruitedInRun >= 6 || stageNumber >= 5 -> "CASTLE KING"
        totalRecruitedInRun >= 4 || stageNumber >= 4 -> "WARLORD"
        totalRecruitedInRun >= 2 || stageNumber >= 3 -> "CLAN CAPTAIN"
        totalRecruitedInRun >= 1 || stageNumber >= 2 -> "VANGUARD"
        else -> "RECRUIT"
    }

    fun countByKind(kind: AllyKind): Int {
        var c = 0
        for (u in units) {
            if (u.active && u.kind == kind) c++
        }
        return c
    }

    fun nextRecommendedKind(spendableCoins: Int): AllyKind {
        val clones = countByKind(AllyKind.CLONE_WARRIOR)
        val archers = countByKind(AllyKind.ARCHER_SQUAD)
        val titans = countByKind(AllyKind.IRON_TITAN)
        return when {
            clones == 0 -> AllyKind.CLONE_WARRIOR
            archers == 0 && spendableCoins >= AllyKind.ARCHER_SQUAD.coinCost -> AllyKind.ARCHER_SQUAD
            titans == 0 && spendableCoins >= AllyKind.IRON_TITAN.coinCost -> AllyKind.IRON_TITAN
            spendableCoins >= AllyKind.ARCHER_SQUAD.coinCost && archers <= clones -> AllyKind.ARCHER_SQUAD
            else -> AllyKind.CLONE_WARRIOR
        }
    }

    fun summonUnit(
        engine: SurvivalEngine,
        kind: AllyKind,
        soundEngine: SoundEngine,
        freeSummon: Boolean = false
    ): Boolean {
        if (activeUnitCount >= MAX_ALLIES) {
            // Heal & rally existing squad if already at max 4 units!
            rallySquad(engine, soundEngine)
            return false
        }
        if (!freeSummon && engine.spendableCoins() < kind.coinCost) {
            return false
        }
        val slotIndex = units.indexOfFirst { !it.active }
        if (slotIndex == -1) return false

        if (!freeSummon) {
            engine.spendCoinsInternal(kind.coinCost)
        }

        val angle = slotIndex * (PI.toFloat() * 0.5f) + 0.45f
        val sx = engine.playerX + cos(angle) * 58f
        val sy = engine.playerY + sin(angle) * 58f
        val scaleHp = kind.baseHp * (1f + (engine.destinationDirector.stageNumber - 1) * 0.22f)

        val u = units[slotIndex]
        u.active = true
        u.kind = kind
        u.x = sx
        u.y = sy
        u.maxHp = scaleHp
        u.hp = scaleHp
        u.facingRight = engine.facingRight
        u.attackTimer = 0.2f
        u.animCycle = Random.nextFloat() * 6f
        u.slashFlashTimer = 0f
        u.formationSlot = slotIndex
        u.maxLife = 65f
        u.lifeLeft = 65f

        totalRecruitedInRun++
        recountActive()

        engine.spawnShockwave(sx, sy, 95f, kind.accentColorHex)
        engine.spawnParticles(sx, sy, kind.accentColorHex, 18)
        engine.spawnParticles(sx, sy, 0xFFF5BC42L, 10)
        soundEngine.play(SoundEffect.POWER_UP_SURGE)
        engine.showBanner("⚔ ${kind.nepaliName} (${kind.displayName}) DEPLOYED! ($activeUnitCount/$MAX_ALLIES)")
        return true
    }

    fun rallySquad(engine: SurvivalEngine, soundEngine: SoundEngine) {
        if (activeUnitCount <= 0) return
        rallyCryTimer = 5.0f
        for (u in units) {
            if (!u.active) continue
            u.hp = u.maxHp
            u.lifeLeft = (u.lifeLeft + 18f).coerceAtMost(u.maxLife)
            engine.spawnShockwave(u.x, u.y, 70f, 0xFFF5BC42L)
        }
        engine.spawnShockwave(engine.playerX, engine.playerY, 180f, 0xFFF5BC42L)
        soundEngine.play(SoundEffect.LEVEL_UP)
        engine.showBanner("⚑ CLAN RALLY! सेनाको पावर र HP फुल भयो!")
    }

    /**
     * Active clickable ARMOR DESIGN-SHOT!
     * Clicking the Armor button unleashes a distinct geometric bullet pattern tied to the equipped Armor!
     */
    fun fireArmorDesignShot(engine: SurvivalEngine, soundEngine: SoundEngine): Boolean {
        if (armorShotCooldownLeft > 0.02f) return false
        val cdMult = engine.totalCooldownMultiplier()
        armorShotCooldownLeft = (armorShotCooldownMax * cdMult).coerceAtLeast(0.85f)

        val armor = engine.currentActiveArmor()
        val aim = engine.angleToNearestEnemy(680f) ?: engine.facingAngle
        val dmgMult = engine.totalDamageMultiplier() * (1f + engine.battleArmorBonus * 0.04f)
        val baseDmg = (34f + armor.bonusArmor * 2.8f + engine.playerLevel * 3.5f) * dmgMult
        val color = armor.colorHex

        engine.triggerMuzzleFlash(color, aim)
        engine.triggerScreenShake(5.5f)
        soundEngine.play(SoundEffect.SPECIAL_DASH)

        when (armor.id) {
            ArmorId.CLOTH_DAURA -> {
                // 5-Way Khukuri Starburst Fan
                val count = 5
                for (i in 0 until count) {
                    val a = aim + (i - 2) * 0.22f
                    val (d, c) = engine.rollDamage(baseDmg, extraCrit = 0.15f)
                    engine.spawnProjectile(
                        kind = ProjectileKind.SHADOW_BLADE,
                        weaponId = null,
                        fromEnemy = false,
                        evolved = false,
                        x = engine.playerX + cos(a) * 24f,
                        y = engine.playerY + sin(a) * 24f,
                        vx = cos(a) * 560f,
                        vy = sin(a) * 560f,
                        radius = 12f,
                        damage = d,
                        isCrit = c,
                        pierce = 3,
                        life = 1.45f,
                        splashRadius = 26f,
                        colorHex = 0xFF38E8FFL,
                        weaponLevel = 5
                    )
                }
            }
            ArmorId.PAHADI_LEATHER -> {
                // 7-Bolt Piercing Wind-Chevron Barrage!
                for (i in -3..3) {
                    val a = aim + i * 0.16f
                    val speed = 620f - kotlin.math.abs(i) * 35f
                    val (d, c) = engine.rollDamage(baseDmg * 1.08f, extraCrit = 0.18f)
                    engine.spawnProjectile(
                        kind = ProjectileKind.ARROW,
                        weaponId = null,
                        fromEnemy = false,
                        evolved = true,
                        x = engine.playerX + cos(a) * 26f,
                        y = engine.playerY + sin(a) * 26f,
                        vx = cos(a) * speed,
                        vy = sin(a) * speed,
                        radius = 11f,
                        damage = d,
                        isCrit = c,
                        pierce = 4,
                        life = 1.55f,
                        splashRadius = 0f,
                        colorHex = 0xFF2ED573L,
                        weaponLevel = 6
                    )
                }
            }
            ArmorId.GURKHA_IRON -> {
                // 10-Point Gurkha Iron Cannonball Nova Ring!
                val bolts = 10
                for (i in 0 until bolts) {
                    val a = aim + i * (2f * PI.toFloat() / bolts)
                    val (d, c) = engine.rollDamage(baseDmg * 1.18f, extraCrit = 0.18f)
                    engine.spawnProjectile(
                        kind = ProjectileKind.FIREBALL,
                        weaponId = null,
                        fromEnemy = false,
                        evolved = false,
                        x = engine.playerX + cos(a) * 24f,
                        y = engine.playerY + sin(a) * 24f,
                        vx = cos(a) * 470f,
                        vy = sin(a) * 470f,
                        radius = 14f,
                        damage = d,
                        isCrit = c,
                        pierce = 2,
                        life = 1.6f,
                        splashRadius = 68f,
                        colorHex = 0xFFCBD5E1L,
                        weaponLevel = 7
                    )
                }
                engine.spawnShockwave(engine.playerX, engine.playerY, 165f, 0xFFCBD5E1L)
            }
            ArmorId.HIMALAYAN_GOLD -> {
                // 14-Ray Himalayan Gold Dual-Spiral Frost & Solar Mandala!
                val rays = 14
                for (i in 0 until rays) {
                    val a = aim + i * (2f * PI.toFloat() / rays)
                    val speed = if (i % 2 == 0) 600f else 440f
                    val (d, c) = engine.rollDamage(baseDmg * 1.26f, extraCrit = 0.24f)
                    engine.spawnProjectile(
                        kind = if (i % 2 == 0) ProjectileKind.PLASMA_BEAM else ProjectileKind.FIREBALL,
                        weaponId = null,
                        fromEnemy = false,
                        evolved = true,
                        x = engine.playerX + cos(a) * 22f,
                        y = engine.playerY + sin(a) * 22f,
                        vx = cos(a) * speed,
                        vy = sin(a) * speed,
                        radius = 14f,
                        damage = d,
                        isCrit = c,
                        pierce = 5,
                        life = 1.55f,
                        splashRadius = 56f,
                        colorHex = 0xFFF5BC42L,
                        weaponLevel = 9
                    )
                }
                engine.damageAndChillInCircle(engine.playerX, engine.playerY, 200f, baseDmg * 0.75f, 2.4f, null)
                engine.spawnShockwave(engine.playerX, engine.playerY, 200f, 0xFFF5BC42L)
            }
            ArmorId.VAJRA_DIVINE -> {
                // 18-Ray Vajra Divine Chakra Supernova + Lightning Arcs!
                val rays = 18
                for (i in 0 until rays) {
                    val a = aim + i * (2f * PI.toFloat() / rays)
                    val (d, c) = engine.rollDamage(baseDmg * 1.42f, extraCrit = 0.30f)
                    engine.spawnProjectile(
                        kind = if (i % 2 == 0) ProjectileKind.PLASMA_BEAM else ProjectileKind.HOLY_CROSS,
                        weaponId = null,
                        fromEnemy = false,
                        evolved = true,
                        x = engine.playerX + cos(a) * 24f,
                        y = engine.playerY + sin(a) * 24f,
                        vx = cos(a) * 660f,
                        vy = sin(a) * 660f,
                        radius = 15f,
                        damage = d,
                        isCrit = c,
                        pierce = 6,
                        life = 1.75f,
                        splashRadius = 64f,
                        colorHex = 0xFF38E8FFL,
                        weaponLevel = 10
                    )
                }
                engine.spawnShockwave(engine.playerX, engine.playerY, 260f, 0xFF38E8FFL)
            }
        }

        // Also command all active Clan Army units to fire an instant synchronized salvo!
        for (u in units) {
            if (u.active) {
                u.attackTimer = 0f
                engine.spawnParticles(u.x, u.y, color, 5)
            }
        }
        return true
    }

    /**
     * Active clickable HEAVY MISSILE / METEOR LAUNCHER!
     * Fires homing explosive warheads + meteor strike straight at nearest Big Killer Boss or enemy pack!
     */
    fun fireMissileLaunch(engine: SurvivalEngine, soundEngine: SoundEngine): Boolean {
        if (missileLaunchCooldownLeft > 0.02f) return false
        val cdMult = engine.totalCooldownMultiplier()
        missileLaunchCooldownLeft = (missileLaunchCooldownMax * cdMult).coerceAtLeast(1.6f)

        val dmgMult = engine.totalDamageMultiplier()
        val warheadDmg = (78f + engine.playerLevel * 8f) * dmgMult
        val missileCount = 3 + (engine.destinationDirector.stageNumber / 2).coerceAtMost(3)
        val aim = engine.angleToNearestEnemy(760f) ?: engine.facingAngle

        engine.triggerMuzzleFlash(0xFFFF6B35L, aim)
        engine.triggerScreenShake(7.5f)
        soundEngine.play(SoundEffect.EVOLUTION)

        for (i in 0 until missileCount) {
            val spreadAngle = aim + (i - (missileCount - 1) * 0.5f) * 0.34f
            val (d, c) = engine.rollDamage(warheadDmg, extraCrit = 0.25f)
            engine.spawnProjectile(
                kind = ProjectileKind.FIREBALL,
                weaponId = null,
                fromEnemy = false,
                evolved = true,
                x = engine.playerX + cos(spreadAngle) * 26f,
                y = engine.playerY + sin(spreadAngle) * 26f,
                vx = cos(spreadAngle) * 520f,
                vy = sin(spreadAngle) * 520f,
                radius = 16f,
                damage = d,
                isCrit = c,
                pierce = 1,
                life = 2.1f,
                splashRadius = 110f,
                homingStrength = 6.5f,
                colorHex = 0xFFFF6B35L,
                weaponLevel = 10
            )
        }

        // Drop a guaranteed Orbital Meteor right onto the Stage Big Killer or nearest enemy!
        val boss = engine.activeStageBigKiller()
        val targetX: Float
        val targetY: Float
        if (boss != null) {
            targetX = boss.x
            targetY = boss.y
        } else {
            val nearIdx = engine.findNearestEnemyIndex(engine.playerX, engine.playerY, 620f, null)
            if (nearIdx != -1) {
                targetX = engine.enemies[nearIdx].x
                targetY = engine.enemies[nearIdx].y
            } else {
                targetX = engine.playerX + cos(aim) * 220f
                targetY = engine.playerY + sin(aim) * 220f
            }
        }
        engine.spawnZone(
            kind = ZoneKind.PLAYER_METEOR_TARGET,
            weaponId = null,
            evolved = true,
            x = targetX,
            y = targetY,
            radius = 128f,
            damage = warheadDmg * 1.45f,
            duration = 0.48f,
            colorHex = 0xFFFF6B35L
        )
        engine.spawnShockwave(engine.playerX, engine.playerY, 110f, 0xFFFF6B35L)
        return true
    }

    fun update(dt: Float, engine: SurvivalEngine, soundEngine: SoundEngine) {
        if (armorShotCooldownLeft > 0f) armorShotCooldownLeft = (armorShotCooldownLeft - dt).coerceAtLeast(0f)
        if (missileLaunchCooldownLeft > 0f) missileLaunchCooldownLeft = (missileLaunchCooldownLeft - dt).coerceAtLeast(0f)
        if (rallyCryTimer > 0f) rallyCryTimer = (rallyCryTimer - dt).coerceAtLeast(0f)

        val rallyBoost = if (rallyCryTimer > 0f) 1.38f else 1f
        val dmgMult = engine.totalDamageMultiplier() * rallyBoost
        val collisionOut = FloatArray(2)
        var count = 0

        for (u in units) {
            if (!u.active) continue
            u.lifeLeft -= dt
            if (u.lifeLeft <= 0f || u.hp <= 0f) {
                u.active = false
                engine.spawnParticles(u.x, u.y, u.kind.accentColorHex, 10)
                continue
            }
            count++
            if (u.slashFlashTimer > 0f) u.slashFlashTimer = (u.slashFlashTimer - dt).coerceAtLeast(0f)
            u.attackTimer -= dt

            // Find nearest enemy (prioritize Stage Big Killer if within 420 units!)
            val boss = engine.activeStageBigKiller()
            var targetIdx = -1
            if (boss != null) {
                val bdx = boss.x - u.x
                val bdy = boss.y - u.y
                if (bdx * bdx + bdy * bdy < 440f * 440f) {
                    targetIdx = engine.enemies.indexOf(boss)
                }
            }
            if (targetIdx == -1) {
                targetIdx = engine.findNearestEnemyIndex(u.x, u.y, 460f, null)
            }

            // Formation anchor around the hero
            val formAngle = u.formationSlot * (PI.toFloat() * 0.5f) + 0.5f
            val anchorX = engine.playerX + cos(formAngle) * 76f
            val anchorY = engine.playerY + sin(formAngle) * 76f

            // Keep units tethered near player so they never get lost across biomes
            val pdx = anchorX - u.x
            val pdy = anchorY - u.y
            val distToAnchor = sqrt(pdx * pdx + pdy * pdy)

            var desiredX = anchorX
            var desiredY = anchorY
            var hasTarget = false
            var targetX = anchorX
            var targetY = anchorY
            var targetDist = Float.MAX_VALUE

            if (targetIdx != -1 && distToAnchor < 390f) {
                val e = engine.enemies[targetIdx]
                hasTarget = true
                targetX = e.x
                targetY = e.y
                val edx = targetX - u.x
                val edy = targetY - u.y
                targetDist = sqrt(edx * edx + edy * edy)

                val preferredDist = when (u.kind) {
                    AllyKind.IRON_TITAN -> 54f
                    AllyKind.CLONE_WARRIOR -> 135f
                    AllyKind.ARCHER_SQUAD -> 225f
                }
                if (targetDist > preferredDist) {
                    desiredX = targetX
                    desiredY = targetY
                } else if (u.kind == AllyKind.ARCHER_SQUAD && targetDist < 120f) {
                    // Archers kite slightly back from enemies!
                    desiredX = u.x - (edx / targetDist.coerceAtLeast(1f)) * 120f
                    desiredY = u.y - (edy / targetDist.coerceAtLeast(1f)) * 120f
                } else {
                    desiredX = u.x
                    desiredY = u.y
                }
            }

            // Teleport-catchup if player went through a gate or zoomed far away
            if (distToAnchor > 580f) {
                u.x = anchorX
                u.y = anchorY
                engine.spawnParticles(u.x, u.y, u.kind.accentColorHex, 6)
            } else {
                val mx = desiredX - u.x
                val my = desiredY - u.y
                val mDist = sqrt(mx * mx + my * my)
                if (mDist > 12f) {
                    val spd = u.kind.moveSpeed * rallyBoost * (if (distToAnchor > 240f) 1.35f else 1f)
                    u.x += (mx / mDist) * spd * dt
                    u.y += (my / mDist) * spd * dt
                    u.animCycle += dt * 13f
                    if (kotlin.math.abs(mx) > 4f) u.facingRight = mx >= 0f
                }
            }

            engine.terrain.resolveEntityCollision(u.x, u.y, 15f, collisionOut)
            u.x = collisionOut[0]
            u.y = collisionOut[1]

            // Attack Logic!
            if (hasTarget && targetDist <= u.kind.attackRange && u.attackTimer <= 0f) {
                u.attackTimer = (u.kind.attackCooldown / rallyBoost).coerceAtLeast(0.24f)
                val aimAngle = atan2(targetY - u.y, targetX - u.x)
                u.facingRight = cos(aimAngle) >= 0f
                u.slashAngle = aimAngle
                u.slashFlashTimer = 0.18f

                val rawDmg = u.kind.baseDamage * dmgMult
                val (dmg, crit) = engine.rollDamage(rawDmg, extraCrit = 0.10f)

                when (u.kind) {
                    AllyKind.CLONE_WARRIOR -> {
                        // Fires twin Khukuri shadow bolts + close melee cleave!
                        for (k in -1..1 step 2) {
                            val a = aimAngle + k * 0.10f
                            engine.spawnProjectile(
                                kind = ProjectileKind.SHADOW_BLADE,
                                weaponId = null,
                                fromEnemy = false,
                                evolved = false,
                                x = u.x + cos(a) * 16f,
                                y = u.y + sin(a) * 16f,
                                vx = cos(a) * 520f,
                                vy = sin(a) * 520f,
                                radius = 9.5f,
                                damage = dmg * 0.72f,
                                isCrit = crit,
                                pierce = 2,
                                life = 0.95f,
                                splashRadius = 0f,
                                colorHex = u.kind.accentColorHex,
                                weaponLevel = 4
                            )
                        }
                    }
                    AllyKind.ARCHER_SQUAD -> {
                        // Fires triple rapid royal arrows!
                        for (k in -1..1) {
                            val a = aimAngle + k * 0.11f
                            engine.spawnProjectile(
                                kind = ProjectileKind.ARROW,
                                weaponId = null,
                                fromEnemy = false,
                                evolved = true,
                                x = u.x + cos(a) * 18f,
                                y = u.y + sin(a) * 18f,
                                vx = cos(a) * 640f,
                                vy = sin(a) * 640f,
                                radius = 9f,
                                damage = dmg * 0.85f,
                                isCrit = crit,
                                pierce = 3,
                                life = 1.15f,
                                splashRadius = 0f,
                                colorHex = u.kind.accentColorHex,
                                weaponLevel = 5
                            )
                        }
                    }
                    AllyKind.IRON_TITAN -> {
                        // Massive fortress-breaker hammer shockwave slam!
                        engine.damageInCircle(u.x + cos(aimAngle) * 28f, u.y + sin(aimAngle) * 28f, 92f, dmg, null)
                        engine.spawnShockwave(u.x + cos(aimAngle) * 28f, u.y + sin(aimAngle) * 28f, 92f, u.kind.accentColorHex)
                        engine.spawnParticles(targetX, targetY, 0xFFF5BC42L, 8)
                    }
                }
            }
        }
        activeUnitCount = count
    }

    private fun recountActive() {
        var c = 0
        for (u in units) if (u.active) c++
        activeUnitCount = c
    }

    companion object {
        const val MAX_ALLIES = 4
    }
}
