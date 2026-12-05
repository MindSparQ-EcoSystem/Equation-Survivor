package com.example.game.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.game.ai.VoiceCoachRepository
import com.example.game.ai.VoiceCoachStatus
import com.example.game.audio.CoopVoiceChatEngine
import com.example.game.audio.SoundEffect
import com.example.game.audio.SoundEngine
import com.example.game.data.AchievementDefinition
import com.example.game.data.ArmorDefinition
import com.example.game.data.ArmorId
import com.example.game.data.ChallengeModifier
import com.example.game.data.CharacterDefinition
import com.example.game.data.CharacterId
import com.example.game.data.GameCatalog
import com.example.game.data.GameMode
import com.example.game.data.GameSettings
import com.example.game.data.LocalRunRecord
import com.example.game.data.PermanentUpgradeDefinition
import com.example.game.data.PlayerProfile
import com.example.game.data.RunPace
import com.example.game.data.SavedActiveRun
import com.example.game.data.VoiceLanguage
import com.example.game.data.WorldDefinition
import com.example.game.data.WorldId
import com.example.game.engine.AllyKind
import com.example.game.engine.ChestReward
import com.example.game.engine.EngineHudSnapshot
import com.example.game.engine.RunSummary
import com.example.game.engine.SurvivalEngine
import com.example.game.engine.UpgradeChoice
import com.example.game.engine.VoiceCueId
import com.example.game.firebase.CloudProfileRepository
import com.example.game.firebase.CoopRepository
import com.example.game.firebase.CoopRoom
import com.example.game.save.LocalAchievementService
import com.example.game.save.LocalLeaderboardService
import com.example.game.save.SaveHealthStatus
import com.example.game.save.SaveManager
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.random.Random

enum class AppScreen {
    MAIN_MENU,
    PRE_RUN_SETUP,
    COOP_LOBBY,
    GAME_ARENA,
    SKILL_TREE,
    CODEX,
    SETTINGS
}

data class GameUiState(
    val currentScreen: AppScreen = AppScreen.MAIN_MENU,
    val userId: String = "",
    val userDisplayName: String = "Hero",
    val userEmail: String = "",
    val profile: PlayerProfile = PlayerProfile(),
    val savedActiveRun: SavedActiveRun? = null,
    val saveHealth: SaveHealthStatus = SaveHealthStatus(1, false, false, false, false, 0L),
    val selectedMode: GameMode = GameMode.STORY_CAMPAIGN,
    val selectedWorld: WorldId = WorldId.FORGOTTEN_FOREST,
    val selectedCharacter: CharacterId = CharacterId.RANGER,
    val selectedPace: RunPace = RunPace.QUICK,
    val selectedChallenge: ChallengeModifier = ChallengeModifier.SWARM_FRENZY,
    val hud: EngineHudSnapshot = EngineHudSnapshot(),
    val isPaused: Boolean = false,
    val upgradeChoices: List<UpgradeChoice> = emptyList(),
    val chestReward: ChestReward? = null,
    val runSummary: RunSummary? = null,
    val statusToast: String? = null,
    val voiceCoachStatus: VoiceCoachStatus = VoiceCoachStatus.Ready(0, VoiceCueId.entries.size),
    val voiceCoachSpeaking: Boolean = false,
    // 2-Player Co-op & Live Voice Conversation state
    val coopRoom: CoopRoom? = null,
    val coopBusy: Boolean = false,
    val coopError: String? = null,
    val coopMicRecording: Boolean = false,
    val coopPartnerSpeakingBanner: String? = null
)

class GameViewModelFactory(
    private val application: Application,
    private val currentUser: FirebaseUser
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return GameViewModel(application, currentUser) as T
    }
}

class GameViewModel(
    application: Application,
    private val currentUser: FirebaseUser
) : AndroidViewModel(application) {

    private val saveManager = SaveManager(application.applicationContext)
    private val cloudProfileRepo = CloudProfileRepository(application.applicationContext)
    private val coopRepo = CoopRepository(application.applicationContext)
    val voiceChatEngine = CoopVoiceChatEngine(application.applicationContext)
    val leaderboardService = LocalLeaderboardService()
    val achievementService = LocalAchievementService()
    val soundEngine = SoundEngine()
    val voiceCoach = VoiceCoachRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    var activeEngine: SurvivalEngine? = null
        private set

    private var runCompletionCommitted = false
    private var coopRoomObserverJob: Job? = null
    private var coopVoiceObserverJob: Job? = null
    private var lastTelemetryPushMs = 0L
    private val seenVoiceMessageIds = mutableSetOf<String>()
    private var voiceBannerClearJob: Job? = null

    init {
        val loadedProfile = saveManager.loadProfile()
        val savedRun = saveManager.loadActiveRun()
        soundEngine.sfxVolume = loadedProfile.settings.sfxVolume
        soundEngine.musicVolume = loadedProfile.settings.musicVolume
        voiceCoach.enabled = loadedProfile.settings.voiceCoachEnabled
        voiceCoach.volume = loadedProfile.settings.voiceCoachVolume
        voiceCoach.voiceLanguage = VoiceLanguage.fromName(loadedProfile.settings.voiceLanguage)

        // Gentle SFX ducking while the natural Voice Coach is speaking
        voiceCoach.onSpeakingChanged = { speaking ->
            val baseSfx = _uiState.value.profile.settings.sfxVolume
            soundEngine.sfxVolume = if (speaking) baseSfx * 0.45f else baseSfx
        }

        val initialMode = runCatching { GameMode.valueOf(loadedProfile.selectedMode) }
            .getOrDefault(GameMode.STORY_CAMPAIGN)
            .let { if (isModeUnlocked(it, loadedProfile)) it else GameMode.STORY_CAMPAIGN }

        val displayName = currentUser.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser.email?.substringBefore("@")
            ?: "Nepali Warrior"

        _uiState.value = GameUiState(
            currentScreen = AppScreen.MAIN_MENU,
            userId = currentUser.uid,
            userDisplayName = displayName,
            userEmail = currentUser.email ?: "",
            profile = loadedProfile,
            savedActiveRun = savedRun,
            saveHealth = saveManager.getSaveHealth(),
            selectedMode = initialMode,
            selectedWorld = runCatching { WorldId.valueOf(loadedProfile.selectedWorld) }.getOrDefault(WorldId.FORGOTTEN_FOREST),
            selectedCharacter = runCatching { CharacterId.valueOf(loadedProfile.selectedCharacter) }.getOrDefault(CharacterId.RANGER),
            selectedPace = runCatching { RunPace.valueOf(loadedProfile.selectedPace) }.getOrDefault(RunPace.QUICK),
            voiceCoachStatus = voiceCoach.status.value
        )

        // Sync cloud profile from Firestore /users/{uid}
        viewModelScope.launch {
            cloudProfileRepo.loadOrCreateProfile(currentUser, loadedProfile).onSuccess { merged ->
                saveManager.saveProfile(merged)
                voiceCoach.voiceLanguage = VoiceLanguage.fromName(merged.settings.voiceLanguage)
                _uiState.value = _uiState.value.copy(profile = merged)
            }
        }

        viewModelScope.launch {
            voiceCoach.status.collect { st ->
                _uiState.value = _uiState.value.copy(voiceCoachStatus = st)
            }
        }
        viewModelScope.launch {
            voiceCoach.isSpeaking.collect { speaking ->
                _uiState.value = _uiState.value.copy(voiceCoachSpeaking = speaking)
            }
        }

        // Prefetch high-impact voice coach clips in background for instant 0ms combat playback
        voiceCoach.prefetchCoreCues()
    }

    override fun onCleared() {
        super.onCleared()
        coopRoomObserverJob?.cancel()
        coopVoiceObserverJob?.cancel()
        voiceBannerClearJob?.cancel()
        voiceChatEngine.release()
        voiceCoach.stopPlayback()
        soundEngine.release()
    }

    fun showToast(message: String) {
        _uiState.value = _uiState.value.copy(statusToast = message)
    }

    fun setVoiceLanguage(language: VoiceLanguage) {
        updateSettings { it.copy(voiceLanguage = language.name) }
        _uiState.value = _uiState.value.copy(statusToast = "Language: ${language.displayLabel}")
    }

    // --- 2-Player Co-op Room & Live Voice Conversation ---
    fun createCoopRoom() {
        if (_uiState.value.coopBusy) return
        val profile = _uiState.value.profile
        val hero = GameCatalog.characterById(_uiState.value.selectedCharacter)
        val armor = GameCatalog.armorByName(profile.equippedArmor)
        val startMaxHp = hero.baseHp + armor.bonusMaxHp
        _uiState.value = _uiState.value.copy(coopBusy = true, coopError = null)
        viewModelScope.launch {
            val res = coopRepo.createRoom(
                user = currentUser,
                worldId = _uiState.value.selectedWorld.name,
                armorId = profile.equippedArmor,
                maxHp = startMaxHp
            )
            res.onSuccess { code ->
                _uiState.value = _uiState.value.copy(coopBusy = false, statusToast = "Room $code created!")
                attachCoopObservers(code)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    coopBusy = false,
                    coopError = err.localizedMessage ?: "Room बनाउन सकिएन।"
                )
            }
        }
    }

    fun joinCoopRoom(code: String) {
        if (_uiState.value.coopBusy) return
        val profile = _uiState.value.profile
        val hero = GameCatalog.characterById(_uiState.value.selectedCharacter)
        val armor = GameCatalog.armorByName(profile.equippedArmor)
        val startMaxHp = hero.baseHp + armor.bonusMaxHp
        _uiState.value = _uiState.value.copy(coopBusy = true, coopError = null)
        viewModelScope.launch {
            val res = coopRepo.joinRoom(
                user = currentUser,
                rawCode = code,
                armorId = profile.equippedArmor,
                maxHp = startMaxHp
            )
            res.onSuccess { joinedRoom ->
                _uiState.value = _uiState.value.copy(
                    coopBusy = false,
                    coopRoom = joinedRoom,
                    statusToast = "Joined Room ${joinedRoom.id}!"
                )
                attachCoopObservers(joinedRoom.id)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    coopBusy = false,
                    coopError = err.localizedMessage ?: "Room मा जोडिन सकिएन।"
                )
            }
        }
    }

    fun leaveCoopRoom() {
        val room = _uiState.value.coopRoom
        coopRoomObserverJob?.cancel()
        coopVoiceObserverJob?.cancel()
        seenVoiceMessageIds.clear()
        if (room != null) {
            val isHost = room.hostUid == currentUser.uid
            viewModelScope.launch {
                coopRepo.closeRoom(room.id, isHost)
            }
        }
        _uiState.value = _uiState.value.copy(
            coopRoom = null,
            coopError = null,
            coopMicRecording = false,
            coopPartnerSpeakingBanner = null,
            currentScreen = AppScreen.MAIN_MENU
        )
    }

    fun startCoopMatch() {
        val room = _uiState.value.coopRoom ?: return
        if (room.hostUid != currentUser.uid) return
        _uiState.value = _uiState.value.copy(coopBusy = true, coopError = null)
        viewModelScope.launch {
            val seed = if (room.stageSeed != 0) room.stageSeed else Random.nextInt(1000, 999_999)
            val res = coopRepo.startMatch(room.id, stageNumber = 1, stageSeed = seed)
            res.onSuccess {
                _uiState.value = _uiState.value.copy(coopBusy = false)
                launchCoopArenaEngine(room.copy(status = "PLAYING", stageNumber = 1, stageSeed = seed))
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    coopBusy = false,
                    coopError = err.localizedMessage ?: "Co-op खेल सुरु गर्न सकिएन।"
                )
            }
        }
    }

    private fun attachCoopObservers(roomId: String) {
        coopRoomObserverJob?.cancel()
        coopVoiceObserverJob?.cancel()
        seenVoiceMessageIds.clear()

        coopRoomObserverJob = viewModelScope.launch {
            coopRepo.observeRoom(roomId).collect { room ->
                if (room == null) {
                    if (_uiState.value.currentScreen == AppScreen.COOP_LOBBY) {
                        _uiState.value = _uiState.value.copy(
                            coopRoom = null,
                            statusToast = "Room closed by Host."
                        )
                    }
                    return@collect
                }
                _uiState.value = _uiState.value.copy(coopRoom = room)

                // Guest auto-enters Arena as soon as Host starts the match!
                if (room.status == "PLAYING" &&
                    activeEngine == null &&
                    _uiState.value.currentScreen == AppScreen.COOP_LOBBY
                ) {
                    launchCoopArenaEngine(room)
                }

                // Live partner position, scoreboard & shared Stage Big Killer Boss HP sync!
                val engine = activeEngine
                if (engine != null && engine.coopActive && engine.coopRoomCode == room.id) {
                    engine.applyRemoteCoopState(
                        partnerName = room.partnerName(currentUser.uid),
                        partnerX = room.partnerX(currentUser.uid),
                        partnerY = room.partnerY(currentUser.uid),
                        partnerHp = room.partnerHp(currentUser.uid),
                        partnerMaxHp = room.partnerMaxHp(currentUser.uid),
                        partnerKills = room.partnerKills(currentUser.uid),
                        partnerCoins = room.partnerCoins(currentUser.uid),
                        partnerFacingRight = room.partnerFacingRight(currentUser.uid),
                        partnerArmorId = room.partnerArmorId(currentUser.uid),
                        remoteBossHp = room.bossHp.toFloat(),
                        remoteBossDefeated = room.bossDefeated,
                        remoteStageNumber = room.stageNumber,
                        remoteStageSeed = room.stageSeed
                    )
                }
            }
        }

        coopVoiceObserverJob = viewModelScope.launch {
            var initialBatchProcessed = false
            coopRepo.observeVoiceMessages(roomId, currentUser.uid).collect { messages ->
                if (!initialBatchProcessed) {
                    messages.forEach { seenVoiceMessageIds.add(it.id) }
                    initialBatchProcessed = true
                    return@collect
                }
                for (msg in messages) {
                    if (msg.id in seenVoiceMessageIds) continue
                    seenVoiceMessageIds.add(msg.id)
                    if (msg.senderUid != currentUser.uid) {
                        val label = if (msg.kind == "AUDIO") {
                            "🎙 ${msg.senderName}: Voice message"
                        } else {
                            "💬 ${msg.senderName}: ${msg.text}"
                        }
                        showPartnerVoiceBanner(label)
                        if (msg.kind == "AUDIO" && msg.audioBase64.isNotBlank()) {
                            voiceChatEngine.playPartnerClip(msg.audioBase64, msg.sampleRate)
                        } else {
                            soundEngine.play(SoundEffect.LEVEL_UP)
                        }
                    }
                }
            }
        }
    }

    private fun showPartnerVoiceBanner(text: String) {
        voiceBannerClearJob?.cancel()
        _uiState.value = _uiState.value.copy(coopPartnerSpeakingBanner = text)
        voiceBannerClearJob = viewModelScope.launch {
            delay(3600)
            _uiState.value = _uiState.value.copy(coopPartnerSpeakingBanner = null)
        }
    }

    private fun launchCoopArenaEngine(room: CoopRoom) {
        val s = _uiState.value
        val world = GameCatalog.worldByName(room.worldId)
        val hero = GameCatalog.characterById(s.selectedCharacter)
        saveManager.clearActiveRun()
        runCompletionCommitted = false
        val engine = SurvivalEngine(
            mode = GameMode.STORY_CAMPAIGN,
            worldDef = world,
            characterDef = hero,
            pace = RunPace.STANDARD,
            challengeModifier = null,
            profile = s.profile,
            soundEngine = soundEngine
        )
        engine.configureCoopSession(
            roomCode = room.id,
            isHost = room.hostUid == currentUser.uid,
            stageSeed = room.stageSeed,
            myName = s.userDisplayName,
            partnerName = room.partnerName(currentUser.uid)
        )
        activeEngine = engine
        soundEngine.inCombat = true
        soundEngine.play(SoundEffect.POWER_UP_SURGE)
        _uiState.value = s.copy(
            currentScreen = AppScreen.GAME_ARENA,
            coopRoom = room,
            savedActiveRun = null,
            hud = engine.snapshotHud(),
            isPaused = false,
            upgradeChoices = emptyList(),
            chestReward = null,
            runSummary = null,
            statusToast = null
        )
    }

    fun toggleCoopVoiceRecording() {
        val room = _uiState.value.coopRoom ?: return
        if (voiceChatEngine.isRecording) {
            val encoded = voiceChatEngine.stopRecordingAndEncode()
            _uiState.value = _uiState.value.copy(coopMicRecording = false)
            if (encoded.isNotBlank()) {
                sendEncodedVoiceClip(room, encoded)
            } else {
                showToast("अलि लामो बोल्नुहोस् (Hold/Tap Mic 1–4s)")
            }
        } else {
            val started = voiceChatEngine.startRecording { autoEncoded ->
                viewModelScope.launch {
                    _uiState.value = _uiState.value.copy(coopMicRecording = false)
                    sendEncodedVoiceClip(room, autoEncoded)
                }
            }
            if (started) {
                _uiState.value = _uiState.value.copy(coopMicRecording = true)
                soundEngine.play(SoundEffect.BUTTON_CLICK)
            } else {
                showToast("Mic permission आवश्यक छ।")
            }
        }
    }

    private fun sendEncodedVoiceClip(room: CoopRoom, encodedAudio: String) {
        viewModelScope.launch {
            coopRepo.sendVoiceMessage(
                roomId = room.id,
                user = currentUser,
                memberUids = room.memberUids,
                kind = "AUDIO",
                text = "Voice Clip",
                audioBase64 = encodedAudio,
                sampleRate = CoopVoiceChatEngine.SAMPLE_RATE
            ).onSuccess {
                showToast("🎙 आवाज साथीलाई पठाइयो!")
            }
        }
    }

    fun sendQuickCoopCallout(text: String) {
        val room = _uiState.value.coopRoom ?: return
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        viewModelScope.launch {
            coopRepo.sendVoiceMessage(
                roomId = room.id,
                user = currentUser,
                memberUids = room.memberUids,
                kind = "QUICK_CALL",
                text = text,
                audioBase64 = "",
                sampleRate = CoopVoiceChatEngine.SAMPLE_RATE
            ).onSuccess {
                showPartnerVoiceBanner("तिमी: $text")
            }
        }
    }

    fun navigateTo(screen: AppScreen) {
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        _uiState.value = _uiState.value.copy(
            currentScreen = screen,
            saveHealth = saveManager.getSaveHealth(),
            statusToast = null
        )
    }

    fun clearToast() {
        _uiState.value = _uiState.value.copy(statusToast = null)
    }

    fun testVoiceCoach() {
        val s = _uiState.value.profile.settings
        if (!s.voiceCoachEnabled || s.voiceCoachVolume < 0.25f) {
            updateSettings {
                it.copy(
                    voiceCoachEnabled = true,
                    voiceCoachVolume = maxOf(it.voiceCoachVolume, 0.96f)
                )
            }
        }
        voiceCoach.speakCue(VoiceCueId.SAMPLE_TEST, force = true)
    }

    fun testSfxAudio() {
        val s = _uiState.value.profile.settings
        if (s.sfxVolume < 0.25f) {
            updateSettings { it.copy(sfxVolume = 0.94f) }
        }
        soundEngine.play(SoundEffect.POWER_UP_SURGE)
    }

    fun toggleAudioQuick() {
        val s = _uiState.value.profile.settings
        val currentlyOn = s.sfxVolume > 0.05f || s.voiceCoachEnabled
        if (currentlyOn) {
            updateSettings {
                it.copy(
                    sfxVolume = 0f,
                    musicVolume = 0f,
                    voiceCoachEnabled = false
                )
            }
            _uiState.value = _uiState.value.copy(statusToast = "Audio Muted")
        } else {
            updateSettings {
                it.copy(
                    sfxVolume = 0.94f,
                    musicVolume = 0.72f,
                    voiceCoachEnabled = true,
                    voiceCoachVolume = 0.98f
                )
            }
            soundEngine.play(SoundEffect.POWER_UP_SURGE)
            _uiState.value = _uiState.value.copy(statusToast = "Audio & Voice ON!")
        }
    }

    fun selectMode(mode: GameMode) {
        if (!isModeUnlocked(mode, _uiState.value.profile)) {
            _uiState.value = _uiState.value.copy(statusToast = modeUnlockRequirement(mode))
            return
        }
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        val updatedProfile = _uiState.value.profile.copy(selectedMode = mode.name)
        persistProfile(updatedProfile)
        _uiState.value = _uiState.value.copy(selectedMode = mode, profile = updatedProfile)
    }

    fun selectPace(pace: RunPace) {
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        val updatedProfile = _uiState.value.profile.copy(selectedPace = pace.name)
        persistProfile(updatedProfile)
        _uiState.value = _uiState.value.copy(selectedPace = pace, profile = updatedProfile)
    }

    fun selectChallenge(modifier: ChallengeModifier) {
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        _uiState.value = _uiState.value.copy(selectedChallenge = modifier)
    }

    fun selectCharacter(def: CharacterDefinition) {
        val profile = _uiState.value.profile
        if (def.id.name !in profile.unlockedCharacters) return
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        val updated = profile.copy(selectedCharacter = def.id.name)
        persistProfile(updated)
        _uiState.value = _uiState.value.copy(selectedCharacter = def.id, profile = updated)
    }

    fun unlockCharacter(def: CharacterDefinition) {
        val profile = _uiState.value.profile
        if (def.id.name in profile.unlockedCharacters) return
        if (profile.totalCoins < def.unlockCost) {
            _uiState.value = _uiState.value.copy(statusToast = "Need ${def.unlockCost - profile.totalCoins} more Coins")
            return
        }
        val updated = profile.copy(
            totalCoins = profile.totalCoins - def.unlockCost,
            unlockedCharacters = profile.unlockedCharacters + def.id.name,
            unlockedWeapons = (profile.unlockedWeapons + def.startingWeapon.name).distinct(),
            selectedCharacter = def.id.name
        )
        persistProfile(updated)
        soundEngine.play(SoundEffect.LEVEL_UP)
        _uiState.value = _uiState.value.copy(
            profile = updated,
            selectedCharacter = def.id,
            statusToast = "${def.name} unlocked!"
        )
    }

    fun selectWorld(def: WorldDefinition) {
        val profile = _uiState.value.profile
        if (def.id.name !in profile.unlockedWorlds) return
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        val updated = profile.copy(selectedWorld = def.id.name)
        persistProfile(updated)
        _uiState.value = _uiState.value.copy(selectedWorld = def.id, profile = updated)
    }

    fun unlockWorld(def: WorldDefinition) {
        val profile = _uiState.value.profile
        if (def.id.name in profile.unlockedWorlds) return
        if (profile.totalCoins < def.unlockCost) {
            _uiState.value = _uiState.value.copy(statusToast = "Need ${def.unlockCost - profile.totalCoins} more Coins")
            return
        }
        val updated = profile.copy(
            totalCoins = profile.totalCoins - def.unlockCost,
            unlockedWorlds = profile.unlockedWorlds + def.id.name,
            selectedWorld = def.id.name
        )
        persistProfile(updated)
        soundEngine.play(SoundEffect.LEVEL_UP)
        _uiState.value = _uiState.value.copy(
            profile = updated,
            selectedWorld = def.id,
            statusToast = "${def.name} unlocked!"
        )
    }

    fun startNewRun() {
        val s = _uiState.value
        val world = GameCatalog.worldById(s.selectedWorld)
        val hero = GameCatalog.characterById(s.selectedCharacter)
        val challenge = if (s.selectedMode == GameMode.CHALLENGE) s.selectedChallenge else null
        saveManager.clearActiveRun()
        runCompletionCommitted = false
        val engine = SurvivalEngine(
            mode = s.selectedMode,
            worldDef = world,
            characterDef = hero,
            pace = s.selectedPace,
            challengeModifier = challenge,
            profile = s.profile,
            soundEngine = soundEngine
        )
        activeEngine = engine
        soundEngine.inCombat = true
        soundEngine.play(SoundEffect.POWER_UP_SURGE)
        _uiState.value = s.copy(
            currentScreen = AppScreen.GAME_ARENA,
            savedActiveRun = null,
            hud = engine.snapshotHud(),
            isPaused = false,
            upgradeChoices = emptyList(),
            chestReward = null,
            runSummary = null,
            statusToast = null
        )
    }

    fun resumeSavedRun() {
        val saved = _uiState.value.savedActiveRun ?: return
        val mode = runCatching { GameMode.valueOf(saved.modeName) }.getOrDefault(GameMode.STORY_CAMPAIGN)
        val world = GameCatalog.worldByName(saved.worldId)
        val hero = GameCatalog.characterByName(saved.characterId)
        val pace = runCatching { RunPace.valueOf(saved.paceName) }.getOrDefault(RunPace.QUICK)
        val challenge = saved.challengeModifier?.let { runCatching { ChallengeModifier.valueOf(it) }.getOrNull() }
        runCompletionCommitted = false
        val engine = SurvivalEngine(
            mode = mode,
            worldDef = world,
            characterDef = hero,
            pace = pace,
            challengeModifier = challenge,
            profile = _uiState.value.profile,
            soundEngine = soundEngine
        )
        engine.restoreFromSavedRun(saved)
        activeEngine = engine
        soundEngine.inCombat = true
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        _uiState.value = _uiState.value.copy(
            currentScreen = AppScreen.GAME_ARENA,
            selectedMode = mode,
            selectedWorld = world.id,
            selectedCharacter = hero.id,
            selectedPace = pace,
            hud = engine.snapshotHud(),
            isPaused = false,
            upgradeChoices = emptyList(),
            chestReward = null,
            runSummary = null
        )
    }

    fun syncHudFromEngine() {
        val engine = activeEngine ?: return

        // Dispatch live tactical voice callouts through Gemini 3.1 Flash TTS + local cache
        engine.tacticalDirector.consumePendingVoiceCue()?.let { cue ->
            if (_uiState.value.profile.settings.voiceCoachEnabled) {
                voiceCoach.speakCue(cue)
            }
        }

        // Persist first-run onboarding completion once player masters Move -> Strike -> Slide
        if (engine.tacticalDirector.onboardingJustCompleted && !_uiState.value.profile.completedOnboarding) {
            val updated = _uiState.value.profile.copy(completedOnboarding = true)
            persistProfile(updated)
            _uiState.value = _uiState.value.copy(profile = updated)
        }

        soundEngine.inCombat = !engine.isPaused &&
            !engine.isFinished &&
            !engine.awaitingLevelUp &&
            engine.pendingChestReward == null

        if (engine.isFinished && !runCompletionCommitted) {
            commitRunCompletion(engine)
            return
        }

        // Push live Co-op position, scoreboard kills/coins & shared Stage Big Killer Boss HP to Firestore (~4Hz)
        if (engine.coopActive && engine.coopRoomCode.isNotBlank()) {
            val nowMs = System.currentTimeMillis()
            if (nowMs - lastTelemetryPushMs >= 240L || engine.coopBossDamageDirty) {
                lastTelemetryPushMs = nowMs
                val pushBoss = engine.coopBossDamageDirty
                engine.coopBossDamageDirty = false
                val activeBoss = engine.activeStageBigKiller()
                val bossHpToPush = if (pushBoss) (activeBoss?.hp ?: 0f) else null
                val bossDefeatedToPush = if (pushBoss) engine.destinationDirector.stageBigKillerDefeated else null
                viewModelScope.launch {
                    if (engine.coopIsHost) {
                        coopRepo.pushHostTelemetry(
                            roomId = engine.coopRoomCode,
                            x = engine.playerX,
                            y = engine.playerY,
                            hp = engine.playerHp,
                            maxHp = engine.playerMaxHp,
                            kills = engine.kills,
                            coins = engine.totalRawCoinsCollected,
                            facingRight = engine.facingRight,
                            armorId = engine.equippedArmorDef.id.name,
                            bossHp = bossHpToPush,
                            bossDefeated = bossDefeatedToPush
                        )
                    } else {
                        coopRepo.pushGuestTelemetry(
                            roomId = engine.coopRoomCode,
                            x = engine.playerX,
                            y = engine.playerY,
                            hp = engine.playerHp,
                            maxHp = engine.playerMaxHp,
                            kills = engine.kills,
                            coins = engine.totalRawCoinsCollected,
                            facingRight = engine.facingRight,
                            armorId = engine.equippedArmorDef.id.name,
                            bossHp = bossHpToPush,
                            bossDefeated = bossDefeatedToPush
                        )
                    }
                }
            }
        }

        _uiState.value = _uiState.value.copy(
            hud = engine.snapshotHud(),
            isPaused = engine.isPaused,
            upgradeChoices = if (engine.awaitingLevelUp) engine.pendingUpgradeChoices else emptyList(),
            chestReward = engine.pendingChestReward
        )
    }

    fun togglePause(paused: Boolean) {
        val engine = activeEngine ?: return
        if (engine.isFinished) return
        engine.isPaused = paused
        soundEngine.inCombat = !paused && !engine.awaitingLevelUp
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        _uiState.value = _uiState.value.copy(isPaused = paused)
    }

    fun chooseUpgrade(choice: UpgradeChoice) {
        val engine = activeEngine ?: return
        engine.applyUpgradeChoice(choice)
        syncHudFromEngine()
    }

    fun openArmoryOffers() {
        val engine = activeEngine ?: return
        engine.openArmoryOffers()
        syncHudFromEngine()
    }

    fun closeArmoryOffers() {
        val engine = activeEngine ?: return
        engine.closeArmoryOffers()
        syncHudFromEngine()
    }

    fun buyInRunHpWithCoins() {
        val engine = activeEngine ?: return
        if (!engine.buyInRunHpUpgrade()) {
            _uiState.value = _uiState.value.copy(statusToast = "Need ${engine.coinShopHpCost()} Coins for +35 HP!")
        }
        syncHudFromEngine()
    }

    fun buyInRunArmorWithCoins() {
        val engine = activeEngine ?: return
        if (!engine.buyInRunArmorUpgrade()) {
            _uiState.value = _uiState.value.copy(statusToast = "Need ${engine.coinShopArmorCost()} Coins for +3 Armor!")
        }
        syncHudFromEngine()
    }

    fun buyInRunWeaponWithCoins() {
        val engine = activeEngine ?: return
        if (!engine.buyInRunWeaponUpgrade()) {
            _uiState.value = _uiState.value.copy(statusToast = "Need ${engine.coinShopWeaponCost()} Coins or weapon maxed!")
        }
        syncHudFromEngine()
    }

    fun triggerArmorDesignShot() {
        val engine = activeEngine ?: return
        engine.triggerArmorDesignShot()
        syncHudFromEngine()
    }

    fun triggerMissileLaunch() {
        val engine = activeEngine ?: return
        engine.triggerMissileLaunch()
        syncHudFromEngine()
    }

    fun recruitClanUnit(kind: AllyKind? = null) {
        val engine = activeEngine ?: return
        val target = kind ?: engine.clanArmy.nextRecommendedKind(engine.spendableCoins())
        val ok = engine.recruitClanUnit(target)
        if (!ok && engine.clanArmy.activeUnitCount < com.example.game.engine.ClanArmySystem.MAX_ALLIES) {
            _uiState.value = _uiState.value.copy(statusToast = "${target.nepaliName} को लागि ${target.coinCost} Coins चाहिन्छ!")
        }
        syncHudFromEngine()
    }

    fun rallyClanArmy() {
        val engine = activeEngine ?: return
        engine.rallyClanArmy()
        syncHudFromEngine()
    }

    fun selectInRunArmor(armorId: ArmorId) {
        val engine = activeEngine ?: return
        engine.selectInRunArmor(armorId)
        syncHudFromEngine()
    }

    fun proceedToNextRound() {
        val engine = activeEngine ?: return
        engine.proceedToNextRound()
        if (engine.coopActive && engine.coopIsHost && engine.coopRoomCode.isNotBlank()) {
            val nextStage = engine.destinationDirector.stageNumber
            val nextSeed = engine.destinationDirector.stageSeedOverride ?: Random.nextInt(1000, 999_999)
            viewModelScope.launch {
                coopRepo.pushHostTelemetry(
                    roomId = engine.coopRoomCode,
                    x = engine.playerX,
                    y = engine.playerY,
                    hp = engine.playerHp,
                    maxHp = engine.playerMaxHp,
                    kills = engine.kills,
                    coins = engine.totalRawCoinsCollected,
                    facingRight = engine.facingRight,
                    armorId = engine.equippedArmorDef.id.name,
                    bossHp = CoopRepository.stageBigKillerMaxHp(nextStage),
                    bossDefeated = false,
                    stageNumber = nextStage,
                    stageSeed = nextSeed,
                    bossName = CoopRepository.stageBigKillerName(nextStage),
                    bossMaxHp = CoopRepository.stageBigKillerMaxHp(nextStage)
                )
            }
        }
        syncHudFromEngine()
    }

    fun rerollUpgrades() {
        val engine = activeEngine ?: return
        engine.rerollUpgrades()
        syncHudFromEngine()
    }

    fun claimChestReward() {
        val engine = activeEngine ?: return
        engine.claimPendingChest()
        syncHudFromEngine()
    }

    fun triggerSpecial() {
        activeEngine?.triggerSpecialAbility()
    }

    fun triggerSlide() {
        activeEngine?.triggerSlide()
    }

    fun triggerSpeedBoost() {
        activeEngine?.triggerSpeedBoost()
        syncHudFromEngine()
    }

    fun triggerFastStrike() {
        activeEngine?.triggerFastStrike()
    }

    fun saveAndExitRun() {
        val engine = activeEngine ?: return
        if (engine.mode == GameMode.TRAINING) {
            abandonRun()
            return
        }
        val snapshot = engine.toSavedActiveRun()
        saveManager.saveActiveRun(snapshot)
        voiceCoach.stopPlayback()
        soundEngine.inCombat = false
        activeEngine = null
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        _uiState.value = _uiState.value.copy(
            currentScreen = AppScreen.MAIN_MENU,
            savedActiveRun = snapshot,
            saveHealth = saveManager.getSaveHealth(),
            isPaused = false,
            upgradeChoices = emptyList(),
            chestReward = null,
            runSummary = null,
            statusToast = "Run saved offline — resume anytime!"
        )
    }

    fun abandonRun() {
        val engine = activeEngine
        var updatedProfile = _uiState.value.profile
        if (engine != null && engine.mode != GameMode.TRAINING && !runCompletionCommitted) {
            val netCoins = engine.coinsCollected - engine.coinsSpentInRun
            if (netCoins != 0) {
                updatedProfile = updatedProfile.copy(
                    totalCoins = (updatedProfile.totalCoins + netCoins).coerceAtLeast(0)
                )
                persistProfile(updatedProfile)
            }
        }
        if (engine?.coopActive == true) {
            leaveCoopRoom()
        }
        saveManager.clearActiveRun()
        voiceCoach.stopPlayback()
        soundEngine.inCombat = false
        activeEngine = null
        soundEngine.play(SoundEffect.BUTTON_CLICK)
        _uiState.value = _uiState.value.copy(
            currentScreen = AppScreen.MAIN_MENU,
            profile = updatedProfile,
            savedActiveRun = null,
            saveHealth = saveManager.getSaveHealth(),
            isPaused = false,
            upgradeChoices = emptyList(),
            chestReward = null,
            runSummary = null
        )
    }

    fun restartCurrentRun() {
        startNewRun()
    }

    private fun commitRunCompletion(engine: SurvivalEngine) {
        runCompletionCommitted = true
        soundEngine.inCombat = false
        saveManager.clearActiveRun()

        var profile = _uiState.value.profile
        var newlyUnlockedWorldName: String? = null

        // Unlock next campaign world & reward weapon on victory
        var worlds = profile.unlockedWorlds.toMutableList()
        var weapons = profile.unlockedWeapons.toMutableList()
        if (engine.isVictory && engine.mode != GameMode.TRAINING) {
            if (engine.worldDef.rewardWeaponId.name !in weapons) {
                weapons += engine.worldDef.rewardWeaponId.name
            }
            val nextWorld = GameCatalog.worlds.firstOrNull { it.index == engine.worldDef.index + 1 }
            if (nextWorld != null && nextWorld.id.name !in worlds) {
                worlds += nextWorld.id.name
                newlyUnlockedWorldName = nextWorld.name
            }
        }

        val summary = engine.buildRunSummary(newlyUnlockedWorldName)

        // Merge enemy kill counts
        val mergedKills = profile.enemyKillsById.toMutableMap()
        for ((eid, count) in engine.sessionEnemyKills) {
            mergedKills[eid] = (mergedKills[eid] ?: 0) + count
        }

        val mergedEvos = (profile.discoveredEvolutions + engine.newlyDiscoveredEvolutions).distinct()

        val netRunCoins = (summary.coinsEarned - engine.coinsSpentInRun)
        profile = profile.copy(
            totalCoins = (profile.totalCoins + netRunCoins).coerceAtLeast(0),
            unlockedWorlds = worlds,
            unlockedWeapons = weapons,
            discoveredEvolutions = mergedEvos,
            enemyKillsById = mergedKills,
            totalKills = profile.totalKills + summary.kills,
            totalRuns = profile.totalRuns + 1,
            totalVictories = profile.totalVictories + if (summary.victory) 1 else 0,
            totalBossesDefeated = profile.totalBossesDefeated + summary.bossesDefeated,
            highestLevelReached = maxOf(profile.highestLevelReached, summary.levelReached),
            longestSurvivalSec = maxOf(profile.longestSurvivalSec, summary.durationSec.toInt())
        )

        if (engine.mode != GameMode.TRAINING) {
            val record = LocalRunRecord(
                id = UUID.randomUUID().toString(),
                timestampMs = System.currentTimeMillis(),
                modeName = engine.mode.displayName,
                worldId = engine.worldDef.id.name,
                characterId = engine.characterDef.id.name,
                victory = summary.victory,
                durationSec = summary.durationSec,
                kills = summary.kills,
                levelReached = summary.levelReached,
                coinsEarned = summary.coinsEarned
            )
            profile = leaderboardService.recordRun(profile, record)
        }

        persistProfile(profile)
        _uiState.value = _uiState.value.copy(
            profile = profile,
            savedActiveRun = null,
            saveHealth = saveManager.getSaveHealth(),
            hud = engine.snapshotHud(),
            runSummary = summary,
            isPaused = false,
            upgradeChoices = emptyList(),
            chestReward = null
        )
    }

    // --- Permanent Armor Shop & Skill Tree ---
    fun buyOrEquipArmor(def: ArmorDefinition) {
        val profile = _uiState.value.profile
        val owned = def.id.name in profile.ownedArmors
        if (owned) {
            val updated = profile.copy(equippedArmor = def.id.name)
            persistProfile(updated)
            soundEngine.play(SoundEffect.BUTTON_CLICK)
            _uiState.value = _uiState.value.copy(
                profile = updated,
                statusToast = "${def.name} equipped! (+${def.bonusMaxHp.toInt()} HP, +${def.bonusArmor.toInt()} Armor)"
            )
            return
        }
        if (profile.totalCoins < def.cost) {
            _uiState.value = _uiState.value.copy(statusToast = "Need ${def.cost - profile.totalCoins} more Coins!")
            return
        }
        val updated = profile.copy(
            totalCoins = profile.totalCoins - def.cost,
            ownedArmors = (profile.ownedArmors + def.id.name).distinct(),
            equippedArmor = def.id.name
        )
        persistProfile(updated)
        soundEngine.play(SoundEffect.EVOLUTION)
        _uiState.value = _uiState.value.copy(
            profile = updated,
            statusToast = "${def.name} bought & equipped! (+${def.bonusMaxHp.toInt()} HP)"
        )
    }

    fun buyPermanentUpgrade(def: PermanentUpgradeDefinition) {
        val profile = _uiState.value.profile
        val currentRank = profile.permanentUpgrades[def.id.name] ?: 0
        if (currentRank >= def.maxRank) return
        val cost = GameCatalog.upgradeCost(def, currentRank)
        if (profile.totalCoins < cost) {
            _uiState.value = _uiState.value.copy(statusToast = "Need ${cost - profile.totalCoins} more Coins")
            return
        }
        val nextMap = profile.permanentUpgrades.toMutableMap()
        nextMap[def.id.name] = currentRank + 1
        val updated = profile.copy(
            totalCoins = profile.totalCoins - cost,
            permanentUpgrades = nextMap
        )
        persistProfile(updated)
        soundEngine.play(SoundEffect.LEVEL_UP)
        _uiState.value = _uiState.value.copy(
            profile = updated,
            statusToast = "${def.name} Lv.${currentRank + 1} (${def.bonusPerRankLabel})!"
        )
    }

    fun refundAllUpgrades() {
        val profile = _uiState.value.profile
        if (profile.permanentUpgrades.isEmpty()) return
        var refund = 0
        for ((key, rank) in profile.permanentUpgrades) {
            val def = GameCatalog.permanentUpgrades.firstOrNull { it.id.name == key } ?: continue
            for (r in 0 until rank) {
                refund += GameCatalog.upgradeCost(def, r)
            }
        }
        val updated = profile.copy(
            totalCoins = profile.totalCoins + refund,
            permanentUpgrades = emptyMap()
        )
        persistProfile(updated)
        soundEngine.play(SoundEffect.XP_PICKUP)
        _uiState.value = _uiState.value.copy(
            profile = updated,
            statusToast = "Refunded $refund Coins!"
        )
    }

    // --- Achievements ---
    fun claimAchievement(def: AchievementDefinition) {
        val profile = _uiState.value.profile
        if (!achievementService.isUnlocked(profile, def) || achievementService.isClaimed(profile, def)) return
        val updated = profile.copy(
            totalCoins = profile.totalCoins + def.rewardCoins,
            claimedAchievements = profile.claimedAchievements + def.id
        )
        persistProfile(updated)
        soundEngine.play(SoundEffect.EVOLUTION)
        _uiState.value = _uiState.value.copy(
            profile = updated,
            statusToast = "+${def.rewardCoins} Coins claimed!"
        )
    }

    // --- Settings ---
    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        val profile = _uiState.value.profile
        val wasEnabled = profile.settings.voiceCoachEnabled
        val prevLang = profile.settings.voiceLanguage
        val nextSettings = transform(profile.settings)
        soundEngine.sfxVolume = nextSettings.sfxVolume
        soundEngine.musicVolume = nextSettings.musicVolume
        voiceCoach.enabled = nextSettings.voiceCoachEnabled
        voiceCoach.volume = nextSettings.voiceCoachVolume
        voiceCoach.voiceLanguage = VoiceLanguage.fromName(nextSettings.voiceLanguage)
        if (!nextSettings.voiceCoachEnabled) {
            voiceCoach.stopPlayback()
        } else if (!wasEnabled || prevLang != nextSettings.voiceLanguage) {
            voiceCoach.prefetchCoreCues()
        }
        activeEngine?.settings = nextSettings
        val updated = profile.copy(settings = nextSettings)
        persistProfile(updated)
        _uiState.value = _uiState.value.copy(profile = updated)
    }

    fun resetAllProgress() {
        voiceCoach.stopPlayback()
        soundEngine.inCombat = false
        activeEngine = null
        val fresh = saveManager.resetProfile()
        soundEngine.sfxVolume = fresh.settings.sfxVolume
        soundEngine.musicVolume = fresh.settings.musicVolume
        voiceCoach.enabled = fresh.settings.voiceCoachEnabled
        voiceCoach.volume = fresh.settings.voiceCoachVolume
        voiceCoach.voiceLanguage = VoiceLanguage.fromName(fresh.settings.voiceLanguage)
        _uiState.value = _uiState.value.copy(
            currentScreen = AppScreen.SETTINGS,
            profile = fresh,
            savedActiveRun = null,
            saveHealth = saveManager.getSaveHealth(),
            voiceCoachStatus = voiceCoach.status.value,
            statusToast = "Local save profile reset."
        )
    }

    private fun persistProfile(profile: PlayerProfile) {
        saveManager.saveProfile(profile)
        viewModelScope.launch {
            cloudProfileRepo.syncProfileToCloud(currentUser, profile)
        }
    }
}
