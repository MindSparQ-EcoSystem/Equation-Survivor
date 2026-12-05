package com.example.game.engine

import com.example.game.data.GameCatalog
import com.example.game.data.PassiveId
import com.example.game.data.WeaponId
import kotlin.random.Random

enum class UpgradeCardType {
    EVOLUTION,
    NEW_WEAPON,
    UPGRADE_WEAPON,
    NEW_PASSIVE,
    UPGRADE_PASSIVE,
    BONUS_HEAL_COINS
}

data class UpgradeChoice(
    val id: String,
    val type: UpgradeCardType,
    val title: String,
    val badge: String,
    val statDelta: String,
    val stepDeltas: List<String>,
    val currentStage: Int,
    val nextStage: Int,
    val maxStage: Int,
    val description: String,
    val synergyHint: String?,
    val accentColorHex: Long,
    val weaponId: WeaponId? = null,
    val passiveId: PassiveId? = null
)

object UpgradeGenerator {

    const val MAX_WEAPON_SLOTS = 6
    const val MAX_PASSIVE_SLOTS = 6
    const val MAX_WEAPON_LEVEL = 10
    const val MAX_PASSIVE_LEVEL = 10
    const val EVOLUTION_MIN_LEVEL = 7

    fun generateChoices(
        activeWeapons: List<ActiveWeaponState>,
        activePassives: Map<PassiveId, Int>,
        luckBonus: Float,
        unlockedWeaponIds: Set<WeaponId>,
        rng: Random = Random.Default
    ): List<UpgradeChoice> {
        val candidates = mutableListOf<UpgradeChoice>()

        // 1. Check ready weapon evolutions first (highest priority, golden Stage MAX card!)
        for (slot in activeWeapons) {
            if (!slot.evolved && slot.level >= EVOLUTION_MIN_LEVEL) {
                val def = GameCatalog.weaponById(slot.weaponId)
                if ((activePassives[def.evolutionPassive] ?: 0) >= 1) {
                    val curCount = WeaponStageStats.projectileCount(def, slot.level, false)
                    val evoCount = WeaponStageStats.projectileCount(def, MAX_WEAPON_LEVEL, true)
                    val curDmg = WeaponStageStats.damageAtStage(def, slot.level, false).toInt()
                    val evoDmg = WeaponStageStats.damageAtStage(def, MAX_WEAPON_LEVEL, true).toInt()
                    candidates += UpgradeChoice(
                        id = "evo_${def.id.name}",
                        type = UpgradeCardType.EVOLUTION,
                        title = def.evolvedName,
                        badge = "MAX EVOLUTION",
                        statDelta = "STAGE $MAX_WEAPON_LEVEL/$MAX_WEAPON_LEVEL · EVOLVED",
                        stepDeltas = listOf(
                            "SHOTS: $curCount → $evoCount",
                            "DMG: $curDmg → $evoDmg",
                            "MEGA SIZE +35%"
                        ),
                        currentStage = slot.level,
                        nextStage = MAX_WEAPON_LEVEL,
                        maxStage = MAX_WEAPON_LEVEL,
                        description = def.evolvedDescription,
                        synergyHint = "${def.name} + ${GameCatalog.passiveById(def.evolutionPassive).name}",
                        accentColorHex = 0xFFF5BC42,
                        weaponId = def.id
                    )
                }
            }
        }

        // 2. Existing weapons that can level up step-by-step (Stage 1 -> 10!)
        for (slot in activeWeapons) {
            if (!slot.evolved && slot.level < MAX_WEAPON_LEVEL) {
                val def = GameCatalog.weaponById(slot.weaponId)
                val curLv = slot.level
                val nextLv = curLv + 1
                val curShots = WeaponStageStats.projectileCount(def, curLv, false)
                val nextShots = WeaponStageStats.projectileCount(def, nextLv, false)
                val curDmg = WeaponStageStats.damageAtStage(def, curLv, false).toInt()
                val nextDmg = WeaponStageStats.damageAtStage(def, nextLv, false).toInt()
                val curRate = 1f / WeaponStageStats.cooldownAtStage(def, curLv, false)
                val nextRate = 1f / WeaponStageStats.cooldownAtStage(def, nextLv, false)

                val deltas = buildList {
                    if (nextShots > curShots) {
                        add("BULLETS: $curShots → $nextShots")
                    } else {
                        add("SIZE: +8% BIGGER")
                    }
                    add("DMG: $curDmg → $nextDmg")
                    add("RATE: ${"%.1f".format(curRate)} → ${"%.1f".format(nextRate)}/s")
                }

                val passiveDef = GameCatalog.passiveById(def.evolutionPassive)
                val synergy = if (nextLv >= EVOLUTION_MIN_LEVEL) {
                    "Ready to Evolve with ${passiveDef.name} → ${def.evolvedName}!"
                } else {
                    "Stage $EVOLUTION_MIN_LEVEL + ${passiveDef.name} → ${def.evolvedName}"
                }

                candidates += UpgradeChoice(
                    id = "w_up_${def.id.name}",
                    type = UpgradeCardType.UPGRADE_WEAPON,
                    title = def.name,
                    badge = "STAGE $curLv → $nextLv",
                    statDelta = deltas.joinToString(" · "),
                    stepDeltas = deltas,
                    currentStage = curLv,
                    nextStage = nextLv,
                    maxStage = MAX_WEAPON_LEVEL,
                    description = "Step-up weapon stage: stronger bullets, faster fire & wider impact.",
                    synergyHint = synergy,
                    accentColorHex = def.colorHex,
                    weaponId = def.id
                )
            }
        }

        // 3. New weapons if slots remain (starts at Stage 1/10)
        val ownedWeaponIds = activeWeapons.map { it.weaponId }.toSet()
        if (activeWeapons.size < MAX_WEAPON_SLOTS) {
            for (def in GameCatalog.weapons) {
                if (def.id !in ownedWeaponIds && (def.id in unlockedWeaponIds || rng.nextFloat() < 0.50f + luckBonus * 0.2f)) {
                    val passiveDef = GameCatalog.passiveById(def.evolutionPassive)
                    val shots = WeaponStageStats.projectileCount(def, 1, false)
                    val dmg = WeaponStageStats.damageAtStage(def, 1, false).toInt()
                    val rate = 1f / WeaponStageStats.cooldownAtStage(def, 1, false)
                    val deltas = listOf(
                        "BULLETS: $shots",
                        "DMG: $dmg",
                        "RATE: ${"%.1f".format(rate)}/s"
                    )
                    candidates += UpgradeChoice(
                        id = "w_new_${def.id.name}",
                        type = UpgradeCardType.NEW_WEAPON,
                        title = def.name,
                        badge = "NEW · STAGE 1",
                        statDelta = deltas.joinToString(" · "),
                        stepDeltas = deltas,
                        currentStage = 0,
                        nextStage = 1,
                        maxStage = MAX_WEAPON_LEVEL,
                        description = def.description,
                        synergyHint = "Synergy: ${passiveDef.name} → ${def.evolvedName}",
                        accentColorHex = def.colorHex,
                        weaponId = def.id
                    )
                }
            }
        }

        // 4. Existing passives that can level up step-by-step (Stage 1 -> 10!)
        for ((passiveId, lv) in activePassives) {
            val def = GameCatalog.passiveById(passiveId)
            val maxLv = def.maxLevel.coerceAtLeast(MAX_PASSIVE_LEVEL)
            if (lv < maxLv) {
                val nextLv = lv + 1
                val matchingWeapon = activeWeapons.firstOrNull {
                    GameCatalog.weaponById(it.weaponId).evolutionPassive == passiveId && !it.evolved
                }
                val synergy = matchingWeapon?.let {
                    val wDef = GameCatalog.weaponById(it.weaponId)
                    "Pairs with ${wDef.name} → ${wDef.evolvedName}"
                }
                val deltas = listOf(
                    "STAGE $lv → $nextLv/$maxLv",
                    def.perLevelText.uppercase()
                )
                candidates += UpgradeChoice(
                    id = "p_up_${def.id.name}",
                    type = UpgradeCardType.UPGRADE_PASSIVE,
                    title = def.name,
                    badge = "STAGE $lv → $nextLv",
                    statDelta = def.perLevelText.uppercase(),
                    stepDeltas = deltas,
                    currentStage = lv,
                    nextStage = nextLv,
                    maxStage = maxLv,
                    description = def.effectSummary,
                    synergyHint = synergy,
                    accentColorHex = def.colorHex,
                    passiveId = def.id
                )
            }
        }

        // 5. New passives if slots remain
        if (activePassives.size < MAX_PASSIVE_SLOTS) {
            for (def in GameCatalog.passives) {
                if (def.id !in activePassives) {
                    val maxLv = def.maxLevel.coerceAtLeast(MAX_PASSIVE_LEVEL)
                    val matchingWeapon = activeWeapons.firstOrNull {
                        GameCatalog.weaponById(it.weaponId).evolutionPassive == def.id && !it.evolved
                    }
                    val synergy = matchingWeapon?.let {
                        val wDef = GameCatalog.weaponById(it.weaponId)
                        "EVOLUTION PAIR for ${wDef.name}!"
                    }
                    val deltas = listOf(
                        "STAGE 0 → 1/$maxLv",
                        def.perLevelText.uppercase()
                    )
                    candidates += UpgradeChoice(
                        id = "p_new_${def.id.name}",
                        type = UpgradeCardType.NEW_PASSIVE,
                        title = def.name,
                        badge = "NEW · STAGE 1",
                        statDelta = def.perLevelText.uppercase(),
                        stepDeltas = deltas,
                        currentStage = 0,
                        nextStage = 1,
                        maxStage = maxLv,
                        description = def.effectSummary,
                        synergyHint = synergy,
                        accentColorHex = def.colorHex,
                        passiveId = def.id
                    )
                }
            }
        }

        val desiredCount = 3
        val selected = mutableListOf<UpgradeChoice>()

        // Always surface ready evolution first, then prioritize at least 1 active weapon upgrade so step-by-step gun escalation is ALWAYS offered!
        val evolutions = candidates.filter { it.type == UpgradeCardType.EVOLUTION }
        selected += evolutions.take(1)

        val weaponUpgrades = candidates.filter { it.type == UpgradeCardType.UPGRADE_WEAPON && it !in selected }.shuffled(rng)
        if (selected.size < desiredCount && weaponUpgrades.isNotEmpty()) {
            selected += weaponUpgrades.first()
        }

        val remaining = candidates.filterNot { it in selected }.shuffled(rng)
            .sortedByDescending {
                when {
                    it.synergyHint?.startsWith("EVOLUTION PAIR") == true -> 2
                    it.type == UpgradeCardType.NEW_WEAPON || it.type == UpgradeCardType.UPGRADE_WEAPON -> 1
                    else -> 0
                }
            }
        for (choice in remaining) {
            if (selected.size >= desiredCount) break
            selected += choice
        }

        // Fallback if everything is maxed out
        while (selected.size < 3) {
            val isHeal = selected.size % 2 == 0
            selected += UpgradeChoice(
                id = "bonus_${selected.size}",
                type = UpgradeCardType.BONUS_HEAL_COINS,
                title = if (isHeal) "Arcane Elixir" else "Gilded Cache",
                badge = "MAX BONUS",
                statDelta = if (isHeal) "+45% HP · +35 COINS" else "+75 COINS · +15% HP",
                stepDeltas = if (isHeal) listOf("+45% HP", "+35 COINS") else listOf("+75 COINS", "+15% HP"),
                currentStage = 10,
                nextStage = 10,
                maxStage = 10,
                description = if (isHeal) {
                    "Restore 45% Max HP and gain +35 Coins immediately."
                } else {
                    "Gain +75 Coins and +15% heal immediately."
                },
                synergyHint = "All slots mastered!",
                accentColorHex = 0xFFF5BC42
            )
        }

        return selected
    }
}
