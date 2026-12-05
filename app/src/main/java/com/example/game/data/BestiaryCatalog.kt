package com.example.game.data

object BestiaryCatalog {

    val enemies: List<EnemyDefinition> = listOf(
        // WORLD 1: THE FORGOTTEN FOREST (5 Enemies)
        EnemyDefinition("wolf_corrupted", "Corrupted Wolf", WorldId.FORGOTTEN_FOREST, EnemyClass.CHASER, 28f, 126f, 8f, 15f, 6, 0.14f, 0xFF4ADE80, 0xFF14532D, "Fast pack-hunter twisted by forest blight."),
        EnemyDefinition("root_infected", "Infected Root", WorldId.FORGOTTEN_FOREST, EnemyClass.SWARM, 20f, 82f, 6f, 13f, 4, 0.08f, 0xFF84CC16, 0xFF365314, "Writhing tendril emerging in dense carpets."),
        EnemyDefinition("bat_shadow", "Shadow Bat", WorldId.FORGOTTEN_FOREST, EnemyClass.SWARM, 16f, 148f, 5f, 11f, 4, 0.10f, 0xFF818CF8, 0xFF312E81, "Erratic swooping flyer that closes gaps fast."),
        EnemyDefinition("spore_spitter", "Spore Spitter", WorldId.FORGOTTEN_FOREST, EnemyClass.RANGED, 34f, 75f, 9f, 16f, 8, 0.16f, 0xFF2DD4BF, 0xFF134E4A, "Launches toxic orb projectiles from mid-range."),
        EnemyDefinition("bramble_hulk", "Bramble Hulk", WorldId.FORGOTTEN_FOREST, EnemyClass.TANK, 95f, 66f, 14f, 22f, 14, 0.25f, 0xFF15803D, 0xFFA3E635, "Armored mossy colossus with high resilience."),

        // WORLD 2: INFERNO WASTELAND (5 Enemies)
        EnemyDefinition("imp_fire", "Fire Imp", WorldId.INFERNO_WASTELAND, EnemyClass.SWARM, 26f, 150f, 9f, 12f, 6, 0.12f, 0xFFFB923C, 0xFF7C2D12, "Cackling ember demon attacking in swarms."),
        EnemyDefinition("golem_lava", "Lava Golem", WorldId.INFERNO_WASTELAND, EnemyClass.TANK, 145f, 64f, 18f, 24f, 18, 0.28f, 0xFFDC2626, 0xFFFDE047, "Molten core encased in cracked basalt rock."),
        EnemyDefinition("beast_magma", "Magma Beast", WorldId.INFERNO_WASTELAND, EnemyClass.CHASER, 64f, 134f, 14f, 18f, 11, 0.18f, 0xFFEA580C, 0xFFF97316, "Relentless volcanic hound leaving scorched tracks."),
        EnemyDefinition("cinder_bomber", "Cinder Bomber", WorldId.INFERNO_WASTELAND, EnemyClass.EXPLODER, 42f, 138f, 24f, 16f, 10, 0.20f, 0xFFFACC15, 0xFFEF4444, "Volatile husk that detonates near the survivor."),
        EnemyDefinition("ash_summoner", "Ash Summoner", WorldId.INFERNO_WASTELAND, EnemyClass.SUMMONER, 78f, 72f, 12f, 18f, 15, 0.26f, 0xFFF43F5E, 0xFF4C0519, "Channels cinder rifts to summon extra Fire Imps."),

        // WORLD 3: FROZEN ABYSS (5 Enemies)
        EnemyDefinition("wraith_ice", "Ice Wraith", WorldId.FROZEN_ABYSS, EnemyClass.CHASER, 58f, 144f, 15f, 16f, 12, 0.18f, 0xFF38BDF8, 0xFFE0F2FE, "Gliding specter phasing effortlessly across frost."),
        EnemyDefinition("spider_frost", "Frost Spider", WorldId.FROZEN_ABYSS, EnemyClass.SWARM, 38f, 156f, 11f, 13f, 8, 0.14f, 0xFF60A5FA, 0xFF1E3A8A, "Skittering crystalline arachnid in vast broods."),
        EnemyDefinition("knight_frozen", "Frozen Knight", WorldId.FROZEN_ABYSS, EnemyClass.TANK, 195f, 74f, 22f, 23f, 22, 0.30f, 0xFF2563EB, 0xFFBAE6FD, "Ancient permafrost sentinel marching relentlessly."),
        EnemyDefinition("cryo_shard", "Cryo Shard", WorldId.FROZEN_ABYSS, EnemyClass.RANGED, 66f, 84f, 16f, 15f, 13, 0.22f, 0xFF7DD3FC, 0xFF0284C7, "Floating prism firing razor-sharp icicles."),
        EnemyDefinition("glacial_weaver", "Glacial Weaver", WorldId.FROZEN_ABYSS, EnemyClass.ELITE, 220f, 92f, 20f, 22f, 28, 0.45f, 0xFF818CF8, 0xFF38E8FF, "Frost-channeling elite dropping high-value chests."),

        // WORLD 4: CYBERNETIC RUINS (5 Enemies)
        EnemyDefinition("drone_recon", "Recon Drone", WorldId.CYBERNETIC_RUINS, EnemyClass.SWARM, 52f, 165f, 14f, 13f, 11, 0.18f, 0xFF22D3EE, 0xFF083344, "Swarming quad-thruster scout firing micro-lasers."),
        EnemyDefinition("cyborg_enforcer", "Cyborg Enforcer", WorldId.CYBERNETIC_RUINS, EnemyClass.RANGED, 118f, 102f, 20f, 18f, 18, 0.24f, 0xFF06B6D4, 0xFFF43F5E, "Tactical cybernetic trooper with plasma rifles."),
        EnemyDefinition("machine_mutant", "Mutant Machine", WorldId.CYBERNETIC_RUINS, EnemyClass.TANK, 260f, 80f, 26f, 25f, 28, 0.34f, 0xFF64748B, 0xFF22D3EE, "Fused scrap-mech absorbing heavy fire."),
        EnemyDefinition("pulse_mine", "Pulse Mine", WorldId.CYBERNETIC_RUINS, EnemyClass.EXPLODER, 64f, 152f, 32f, 15f, 14, 0.22f, 0xFFFB7185, 0xFF38E8FF, "Self-propelled EMP sphere exploding on proximity."),
        EnemyDefinition("nanite_carrier", "Nanite Carrier", WorldId.CYBERNETIC_RUINS, EnemyClass.SUMMONER, 165f, 82f, 18f, 21f, 26, 0.36f, 0xFF14B8A6, 0xFFFDE047, "Fabricates Recon Drones continuously until destroyed."),

        // WORLD 5: THE VOID DIMENSION (5 Enemies)
        EnemyDefinition("stalker_void", "Void Stalker", WorldId.VOID_DIMENSION, EnemyClass.CHASER, 115f, 172f, 24f, 16f, 20, 0.22f, 0xFFA855F7, 0xFF3B0764, "Blazing-fast dimensional predator weaving through bullets."),
        EnemyDefinition("horror_cosmic", "Cosmic Horror", WorldId.VOID_DIMENSION, EnemyClass.TANK, 360f, 84f, 32f, 26f, 36, 0.40f, 0xFF7E22CE, 0xFFE879F9, "Many-eyed abyssal leviathan warping space."),
        EnemyDefinition("breaker_dimension", "Dimension Breaker", WorldId.VOID_DIMENSION, EnemyClass.ELITE, 310f, 108f, 28f, 23f, 40, 0.50f, 0xFFD946EF, 0xFF38E8FF, "Fractures reality with rapid void projectiles."),
        EnemyDefinition("rift_seeker", "Rift Seeker", WorldId.VOID_DIMENSION, EnemyClass.EXPLODER, 92f, 166f, 38f, 16f, 20, 0.25f, 0xFFF472B6, 0xFF581C87, "Unstable anomaly collapsing violently near heroes."),
        EnemyDefinition("astral_leech", "Astral Leech", WorldId.VOID_DIMENSION, EnemyClass.SUMMONER, 210f, 92f, 22f, 20f, 32, 0.38f, 0xFF6366F1, 0xFFF5BC42, "Spawns Void Stalkers from rift tears.")
    )

    val bosses: List<EnemyDefinition> = listOf(
        // World 1 Bosses
        EnemyDefinition(
            id = "boss_forest_guardian", name = "Forest Guardian", worldId = WorldId.FORGOTTEN_FOREST,
            enemyClass = EnemyClass.MINI_BOSS, maxHp = 1100f, speed = 96f, damage = 20f, radius = 34f,
            xpValue = 95, coinChance = 1.0f, colorHex = 0xFF10B981, trimColorHex = 0xFFFDE047,
            lore = "Corrupted warden of the emerald glade.",
            bossPhases = listOf("Root Slam", "Spore Ring")
        ),
        EnemyDefinition(
            id = "boss_ancient_treant", name = "Ancient Treant", worldId = WorldId.FORGOTTEN_FOREST,
            enemyClass = EnemyClass.FINAL_BOSS, maxHp = 2800f, speed = 88f, damage = 26f, radius = 44f,
            xpValue = 220, coinChance = 1.0f, colorHex = 0xFF059669, trimColorHex = 0xFFF5BC42,
            lore = "Towering heart of the Forgotten Forest infected by the Equation.",
            bossPhases = listOf("Timber Slam", "Venom Volley", "Bramble Summon", "Overgrowth Enrage")
        ),
        // World 2 Bosses
        EnemyDefinition(
            id = "boss_flame_brute", name = "Flame Brute", worldId = WorldId.INFERNO_WASTELAND,
            enemyClass = EnemyClass.MINI_BOSS, maxHp = 1850f, speed = 104f, damage = 26f, radius = 36f,
            xpValue = 130, coinChance = 1.0f, colorHex = 0xFFEA580C, trimColorHex = 0xFFFDE047,
            lore = "Molten juggernaut charging through magma rivers.",
            bossPhases = listOf("Magma Charge", "Fire Ring")
        ),
        EnemyDefinition(
            id = "boss_infernal_titan", name = "Infernal Titan", worldId = WorldId.INFERNO_WASTELAND,
            enemyClass = EnemyClass.FINAL_BOSS, maxHp = 4400f, speed = 96f, damage = 32f, radius = 46f,
            xpValue = 300, coinChance = 1.0f, colorHex = 0xFFDC2626, trimColorHex = 0xFFFACC15,
            lore = "Lord of the Inferno Wasteland forged in planetary core fire.",
            bossPhases = listOf("Ground Slam", "Fire Ring", "Meteor Rain", "Enrage Mode")
        ),
        // World 3 Bosses
        EnemyDefinition(
            id = "boss_frost_reaper", name = "Frost Reaper", worldId = WorldId.FROZEN_ABYSS,
            enemyClass = EnemyClass.MINI_BOSS, maxHp = 2600f, speed = 114f, damage = 30f, radius = 36f,
            xpValue = 165, coinChance = 1.0f, colorHex = 0xFF0284C7, trimColorHex = 0xFFE0F2FE,
            lore = "Glacial executioner sweeping twin ice scythes.",
            bossPhases = listOf("Cryo Dash", "Icicle Fan")
        ),
        EnemyDefinition(
            id = "boss_ice_queen", name = "The Ice Queen", worldId = WorldId.FROZEN_ABYSS,
            enemyClass = EnemyClass.FINAL_BOSS, maxHp = 6200f, speed = 104f, damage = 36f, radius = 45f,
            xpValue = 380, coinChance = 1.0f, colorHex = 0xFF38BDF8, trimColorHex = 0xFFFFFFFF,
            lore = "Sovereign of Absolute Zero freezing entire dimensions.",
            bossPhases = listOf("Permafrost Ring", "Glacial Barrage", "Blizzard Nova", "Shatter Enrage")
        ),
        // World 4 Bosses
        EnemyDefinition(
            id = "boss_war_machine", name = "War Machine", worldId = WorldId.CYBERNETIC_RUINS,
            enemyClass = EnemyClass.MINI_BOSS, maxHp = 3500f, speed = 108f, damage = 34f, radius = 38f,
            xpValue = 210, coinChance = 1.0f, colorHex = 0xFF0891B2, trimColorHex = 0xFFFF4757,
            lore = "Heavy siege walker bristling with plasma batteries.",
            bossPhases = listOf("Missile Barrage", "EMP Slam")
        ),
        EnemyDefinition(
            id = "boss_core_ai", name = "The Core AI", worldId = WorldId.CYBERNETIC_RUINS,
            enemyClass = EnemyClass.FINAL_BOSS, maxHp = 8400f, speed = 110f, damage = 42f, radius = 48f,
            xpValue = 480, coinChance = 1.0f, colorHex = 0xFF22D3EE, trimColorHex = 0xFFF43F5E,
            lore = "Rogue computational nexus calculating total organic erasure.",
            bossPhases = listOf("Grid Overload", "Plasma Spiral", "Drone Protocol", "Singularity Overclock")
        ),
        // World 5 Bosses
        EnemyDefinition(
            id = "boss_void_sentinel", name = "Void Sentinel", worldId = WorldId.VOID_DIMENSION,
            enemyClass = EnemyClass.MINI_BOSS, maxHp = 4800f, speed = 120f, damage = 40f, radius = 40f,
            xpValue = 280, coinChance = 1.0f, colorHex = 0xFF9333EA, trimColorHex = 0xFF38E8FF,
            lore = "Silent guardian patrolling the threshold of eternity.",
            bossPhases = listOf("Rift Slam", "Abyssal Spiral")
        ),
        EnemyDefinition(
            id = "boss_eternal_entity", name = "The Eternal Entity", worldId = WorldId.VOID_DIMENSION,
            enemyClass = EnemyClass.FINAL_BOSS, maxHp = 12000f, speed = 116f, damage = 48f, radius = 52f,
            xpValue = 650, coinChance = 1.0f, colorHex = 0xFFC084FC, trimColorHex = 0xFFF5BC42,
            lore = "The primordial Architect of the Equation itself.",
            bossPhases = listOf("Dimensional Collapse", "Cosmic Barrage", "Meteor Cataclysm", "Eternal Enrage")
        )
    )

    val allEntries: List<EnemyDefinition> = enemies + bosses
    private val byIdMap: Map<String, EnemyDefinition> = allEntries.associateBy { it.id }

    fun getById(id: String): EnemyDefinition = byIdMap[id] ?: enemies.first()
}
