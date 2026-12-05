package com.example.game.engine

import com.example.game.data.CharacterId
import com.example.game.data.GameCatalog
import com.example.game.data.WeaponDefinition
import com.example.game.data.WeaponId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * Shared Stage 1 -> 10 progression math so Upgrade Cards display exact Before -> After
 * bullet count, damage, fire rate, and size values that match live combat 1-to-1!
 */
object WeaponStageStats {

    fun projectileCount(def: WeaponDefinition, stage: Int, evolved: Boolean): Int {
        val s = stage.coerceIn(1, UpgradeGenerator.MAX_WEAPON_LEVEL)
        val evoBonus = if (evolved) 3 else 0
        return when (def.id) {
            WeaponId.ARROW_STORM -> def.baseProjectiles + (s - 1) + evoBonus // 3 -> 4 -> 5 ... -> 12+ bolts!
            WeaponId.FIREBALL -> def.baseProjectiles + ((s - 1) * 2) / 3 + evoBonus // 2 -> 2 -> 3 -> 4 ... -> 8+ fireballs!
            WeaponId.SHADOW_BLADE -> def.baseProjectiles + (s - 1) + evoBonus // 3 -> 4 -> 5 ... -> 12+ homing blades!
            WeaponId.LIGHTNING -> def.baseProjectiles + (s - 1) + evoBonus // 3 -> 4 -> 5 ... -> 12+ chains!
            WeaponId.PLASMA_CANNON -> def.baseProjectiles + (s / 2) + evoBonus // 2 -> 3 -> 3 -> 4 ... -> 7+ beams!
            WeaponId.HOLY_CROSS -> def.baseProjectiles + (s / 2) + evoBonus // 2 -> 3 -> 3 -> 4 ... -> 7+ crosses!
            WeaponId.MAGIC_ORB -> def.baseProjectiles + ((s - 1) * 2) / 3 + evoBonus // 2 -> 2 -> 3 -> 4 ... -> 8+ orbs!
            WeaponId.METEOR_STRIKE -> def.baseProjectiles + (s / 2) + evoBonus
            WeaponId.POISON_CLOUD -> 1 + (s / 3) + if (evolved) 2 else 0
            WeaponId.AUTO_TURRET -> 1 + (s / 3) + if (evolved) 2 else 0
            WeaponId.VOID_ORB -> 1 + (s / 4) + if (evolved) 2 else 0
            WeaponId.ICE_NOVA -> 1 + if (s >= 6 || evolved) 1 else 0 // Twin nova wave at Stage 6+!
        }
    }

    fun damageAtStage(def: WeaponDefinition, stage: Int, evolved: Boolean): Float {
        val s = stage.coerceIn(1, UpgradeGenerator.MAX_WEAPON_LEVEL)
        val mult = 1f + (s - 1) * 0.22f + if (evolved) 0.90f else 0f
        return def.baseDamage * mult
    }

    fun cooldownAtStage(def: WeaponDefinition, stage: Int, evolved: Boolean): Float {
        val s = stage.coerceIn(1, UpgradeGenerator.MAX_WEAPON_LEVEL)
        val lvCdFactor = (1f - (s - 1) * 0.048f).coerceAtLeast(0.50f)
        val evoCdFactor = if (evolved) 0.72f else 1f
        return (def.baseCooldown * lvCdFactor * evoCdFactor).coerceAtLeast(0.16f)
    }

    fun sizeScaleAtStage(stage: Int, evolved: Boolean): Float {
        val s = stage.coerceIn(1, UpgradeGenerator.MAX_WEAPON_LEVEL)
        return 1f + (s - 1) * 0.075f + if (evolved) 0.35f else 0f
    }
}

/**
 * Handles auto-firing logic for all 12 Base Weapons (Stages 1 -> 10), all 12 Evolved Weapons,
 * continuous orbital weapons, and all 8 Hero Special Abilities.
 */
object WeaponFireController {

    fun fireWeapon(
        engine: SurvivalEngine,
        slot: ActiveWeaponState
    ) {
        val def = GameCatalog.weaponById(slot.weaponId)
        val dmgMult = engine.totalDamageMultiplier()
        val areaMult = engine.totalAreaMultiplier()
        val projSpeedMult = engine.totalProjectileSpeedMultiplier()
        val baseDmg = WeaponStageStats.damageAtStage(def, slot.level, slot.evolved) * dmgMult
        val sizeScale = WeaponStageStats.sizeScaleAtStage(slot.level, slot.evolved)
        val color = if (slot.evolved) def.evolvedColorHex else def.colorHex
        val count = WeaponStageStats.projectileCount(def, slot.level, slot.evolved)
        val aimAngle = engine.angleToNearestEnemy(640f) ?: engine.facingAngle

        // Muzzle flash right in front of our Nepali Strong Man!
        engine.triggerMuzzleFlash(color, aimAngle)

        when (slot.weaponId) {
            WeaponId.FIREBALL -> {
                val spread = (0.20f - slot.level * 0.008f).coerceAtLeast(0.11f)
                for (i in 0 until count) {
                    val angle = aimAngle + (i - (count - 1) * 0.5f) * spread
                    val (dmg, crit) = engine.rollDamage(baseDmg)
                    engine.spawnProjectile(
                        kind = ProjectileKind.FIREBALL,
                        weaponId = slot.weaponId,
                        fromEnemy = false,
                        evolved = slot.evolved,
                        x = engine.playerX + cos(angle) * 22f,
                        y = engine.playerY + sin(angle) * 22f,
                        vx = cos(angle) * def.baseSpeed * projSpeedMult,
                        vy = sin(angle) * def.baseSpeed * projSpeedMult,
                        radius = 12f * sizeScale,
                        damage = dmg,
                        isCrit = crit,
                        pierce = if (slot.evolved) 3 else (1 + slot.level / 5),
                        life = 1.9f,
                        splashRadius = def.baseArea * areaMult * sizeScale * (if (slot.evolved) 1.35f else 1f),
                        colorHex = color,
                        weaponLevel = slot.level
                    )
                }
            }

            WeaponId.LIGHTNING -> {
                val range = 400f * areaMult
                val chainRadius = def.baseArea * areaMult * sizeScale
                var prevX = engine.playerX
                var prevY = engine.playerY
                val hitSet = HashSet<Int>(count * 2)
                for (s in 0 until count) {
                    val targetIdx = engine.findNearestEnemyIndex(prevX, prevY, range, hitSet)
                    if (targetIdx == -1) break
                    hitSet.add(targetIdx)
                    val enemy = engine.enemies[targetIdx]
                    val (dmg, crit) = engine.rollDamage(baseDmg)
                    engine.damageEnemy(targetIdx, dmg, crit, slot.weaponId)
                    engine.spawnLightningArc(prevX, prevY, enemy.x, enemy.y, color, slot.evolved || slot.level >= 5)
                    engine.spawnParticles(enemy.x, enemy.y, color, if (slot.evolved) 7 else 4)
                    if (slot.evolved || slot.level >= 6) {
                        engine.spawnShockwave(enemy.x, enemy.y, 44f * areaMult, color)
                        engine.damageInCircle(enemy.x, enemy.y, 44f * areaMult, baseDmg * 0.45f, slot.weaponId)
                    }
                    prevX = enemy.x
                    prevY = enemy.y
                    if (s == 0 && slot.level >= 3) {
                        val forkIdx = engine.findNearestEnemyIndex(enemy.x, enemy.y, chainRadius, hitSet)
                        if (forkIdx != -1) {
                            hitSet.add(forkIdx)
                            val fork = engine.enemies[forkIdx]
                            val (fDmg, fCrit) = engine.rollDamage(baseDmg * 0.85f)
                            engine.damageEnemy(forkIdx, fDmg, fCrit, slot.weaponId)
                            engine.spawnLightningArc(enemy.x, enemy.y, fork.x, fork.y, color, slot.evolved)
                        }
                    }
                }
            }

            WeaponId.ICE_NOVA -> {
                val radius = (def.baseArea + slot.level * 14f) * areaMult * (if (slot.evolved) 1.35f else 1f)
                engine.spawnShockwave(engine.playerX, engine.playerY, radius, color)
                if (count >= 2) {
                    engine.spawnShockwave(engine.playerX, engine.playerY, radius * 0.65f, 0xFFFFFFFFL)
                }
                val chillDuration = if (slot.evolved) 3.4f else (1.8f + slot.level * 0.14f)
                engine.damageAndChillInCircle(engine.playerX, engine.playerY, radius, baseDmg, chillDuration, slot.weaponId)
            }

            WeaponId.MAGIC_ORB -> {
                // Orbitals are updated continuously inside updateMagicOrbitals()
            }

            WeaponId.ARROW_STORM -> {
                val spread = (0.17f - slot.level * 0.007f).coerceAtLeast(0.085f)
                for (i in 0 until count) {
                    val angle = aimAngle + (i - (count - 1) * 0.5f) * spread
                    val (dmg, crit) = engine.rollDamage(baseDmg, extraCrit = if (slot.evolved) 0.25f else 0.06f + slot.level * 0.015f)
                    engine.spawnProjectile(
                        kind = ProjectileKind.ARROW,
                        weaponId = slot.weaponId,
                        fromEnemy = false,
                        evolved = slot.evolved,
                        x = engine.playerX + cos(angle) * 20f,
                        y = engine.playerY + sin(angle) * 20f,
                        vx = cos(angle) * def.baseSpeed * projSpeedMult,
                        vy = sin(angle) * def.baseSpeed * projSpeedMult,
                        radius = 8.5f * sizeScale,
                        damage = dmg,
                        isCrit = crit,
                        pierce = if (slot.evolved) 5 else (1 + slot.level / 3),
                        life = 1.55f,
                        splashRadius = 0f,
                        colorHex = color,
                        weaponLevel = slot.level
                    )
                }
            }

            WeaponId.PLASMA_CANNON -> {
                val spread = 0.14f
                for (i in 0 until count) {
                    val angle = aimAngle + (i - (count - 1) * 0.5f) * spread
                    val (dmg, crit) = engine.rollDamage(baseDmg)
                    engine.spawnProjectile(
                        kind = ProjectileKind.PLASMA_BEAM,
                        weaponId = slot.weaponId,
                        fromEnemy = false,
                        evolved = slot.evolved,
                        x = engine.playerX + cos(angle) * 22f,
                        y = engine.playerY + sin(angle) * 22f,
                        vx = cos(angle) * def.baseSpeed * projSpeedMult,
                        vy = sin(angle) * def.baseSpeed * projSpeedMult,
                        radius = 11f * sizeScale,
                        damage = dmg,
                        isCrit = crit,
                        pierce = if (slot.evolved) 14 else (4 + slot.level),
                        life = 1.6f,
                        splashRadius = if (slot.evolved) 45f * areaMult else 0f,
                        colorHex = color,
                        weaponLevel = slot.level
                    )
                }
            }

            WeaponId.SHADOW_BLADE -> {
                val baseAngle = aimAngle
                for (i in 0 until count) {
                    val angle = baseAngle + (2f * PI.toFloat() * i / count)
                    val (dmg, crit) = engine.rollDamage(baseDmg)
                    engine.spawnProjectile(
                        kind = ProjectileKind.SHADOW_BLADE,
                        weaponId = slot.weaponId,
                        fromEnemy = false,
                        evolved = slot.evolved,
                        x = engine.playerX + cos(angle) * 18f,
                        y = engine.playerY + sin(angle) * 18f,
                        vx = cos(angle) * def.baseSpeed * projSpeedMult,
                        vy = sin(angle) * def.baseSpeed * projSpeedMult,
                        radius = 9.5f * sizeScale,
                        damage = dmg,
                        isCrit = crit,
                        pierce = if (slot.evolved) 5 else (2 + slot.level / 4),
                        life = 2.3f,
                        splashRadius = 0f,
                        colorHex = color,
                        homingStrength = if (slot.evolved) 9.0f else (5.5f + slot.level * 0.3f),
                        weaponLevel = slot.level
                    )
                }
            }

            WeaponId.POISON_CLOUD -> {
                for (i in 0 until count) {
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    val dist = 55f + Random.nextFloat() * 140f
                    engine.spawnZone(
                        kind = ZoneKind.PLAYER_POISON,
                        weaponId = slot.weaponId,
                        evolved = slot.evolved,
                        x = engine.playerX + cos(a) * dist,
                        y = engine.playerY + sin(a) * dist,
                        radius = (def.baseArea + slot.level * 8f) * areaMult * (if (slot.evolved) 1.45f else 1f),
                        damage = baseDmg,
                        duration = if (slot.evolved) 5.5f else 4.0f,
                        colorHex = color
                    )
                }
            }

            WeaponId.AUTO_TURRET -> {
                val maxTurrets = count + (if (engine.characterDef.id == CharacterId.ENGINEER) 1 else 0)
                val offsetAngle = Random.nextFloat() * 2f * PI.toFloat()
                engine.spawnTurret(
                    x = engine.playerX + cos(offsetAngle) * 62f,
                    y = engine.playerY + sin(offsetAngle) * 62f,
                    evolved = slot.evolved,
                    damage = baseDmg,
                    range = def.baseArea * areaMult,
                    duration = if (slot.evolved) 19f else 14f,
                    maxAllowed = maxTurrets
                )
            }

            WeaponId.HOLY_CROSS -> {
                for (i in 0 until count) {
                    val angle = aimAngle + (i - (count - 1) * 0.5f) * 0.40f
                    val (dmg, crit) = engine.rollDamage(baseDmg)
                    engine.spawnProjectile(
                        kind = ProjectileKind.HOLY_CROSS,
                        weaponId = slot.weaponId,
                        fromEnemy = false,
                        evolved = slot.evolved,
                        x = engine.playerX,
                        y = engine.playerY,
                        vx = cos(angle) * def.baseSpeed * projSpeedMult,
                        vy = sin(angle) * def.baseSpeed * projSpeedMult,
                        radius = 14f * sizeScale,
                        damage = dmg,
                        isCrit = crit,
                        pierce = 99,
                        life = 2.6f,
                        splashRadius = if (slot.evolved) 38f else 0f,
                        colorHex = color,
                        boomerang = true,
                        weaponLevel = slot.level
                    )
                }
            }

            WeaponId.VOID_ORB -> {
                for (i in 0 until count) {
                    val angle = aimAngle + (2f * PI.toFloat() * i / count)
                    val (dmg, crit) = engine.rollDamage(baseDmg)
                    engine.spawnProjectile(
                        kind = ProjectileKind.VOID_ORB,
                        weaponId = slot.weaponId,
                        fromEnemy = false,
                        evolved = slot.evolved,
                        x = engine.playerX,
                        y = engine.playerY,
                        vx = cos(angle) * def.baseSpeed * projSpeedMult,
                        vy = sin(angle) * def.baseSpeed * projSpeedMult,
                        radius = 17f * sizeScale,
                        damage = dmg,
                        isCrit = crit,
                        pierce = 99,
                        life = if (slot.evolved) 3.8f else 2.8f,
                        splashRadius = def.baseArea * areaMult * sizeScale,
                        colorHex = color,
                        pullStrength = if (slot.evolved) 240f else (130f + slot.level * 12f),
                        weaponLevel = slot.level
                    )
                }
            }

            WeaponId.METEOR_STRIKE -> {
                val radius = (def.baseArea + slot.level * 7f) * areaMult * (if (slot.evolved) 1.35f else 1f)
                for (i in 0 until count) {
                    val nearIdx = engine.findRandomActiveEnemyNearPlayer(400f)
                    val tx = if (nearIdx != -1) engine.enemies[nearIdx].x else engine.playerX + (Random.nextFloat() - 0.5f) * 320f
                    val ty = if (nearIdx != -1) engine.enemies[nearIdx].y else engine.playerY + (Random.nextFloat() - 0.5f) * 320f
                    engine.spawnZone(
                        kind = ZoneKind.PLAYER_METEOR_TARGET,
                        weaponId = slot.weaponId,
                        evolved = slot.evolved,
                        x = tx,
                        y = ty,
                        radius = radius,
                        damage = baseDmg,
                        duration = 0.52f,
                        colorHex = color
                    )
                }
            }
        }
    }

    fun updateMagicOrbitals(engine: SurvivalEngine, dt: Float) {
        val slot = engine.activeWeapons.firstOrNull { it.weaponId == WeaponId.MAGIC_ORB } ?: return
        val def = GameCatalog.weaponById(WeaponId.MAGIC_ORB)
        val areaMult = engine.totalAreaMultiplier()
        val speedMult = engine.totalProjectileSpeedMultiplier()
        val orbitRadius = (def.baseArea + slot.level * 9f) * areaMult * (if (slot.evolved) 1.25f else 1f)
        val orbCount = WeaponStageStats.projectileCount(def, slot.level, slot.evolved)
        val angularSpeed = def.baseSpeed * speedMult * (if (slot.evolved) 1.55f else 1f)
        engine.orbitalAngle = (engine.orbitalAngle + angularSpeed * dt) % (2f * PI.toFloat())
        engine.orbitalHitCooldown -= dt
        if (engine.orbitalHitCooldown > 0f) return
        engine.orbitalHitCooldown = if (slot.evolved) 0.14f else 0.20f

        val baseDmg = WeaponStageStats.damageAtStage(def, slot.level, slot.evolved) * engine.totalDamageMultiplier()
        val orbHitRadius = 15f * WeaponStageStats.sizeScaleAtStage(slot.level, slot.evolved)

        for (i in 0 until orbCount) {
            val a = engine.orbitalAngle + (2f * PI.toFloat() * i / orbCount)
            val ox = engine.playerX + cos(a) * orbitRadius
            val oy = engine.playerY + sin(a) * orbitRadius
            engine.damageInCircle(ox, oy, orbHitRadius + 14f, baseDmg, WeaponId.MAGIC_ORB)
        }
    }

    fun activateHeroSpecial(engine: SurvivalEngine) {
        val hero = engine.characterDef
        val dmgMult = engine.totalDamageMultiplier()
        val areaMult = engine.totalAreaMultiplier()
        when (hero.id) {
            CharacterId.RANGER -> {
                engine.playerX += cos(engine.facingAngle) * 145f
                engine.playerY += sin(engine.facingAngle) * 145f
                engine.invulnTimer = 0.75f
                engine.spawnShockwave(engine.playerX, engine.playerY, 95f, hero.primaryColorHex)
                for (i in 0 until 16) {
                    val a = i * (2f * PI.toFloat() / 16f)
                    val (d, c) = engine.rollDamage(40f * dmgMult, extraCrit = 0.30f)
                    engine.spawnProjectile(
                        ProjectileKind.ARROW, WeaponId.ARROW_STORM, false, true,
                        engine.playerX, engine.playerY, cos(a) * 680f, sin(a) * 680f,
                        11f, d, c, 3, 1.4f, 0f, hero.accentColorHex, weaponLevel = 10
                    )
                }
            }
            CharacterId.PYROMANCER -> {
                val r = 220f * areaMult
                engine.spawnShockwave(engine.playerX, engine.playerY, r, 0xFFFF6B35L)
                engine.damageInCircle(engine.playerX, engine.playerY, r, 90f * dmgMult, WeaponId.FIREBALL)
                engine.spawnZone(ZoneKind.PLAYER_LAVA, WeaponId.FIREBALL, true, engine.playerX, engine.playerY, 135f * areaMult, 30f * dmgMult, 4.5f, 0xFFFF6B35L)
            }
            CharacterId.SHADOW_KNIGHT -> {
                engine.healPlayer(26f)
                engine.invulnTimer = 1.4f
                engine.spawnShockwave(engine.playerX, engine.playerY, 125f, hero.primaryColorHex)
                for (i in 0 until 10) {
                    val a = i * (2f * PI.toFloat() / 10f)
                    val (d, c) = engine.rollDamage(45f * dmgMult)
                    engine.spawnProjectile(
                        ProjectileKind.SHADOW_BLADE, WeaponId.SHADOW_BLADE, false, true,
                        engine.playerX, engine.playerY, cos(a) * 560f, sin(a) * 560f,
                        12f, d, c, 4, 2.2f, 0f, hero.accentColorHex, homingStrength = 7.5f, weaponLevel = 10
                    )
                }
            }
            CharacterId.CYBER_HUNTER -> {
                engine.spawnShockwave(engine.playerX, engine.playerY, 120f, hero.primaryColorHex)
                for (i in 0 until 8) {
                    val a = engine.facingAngle + i * (2f * PI.toFloat() / 8f)
                    val (d, _) = engine.rollDamage(64f * dmgMult, extraCrit = 1.0f)
                    engine.spawnProjectile(
                        ProjectileKind.PLASMA_BEAM, WeaponId.PLASMA_CANNON, false, true,
                        engine.playerX, engine.playerY, cos(a) * 840f, sin(a) * 840f,
                        15f, d, true, 12, 1.5f, 35f, hero.primaryColorHex, weaponLevel = 10
                    )
                }
            }
            CharacterId.FROST_MAGE -> {
                val r = 250f * areaMult
                engine.spawnShockwave(engine.playerX, engine.playerY, r, 0xFFBAE6FDL)
                engine.damageAndChillInCircle(engine.playerX, engine.playerY, r, 76f * dmgMult, 4.5f, WeaponId.ICE_NOVA)
            }
            CharacterId.ENGINEER -> {
                engine.spawnTurret(engine.playerX - 58f, engine.playerY, true, 34f * dmgMult, 300f, 16f, 6)
                engine.spawnTurret(engine.playerX + 58f, engine.playerY, true, 34f * dmgMult, 300f, 16f, 6)
                engine.spawnShockwave(engine.playerX, engine.playerY, 155f, hero.primaryColorHex)
                engine.damageInCircle(engine.playerX, engine.playerY, 155f, 54f * dmgMult, WeaponId.AUTO_TURRET)
            }
            CharacterId.VOID_WALKER -> {
                val oldX = engine.playerX
                val oldY = engine.playerY
                engine.playerX += cos(engine.facingAngle) * 165f
                engine.playerY += sin(engine.facingAngle) * 165f
                engine.invulnTimer = 0.8f
                engine.magnetAllPickups()
                engine.spawnZone(ZoneKind.PLAYER_BLACK_HOLE, WeaponId.VOID_ORB, true, oldX, oldY, 145f * areaMult, 38f * dmgMult, 4.0f, 0xFFA855F7L)
                engine.spawnShockwave(engine.playerX, engine.playerY, 115f, 0xFF38E8FFL)
            }
            CharacterId.ETERNAL_ONE -> {
                engine.healPlayer(30f)
                engine.spawnShockwave(engine.playerX, engine.playerY, 210f * areaMult, 0xFFF5BC42L)
                engine.damageInCircle(engine.playerX, engine.playerY, 210f * areaMult, 92f * dmgMult, WeaponId.HOLY_CROSS)
                for (i in 0 until 6) {
                    val a = i * (2f * PI.toFloat() / 6f)
                    engine.spawnZone(
                        ZoneKind.PLAYER_METEOR_TARGET, WeaponId.METEOR_STRIKE, true,
                        engine.playerX + cos(a) * 165f, engine.playerY + sin(a) * 165f,
                        110f * areaMult, 96f * dmgMult, 0.45f, 0xFFF5BC42L
                    )
                }
            }
        }
        engine.triggerScreenShake(8f)
    }
}
