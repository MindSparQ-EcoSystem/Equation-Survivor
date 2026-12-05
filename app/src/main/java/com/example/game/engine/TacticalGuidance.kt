package com.example.game.engine

import kotlin.math.sqrt

enum class VoiceCueId(
    val cacheKey: String,
    val spokenScript: String,
    val priority: Int
) {
    TUTORIAL_MOVE(
        cacheKey = "tut_move_v1",
        spokenScript = "Namaste hero! Baya thumb le hida, enemies bata bacha!",
        priority = 2
    ),
    TUTORIAL_STRIKE(
        cacheKey = "tut_strike_v1",
        spokenScript = "Ramro! Aba daya Strike button thichera enemies lai fast hana!",
        priority = 2
    ),
    TUTORIAL_SLIDE(
        cacheKey = "tut_slide_v1",
        spokenScript = "Dammi! Aba Slide button thichera chhito dodge gara!",
        priority = 2
    ),
    TUTORIAL_COMPLETE(
        cacheKey = "tut_done_v1",
        spokenScript = "Shabash! Timi ready chhau — aba sabai enemies lai harau!",
        priority = 2
    ),
    SWARM_LEFT(
        cacheKey = "swarm_left_v1",
        spokenScript = "Sawadhan! Baya tirabata swarm audai chha — daya sara!",
        priority = 1
    ),
    SWARM_RIGHT(
        cacheKey = "swarm_right_v1",
        spokenScript = "Sawadhan! Daya tirabata swarm audai chha — baya sara!",
        priority = 1
    ),
    SWARM_UP(
        cacheKey = "swarm_up_v1",
        spokenScript = "Mathi bata enemies audai chhan — tala tir dodge gara!",
        priority = 1
    ),
    SWARM_DOWN(
        cacheKey = "swarm_down_v1",
        spokenScript = "Tala bata swarm aayo — mathi tira bhaga!",
        priority = 1
    ),
    BOSS_INCOMING(
        cacheKey = "boss_in_v1",
        spokenScript = "Sawadhan! Powerful Boss audai chha — Slide garera red zone bata bacha!",
        priority = 3
    ),
    RED_ZONE_DODGE(
        cacheKey = "red_dodge_v1",
        spokenScript = "Red zone! Chhito Slide garera bahira niska!",
        priority = 3
    ),
    CHEST_SPAWNED(
        cacheKey = "chest_v1",
        spokenScript = "Khajana! Pahelo arrow tira jaau — Evolution Chest khuleko chha!",
        priority = 2
    ),
    LOW_HP_WARNING(
        cacheKey = "low_hp_v1",
        spokenScript = "HP kam chha! Pachhadi hata ra hariyo Heal orb khoja!",
        priority = 3
    ),
    LEVEL_UP_READY(
        cacheKey = "level_up_v1",
        spokenScript = "Level Up! Naya power chhana ra strong bana!",
        priority = 2
    ),
    EVOLUTION_READY(
        cacheKey = "evo_ready_v1",
        spokenScript = "Super Evolution tayar chha! Golden card upgrade gara!",
        priority = 3
    ),
    VICTORY_CHEER(
        cacheKey = "victory_v1",
        spokenScript = "Badhai chha hero! Timile yo arena jityau!",
        priority = 3
    ),
    SAMPLE_TEST(
        cacheKey = "sample_test_v1",
        spokenScript = "Namaste warrior! Ma timro Tactical Voice Coach hu — aba arena ma dhamaka garau!",
        priority = 3
    ),
    DESTINATION_OPEN(
        cacheKey = "dest_open_v1",
        spokenScript = "Naya Destination khulyo! Hariyo teer ko disha ma jaau ra stage clear gara!",
        priority = 3
    ),
    ROUTE_AMBUSH(
        cacheKey = "route_ambush_v1",
        spokenScript = "Sawadhan! Bato ma enemies ra khatara aayo — Slide garera par gara!",
        priority = 2
    ),
    STAGE_CLEARED(
        cacheKey = "stage_clear_v1",
        spokenScript = "Shabash hero! Stage clear bhayo! Thulo Golden Offer khau ra next phase ma jaau!",
        priority = 3
    ),
    MAJOR_OFFER_READY(
        cacheKey = "major_offer_v1",
        spokenScript = "Thulo Power Offer khulyo! Golden orb khayera naya power chhana!",
        priority = 3
    );

    fun scriptForLanguage(language: com.example.game.data.VoiceLanguage): String = when (language) {
        com.example.game.data.VoiceLanguage.BILINGUAL -> spokenScript
        com.example.game.data.VoiceLanguage.NEPALI -> when (this) {
            TUTORIAL_MOVE -> "नमस्ते योद्धा! बायाँ औँलाले हिँड, शत्रुहरूबाट बच!"
            TUTORIAL_STRIKE -> "राम्रो! अब दायाँ प्रहार बटन थिचेर शत्रुलाई छिटो हान!"
            TUTORIAL_SLIDE -> "दामी! अब स्लाइड थिचेर छिटो छलाङ मार!"
            TUTORIAL_COMPLETE -> "शाबाश! तिमी तयार छौ, अब सबै शत्रुलाई हराऊ!"
            SWARM_LEFT -> "सावधान! बायाँतिरबाट शत्रुको भीड आउँदै छ, दायाँ सर!"
            SWARM_RIGHT -> "सावधान! दायाँतिरबाट शत्रुको भीड आउँदै छ, बायाँ सर!"
            SWARM_UP -> "माथिबाट शत्रु आउँदै छन्, तलतिर सर!"
            SWARM_DOWN -> "तलबाट शत्रु आए, माथितिर भाग!"
            BOSS_INCOMING -> "सावधान! ठूलो किलर बोस आयो, साथीसँग मिलेर हराऊ!"
            RED_ZONE_DODGE -> "रातो खतरा क्षेत्र! छिटो स्लाइड गरेर बाहिर निस्क!"
            CHEST_SPAWNED -> "खजाना खुल्यो! पहेँलो तीरतिर जाऊ!"
            LOW_HP_WARNING -> "जीवन शक्ति कम छ! पछाडि हट र हरियो औषधि खोज!"
            LEVEL_UP_READY -> "शक्ति बढ्यो! नयाँ अस्त्र छान!"
            EVOLUTION_READY -> "महाशक्ति तयार छ! सुनौलो कार्ड अपग्रेड गर!"
            VICTORY_CHEER -> "बधाई छ योद्धा! तिमीले यो युद्ध जित्यौ!"
            SAMPLE_TEST -> "नमस्ते योद्धा! म तिम्रो नेपाली भ्वाइस कोच हुँ, ल खेल सुरु गरौँ!"
            DESTINATION_OPEN -> "नयाँ गन्तव्य खुल्यो! हरियो तीरतिर जाऊ र चरण पूरा गर!"
            ROUTE_AMBUSH -> "सावधान! बाटोमा शत्रुले घेरे, छिटो लड!"
            STAGE_CLEARED -> "शाबाश योद्धा! चरण पूरा भयो, अब अर्को चरणमा जाऊ!"
            MAJOR_OFFER_READY -> "ठूलो शक्ति अफर खुल्यो! सुनौलो गोला खाऊ!"
        }
        com.example.game.data.VoiceLanguage.ENGLISH -> when (this) {
            TUTORIAL_MOVE -> "Welcome hero! Drag with your left thumb to move and dodge enemies!"
            TUTORIAL_STRIKE -> "Nice! Tap the Strike button on the right for a rapid Khukuri combo!"
            TUTORIAL_SLIDE -> "Awesome! Tap Slide to dash safely through incoming danger!"
            TUTORIAL_COMPLETE -> "You are battle ready! Clear every enemy and conquer the arena!"
            SWARM_LEFT -> "Watch out! Heavy swarm closing in from the left, move right!"
            SWARM_RIGHT -> "Watch out! Heavy swarm closing in from the right, move left!"
            SWARM_UP -> "Enemies rushing from above, shift downward!"
            SWARM_DOWN -> "Swarm pushing from below, pull upward!"
            BOSS_INCOMING -> "Warning! Stage Big Killer Boss incoming! Team up and focus fire!"
            RED_ZONE_DODGE -> "Danger zone! Slide out immediately!"
            CHEST_SPAWNED -> "Treasure unlocked! Follow the golden arrow to the Evolution Chest!"
            LOW_HP_WARNING -> "Health is critical! Fall back and grab a green Heal Orb!"
            LEVEL_UP_READY -> "Level up! Claim a new power upgrade!"
            EVOLUTION_READY -> "Super Evolution ready! Upgrade your golden card!"
            VICTORY_CHEER -> "Incredible victory, champion! You conquered this arena!"
            SAMPLE_TEST -> "Hello warrior! Your tactical English Voice Coach is locked and loaded!"
            DESTINATION_OPEN -> "New destination open! Follow the green arrow and clear the stage!"
            ROUTE_AMBUSH -> "Ambush on the path! Fight or slide through the blockade!"
            STAGE_CLEARED -> "Stage cleared! Grab your upgrades and advance to the next biome!"
            MAJOR_OFFER_READY -> "Major Power Offer unlocked! Collect the golden orb!"
        }
        com.example.game.data.VoiceLanguage.HINDI -> when (this) {
            TUTORIAL_MOVE -> "नमस्ते योद्धा! बाएँ अंगूठे से चलो और दुश्मनों से बचो!"
            TUTORIAL_STRIKE -> "बढ़िया! दाएँ स्ट्राइक बटन दबाकर तेज़ हमला करो!"
            TUTORIAL_SLIDE -> "कमाल! स्लाइड बटन दबाकर ख़तरे से बाहर निकलो!"
            TUTORIAL_COMPLETE -> "शाबाश! तुम तैयार हो, अब सबको हरा दो!"
            SWARM_LEFT -> "सावधान! बाईं तरफ से दुश्मन आ रहे हैं, दाएँ हटो!"
            SWARM_RIGHT -> "सावधान! दाईं तरफ से दुश्मन आ रहे हैं, बाएँ हटो!"
            SWARM_UP -> "ऊपर से हमला हो रहा है, नीचे हटो!"
            SWARM_DOWN -> "नीचे से दुश्मन आ रहे हैं, ऊपर भागो!"
            BOSS_INCOMING -> "सावधान! बड़ा किलर बॉस आ गया है, मिलकर हमला करो!"
            RED_ZONE_DODGE -> "लाल ख़तरा क्षेत्र! तुरंत स्लाइड करके बाहर निकलो!"
            CHEST_SPAWNED -> "ख़ज़ाना खुला है! सुनहरे तीर की तरफ जाओ!"
            LOW_HP_WARNING -> "हेल्थ कम है! पीछे हटो और हरा हील ऑर्ब लो!"
            LEVEL_UP_READY -> "लेवल अप! नई शक्ति चुनो!"
            EVOLUTION_READY -> "सुपर इवोल्यूशन तैयार है! सुनहरा कार्ड अपग्रेड करो!"
            VICTORY_CHEER -> "बधाई हो योद्धा! तुमने यह जंग जीत ली!"
            SAMPLE_TEST -> "नमस्ते योद्धा! मैं तुम्हारा हिंदी वॉइस कोच हूँ, चलो जंग शुरू करें!"
            DESTINATION_OPEN -> "नया डेस्टिनेशन खुला है! हरे तीर की दिशा में जाओ!"
            ROUTE_AMBUSH -> "सावधान! रास्ते में घात लगी है, तेज़ी से पार करो!"
            STAGE_CLEARED -> "शाबाश! स्टेज क्लियर हो गया, अगले राउंड में जाओ!"
            MAJOR_OFFER_READY -> "बड़ा पावर ऑफर खुला है! सुनहरा ऑर्ब उठाओ!"
        }
    }
}

enum class OnboardingStep {
    MOVE,
    FAST_STRIKE,
    SLIDE,
    DONE
}

enum class EdgePointerKind {
    DESTINATION,
    MAJOR_OFFER,
    BOSS,
    CHEST,
    HEAL,
    SWARM
}

data class EdgePointer(
    val kind: EdgePointerKind,
    val worldX: Float,
    val worldY: Float,
    val label: String,
    val colorHex: Long
)

data class TacticalCallout(
    val cueId: VoiceCueId,
    val headline: String,
    val actionHint: String,
    val accentHex: Long,
    val directionTag: String? = null
)

/**
 * Real-time bilingual Nepali + English tactical coach that monitors combat telemetry,
 * guides new players through a 3-step live micro-tutorial, points toward bosses/chests/heals,
 * and schedules non-spammy voice coach callouts.
 */
class TacticalCoachDirector(skipOnboarding: Boolean) {

    var onboardingStep: OnboardingStep = if (skipOnboarding) OnboardingStep.DONE else OnboardingStep.MOVE
        private set

    var onboardingJustCompleted: Boolean = false
        private set

    var currentCallout: TacticalCallout? = null
        private set

    var edgePointers: List<EdgePointer> = emptyList()
        private set

    private var pendingVoiceCue: VoiceCueId? = null
    private var calloutTimer = 0f
    private var movedDistance = 0f
    private var scanTimer = 0.25f
    private var swarmAlertCooldown = 4f
    private var lowHpCooldown = 0f
    private var redZoneCooldown = 0f
    private var lastLevelUpVoiceTime = -10f
    private var tutorialAnnounced = false

    fun consumePendingVoiceCue(): VoiceCueId? {
        val cue = pendingVoiceCue
        pendingVoiceCue = null
        return cue
    }

    fun onMoveDistance(deltaDist: Float) {
        if (onboardingStep == OnboardingStep.MOVE) {
            movedDistance += deltaDist
            if (movedDistance >= 145f) {
                onboardingStep = OnboardingStep.FAST_STRIKE
                emitCallout(
                    cue = VoiceCueId.TUTORIAL_STRIKE,
                    headline = "दायाँ STRIKE थिचेर fast हान!",
                    actionHint = "Tap the orange STRIKE button for a 3-hit Khukuri combo",
                    accentHex = 0xFFFF6B35L,
                    directionTag = "STRIKE",
                    durationSec = 5.5f
                )
            }
        }
    }

    fun onFastStrike() {
        if (onboardingStep == OnboardingStep.FAST_STRIKE) {
            onboardingStep = OnboardingStep.SLIDE
            emitCallout(
                cue = VoiceCueId.TUTORIAL_SLIDE,
                headline = "SLIDE थिचेर छिटो Dodge गर!",
                actionHint = "Tap cyan SLIDE to dash through danger with brief invulnerability",
                accentHex = 0xFF38E8FFL,
                directionTag = "SLIDE",
                durationSec = 5.5f
            )
        }
    }

    fun onSlide() {
        if (onboardingStep == OnboardingStep.SLIDE) {
            onboardingStep = OnboardingStep.DONE
            onboardingJustCompleted = true
            emitCallout(
                cue = VoiceCueId.TUTORIAL_COMPLETE,
                headline = "शाबाश! Combat Ready छौ!",
                actionHint = "Collect glowing XP gems to Level Up your powers",
                accentHex = 0xFF2ED573L,
                directionTag = "GO!",
                durationSec = 4.0f
            )
        }
    }

    fun clearLevelUpCallout() {
        val c = currentCallout
        if (c != null && (c.cueId == VoiceCueId.LEVEL_UP_READY || c.cueId == VoiceCueId.EVOLUTION_READY)) {
            currentCallout = null
            calloutTimer = 0f
        }
    }

    fun onLevelUp(elapsedSec: Float, hasEvolution: Boolean) {
        // Trigger natural Voice Coach audio without leaving a stuck banner on the HUD!
        if (hasEvolution) {
            queueVoiceOnly(VoiceCueId.EVOLUTION_READY)
            lastLevelUpVoiceTime = elapsedSec
        } else if (elapsedSec - lastLevelUpVoiceTime >= 10f) {
            queueVoiceOnly(VoiceCueId.LEVEL_UP_READY)
            lastLevelUpVoiceTime = elapsedSec
        }
    }

    private fun queueVoiceOnly(cue: VoiceCueId) {
        val existing = pendingVoiceCue
        if (existing == null || cue.priority >= existing.priority) {
            pendingVoiceCue = cue
        }
    }

    fun onBossSpawned(bossName: String) {
        emitCallout(
            cue = VoiceCueId.BOSS_INCOMING,
            headline = "सावधान! BOSS $bossName आउँदै छ!",
            actionHint = "Camera zoomed out — use SLIDE to escape red attack zones",
            accentHex = 0xFFFF4757L,
            directionTag = "BOSS",
            durationSec = 5.2f
        )
    }

    fun onChestSpawned() {
        emitCallout(
            cue = VoiceCueId.CHEST_SPAWNED,
            headline = "खजाना! पहेँलो Arrow तिर जा!",
            actionHint = "Follow the golden edge arrow to grab the Evolution Chest",
            accentHex = 0xFFF5BC42L,
            directionTag = "CHEST",
            durationSec = 4.5f
        )
    }

    fun onVictory() {
        emitCallout(
            cue = VoiceCueId.VICTORY_CHEER,
            headline = "बधाई छ Hero! यो Arena जित्यौ!",
            actionHint = "Victory achieved — new challenges unlocked",
            accentHex = 0xFFF5BC42L,
            directionTag = "WIN",
            durationSec = 5.0f
        )
    }

    fun onDestinationOpened(stageNumber: Int, phaseName: String, directionHint: String, directionArrow: String) {
        emitCallout(
            cue = VoiceCueId.DESTINATION_OPEN,
            headline = "STAGE $stageNumber DESTINATION: $directionHint!",
            actionHint = "$phaseName — बाटोका Enemy र खतरा पार गरेर हरियो Portal भित्र पुग!",
            accentHex = 0xFF2ED573L,
            directionTag = "$directionArrow GO",
            durationSec = 4.2f
        )
    }

    fun onRouteAmbush(stageNumber: Int) {
        emitCallout(
            cue = VoiceCueId.ROUTE_AMBUSH,
            headline = "सावधान! Stage $stageNumber बाटोमा रोकावट आयो!",
            actionHint = "Fight or SLIDE through the ambush squad blocking your Destination!",
            accentHex = 0xFFFF6B35L,
            directionTag = "AMBUSH!",
            durationSec = 3.5f
        )
    }

    fun onStageCleared(clearedStage: Int, nextPhaseName: String) {
        emitCallout(
            cue = VoiceCueId.STAGE_CLEARED,
            headline = "शाबाश! STAGE $clearedStage CLEAR भयो!",
            actionHint = "ठूलो Golden Offer खाएर Power छान अनि $nextPhaseName तिर जा!",
            accentHex = 0xFFF5BC42L,
            directionTag = "CLEAR ★",
            durationSec = 4.2f
        )
    }

    fun onMajorOfferSpawned() {
        emitCallout(
            cue = VoiceCueId.MAJOR_OFFER_READY,
            headline = "★ ठूलो POWER OFFER खुल्यो! ★",
            actionHint = "Golden Offer Orb खाऊ — अनि मात्र ठूलो Power-Up Popup खुल्छ!",
            accentHex = 0xFFF5BC42L,
            directionTag = "OFFER ★",
            durationSec = 3.8f
        )
    }

    fun update(dt: Float, engine: SurvivalEngine) {
        if (!tutorialAnnounced && onboardingStep == OnboardingStep.MOVE && engine.elapsedSec >= 0.35f) {
            tutorialAnnounced = true
            emitCallout(
                cue = VoiceCueId.TUTORIAL_MOVE,
                headline = "बायाँ Thumb ले हिँड — Move around!",
                actionHint = "Drag left side to run · Weapons fire automatically!",
                accentHex = 0xFF38E8FFL,
                directionTag = "MOVE",
                durationSec = 3.8f
            )
        }

        if (calloutTimer > 0f) {
            calloutTimer -= dt
            if (calloutTimer <= 0f) {
                currentCallout = null
            }
        }
        if (swarmAlertCooldown > 0f) swarmAlertCooldown -= dt
        if (lowHpCooldown > 0f) lowHpCooldown -= dt
        if (redZoneCooldown > 0f) redZoneCooldown -= dt

        scanTimer -= dt
        if (scanTimer > 0f) return
        scanTimer = 0.22f

        val pointers = mutableListOf<EdgePointer>()

        // 0. Active Destination Stage Portal pointer (ALWAYS top priority!)
        val dest = engine.destinationDirector
        if (dest.isActive && !dest.awaitingFinalBossKill) {
            pointers += EdgePointer(
                kind = EdgePointerKind.DESTINATION,
                worldX = dest.destX,
                worldY = dest.destY,
                label = "STAGE ${dest.stageNumber} GO!",
                colorHex = 0xFF2ED573L
            )
        }

        // 1. Active Boss pointers
        for (e in engine.enemies) {
            if (e.active && (e.isFinalBoss || e.isMiniBoss)) {
                pointers += EdgePointer(
                    kind = EdgePointerKind.BOSS,
                    worldX = e.x,
                    worldY = e.y,
                    label = if (e.isFinalBoss) "BOSS" else "MINI-BOSS",
                    colorHex = 0xFFFF4757L
                )
            }
        }

        // 2. Major Power Offer & Evolution Chest pointers
        for (g in engine.pickups) {
            if (!g.active) continue
            if (g.kind == PickupKind.MAJOR_POWER_OFFER) {
                pointers += EdgePointer(
                    kind = EdgePointerKind.MAJOR_OFFER,
                    worldX = g.x,
                    worldY = g.y,
                    label = "★ BIG OFFER",
                    colorHex = 0xFFF5BC42L
                )
            } else if (g.kind == PickupKind.EVOLUTION_CHEST) {
                pointers += EdgePointer(
                    kind = EdgePointerKind.CHEST,
                    worldX = g.x,
                    worldY = g.y,
                    label = "CHEST",
                    colorHex = 0xFFF5BC42L
                )
            }
        }

        // 3. Low HP check + Heal orb pointer
        val hpRatio = engine.playerHp / engine.playerMaxHp.coerceAtLeast(1f)
        if (hpRatio <= 0.34f) {
            var nearestHealX = 0f
            var nearestHealY = 0f
            var bestHealDistSq = Float.MAX_VALUE
            for (g in engine.pickups) {
                if (g.active && g.kind == PickupKind.HEAL_ORB) {
                    val dx = g.x - engine.playerX
                    val dy = g.y - engine.playerY
                    val d2 = dx * dx + dy * dy
                    if (d2 < bestHealDistSq) {
                        bestHealDistSq = d2
                        nearestHealX = g.x
                        nearestHealY = g.y
                    }
                }
            }
            if (bestHealDistSq < Float.MAX_VALUE) {
                pointers += EdgePointer(
                    kind = EdgePointerKind.HEAL,
                    worldX = nearestHealX,
                    worldY = nearestHealY,
                    label = "HEAL",
                    colorHex = 0xFF2ED573L
                )
            }
            if (lowHpCooldown <= 0f && onboardingStep == OnboardingStep.DONE) {
                lowHpCooldown = 16f
                emitCallout(
                    cue = VoiceCueId.LOW_HP_WARNING,
                    headline = "HP कम छ! पछाडि हट र Heal खोज!",
                    actionHint = "Stay moving & follow green HEAL arrows",
                    accentHex = 0xFFFF4757L,
                    directionTag = "LOW HP",
                    durationSec = 4.2f
                )
            }
        }

        // 4. Red boss telegraph zone dodge alert
        if (redZoneCooldown <= 0f && onboardingStep == OnboardingStep.DONE) {
            for (z in engine.zones) {
                if (!z.active) continue
                if (z.kind == ZoneKind.ENEMY_TELEGRAPH_SLAM || z.kind == ZoneKind.ENEMY_TELEGRAPH_METEOR) {
                    val dx = engine.playerX - z.x
                    val dy = engine.playerY - z.y
                    if (dx * dx + dy * dy <= (z.radius + 32f) * (z.radius + 32f)) {
                        redZoneCooldown = 8.5f
                        emitCallout(
                            cue = VoiceCueId.RED_ZONE_DODGE,
                            headline = "Red Zone! छिटो SLIDE गरेर बाहिर निस्क!",
                            actionHint = "Danger impact imminent — dash out right now!",
                            accentHex = 0xFFFF4757L,
                            directionTag = "DODGE!",
                            durationSec = 3.2f
                        )
                        break
                    }
                }
            }
        }

        // 5. Flanking Swarm Directional Density Analyzer (Left / Right / Top / Bottom)
        var leftCount = 0
        var rightCount = 0
        var upCount = 0
        var downCount = 0
        var leftSumX = 0f; var leftSumY = 0f
        var rightSumX = 0f; var rightSumY = 0f
        var upSumX = 0f; var upSumY = 0f
        var downSumX = 0f; var downSumY = 0f

        for (e in engine.enemies) {
            if (!e.active) continue
            val dx = e.x - engine.playerX
            val dy = e.y - engine.playerY
            val dist = sqrt(dx * dx + dy * dy)
            if (dist in 95f..460f) {
                if (kotlin.math.abs(dx) >= kotlin.math.abs(dy)) {
                    if (dx < 0f) {
                        leftCount++; leftSumX += e.x; leftSumY += e.y
                    } else {
                        rightCount++; rightSumX += e.x; rightSumY += e.y
                    }
                } else {
                    if (dy < 0f) {
                        upCount++; upSumX += e.x; upSumY += e.y
                    } else {
                        downCount++; downSumX += e.x; downSumY += e.y
                    }
                }
            }
        }

        val maxSide = maxOf(leftCount, rightCount, upCount, downCount)
        if (maxSide >= 7) {
            val (sx, sy) = when (maxSide) {
                leftCount -> (leftSumX / leftCount) to (leftSumY / leftCount)
                rightCount -> (rightSumX / rightCount) to (rightSumY / rightCount)
                upCount -> (upSumX / upCount) to (upSumY / upCount)
                else -> (downSumX / downCount) to (downSumY / downCount)
            }
            pointers += EdgePointer(
                kind = EdgePointerKind.SWARM,
                worldX = sx,
                worldY = sy,
                label = "SWARM",
                colorHex = 0xFFFF9F1CL
            )

            if (swarmAlertCooldown <= 0f && onboardingStep == OnboardingStep.DONE && calloutTimer <= 0.5f) {
                swarmAlertCooldown = 14f
                when (maxSide) {
                    leftCount -> emitCallout(
                        cue = VoiceCueId.SWARM_LEFT,
                        headline = "सावधान! बायाँबाट Swarm आउँदै छ — दायाँ सर!",
                        actionHint = "Enemies flanking from LEFT → move RIGHT & Strike",
                        accentHex = 0xFFFF9F1CL,
                        directionTag = "GO RIGHT →",
                        durationSec = 3.8f
                    )
                    rightCount -> emitCallout(
                        cue = VoiceCueId.SWARM_RIGHT,
                        headline = "सावधान! दायाँबाट Swarm आउँदै छ — बायाँ सर!",
                        actionHint = "Enemies flanking from RIGHT → move LEFT & Strike",
                        accentHex = 0xFFFF9F1CL,
                        directionTag = "← GO LEFT",
                        durationSec = 3.8f
                    )
                    upCount -> emitCallout(
                        cue = VoiceCueId.SWARM_UP,
                        headline = "माथिबाट Swarm आउँदै छ — तल सर!",
                        actionHint = "Heavy wave ABOVE → move DOWN or Slide",
                        accentHex = 0xFFFF9F1CL,
                        directionTag = "GO DOWN ↓",
                        durationSec = 3.8f
                    )
                    else -> emitCallout(
                        cue = VoiceCueId.SWARM_DOWN,
                        headline = "तलबाट Swarm आयो — माथितिर भाग!",
                        actionHint = "Heavy wave BELOW → move UP & clear them",
                        accentHex = 0xFFFF9F1CL,
                        directionTag = "GO UP ↑",
                        durationSec = 3.8f
                    )
                }
            }
        }

        edgePointers = pointers.take(4)
    }

    private fun emitCallout(
        cue: VoiceCueId,
        headline: String,
        actionHint: String,
        accentHex: Long,
        directionTag: String?,
        durationSec: Float
    ) {
        currentCallout = TacticalCallout(
            cueId = cue,
            headline = headline,
            actionHint = actionHint,
            accentHex = accentHex,
            directionTag = directionTag
        )
        calloutTimer = durationSec
        val existing = pendingVoiceCue
        if (existing == null || cue.priority >= existing.priority) {
            pendingVoiceCue = cue
        }
    }
}
