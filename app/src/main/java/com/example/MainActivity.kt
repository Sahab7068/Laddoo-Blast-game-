package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdPlacement
import com.example.ads.RewardOffer
import com.example.data.SavedProgress
import com.example.game.GameViewModel
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.ui.components.RewardedOptInDialog
import com.example.ui.screens.AdMobReportScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LevelSelectScreen
import com.example.ui.screens.SettingsPrivacyScreen
import com.example.ui.theme.LaddooBlastTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

enum class AppScreen {
    HOME,
    LEVELS,
    GAMEPLAY,
    SETTINGS,
    ADMOB_REPORT
}

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as LaddooBlastApp

        // Start UMP Consent & non-blocking AdMob initialization on cold start
        app.appScope.launch {
            val saved = app.progressStore.progress.first()
            app.adManager.startConsentAndInitialize(
                activity = this@MainActivity,
                audienceMode = saved.audienceMode
            )
        }

        setContent {
            LaddooBlastTheme {
                LaddooBlastRoot(
                    activity = this,
                    app = app
                )
            }
        }
    }
}

@Composable
private fun LaddooBlastRoot(
    activity: ComponentActivity,
    app: LaddooBlastApp,
    gameViewModel: GameViewModel = viewModel()
) {
    val progress by app.progressStore.progress.collectAsStateWithLifecycle(initialValue = SavedProgress())
    val adSnapshot by app.adManager.state.collectAsStateWithLifecycle()
    val gameState by gameViewModel.uiState.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var currentScreen by remember { mutableStateOf(AppScreen.HOME) }
    var pendingRewardOffer by remember { mutableStateOf<RewardOffer?>(null) }
    var pendingBonusLaunchAfterReward by remember { mutableStateOf(false) }

    // Wire GameViewModel callbacks to DataStore & AdMob frequency counter
    LaunchedEffect(Unit) {
        gameViewModel.bindCallbacks(
            onLevelWon = { level, stars, coins ->
                scope.launch {
                    app.progressStore.recordLevelWin(
                        levelNumber = level.number,
                        stars = stars,
                        coinsEarned = coins,
                        isBonusChallenge = level.isBonusChallenge
                    )
                    app.adManager.recordLevelCompleted()
                }
            },
            onConsumeHammer = {
                app.progressStore.consumeHammer()
            }
        )
    }

    // Strict active gameplay lock: NEVER show App Open or Interstitial during active puzzle play
    LaunchedEffect(currentScreen, gameState.phase) {
        val isActivePuzzle = currentScreen == AppScreen.GAMEPLAY &&
            gameState.phase == com.example.game.GamePhase.PLAYING
        app.adManager.setActiveGameplay(isActivePuzzle)
    }

    fun openLevel(level: LevelDefinition) {
        gameViewModel.startLevel(level)
        currentScreen = AppScreen.GAMEPLAY
    }

    fun navigateAfterLevelTransition(
        placement: AdPlacement,
        targetAction: () -> Unit
    ) {
        // Interstitial only eligible at approved natural transitions after a completed level
        app.adManager.maybeShowInterstitial(placement) { _, _ ->
            targetAction()
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding() * 0f) // screens handle safeDrawingPadding cleanly
        ) {
            when (currentScreen) {
                AppScreen.HOME -> HomeScreen(
                    progress = progress,
                    adSnapshot = adSnapshot,
                    onPlayNext = {
                        openLevel(LevelCatalog.byNumber(progress.highestUnlockedLevel))
                    },
                    onOpenLevels = {
                        currentScreen = AppScreen.LEVELS
                    },
                    onOpenBonusChallenge = {
                        pendingBonusLaunchAfterReward = true
                        pendingRewardOffer = RewardOffer(
                            id = "bonus_challenge_${System.currentTimeMillis()}",
                            placement = AdPlacement.BONUS_CHALLENGE_OPT_IN,
                            title = "Golden Bonus Thali",
                            description = "This is an optional Rewarded Interstitial ad. Watch to claim a free Hammer booster and start the high-reward Bonus Thali challenge!",
                            bonusCoins = 0,
                            bonusHammers = 1,
                            bonusEventPoints = 50
                        )
                    },
                    onOpenSettings = {
                        currentScreen = AppScreen.SETTINGS
                    },
                    onOpenAdMobReport = {
                        app.adManager.refreshSnapshot()
                        currentScreen = AppScreen.ADMOB_REPORT
                    }
                )

                AppScreen.LEVELS -> LevelSelectScreen(
                    progress = progress,
                    onSelectLevel = { level -> openLevel(level) },
                    onBack = { currentScreen = AppScreen.HOME }
                )

                AppScreen.GAMEPLAY -> GameplayScreen(
                    state = gameState,
                    progress = progress,
                    onCellTap = gameViewModel::onCellTapped,
                    onSwipe = gameViewModel::onSwipe,
                    onTogglePause = gameViewModel::togglePause,
                    onToggleHammer = {
                        val toggled = gameViewModel.toggleHammerMode(progress.hammers)
                        if (!toggled && progress.hammers <= 0) {
                            scope.launch {
                                snackbarHostState.showSnackbar("No hammers left! Tap +1 (Ad) for an optional free booster.")
                            }
                        }
                    },
                    onRequestFreeHammerAd = {
                        pendingBonusLaunchAfterReward = false
                        pendingRewardOffer = RewardOffer(
                            id = "hammer_${System.currentTimeMillis()}",
                            placement = AdPlacement.FREE_BOOSTER_OPT_IN,
                            title = "Free Hammer Booster",
                            description = "Optional Rewarded Interstitial ad. Complete the short video to add 1 Hammer booster to your tray.",
                            bonusCoins = 0,
                            bonusHammers = 1
                        )
                    },
                    onRequestPostLevelRewardAd = {
                        pendingBonusLaunchAfterReward = false
                        pendingRewardOffer = RewardOffer(
                            id = "post_level_${gameState.level.number}_${System.currentTimeMillis()}",
                            placement = AdPlacement.POST_LEVEL_REWARD,
                            title = "Extra Sweet Bonus",
                            description = "Celebrate your win! Watch an optional video ad to earn bonus coins and a Hammer booster.",
                            bonusCoins = 150,
                            bonusHammers = 1,
                            bonusEventPoints = 25
                        )
                    },
                    onNextLevel = {
                        val nextNum = (gameState.level.number + 1).coerceAtMost(LevelCatalog.levels.size)
                        navigateAfterLevelTransition(AdPlacement.LEVEL_COMPLETE) {
                            openLevel(LevelCatalog.byNumber(nextNum))
                        }
                    },
                    onRetryLevel = {
                        openLevel(gameState.level)
                    },
                    onReturnToLevels = {
                        val fromCompleted = gameState.phase == com.example.game.GamePhase.WON
                        if (fromCompleted) {
                            navigateAfterLevelTransition(AdPlacement.RETURN_TO_LEVELS) {
                                currentScreen = AppScreen.LEVELS
                            }
                        } else {
                            currentScreen = AppScreen.LEVELS
                        }
                    },
                    onReturnHome = {
                        currentScreen = AppScreen.HOME
                    }
                )

                AppScreen.SETTINGS -> SettingsPrivacyScreen(
                    progress = progress,
                    adSnapshot = adSnapshot,
                    onToggleSound = { enabled ->
                        app.soundEffects.enabled = enabled
                        scope.launch { app.progressStore.setSoundEnabled(enabled) }
                    },
                    onToggleHaptics = { enabled ->
                        scope.launch { app.progressStore.setHapticsEnabled(enabled) }
                    },
                    onSelectAudienceMode = { mode ->
                        app.adManager.setAudienceMode(mode)
                        scope.launch { app.progressStore.setAudienceMode(mode) }
                    },
                    onOpenPrivacyOptions = {
                        app.adManager.openPrivacyOptionsForm(activity) { message ->
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        }
                    },
                    onOpenAdMobReport = {
                        app.adManager.refreshSnapshot()
                        currentScreen = AppScreen.ADMOB_REPORT
                    },
                    onBack = { currentScreen = AppScreen.HOME }
                )

                AppScreen.ADMOB_REPORT -> AdMobReportScreen(
                    snapshot = adSnapshot,
                    onToggleOfflineSim = { enabled ->
                        app.adManager.setOfflineSimulation(enabled)
                    },
                    onRefreshAndPreload = {
                        app.adManager.preloadAll()
                        app.adManager.refreshSnapshot()
                        scope.launch { snackbarHostState.showSnackbar("Ad preload requested.") }
                    },
                    onBack = { currentScreen = AppScreen.HOME }
                )
            }
        }
    }

    // Mandatory Rewarded Interstitial Opt-In Intro Dialog
    val offer = pendingRewardOffer
    if (offer != null) {
        RewardedOptInDialog(
            offer = offer,
            adReady = app.adManager.isRewardedAdReady(),
            isOnline = adSnapshot.isOnline,
            onWatchAd = {
                val launchBonus = pendingBonusLaunchAfterReward
                pendingRewardOffer = null
                pendingBonusLaunchAfterReward = false

                app.adManager.showRewardedInterstitial(
                    offer = offer,
                    userExplicitlyOptedIn = true,
                    onRewardEarned = { earned ->
                        scope.launch {
                            app.progressStore.grantBonusReward(
                                coins = earned.bonusCoins,
                                hammers = earned.bonusHammers,
                                eventPoints = earned.bonusEventPoints
                            )
                            if (offer.placement == AdPlacement.POST_LEVEL_REWARD) {
                                gameViewModel.markBonusClaimed()
                            }
                            snackbarHostState.showSnackbar("Reward unlocked! Thank you for watching.")
                        }
                    },
                    onClosed = { granted, notice ->
                        if (granted && launchBonus) {
                            openLevel(LevelCatalog.bonusChallenge)
                        } else if (!granted && notice != null) {
                            scope.launch { snackbarHostState.showSnackbar(notice) }
                        }
                    }
                )
            },
            onDecline = {
                val launchBonus = pendingBonusLaunchAfterReward
                pendingRewardOffer = null
                pendingBonusLaunchAfterReward = false
                if (launchBonus) {
                    // Player declined the optional ad — let them enjoy the Bonus Thali anyway with no penalty!
                    scope.launch {
                        snackbarHostState.showSnackbar("Skipped optional ad — enjoy the game!")
                    }
                }
            }
        )
    }
}
