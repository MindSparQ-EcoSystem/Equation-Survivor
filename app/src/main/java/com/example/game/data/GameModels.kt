package com.example.game.data

import com.squareup.moshi.JsonClass

enum class GameMode(
    val displayName: String,
    val subtitle: String,
    val coinMultiplier: Float
) {
    STORY_CAMPAIGN("Story Campaign", "Conquer worlds, mini-bosses & final guardians", 1.0f),
    SURVIVAL("Survival Mode", "Outlast relentless timed waves to extraction", 1.15f),
    ENDLESS("Endless Mode", "Infinite escalating waves & high-score chase", 1.3f),
    BOSS_RUSH("Boss Rush", "Back-to-back multi-phase boss gauntlets", 1.5f),
    CHALLENGE("Challenge Mode", "Extreme mutators with 2x coin rewards", 2.0f),
    TRAINING("Training Mode", "Sandbox weapons, evolutions & live DPS meter", 0.0f)
}

enum class RunPace(
    val displayName: String,
    val durationScale: Float,
    val hint: String
) {
    QUICK("Quick (3–5m)", 0.25f, "Fast-paced mobile sessions"),
    STANDARD("Standard (8–12m)", 0.55f, "Balanced escalation & evolutions"),
    CLASSIC("Classic (15–35m)", 1.0f, "Full-length endurance campaign")
}

enum class ChallengeModifier(
    val displayName: String,
    val description: String
) {
    SWARM_FRENZY("Swarm Frenzy", "+60% enemy spawn rate & speed"),
    GLASS_CANNON("Glass Cannon", "50% max HP, +80% weapon damage"),
    CURSED_HORDES("Cursed Hordes", "Enemies have +75% HP & drop 2x XP"),
    IRON_WILL("Iron Will", "No passive HP regeneration; heal via chests only")
}

enum class WorldId {
    FORGOTTEN_FOREST,
    INFERNO_WASTELAND,
    FROZEN_ABYSS,
    CYBERNETIC_RUINS,
    VOID_DIMENSION
}

enum class HazardType {
    POISON_SPORES,
    LAVA_FISSURES,
    BLIZZARD_CHILL,
    EMP_PULSE,
    VOID_RIFT
}

data class WorldDefinition(
    val id: WorldId,
    val index: Int,
    val name: String,
    val difficultyLabel: String,
    val baseDurationMinutes: Int,
    val description: String,
    val hazardType: HazardType,
    val hazardName: String,
    val unlockCost: Int,
    val rewardWeaponId: WeaponId,
    val miniBossId: String,
    val finalBossId: String,
    val enemyIds: List<String>,
    val groundColorHex: Long,
    val gridColorHex: Long,
    val accentColorHex: Long,
    val ambientColorHex: Long,
    val difficultyMultiplier: Float
)

enum class CharacterId {
    RANGER,
    PYROMANCER,
    SHADOW_KNIGHT,
    CYBER_HUNTER,
    FROST_MAGE,
    ENGINEER,
    VOID_WALKER,
    ETERNAL_ONE
}

data class CharacterDefinition(
    val id: CharacterId,
    val name: String,
    val roleTitle: String,
    val description: String,
    val startingWeapon: WeaponId,
    val specialName: String,
    val specialDescription: String,
    val specialCooldownSec: Float,
    val baseHp: Float,
    val baseSpeed: Float,
    val damageBonus: Float,
    val critChance: Float,
    val armor: Float,
    val cooldownReduction: Float,
    val luck: Float,
    val unlockCost: Int,
    val primaryColorHex: Long,
    val accentColorHex: Long
)

enum class WeaponId {
    FIREBALL,
    LIGHTNING,
    ICE_NOVA,
    MAGIC_ORB,
    ARROW_STORM,
    PLASMA_CANNON,
    SHADOW_BLADE,
    POISON_CLOUD,
    AUTO_TURRET,
    HOLY_CROSS,
    VOID_ORB,
    METEOR_STRIKE
}

data class WeaponDefinition(
    val id: WeaponId,
    val name: String,
    val evolvedName: String,
    val evolutionPassive: PassiveId,
    val tag: String,
    val description: String,
    val evolvedDescription: String,
    val baseDamage: Float,
    val baseCooldown: Float,
    val baseArea: Float,
    val baseSpeed: Float,
    val baseProjectiles: Int,
    val colorHex: Long,
    val evolvedColorHex: Long
)

enum class PassiveId {
    POWER,
    SWIFT,
    VITALITY,
    ARMOR,
    MAGNET,
    LUCK,
    HASTE,
    GREED,
    REGENERATION,
    CRITICAL,
    AREA,
    MOVEMENT
}

data class PassiveDefinition(
    val id: PassiveId,
    val name: String,
    val effectSummary: String,
    val perLevelText: String,
    val maxLevel: Int = 10,
    val colorHex: Long
)

enum class EnemyClass(val label: String) {
    SWARM("Swarm"),
    CHASER("Chaser"),
    TANK("Tank"),
    RANGED("Ranged"),
    EXPLODER("Exploder"),
    SUMMONER("Summoner"),
    ELITE("Elite"),
    MINI_BOSS("Mini-Boss"),
    FINAL_BOSS("Final Boss")
}

data class EnemyDefinition(
    val id: String,
    val name: String,
    val worldId: WorldId,
    val enemyClass: EnemyClass,
    val maxHp: Float,
    val speed: Float,
    val damage: Float,
    val radius: Float,
    val xpValue: Int,
    val coinChance: Float,
    val colorHex: Long,
    val trimColorHex: Long,
    val lore: String,
    val bossPhases: List<String> = emptyList()
)

enum class PermanentUpgradeId {
    MIGHT,
    VITALITY,
    ARMOR,
    SWIFTNESS,
    HASTE,
    MAGNET,
    CRITICAL,
    AREA,
    GREED,
    GROWTH,
    LUCK,
    REVIVAL
}

data class PermanentUpgradeDefinition(
    val id: PermanentUpgradeId,
    val name: String,
    val description: String,
    val maxRank: Int,
    val baseCost: Int,
    val costStep: Int,
    val bonusPerRankLabel: String,
    val colorHex: Long
)

enum class ArmorId {
    CLOTH_DAURA,
    PAHADI_LEATHER,
    GURKHA_IRON,
    HIMALAYAN_GOLD,
    VAJRA_DIVINE
}

data class ArmorDefinition(
    val id: ArmorId,
    val name: String,
    val subtitleNepali: String,
    val cost: Int,
    val bonusMaxHp: Float,
    val bonusArmor: Float,
    val bonusDamagePct: Float,
    val bonusSpeedPct: Float,
    val colorHex: Long
)

data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val targetValue: Int,
    val metricKey: String
)

enum class GraphicsQuality(val label: String, val particleScale: Float) {
    LOW("Low", 0.35f),
    MEDIUM("Medium", 0.7f),
    HIGH("High", 1.0f)
}

enum class JoystickStyle(val label: String) {
    FLOATING("Floating Touch"),
    FIXED("Fixed Bottom-Left")
}

enum class VoiceLanguage(
    val shortLabel: String,
    val displayLabel: String,
    val ttsStyleInstruction: String
) {
    BILINGUAL("नेपाली+EN", "Nepali + English", "energetic, warm natural Nepali-English bilingual human voice"),
    NEPALI("नेपाली", "नेपाली (Nepali)", "clear, warm, natural pure Nepali human voice"),
    ENGLISH("English", "English", "clear, crisp, energetic natural English gaming coach voice"),
    HINDI("हिन्दी", "हिन्दी (Hindi)", "clear, warm, energetic natural Hindi human voice");

    companion object {
        fun fromName(raw: String?): VoiceLanguage =
            entries.firstOrNull { it.name == raw } ?: BILINGUAL
    }
}

@JsonClass(generateAdapter = true)
data class GameSettings(
    val musicVolume: Float = 0.72f,
    val sfxVolume: Float = 0.94f,
    val voiceCoachEnabled: Boolean = true,
    val voiceCoachVolume: Float = 0.98f,
    val voiceLanguage: String = VoiceLanguage.BILINGUAL.name,
    val showTacticalGuidance: Boolean = true,
    val graphicsQuality: String = GraphicsQuality.HIGH.name,
    val adaptivePerformance: Boolean = true,
    val showDamageNumbers: Boolean = true,
    val screenShake: Boolean = true,
    val showFpsTelemetry: Boolean = false,
    val showMinimap: Boolean = true,
    val joystickStyle: String = JoystickStyle.FLOATING.name
)

@JsonClass(generateAdapter = true)
data class LocalRunRecord(
    val id: String,
    val timestampMs: Long,
    val modeName: String,
    val worldId: String,
    val characterId: String,
    val victory: Boolean,
    val durationSec: Float,
    val kills: Int,
    val levelReached: Int,
    val coinsEarned: Int
)

@JsonClass(generateAdapter = true)
data class SavedWeaponSlot(
    val weaponId: String,
    val level: Int,
    val evolved: Boolean,
    val totalDamage: Float
)

@JsonClass(generateAdapter = true)
data class SavedActiveRun(
    val modeName: String,
    val worldId: String,
    val characterId: String,
    val paceName: String,
    val challengeModifier: String?,
    val elapsedSec: Float,
    val targetDurationSec: Float,
    val playerX: Float,
    val playerY: Float,
    val playerHp: Float,
    val playerMaxHp: Float,
    val playerXp: Float,
    val xpToNext: Float,
    val playerLevel: Int,
    val kills: Int,
    val coinsCollected: Int,
    val revivalsLeft: Int,
    val miniBossSpawned: Boolean,
    val finalBossSpawned: Boolean,
    val bossRushIndex: Int,
    val weapons: List<SavedWeaponSlot>,
    val passives: Map<String, Int>,
    val rerollsLeft: Int
)

@JsonClass(generateAdapter = true)
data class PlayerProfile(
    val saveVersion: Int = 1,
    val playerId: String = "local_survivor_001",
    val totalCoins: Int = 250,
    val selectedCharacter: String = CharacterId.RANGER.name,
    val selectedWorld: String = WorldId.FORGOTTEN_FOREST.name,
    val selectedMode: String = GameMode.STORY_CAMPAIGN.name,
    val selectedPace: String = RunPace.QUICK.name,
    val unlockedCharacters: List<String> = listOf(CharacterId.RANGER.name, CharacterId.PYROMANCER.name),
    val unlockedWorlds: List<String> = listOf(WorldId.FORGOTTEN_FOREST.name),
    val unlockedWeapons: List<String> = listOf(
        WeaponId.ARROW_STORM.name,
        WeaponId.FIREBALL.name,
        WeaponId.LIGHTNING.name,
        WeaponId.MAGIC_ORB.name,
        WeaponId.SHADOW_BLADE.name,
        WeaponId.POISON_CLOUD.name,
        WeaponId.HOLY_CROSS.name
    ),
    val discoveredEvolutions: List<String> = emptyList(),
    val permanentUpgrades: Map<String, Int> = emptyMap(),
    val ownedArmors: List<String> = listOf(ArmorId.CLOTH_DAURA.name),
    val equippedArmor: String = ArmorId.CLOTH_DAURA.name,
    val enemyKillsById: Map<String, Int> = emptyMap(),
    val totalKills: Int = 0,
    val totalRuns: Int = 0,
    val totalVictories: Int = 0,
    val totalBossesDefeated: Int = 0,
    val highestLevelReached: Int = 1,
    val longestSurvivalSec: Int = 0,
    val completedOnboarding: Boolean = false,
    val claimedAchievements: List<String> = emptyList(),
    val bestRecords: List<LocalRunRecord> = emptyList(),
    val settings: GameSettings = GameSettings()
)
