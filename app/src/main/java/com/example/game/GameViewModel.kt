package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.example.game.assets.DroneSkin
import com.example.game.assets.DroneSkinCatalog
import com.example.game.assets.WorldId
import com.example.game.audio.GameAudioManager
import com.example.game.audio.HapticFeedbackController
import com.example.game.data.GameSettings
import com.example.game.data.LevelCatalog
import com.example.game.data.LevelProgressStore
import com.example.game.data.ProgressSnapshot
import com.example.game.data.RpgCatalog
import com.example.game.data.SharedPrefsProgressStorage
import com.example.game.data.UpgradeType
import com.example.game.engine.GameEngine
import com.example.game.model.AudioCue
import com.example.game.model.GamePhase
import com.example.game.model.HapticCue
import com.example.game.model.HudState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AppScreen {
    MAIN_MENU,
    LEVEL_SELECT,
    GARAGE,
    SETTINGS,
    GAMEPLAY,
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    val engine: GameEngine = GameEngine()
    private val audio: GameAudioManager = GameAudioManager(application.applicationContext)
    private val haptics: HapticFeedbackController = HapticFeedbackController(application.applicationContext)
    private val progressStore: LevelProgressStore =
        LevelProgressStore(SharedPrefsProgressStorage(application.applicationContext))

    private val _progress = MutableStateFlow(progressStore.snapshot())
    val progress: StateFlow<ProgressSnapshot> = _progress.asStateFlow()

    private val _screen = MutableStateFlow(AppScreen.MAIN_MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _selectedWorld = MutableStateFlow(WorldId.DESERT_CANYON)
    val selectedWorld: StateFlow<WorldId> = _selectedWorld.asStateFlow()

    private val _activeScenery = MutableStateFlow(progressStore.getSelectedScenery())
    val activeScenery: StateFlow<WorldId> = _activeScenery.asStateFlow()

    private val _garageInitialTab = MutableStateFlow(0)
    val garageInitialTab: StateFlow<Int> = _garageInitialTab.asStateFlow()

    private val _hudState = MutableStateFlow(syncHudSnapshot())
    val hudState: StateFlow<HudState> = _hudState.asStateFlow()

    private var settingsReturnScreen: AppScreen = AppScreen.MAIN_MENU
    private var garageReturnScreen: AppScreen = AppScreen.MAIN_MENU
    private var lastHudSyncNanos = 0L
    private var completionRecordedForRun = false
    private var bossRushElapsedSec = 0f

    init {
        applySettings(_progress.value.settings)
    }

    val activeSkin: DroneSkin
        get() = DroneSkinCatalog.getById(_progress.value.selectedSkinId)

    val steeringSensitivity: Float
        get() = _progress.value.settings.steeringSensitivity

    fun onPlayFromMenu() {
        refreshProgress()
        if (!_progress.value.tutorialCompleted) {
            startTutorial()
        } else {
            _screen.value = AppScreen.LEVEL_SELECT
        }
    }

    fun startTutorial() {
        completionRecordedForRun = false
        val snap = _progress.value
        engine.startLevelConfig(LevelCatalog.buildTutorialLevel(), snap.upgrades, snap.effectiveStats)
        _hudState.value = engine.toHudState(isSfxEnabled = audio.isSfxEnabled)
        _screen.value = AppScreen.GAMEPLAY
    }

    fun skipTutorial() {
        progressStore.markTutorialCompleted()
        refreshProgress()
        _screen.value = AppScreen.LEVEL_SELECT
    }

    fun startDailyChallenge() {
        completionRecordedForRun = false
        val dailyCfg = LevelCatalog.buildDailyChallenge(LevelCatalog.todayDateKey())
        val snap = _progress.value
        engine.startLevelConfig(dailyCfg, snap.upgrades, snap.effectiveStats)
        _hudState.value = syncHudSnapshot()
        _screen.value = AppScreen.GAMEPLAY
    }

    fun startEndless(world: WorldId) {
        refreshProgress()
        if (!progressStore.isWorldUnlocked(world)) return
        completionRecordedForRun = false
        _selectedWorld.value = world
        _activeScenery.value = world
        progressStore.setSelectedScenery(world)
        val snap = _progress.value
        val cfg = LevelCatalog.buildEndlessLevel(world).copy(isAceMode = snap.aceModeEnabled)
        engine.startLevelConfig(cfg, snap.upgrades, snap.effectiveStats)
        audio.setWorldAudioProfile(world, false)
        _hudState.value = syncHudSnapshot()
        _screen.value = AppScreen.GAMEPLAY
    }

    fun startBossRush() {
        refreshProgress()
        completionRecordedForRun = false
        bossRushElapsedSec = 0f
        val snap = _progress.value
        val cfg = LevelCatalog.buildBossRushLevel(stage = 1, aceMode = snap.aceModeEnabled)
        _selectedWorld.value = cfg.world
        engine.startLevelConfig(cfg, snap.upgrades, snap.effectiveStats)
        audio.setWorldAudioProfile(cfg.world, false)
        _hudState.value = syncHudSnapshot()
        _screen.value = AppScreen.GAMEPLAY
    }

    fun startFreeFlight(world: WorldId = _activeScenery.value) {
        refreshProgress()
        val chosen = if (progressStore.isSceneryOwned(world)) world else WorldId.DESERT_CANYON
        completionRecordedForRun = false
        _selectedWorld.value = chosen
        val snap = _progress.value
        engine.cameraMode = snap.settings.defaultCameraMode
        engine.startLevelConfig(LevelCatalog.buildFreeFlightLevel(chosen), snap.upgrades, snap.effectiveStats)
        audio.setWorldAudioProfile(chosen, false)
        _hudState.value = syncHudSnapshot()
        _screen.value = AppScreen.GAMEPLAY
    }

    fun startTimeTrial(world: WorldId = _activeScenery.value) {
        refreshProgress()
        val chosen = if (progressStore.isSceneryOwned(world)) world else WorldId.DESERT_CANYON
        completionRecordedForRun = false
        _selectedWorld.value = chosen
        val snap = _progress.value
        engine.cameraMode = snap.settings.defaultCameraMode
        engine.startLevelConfig(LevelCatalog.buildTimeTrialLevel(chosen), snap.upgrades, snap.effectiveStats)
        audio.setWorldAudioProfile(chosen, false)
        _hudState.value = syncHudSnapshot()
        _screen.value = AppScreen.GAMEPLAY
    }

    fun startObstacleCourse(world: WorldId = _activeScenery.value) {
        refreshProgress()
        val chosen = if (progressStore.isSceneryOwned(world)) world else WorldId.DESERT_CANYON
        completionRecordedForRun = false
        _selectedWorld.value = chosen
        val snap = _progress.value
        engine.cameraMode = snap.settings.defaultCameraMode
        engine.startLevelConfig(LevelCatalog.buildObstacleCourseLevel(chosen), snap.upgrades, snap.effectiveStats)
        audio.setWorldAudioProfile(chosen, false)
        _hudState.value = syncHudSnapshot()
        _screen.value = AppScreen.GAMEPLAY
    }

    fun toggleCameraMode() {
        engine.toggleCameraMode()
        audio.playEnemyHit()
        haptics.pulseLight()
        _hudState.value = syncHudSnapshot()
    }

    fun setAltitudeInput(dir: Float) {
        engine.setAltitudeInput(dir)
    }

    fun toggleAceMode() {
        val next = !_progress.value.aceModeEnabled
        progressStore.setAceModeEnabled(next)
        audio.playEnemyHit()
        haptics.pulseLight()
        refreshProgress()
    }

    fun openMainMenu() {
        engine.setPaused(false)
        refreshProgress()
        _screen.value = AppScreen.MAIN_MENU
    }

    fun openLevelSelect(world: WorldId = _selectedWorld.value) {
        engine.setPaused(false)
        refreshProgress()
        _selectedWorld.value = world
        _screen.value = AppScreen.LEVEL_SELECT
    }

    fun selectWorldTab(world: WorldId) {
        _selectedWorld.value = world
    }

    fun selectScenery(world: WorldId): Boolean {
        refreshProgress()
        if (!progressStore.setSelectedScenery(world)) {
            return false
        }
        _activeScenery.value = world
        _selectedWorld.value = world
        audio.playEnemyHit()
        haptics.pulseLight()
        refreshProgress()
        return true
    }

    fun buyOrSelectScenery(world: WorldId): Boolean {
        refreshProgress()
        val wasOwned = progressStore.isSceneryOwned(world)
        if (!progressStore.buyOrSelectScenery(world)) {
            return false
        }
        _activeScenery.value = world
        _selectedWorld.value = world
        if (wasOwned) {
            audio.playEnemyHit()
        } else {
            audio.playLevelClear()
        }
        haptics.pulseLight()
        refreshProgress()
        return true
    }

    fun openGarage(initialTab: Int = 0) {
        refreshProgress()
        garageReturnScreen = if (_screen.value == AppScreen.LEVEL_SELECT) AppScreen.LEVEL_SELECT else AppScreen.MAIN_MENU
        _garageInitialTab.value = initialTab.coerceIn(0, 5)
        _screen.value = AppScreen.GARAGE
    }

    fun closeGarage() {
        refreshProgress()
        _screen.value = garageReturnScreen
    }

    fun openSettings(fromPause: Boolean = false) {
        settingsReturnScreen = if (fromPause) AppScreen.GAMEPLAY else _screen.value
        _screen.value = AppScreen.SETTINGS
    }

    fun closeSettings() {
        _screen.value = settingsReturnScreen
    }

    fun updateSettings(newSettings: GameSettings) {
        progressStore.saveSettings(newSettings)
        applySettings(newSettings)
        refreshProgress()
        _hudState.value = _hudState.value.copy(isSfxEnabled = newSettings.sfxEnabled)
    }

    fun buyUpgrade(type: UpgradeType) {
        if (progressStore.buyUpgrade(type)) {
            audio.playLevelClear()
            haptics.pulseLight()
            refreshProgress()
        }
    }

    fun buyOrEquipSkin(skinId: String) {
        if (progressStore.buyOrEquipSkin(skinId)) {
            audio.playEnemyHit()
            haptics.pulseLight()
            refreshProgress()
        }
    }

    fun unlockSkill(skillId: String) {
        if (progressStore.unlockSkill(skillId)) {
            audio.playLevelClear()
            haptics.pulseLight()
            refreshProgress()
        }
    }

    fun equipGear(gearId: String) {
        if (progressStore.equipGear(gearId)) {
            audio.playEnemyHit()
            haptics.pulseLight()
            refreshProgress()
        }
    }

    fun claimAchievement(id: String) {
        if (progressStore.claimAchievement(id) != null) {
            audio.playLevelClear()
            haptics.pulseBoost()
            refreshProgress()
        }
    }

    fun playLevel(levelNumber: Int) {
        if (!progressStore.isLevelUnlocked(levelNumber)) return
        completionRecordedForRun = false
        val snap = _progress.value
        val cfg = LevelCatalog.getLevel(levelNumber).copy(isAceMode = snap.aceModeEnabled)
        _selectedWorld.value = cfg.world
        if (progressStore.setSelectedScenery(cfg.world)) {
            _activeScenery.value = cfg.world
        }
        engine.cameraMode = snap.settings.defaultCameraMode
        engine.startLevelConfig(cfg, snap.upgrades, snap.effectiveStats)
        audio.setWorldAudioProfile(cfg.world, false)
        _hudState.value = syncHudSnapshot()
        _screen.value = AppScreen.GAMEPLAY
    }

    fun playNextLevel() {
        if (engine.levelConfig.isTutorial) {
            progressStore.markTutorialCompleted()
            playLevel(1)
            return
        }
        if (engine.levelConfig.isDailyChallenge || engine.levelConfig.isEndless || engine.levelConfig.isBossRush ||
            engine.levelConfig.isFreeFlight || engine.levelConfig.isTimeTrial || engine.levelConfig.isObstacleCourse) {
            openLevelSelect(engine.levelConfig.world)
            return
        }
        val next = engine.levelConfig.number + 1
        if (next <= LevelCatalog.TOTAL_LEVELS && progressStore.isLevelUnlocked(next)) {
            playLevel(next)
        } else {
            openLevelSelect(engine.levelConfig.world)
        }
    }

    fun togglePause() {
        if (engine.phase != GamePhase.PLAYING) return
        engine.setPaused(!engine.isPaused)
        _hudState.value = engine.toHudState(isSfxEnabled = audio.isSfxEnabled)
    }

    fun resumeGame() {
        engine.setPaused(false)
        _hudState.value = engine.toHudState(isSfxEnabled = audio.isSfxEnabled)
    }

    fun onAppPause() {
        audio.onForegroundChanged(false)
        if (_screen.value == AppScreen.GAMEPLAY && engine.phase == GamePhase.PLAYING) {
            engine.setPaused(true)
            _hudState.value = engine.toHudState(isSfxEnabled = audio.isSfxEnabled)
        }
    }

    fun onAppResume() {
        audio.onForegroundChanged(true)
    }

    fun onDragDelta(deltaNx: Float, deltaNy: Float) {
        engine.applyDragDelta(deltaNx, deltaNy)
    }

    fun triggerBoost() {
        if (engine.triggerBoost()) {
            _hudState.value = syncHudSnapshot()
        }
    }

    fun triggerSpecial() {
        if (engine.triggerSpecial()) {
            _hudState.value = syncHudSnapshot()
        }
    }

    fun triggerBarrelRoll() {
        if (engine.triggerBarrelRoll()) {
            _hudState.value = syncHudSnapshot()
        }
    }

    fun stepFrame(dtSeconds: Float, frameNanos: Long) {
        if (_screen.value != AppScreen.GAMEPLAY) return

        engine.step(dtSeconds)
        audio.setWorldAudioProfile(engine.levelConfig.world, engine.player.isBoosting)
        engine.drainAudioCues { cue ->
            when (cue) {
                AudioCue.LASER -> audio.playLaser()
                AudioCue.ENEMY_HIT -> audio.playEnemyHit()
                AudioCue.ENEMY_EXPLODE -> audio.playExplosion()
                AudioCue.ENEMY_CHARGE -> audio.playEnemyCharge()
                AudioCue.PLAYER_HIT -> audio.playPlayerHit()
                AudioCue.BOOST -> audio.playBoost()
                AudioCue.LEVEL_CLEAR -> audio.playLevelClear()
                AudioCue.POWER_UP -> audio.playPowerUp()
                AudioCue.EMP_PULSE -> audio.playEmpPulse()
                AudioCue.BARREL_ROLL -> audio.playBarrelRoll()
                AudioCue.BOSS_WARNING -> audio.playBossWarning()
                AudioCue.CRIT_HIT -> audio.playCritHit()
            }
        }
        engine.drainHapticCues { cue ->
            when (cue) {
                HapticCue.LIGHT -> haptics.pulseLight()
                HapticCue.EXPLOSION -> haptics.pulseExplosion()
                HapticCue.HEAVY_HIT -> haptics.pulseHeavyHit()
                HapticCue.BOOST -> haptics.pulseBoost()
            }
        }

        if (engine.phase == GamePhase.VICTORY && !completionRecordedForRun) {
            if (engine.levelConfig.isBossRush && engine.levelConfig.bossRushStage < 5) {
                advanceBossRushStage()
                return
            }
            completionRecordedForRun = true
            handleVictoryRewards()
            return
        }

        if (engine.phase == GamePhase.GAME_OVER && !completionRecordedForRun) {
            completionRecordedForRun = true
            when {
                engine.levelConfig.isEndless -> handleEndlessGameOverRewards()
                engine.levelConfig.isBossRush -> handleBossRushDefeatRewards()
                else -> handleStandardDefeatRewards()
            }
            return
        }

        val current = _hudState.value
        val newPhase = engine.phase
        val lockedNow = engine.player.lockedEnemyId != null && newPhase == GamePhase.PLAYING
        val specialNow = engine.player.specialCharge.coerceIn(0f, 1f)
        val shieldSecNow = kotlin.math.ceil(engine.player.shieldTimer.coerceAtLeast(0f)).toInt()
        val rapidSecNow = kotlin.math.ceil(engine.player.rapidFireTimer.coerceAtLeast(0f)).toInt()
        val magnetSecNow = kotlin.math.ceil(engine.player.coinMagnetTimer.coerceAtLeast(0f)).toInt()
        val bossIntroActiveNow = engine.bossIntroTimer > 0f
        val urgentChange = newPhase != current.phase ||
            engine.isPaused != current.isPaused ||
            engine.tutorialStep != current.tutorialStep ||
            engine.player.hp != current.hp ||
            engine.destroyedCount != current.destroyedCount ||
            engine.coinsEarnedRun != current.coinsRun ||
            engine.comboMultiplier != current.comboMultiplier ||
            engine.player.isBoosting != current.isBoosting ||
            engine.player.isRolling != current.isRolling ||
            bossIntroActiveNow != (current.bossIntroTimer > 0f) ||
            engine.endlessWave != current.endlessWave ||
            engine.cameraMode != current.cameraMode ||
            engine.checkpointsHit != current.checkpointsHit ||
            engine.player.isLanded != current.isLanded ||
            (specialNow >= 1f) != (current.specialChargeFraction >= 1f) ||
            shieldSecNow != current.shieldSeconds ||
            rapidSecNow != current.rapidFireSeconds ||
            magnetSecNow != current.coinMagnetSeconds ||
            lockedNow != current.isLocked

        if (urgentChange || frameNanos - lastHudSyncNanos >= HUD_SYNC_INTERVAL_NANOS) {
            lastHudSyncNanos = frameNanos
            val updated = syncHudSnapshot()
            val keepResult = completionRecordedForRun &&
                (newPhase == GamePhase.VICTORY || newPhase == GamePhase.GAME_OVER)
            val keptStar = if (keepResult) current.starResult else updated.starResult
            val merged = updated.copy(starResult = keptStar)
            if (merged != current) {
                _hudState.value = merged
            }
        }
    }

    private fun handleVictoryRewards() {
        val cfg = engine.levelConfig
        val runCoins = engine.coinsEarnedRun
        if (cfg.isTutorial) {
            progressStore.markTutorialCompleted()
            progressStore.addCoins(50)
            val xpRes = progressStore.addXp(100)
            refreshProgress()
            _hudState.value = engine.toHudState(isSfxEnabled = audio.isSfxEnabled).copy(
                starResult = engine.starResult.copy(
                    coinsEarnedTotal = 50,
                    xpEarnedTotal = 100,
                    leveledUp = xpRes.leveledUp,
                    newPilotLevel = xpRes.info.level,
                ),
            )
            return
        }

        recordRunMilestones()
        progressStore.addCoins(runCoins)
        val dropId = engine.droppedGearIdRun
            ?: RpgCatalog.pickDropGear(cfg.world, cfg.hasMiniBoss, ((engine.score % 97) / 97f)).id
        val dropRes = progressStore.grantGear(dropId)
        val salvageCoins = dropRes?.salvageCoins ?: 0

        val briefingXp = if (cfg.isDailyChallenge) 200 else RpgCatalog.storyBriefingFor(cfg.number).bonusXp
        val totalXpEarned = ((engine.xpEarnedRun + briefingXp) * engine.appliedStats.xpMultiplier).toInt()
        val xpRes = progressStore.addXp(totalXpEarned)

        if (cfg.isBossRush) {
            val totalSeconds = (bossRushElapsedSec + engine.elapsedSeconds).toInt()
            val rushBonusCoins = if (cfg.isAceMode) 1000 else 500
            val rushBonusXp = if (cfg.isAceMode) 800 else 400
            progressStore.addCoins(rushBonusCoins)
            val totalXpRush = totalXpEarned + rushBonusXp
            val xpRush = progressStore.addXp(rushBonusXp)
            progressStore.recordBossRushRun(stageReached = 5, completedAll = true, seconds = totalSeconds)
            refreshProgress()
            _hudState.value = syncHudSnapshot().copy(
                starResult = engine.starResult.copy(
                    coinsEarnedTotal = runCoins + rushBonusCoins + salvageCoins,
                    xpEarnedTotal = totalXpRush,
                    leveledUp = xpRes.leveledUp || xpRush.leveledUp,
                    newPilotLevel = xpRush.info.level,
                    droppedGearLabel = dropRes?.item?.name ?: "",
                    droppedGearWasDuplicate = dropRes?.wasDuplicate ?: false,
                    salvageCoins = salvageCoins,
                    bossRushStageReached = 5,
                ),
            )
            return
        }

        if (cfg.isDailyChallenge) {
            val (streakDay, dailyBonus) = progressStore.claimDailyChallengeWithStreak(LevelCatalog.todayDateKey())
            val streakXp = if (dailyBonus > 0) com.example.game.data.DailyStreakCatalog.xpForDay(streakDay) else 0
            val streakXpRes = if (streakXp > 0) progressStore.addXp(streakXp) else null
            refreshProgress()
            _hudState.value = syncHudSnapshot().copy(
                starResult = engine.starResult.copy(
                    coinsEarnedTotal = runCoins + dailyBonus + salvageCoins,
                    dailyBonusCoins = dailyBonus,
                    xpEarnedTotal = totalXpEarned + streakXp,
                    leveledUp = xpRes.leveledUp || (streakXpRes?.leveledUp == true),
                    newPilotLevel = streakXpRes?.info?.level ?: xpRes.info.level,
                    droppedGearLabel = dropRes?.item?.name ?: "",
                    droppedGearWasDuplicate = dropRes?.wasDuplicate ?: false,
                    salvageCoins = salvageCoins,
                    streakDay = streakDay,
                    streakBonusCoins = dailyBonus,
                ),
            )
            return
        }

        if (cfg.isTimeTrial || cfg.isObstacleCourse) {
            val isNewBestTime = progressStore.recordTimeTrialFinish(cfg.world, engine.elapsedSeconds.toInt())
            val bonusCoins = if (cfg.isTimeTrial) 450 else 550
            progressStore.addCoins(bonusCoins)
            refreshProgress()
            _hudState.value = syncHudSnapshot().copy(
                starResult = engine.starResult.copy(
                    isNewBestScore = isNewBestTime,
                    coinsEarnedTotal = runCoins + bonusCoins + salvageCoins,
                    xpEarnedTotal = totalXpEarned,
                    leveledUp = xpRes.leveledUp,
                    newPilotLevel = xpRes.info.level,
                ),
            )
            return
        }

        val reward = progressStore.recordLevelCompletion(
            levelNumber = cfg.number,
            starsEarned = engine.starResult.starsEarned,
            score = engine.score,
        )
        val aceBonusCoins = if (cfg.isAceMode) reward.totalBonusCoins else 0
        val aceBonusXp = if (cfg.isAceMode) briefingXp else 0
        if (aceBonusCoins > 0) progressStore.addCoins(aceBonusCoins)
        val aceXpRes = if (aceBonusXp > 0) progressStore.addXp(aceBonusXp) else null
        progressStore.recordRankAndAce(cfg.number, engine.starResult.rank ?: com.example.game.data.MissionRank.C, cfg.isAceMode)
        refreshProgress()
        _hudState.value = syncHudSnapshot().copy(
            starResult = engine.starResult.copy(
                isNewBestScore = reward.isNewBestScore,
                coinsEarnedTotal = runCoins + reward.totalBonusCoins + aceBonusCoins + salvageCoins,
                xpEarnedTotal = totalXpEarned + aceBonusXp,
                leveledUp = xpRes.leveledUp || (aceXpRes?.leveledUp == true),
                newPilotLevel = aceXpRes?.info?.level ?: xpRes.info.level,
                droppedGearLabel = dropRes?.item?.name ?: "",
                droppedGearWasDuplicate = dropRes?.wasDuplicate ?: false,
                salvageCoins = salvageCoins,
            ),
        )
    }

    private fun advanceBossRushStage() {
        val currentStage = engine.levelConfig.bossRushStage
        bossRushElapsedSec += engine.elapsedSeconds
        val carryScore = engine.score
        val carryCoins = engine.coinsEarnedRun
        val carryXp = engine.xpEarnedRun
        val carryCrits = engine.critHitsRun
        val healedHp = (engine.player.hp + (engine.player.maxHp * 0.25f).toInt()).coerceAtMost(engine.player.maxHp)
        progressStore.recordBossRushRun(stageReached = currentStage, completedAll = false, seconds = bossRushElapsedSec.toInt())
        recordRunMilestones()
        val snap = _progress.value
        val nextCfg = LevelCatalog.buildBossRushLevel(stage = currentStage + 1, aceMode = engine.levelConfig.isAceMode)
        _selectedWorld.value = nextCfg.world
        engine.startLevelConfig(nextCfg, snap.upgrades, snap.effectiveStats)
        engine.applyBossRushCarryover(healedHp, carryScore, carryCoins, carryXp, carryCrits)
        audio.setWorldAudioProfile(nextCfg.world, false)
        _hudState.value = syncHudSnapshot()
    }

    private fun handleBossRushDefeatRewards() {
        val stage = engine.levelConfig.bossRushStage
        val totalSeconds = (bossRushElapsedSec + engine.elapsedSeconds).toInt()
        recordRunMilestones()
        val runCoins = engine.coinsEarnedRun
        progressStore.addCoins(runCoins)
        val totalXpEarned = (engine.xpEarnedRun * engine.appliedStats.xpMultiplier).toInt()
        val xpRes = progressStore.addXp(totalXpEarned)
        progressStore.recordBossRushRun(stageReached = (stage - 1).coerceAtLeast(0), completedAll = false, seconds = totalSeconds)
        refreshProgress()
        _hudState.value = syncHudSnapshot().copy(
            starResult = engine.starResult.copy(
                coinsEarnedTotal = runCoins,
                xpEarnedTotal = totalXpEarned,
                leveledUp = xpRes.leveledUp,
                newPilotLevel = xpRes.info.level,
                bossRushStageReached = stage,
            ),
        )
    }

    private fun handleEndlessGameOverRewards() {
        val cfg = engine.levelConfig
        recordRunMilestones()
        val runCoins = engine.coinsEarnedRun
        progressStore.addCoins(runCoins)
        val totalXpEarned = (engine.xpEarnedRun * engine.appliedStats.xpMultiplier).toInt()
        val xpRes = progressStore.addXp(totalXpEarned)
        val isNewBest = progressStore.recordEndlessRun(
            world = cfg.world,
            score = engine.score,
            seconds = engine.elapsedSeconds.toInt(),
        )
        refreshProgress()
        _hudState.value = syncHudSnapshot().copy(
            starResult = engine.starResult.copy(
                isNewBestScore = isNewBest,
                coinsEarnedTotal = runCoins,
                xpEarnedTotal = totalXpEarned,
                leveledUp = xpRes.leveledUp,
                newPilotLevel = xpRes.info.level,
            ),
        )
    }

    private fun handleStandardDefeatRewards() {
        val cfg = engine.levelConfig
        if (cfg.isTutorial) return
        val runCoins = engine.coinsEarnedRun.coerceAtLeast(0)
        if (runCoins > 0) {
            progressStore.addCoins(runCoins)
        }
        refreshProgress()
        _hudState.value = syncHudSnapshot().copy(
            starResult = engine.starResult.copy(
                coinsEarnedTotal = runCoins,
            ),
        )
    }

    private fun recordRunMilestones() {
        progressStore.recordBestCombo(engine.bestComboRun)
        repeat(engine.bossesDefeatedRun) {
            progressStore.addBossDefeated()
        }
    }

    fun restartLevel() {
        if (engine.levelConfig.isBossRush) {
            startBossRush()
            return
        }
        completionRecordedForRun = false
        val snap = _progress.value
        engine.startLevelConfig(engine.levelConfig, snap.upgrades, snap.effectiveStats)
        audio.setWorldAudioProfile(engine.levelConfig.world, false)
        _hudState.value = syncHudSnapshot()
    }

    fun toggleSfxQuick() {
        val s = _progress.value.settings
        updateSettings(s.copy(sfxEnabled = !s.sfxEnabled))
    }

    private fun syncHudSnapshot(): HudState =
        engine.toHudState(isSfxEnabled = audio.isSfxEnabled).copy(
            bestEndlessScore = progressStore.getEndlessBestScore(engine.levelConfig.world),
        )

    private fun applySettings(settings: GameSettings) {
        audio.isSfxEnabled = settings.sfxEnabled
        audio.isMusicEnabled = settings.musicEnabled
        haptics.isEnabled = settings.vibrationEnabled
    }

    private fun refreshProgress() {
        _progress.value = progressStore.snapshot()
    }

    override fun onCleared() {
        audio.release()
        super.onCleared()
    }

    companion object {
        private const val HUD_SYNC_INTERVAL_NANOS = 50_000_000L
    }
}
