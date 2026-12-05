package com.example

import android.app.Application
import android.media.AudioManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.ai.configureAppCheck
import com.example.game.firebase.AuthManager
import com.example.game.ui.AppScreen
import com.example.game.ui.AuthScreen
import com.example.game.ui.CodexScreen
import com.example.game.ui.CoopLobbyScreen
import com.example.game.ui.GameArenaScreen
import com.example.game.ui.GameViewModel
import com.example.game.ui.GameViewModelFactory
import com.example.game.ui.MainMenuScreen
import com.example.game.ui.PreRunSetupScreen
import com.example.game.ui.SettingsScreen
import com.example.game.ui.SkillTreeScreen
import com.example.ui.theme.AbyssBlack
import com.example.ui.theme.ArcaneGold
import com.example.ui.theme.EquationSurvivorTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        // Route device volume rocker directly to Media Audio (SFX + Battle Beat + Voice Coach)
        volumeControlStream = AudioManager.STREAM_MUSIC

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            EquationSurvivorTheme {
                EquationSurvivorRoot()
            }
        }
    }
}

@Composable
fun EquationSurvivorRoot() {
    val currentUser by AuthManager.authStateFlow().collectAsStateWithLifecycle(
        initialValue = Firebase.auth.currentUser
    )

    if (currentUser == null) {
        AuthScreen()
    } else {
        val signedInUser = currentUser!!
        key(signedInUser.uid) {
            EquationSurvivorApp(currentUser = signedInUser)
        }
    }
}

@Composable
fun EquationSurvivorApp(
    currentUser: FirebaseUser
) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val coroutineScope = rememberCoroutineScope()
    val viewModel: GameViewModel = viewModel(
        key = currentUser.uid,
        factory = GameViewModelFactory(application, currentUser)
    )
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.statusToast) {
        if (uiState.statusToast != null) {
            delay(2400)
            viewModel.clearToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (uiState.currentScreen) {
            AppScreen.MAIN_MENU -> MainMenuScreen(
                uiState = uiState,
                claimableAchievements = viewModel.achievementService.claimableCount(uiState.profile),
                onEnterArena = { viewModel.navigateTo(AppScreen.PRE_RUN_SETUP) },
                onOpenCoopLobby = { viewModel.navigateTo(AppScreen.COOP_LOBBY) },
                onResumeRun = { viewModel.resumeSavedRun() },
                onOpenSkillTree = { viewModel.navigateTo(AppScreen.SKILL_TREE) },
                onOpenCodex = { viewModel.navigateTo(AppScreen.CODEX) },
                onOpenSettings = { viewModel.navigateTo(AppScreen.SETTINGS) },
                onSelectLanguage = { viewModel.setVoiceLanguage(it) },
                onSignOut = {
                    coroutineScope.launch {
                        AuthManager.signOut(context)
                    }
                }
            )

            AppScreen.PRE_RUN_SETUP -> PreRunSetupScreen(
                uiState = uiState,
                onBack = { viewModel.navigateTo(AppScreen.MAIN_MENU) },
                onOpenShop = { viewModel.navigateTo(AppScreen.SKILL_TREE) },
                onSelectMode = { viewModel.selectMode(it) },
                onSelectPace = { viewModel.selectPace(it) },
                onSelectChallenge = { viewModel.selectChallenge(it) },
                onSelectCharacter = { viewModel.selectCharacter(it) },
                onUnlockCharacter = { viewModel.unlockCharacter(it) },
                onSelectWorld = { viewModel.selectWorld(it) },
                onUnlockWorld = { viewModel.unlockWorld(it) },
                onLaunchRun = { viewModel.startNewRun() }
            )

            AppScreen.COOP_LOBBY -> CoopLobbyScreen(
                uiState = uiState,
                onBack = { viewModel.navigateTo(AppScreen.MAIN_MENU) },
                onCreateRoom = { viewModel.createCoopRoom() },
                onJoinRoom = { viewModel.joinCoopRoom(it) },
                onLeaveRoom = { viewModel.leaveCoopRoom() },
                onStartCoopMatch = { viewModel.startCoopMatch() },
                onSelectLanguage = { viewModel.setVoiceLanguage(it) },
                onShowToast = { viewModel.showToast(it) }
            )

            AppScreen.GAME_ARENA -> {
                val engine = viewModel.activeEngine
                if (engine != null) {
                    GameArenaScreen(
                        engine = engine,
                        uiState = uiState,
                        onSyncHud = { viewModel.syncHudFromEngine() },
                        onTogglePause = { viewModel.togglePause(it) },
                        onChooseUpgrade = { viewModel.chooseUpgrade(it) },
                        onOpenArmoryOffers = { viewModel.openArmoryOffers() },
                        onCloseArmoryOffers = { viewModel.closeArmoryOffers() },
                        onRerollUpgrades = { viewModel.rerollUpgrades() },
                        onClaimChest = { viewModel.claimChestReward() },
                        onBuyInRunHp = { viewModel.buyInRunHpWithCoins() },
                        onBuyInRunArmor = { viewModel.buyInRunArmorWithCoins() },
                        onBuyInRunWeapon = { viewModel.buyInRunWeaponWithCoins() },
                        onProceedNextRound = { viewModel.proceedToNextRound() },
                        onTriggerSpecial = { viewModel.triggerSpecial() },
                        onTriggerSlide = { viewModel.triggerSlide() },
                        onTriggerSpeedBoost = { viewModel.triggerSpeedBoost() },
                        onTriggerFastStrike = { viewModel.triggerFastStrike() },
                        onTriggerArmorShot = { viewModel.triggerArmorDesignShot() },
                        onTriggerMissileLaunch = { viewModel.triggerMissileLaunch() },
                        onRecruitClanUnit = { viewModel.recruitClanUnit(it) },
                        onRallyClanArmy = { viewModel.rallyClanArmy() },
                        onSelectInRunArmor = { viewModel.selectInRunArmor(it) },
                        onToggleCoopMic = { viewModel.toggleCoopVoiceRecording() },
                        onSendCoopCallout = { viewModel.sendQuickCoopCallout(it) },
                        onToggleAudioQuick = { viewModel.toggleAudioQuick() },
                        onSaveAndExit = { viewModel.saveAndExitRun() },
                        onRestart = { viewModel.restartCurrentRun() },
                        onAbandon = { viewModel.abandonRun() }
                    )
                } else {
                    viewModel.navigateTo(AppScreen.MAIN_MENU)
                }
            }

            AppScreen.SKILL_TREE -> SkillTreeScreen(
                uiState = uiState,
                onBack = { viewModel.navigateTo(AppScreen.MAIN_MENU) },
                onBuyOrEquipArmor = { viewModel.buyOrEquipArmor(it) },
                onBuyUpgrade = { viewModel.buyPermanentUpgrade(it) },
                onRefundAll = { viewModel.refundAllUpgrades() }
            )

            AppScreen.CODEX -> CodexScreen(
                uiState = uiState,
                achievementService = viewModel.achievementService,
                onBack = { viewModel.navigateTo(AppScreen.MAIN_MENU) },
                onClaimAchievement = { viewModel.claimAchievement(it) }
            )

            AppScreen.SETTINGS -> SettingsScreen(
                uiState = uiState,
                onBack = { viewModel.navigateTo(AppScreen.MAIN_MENU) },
                onUpdateSettings = { viewModel.updateSettings(it) },
                onTestVoiceCoach = { viewModel.testVoiceCoach() },
                onTestSfx = { viewModel.testSfxAudio() },
                onResetProgress = { viewModel.resetAllProgress() }
            )
        }

        // Sleek floating status toast
        AnimatedVisibility(
            visible = uiState.statusToast != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = 56.dp, start = 24.dp, end = 24.dp)
        ) {
            uiState.statusToast?.let { toastText ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = AbyssBlack.copy(alpha = 0.92f),
                    border = BorderStroke(1.5.dp, ArcaneGold)
                ) {
                    Text(
                        text = toastText,
                        style = MaterialTheme.typography.labelLarge,
                        color = ArcaneGold,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
