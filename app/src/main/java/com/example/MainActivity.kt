package com.example

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppScreen
import com.example.game.GameViewModel
import com.example.game.ui.GameScreen
import com.example.game.ui.GarageScreen
import com.example.game.ui.LevelSelectScreen
import com.example.game.ui.MainMenuScreen
import com.example.game.ui.SettingsScreen
import com.example.ui.theme.SkylineRaiderTheme

class MainActivity : ComponentActivity() {

    private val gameViewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        hideSystemBars()

        setContent {
            SkylineRaiderTheme {
                val screen by gameViewModel.screen.collectAsStateWithLifecycle()
                val progress by gameViewModel.progress.collectAsStateWithLifecycle()
                val selectedWorld by gameViewModel.selectedWorld.collectAsStateWithLifecycle()
                val activeScenery by gameViewModel.activeScenery.collectAsStateWithLifecycle()
                val garageInitialTab by gameViewModel.garageInitialTab.collectAsStateWithLifecycle()

                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        val enteringGameplay = targetState == AppScreen.GAMEPLAY
                        if (enteringGameplay) {
                            (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(240))) togetherWith
                                fadeOut(tween(180))
                        } else {
                            (fadeIn(tween(220)) + slideInHorizontally(tween(240)) { it / 10 }) togetherWith
                                (fadeOut(tween(180)) + slideOutHorizontally(tween(200)) { -it / 12 })
                        }
                    },
                    label = "skyline_screen_transition",
                ) { activeScreen ->
                    when (activeScreen) {
                        AppScreen.MAIN_MENU -> MainMenuScreen(
                            progress = progress,
                            selectedScenery = activeScenery,
                            activeSkin = gameViewModel.activeSkin,
                            onPlay = gameViewModel::onPlayFromMenu,
                            onDailyChallenge = gameViewModel::startDailyChallenge,
                            onBossRush = gameViewModel::startBossRush,
                            onOpenDrones = { gameViewModel.openGarage(initialTab = 3) },
                            onOpenGarage = { gameViewModel.openGarage(initialTab = 0) },
                            onSelectScenery = { world -> gameViewModel.buyOrSelectScenery(world) },
                            onOpenSettings = { gameViewModel.openSettings(fromPause = false) },
                            onStartTutorial = gameViewModel::startTutorial,
                            onFreeFlight = { gameViewModel.startFreeFlight() },
                            onTimeTrial = { gameViewModel.startTimeTrial() },
                            onObstacleCourse = { gameViewModel.startObstacleCourse() },
                        )
                        AppScreen.LEVEL_SELECT -> LevelSelectScreen(
                            selectedWorld = selectedWorld,
                            progress = progress,
                            onSelectWorld = gameViewModel::selectWorldTab,
                            onSelectLevel = gameViewModel::playLevel,
                            onStartEndless = gameViewModel::startEndless,
                            onToggleAceMode = gameViewModel::toggleAceMode,
                            onOpenDrones = { gameViewModel.openGarage(initialTab = 3) },
                            onOpenGarage = { gameViewModel.openGarage(initialTab = 0) },
                            onBackToMenu = gameViewModel::openMainMenu,
                        )
                        AppScreen.GARAGE -> GarageScreen(
                            progress = progress,
                            onBuyUpgrade = gameViewModel::buyUpgrade,
                            onBuyOrEquipSkin = gameViewModel::buyOrEquipSkin,
                            onBuyOrSelectScenery = { world -> gameViewModel.buyOrSelectScenery(world) },
                            onUnlockSkill = gameViewModel::unlockSkill,
                            onEquipGear = gameViewModel::equipGear,
                            onClaimAchievement = gameViewModel::claimAchievement,
                            onBack = gameViewModel::closeGarage,
                            initialTab = garageInitialTab,
                        )
                        AppScreen.SETTINGS -> SettingsScreen(
                            settings = progress.settings,
                            onUpdateSettings = gameViewModel::updateSettings,
                            onBack = gameViewModel::closeSettings,
                        )
                        AppScreen.GAMEPLAY -> GameScreen(viewModel = gameViewModel)
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        gameViewModel.onAppPause()
    }

    override fun onResume() {
        super.onResume()
        gameViewModel.onAppResume()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemBars()
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }
}
