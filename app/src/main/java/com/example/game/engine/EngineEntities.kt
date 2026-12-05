package com.example.game.engine

import com.example.game.data.EnemyClass
import com.example.game.data.WeaponId

enum class ProjectileKind {
    ARROW,
    FIREBALL,
    PLASMA_BEAM,
    SHADOW_BLADE,
    HOLY_CROSS,
    VOID_ORB,
    TURRET_SHOT,
    ENEMY_BOLT
}

enum class PickupKind {
    XP_SMALL,
    XP_MEDIUM,
    XP_LARGE,
    COIN,
    HEAL_ORB,
    MAGNET_ORB,
    EVOLUTION_CHEST,
    MAJOR_POWER_OFFER
}

enum class ZoneKind {
    PLAYER_POISON,
    PLAYER_LAVA,
    PLAYER_BLACK_HOLE,
    PLAYER_METEOR_TARGET,
    ENEMY_TELEGRAPH_SLAM,
    ENEMY_TELEGRAPH_METEOR,
    WORLD_POISON_VENT,
    WORLD_LAVA_FISSURE,
    WORLD_BLIZZARD,
    WORLD_EMP,
    WORLD_VOID_RIFT
}

class PooledEnemy {
    var active = false
    var defId = ""
    var enemyClass = EnemyClass.SWARM
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var hp = 10f
    var maxHp = 10f
    var speed = 80f
    var damage = 5f
    var radius = 14f
    var xpValue = 5
    var coinChance = 0.1f
    var colorHex = 0xFF4ADE80L
    var trimColorHex = 0xFF14532DL
    var hitFlashTimer = 0f
    var chillTimer = 0f
    var burnTimer = 0f
    var actionTimer = 0f
    var bossPhase = 0
    var bossName = ""
    var isMiniBoss = false
    var isFinalBoss = false
    var isStageBigKiller = false
    var aiFrameOffset = 0
}

class PooledProjectile {
    var active = false
    var kind = ProjectileKind.ARROW
    var weaponId: WeaponId? = null
    var fromEnemy = false
    var evolved = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var radius = 8f
    var damage = 15f
    var isCrit = false
    var pierceLeft = 1
    var life = 2f
    var maxLife = 2f
    var splashRadius = 0f
    var colorHex = 0xFF38E8FFL
    var rotation = 0f
    var homingStrength = 0f
    var boomerang = false
    var returnTimer = 0f
    var pullStrength = 0f
    var lastHitEnemyIdx = -1
    var hitCooldown = 0f
    var weaponLevel = 1
}

class PooledPickup {
    var active = false
    var kind = PickupKind.XP_SMALL
    var x = 0f
    var y = 0f
    var value = 5
    var magnetized = false
    var age = 0f
}

class PooledZone {
    var active = false
    var kind = ZoneKind.PLAYER_POISON
    var weaponId: WeaponId? = null
    var evolved = false
    var x = 0f
    var y = 0f
    var radius = 70f
    var damage = 10f
    var timer = 3f
    var maxTimer = 3f
    var tickCooldown = 0f
    var colorHex = 0xFF4ADE80L
    var triggered = false
}

class PooledTurret {
    var active = false
    var evolved = false
    var x = 0f
    var y = 0f
    var life = 14f
    var maxLife = 14f
    var fireTimer = 0f
    var damage = 18f
    var range = 260f
    var angle = 0f
}

class PooledLightningArc {
    var active = false
    var x1 = 0f
    var y1 = 0f
    var x2 = 0f
    var y2 = 0f
    var life = 0.22f
    var maxLife = 0.22f
    var colorHex = 0xFF38E8FFL
    var thick = false
}

class PooledShockwave {
    var active = false
    var x = 0f
    var y = 0f
    var currentRadius = 10f
    var targetRadius = 120f
    var life = 0.35f
    var maxLife = 0.35f
    var colorHex = 0xFF60A5FAL
}

class PooledParticle {
    var active = false
    var x = 0f
    var y = 0f
    var vx = 0f
    var vy = 0f
    var radius = 3.5f
    var life = 0.4f
    var maxLife = 0.4f
    var colorHex = 0xFFF5BC42L
}

class PooledDamageNumber {
    var active = false
    var x = 0f
    var y = 0f
    var vy = -45f
    var value = 0
    var isCrit = false
    var isHeal = false
    var life = 0.65f
    var maxLife = 0.65f
}

data class ActiveWeaponState(
    val weaponId: WeaponId,
    var level: Int = 1,
    var evolved: Boolean = false,
    var cooldownTimer: Float = 0.2f,
    var totalDamage: Float = 0f
)

data class RunSummary(
    val victory: Boolean,
    val modeName: String,
    val worldName: String,
    val characterName: String,
    val durationSec: Float,
    val kills: Int,
    val levelReached: Int,
    val coinsEarned: Int,
    val bossesDefeated: Int,
    val weaponBreakdown: List<WeaponDamageStat>,
    val newlyUnlockedWorld: String?,
    val newlyDiscoveredEvolutions: List<String>
)

data class WeaponDamageStat(
    val weaponId: WeaponId,
    val displayName: String,
    val level: Int,
    val evolved: Boolean,
    val totalDamage: Float,
    val colorHex: Long
)

data class ChestReward(
    val title: String,
    val subtitle: String,
    val isEvolution: Boolean,
    val evolvedWeaponId: WeaponId?,
    val bonusCoins: Int,
    val healAmount: Float
)

data class RoundClearedSummary(
    val clearedStage: Int,
    val clearedBiomeTitle: String,
    val clearedBiomeNepali: String,
    val nextStage: Int,
    val nextBiomeTitle: String,
    val nextBiomeNepali: String,
    val stageKills: Int,
    val requiredKills: Int,
    val stageCoins: Int,
    val requiredCoins: Int,
    val stageBonusCoins: Int,
    val isFinalBossNext: Boolean
)

data class EngineHudSnapshot(
    val hp: Float = 100f,
    val maxHp: Float = 100f,
    val armorRating: Int = 0,
    val xp: Float = 0f,
    val xpToNext: Float = 20f,
    val level: Int = 1,
    val elapsedSec: Float = 0f,
    val targetDurationSec: Float = 180f,
    val kills: Int = 0,
    val coins: Int = 0,
    val spendableCoins: Int = 0,
    val revivalsLeft: Int = 0,
    val activeBossName: String? = null,
    val activeBossHp: Float = 0f,
    val activeBossMaxHp: Float = 1f,
    val activeBossPhaseLabel: String? = null,
    val specialCooldownLeft: Float = 0f,
    val specialCooldownMax: Float = 7f,
    val specialName: String = "Special",
    val slideCooldownLeft: Float = 0f,
    val slideCooldownMax: Float = 2.0f,
    val isSliding: Boolean = false,
    val fastStrikeCooldownLeft: Float = 0f,
    val fastStrikeComboStep: Int = 0,
    val weapons: List<ActiveWeaponHudItem> = emptyList(),
    val passives: List<ActivePassiveHudItem> = emptyList(),
    val fps: Int = 60,
    val activeEnemiesCount: Int = 0,
    val activeProjectilesCount: Int = 0,
    val recentDps: Int = 0,
    val bannerMessage: String? = null,
    val rerollsLeft: Int = 2,
    val bossRushCount: Int = 0,
    val cameraZoom: Float = 1.65f,
    val bossActive: Boolean = false,
    val tacticalCallout: TacticalCallout? = null,
    val edgePointers: List<EdgePointer> = emptyList(),
    val onboardingStep: OnboardingStep = OnboardingStep.DONE,
    val powerUpBannerTitle: String? = null,
    val powerUpBannerDetail: String? = null,
    val powerUpBannerColorHex: Long = 0xFFF5BC42L,
    val powerUpBannerProgress: Float = 0f,
    // Destination Expedition Stage, Mission Requirements & Biome Guidance
    val destinationActive: Boolean = false,
    val stageNumber: Int = 1,
    val totalStages: Int = 5,
    val stagePhaseName: String = "CITY ALLEYS",
    val stageBiomeNepali: String = "शहरको गल्ली र घरहरू",
    val stageKillsProgress: Int = 0,
    val stageKillsRequired: Int = 6,
    val stageCoinsProgress: Int = 0,
    val stageCoinsRequired: Int = 30,
    val destinationUnlocked: Boolean = false,
    val destinationDistanceMeters: Int = 0,
    val destinationAngleRad: Float = 0f,
    val destinationDirectionNepali: String = "यता जा!",
    val destinationDirectionShort: String = "→",
    val destinationCaptureProgress: Float = 0f,
    val insideDestination: Boolean = false,
    val stageClearTitle: String? = null,
    val stageClearSubtitle: String? = null,
    val stageClearProgress: Float = 0f,
    val pendingRoundClear: RoundClearedSummary? = null,
    val isMajorOfferModal: Boolean = false,
    // Non-blocking Live Offer Dock + Pause Armory + Turbo Speed Boost + In-Run Coin Shop Costs
    val bankedOffersCount: Int = 0,
    val liveOfferChoices: List<UpgradeChoice> = emptyList(),
    val armoryOpen: Boolean = false,
    val coinShopHpCost: Int = 45,
    val coinShopArmorCost: Int = 55,
    val coinShopWeaponCost: Int = 70,
    val turboSpeedLeft: Float = 0f,
    val turboSpeedMax: Float = 4.0f,
    val turboCooldownLeft: Float = 0f,
    val turboCooldownMax: Float = 6.2f,
    val threatPowerTier: Int = 1,
    // 2-Player Co-op & Every-Stage Big Killer Boss HUD fields
    val coopActive: Boolean = false,
    val coopRoomCode: String = "",
    val coopMyName: String = "तिमी",
    val coopPartnerName: String = "साथी",
    val coopPartnerKills: Int = 0,
    val coopPartnerHp: Float = 0f,
    val coopPartnerMaxHp: Float = 1f,
    val stageBigKillerName: String = "",
    val stageBigKillerDefeated: Boolean = false,
    // Clan Army Squad, Castle Gate Door & Active Armor/Missile Launch HUD fields
    val clanArmyCount: Int = 0,
    val clanArmyMax: Int = ClanArmySystem.MAX_ALLIES,
    val clanRankTitle: String = "RECRUIT",
    val nextAllyCost: Int = AllyKind.CLONE_WARRIOR.coinCost,
    val nextAllyLabel: String = AllyKind.CLONE_WARRIOR.shortLabel,
    val armorShotCooldownLeft: Float = 0f,
    val missileLaunchCooldownLeft: Float = 0f,
    val activeArmorName: String = "Cloth Daura",
    val activeArmorColorHex: Long = 0xFF38E8FFL,
    val gateDoorOpenFraction: Float = 0f
)

data class ActiveWeaponHudItem(
    val weaponId: WeaponId,
    val name: String,
    val level: Int,
    val evolved: Boolean,
    val colorHex: Long
)

data class ActivePassiveHudItem(
    val passiveId: com.example.game.data.PassiveId,
    val name: String,
    val level: Int,
    val colorHex: Long
)
