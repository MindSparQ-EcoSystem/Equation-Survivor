package com.example.game.engine

import com.example.game.audio.SoundEffect
import com.example.game.audio.SoundEngine
import com.example.game.data.BestiaryCatalog
import com.example.game.data.ChallengeModifier
import com.example.game.data.CharacterDefinition
import com.example.game.data.EnemyClass
import com.example.game.data.EnemyDefinition
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.data.GameSettings
import com.example.game.data.GraphicsQuality
import com.example.game.data.HazardType
import com.example.game.data.PassiveId
import com.example.game.data.PermanentUpgradeId
import com.example.game.data.PlayerProfile
import com.example.game.data.RunPace
import com.example.game.data.SavedActiveRun
import com.example.game.data.SavedWeaponSlot
import com.example.game.data.WeaponId
import com.example.game.data.WorldDefinition
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pooled 60 FPS 2D Bullet Heaven combat engine.
 * Features fixed-capacity object pools, zero-GC SpatialGrid queries, multi-phase Boss AI,
 * world environmental hazards, adaptive performance scaling, and full Save & Resume snapshots.
 */
class SurvivalEngine(
    val mode: GameMode,
    val worldDef: WorldDefinition,
    val characterDef: CharacterDefinition,
    val pace: RunPace,
    val challengeModifier: ChallengeModifier?,
    private val profile: PlayerProfile,
    private val soundEngine: SoundEngine
) {
    // Fixed-capacity Object Pools (zero per-frame allocations in hot loops)
    val enemies = Array(MAX_ENEMIES) { PooledEnemy() }
    val projectiles = Array(MAX_PROJECTILES) { PooledProjectile() }
    val pickups = Array(MAX_PICKUPS) { PooledPickup() }
    val zones = Array(MAX_ZONES) { PooledZone() }
    val turrets = Array(MAX_TURRETS) { PooledTurret() }
    val lightningArcs = Array(MAX_LIGHTNING) { PooledLightningArc() }
    val shockwaves = Array(MAX_SHOCKWAVES) { PooledShockwave() }
    val particles = Array(MAX_PARTICLES) { PooledParticle() }
    val damageNumbers = Array(MAX_DAMAGE_NUMS) { PooledDamageNumber() }

    val spatialGrid = SpatialGrid(cellSize = 96f, bucketCount = 1024, maxEntities = MAX_ENEMIES)

    // Player State
    var playerX = 0f
    var playerY = 0f
    var facingAngle = 0f
    var inputX = 0f
    var inputY = 0f
    var playerHp = 100f
    var playerMaxHp = 100f
    var playerXp = 0f
    var xpToNext = 24f
    var playerLevel = 1
    var invulnTimer = 0f
    var hurtFlashTimer = 0f
    var specialCooldownLeft = 0f
    var revivalsLeft = 0
    var rerollsLeft = 2
    var orbitalAngle = 0f
    var orbitalHitCooldown = 0f

    // Character Animation, Face Direction, Slide & Fast Strike State
    var facingRight = true
    var isMoving = false
    var moveSpeedRatio = 0f
    var runAnimCycle = 0f
    var idleBreathTime = 0f
    var lookDirX = 1f
    var lookDirY = 0f
    var slideTimer = 0f
    var slideCooldownLeft = 0f
    var slideDirX = 1f
    var slideDirY = 0f
    var fastStrikeTimer = 0f
    var fastStrikeCooldownLeft = 0f
    var fastStrikeComboStep = 0
    var fastStrikeComboResetTimer = 0f
    var fastStrikeAngle = 0f
    private var footstepDustTimer = 0f
    private var slideHitTickTimer = 0f

    // Run Progression & Telemetry
    var elapsedSec = 0f
    var targetDurationSec = (worldDef.baseDurationMinutes * 60f * pace.durationScale).coerceAtLeast(120f)
    var kills = 0
    var coinsCollected = 0
    var totalRawCoinsCollected = 0
    var coinsSpentInRun = 0
    var battleArmorBonus = 0f
    var coinShopHpBuys = 0
    var coinShopArmorBuys = 0
    var coinShopWeaponBuys = 0
    var bossesDefeated = 0
    var bossRushIndex = 0
    var miniBossSpawned = false
    var finalBossSpawned = false
    var isPaused = false
    var isFinished = false
    var isVictory = false
    var awaitingLevelUp = false
    var pendingChestReward: ChestReward? = null
    var pendingUpgradeChoices: List<UpgradeChoice> = emptyList()

    val activeWeapons = mutableListOf<ActiveWeaponState>()
    val activePassives = mutableMapOf<PassiveId, Int>()
    val sessionEnemyKills = mutableMapOf<String, Int>()
    val newlyDiscoveredEvolutions = mutableListOf<String>()

    // Timers & Directors
    private var spawnTimer = 0.5f
    private var hazardTimer = 8f
    private var eliteTimer = 28f
    private var endlessBossTimer = 95f
    private var frameCounter = 0
    var screenShakeAmount = 0f
    var bannerMessage: String? = null
    private var bannerTimer = 0f

    // Dynamic Action Camera Zoom (1.66x close action -> 1.06x wide Boss Arena Cam)
    var cameraZoom = 1.66f
    val tacticalDirector = TacticalCoachDirector(skipOnboarding = profile.completedOnboarding)
    val terrain = StageTerrain()
    var equippedArmorDef = GameCatalog.armorByName(profile.equippedArmor)
    val destinationDirector = DestinationStageDirector(mode)
    val clanArmy = ClanArmySystem()
    var isMajorOfferModal = false
    private val collisionBuf = FloatArray(2)
    var currentSurfaceType = StageTerrain.SURFACE_NORMAL

    // 2-Player Co-op Expedition Live Telemetry & Shared Big Killer Boss State
    var coopActive: Boolean = false
    var coopRoomCode: String = ""
    var coopIsHost: Boolean = true
    var coopMyName: String = "तिमी"
    var coopPartnerName: String = "साथी"
    var coopPartnerX: Float = 64f
    var coopPartnerY: Float = 0f
    var coopPartnerHp: Float = 140f
    var coopPartnerMaxHp: Float = 140f
    var coopPartnerKills: Int = 0
    var coopPartnerCoins: Int = 0
    var coopPartnerFacingRight: Boolean = true
    var coopPartnerArmorId: String = "CLOTH_DAURA"
    var coopBossDamageDirty: Boolean = false

    // Non-blocking Banked Offers & Live Clickable Offer Dock
    var bankedOffersCount = 0
    var liveOfferChoices: List<UpgradeChoice> = emptyList()

    // Turbo Speed Boost State (pairs with Slide for high-speed agile combat!)
    var turboSpeedTimer = 0f
    val turboSpeedMax = 4.0f
    var turboCooldownLeft = 0f
    val turboCooldownMax = 6.2f

    // AAA Power-Up Transformation Aura & Muzzle Flash VFX State
    var powerUpAnimTimer = 0f
    var powerUpAnimMax = 1.65f
    var powerUpColorHex = 0xFFF5BC42L
    var powerUpBannerTitle: String? = null
    var powerUpBannerDetail: String? = null
    var muzzleFlashTimer = 0f
    var muzzleFlashColorHex = 0xFF38E8FFL
    var muzzleFlashAngle = 0f

    // Adaptive Performance & DPS Telemetry
    var smoothedFps = 60f
    private var adaptiveParticleFactor = 1f
    private var activeEnemiesCount = 0
    private var activeProjectilesCount = 0
    private var damageWindowAccum = 0f
    private var dpsWindowTimer = 0f
    var recentDps = 0

    var settings: GameSettings = profile.settings
    private val unlockedWeaponSet: Set<WeaponId> =
        profile.unlockedWeapons.mapNotNull { runCatching { WeaponId.valueOf(it) }.getOrNull() }.toSet()

    init {
        val permVit = permRank(PermanentUpgradeId.VITALITY) * 25f
        val armorHp = equippedArmorDef.bonusMaxHp
        val glassMult = if (mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.GLASS_CANNON) 0.5f else 1f
        playerMaxHp = (characterDef.baseHp + permVit + armorHp) * glassMult
        playerHp = playerMaxHp
        revivalsLeft = permRank(PermanentUpgradeId.REVIVAL)
        activeWeapons += ActiveWeaponState(weaponId = characterDef.startingWeapon, level = 1)
        if (mode == GameMode.BOSS_RUSH) {
            targetDurationSec = 600f
            activeWeapons.first().level = 3
            showBanner("BOSS RUSH — PREPARE FOR WAVE 1")
        } else if (mode == GameMode.TRAINING) {
            targetDurationSec = 3600f
            showBanner("TRAINING SANDBOX — TEST WEAPONS & EVOLUTIONS")
        } else {
            showBanner("ROUND 1 · ${StageBiome.CITY_ALLEYS.titleNepali}")
        }
        destinationDirector.startFirstStage(this)
    }

    fun configureCoopSession(
        roomCode: String,
        isHost: Boolean,
        stageSeed: Int,
        myName: String,
        partnerName: String
    ) {
        coopActive = true
        coopRoomCode = roomCode
        coopIsHost = isHost
        coopMyName = myName
        coopPartnerName = partnerName
        playerX = if (isHost) -28f else 28f
        playerY = 0f
        coopPartnerX = if (isHost) 28f else -28f
        coopPartnerY = 0f
        for (e in enemies) e.active = false
        for (p in pickups) p.active = false
        for (z in zones) z.active = false
        destinationDirector.startFirstStage(this, seed = stageSeed)
        showBanner("CO-OP ROOM $roomCode · सँगै Big Killer हराऊ!")
    }

    fun activeStageBigKiller(): PooledEnemy? =
        enemies.firstOrNull { it.active && it.isStageBigKiller }

    fun applyRemoteCoopState(
        partnerName: String,
        partnerX: Float,
        partnerY: Float,
        partnerHp: Float,
        partnerMaxHp: Float,
        partnerKills: Int,
        partnerCoins: Int,
        partnerFacingRight: Boolean,
        partnerArmorId: String,
        remoteBossHp: Float,
        remoteBossDefeated: Boolean,
        remoteStageNumber: Int,
        remoteStageSeed: Int
    ) {
        if (!coopActive) return
        if (partnerName.isNotBlank()) coopPartnerName = partnerName
        coopPartnerX += (partnerX - coopPartnerX) * 0.45f
        coopPartnerY += (partnerY - coopPartnerY) * 0.45f
        coopPartnerHp = partnerHp
        coopPartnerMaxHp = partnerMaxHp.coerceAtLeast(1f)
        coopPartnerKills = partnerKills
        coopPartnerCoins = partnerCoins
        coopPartnerFacingRight = partnerFacingRight
        coopPartnerArmorId = partnerArmorId

        // Sync Guest to Host's next Stage/Biome automatically!
        if (!coopIsHost && remoteStageNumber > destinationDirector.stageNumber) {
            destinationDirector.syncToStageFromHost(this, remoteStageNumber, remoteStageSeed)
        }

        // Shared Stage Big Killer Boss HP synchronization (both players melt the SAME boss!)
        val boss = activeStageBigKiller()
        if (boss != null) {
            if (remoteBossDefeated || remoteBossHp <= 0.5f) {
                boss.hp = 0f
                onEnemyKilled(boss)
            } else if (remoteBossHp < boss.hp - 1f) {
                val delta = (boss.hp - remoteBossHp).toInt().coerceAtLeast(1)
                boss.hp = remoteBossHp
                boss.hitFlashTimer = 0.09f
                if (settings.showDamageNumbers) {
                    spawnDamageNumber(boss.x + 14f, boss.y - boss.radius - 8f, delta, false, false)
                }
            }
        } else if (remoteBossDefeated && !destinationDirector.stageBigKillerDefeated && remoteStageNumber == destinationDirector.stageNumber) {
            destinationDirector.onStageBigKillerKilled(this)
        }
    }

    fun permRank(id: PermanentUpgradeId): Int = profile.permanentUpgrades[id.name] ?: 0
    fun passiveLv(id: PassiveId): Int = activePassives[id] ?: 0

    fun spendableCoins(): Int = (profile.totalCoins + coinsCollected - coinsSpentInRun).coerceAtLeast(0)
    fun spendCoinsInternal(amount: Int) {
        coinsSpentInRun += amount.coerceAtLeast(0)
    }
    fun currentActiveArmor() = equippedArmorDef
    fun coinShopHpCost(): Int = 45 + coinShopHpBuys * 20
    fun coinShopArmorCost(): Int = 55 + coinShopArmorBuys * 25
    fun coinShopWeaponCost(): Int = 70 + coinShopWeaponBuys * 35

    fun awardCoins(amount: Int) {
        val clean = amount.coerceAtLeast(1)
        coinsCollected += clean
        totalRawCoinsCollected += clean
    }

    fun selectInRunArmor(armorId: com.example.game.data.ArmorId): Boolean {
        val target = GameCatalog.armors.firstOrNull { it.id == armorId } ?: return false
        val ownedInProfile = profile.ownedArmors.contains(armorId.name) || armorId == com.example.game.data.ArmorId.CLOTH_DAURA
        val unlockedByBattleBuys = coinShopArmorBuys >= armorId.ordinal
        if (!ownedInProfile && !unlockedByBattleBuys) return false
        equippedArmorDef = target
        triggerPowerUpAnimation("${target.name.uppercase()} ACTIVE!", "नयाँ आर्मर डिजाइन शूट तयार छ!", target.colorHex)
        soundEngine.play(SoundEffect.POWER_UP_SURGE)
        return true
    }

    fun cycleInRunArmor(): Boolean {
        val available = GameCatalog.armors.filter { a ->
            a.id == com.example.game.data.ArmorId.CLOTH_DAURA ||
                profile.ownedArmors.contains(a.id.name) ||
                coinShopArmorBuys >= a.id.ordinal
        }
        if (available.size <= 1) return false
        val idx = available.indexOfFirst { it.id == equippedArmorDef.id }
        val next = available[(idx + 1) % available.size]
        equippedArmorDef = next
        triggerPowerUpAnimation("${next.name.uppercase()} EQUIPPED!", "Armor Design-Shot बदलियो!", next.colorHex)
        soundEngine.play(SoundEffect.LEVEL_UP)
        return true
    }

    fun buyInRunHpUpgrade(): Boolean {
        val cost = coinShopHpCost()
        if (spendableCoins() < cost) return false
        coinsSpentInRun += cost
        coinShopHpBuys++
        playerMaxHp += 35f
        playerHp = min(playerMaxHp, playerHp + 55f)
        triggerPowerUpAnimation("+35 MAX HP & HEAL!", "HP ${playerHp.toInt()}/${playerMaxHp.toInt()}", 0xFF2ED573L)
        soundEngine.play(SoundEffect.POWER_UP_SURGE)
        return true
    }

    fun buyInRunArmorUpgrade(): Boolean {
        val cost = coinShopArmorCost()
        if (spendableCoins() < cost) return false
        coinsSpentInRun += cost
        coinShopArmorBuys++
        battleArmorBonus += 3f
        playerMaxHp += 15f
        playerHp = min(playerMaxHp, playerHp + 20f)
        // Automatically step up the hero's live visual & shooting Armor tier!
        val upgradedTier = GameCatalog.armors.getOrNull(coinShopArmorBuys.coerceAtMost(GameCatalog.armors.lastIndex))
        if (upgradedTier != null && upgradedTier.id.ordinal > equippedArmorDef.id.ordinal) {
            equippedArmorDef = upgradedTier
            triggerPowerUpAnimation("${upgradedTier.name.uppercase()} UNLOCKED!", "नयाँ आर्मर बुलेट डिजाइन तयार! Armor: ${totalArmor().toInt()}", upgradedTier.colorHex)
        } else {
            triggerPowerUpAnimation("+3 ARMOR SUIT!", "Total Armor: ${totalArmor().toInt()} · +15 HP", 0xFF38E8FFL)
        }
        soundEngine.play(SoundEffect.POWER_UP_SURGE)
        return true
    }

    fun buyInRunWeaponUpgrade(): Boolean {
        val cost = coinShopWeaponCost()
        if (spendableCoins() < cost) return false
        val targetSlot = activeWeapons.firstOrNull { it.level < UpgradeGenerator.MAX_WEAPON_LEVEL } ?: return false
        coinsSpentInRun += cost
        coinShopWeaponBuys++
        targetSlot.level++
        val def = GameCatalog.weaponById(targetSlot.weaponId)
        triggerPowerUpAnimation("${def.name.uppercase()} STG ${targetSlot.level}!", "Coin Power Boost Applied", def.colorHex)
        soundEngine.play(SoundEffect.LEVEL_UP)
        if (targetSlot.weaponId != WeaponId.MAGIC_ORB) {
            targetSlot.cooldownTimer = 0.2f
            WeaponFireController.fireWeapon(this, targetSlot)
        }
        return true
    }

    fun recruitClanUnit(kind: AllyKind? = null): Boolean {
        if (isFinished) return false
        val targetKind = kind ?: clanArmy.nextRecommendedKind(spendableCoins())
        return clanArmy.summonUnit(this, targetKind, soundEngine)
    }

    fun rallyClanArmy() {
        if (isFinished) return
        clanArmy.rallySquad(this, soundEngine)
    }

    fun triggerArmorDesignShot(): Boolean {
        if (isPaused || isFinished || awaitingLevelUp || pendingChestReward != null) return false
        return clanArmy.fireArmorDesignShot(this, soundEngine)
    }

    fun triggerMissileLaunch(): Boolean {
        if (isPaused || isFinished || awaitingLevelUp || pendingChestReward != null) return false
        return clanArmy.fireMissileLaunch(this, soundEngine)
    }

    fun proceedToNextRound() {
        destinationDirector.proceedToNextRound(this, soundEngine)
    }

    private fun triggerPowerUpAnimation(title: String, detail: String, colorHex: Long) {
        powerUpAnimTimer = powerUpAnimMax
        powerUpColorHex = colorHex
        powerUpBannerTitle = title
        powerUpBannerDetail = detail
        spawnShockwave(playerX, playerY, 175f, colorHex)
        spawnParticles(playerX, playerY, colorHex, 18)
    }

    fun totalDamageMultiplier(): Float {
        val perm = permRank(PermanentUpgradeId.MIGHT) * 0.10f
        val pass = passiveLv(PassiveId.POWER) * 0.14f
        val armorDmg = equippedArmorDef.bonusDamagePct
        val glass = if (mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.GLASS_CANNON) 0.8f else 0f
        return 1f + characterDef.damageBonus + perm + pass + armorDmg + glass
    }

    fun totalAreaMultiplier(): Float =
        1f + permRank(PermanentUpgradeId.AREA) * 0.08f + passiveLv(PassiveId.AREA) * 0.15f

    fun activeEnemiesCountPublic(): Int = activeEnemiesCount

    /**
     * Dynamic player power rating: as you buy armor, passives, weapon stages & advance stages,
     * incoming enemies scale up to match you as stronger, tougher duels!
     */
    fun playerPowerRating(): Float {
        val weaponStages = activeWeapons.sumOf { it.level + if (it.evolved) 4 else 0 }
        val passiveStages = activePassives.values.sum()
        val armorFactor = totalArmor() * 0.06f
        val stageFactor = (destinationDirector.stageNumber - 1) * 0.42f
        return (1f + (weaponStages - 1) * 0.14f + passiveStages * 0.11f + armorFactor + stageFactor)
            .coerceAtLeast(1f)
    }

    fun threatPowerTier(): Int = (playerPowerRating() * 1.4f).toInt().coerceAtLeast(1)

    fun totalCooldownMultiplier(): Float {
        val red = characterDef.cooldownReduction + permRank(PermanentUpgradeId.HASTE) * 0.05f + passiveLv(PassiveId.HASTE) * 0.09f
        val turboMult = if (turboSpeedTimer > 0f) 0.78f else 1f
        return ((1f - red) * turboMult).coerceIn(0.28f, 1.0f)
    }

    fun totalProjectileSpeedMultiplier(): Float =
        1f + passiveLv(PassiveId.SWIFT) * 0.15f

    fun totalMoveSpeed(): Float {
        val perm = permRank(PermanentUpgradeId.SWIFTNESS) * 0.06f
        val pass = passiveLv(PassiveId.MOVEMENT) * 0.10f
        val armorSpd = equippedArmorDef.bonusSpeedPct
        val turboMult = if (turboSpeedTimer > 0f) 1.65f else 1f
        val surfaceMult = when (currentSurfaceType) {
            StageTerrain.SURFACE_WATER -> if (turboSpeedTimer > 0f) 0.94f else 0.74f
            StageTerrain.SURFACE_WIND -> 1.35f
            else -> 1f
        }
        return characterDef.baseSpeed * (1f + perm + pass + armorSpd) * turboMult * surfaceMult
    }

    fun totalArmor(): Float =
        characterDef.armor +
            equippedArmorDef.bonusArmor +
            battleArmorBonus +
            permRank(PermanentUpgradeId.ARMOR) * 2.0f +
            passiveLv(PassiveId.ARMOR) * 2f

    fun totalCritChance(): Float =
        (characterDef.critChance + permRank(PermanentUpgradeId.CRITICAL) * 0.05f + passiveLv(PassiveId.CRITICAL) * 0.08f)
            .coerceIn(0f, 0.90f)

    fun totalMagnetRadius(): Float =
        (125f + if (characterDef.id == com.example.game.data.CharacterId.VOID_WALKER) 40f else 0f) *
            (1f + permRank(PermanentUpgradeId.MAGNET) * 0.20f + passiveLv(PassiveId.MAGNET) * 0.28f)

    fun totalLuck(): Float =
        characterDef.luck + permRank(PermanentUpgradeId.LUCK) * 0.10f + passiveLv(PassiveId.LUCK) * 0.15f

    fun totalCoinMultiplier(): Float =
        (1f + permRank(PermanentUpgradeId.GREED) * 0.15f + passiveLv(PassiveId.GREED) * 0.20f) * mode.coinMultiplier

    fun totalXpMultiplier(): Float {
        val cursed = if (mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.CURSED_HORDES) 2.0f else 1f
        return (1f + permRank(PermanentUpgradeId.GROWTH) * 0.10f) * cursed
    }

    fun rollDamage(baseDamage: Float, extraCrit: Float = 0f): Pair<Float, Boolean> {
        val isCrit = Random.nextFloat() < (totalCritChance() + extraCrit)
        val dmg = if (isCrit) baseDamage * 1.85f else baseDamage
        return dmg to isCrit
    }

    fun step(rawDt: Float) {
        if (isPaused || isFinished || awaitingLevelUp || pendingChestReward != null || destinationDirector.pendingRoundClear != null) return

        val dt = rawDt.coerceIn(0.001f, 0.05f)
        frameCounter++

        // Adaptive FPS tracking
        if (rawDt > 0.001f) {
            val instFps = (1f / rawDt).coerceIn(10f, 120f)
            smoothedFps = smoothedFps * 0.92f + instFps * 0.08f
            adaptiveParticleFactor = if (settings.adaptivePerformance && smoothedFps < 45f) 0.35f else 1f
        }

        elapsedSec += dt
        if (invulnTimer > 0f) invulnTimer -= dt
        if (hurtFlashTimer > 0f) hurtFlashTimer -= dt
        if (specialCooldownLeft > 0f) specialCooldownLeft = (specialCooldownLeft - dt).coerceAtLeast(0f)
        if (slideCooldownLeft > 0f) slideCooldownLeft = (slideCooldownLeft - dt).coerceAtLeast(0f)
        if (turboSpeedTimer > 0f) turboSpeedTimer = (turboSpeedTimer - dt).coerceAtLeast(0f)
        if (turboCooldownLeft > 0f) turboCooldownLeft = (turboCooldownLeft - dt).coerceAtLeast(0f)
        if (fastStrikeCooldownLeft > 0f) fastStrikeCooldownLeft = (fastStrikeCooldownLeft - dt).coerceAtLeast(0f)
        if (fastStrikeTimer > 0f) fastStrikeTimer = (fastStrikeTimer - dt).coerceAtLeast(0f)
        if (fastStrikeComboResetTimer > 0f) {
            fastStrikeComboResetTimer -= dt
            if (fastStrikeComboResetTimer <= 0f) fastStrikeComboStep = 0
        }
        if (screenShakeAmount > 0f) screenShakeAmount = (screenShakeAmount - dt * 26f).coerceAtLeast(0f)
        if (muzzleFlashTimer > 0f) muzzleFlashTimer = (muzzleFlashTimer - dt).coerceAtLeast(0f)
        if (powerUpAnimTimer > 0f) {
            powerUpAnimTimer = (powerUpAnimTimer - dt).coerceAtLeast(0f)
            if (powerUpAnimTimer <= 0f) {
                powerUpBannerTitle = null
                powerUpBannerDetail = null
            }
        }
        if (bannerTimer > 0f) {
            bannerTimer -= dt
            if (bannerTimer <= 0f) bannerMessage = null
        }

        // Rolling DPS meter
        dpsWindowTimer += dt
        if (dpsWindowTimer >= 1.0f) {
            recentDps = (damageWindowAccum / dpsWindowTimer).toInt()
            damageWindowAccum = 0f
            dpsWindowTimer = 0f
        }

        // Passive Regeneration
        val ironWill = mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.IRON_WILL
        if (!ironWill) {
            val regen = passiveLv(PassiveId.REGENERATION) * 1.2f
            if (regen > 0f && playerHp < playerMaxHp) {
                playerHp = min(playerMaxHp, playerHp + regen * dt)
            }
        }

        // 1. Move Player (Slide Dash Physics vs Normal Mario-Style Run)
        idleBreathTime += dt
        val inputLen = sqrt(inputX * inputX + inputY * inputY)
        if (slideTimer > 0f) {
            slideTimer = (slideTimer - dt).coerceAtLeast(0f)
            val slideSpeed = totalMoveSpeed() * 2.85f
            playerX += slideDirX * slideSpeed * dt
            playerY += slideDirY * slideSpeed * dt
            isMoving = true
            moveSpeedRatio = 1f
            facingRight = if (kotlin.math.abs(slideDirX) > 0.08f) slideDirX >= 0f else facingRight
            lookDirX = slideDirX
            lookDirY = slideDirY
            // Dust & spark trail while sliding
            footstepDustTimer -= dt
            if (footstepDustTimer <= 0f) {
                footstepDustTimer = 0.03f
                spawnParticles(playerX - slideDirX * 14f, playerY + 14f, 0xFF38E8FFL, 2)
            }
            // Slide tackle knocks back & damages enemies along path
            slideHitTickTimer -= dt
            if (slideHitTickTimer <= 0f) {
                slideHitTickTimer = 0.08f
                val slideDmg = 42f * totalDamageMultiplier()
                spatialGrid.queryCircle(playerX, playerY, 52f) { idx ->
                    val e = enemies[idx]
                    if (e.active) {
                        val (d, c) = rollDamage(slideDmg)
                        damageEnemy(idx, d, c, null)
                        if (!e.isFinalBoss) {
                            e.x += slideDirX * 32f
                            e.y += slideDirY * 32f
                        }
                    }
                }
            }
        } else if (inputLen > 0.05f) {
            val nx = inputX / max(1f, inputLen)
            val ny = inputY / max(1f, inputLen)
            val clampedMag = min(1f, inputLen)
            val speed = totalMoveSpeed() * clampedMag
            val stepDist = speed * dt
            playerX += nx * stepDist
            playerY += ny * stepDist
            tacticalDirector.onMoveDistance(stepDist)
            facingAngle = atan2(ny, nx)
            if (kotlin.math.abs(nx) > 0.08f) facingRight = nx >= 0f
            lookDirX = nx
            lookDirY = ny
            isMoving = true
            moveSpeedRatio = clampedMag
            val animMult = if (turboSpeedTimer > 0f) 1.48f else 1f
            runAnimCycle += dt * (11.5f + clampedMag * 5.5f) * animMult
            // Kick up biome-aware footstep dust, water splashes, or sky wind sparks!
            footstepDustTimer -= dt
            if (footstepDustTimer <= 0f) {
                footstepDustTimer = if (turboSpeedTimer > 0f || currentSurfaceType == StageTerrain.SURFACE_WIND) 0.06f else 0.14f
                val stepColor = when {
                    currentSurfaceType == StageTerrain.SURFACE_WATER -> 0xFF38BDF8L
                    currentSurfaceType == StageTerrain.SURFACE_WIND -> 0xFF67E8F9L
                    turboSpeedTimer > 0f -> 0xFF2ED573L
                    else -> 0xFFCBD5E1L
                }
                spawnParticles(
                    playerX,
                    playerY + 18f,
                    stepColor,
                    if (currentSurfaceType == StageTerrain.SURFACE_WATER || turboSpeedTimer > 0f) 2 else 1
                )
            }
        } else {
            isMoving = false
            moveSpeedRatio = 0f
            // Eyes subtly track nearest threat while idle
            val nearIdx = findNearestEnemyIndex(playerX, playerY, 320f, null)
            if (nearIdx != -1) {
                val e = enemies[nearIdx]
                val dx = e.x - playerX
                val dy = e.y - playerY
                val d = sqrt(dx * dx + dy * dy).coerceAtLeast(1f)
                lookDirX = dx / d
                lookDirY = dy / d
                if (kotlin.math.abs(lookDirX) > 0.15f) facingRight = lookDirX >= 0f
            }
        }

        // Resolve solid obstacle collisions (houses, jungle trees, river rocks, sky pillars!) + sample terrain surface
        terrain.resolveEntityCollision(playerX, playerY, PLAYER_RADIUS, collisionBuf)
        playerX = collisionBuf[0]
        playerY = collisionBuf[1]
        currentSurfaceType = terrain.sampleSurfaceType(playerX, playerY)

        // 2. Rebuild Spatial Grid
        spatialGrid.clear()
        var eCount = 0
        for (i in enemies.indices) {
            val e = enemies[i]
            if (e.active) {
                spatialGrid.insert(i, e.x, e.y)
                eCount++
            }
        }
        activeEnemiesCount = eCount

        // 3. Wave, Hazard, Boss & Destination Stage Director
        updateDirector(dt)
        destinationDirector.update(dt, this, soundEngine)

        // 4. Fire Weapons & Orbitals
        val cdMult = totalCooldownMultiplier()
        for (slot in activeWeapons) {
            if (slot.weaponId == WeaponId.MAGIC_ORB) continue
            slot.cooldownTimer -= dt
            if (slot.cooldownTimer <= 0f) {
                val def = GameCatalog.weaponById(slot.weaponId)
                slot.cooldownTimer = (WeaponStageStats.cooldownAtStage(def, slot.level, slot.evolved) * cdMult).coerceAtLeast(0.15f)
                WeaponFireController.fireWeapon(this, slot)
                soundEngine.play(SoundEffect.WEAPON_FIRE)
            }
        }
        WeaponFireController.updateMagicOrbitals(this, dt)

        // 5. Update Clan Army, Turrets, Projectiles, Zones, Enemies, Pickups, VFX
        clanArmy.update(dt, this, soundEngine)
        updateTurrets(dt)
        updateProjectiles(dt)
        updateZones(dt)
        updateEnemies(dt)
        updatePickups(dt)
        updateVfx(dt)

        // 5b. Smooth Dynamic Camera Zoom + Live Tactical Coach Guidance
        val hasActiveBoss = enemies.any { it.active && (it.isFinalBoss || it.isMiniBoss) }
        val targetZoom = if (hasActiveBoss) 1.06f else 1.66f
        cameraZoom += (targetZoom - cameraZoom) * min(1f, dt * 3.0f)
        tacticalDirector.update(dt, this)

        // 6. Check Survival victory timer
        if (mode == GameMode.SURVIVAL && elapsedSec >= targetDurationSec) {
            finishRun(victory = true)
        }
    }

    fun triggerSpecialAbility() {
        if (isPaused || isFinished || awaitingLevelUp || pendingChestReward != null) return
        if (specialCooldownLeft > 0f) return
        specialCooldownLeft = characterDef.specialCooldownSec * totalCooldownMultiplier()
        WeaponFireController.activateHeroSpecial(this)
        soundEngine.play(SoundEffect.SPECIAL_DASH)
    }

    fun triggerSlide() {
        if (isPaused || isFinished || awaitingLevelUp || pendingChestReward != null) return
        if (slideCooldownLeft > 0f || slideTimer > 0f) return
        val inputLen = sqrt(inputX * inputX + inputY * inputY)
        if (inputLen > 0.1f) {
            slideDirX = inputX / inputLen
            slideDirY = inputY / inputLen
        } else {
            slideDirX = cos(facingAngle)
            slideDirY = sin(facingAngle)
        }
        facingAngle = atan2(slideDirY, slideDirX)
        if (kotlin.math.abs(slideDirX) > 0.08f) facingRight = slideDirX >= 0f
        slideTimer = 0.38f
        slideCooldownLeft = (1.25f * totalCooldownMultiplier()).coerceAtLeast(0.65f)
        invulnTimer = max(invulnTimer, 0.48f)
        slideHitTickTimer = 0f
        spawnShockwave(playerX, playerY + 12f, 58f, 0xFF38E8FFL)
        spawnParticles(playerX, playerY + 16f, 0xFFF5BC42L, 10)
        tacticalDirector.onSlide()
        soundEngine.play(SoundEffect.SPECIAL_DASH)
    }

    fun triggerSpeedBoost() {
        if (isPaused || isFinished || awaitingLevelUp || pendingChestReward != null) return
        if (turboCooldownLeft > 0f || turboSpeedTimer > 0f) return
        turboSpeedTimer = turboSpeedMax
        turboCooldownLeft = (turboCooldownMax * totalCooldownMultiplier()).coerceAtLeast(4.2f)
        spawnShockwave(playerX, playerY, 90f, 0xFF2ED573L)
        spawnParticles(playerX, playerY, 0xFF2ED573L, 14)
        spawnParticles(playerX, playerY, 0xFFF5BC42L, 8)
        showBanner("⚡ TURBO SPEED +65% & RAPID FIRE!")
        soundEngine.play(SoundEffect.SPECIAL_DASH)
    }

    fun triggerFastStrike() {
        if (isPaused || isFinished || awaitingLevelUp || pendingChestReward != null) return
        if (fastStrikeCooldownLeft > 0f) return

        // Auto-aim toward nearest enemy in front or use facing angle
        val aimAngle = angleToNearestEnemy(170f) ?: facingAngle
        fastStrikeAngle = aimAngle
        facingAngle = aimAngle
        val dx = cos(aimAngle)
        val dy = sin(aimAngle)
        if (kotlin.math.abs(dx) > 0.08f) facingRight = dx >= 0f
        lookDirX = dx
        lookDirY = dy

        fastStrikeComboStep = (fastStrikeComboStep % 3) + 1
        fastStrikeComboResetTimer = 1.15f
        val isFinisher = fastStrikeComboStep == 3
        fastStrikeTimer = if (isFinisher) 0.28f else 0.20f
        fastStrikeCooldownLeft = if (isFinisher) 0.34f else 0.22f

        // Lunge slightly forward for punchy strongman feel
        playerX += dx * (if (isFinisher) 20f else 10f)
        playerY += dy * (if (isFinisher) 20f else 10f)

        val reach = (if (isFinisher) 118f else 92f) * totalAreaMultiplier()
        val strikeCenterX = playerX + dx * (reach * 0.55f)
        val strikeCenterY = playerY + dy * (reach * 0.55f)
        val strikeDmg = (if (isFinisher) 62f else 36f) * totalDamageMultiplier()

        spatialGrid.queryCircle(strikeCenterX, strikeCenterY, reach * 0.85f) { idx ->
            val e = enemies[idx]
            if (e.active) {
                val (d, c) = rollDamage(strikeDmg, extraCrit = if (isFinisher) 0.35f else 0.12f)
                damageEnemy(idx, d, c, null)
                if (!e.isFinalBoss) {
                    val push = if (isFinisher) 46f else 24f
                    e.x += dx * push
                    e.y += dy * push
                }
            }
        }
        spawnShockwave(strikeCenterX, strikeCenterY, reach * 0.6f, if (isFinisher) 0xFFF5BC42L else 0xFFFF6B35L)
        spawnParticles(strikeCenterX, strikeCenterY, if (isFinisher) 0xFFF5BC42L else 0xFF38E8FFL, if (isFinisher) 10 else 5)
        triggerScreenShake(if (isFinisher) 5.5f else 2.5f)
        tacticalDirector.onFastStrike()
        soundEngine.play(if (isFinisher) SoundEffect.CRIT_HIT else SoundEffect.WEAPON_FIRE)
    }

    fun triggerMuzzleFlash(colorHex: Long, angle: Float) {
        muzzleFlashTimer = 0.11f
        muzzleFlashColorHex = colorHex
        muzzleFlashAngle = angle
    }

    /**
     * Collects/banks Offer credits smoothly WITHOUT pausing or interrupting gameplay!
     * Player can tap any live offer chip at the top of the HUD while running,
     * OR pause/open the Armory whenever they want to spend banked offers.
     */
    fun bankOfferCredits(count: Int, reason: String? = null) {
        if (count <= 0) return
        bankedOffersCount += count
        if (liveOfferChoices.isEmpty()) {
            refreshLiveOfferChoices()
        }
        if (awaitingLevelUp) {
            pendingUpgradeChoices = liveOfferChoices
        }
        spawnShockwave(playerX, playerY, 150f, 0xFFF5BC42L)
        spawnParticles(playerX, playerY, 0xFFF5BC42L, 12)
        if (reason != null) {
            powerUpAnimMax = 1.45f
            powerUpAnimTimer = 1.45f
            powerUpColorHex = 0xFFF5BC42L
            powerUpBannerTitle = "★ $reason ($bankedOffersCount READY)"
            powerUpBannerDetail = "माथिको Offer ट्याप गर वा Pause गरेर Power बढाऊ!"
        }
        soundEngine.play(SoundEffect.LEVEL_UP)
    }

    private fun refreshLiveOfferChoices() {
        liveOfferChoices = UpgradeGenerator.generateChoices(
            activeWeapons = activeWeapons,
            activePassives = activePassives,
            luckBonus = totalLuck() + 0.25f,
            unlockedWeaponIds = unlockedWeaponSet
        )
    }

    fun openArmoryOffers() {
        if (isFinished || bankedOffersCount <= 0) return
        if (liveOfferChoices.isEmpty()) {
            refreshLiveOfferChoices()
        }
        isPaused = false
        isMajorOfferModal = true
        awaitingLevelUp = true
        pendingUpgradeChoices = liveOfferChoices
        inputX = 0f
        inputY = 0f
        soundEngine.play(SoundEffect.BUTTON_CLICK)
    }

    fun closeArmoryOffers() {
        awaitingLevelUp = false
        isMajorOfferModal = false
        pendingUpgradeChoices = emptyList()
        soundEngine.play(SoundEffect.BUTTON_CLICK)
    }

    fun applyUpgradeChoice(choice: UpgradeChoice) {
        if (bankedOffersCount <= 0) {
            closeArmoryOffers()
            return
        }
        bankedOffersCount--

        var upgradedWeaponSlot: ActiveWeaponState? = null
        when (choice.type) {
            UpgradeCardType.EVOLUTION -> {
                val wid = choice.weaponId ?: return
                val slot = activeWeapons.firstOrNull { it.weaponId == wid } ?: return
                slot.evolved = true
                slot.level = UpgradeGenerator.MAX_WEAPON_LEVEL
                upgradedWeaponSlot = slot
                val def = GameCatalog.weaponById(wid)
                if (!newlyDiscoveredEvolutions.contains(def.evolvedName)) {
                    newlyDiscoveredEvolutions += def.evolvedName
                }
                spawnShockwave(playerX, playerY, 240f, 0xFFF5BC42L)
                soundEngine.play(SoundEffect.EVOLUTION)
            }
            UpgradeCardType.NEW_WEAPON -> {
                val wid = choice.weaponId ?: return
                val existing = activeWeapons.firstOrNull { it.weaponId == wid }
                upgradedWeaponSlot = existing ?: ActiveWeaponState(weaponId = wid, level = 1).also {
                    activeWeapons += it
                }
                soundEngine.play(SoundEffect.POWER_UP_SURGE)
            }
            UpgradeCardType.UPGRADE_WEAPON -> {
                val wid = choice.weaponId ?: return
                activeWeapons.firstOrNull { it.weaponId == wid }?.let {
                    it.level = (it.level + 1).coerceAtMost(UpgradeGenerator.MAX_WEAPON_LEVEL)
                    upgradedWeaponSlot = it
                }
                soundEngine.play(SoundEffect.POWER_UP_SURGE)
            }
            UpgradeCardType.NEW_PASSIVE, UpgradeCardType.UPGRADE_PASSIVE -> {
                val pid = choice.passiveId ?: return
                val next = ((activePassives[pid] ?: 0) + 1).coerceAtMost(UpgradeGenerator.MAX_PASSIVE_LEVEL)
                activePassives[pid] = next
                if (pid == PassiveId.VITALITY) {
                    val gain = if (mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.GLASS_CANNON) 12.5f else 25f
                    playerMaxHp += gain
                    playerHp = min(playerMaxHp, playerHp + gain)
                }
                soundEngine.play(SoundEffect.POWER_UP_SURGE)
            }
            UpgradeCardType.BONUS_HEAL_COINS -> {
                healPlayer(playerMaxHp * 0.45f)
                coinsCollected += (60 * totalCoinMultiplier()).toInt().coerceAtLeast(35)
                soundEngine.play(SoundEffect.POWER_UP_SURGE)
            }
        }

        // Reward bonus heal + coins whenever the player claims an Offer!
        healPlayer(playerMaxHp * 0.14f)
        coinsCollected += (25 * totalCoinMultiplier()).toInt().coerceAtLeast(15)

        tacticalDirector.clearLevelUpCallout()
        invulnTimer = max(invulnTimer, 0.70f)
        powerUpAnimMax = 1.55f
        powerUpAnimTimer = 1.55f
        powerUpColorHex = choice.accentColorHex
        powerUpBannerTitle = if (choice.type == UpgradeCardType.EVOLUTION) {
            "★ EVOLVED: ${choice.title.uppercase()} ★"
        } else {
            "POWER UP! ${choice.title.uppercase()} · STAGE ${choice.nextStage}/${choice.maxStage}"
        }
        powerUpBannerDetail = choice.stepDeltas.joinToString("  ·  ")

        spawnShockwave(playerX, playerY, 210f, choice.accentColorHex)
        spawnShockwave(playerX, playerY, 130f, 0xFFF5BC42L)
        spawnParticles(playerX, playerY, choice.accentColorHex, 22)
        spawnParticles(playerX, playerY, 0xFFF5BC42L, 12)
        triggerScreenShake(4.8f)

        // Immediately unleash a celebratory volley of the upgraded weapon!
        upgradedWeaponSlot?.let { slot ->
            if (slot.weaponId != WeaponId.MAGIC_ORB) {
                slot.cooldownTimer = 0.22f
                WeaponFireController.fireWeapon(this, slot)
            }
        }

        if (bankedOffersCount > 0) {
            refreshLiveOfferChoices()
            if (awaitingLevelUp) {
                pendingUpgradeChoices = liveOfferChoices
            }
        } else {
            liveOfferChoices = emptyList()
            isMajorOfferModal = false
            awaitingLevelUp = false
            pendingUpgradeChoices = emptyList()
        }
    }

    fun rerollUpgrades() {
        if (rerollsLeft <= 0 || bankedOffersCount <= 0) return
        rerollsLeft--
        refreshLiveOfferChoices()
        if (awaitingLevelUp) {
            pendingUpgradeChoices = liveOfferChoices
        }
        soundEngine.play(SoundEffect.BUTTON_CLICK)
    }

    fun claimPendingChest() {
        val chest = pendingChestReward ?: return
        if (chest.isEvolution && chest.evolvedWeaponId != null) {
            activeWeapons.firstOrNull { it.weaponId == chest.evolvedWeaponId }?.let {
                it.evolved = true
                it.level = UpgradeGenerator.MAX_WEAPON_LEVEL
                val def = GameCatalog.weaponById(it.weaponId)
                if (!newlyDiscoveredEvolutions.contains(def.evolvedName)) {
                    newlyDiscoveredEvolutions += def.evolvedName
                }
                showBanner("CHEST EVOLUTION: ${def.evolvedName.uppercase()}!")
            }
        }
        coinsCollected += chest.bonusCoins
        if (chest.healAmount > 0f) healPlayer(chest.healAmount)
        pendingChestReward = null
        soundEngine.play(SoundEffect.EVOLUTION)
    }

    // --- Training Mode Sandbox Helpers ---
    fun trainingInstantLevelUp() {
        if (mode != GameMode.TRAINING) return
        bankOfferCredits(1, reason = "SANDBOX OFFER")
    }

    fun trainingSpawnBoss() {
        if (mode != GameMode.TRAINING) return
        val boss = BestiaryCatalog.getById(worldDef.finalBossId)
        spawnEnemy(boss, isMiniBoss = false, isFinalBoss = true, scaleMult = 0.7f)
        showBanner("SANDBOX BOSS: ${boss.name.uppercase()}")
        soundEngine.play(SoundEffect.BOSS_WARNING)
    }

    fun trainingFullHeal() {
        if (mode != GameMode.TRAINING) return
        healPlayer(playerMaxHp)
    }

    private fun updateDirector(dt: Float) {
        if (mode == GameMode.BOSS_RUSH) {
            val activeBoss = enemies.any { it.active && (it.isMiniBoss || it.isFinalBoss) }
            if (!activeBoss) {
                if (bossRushIndex >= BestiaryCatalog.bosses.size) {
                    finishRun(victory = true)
                    return
                }
                val nextBoss = BestiaryCatalog.bosses[bossRushIndex]
                val scale = 0.65f + bossRushIndex * 0.22f
                spawnEnemy(nextBoss, isMiniBoss = nextBoss.enemyClass == EnemyClass.MINI_BOSS, isFinalBoss = nextBoss.enemyClass == EnemyClass.FINAL_BOSS, scaleMult = scale)
                showBanner("BOSS ${bossRushIndex + 1}/${BestiaryCatalog.bosses.size}: ${nextBoss.name.uppercase()}")
                soundEngine.play(SoundEffect.BOSS_WARNING)
                bossRushIndex++
            }
            // Light support swarm during Boss Rush
            spawnTimer -= dt
            if (spawnTimer <= 0f && activeEnemiesCount < 40) {
                spawnTimer = 1.6f
                val def = BestiaryCatalog.getById(worldDef.enemyIds.random())
                spawnEnemy(def, false, false, 0.8f + bossRushIndex * 0.15f)
            }
            return
        }

        val progress = (elapsedSec / targetDurationSec).coerceIn(0f, 3f)
        val frenzyMult = if (mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.SWARM_FRENZY) 1.35f else 1f
        // Quality over Quantity: spawn 1 to 3 formidable, stronger fighters at a time instead of spammy tiny crowds!
        val baseInterval = (2.55f - progress * 0.72f).coerceIn(1.30f, 2.65f) / frenzyMult
        val maxTacticalCap = (6 + destinationDirector.stageNumber).coerceAtMost(10)

        spawnTimer -= dt
        if (spawnTimer <= 0f && activeEnemiesCount < maxTacticalCap) {
            spawnTimer = baseInterval
            val batchSize = when {
                destinationDirector.stageNumber <= 1 -> Random.nextInt(1, 3) // 1-2 strong foes early
                destinationDirector.stageNumber <= 3 -> Random.nextInt(2, 4) // 2-3 strong foes mid
                else -> Random.nextInt(2, 5)                                 // 2-4 formidable warriors late
            }.coerceAtMost((maxTacticalCap - activeEnemiesCount).coerceAtLeast(1))
            val waveScale = worldDef.difficultyMultiplier * playerPowerRating()
            val worldDefs = worldDef.enemyIds.map { BestiaryCatalog.getById(it) }
            val heavyDefs = worldDefs.filter {
                it.enemyClass == EnemyClass.TANK ||
                    it.enemyClass == EnemyClass.RANGED ||
                    it.enemyClass == EnemyClass.EXPLODER ||
                    it.enemyClass == EnemyClass.SUMMONER
            }
            for (k in 0 until batchSize) {
                val pickHeavy = heavyDefs.isNotEmpty() && Random.nextFloat() < (0.45f + destinationDirector.stageNumber * 0.08f)
                val chosenDef = if (pickHeavy) {
                    heavyDefs[Random.nextInt(heavyDefs.size)]
                } else {
                    worldDefs[Random.nextInt(worldDefs.size)]
                }
                spawnEnemy(chosenDef, false, false, waveScale)
            }
        }

        // Periodic Elite Champion carrier (drops a collectible BIG OFFER without interrupting!)
        eliteTimer -= dt
        if (eliteTimer <= 0f && mode != GameMode.TRAINING && activeEnemiesCount < maxTacticalCap + 2) {
            eliteTimer = 28f
            val baseDef = BestiaryCatalog.getById(worldDef.enemyIds.last())
            val eliteDef = baseDef.copy(
                name = "Champion ${baseDef.name}",
                enemyClass = EnemyClass.ELITE,
                maxHp = baseDef.maxHp * 4.5f,
                radius = baseDef.radius * 1.42f,
                xpValue = baseDef.xpValue * 5
            )
            spawnEnemy(eliteDef, false, false, worldDef.difficultyMultiplier * playerPowerRating())
            showBanner("★ CHAMPION FOE — BIG OFFER CARRIER!")
        }

        // Story Campaign Mini-Boss & Final Boss milestones
        if (mode == GameMode.STORY_CAMPAIGN || mode == GameMode.CHALLENGE) {
            if (!miniBossSpawned && elapsedSec >= targetDurationSec * 0.48f) {
                miniBossSpawned = true
                val mini = BestiaryCatalog.getById(worldDef.miniBossId)
                spawnEnemy(mini, isMiniBoss = true, isFinalBoss = false, scaleMult = 1f)
                showBanner("MINI-BOSS: ${mini.name.uppercase()}!")
                soundEngine.play(SoundEffect.BOSS_WARNING)
            }
            if (!finalBossSpawned && elapsedSec >= targetDurationSec * 0.92f) {
                finalBossSpawned = true
                val finalBoss = BestiaryCatalog.getById(worldDef.finalBossId)
                spawnEnemy(finalBoss, isMiniBoss = false, isFinalBoss = true, scaleMult = 1f)
                showBanner("FINAL BOSS: ${finalBoss.name.uppercase()}!")
                soundEngine.play(SoundEffect.BOSS_WARNING)
            }
        }

        // Endless Boss milestones every 95 seconds
        if (mode == GameMode.ENDLESS) {
            endlessBossTimer -= dt
            if (endlessBossTimer <= 0f) {
                endlessBossTimer = 95f
                val boss = BestiaryCatalog.bosses[Random.nextInt(BestiaryCatalog.bosses.size)]
                spawnEnemy(boss, isMiniBoss = true, isFinalBoss = false, scaleMult = 0.85f + elapsedSec / 180f)
                showBanner("ENDLESS BOSS: ${boss.name.uppercase()}!")
                soundEngine.play(SoundEffect.BOSS_WARNING)
            }
        }

        // World Environmental Hazards
        if (mode != GameMode.TRAINING) {
            hazardTimer -= dt
            if (hazardTimer <= 0f) {
                hazardTimer = (11f - worldDef.index * 0.8f).coerceAtLeast(6f)
                spawnWorldHazard()
            }
        }
    }

    private fun spawnWorldHazard() {
        val a = Random.nextFloat() * 2f * PI.toFloat()
        val dist = 90f + Random.nextFloat() * 190f
        val hx = playerX + cos(a) * dist
        val hy = playerY + sin(a) * dist
        val (kind, color, rad) = when (worldDef.hazardType) {
            HazardType.POISON_SPORES -> Triple(ZoneKind.WORLD_POISON_VENT, 0xFF4ADE80L, 78f)
            HazardType.LAVA_FISSURES -> Triple(ZoneKind.WORLD_LAVA_FISSURE, 0xFFFF6B35L, 84f)
            HazardType.BLIZZARD_CHILL -> Triple(ZoneKind.WORLD_BLIZZARD, 0xFF60A5FAL, 115f)
            HazardType.EMP_PULSE -> Triple(ZoneKind.WORLD_EMP, 0xFF22D3EEL, 96f)
            HazardType.VOID_RIFT -> Triple(ZoneKind.WORLD_VOID_RIFT, 0xFFC084FCL, 105f)
        }
        spawnZone(
            kind = kind,
            weaponId = null,
            evolved = false,
            x = hx,
            y = hy,
            radius = rad,
            damage = 10f * worldDef.difficultyMultiplier,
            duration = 4.2f,
            colorHex = color
        )
    }

    private fun updateEnemies(dt: Float) {
        val frenzySpeed = if (mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.SWARM_FRENZY) 1.35f else 1f
        for (i in enemies.indices) {
            val e = enemies[i]
            if (!e.active) continue
            if (e.hitFlashTimer > 0f) e.hitFlashTimer -= dt
            if (e.chillTimer > 0f) e.chillTimer -= dt
            if (e.burnTimer > 0f) {
                e.burnTimer -= dt
                if (frameCounter % 15 == 0) {
                    damageEnemy(i, 6f * totalDamageMultiplier(), false, WeaponId.FIREBALL)
                    if (!e.active) continue
                }
            }

            val dx = playerX - e.x
            val dy = playerY - e.y
            val distSq = dx * dx + dy * dy
            val dist = sqrt(distSq).coerceAtLeast(0.01f)

            // Despawn very distant regular mobs and recycle them closer to keep action dense
            if (!e.isMiniBoss && !e.isFinalBoss && dist > 1150f) {
                val angle = Random.nextFloat() * 2f * PI.toFloat()
                e.x = playerX + cos(angle) * 560f
                e.y = playerY + sin(angle) * 560f
                continue
            }

            val chillFactor = if (e.chillTimer > 0f) 0.45f else 1f
            val moveSpd = e.speed * chillFactor * frenzySpeed

            // Ranged enemies stop slightly further out to shoot
            val desiredStopDist = if (e.enemyClass == EnemyClass.RANGED || e.enemyClass == EnemyClass.SUMMONER) 210f else 0f
            if (dist > desiredStopDist) {
                e.vx = (dx / dist) * moveSpd
                e.vy = (dy / dist) * moveSpd
            } else {
                e.vx *= 0.85f
                e.vy *= 0.85f
            }

            // Lightweight soft separation every 3rd frame using SpatialGrid
            if ((frameCounter + e.aiFrameOffset) % 3 == 0 && !e.isFinalBoss) {
                var pushX = 0f
                var pushY = 0f
                var checks = 0
                spatialGrid.queryCircle(e.x, e.y, e.radius * 2f) { otherIdx ->
                    if (otherIdx != i && checks < 6) {
                        val o = enemies[otherIdx]
                        if (o.active) {
                            val sx = e.x - o.x
                            val sy = e.y - o.y
                            val sd2 = sx * sx + sy * sy
                            val minD = e.radius + o.radius
                            if (sd2 > 0.01f && sd2 < minD * minD) {
                                val sd = sqrt(sd2)
                                pushX += (sx / sd) * 34f
                                pushY += (sy / sd) * 34f
                                checks++
                            }
                        }
                    }
                }
                e.vx += pushX
                e.vy += pushY
            }

            e.x += e.vx * dt
            e.y += e.vy * dt

            // Non-boss enemies physically navigate around buildings, trees, rocks & pillars!
            if (!e.isFinalBoss) {
                terrain.resolveEntityCollision(e.x, e.y, e.radius, collisionBuf)
                e.x = collisionBuf[0]
                e.y = collisionBuf[1]
            }

            // Special class actions (Ranged, Exploder, Summoner, Boss Multi-Phase!)
            updateEnemySpecialAction(e, dist, dx, dy, dt)

            // Player contact damage check
            val hitDist = e.radius + PLAYER_RADIUS
            if (dist < hitDist) {
                if (e.enemyClass == EnemyClass.EXPLODER) {
                    spawnShockwave(e.x, e.y, 75f, 0xFFFF4757L)
                    spawnParticles(e.x, e.y, 0xFFFF6B35L, 10)
                    hurtPlayer(e.damage * 1.4f)
                    e.active = false
                } else {
                    hurtPlayer(e.damage)
                }
            }
        }
    }

    private fun updateEnemySpecialAction(e: PooledEnemy, dist: Float, dx: Float, dy: Float, dt: Float) {
        e.actionTimer -= dt
        if (e.actionTimer > 0f) return

        when {
            e.isFinalBoss || e.isMiniBoss -> {
                val hpRatio = (e.hp / e.maxHp).coerceIn(0f, 1f)
                val newPhase = when {
                    hpRatio > 0.72f -> 0
                    hpRatio > 0.45f -> 1
                    hpRatio > 0.22f -> 2
                    else -> 3
                }
                if (newPhase > e.bossPhase) {
                    e.bossPhase = newPhase
                    spawnShockwave(e.x, e.y, 160f, e.trimColorHex)
                    if (newPhase == 3) {
                        e.speed *= 1.25f
                        showBanner("${e.bossName.uppercase()} ENRAGED!")
                    }
                }
                val cd = when (e.bossPhase) {
                    0 -> 3.0f
                    1 -> 2.4f
                    2 -> 2.0f
                    else -> 1.5f
                }
                e.actionTimer = cd

                when (e.bossPhase % 4) {
                    0 -> {
                        // Phase 1: Telegraphed Ground Slam around player
                        spawnZone(ZoneKind.ENEMY_TELEGRAPH_SLAM, null, false, playerX, playerY, 96f, e.damage * 1.35f, 1.05f, 0xFFFF4757L)
                    }
                    1 -> {
                        // Phase 2: Radial Projectile Ring
                        val bolts = if (e.isFinalBoss) 12 else 8
                        for (b in 0 until bolts) {
                            val a = b * (2f * PI.toFloat() / bolts) + elapsedSec
                            spawnProjectile(
                                ProjectileKind.ENEMY_BOLT, null, true, false,
                                e.x, e.y, cos(a) * 240f, sin(a) * 240f,
                                8f, e.damage * 0.85f, false, 1, 3.2f, 0f, e.trimColorHex
                            )
                        }
                    }
                    2 -> {
                        // Phase 3: Telegraphed Meteor Rain (3 reticles)
                        for (m in 0 until 3) {
                            val mx = playerX + (Random.nextFloat() - 0.5f) * 240f
                            val my = playerY + (Random.nextFloat() - 0.5f) * 240f
                            spawnZone(ZoneKind.ENEMY_TELEGRAPH_METEOR, null, false, mx, my, 76f, e.damage * 1.4f, 1.15f, 0xFFFF6B35L)
                        }
                    }
                    else -> {
                        // Phase 4: Enrage Spiral + Slam
                        val bolts = 16
                        for (b in 0 until bolts) {
                            val a = b * (2f * PI.toFloat() / bolts) + elapsedSec * 1.8f
                            spawnProjectile(
                                ProjectileKind.ENEMY_BOLT, null, true, false,
                                e.x, e.y, cos(a) * 280f, sin(a) * 280f,
                                8.5f, e.damage * 0.9f, false, 1, 3.0f, 0f, 0xFFFF4757L
                            )
                        }
                        spawnZone(ZoneKind.ENEMY_TELEGRAPH_SLAM, null, false, playerX, playerY, 105f, e.damage * 1.45f, 0.95f, 0xFFFF4757L)
                    }
                }
            }

            e.enemyClass == EnemyClass.RANGED && dist < 440f -> {
                e.actionTimer = 2.6f
                val a = atan2(dy, dx)
                spawnProjectile(
                    ProjectileKind.ENEMY_BOLT, null, true, false,
                    e.x, e.y, cos(a) * 235f, sin(a) * 235f,
                    6.5f, e.damage, false, 1, 2.8f, 0f, e.trimColorHex
                )
            }

            e.enemyClass == EnemyClass.SUMMONER && activeEnemiesCount < 280 -> {
                e.actionTimer = 5.0f
                val minionDef = BestiaryCatalog.getById(worldDef.enemyIds.first())
                repeat(2) {
                    spawnEnemyAt(minionDef, e.x + (Random.nextFloat() - 0.5f) * 50f, e.y + (Random.nextFloat() - 0.5f) * 50f, false, false, worldDef.difficultyMultiplier)
                }
                spawnShockwave(e.x, e.y, 48f, e.colorHex)
            }
        }
    }

    private fun updateTurrets(dt: Float) {
        for (t in turrets) {
            if (!t.active) continue
            t.life -= dt
            if (t.life <= 0f) {
                t.active = false
                continue
            }
            t.fireTimer -= dt
            if (t.fireTimer <= 0f) {
                t.fireTimer = if (t.evolved) 0.22f else 0.42f
                val targetIdx = findNearestEnemyIndex(t.x, t.y, t.range, null)
                if (targetIdx != -1) {
                    val target = enemies[targetIdx]
                    val a = atan2(target.y - t.y, target.x - t.x)
                    t.angle = a
                    val (d, c) = rollDamage(t.damage)
                    spawnProjectile(
                        ProjectileKind.TURRET_SHOT, WeaponId.AUTO_TURRET, false, t.evolved,
                        t.x, t.y, cos(a) * 660f, sin(a) * 660f,
                        if (t.evolved) 8f else 6f, d, c,
                        if (t.evolved) 3 else 1, 1.1f,
                        if (t.evolved) 32f else 0f,
                        if (t.evolved) 0xFFEF4444L else 0xFFF59E0BL
                    )
                }
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        var pCount = 0
        for (p in projectiles) {
            if (!p.active) continue
            pCount++
            p.life -= dt
            if (p.life <= 0f) {
                p.active = false
                continue
            }
            if (p.hitCooldown > 0f) p.hitCooldown -= dt

            // Boomerang Holy Cross return curve
            if (p.boomerang) {
                p.returnTimer += dt
                p.rotation += dt * 11f
                if (p.returnTimer > 0.55f) {
                    val toPx = playerX - p.x
                    val toPy = playerY - p.y
                    val d = sqrt(toPx * toPx + toPy * toPy).coerceAtLeast(1f)
                    p.vx += (toPx / d) * 1400f * dt
                    p.vy += (toPy / d) * 1400f * dt
                    if (d < 28f && p.returnTimer > 1.0f) {
                        p.active = false
                        continue
                    }
                }
            }

            // Homing Shadow Blade steering
            if (p.homingStrength > 0f && !p.fromEnemy) {
                val targetIdx = findNearestEnemyIndex(p.x, p.y, 340f, null)
                if (targetIdx != -1) {
                    val target = enemies[targetIdx]
                    val desiredAngle = atan2(target.y - p.y, target.x - p.x)
                    val curSpeed = sqrt(p.vx * p.vx + p.vy * p.vy).coerceAtLeast(250f)
                    val dvx = cos(desiredAngle) * curSpeed
                    val dvy = sin(desiredAngle) * curSpeed
                    val blend = (p.homingStrength * dt).coerceAtMost(0.45f)
                    p.vx += (dvx - p.vx) * blend
                    p.vy += (dvy - p.vy) * blend
                }
            }

            // Gravity Void Orb pull
            if (p.pullStrength > 0f && !p.fromEnemy) {
                spatialGrid.queryCircle(p.x, p.y, p.splashRadius) { idx ->
                    val e = enemies[idx]
                    if (e.active && !e.isFinalBoss) {
                        val gx = p.x - e.x
                        val gy = p.y - e.y
                        val gd = sqrt(gx * gx + gy * gy).coerceAtLeast(8f)
                        e.x += (gx / gd) * p.pullStrength * dt
                        e.y += (gy / gd) * p.pullStrength * dt
                    }
                }
            }

            p.x += p.vx * dt
            p.y += p.vy * dt
            if (!p.boomerang) {
                p.rotation = atan2(p.vy, p.vx)
            }

            // Standard bullets & enemy bolts spark against solid houses, trees & rocks!
            if ((p.kind == ProjectileKind.ARROW || p.kind == ProjectileKind.FIREBALL ||
                    p.kind == ProjectileKind.TURRET_SHOT || p.kind == ProjectileKind.ENEMY_BOLT) &&
                terrain.hitsSolidObstacle(p.x, p.y, p.radius * 0.6f)
            ) {
                spawnParticles(p.x, p.y, p.colorHex, 3)
                p.active = false
                continue
            }

            if (p.fromEnemy) {
                val dx = playerX - p.x
                val dy = playerY - p.y
                val rr = p.radius + PLAYER_RADIUS
                if (dx * dx + dy * dy <= rr * rr) {
                    hurtPlayer(p.damage)
                    p.active = false
                }
            } else {
                var hitTriggered = false
                spatialGrid.queryCircle(p.x, p.y, p.radius + 36f) { idx ->
                    if (!p.active || hitTriggered && p.pierceLeft <= 0) return@queryCircle
                    val e = enemies[idx]
                    if (!e.active) return@queryCircle
                    if (idx == p.lastHitEnemyIdx && p.hitCooldown > 0f) return@queryCircle
                    val dx = e.x - p.x
                    val dy = e.y - p.y
                    val rr = p.radius + e.radius
                    if (dx * dx + dy * dy <= rr * rr) {
                        damageEnemy(idx, p.damage, p.isCrit, p.weaponId)
                        p.lastHitEnemyIdx = idx
                        p.hitCooldown = 0.14f
                        hitTriggered = true

                        if (p.splashRadius > 0f && p.kind == ProjectileKind.FIREBALL) {
                            spawnShockwave(p.x, p.y, p.splashRadius, p.colorHex)
                            damageInCircle(p.x, p.y, p.splashRadius, p.damage * 0.72f, p.weaponId)
                            if (p.evolved) {
                                spawnZone(ZoneKind.PLAYER_LAVA, WeaponId.FIREBALL, true, p.x, p.y, p.splashRadius * 0.8f, p.damage * 0.35f, 3.2f, 0xFFFF3838L)
                            }
                        } else if (p.splashRadius > 0f && p.evolved && p.kind != ProjectileKind.VOID_ORB) {
                            spawnShockwave(p.x, p.y, p.splashRadius, p.colorHex)
                        }

                        p.pierceLeft--
                        if (p.pierceLeft <= 0) {
                            p.active = false
                        }
                    }
                }
            }
        }
        activeProjectilesCount = pCount
    }

    private fun updateZones(dt: Float) {
        for (z in zones) {
            if (!z.active) continue
            z.timer -= dt
            z.tickCooldown -= dt

            when (z.kind) {
                ZoneKind.PLAYER_POISON, ZoneKind.PLAYER_LAVA -> {
                    if (z.tickCooldown <= 0f) {
                        z.tickCooldown = 0.38f
                        damageInCircle(z.x, z.y, z.radius, z.damage, z.weaponId)
                    }
                }
                ZoneKind.PLAYER_BLACK_HOLE -> {
                    spatialGrid.queryCircle(z.x, z.y, z.radius * 1.45f) { idx ->
                        val e = enemies[idx]
                        if (e.active && !e.isFinalBoss) {
                            val gx = z.x - e.x
                            val gy = z.y - e.y
                            val gd = sqrt(gx * gx + gy * gy).coerceAtLeast(8f)
                            e.x += (gx / gd) * 260f * dt
                            e.y += (gy / gd) * 260f * dt
                        }
                    }
                    if (z.tickCooldown <= 0f) {
                        z.tickCooldown = 0.3f
                        damageInCircle(z.x, z.y, z.radius, z.damage, z.weaponId)
                    }
                }
                ZoneKind.PLAYER_METEOR_TARGET -> {
                    if (z.timer <= 0f && !z.triggered) {
                        z.triggered = true
                        spawnShockwave(z.x, z.y, z.radius, z.colorHex)
                        spawnParticles(z.x, z.y, z.colorHex, if (z.evolved) 16 else 10)
                        damageInCircle(z.x, z.y, z.radius, z.damage, z.weaponId)
                        triggerScreenShake(if (z.evolved) 7f else 4f)
                        soundEngine.play(SoundEffect.CRIT_HIT)
                    }
                }
                ZoneKind.ENEMY_TELEGRAPH_SLAM, ZoneKind.ENEMY_TELEGRAPH_METEOR -> {
                    if (z.timer <= 0f && !z.triggered) {
                        z.triggered = true
                        spawnShockwave(z.x, z.y, z.radius, 0xFFFF4757L)
                        val dx = playerX - z.x
                        val dy = playerY - z.y
                        if (dx * dx + dy * dy <= z.radius * z.radius) {
                            hurtPlayer(z.damage)
                        }
                        triggerScreenShake(6f)
                    }
                }
                ZoneKind.WORLD_POISON_VENT, ZoneKind.WORLD_LAVA_FISSURE, ZoneKind.WORLD_EMP -> {
                    if (z.timer < z.maxTimer - 1.0f && z.tickCooldown <= 0f) {
                        z.tickCooldown = 0.55f
                        val dx = playerX - z.x
                        val dy = playerY - z.y
                        if (dx * dx + dy * dy <= z.radius * z.radius) {
                            hurtPlayer(z.damage)
                        }
                    }
                }
                ZoneKind.WORLD_BLIZZARD -> {
                    val dx = playerX - z.x
                    val dy = playerY - z.y
                    if (dx * dx + dy * dy <= z.radius * z.radius) {
                        // Gentle frost slow feel via slight pull-back
                        playerX -= inputX * totalMoveSpeed() * 0.35f * dt
                        playerY -= inputY * totalMoveSpeed() * 0.35f * dt
                    }
                }
                ZoneKind.WORLD_VOID_RIFT -> {
                    val dx = z.x - playerX
                    val dy = z.y - playerY
                    val d = sqrt(dx * dx + dy * dy).coerceAtLeast(10f)
                    if (d < z.radius * 1.4f) {
                        playerX += (dx / d) * 65f * dt
                        playerY += (dy / d) * 65f * dt
                    }
                    if (d < z.radius * 0.45f && z.tickCooldown <= 0f) {
                        z.tickCooldown = 0.6f
                        hurtPlayer(z.damage)
                    }
                }
            }

            if (z.timer <= 0f) {
                z.active = false
            }
        }
    }

    private fun updatePickups(dt: Float) {
        val magnetR = totalMagnetRadius()
        val magnetRSq = magnetR * magnetR
        for (g in pickups) {
            if (!g.active) continue
            g.age += dt
            val dx = playerX - g.x
            val dy = playerY - g.y
            val distSq = dx * dx + dy * dy
            val isBigPickup = g.kind == PickupKind.EVOLUTION_CHEST || g.kind == PickupKind.MAJOR_POWER_OFFER
            if (!isBigPickup && distSq <= magnetRSq) {
                g.magnetized = true
            }
            if (g.magnetized) {
                val d = sqrt(distSq).coerceAtLeast(1f)
                val pullSpeed = 480f + g.age * 40f
                g.x += (dx / d) * pullSpeed * dt
                g.y += (dy / d) * pullSpeed * dt
            }
            val collectRad = if (isBigPickup) 40f else 26f
            if (distSq <= collectRad * collectRad) {
                collectPickup(g)
                g.active = false
            }
        }
    }

    private fun collectPickup(g: PooledPickup) {
        when (g.kind) {
            PickupKind.XP_SMALL, PickupKind.XP_MEDIUM, PickupKind.XP_LARGE -> {
                playerXp += g.value * totalXpMultiplier()
                soundEngine.play(SoundEffect.XP_PICKUP)
                // Small XP levels up quietly & banks Offer credits (NEVER pops up or interrupts!)
                while (playerXp >= xpToNext) {
                    playerXp -= xpToNext
                    playerLevel++
                    xpToNext = (26f + playerLevel * 14f + playerLevel * playerLevel * 1.45f)
                    bankOfferCredits(1, reason = null)
                }
            }
            PickupKind.COIN -> {
                awardCoins((g.value * totalCoinMultiplier()).toInt().coerceAtLeast(2))
                soundEngine.play(SoundEffect.XP_PICKUP)
            }
            PickupKind.HEAL_ORB -> {
                healPlayer(playerMaxHp * 0.28f)
                soundEngine.play(SoundEffect.XP_PICKUP)
            }
            PickupKind.MAGNET_ORB -> {
                magnetAllPickups()
                spawnShockwave(playerX, playerY, 260f, 0xFFC084FCL)
                showBanner("MAGNET SURGE!")
                soundEngine.play(SoundEffect.LEVEL_UP)
            }
            PickupKind.EVOLUTION_CHEST -> {
                // Non-blocking Grand Treasure: heals + coins + banks 2 Offers (Evolution card appears at top!)
                healPlayer(playerMaxHp * 0.35f)
                awardCoins(((70 + playerLevel * 6) * totalCoinMultiplier()).toInt().coerceAtLeast(45))
                bankOfferCredits(2, reason = "EVOLUTION CHEST COLLECTED!")
            }
            PickupKind.MAJOR_POWER_OFFER -> {
                // Non-blocking BIG Offer: collects smoothly into Top Offer Bar & Pause Armory!
                healPlayer(playerMaxHp * 0.20f)
                awardCoins((35 * totalCoinMultiplier()).toInt().coerceAtLeast(20))
                bankOfferCredits(1, reason = "BIG POWER OFFER COLLECTED!")
            }
        }
    }

    private fun updateVfx(dt: Float) {
        for (a in lightningArcs) {
            if (!a.active) continue
            a.life -= dt
            if (a.life <= 0f) a.active = false
        }
        for (s in shockwaves) {
            if (!s.active) continue
            s.life -= dt
            val t = 1f - (s.life / s.maxLife).coerceIn(0f, 1f)
            s.currentRadius = s.targetRadius * t
            if (s.life <= 0f) s.active = false
        }
        for (p in particles) {
            if (!p.active) continue
            p.life -= dt
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vx *= 0.94f
            p.vy *= 0.94f
            if (p.life <= 0f) p.active = false
        }
        for (dn in damageNumbers) {
            if (!dn.active) continue
            dn.life -= dt
            dn.y += dn.vy * dt
            if (dn.life <= 0f) dn.active = false
        }
    }

    fun damageEnemy(index: Int, rawDamage: Float, isCrit: Boolean, weaponId: WeaponId?) {
        val e = enemies[index]
        if (!e.active) return
        val frostBonus = if (characterDef.id == com.example.game.data.CharacterId.FROST_MAGE && e.chillTimer > 0f) 1.25f else 1f
        val finalDmg = rawDamage * frostBonus
        e.hp -= finalDmg
        e.hitFlashTimer = 0.1f
        damageWindowAccum += finalDmg

        if (weaponId != null) {
            activeWeapons.firstOrNull { it.weaponId == weaponId }?.let { it.totalDamage += finalDmg }
        }
        if (settings.showDamageNumbers && adaptiveParticleFactor > 0.5f) {
            spawnDamageNumber(e.x, e.y - e.radius, finalDmg.toInt().coerceAtLeast(1), isCrit, false)
        }
        soundEngine.play(if (isCrit) SoundEffect.CRIT_HIT else SoundEffect.HIT_TICK)

        if (e.isStageBigKiller) {
            coopBossDamageDirty = true
        }
        if (e.hp <= 0f) {
            onEnemyKilled(e)
        }
    }

    private fun onEnemyKilled(e: PooledEnemy) {
        e.active = false
        kills++
        sessionEnemyKills[e.defId] = (sessionEnemyKills[e.defId] ?: 0) + 1
        spawnParticles(e.x, e.y, e.colorHex, if (e.isMiniBoss || e.isFinalBoss) 26 else 6)

        // Drops
        val xpKind = when {
            e.xpValue >= 40 -> PickupKind.XP_LARGE
            e.xpValue >= 14 -> PickupKind.XP_MEDIUM
            else -> PickupKind.XP_SMALL
        }
        spawnPickup(xpKind, e.x, e.y, e.xpValue)

        val luck = totalLuck()
        if (Random.nextFloat() < e.coinChance + luck * 0.1f) {
            val coinVal = if (e.isFinalBoss) 90 else if (e.isMiniBoss) 45 else (4 + worldDef.index * 2)
            spawnPickup(PickupKind.COIN, e.x + 14f, e.y - 8f, coinVal)
        }

        if (e.enemyClass == EnemyClass.ELITE || e.isMiniBoss || (e.isFinalBoss && mode == GameMode.BOSS_RUSH)) {
            val hasEvoReady = activeWeapons.any { slot ->
                !slot.evolved && slot.level >= UpgradeGenerator.EVOLUTION_MIN_LEVEL &&
                    (activePassives[GameCatalog.weaponById(slot.weaponId).evolutionPassive] ?: 0) >= 1
            }
            if (hasEvoReady) {
                spawnPickup(PickupKind.EVOLUTION_CHEST, e.x - 12f, e.y + 10f, 1)
            } else {
                spawnPickup(PickupKind.MAJOR_POWER_OFFER, e.x - 12f, e.y + 10f, 1)
            }
        } else if (Random.nextFloat() < 0.015f + luck * 0.008f) {
            spawnPickup(if (Random.nextFloat() < 0.65f) PickupKind.HEAL_ORB else PickupKind.MAGNET_ORB, e.x, e.y, 1)
        }

        if (e.isStageBigKiller) {
            coopBossDamageDirty = true
            destinationDirector.onStageBigKillerKilled(this)
        }
        if (e.isMiniBoss || e.isFinalBoss) {
            bossesDefeated++
            spawnShockwave(e.x, e.y, 180f, 0xFFF5BC42L)
            triggerScreenShake(10f)
            if (e.isFinalBoss && (mode == GameMode.STORY_CAMPAIGN || mode == GameMode.CHALLENGE)) {
                finishRun(victory = true)
            }
        }
    }

    fun hurtPlayer(rawDamage: Float) {
        if (invulnTimer > 0f || isFinished || mode == GameMode.TRAINING) return
        val reduced = (rawDamage - totalArmor()).coerceAtLeast(2f)
        playerHp -= reduced
        invulnTimer = 0.45f
        hurtFlashTimer = 0.25f
        triggerScreenShake(7f)
        soundEngine.play(SoundEffect.PLAYER_HURT)

        if (playerHp <= 0f) {
            if (revivalsLeft > 0) {
                revivalsLeft--
                playerHp = playerMaxHp * 0.65f
                invulnTimer = 2.4f
                spawnShockwave(playerX, playerY, 260f, 0xFFE879F9L)
                damageInCircle(playerX, playerY, 260f, 180f * totalDamageMultiplier(), null)
                showBanner("SECOND EQUATION — REVIVED!")
                soundEngine.play(SoundEffect.EVOLUTION)
            } else {
                playerHp = 0f
                finishRun(victory = false)
            }
        }
    }

    fun healPlayer(amount: Float) {
        val before = playerHp
        playerHp = min(playerMaxHp, playerHp + amount)
        val actual = (playerHp - before).toInt()
        if (actual > 0 && settings.showDamageNumbers) {
            spawnDamageNumber(playerX, playerY - 26f, actual, false, true)
        }
    }

    private fun finishRun(victory: Boolean) {
        isFinished = true
        isVictory = victory
        if (victory) tacticalDirector.onVictory()
        soundEngine.play(if (victory) SoundEffect.VICTORY else SoundEffect.GAME_OVER)
    }

    fun damageInCircle(cx: Float, cy: Float, radius: Float, baseDmg: Float, weaponId: WeaponId?) {
        val rSq = radius * radius
        spatialGrid.queryCircle(cx, cy, radius + 30f) { idx ->
            val e = enemies[idx]
            if (e.active) {
                val dx = e.x - cx
                val dy = e.y - cy
                val lim = radius + e.radius
                if (dx * dx + dy * dy <= max(rSq, lim * lim)) {
                    val (d, c) = rollDamage(baseDmg)
                    damageEnemy(idx, d, c, weaponId)
                }
            }
        }
    }

    fun damageAndChillInCircle(cx: Float, cy: Float, radius: Float, baseDmg: Float, chillSec: Float, weaponId: WeaponId?) {
        spatialGrid.queryCircle(cx, cy, radius + 30f) { idx ->
            val e = enemies[idx]
            if (e.active) {
                val dx = e.x - cx
                val dy = e.y - cy
                val lim = radius + e.radius
                if (dx * dx + dy * dy <= lim * lim) {
                    e.chillTimer = max(e.chillTimer, chillSec)
                    val (d, c) = rollDamage(baseDmg)
                    damageEnemy(idx, d, c, weaponId)
                }
            }
        }
    }

    fun magnetAllPickups() {
        for (g in pickups) {
            if (g.active && g.kind != PickupKind.EVOLUTION_CHEST && g.kind != PickupKind.MAJOR_POWER_OFFER) {
                g.magnetized = true
            }
        }
    }

    fun angleToNearestEnemy(maxRange: Float): Float? {
        val idx = findNearestEnemyIndex(playerX, playerY, maxRange, null)
        if (idx == -1) return null
        val e = enemies[idx]
        return atan2(e.y - playerY, e.x - playerX)
    }

    fun findNearestEnemyIndex(x: Float, y: Float, maxRange: Float, exclude: Set<Int>?): Int {
        var bestIdx = -1
        var bestDistSq = maxRange * maxRange
        spatialGrid.queryCircle(x, y, maxRange) { idx ->
            if (exclude != null && idx in exclude) return@queryCircle
            val e = enemies[idx]
            if (!e.active) return@queryCircle
            val dx = e.x - x
            val dy = e.y - y
            val d2 = dx * dx + dy * dy
            if (d2 < bestDistSq) {
                bestDistSq = d2
                bestIdx = idx
            }
        }
        return bestIdx
    }

    fun findRandomActiveEnemyNearPlayer(maxRange: Float): Int {
        val rSq = maxRange * maxRange
        var candidate = -1
        var seen = 0
        spatialGrid.queryCircle(playerX, playerY, maxRange) { idx ->
            val e = enemies[idx]
            if (e.active) {
                val dx = e.x - playerX
                val dy = e.y - playerY
                if (dx * dx + dy * dy <= rSq) {
                    seen++
                    if (Random.nextInt(seen) == 0) candidate = idx
                }
            }
        }
        return candidate
    }

    // --- Pool Spawners ---
    fun spawnEnemy(def: EnemyDefinition, isMiniBoss: Boolean, isFinalBoss: Boolean, scaleMult: Float) {
        val angle = Random.nextFloat() * 2f * PI.toFloat()
        val dist = if (isMiniBoss || isFinalBoss) 420f else (460f + Random.nextFloat() * 140f)
        spawnEnemyAt(def, playerX + cos(angle) * dist, playerY + sin(angle) * dist, isMiniBoss, isFinalBoss, scaleMult)
        if (isMiniBoss || isFinalBoss) {
            tacticalDirector.onBossSpawned(def.name)
        }
    }

    fun spawnEnemyAtPublic(def: EnemyDefinition, x: Float, y: Float, isMiniBoss: Boolean, isFinalBoss: Boolean, scaleMult: Float) {
        spawnEnemyAt(def, x, y, isMiniBoss, isFinalBoss, scaleMult, isStageBigKiller = false)
    }

    fun spawnStageBigKillerPublic(def: EnemyDefinition, x: Float, y: Float) {
        spawnEnemyAt(def, x, y, isMiniBoss = true, isFinalBoss = false, scaleMult = 1.0f, isStageBigKiller = true)
        soundEngine.play(SoundEffect.BOSS_WARNING)
    }

    private fun spawnEnemyAt(
        def: EnemyDefinition,
        x: Float,
        y: Float,
        isMiniBoss: Boolean,
        isFinalBoss: Boolean,
        scaleMult: Float,
        isStageBigKiller: Boolean = false
    ) {
        val slot = enemies.firstOrNull { !it.active } ?: return
        val cursedHp = if (mode == GameMode.CHALLENGE && challengeModifier == ChallengeModifier.CURSED_HORDES) 1.75f else 1f
        // Fewer, bigger, tougher enemies so every duel feels impactful & rewarding!
        val duelHpBoost = if (isMiniBoss || isFinalBoss) 1.0f else 2.45f
        val duelSizeBoost = if (isMiniBoss || isFinalBoss) 1.0f else 1.28f
        val duelRewardBoost = if (isMiniBoss || isFinalBoss) 1 else 3

        slot.active = true
        slot.defId = def.id
        slot.enemyClass = def.enemyClass
        val rad = (def.radius * duelSizeBoost).coerceAtMost(if (isFinalBoss || isStageBigKiller) 52f else 34f)
        if (!isFinalBoss) {
            terrain.resolveEntityCollision(x, y, rad + 6f, collisionBuf)
            slot.x = collisionBuf[0]
            slot.y = collisionBuf[1]
        } else {
            slot.x = x
            slot.y = y
        }
        slot.vx = 0f
        slot.vy = 0f
        slot.maxHp = def.maxHp * scaleMult * cursedHp * duelHpBoost
        slot.hp = slot.maxHp
        slot.speed = def.speed * (if (isMiniBoss || isFinalBoss) 1f else 1.08f)
        slot.damage = def.damage * (0.90f + scaleMult * 0.26f)
        slot.radius = rad
        slot.xpValue = def.xpValue * duelRewardBoost
        slot.coinChance = (def.coinChance * 2.2f).coerceAtMost(0.85f)
        slot.colorHex = def.colorHex
        slot.trimColorHex = def.trimColorHex
        slot.hitFlashTimer = 0f
        slot.chillTimer = 0f
        slot.burnTimer = 0f
        slot.actionTimer = if (isMiniBoss || isFinalBoss) 1.8f else (1.4f + Random.nextFloat() * 1.4f)
        slot.bossPhase = 0
        slot.bossName = def.name
        slot.isMiniBoss = isMiniBoss
        slot.isFinalBoss = isFinalBoss
        slot.isStageBigKiller = isStageBigKiller
        slot.aiFrameOffset = Random.nextInt(3)
    }

    fun spawnProjectile(
        kind: ProjectileKind,
        weaponId: WeaponId?,
        fromEnemy: Boolean,
        evolved: Boolean,
        x: Float,
        y: Float,
        vx: Float,
        vy: Float,
        radius: Float,
        damage: Float,
        isCrit: Boolean,
        pierce: Int,
        life: Float,
        splashRadius: Float,
        colorHex: Long,
        homingStrength: Float = 0f,
        boomerang: Boolean = false,
        pullStrength: Float = 0f,
        weaponLevel: Int = 1
    ) {
        val p = projectiles.firstOrNull { !it.active } ?: return
        p.active = true
        p.kind = kind
        p.weaponId = weaponId
        p.fromEnemy = fromEnemy
        p.evolved = evolved
        p.x = x
        p.y = y
        p.vx = vx
        p.vy = vy
        p.radius = radius
        p.damage = damage
        p.isCrit = isCrit
        p.pierceLeft = pierce
        p.life = life
        p.maxLife = life
        p.splashRadius = splashRadius
        p.colorHex = colorHex
        p.rotation = atan2(vy, vx)
        p.homingStrength = homingStrength
        p.boomerang = boomerang
        p.returnTimer = 0f
        p.pullStrength = pullStrength
        p.lastHitEnemyIdx = -1
        p.hitCooldown = 0f
        p.weaponLevel = weaponLevel
    }

    fun spawnZone(
        kind: ZoneKind,
        weaponId: WeaponId?,
        evolved: Boolean,
        x: Float,
        y: Float,
        radius: Float,
        damage: Float,
        duration: Float,
        colorHex: Long
    ) {
        val z = zones.firstOrNull { !it.active } ?: return
        z.active = true
        z.kind = kind
        z.weaponId = weaponId
        z.evolved = evolved
        z.x = x
        z.y = y
        z.radius = radius
        z.damage = damage
        z.timer = duration
        z.maxTimer = duration
        z.tickCooldown = 0.05f
        z.colorHex = colorHex
        z.triggered = false
    }

    fun spawnTurret(x: Float, y: Float, evolved: Boolean, damage: Float, range: Float, duration: Float, maxAllowed: Int) {
        val activeCount = turrets.count { it.active }
        val slot = if (activeCount >= maxAllowed) {
            turrets.filter { it.active }.minByOrNull { it.life }
        } else {
            turrets.firstOrNull { !it.active }
        } ?: return
        slot.active = true
        slot.evolved = evolved
        slot.x = x
        slot.y = y
        slot.life = duration
        slot.maxLife = duration
        slot.fireTimer = 0.2f
        slot.damage = damage
        slot.range = range
        slot.angle = 0f
    }

    fun spawnPickup(kind: PickupKind, x: Float, y: Float, value: Int, announce: Boolean = true) {
        val g = pickups.firstOrNull { !it.active } ?: return
        g.active = true
        g.kind = kind
        g.x = x
        g.y = y
        g.value = value
        g.magnetized = false
        g.age = 0f
        if (announce && kind == PickupKind.EVOLUTION_CHEST) {
            tacticalDirector.onChestSpawned()
        } else if (announce && kind == PickupKind.MAJOR_POWER_OFFER) {
            tacticalDirector.onMajorOfferSpawned()
        }
    }

    fun spawnLightningArc(x1: Float, y1: Float, x2: Float, y2: Float, colorHex: Long, thick: Boolean) {
        val arc = lightningArcs.firstOrNull { !it.active } ?: return
        arc.active = true
        arc.x1 = x1
        arc.y1 = y1
        arc.x2 = x2
        arc.y2 = y2
        arc.life = 0.22f
        arc.maxLife = 0.22f
        arc.colorHex = colorHex
        arc.thick = thick
    }

    fun spawnShockwave(x: Float, y: Float, targetRadius: Float, colorHex: Long) {
        val s = shockwaves.firstOrNull { !it.active } ?: return
        s.active = true
        s.x = x
        s.y = y
        s.currentRadius = 8f
        s.targetRadius = targetRadius
        s.life = 0.36f
        s.maxLife = 0.36f
        s.colorHex = colorHex
    }

    fun spawnParticles(x: Float, y: Float, colorHex: Long, count: Int) {
        val quality = GraphicsQuality.entries.firstOrNull { it.name == settings.graphicsQuality } ?: GraphicsQuality.HIGH
        val scaled = (count * quality.particleScale * adaptiveParticleFactor).toInt().coerceAtLeast(1)
        var spawned = 0
        for (p in particles) {
            if (p.active) continue
            val a = Random.nextFloat() * 2f * PI.toFloat()
            val spd = 55f + Random.nextFloat() * 145f
            p.active = true
            p.x = x
            p.y = y
            p.vx = cos(a) * spd
            p.vy = sin(a) * spd
            p.radius = 2.5f + Random.nextFloat() * 3.5f
            p.life = 0.25f + Random.nextFloat() * 0.25f
            p.maxLife = p.life
            p.colorHex = colorHex
            spawned++
            if (spawned >= scaled) break
        }
    }

    private fun spawnDamageNumber(x: Float, y: Float, value: Int, isCrit: Boolean, isHeal: Boolean) {
        val dn = damageNumbers.firstOrNull { !it.active } ?: return
        dn.active = true
        dn.x = x + (Random.nextFloat() - 0.5f) * 18f
        dn.y = y
        dn.vy = if (isCrit) -62f else -42f
        dn.value = value
        dn.isCrit = isCrit
        dn.isHeal = isHeal
        dn.life = if (isCrit) 0.72f else 0.55f
        dn.maxLife = dn.life
    }

    fun triggerScreenShake(amount: Float) {
        if (settings.screenShake) {
            screenShakeAmount = max(screenShakeAmount, amount)
        }
    }

    fun showBanner(text: String) {
        bannerMessage = text
        bannerTimer = 2.8f
    }

    fun snapshotHud(): EngineHudSnapshot {
        val activeBoss = enemies.firstOrNull { it.active && (it.isFinalBoss || it.isMiniBoss) }
        val phaseLabel = activeBoss?.let { b ->
            val def = BestiaryCatalog.getById(b.defId)
            val phaseName = def.bossPhases.getOrNull(b.bossPhase) ?: "Phase ${b.bossPhase + 1}"
            "P${b.bossPhase + 1} · $phaseName"
        }
        val destBearing = if (destinationDirector.isActive) {
            destinationDirector.directionToDestination(playerX, playerY)
        } else null
        val currentBiome = destinationDirector.currentBiome()
        return EngineHudSnapshot(
            hp = playerHp,
            maxHp = playerMaxHp,
            armorRating = totalArmor().toInt(),
            xp = playerXp,
            xpToNext = xpToNext,
            level = playerLevel,
            elapsedSec = elapsedSec,
            targetDurationSec = targetDurationSec,
            kills = kills,
            coins = coinsCollected,
            spendableCoins = spendableCoins(),
            revivalsLeft = revivalsLeft,
            activeBossName = activeBoss?.bossName,
            activeBossHp = activeBoss?.hp ?: 0f,
            activeBossMaxHp = activeBoss?.maxHp ?: 1f,
            activeBossPhaseLabel = phaseLabel,
            specialCooldownLeft = specialCooldownLeft,
            specialCooldownMax = characterDef.specialCooldownSec * totalCooldownMultiplier(),
            specialName = characterDef.specialName,
            slideCooldownLeft = slideCooldownLeft,
            slideCooldownMax = (1.25f * totalCooldownMultiplier()).coerceAtLeast(0.70f),
            isSliding = slideTimer > 0f,
            fastStrikeCooldownLeft = fastStrikeCooldownLeft,
            fastStrikeComboStep = fastStrikeComboStep,
            weapons = activeWeapons.map { slot ->
                val def = GameCatalog.weaponById(slot.weaponId)
                ActiveWeaponHudItem(
                    weaponId = slot.weaponId,
                    name = if (slot.evolved) def.evolvedName else def.name,
                    level = slot.level,
                    evolved = slot.evolved,
                    colorHex = if (slot.evolved) def.evolvedColorHex else def.colorHex
                )
            },
            passives = activePassives.entries.map { (pid, lv) ->
                val def = GameCatalog.passiveById(pid)
                ActivePassiveHudItem(pid, def.name, lv, def.colorHex)
            },
            fps = smoothedFps.toInt(),
            activeEnemiesCount = activeEnemiesCount,
            activeProjectilesCount = activeProjectilesCount,
            recentDps = recentDps,
            bannerMessage = bannerMessage,
            rerollsLeft = rerollsLeft,
            bossRushCount = bossRushIndex,
            cameraZoom = cameraZoom,
            bossActive = activeBoss != null,
            tacticalCallout = tacticalDirector.currentCallout,
            edgePointers = tacticalDirector.edgePointers,
            onboardingStep = tacticalDirector.onboardingStep,
            powerUpBannerTitle = powerUpBannerTitle,
            powerUpBannerDetail = powerUpBannerDetail,
            powerUpBannerColorHex = powerUpColorHex,
            powerUpBannerProgress = if (powerUpAnimMax > 0f) (powerUpAnimTimer / powerUpAnimMax).coerceIn(0f, 1f) else 0f,
            destinationActive = destinationDirector.isActive,
            stageNumber = destinationDirector.stageNumber,
            totalStages = destinationDirector.totalStages,
            stagePhaseName = currentBiome.titleEn,
            stageBiomeNepali = currentBiome.titleNepali,
            stageKillsProgress = destinationDirector.stageKillsProgress(this),
            stageKillsRequired = destinationDirector.requiredKills,
            stageCoinsProgress = destinationDirector.stageCoinsProgress(this),
            stageCoinsRequired = destinationDirector.requiredCoins,
            destinationUnlocked = destinationDirector.isMissionUnlocked(this),
            destinationDistanceMeters = destBearing?.distanceMeters ?: 0,
            destinationAngleRad = destBearing?.angleRad ?: 0f,
            destinationDirectionNepali = destBearing?.directionNepali ?: "यता जा!",
            destinationDirectionShort = destBearing?.directionShort ?: "→",
            destinationCaptureProgress = destinationDirector.captureProgress,
            insideDestination = destinationDirector.insideDestination,
            stageClearTitle = destinationDirector.stageClearTitle,
            stageClearSubtitle = destinationDirector.stageClearSubtitle,
            stageClearProgress = if (destinationDirector.stageClearAnimMax > 0f) {
                (destinationDirector.stageClearAnimTimer / destinationDirector.stageClearAnimMax).coerceIn(0f, 1f)
            } else 0f,
            pendingRoundClear = destinationDirector.pendingRoundClear,
            isMajorOfferModal = isMajorOfferModal,
            bankedOffersCount = bankedOffersCount,
            liveOfferChoices = liveOfferChoices,
            armoryOpen = awaitingLevelUp,
            coinShopHpCost = coinShopHpCost(),
            coinShopArmorCost = coinShopArmorCost(),
            coinShopWeaponCost = coinShopWeaponCost(),
            turboSpeedLeft = turboSpeedTimer,
            turboSpeedMax = turboSpeedMax,
            turboCooldownLeft = turboCooldownLeft,
            turboCooldownMax = (turboCooldownMax * totalCooldownMultiplier()).coerceAtLeast(4.2f),
            threatPowerTier = threatPowerTier(),
            coopActive = coopActive,
            coopRoomCode = coopRoomCode,
            coopMyName = coopMyName,
            coopPartnerName = coopPartnerName,
            coopPartnerKills = coopPartnerKills,
            coopPartnerHp = coopPartnerHp,
            coopPartnerMaxHp = coopPartnerMaxHp,
            stageBigKillerName = destinationDirector.stageBigKillerName,
            stageBigKillerDefeated = destinationDirector.stageBigKillerDefeated,
            clanArmyCount = clanArmy.activeUnitCount,
            clanArmyMax = ClanArmySystem.MAX_ALLIES,
            clanRankTitle = clanArmy.clanRankTitle(destinationDirector.stageNumber),
            nextAllyCost = clanArmy.nextRecommendedKind(spendableCoins()).coinCost,
            nextAllyLabel = clanArmy.nextRecommendedKind(spendableCoins()).shortLabel,
            armorShotCooldownLeft = clanArmy.armorShotCooldownLeft,
            missileLaunchCooldownLeft = clanArmy.missileLaunchCooldownLeft,
            activeArmorName = equippedArmorDef.name,
            activeArmorColorHex = equippedArmorDef.colorHex,
            gateDoorOpenFraction = destinationDirector.doorOpenFraction
        )
    }

    fun buildRunSummary(newlyUnlockedWorld: String?): RunSummary {
        val breakdown = activeWeapons.map { slot ->
            val def = GameCatalog.weaponById(slot.weaponId)
            WeaponDamageStat(
                weaponId = slot.weaponId,
                displayName = if (slot.evolved) def.evolvedName else def.name,
                level = slot.level,
                evolved = slot.evolved,
                totalDamage = slot.totalDamage,
                colorHex = if (slot.evolved) def.evolvedColorHex else def.colorHex
            )
        }.sortedByDescending { it.totalDamage }

        val victoryBonus = if (isVictory && mode != GameMode.TRAINING) (120 * worldDef.index * mode.coinMultiplier).toInt() else 0
        val totalCoins = if (mode == GameMode.TRAINING) 0 else (coinsCollected + victoryBonus + kills / 5)

        return RunSummary(
            victory = isVictory,
            modeName = mode.displayName,
            worldName = worldDef.name,
            characterName = characterDef.name,
            durationSec = elapsedSec,
            kills = kills,
            levelReached = playerLevel,
            coinsEarned = totalCoins,
            bossesDefeated = bossesDefeated,
            weaponBreakdown = breakdown,
            newlyUnlockedWorld = newlyUnlockedWorld,
            newlyDiscoveredEvolutions = newlyDiscoveredEvolutions.toList()
        )
    }

    fun toSavedActiveRun(): SavedActiveRun = SavedActiveRun(
        modeName = mode.name,
        worldId = worldDef.id.name,
        characterId = characterDef.id.name,
        paceName = pace.name,
        challengeModifier = challengeModifier?.name,
        elapsedSec = elapsedSec,
        targetDurationSec = targetDurationSec,
        playerX = playerX,
        playerY = playerY,
        playerHp = playerHp,
        playerMaxHp = playerMaxHp,
        playerXp = playerXp,
        xpToNext = xpToNext,
        playerLevel = playerLevel,
        kills = kills,
        coinsCollected = coinsCollected,
        revivalsLeft = revivalsLeft,
        miniBossSpawned = miniBossSpawned,
        finalBossSpawned = finalBossSpawned,
        bossRushIndex = bossRushIndex,
        weapons = activeWeapons.map { SavedWeaponSlot(it.weaponId.name, it.level, it.evolved, it.totalDamage) },
        passives = activePassives.mapKeys { it.key.name },
        rerollsLeft = rerollsLeft
    )

    fun restoreFromSavedRun(saved: SavedActiveRun) {
        elapsedSec = saved.elapsedSec
        targetDurationSec = saved.targetDurationSec
        playerX = saved.playerX
        playerY = saved.playerY
        playerMaxHp = saved.playerMaxHp
        playerHp = saved.playerHp.coerceAtLeast(10f)
        playerXp = saved.playerXp
        xpToNext = saved.xpToNext
        playerLevel = saved.playerLevel
        kills = saved.kills
        coinsCollected = saved.coinsCollected
        revivalsLeft = saved.revivalsLeft
        miniBossSpawned = saved.miniBossSpawned
        finalBossSpawned = saved.finalBossSpawned
        bossRushIndex = saved.bossRushIndex
        rerollsLeft = saved.rerollsLeft
        activeWeapons.clear()
        for (ws in saved.weapons) {
            runCatching { WeaponId.valueOf(ws.weaponId) }.getOrNull()?.let { wid ->
                activeWeapons += ActiveWeaponState(wid, ws.level, ws.evolved, 0.25f, ws.totalDamage)
            }
        }
        if (activeWeapons.isEmpty()) {
            activeWeapons += ActiveWeaponState(characterDef.startingWeapon, 1)
        }
        activePassives.clear()
        for ((k, v) in saved.passives) {
            runCatching { PassiveId.valueOf(k) }.getOrNull()?.let { pid ->
                activePassives[pid] = v
            }
        }
        destinationDirector.startFirstStage(this)
        showBanner("RUN RESUMED — REACH STAGE DESTINATION!")
    }

    companion object {
        const val MAX_ENEMIES = 500
        const val MAX_PROJECTILES = 600
        const val MAX_PICKUPS = 400
        const val MAX_ZONES = 80
        const val MAX_TURRETS = 12
        const val MAX_LIGHTNING = 48
        const val MAX_SHOCKWAVES = 36
        const val MAX_PARTICLES = 360
        const val MAX_DAMAGE_NUMS = 140
        const val PLAYER_RADIUS = 16f
    }
}
