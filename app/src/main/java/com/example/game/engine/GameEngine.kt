package com.example.game.engine

import com.example.game.assets.WorldId
import com.example.game.data.DroneUpgrades
import com.example.game.data.EffectiveDroneStats
import com.example.game.data.LevelCatalog
import com.example.game.data.LevelConfig
import com.example.game.data.RpgCatalog
import com.example.game.model.AudioCue
import com.example.game.model.CameraMode
import com.example.game.model.CanyonProp
import com.example.game.model.CheckpointRing
import com.example.game.model.CritterKind
import com.example.game.model.DroneTrailSample
import com.example.game.model.WorldCritter
import com.example.game.model.EnemyFlightState
import com.example.game.model.EnemyKind
import com.example.game.model.EnemyUnit
import com.example.game.model.FlyingCoin
import com.example.game.model.GamePhase
import com.example.game.model.HapticCue
import com.example.game.model.HudState
import com.example.game.model.MovePattern
import com.example.game.model.MovingObstacle
import com.example.game.model.Particle
import com.example.game.model.ParticleKind
import com.example.game.model.PlayerState
import com.example.game.model.PowerUpItem
import com.example.game.model.PowerUpKind
import com.example.game.model.Projectile
import com.example.game.model.ScorePopup
import com.example.game.model.StarGoalResult
import com.example.game.model.TutorialStep
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * Pure Kotlin 60 FPS simulation for Skyline Raider across all 3 worlds, 30 levels,
 * Daily Challenge, Interactive Tutorial, and Garage upgrades.
 */
class GameEngine(
    seed: Long = 104729L,
) {
    private val rng = Random(seed)

    var levelConfig: LevelConfig = LevelCatalog.getLevel(1)
        private set

    var appliedUpgrades: DroneUpgrades = DroneUpgrades()
        private set

    var appliedStats: EffectiveDroneStats = EffectiveDroneStats()
        private set

    var phase: GamePhase = GamePhase.PLAYING
        private set

    var isPaused: Boolean = false
        private set

    var tutorialStep: TutorialStep = TutorialStep.NONE
        private set

    val player = PlayerState()
    val enemies = mutableListOf<EnemyUnit>()
    val obstacles = mutableListOf<MovingObstacle>()
    val canyonProps = mutableListOf<CanyonProp>()
    val audioCues = mutableListOf<AudioCue>()
    val hapticCues = mutableListOf<HapticCue>()

    val projectilePool: Array<Projectile> = Array(MAX_PROJECTILES) { Projectile() }
    val particlePool: Array<Particle> = Array(MAX_PARTICLES) { Particle() }
    val popupPool: Array<ScorePopup> = Array(MAX_POPUPS) { ScorePopup() }
    val flyingCoinPool: Array<FlyingCoin> = Array(MAX_FLYING_COINS) { FlyingCoin() }
    val trailSamples: Array<DroneTrailSample> = Array(MAX_TRAIL_SAMPLES) { DroneTrailSample() }
    val critterPool: Array<WorldCritter> = Array(MAX_CRITTERS) { WorldCritter() }
    val powerUpPool: Array<PowerUpItem> = Array(MAX_POWER_UPS) { PowerUpItem() }
    val checkpointPool: Array<CheckpointRing> = Array(MAX_CHECKPOINTS) { CheckpointRing() }

    private val flightPhysics = FlightPhysicsEngine()
    var cameraMode: CameraMode = CameraMode.CHASE
    private var checkpointSpawnTimer = 0f
    private var checkpointsSpawned = 0
    var checkpointsHit: Int = 0
        private set
    private var damageSmokeTimer = 0f

    private var projectileCursor = 0
    private var particleCursor = 0
    private var popupCursor = 0
    private var flyingCoinCursor = 0
    private var powerUpCursor = 0
    private var powerUpSpawnTimer = 9.0f
    private var hitStopTimer = 0f
    private var nextEndlessBossSec = 55f
    private var trailSampleTimer = 0f
    private var hpRegenAccum = 0f
    private var lastPropVariantLeft = -1
    private var lastPropVariantRight = -1
    private var lastPropColorLeft = -1
    private var lastPropColorRight = -1
    private var landmarkCounterLeft = 0
    private var landmarkCounterRight = 0

    var coinCounterPulse: Float = 0f
        private set

    var worldScrollDistance: Float = 0f
        private set

    var elapsedSeconds: Float = 0f
        private set

    var score: Int = 0
        private set

    var coinsEarnedRun: Int = 0
        private set

    var xpEarnedRun: Int = 0
        private set

    var droppedGearIdRun: String? = null
        private set

    var destroyedCount: Int = 0
        private set

    var comboCount: Int = 0
        private set

    var comboTimer: Float = 0f
        private set

    var bestComboRun: Int = 1
        private set

    var bossesDefeatedRun: Int = 0
        private set

    var critHitsRun: Int = 0
        private set

    var bossIntroTimer: Float = 0f
        private set

    var bossIntroName: String = ""
        private set

    var slowMoTimer: Float = 0f
        private set

    var todPhase: Float = 0.25f
        private set

    val endlessWave: Int
        get() = if (levelConfig.isEndless) 1 + (elapsedSeconds / 30f).toInt() else 1

    val comboMultiplier: Int
        get() = if (comboCount <= 0) 1 else comboCount.coerceAtMost(MAX_COMBO_MULTIPLIER)

    val comboTimerFraction: Float
        get() = (comboTimer / COMBO_WINDOW_SECONDS).coerceIn(0f, 1f)

    var shakeIntensity: Float = 0f
        private set

    var shakeOffsetX: Float = 0f
        private set

    var shakeOffsetY: Float = 0f
        private set

    var hitMarkerFlash: Float = 0f
        private set

    var hasSteered: Boolean = false
        private set

    var starResult: StarGoalResult = StarGoalResult()
        private set

    val activeSpeed: Float
        get() {
            val base = if (phase == GamePhase.PLAYING && !isPaused) levelConfig.forwardSpeed else levelConfig.forwardSpeed * 0.35f
            return base * (1f + player.boostBlend * 0.85f)
        }

    val fovFactor: Float
        get() = 1.12f - player.boostBlend * 0.24f

    val progress: Float
        get() {
            if (levelConfig.isTutorial) {
                return when (tutorialStep) {
                    TutorialStep.STEER -> 0.15f
                    TutorialStep.SHOOT -> 0.5f
                    TutorialStep.BOOST -> 0.82f
                    TutorialStep.COMPLETE -> 1f
                    TutorialStep.NONE -> 0f
                }
            }
            if (levelConfig.isFreeFlight) return 0f
            if (levelConfig.isTimeTrial && levelConfig.checkpointCount > 0) {
                return (checkpointsHit.toFloat() / levelConfig.checkpointCount.toFloat()).coerceIn(0f, 1f)
            }
            if (levelConfig.isEndless) {
                return ((elapsedSeconds % 30f) / 30f).coerceIn(0f, 1f)
            }
            if (levelConfig.hasMiniBoss && bossSpawned) {
                val boss = activeBoss()
                if (boss != null) {
                    val hpDone = 1f - (boss.hp.toFloat() / boss.maxHp.toFloat()).coerceIn(0f, 1f)
                    return (0.60f + hpDone * 0.39f).coerceIn(0f, 0.99f)
                }
                return if (phase == GamePhase.VICTORY) 1f else 0.99f
            }
            return (elapsedSeconds / levelConfig.durationSeconds).coerceIn(0f, 1f)
        }

    private var nextEntityId = 1
    private var spawnTimer = 0.7f
    private var obstacleTimer = 2.6f
    private var dustTimer = 0f
    private var waveIndex = 0
    private var bossSpawned = false
    private var bossDefeated = false
    private var tutorialDragAccum = 0f

    init {
        startLevel(1)
    }

    fun startLevel(levelNumber: Int, upgrades: DroneUpgrades = appliedUpgrades) {
        startLevelConfig(LevelCatalog.getLevel(levelNumber), upgrades)
    }

    fun startLevelConfig(
        config: LevelConfig,
        upgrades: DroneUpgrades = DroneUpgrades(),
        stats: EffectiveDroneStats = EffectiveDroneStats(
            maxHp = upgrades.maxHp,
            boltDamage = upgrades.boltDamage,
            boostDuration = upgrades.boostDuration,
            boostCooldown = upgrades.boostCooldown,
        ),
    ) {
        levelConfig = config
        appliedUpgrades = upgrades
        appliedStats = stats
        reset()
    }

    fun setPaused(paused: Boolean) {
        if (phase != GamePhase.PLAYING) {
            isPaused = false
            return
        }
        isPaused = paused
    }

    fun reset() {
        phase = GamePhase.PLAYING
        isPaused = false
        tutorialStep = if (levelConfig.isTutorial) TutorialStep.STEER else TutorialStep.NONE
        tutorialDragAccum = 0f

        player.maxHp = appliedStats.maxHp
        player.hp = player.maxHp
        player.boltDamage = appliedStats.boltDamage
        player.boostDuration = appliedStats.boostDuration
        player.boostCooldownMax = appliedStats.boostCooldown

        player.aimX = 0f
        player.aimY = 0f
        player.targetAimX = 0f
        player.targetAimY = 0f
        player.aimVx = 0f
        player.droneX = 0f
        player.droneY = PlayerState.DRONE_BASE_Y
        player.droneZ = PlayerState.DRONE_BASE_Z
        player.droneVx = 0f
        player.droneVy = 0f
        player.droneBankRad = 0f
        player.dronePitchRad = 0f
        player.hoverBobPhase = 0f
        player.camX = 0f
        player.camY = PlayerState.DRONE_BASE_Y + PlayerState.CHASE_CAM_HEIGHT_OFFSET
        player.bankAngleRad = 0f
        player.damageFlash = 0f
        player.damageGraceTimer = 0f
        player.fireCooldown = 0f
        player.muzzleFlashLeft = 0f
        player.muzzleFlashRight = 0f
        player.alternateGun = false
        player.lockedEnemyId = null
        player.lockPulse = 0f
        player.boostActiveTimer = 0f
        player.boostCooldownTimer = 0f
        player.boostBlend = 0f
        player.shieldTimer = 0f
        player.rapidFireTimer = 0f
        player.coinMagnetTimer = 0f
        player.specialCharge = 0.25f
        player.empWaveTimer = 0f
        player.lastHitDirX = 0f
        player.hitDirFlash = 0f
        player.rollTimer = 0f
        player.rollCooldownTimer = 0f
        player.rollDirection = 1f
        player.rollSpinRad = 0f
        player.droneVz = 0f
        player.yawRad = 0f
        player.rotorRpm = 0.92f
        player.altitudeInput = 0f
        player.windX = 0f
        player.windY = 0f
        player.isLanded = false
        player.landedTimer = 0f
        player.cameraBlendFpv = if (cameraMode == CameraMode.FPV) 1f else 0f
        flightPhysics.reset()

        enemies.clear()
        obstacles.clear()
        canyonProps.clear()
        audioCues.clear()
        hapticCues.clear()

        for (i in projectilePool.indices) projectilePool[i].active = false
        for (i in particlePool.indices) particlePool[i].active = false
        for (i in popupPool.indices) popupPool[i].active = false
        for (i in flyingCoinPool.indices) flyingCoinPool[i].active = false
        for (i in trailSamples.indices) trailSamples[i].active = false
        for (i in powerUpPool.indices) powerUpPool[i].active = false
        for (i in checkpointPool.indices) checkpointPool[i].active = false
        checkpointSpawnTimer = 1.6f
        checkpointsSpawned = 0
        checkpointsHit = 0
        damageSmokeTimer = 0f
        projectileCursor = 0
        particleCursor = 0
        popupCursor = 0
        flyingCoinCursor = 0
        powerUpCursor = 0
        powerUpSpawnTimer = 4.8f
        hitStopTimer = 0f
        nextEndlessBossSec = 55f
        trailSampleTimer = 0f
        hpRegenAccum = 0f
        coinCounterPulse = 0f

        worldScrollDistance = 0f
        elapsedSeconds = 0f
        score = 0
        coinsEarnedRun = 0
        xpEarnedRun = 0
        droppedGearIdRun = null
        destroyedCount = 0
        comboCount = 0
        comboTimer = 0f
        bestComboRun = 1
        bossesDefeatedRun = 0
        critHitsRun = 0
        bossIntroTimer = 0f
        bossIntroName = ""
        slowMoTimer = 0f
        todPhase = 0.16f
        shakeIntensity = 0f
        shakeOffsetX = 0f
        shakeOffsetY = 0f
        hitMarkerFlash = 0f
        hasSteered = false
        starResult = StarGoalResult()
        spawnTimer = 0.65f
        obstacleTimer = 3.0f
        dustTimer = 0f
        waveIndex = 0
        bossSpawned = false
        bossDefeated = false
        nextEntityId = 1

        seedInitialCanyonProps()
        seedInitialCritters()
        if (!levelConfig.isTutorial && !levelConfig.isFreeFlight && !levelConfig.isTimeTrial) {
            spawnWave()
        }
    }

    fun toggleCameraMode(): CameraMode {
        cameraMode = if (cameraMode == CameraMode.CHASE) CameraMode.FPV else CameraMode.CHASE
        return cameraMode
    }

    fun setAltitudeInput(dir: Float) {
        player.altitudeInput = dir.coerceIn(-1f, 1f)
    }

    fun applyDragDelta(deltaNx: Float, deltaNy: Float) {
        if (phase != GamePhase.PLAYING || isPaused) return
        val dist = hypot(deltaNx, deltaNy)
        if (dist > 0.001f) {
            hasSteered = true
        }
        player.targetAimX = (player.targetAimX + deltaNx)
            .coerceIn(-PlayerState.AIM_LIMIT_X, PlayerState.AIM_LIMIT_X)
        player.targetAimY = (player.targetAimY + deltaNy)
            .coerceIn(PlayerState.AIM_MIN_Y, PlayerState.AIM_MAX_Y)

        if (tutorialStep == TutorialStep.STEER) {
            tutorialDragAccum += dist
            if (tutorialDragAccum >= 0.16f) {
                tutorialStep = TutorialStep.SHOOT
                spawnTutorialTarget()
            }
        }
    }

    fun triggerBoost(): Boolean {
        if (phase != GamePhase.PLAYING || isPaused || !player.canBoost) return false
        player.boostActiveTimer = player.boostDuration
        player.boostCooldownTimer = player.boostCooldownMax
        shakeIntensity = min(1f, shakeIntensity + 0.25f)
        audioCues.add(AudioCue.BOOST)
        hapticCues.add(HapticCue.BOOST)

        if (tutorialStep == TutorialStep.BOOST) {
            tutorialStep = TutorialStep.COMPLETE
            phase = GamePhase.VICTORY
            starResult = StarGoalResult(completed = true, aboveHalfHealth = true, reachedTargetScore = true, starsEarned = 3)
            audioCues.add(AudioCue.LEVEL_CLEAR)
        }
        return true
    }

    fun triggerSpecial(): Boolean {
        if (phase != GamePhase.PLAYING || isPaused || !player.canSpecial) return false
        player.specialCharge = 0f
        player.empWaveTimer = 1.0f
        hitStopTimer = 0.055f
        shakeIntensity = min(1f, shakeIntensity + 0.85f)
        audioCues.add(AudioCue.EMP_PULSE)
        hapticCues.add(HapticCue.HEAVY_HIT)

        // Wipe all enemy shots on screen for bonus score/coins
        var clearedShots = 0
        for (i in projectilePool.indices) {
            val p = projectilePool[i]
            if (p.active && !p.fromPlayer) {
                spawnHitSparks(p.x, p.y, p.z, 4)
                p.active = false
                clearedShots++
            }
        }
        if (clearedShots > 0) {
            score += clearedShots * 35
            coinsEarnedRun += clearedShots * 2
        }

        // Deal heavy EMP AoE damage to all active enemies
        for (i in enemies.size - 1 downTo 0) {
            val e = enemies[i]
            e.hp -= 75 + (appliedStats.boltDamage * 2)
            e.hitFlash = 1f
            e.telegraphCharge = 0f
            e.chargeSoundPlayed = false
            spawnHitSparks(e.x, e.y, e.z, 8)
            if (e.hp <= 0) handleEnemyDestroyed(i, e, chargeSpecial = false)
        }
        spawnScorePopup(player.droneX, player.droneY + 1.8f, player.droneZ + 6f, "EMP PULSE!", isComboBoost = true)
        return true
    }

    fun triggerBarrelRoll(): Boolean {
        if (phase != GamePhase.PLAYING || isPaused || !player.canRoll) return false
        val dir = if (abs(player.droneVx) > 0.6f) {
            if (player.droneVx >= 0f) 1f else -1f
        } else if (player.droneX > 4.2f) {
            -1f
        } else if (player.droneX < -4.2f) {
            1f
        } else {
            1f
        }
        player.rollDirection = dir
        player.rollTimer = ROLL_DURATION
        player.rollCooldownTimer = ROLL_COOLDOWN
        player.damageGraceTimer = max(player.damageGraceTimer, ROLL_IFRAMES)
        player.droneVx += dir * 13.5f
        player.targetAimX = (player.targetAimX + dir * 0.12f).coerceIn(-PlayerState.AIM_LIMIT_X, PlayerState.AIM_LIMIT_X)
        shakeIntensity = min(1f, shakeIntensity + 0.30f)
        spawnHitSparks(player.droneX, player.droneY, player.droneZ, 10)
        spawnScorePopup(player.droneX, player.droneY + 1.25f, player.droneZ + 2f, "ROLL!", isComboBoost = true)
        audioCues.add(AudioCue.BARREL_ROLL)
        hapticCues.add(HapticCue.BOOST)
        return true
    }

    fun step(rawDt: Float) {
        val clampedDt = rawDt.coerceIn(0f, MAX_DT)
        if (clampedDt <= 0f || isPaused) return

        // Real-time timers for cinematic overlays
        bossIntroTimer = max(0f, bossIntroTimer - clampedDt)
        val dt = if (slowMoTimer > 0f) {
            slowMoTimer = max(0f, slowMoTimer - clampedDt)
            clampedDt * 0.38f
        } else {
            clampedDt
        }

        // Brief tactile hit-stop freeze on big kills / EMP blasts while keeping screen shake alive
        if (hitStopTimer > 0f) {
            hitStopTimer = max(0f, hitStopTimer - clampedDt)
            updateScreenShake(clampedDt)
            return
        }

        updateBoostState(dt)

        val currentSpeed = activeSpeed
        worldScrollDistance += currentSpeed * dt
        updateCanyonProps(dt, currentSpeed)
        updateCritters(dt, currentSpeed)
        updateParticles(dt, currentSpeed)
        updatePopups(dt)
        updateFlyingCoins(dt)
        updateScreenShake(dt)
        coinCounterPulse = max(0f, coinCounterPulse - dt * 5.2f)

        player.damageFlash = max(0f, player.damageFlash - dt * 2.8f)
        player.hitDirFlash = max(0f, player.hitDirFlash - dt * 2.2f)
        player.empWaveTimer = max(0f, player.empWaveTimer - dt * 1.9f)
        player.shieldTimer = max(0f, player.shieldTimer - dt)
        player.rapidFireTimer = max(0f, player.rapidFireTimer - dt)
        player.coinMagnetTimer = max(0f, player.coinMagnetTimer - dt)
        player.damageGraceTimer = max(0f, player.damageGraceTimer - dt)
        player.rollCooldownTimer = max(0f, player.rollCooldownTimer - dt)
        if (player.rollTimer > 0f) {
            player.rollTimer = max(0f, player.rollTimer - dt)
            val rollProg = 1f - (player.rollTimer / ROLL_DURATION)
            player.rollSpinRad = rollProg * (2f * kotlin.math.PI.toFloat()) * player.rollDirection
            if (player.rollTimer <= 0f) player.rollSpinRad = 0f
        } else {
            player.rollSpinRad = 0f
        }
        player.muzzleFlashLeft = max(0f, player.muzzleFlashLeft - dt * 11f)
        player.muzzleFlashRight = max(0f, player.muzzleFlashRight - dt * 11f)
        hitMarkerFlash = max(0f, hitMarkerFlash - dt * 6f)

        if (phase != GamePhase.PLAYING) {
            player.bankAngleRad += (0f - player.bankAngleRad) * min(1f, dt * 4f)
            return
        }

        elapsedSeconds += dt
        todPhase = if (levelConfig.isEndless || levelConfig.isBossRush) {
            (0.18f + elapsedSeconds * 0.014f) % 1f
        } else {
            (0.12f + progress * 0.80f).coerceIn(0f, 1f)
        }
        player.specialCharge = (player.specialCharge + dt * 0.032f).coerceIn(0f, 1f)

        // Nano Repair skill: steady gentle hull recovery while flying
        if (appliedStats.hpRegenPerSec > 0f && player.hp < player.maxHp) {
            hpRegenAccum += appliedStats.hpRegenPerSec * dt
            if (hpRegenAccum >= 1f) {
                val heal = hpRegenAccum.toInt()
                hpRegenAccum -= heal
                player.hp = min(player.maxHp, player.hp + heal)
            }
        }

        if (comboTimer > 0f) {
            comboTimer = max(0f, comboTimer - dt)
            if (comboTimer <= 0f) comboCount = 0
        }

        updatePlayerSteering(dt)
        updateDroneTrail(dt, currentSpeed)
        updateDamageSmoke(dt)
        if (!levelConfig.isTutorial && !levelConfig.isFreeFlight) {
            if (!levelConfig.isTimeTrial) {
                updateWaveDirector(dt)
            }
            updateObstacles(dt, currentSpeed)
            updatePowerUps(dt, currentSpeed)
        }
        if (levelConfig.isTimeTrial || levelConfig.isObstacleCourse) {
            updateCheckpoints(dt, currentSpeed)
        }
        updateEnemies(dt, currentSpeed)
        if (!levelConfig.isFreeFlight && !levelConfig.isTimeTrial) {
            updateAutoFireLockAndShoot(dt)
        }
        updateProjectiles(dt)

        // Ambient atmosphere motes (sand dust / neon rain streaks / alpine snow)
        dustTimer -= dt
        if (dustTimer <= 0f) {
            dustTimer = if (player.isBoosting) 0.020f else 0.044f
            val dust = allocParticle()
            dust.x = rng.nextFloat() * 36f - 18f + player.camX * 0.5f
            dust.y = rng.nextFloat() * 15f - 3.6f
            dust.z = 74f + rng.nextFloat() * 24f
            dust.vx = if (levelConfig.world == com.example.game.assets.WorldId.SNOWY_MOUNTAINS) (rng.nextFloat() - 0.5f) * 3.5f else 0f
            dust.vy = if (levelConfig.world == com.example.game.assets.WorldId.SNOWY_MOUNTAINS) -2.8f else -0.45f
            dust.vz = -currentSpeed * 1.48f
            dust.life = 2.2f
            dust.maxLife = 2.2f
            dust.size = if (levelConfig.world == com.example.game.assets.WorldId.SNOWY_MOUNTAINS) 0.22f + rng.nextFloat() * 0.22f else 0.14f + rng.nextFloat() * 0.18f
            dust.kind = ParticleKind.DUST
            dust.warmTint = rng.nextFloat()
        }

        if (!levelConfig.isTutorial && !levelConfig.isEndless && !levelConfig.isFreeFlight) {
            if (levelConfig.isTimeTrial) {
                if (checkpointsHit >= levelConfig.checkpointCount) {
                    phase = GamePhase.VICTORY
                    starResult = evaluateStars(player.hp, player.maxHp, score, levelConfig.targetScore)
                    audioCues.add(AudioCue.LEVEL_CLEAR)
                } else if (elapsedSeconds >= levelConfig.durationSeconds) {
                    phase = GamePhase.GAME_OVER
                }
            } else {
                checkLevelVictory()
            }
        }
    }

    fun activeBoss(): EnemyUnit? {
        for (i in 0 until enemies.size) {
            if (enemies[i].kind == EnemyKind.MINI_BOSS) return enemies[i]
        }
        return null
    }

    fun drainAudioCues(consumer: (AudioCue) -> Unit) {
        if (audioCues.isEmpty()) return
        for (i in 0 until audioCues.size) consumer(audioCues[i])
        audioCues.clear()
    }

    fun drainHapticCues(consumer: (HapticCue) -> Unit) {
        if (hapticCues.isEmpty()) return
        for (i in 0 until hapticCues.size) consumer(hapticCues[i])
        hapticCues.clear()
    }

    fun toHudState(isSfxEnabled: Boolean): HudState {
        val boss = activeBoss()
        val boostReadyFrac = when {
            player.isBoosting -> (player.boostActiveTimer / player.boostDuration).coerceIn(0f, 1f)
            player.boostCooldownTimer > 0f -> (1f - player.boostCooldownTimer / player.boostCooldownMax).coerceIn(0f, 1f)
            else -> 1f
        }
        return HudState(
            levelNumber = levelConfig.number,
            world = levelConfig.world,
            worldLevelNumber = levelConfig.worldLevelNumber,
            levelTitle = levelConfig.title,
            phase = phase,
            isPaused = isPaused,
            isDailyChallenge = levelConfig.isDailyChallenge,
            isEndless = levelConfig.isEndless,
            endlessWave = endlessWave,
            isAceMode = levelConfig.isAceMode,
            isBossRush = levelConfig.isBossRush,
            bossRushStage = levelConfig.bossRushStage,
            tutorialStep = tutorialStep,
            hp = player.hp,
            maxHp = player.maxHp,
            score = score,
            targetScore = levelConfig.targetScore,
            coinsRun = coinsEarnedRun,
            xpRun = xpEarnedRun,
            destroyedCount = destroyedCount,
            progress = progress,
            elapsedSeconds = elapsedSeconds.toInt(),
            isLocked = player.lockedEnemyId != null && phase == GamePhase.PLAYING,
            showHint = !levelConfig.isTutorial && phase == GamePhase.PLAYING && !hasSteered && elapsedSeconds < 4.0f,
            isSfxEnabled = isSfxEnabled,
            comboMultiplier = comboMultiplier,
            comboTimerFraction = comboTimerFraction,
            isBoosting = player.isBoosting,
            boostReadyFraction = boostReadyFrac,
            boostCooldownSeconds = if (player.boostCooldownTimer > 0f && !player.isBoosting) {
                ceil(player.boostCooldownTimer).toInt()
            } else {
                0
            },
            isRolling = player.isRolling,
            rollReadyFraction = when {
                player.isRolling -> 1f
                player.rollCooldownTimer > 0f -> (1f - player.rollCooldownTimer / ROLL_COOLDOWN).coerceIn(0f, 1f)
                else -> 1f
            },
            rollCooldownSeconds = if (player.rollCooldownTimer > 0f && !player.isRolling) {
                ceil(player.rollCooldownTimer).toInt()
            } else {
                0
            },
            specialChargeFraction = player.specialCharge.coerceIn(0f, 1f),
            shieldSeconds = ceil(player.shieldTimer).toInt(),
            rapidFireSeconds = ceil(player.rapidFireTimer).toInt(),
            coinMagnetSeconds = ceil(player.coinMagnetTimer).toInt(),
            hitDirFlash = player.hitDirFlash,
            hitDirX = player.lastHitDirX,
            bossName = levelConfig.bossName,
            bossHpFraction = if (boss != null) (boss.hp.toFloat() / boss.maxHp.toFloat()).coerceIn(0f, 1f) else 0f,
            hasActiveBoss = boss != null,
            bossIntroTimer = bossIntroTimer,
            bossIntroName = bossIntroName,
            slowMoActive = slowMoTimer > 0f,
            critHitsRun = critHitsRun,
            todPhase = todPhase,
            cameraMode = cameraMode,
            altitudeMeters = player.altitudeMeters.toInt(),
            groundSpeedKmh = player.groundSpeedKmh.toInt(),
            headingDeg = (((Math.toDegrees(player.yawRad.toDouble()).toInt()) % 360) + 360) % 360,
            windSpeedKmh = (hypot(player.windX, player.windY) * 9.5f).toInt(),
            rotorRpmFraction = (player.rotorRpm / 1.5f).coerceIn(0f, 1f),
            isLanded = player.isLanded,
            isFreeFlight = levelConfig.isFreeFlight,
            isTimeTrial = levelConfig.isTimeTrial,
            isObstacleCourse = levelConfig.isObstacleCourse,
            checkpointsHit = checkpointsHit,
            checkpointsTotal = levelConfig.checkpointCount,
            starResult = starResult,
        )
    }

    private fun spawnTutorialTarget() {
        enemies.clear()
        enemies.add(
            EnemyUnit(
                id = nextEntityId++,
                kind = EnemyKind.SCOUT,
                pattern = MovePattern.WEAVE,
                x = 0f,
                y = 1.6f,
                z = 56f,
                anchorX = 0f,
                anchorY = 1.6f,
                hoverZ = 24f,
                bobPhase = 0f,
                weaveSpeed = 0.8f,
                weaveAmpX = 1.2f,
                weaveAmpY = 0.25f,
                hp = 24,
                maxHp = 24,
                fireCooldown = 999f,
                stayDuration = 999f,
                radius = 1.85f,
                baseScore = 150,
                coinReward = 15,
                damageOnCrash = 0,
            )
        )
    }

    private fun updateBoostState(dt: Float) {
        if (player.boostActiveTimer > 0f) {
            player.boostActiveTimer = max(0f, player.boostActiveTimer - dt)
        }
        if (player.boostCooldownTimer > 0f) {
            player.boostCooldownTimer = max(0f, player.boostCooldownTimer - dt)
        }
        val targetBlend = if (player.isBoosting && phase == GamePhase.PLAYING) 1f else 0f
        player.boostBlend += (targetBlend - player.boostBlend) * (1f - exp(-7.5f * dt))
    }

    private fun updatePlayerSteering(dt: Float) {
        flightPhysics.step(
            dt = dt,
            player = player,
            world = levelConfig.world,
            forwardSpeed = activeSpeed,
            agilityScale = appliedStats.agilityScale,
            isFreeFlight = levelConfig.isFreeFlight,
            cameraMode = cameraMode,
        )
    }

    private fun updateDamageSmoke(dt: Float) {
        val hpFrac = player.hp.toFloat() / player.maxHp.coerceAtLeast(1).toFloat()
        if (hpFrac >= 0.55f || player.isLanded) return
        damageSmokeTimer -= dt
        val interval = if (hpFrac < 0.28f) 0.045f else 0.095f
        if (damageSmokeTimer <= 0f) {
            damageSmokeTimer = interval
            val pt = allocParticle()
            pt.x = player.droneX + (rng.nextFloat() - 0.5f) * 0.7f
            pt.y = player.droneY + 0.1f
            pt.z = player.droneZ - 0.3f
            pt.vx = (rng.nextFloat() - 0.5f) * 1.4f
            pt.vy = 0.8f + rng.nextFloat() * 1.2f
            pt.vz = -activeSpeed * 0.32f
            pt.life = 0.75f
            pt.maxLife = 0.75f
            pt.size = if (hpFrac < 0.28f) 0.55f else 0.38f
            pt.kind = if (hpFrac < 0.28f && rng.nextFloat() < 0.35f) ParticleKind.SPARK else ParticleKind.SMOKE
            pt.warmTint = if (pt.kind == ParticleKind.SPARK) 0.9f else 0.2f
        }
    }

    private fun updateCheckpoints(dt: Float, currentSpeed: Float) {
        checkpointSpawnTimer -= dt
        if (checkpointSpawnTimer <= 0f && checkpointsSpawned < levelConfig.checkpointCount) {
            val ring = checkpointPool[checkpointsSpawned % checkpointPool.size]
            ring.active = true
            ring.passed = false
            ring.index = checkpointsSpawned
            ring.x = sin(checkpointsSpawned * 1.35f) * 5.2f
            ring.y = 0.4f + cos(checkpointsSpawned * 0.9f) * 1.7f
            ring.z = PROP_FAR_SPAWN_Z - 20f
            ring.radius = if (levelConfig.isObstacleCourse) 2.85f else 3.35f
            ring.pulsePhase = checkpointsSpawned * 0.7f
            checkpointsSpawned++
            checkpointSpawnTimer = if (levelConfig.isTimeTrial) 3.4f else 4.2f
        }
        for (i in checkpointPool.indices) {
            val ring = checkpointPool[i]
            if (!ring.active) continue
            ring.pulsePhase += dt * 4.5f
            ring.z -= currentSpeed * dt
            if (!ring.passed && ring.z <= player.droneZ + 1.4f && ring.z >= player.droneZ - 2.2f) {
                val dist = hypot(player.droneX - ring.x, player.droneY - ring.y)
                if (dist <= ring.radius + 0.9f) {
                    ring.passed = true
                    ring.active = false
                    checkpointsHit++
                    score += 250 * comboMultiplier
                    coinsEarnedRun += 25
                    xpEarnedRun += 35
                    comboCount = min(MAX_COMBO_MULTIPLIER, comboCount + 1)
                    comboTimer = COMBO_WINDOW_SECONDS
                    bestComboRun = max(bestComboRun, comboCount)
                    player.boostCooldownTimer = max(0f, player.boostCooldownTimer - 1.5f)
                    spawnScorePopup(ring.x, ring.y + 1.2f, player.droneZ + 4f, "GATE $checkpointsHit/${levelConfig.checkpointCount}!", isComboBoost = true)
                    spawnHitSparks(ring.x, ring.y, player.droneZ + 1f, 12)
                    audioCues.add(AudioCue.POWER_UP)
                    hapticCues.add(HapticCue.LIGHT)
                }
            }
            if (ring.z < -6f) {
                ring.active = false
                if (!ring.passed && levelConfig.isTimeTrial && checkpointsSpawned >= levelConfig.checkpointCount) {
                    // Recycle missed ring so time trial remains completable
                    ring.active = true
                    ring.z = PROP_FAR_SPAWN_Z - 20f
                }
            }
        }
    }

    private fun updateDroneTrail(dt: Float, currentSpeed: Float) {
        val sampleInterval = if (player.isBoosting) 0.018f else 0.026f
        for (i in trailSamples.indices) {
            val s = trailSamples[i]
            if (!s.active) continue
            s.age += dt
            s.z -= currentSpeed * (if (player.isBoosting) 0.58f else 0.42f) * dt
            if (s.age > 0.55f || s.z < 0.8f) {
                s.active = false
            }
        }
        trailSampleTimer -= dt
        if (trailSampleTimer <= 0f) {
            trailSampleTimer = sampleInterval
            // Shift samples down (fixed-size array, zero GC allocation)
            for (i in trailSamples.size - 1 downTo 1) {
                val dst = trailSamples[i]
                val src = trailSamples[i - 1]
                dst.active = src.active
                dst.x = src.x
                dst.y = src.y
                dst.z = src.z
                dst.bankRad = src.bankRad
                dst.boostBlend = src.boostBlend
                dst.age = src.age
            }
            trailSamples[0].apply {
                active = true
                x = player.droneX
                y = player.droneY
                z = player.droneZ - 0.55f
                bankRad = player.droneBankRad
                boostBlend = player.boostBlend
                age = 0f
            }
        }
    }

    private fun updateWaveDirector(dt: Float) {
        if (levelConfig.isEndless) {
            if (activeBoss() == null && elapsedSeconds >= nextEndlessBossSec) {
                spawnMiniBoss()
                nextEndlessBossSec = elapsedSeconds + 60f
            }
        } else if (levelConfig.isBossRush && !bossSpawned && elapsedSeconds >= 0.85f) {
            spawnMiniBoss()
            bossSpawned = true
            spawnTimer = 7.5f
        } else if (levelConfig.hasMiniBoss && !bossSpawned && elapsedSeconds >= levelConfig.durationSeconds * 0.48f) {
            spawnMiniBoss()
            bossSpawned = true
            spawnTimer = 6.5f
        }

        if (levelConfig.enableMovingObstacles) {
            val open = levelConfig.isEndless || levelConfig.hasMiniBoss || (levelConfig.durationSeconds - elapsedSeconds > 6f)
            obstacleTimer -= dt
            if (open && obstacleTimer <= 0f && obstacles.size < 3) {
                spawnMovingObstacle()
                val endlessScale = if (levelConfig.isEndless) (1f - (endlessWave - 1) * 0.06f).coerceAtLeast(0.62f) else 1f
                obstacleTimer = (levelConfig.obstacleIntervalSeconds * endlessScale) + rng.nextFloat() * 1.4f
            }
        }

        val hasActiveBossNow = activeBoss() != null
        val maxSimultaneous = when {
            hasActiveBossNow -> 2
            levelConfig.isEndless -> (levelConfig.maxSimultaneousEnemies + (endlessWave - 1) / 2).coerceAtMost(8)
            else -> levelConfig.maxSimultaneousEnemies
        }
        spawnTimer -= dt
        val timeRemaining = levelConfig.durationSeconds - elapsedSeconds
        val allowSpawn = when {
            levelConfig.isEndless -> true
            levelConfig.hasMiniBoss -> !bossDefeated
            else -> timeRemaining > 4.0f
        }
        if (allowSpawn && (spawnTimer <= 0f || (!hasActiveBossNow && enemies.isEmpty())) && enemies.size < maxSimultaneous) {
            spawnWave()
            val endlessIntervalScale = if (levelConfig.isEndless) (1f - (endlessWave - 1) * 0.08f).coerceAtLeast(0.58f) else 1f
            spawnTimer = if (hasActiveBossNow) 6.5f else levelConfig.spawnIntervalSeconds * endlessIntervalScale + rng.nextFloat() * 0.55f
        }
    }

    private fun spawnMovingObstacle() {
        val isVertical = rng.nextFloat() < 0.35f
        val laneOffset = (rng.nextFloat() - 0.5f) * 6.0f
        obstacles.add(
            MovingObstacle(
                id = nextEntityId++,
                x = laneOffset,
                y = if (isVertical) 0.8f else 0.5f,
                z = PROP_FAR_SPAWN_Z - 12f,
                baseX = laneOffset,
                baseY = if (isVertical) 1.0f else 0.5f,
                halfWidth = if (isVertical) 3.4f else 1.55f,
                halfHeight = if (isVertical) 0.95f else 3.2f,
                moveAmp = if (isVertical) 2.2f else 4.2f,
                moveSpeed = if (levelConfig.isBreather) 1.15f else 1.55f + rng.nextFloat() * 0.55f,
                phase = rng.nextFloat() * 6.283f,
                isVertical = isVertical,
                halfDepth = 1.25f,
            )
        )
    }

    private fun spawnWave() {
        waveIndex++
        val count = when {
            bossSpawned -> 1
            waveIndex == 1 && levelConfig.number == 1 -> 1
            levelConfig.isBreather -> 2
            else -> if (rng.nextFloat() < 0.5f) 2 else 3
        }
        val spread = if (count == 1) 0f else if (count == 2) 4.8f else 6.4f
        val aceHpScale = if (levelConfig.isAceMode) ACE_HP_MULTIPLIER else 1f
        val aceFireScale = if (levelConfig.isAceMode) ACE_FIRE_CADENCE_SCALE else 1f
        val hpScale = (if (levelConfig.isDailyChallenge) {
            2.05f
        } else {
            (1f + levelConfig.world.index * 0.45f) * (1f + (levelConfig.worldLevelNumber - 1).coerceAtLeast(0) * 0.14f)
        }) * aceHpScale

        // Every 3rd wave spawns a coordinated tactical squad formation
        val isSquadFormation = !bossSpawned && !levelConfig.isBreather && !levelConfig.isTutorial && waveIndex % 3 == 0 && count >= 2
        val isPincerFormation = isSquadFormation && waveIndex % 6 == 0
        if (isSquadFormation) {
            spawnScorePopup(0f, 3.2f, 34f, if (isPincerFormation) "PINCER SQUAD!" else "V-FORMATION!", isComboBoost = true)
        }

        for (i in 0 until count) {
            val slot = if (count == 1) 0f else (i.toFloat() / (count - 1) * 2f - 1f)
            val anchorX = when {
                isPincerFormation -> (if (count == 3 && i == 1) 0f else if (slot < 0f) -6.8f else 6.8f)
                isSquadFormation -> (slot * 4.4f).coerceIn(-8.2f, 8.2f)
                else -> (slot * spread + (rng.nextFloat() - 0.5f) * 2.2f).coerceIn(-8.2f, 8.2f)
            }
            val formationAnchorY = when {
                isPincerFormation -> if (count == 3 && i == 1) 3.4f else 1.7f
                isSquadFormation -> 1.6f + kotlin.math.abs(slot) * 1.45f
                else -> (0.5f + rng.nextFloat() * 3.6f).coerceIn(0.2f, 4.3f)
            }
            val formationZOffset = when {
                isPincerFormation -> if (count == 3 && i == 1) 12f else 0f
                isSquadFormation -> kotlin.math.abs(slot) * 10f
                else -> i * 7f
            }
            val roll = rng.nextFloat()
            val kind = when {
                isSquadFormation && levelConfig.enableInterceptors && i != 1 -> EnemyKind.INTERCEPTOR
                isSquadFormation -> EnemyKind.SCOUT
                levelConfig.enableInterceptors && roll < 0.34f -> EnemyKind.INTERCEPTOR
                levelConfig.enableTurrets && !bossSpawned && roll in 0.34f..0.58f -> EnemyKind.TURRET
                else -> EnemyKind.SCOUT
            }

            when (kind) {
                EnemyKind.TURRET -> {
                    val turretSideX = (if (slot >= 0f) 1f else -1f) * (5.2f + rng.nextFloat() * 4.4f)
                    val hp = (105 * hpScale).toInt()
                    enemies.add(
                        EnemyUnit(
                            id = nextEntityId++, kind = EnemyKind.TURRET, pattern = MovePattern.ANCHORED,
                            x = turretSideX, y = -2.55f, z = 92f + i * 8f, anchorX = turretSideX, anchorY = -2.55f,
                            hoverZ = 34f, bobPhase = 0f, weaveSpeed = 0f, weaveAmpX = 0f, weaveAmpY = 0f,
                            hp = hp, maxHp = hp,
                            fireCooldown = (1.55f + rng.nextFloat() * 0.85f) * levelConfig.enemyFireCooldownScale * aceFireScale,
                            stayDuration = 12f, radius = 1.75f, baseScore = 280, coinReward = 22, damageOnCrash = 24,
                        )
                    )
                }
                EnemyKind.INTERCEPTOR -> {
                    val anchorY = if (isSquadFormation) formationAnchorY else (1.0f + rng.nextFloat() * 3.4f).coerceIn(0.4f, 4.5f)
                    val hp = (58 * hpScale).toInt()
                    val isOvertaker = if (isSquadFormation) isPincerFormation else rng.nextFloat() < 0.48f
                    val pattern = when {
                        isPincerFormation -> MovePattern.FLANK
                        isSquadFormation -> MovePattern.SWOOP
                        isOvertaker -> MovePattern.OVERTAKE
                        rng.nextBoolean() -> MovePattern.CIRCLE
                        else -> MovePattern.SWOOP
                    }
                    val flankSign = if (slot >= 0f) 1f else -1f
                    enemies.add(
                        EnemyUnit(
                            id = nextEntityId++, kind = EnemyKind.INTERCEPTOR,
                            pattern = pattern,
                            x = if (isOvertaker) flankSign * (5.8f + rng.nextFloat() * 2.2f) else anchorX * 1.15f,
                            y = if (isOvertaker) anchorY else anchorY + 1.8f,
                            z = if (isOvertaker) 2.0f + formationZOffset * 0.25f else 88f + formationZOffset,
                            anchorX = anchorX, anchorY = anchorY,
                            hoverZ = if (isSquadFormation) 21f + formationZOffset * 0.4f else 18f + rng.nextFloat() * 10f,
                            bobPhase = if (isSquadFormation) 0f else rng.nextFloat() * 6.283f,
                            weaveSpeed = if (isSquadFormation) 1.65f else 2.45f + rng.nextFloat() * 1.0f,
                            weaveAmpX = if (isSquadFormation) 2.1f else 3.5f + rng.nextFloat() * 1.6f,
                            weaveAmpY = if (isSquadFormation) 0.85f else 1.45f + rng.nextFloat() * 0.7f,
                            hp = hp, maxHp = hp,
                            fireCooldown = (1.15f + rng.nextFloat() * 0.75f) * levelConfig.enemyFireCooldownScale * aceFireScale,
                            stayDuration = 8.4f + rng.nextFloat() * 2.4f,
                            flightState = if (isOvertaker) EnemyFlightState.OVERTAKING else EnemyFlightState.APPROACHING,
                            retreatDirX = flankSign,
                            retreatDirY = if (rng.nextBoolean()) 1f else -0.45f,
                            circleRadius = 4.2f + rng.nextFloat() * 1.8f,
                            orbitAngle = rng.nextFloat() * 6.283f,
                            radius = 1.45f,
                            baseScore = 340, coinReward = 26, damageOnCrash = 28,
                        )
                    )
                }
                else -> {
                    val pattern = when {
                        isPincerFormation -> MovePattern.FLANK
                        isSquadFormation -> MovePattern.SWOOP
                        else -> when ((waveIndex + i) % 5) {
                            0 -> MovePattern.SWOOP
                            1 -> MovePattern.CIRCLE
                            2 -> MovePattern.WEAVE
                            3 -> MovePattern.OVERTAKE
                            else -> MovePattern.FLANK
                        }
                    }
                    val isOvertaker = !isSquadFormation && pattern == MovePattern.OVERTAKE && !levelConfig.isTutorial && waveIndex > 1
                    val resolvedPattern = if (pattern == MovePattern.OVERTAKE && !isOvertaker) MovePattern.CIRCLE else pattern
                    val flankSign = if (slot >= 0f) 1f else -1f
                    val anchorY = formationAnchorY
                    val hp = (68 * hpScale).toInt()
                    enemies.add(
                        EnemyUnit(
                            id = nextEntityId++, kind = EnemyKind.SCOUT, pattern = resolvedPattern,
                            x = if (isOvertaker) flankSign * (5.6f + rng.nextFloat() * 3.0f) else anchorX * 1.1f,
                            y = if (isOvertaker) 0.8f + rng.nextFloat() * 2.4f else anchorY + 1.4f,
                            z = if (isOvertaker) 2.2f + i * 2.0f else 86f + formationZOffset,
                            anchorX = anchorX, anchorY = anchorY,
                            hoverZ = if (isSquadFormation) 22f + formationZOffset * 0.35f else 20f + rng.nextFloat() * 14f,
                            bobPhase = if (isSquadFormation) 0f else rng.nextFloat() * 6.283f,
                            weaveSpeed = if (isSquadFormation) 1.65f else 1.55f + rng.nextFloat() * 0.85f,
                            weaveAmpX = if (isSquadFormation) 1.9f else 1.9f + rng.nextFloat() * 1.6f,
                            weaveAmpY = if (isSquadFormation) 0.65f else 0.7f + rng.nextFloat() * 0.7f,
                            hp = hp, maxHp = hp,
                            fireCooldown = (1.65f + rng.nextFloat() * 1.1f) * levelConfig.enemyFireCooldownScale * aceFireScale,
                            stayDuration = 10.5f + rng.nextFloat() * 3.0f,
                            flightState = if (isOvertaker) EnemyFlightState.OVERTAKING else EnemyFlightState.APPROACHING,
                            retreatDirX = flankSign,
                            retreatDirY = if (rng.nextBoolean()) 1f else 0.35f,
                            circleRadius = 4.0f + rng.nextFloat() * 2.2f,
                            orbitAngle = rng.nextFloat() * 6.283f,
                            radius = 1.55f,
                            baseScore = 190, coinReward = 15, damageOnCrash = 22,
                        )
                    )
                }
            }
        }
    }

    private fun spawnMiniBoss() {
        val aceHpScale = if (levelConfig.isAceMode) ACE_HP_MULTIPLIER else 1f
        val scaledHp = (levelConfig.bossHp.coerceAtLeast(400) * aceHpScale).toInt()
        enemies.add(
            EnemyUnit(
                id = nextEntityId++, kind = EnemyKind.MINI_BOSS, pattern = MovePattern.BOSS_SWEEP,
                x = 0f, y = 6.5f, z = 92f, anchorX = 0f, anchorY = 2.0f, hoverZ = 27f,
                bobPhase = 0f, weaveSpeed = 0.82f + levelConfig.world.index * 0.14f,
                weaveAmpX = 5.4f, weaveAmpY = 1.25f,
                hp = scaledHp,
                maxHp = scaledHp,
                fireCooldown = 1.75f * (if (levelConfig.isAceMode) ACE_FIRE_CADENCE_SCALE else 1f),
                stayDuration = 999f, radius = 4.2f,
                baseScore = 1500, coinReward = 150, damageOnCrash = 28,
                weakSpotPhase = 0f,
                weakSpotOffsetX = 0f,
                weakSpotOffsetY = 0f,
                weakSpotActive = true,
            )
        )
        bossIntroTimer = 2.1f
        bossIntroName = levelConfig.bossName.ifBlank { "SECTOR GUARDIAN" }
        audioCues.add(AudioCue.BOSS_WARNING)
        audioCues.add(AudioCue.ENEMY_CHARGE)
        shakeIntensity = min(1f, shakeIntensity + 0.55f)
    }

    private fun updateObstacles(dt: Float, currentSpeed: Float) {
        val it = obstacles.iterator()
        while (it.hasNext()) {
            val ob = it.next()
            ob.z -= currentSpeed * 0.92f * dt
            ob.phase += dt * ob.moveSpeed
            ob.hitCooldown = max(0f, ob.hitCooldown - dt)
            if (ob.isVertical) {
                ob.y = (ob.baseY + sin(ob.phase) * ob.moveAmp).coerceIn(-2.2f, 3.8f)
            } else {
                ob.x = (ob.baseX + sin(ob.phase) * ob.moveAmp).coerceIn(-8.6f, 8.6f)
            }
            if (ob.z - ob.halfDepth <= player.droneZ + DRONE_HIT_HALF_Z &&
                ob.z + ob.halfDepth >= player.droneZ - DRONE_HIT_HALF_Z &&
                ob.hitCooldown <= 0f
            ) {
                if (abs(player.droneX - ob.x) < ob.halfWidth + DRONE_HIT_HALF_X &&
                    abs(player.droneY - ob.y) < ob.halfHeight + DRONE_HIT_HALF_Y
                ) {
                    ob.hitCooldown = 0.8f
                    spawnHitSparks(player.droneX, player.droneY, player.droneZ, 12)
                    applyPlayerDamage(20, sourceX = ob.x)
                }
            }
            if (ob.z + ob.halfDepth < 1.0f) it.remove()
        }
    }

    private fun updatePowerUps(dt: Float, currentSpeed: Float) {
        powerUpSpawnTimer -= dt
        if (powerUpSpawnTimer <= 0f) {
            spawnPowerUp(
                x = (rng.nextFloat() * 2f - 1f) * 6.4f,
                y = (rng.nextFloat() * 3.0f - 0.6f).coerceIn(-1.2f, 3.0f),
                z = 78f + rng.nextFloat() * 18f,
            )
            powerUpSpawnTimer = 11.5f + rng.nextFloat() * 5.0f
        }

        for (i in powerUpPool.indices) {
            val item = powerUpPool[i]
            if (!item.active) continue
            item.phase += dt * 4.5f
            item.z -= currentSpeed * 0.62f * dt

            // Gentle magnetic pull while Coin Magnet is active
            if (player.coinMagnetTimer > 0f && item.z < 36f) {
                item.x += (player.droneX - item.x) * min(1f, dt * 4.8f)
                item.y += (player.droneY - item.y) * min(1f, dt * 4.8f)
            }

            if (abs(item.z - player.droneZ) < 2.2f && hypot(item.x - player.droneX, item.y - player.droneY) < 2.4f) {
                when (item.kind) {
                    PowerUpKind.SHIELD -> {
                        player.shieldTimer = 9.0f
                        spawnScorePopup(item.x, item.y + 1.0f, item.z, "SHIELD!", isComboBoost = true)
                    }
                    PowerUpKind.RAPID_FIRE -> {
                        player.rapidFireTimer = 7.0f
                        spawnScorePopup(item.x, item.y + 1.0f, item.z, "RAPID FIRE!", isComboBoost = true)
                    }
                    PowerUpKind.COIN_MAGNET -> {
                        player.coinMagnetTimer = 8.5f
                        spawnScorePopup(item.x, item.y + 1.0f, item.z, "2x MAGNET!", isComboBoost = true)
                    }
                }
                player.specialCharge = (player.specialCharge + 0.14f).coerceIn(0f, 1f)
                audioCues.add(AudioCue.POWER_UP)
                hapticCues.add(HapticCue.LIGHT)
                item.active = false
                continue
            }
            if (item.z < 1.2f) item.active = false
        }
    }

    private fun spawnPowerUp(x: Float, y: Float, z: Float) {
        val kindRoll = rng.nextInt(3)
        val kind = when (kindRoll) {
            0 -> PowerUpKind.SHIELD
            1 -> PowerUpKind.RAPID_FIRE
            else -> PowerUpKind.COIN_MAGNET
        }
        val item = allocPowerUp()
        item.kind = kind
        item.x = x.coerceIn(-7.2f, 7.2f)
        item.y = y.coerceIn(-1.2f, 3.2f)
        item.z = z
        item.phase = rng.nextFloat() * 6.283f
        item.collected = false
    }

    private fun updateEnemies(dt: Float, currentSpeed: Float) {
        val it = enemies.iterator()
        while (it.hasNext()) {
            val e = it.next()
            val prevX = e.x
            val prevY = e.y
            val prevZ = e.z
            e.age += dt
            e.bobPhase += dt * e.weaveSpeed
            e.hitFlash = max(0f, e.hitFlash - dt * 7f)

            if (e.kind == EnemyKind.TURRET) {
                e.z -= currentSpeed * 0.56f * dt
                if (e.z in 12f..64f) updateTelegraphAndFire(e, dt, heavy = true)
                if (e.z <= player.droneZ + 1.4f && e.z >= player.droneZ - 1.4f) {
                    checkEnemyCrashCollision(e)
                    it.remove()
                    continue
                }
                if (e.z < 1.2f) it.remove()
                continue
            }

            if (!e.isRetreating && e.age >= e.stayDuration) {
                e.isRetreating = true
                e.flightState = EnemyFlightState.RETREATING
            }

            if (e.isRetreating) {
                // Retreat: bank sharply outward and either peel away up/side toward horizon or dive past player
                val divePast = e.id % 2 == 0
                if (divePast) {
                    e.z -= currentSpeed * (if (e.kind == EnemyKind.INTERCEPTOR) 1.38f else 1.15f) * dt
                    e.x += e.retreatDirX * 8.5f * dt
                    e.y += (if (e.retreatDirY > 0f) 4.2f else -1.8f) * dt
                } else {
                    e.z += currentSpeed * 0.85f * dt
                    e.x += e.retreatDirX * 11.2f * dt
                    e.y += 5.4f * dt
                }
                if (e.z <= player.droneZ + 1.8f && e.z >= player.droneZ - 1.8f && checkEnemyCrashCollision(e)) {
                    it.remove()
                    continue
                }
                if (e.z < 1.2f || e.z > 112f || abs(e.x) > 28f) {
                    it.remove()
                    continue
                }
            } else if (e.flightState == EnemyFlightState.OVERTAKING) {
                // Overtaking: roar past the player drone from behind the chase camera into forward combat zone
                val overtakeSpeed = (if (e.kind == EnemyKind.INTERCEPTOR) 34f else 26f)
                e.z += overtakeSpeed * dt
                val targetX = e.retreatDirX * 5.2f + sin(e.bobPhase * 1.4f) * 1.5f
                e.x += (targetX - e.x) * min(1f, dt * 3.8f)
                e.y += (e.anchorY - e.y) * min(1f, dt * 3.2f)
                if (e.z >= e.hoverZ) {
                    e.flightState = EnemyFlightState.CIRCLING
                    e.orbitAngle = if (e.retreatDirX >= 0f) 0f else 3.14159f
                }
            } else {
                val targetX: Float
                val targetY: Float
                val targetZ: Float
                when {
                    e.flightState == EnemyFlightState.CIRCLING || e.pattern == MovePattern.CIRCLE -> {
                        e.flightState = EnemyFlightState.CIRCLING
                        e.orbitAngle += dt * (if (e.kind == EnemyKind.INTERCEPTOR) 1.75f else 1.25f) * (if (e.id % 2 == 0) 1f else -1f)
                        targetX = (e.anchorX * 0.45f + cos(e.orbitAngle) * e.circleRadius).coerceIn(-8.6f, 8.6f)
                        targetY = (e.anchorY + sin(e.orbitAngle) * (e.weaveAmpY * 1.35f + 0.6f)).coerceIn(-0.6f, 4.9f)
                        targetZ = (e.hoverZ + sin(e.orbitAngle) * 7.5f).coerceIn(15.5f, 40f)
                    }
                    e.pattern == MovePattern.SWOOP -> {
                        e.flightState = EnemyFlightState.ENGAGING
                        targetX = (e.anchorX + sin(e.bobPhase) * (e.weaveAmpX * 1.25f)).coerceIn(-8.6f, 8.6f)
                        targetY = (e.anchorY + sin(e.bobPhase * 2f) * e.weaveAmpY).coerceIn(-0.6f, 4.9f)
                        targetZ = e.hoverZ
                    }
                    e.pattern == MovePattern.FLANK -> {
                        e.flightState = EnemyFlightState.ENGAGING
                        val sideDir = if (e.anchorX >= 0f) -1f else 1f
                        val slide = (1f - cos(e.bobPhase * 0.65f)) * 0.5f
                        targetX = (e.anchorX + sideDir * slide * 5.2f).coerceIn(-8.8f, 8.8f)
                        targetY = (e.anchorY + cos(e.bobPhase) * e.weaveAmpY).coerceIn(-0.4f, 4.6f)
                        targetZ = e.hoverZ
                    }
                    e.pattern == MovePattern.BOSS_SWEEP -> {
                        e.flightState = EnemyFlightState.ENGAGING
                        targetX = sin(e.bobPhase) * e.weaveAmpX
                        targetY = e.anchorY + cos(e.bobPhase * 1.6f) * e.weaveAmpY
                        targetZ = e.hoverZ
                        e.weakSpotPhase += dt * (1.25f + levelConfig.world.index * 0.12f)
                        e.weakSpotOffsetX = sin(e.weakSpotPhase * 1.35f) * 2.15f
                        e.weakSpotOffsetY = cos(e.weakSpotPhase * 2.0f) * 0.55f
                        e.weakSpotActive = true
                    }
                    else -> {
                        e.flightState = EnemyFlightState.ENGAGING
                        targetX = (e.anchorX + sin(e.bobPhase) * e.weaveAmpX).coerceIn(-8.6f, 8.6f)
                        targetY = (e.anchorY + cos(e.bobPhase * 1.3f) * e.weaveAmpY).coerceIn(-0.4f, 4.9f)
                        targetZ = e.hoverZ
                    }
                }
                val trackRate = when (e.kind) {
                    EnemyKind.INTERCEPTOR -> 5.2f
                    EnemyKind.MINI_BOSS -> 2.1f
                    else -> 3.5f
                }
                e.x += (targetX - e.x) * min(1f, dt * trackRate)
                e.y += (targetY - e.y) * min(1f, dt * trackRate)
                e.z += (targetZ - e.z) * min(1f, dt * (if (e.kind == EnemyKind.MINI_BOSS) 1.15f else 2.2f))

                if (!levelConfig.isTutorial) {
                    val minZ = if (e.kind == EnemyKind.MINI_BOSS) 16f else 14f
                    val maxZ = if (e.kind == EnemyKind.MINI_BOSS) 42f else 56f
                    if (e.z in minZ..maxZ) updateTelegraphAndFire(e, dt, heavy = e.kind == EnemyKind.MINI_BOSS)
                }
            }

            // Compute actual velocity & dynamic banking angle so enemies roll convincingly into turns
            val invDt = 1f / max(dt, 0.001f)
            e.vx = (e.x - prevX) * invDt
            e.vy = (e.y - prevY) * invDt
            e.vz = (e.z - prevZ) * invDt
            val targetBank = (-e.vx * 0.068f).coerceIn(-0.72f, 0.72f)
            e.bankRad += (targetBank - e.bankRad) * min(1f, dt * 8f)

            if (e.z < 1.3f) it.remove()
        }
    }

    private fun updateTelegraphAndFire(e: EnemyUnit, dt: Float, heavy: Boolean) {
        e.fireCooldown -= dt
        val telegraphWindow = if (e.kind == EnemyKind.INTERCEPTOR) 0.45f else 0.62f
        if (e.fireCooldown < telegraphWindow && e.fireCooldown > 0f) {
            e.telegraphCharge = (1f - e.fireCooldown / telegraphWindow).coerceIn(0f, 1f)
            if (!e.chargeSoundPlayed) {
                e.chargeSoundPlayed = true
                audioCues.add(AudioCue.ENEMY_CHARGE)
            }
        } else {
            e.telegraphCharge = 0f
        }
        if (e.fireCooldown <= 0f) {
            val aceFireScale = if (levelConfig.isAceMode) ACE_FIRE_CADENCE_SCALE else 1f
            if (e.kind == EnemyKind.MINI_BOSS) {
                fireBossVolley(e)
                e.fireCooldown = ((1.55f - levelConfig.world.index * 0.16f).coerceAtLeast(1.05f)) * aceFireScale
            } else {
                val dualBurst = levelConfig.world.index > 0 || levelConfig.worldLevelNumber >= 5 || levelConfig.isDailyChallenge
                if (dualBurst && e.kind == EnemyKind.INTERCEPTOR) {
                    fireEnemyBolt(e, offsetX = -0.85f, heavy = false)
                    fireEnemyBolt(e, offsetX = 0.85f, heavy = false)
                } else {
                    fireEnemyBolt(e, offsetX = 0f, heavy = heavy)
                }
                val baseCd = when (e.kind) {
                    EnemyKind.INTERCEPTOR -> 1.55f + rng.nextFloat() * 0.65f
                    EnemyKind.TURRET -> 1.95f + rng.nextFloat() * 0.85f
                    else -> 2.05f + rng.nextFloat() * 1.1f
                }
                e.fireCooldown = baseCd * levelConfig.enemyFireCooldownScale * aceFireScale
            }
            e.telegraphCharge = 0f
            e.chargeSoundPlayed = false
        }
    }

    private fun checkEnemyCrashCollision(e: EnemyUnit): Boolean {
        if (hypot(e.x - player.droneX, e.y - player.droneY) < e.radius + 1.25f) {
            spawnExplosion(e.x, e.y, player.droneZ, big = e.kind == EnemyKind.MINI_BOSS)
            applyPlayerDamage(e.damageOnCrash, sourceX = e.x)
            return true
        }
        return false
    }

    private fun updateAutoFireLockAndShoot(dt: Float) {
        player.fireCooldown = max(0f, player.fireCooldown - dt)
        var bestEnemy: EnemyUnit? = null
        var bestDist = Float.MAX_VALUE
        for (i in 0 until enemies.size) {
            val e = enemies[i]
            if (e.z <= player.droneZ + 1.8f || e.z > 90f) continue
            val projX = (e.x - player.camX) / e.z
            val projY = (e.y - player.camY) / e.z
            val aimRefX = (player.droneX - player.camX) / AIM_CONVERGE_Z + player.aimX * 0.42f
            val aimRefY = (player.droneY - player.camY) / AIM_CONVERGE_Z + player.aimY * 0.25f
            val angRadius = (e.radius / e.z) + LOCK_ASSIST_RADIUS + 0.04f + appliedStats.lockAssistBonus
            val d = hypot(projX - aimRefX, projY - aimRefY)
            if (d <= angRadius && d < bestDist) {
                bestDist = d
                bestEnemy = e
            }
        }
        player.lockedEnemyId = bestEnemy?.id
        player.lockPulse += ((if (bestEnemy != null) 1f else 0f) - player.lockPulse) * min(1f, dt * 14f)
        if (bestEnemy != null && player.fireCooldown <= 0f) {
            firePlayerBolt(bestEnemy)
            val baseInterval = PLAYER_FIRE_INTERVAL * appliedStats.fireIntervalScale
            val rapidScale = if (player.rapidFireTimer > 0f) 0.52f else 1f
            val boostScale = if (player.isBoosting) 0.85f else 1f
            player.fireCooldown = baseInterval * rapidScale * boostScale
        }
    }

    private fun firePlayerBolt(target: EnemyUnit) {
        val leftSide = player.alternateGun
        player.alternateGun = !player.alternateGun
        if (leftSide) player.muzzleFlashLeft = 1f else player.muzzleFlashRight = 1f

        val wingOffset = if (leftSide) -1.18f else 1.18f
        val cosB = cos(player.droneBankRad)
        val sinB = sin(player.droneBankRad)
        val startX = player.droneX + wingOffset * cosB
        val startY = player.droneY + wingOffset * sinB - 0.1f
        val startZ = player.droneZ + 0.85f
        var aimTargetX = target.x
        var aimTargetY = target.y
        if (target.weakSpotActive) {
            val wsX = target.x + target.weakSpotOffsetX
            val wsY = target.y + target.weakSpotOffsetY
            val reticleX = (player.droneX - player.camX) / AIM_CONVERGE_Z + player.aimX * 0.42f
            val reticleY = (player.droneY - player.camY) / AIM_CONVERGE_Z + player.aimY * 0.25f
            val wsProjX = (wsX - player.camX) / target.z
            val wsProjY = (wsY - player.camY) / target.z
            if (hypot(reticleX - wsProjX, reticleY - wsProjY) <= 0.22f) {
                aimTargetX = wsX
                aimTargetY = wsY
            }
        }
        val dx = aimTargetX - startX
        val dy = aimTargetY - startY
        val dz = target.z - startZ
        val len = max(0.01f, sqrt(dx * dx + dy * dy + dz * dz))
        val speed = 138f

        allocProjectile().apply {
            x = startX; y = startY; z = startZ
            prevX = startX; prevY = startY; prevZ = startZ
            vx = (dx / len) * speed; vy = (dy / len) * speed; vz = (dz / len) * speed
            fromPlayer = true
            damage = player.boltDamage
            isHeavy = false
            life = 1.0f; maxLife = 1.0f
        }
        audioCues.add(AudioCue.LASER)
    }

    private fun fireEnemyBolt(unit: EnemyUnit, offsetX: Float, heavy: Boolean) {
        val targetX = player.droneX
        val targetY = player.droneY
        val startX = unit.x + offsetX
        val startY = unit.y - 0.2f
        val startZ = unit.z - 0.8f
        val dx = targetX - startX
        val dy = targetY - startY
        val dz = player.droneZ - startZ
        val len = max(0.01f, sqrt(dx * dx + dy * dy + dz * dz))
        val aceSpeedScale = if (levelConfig.isAceMode) ACE_SHOT_SPEED_MULTIPLIER else 1f
        val speed = (if (heavy) 35f else if (unit.kind == EnemyKind.INTERCEPTOR) 38f else 30f) * aceSpeedScale

        allocProjectile().apply {
            x = startX; y = startY; z = startZ
            prevX = startX; prevY = startY; prevZ = startZ
            vx = (dx / len) * speed; vy = (dy / len) * speed; vz = (dz / len) * speed
            fromPlayer = false
            damage = if (heavy) 20 else 15
            isHeavy = heavy
            life = 3.2f; maxLife = 3.2f
        }
    }

    private fun fireBossVolley(boss: EnemyUnit) {
        boss.bossPhase = (boss.bossPhase + 1) % 3
        when (levelConfig.world) {
            WorldId.SNOWY_MOUNTAINS -> {
                // Dense blizzard ice-barrage spread
                val offsets = if (boss.bossPhase == 1) floatArrayOf(-4.2f, -2.5f, -0.8f, 0.8f, 2.5f, 4.2f) else floatArrayOf(-3.4f, -1.7f, 0f, 1.7f, 3.4f)
                for (ox in offsets) fireEnemyBolt(boss, ox, heavy = abs(ox) < 2f)
            }
            WorldId.SPACE -> {
                // High-speed focused orbital plasma lance burst
                fireEnemyBolt(boss, -1.0f, heavy = true)
                fireEnemyBolt(boss, 0f, heavy = true)
                fireEnemyBolt(boss, 1.0f, heavy = true)
                if (boss.bossPhase == 2) {
                    fireEnemyBolt(boss, -3.5f, heavy = false)
                    fireEnemyBolt(boss, 3.5f, heavy = false)
                }
            }
            WorldId.NEON_CITY -> {
                // Twin alternating cyber EMP crisscross volley
                if (boss.bossPhase == 0) {
                    fireEnemyBolt(boss, -3.8f, heavy = true)
                    fireEnemyBolt(boss, -1.2f, heavy = false)
                    fireEnemyBolt(boss, 1.2f, heavy = false)
                    fireEnemyBolt(boss, 3.8f, heavy = true)
                } else {
                    fireEnemyBolt(boss, -2.8f, heavy = true)
                    fireEnemyBolt(boss, 0f, heavy = true)
                    fireEnemyBolt(boss, 2.8f, heavy = true)
                }
            }
            WorldId.ROADWAYS -> {
                // Wide highway lane-sweep mines
                for (ox in floatArrayOf(-4.4f, -2.2f, 0f, 2.2f, 4.4f)) {
                    if ((ox > 0f && boss.bossPhase == 0) || (ox < 0f && boss.bossPhase == 1) || boss.bossPhase == 2) {
                        fireEnemyBolt(boss, ox, heavy = true)
                    }
                }
            }
            WorldId.DESERT_CANYON -> {
                // Wide sandstorm fan volley
                when (boss.bossPhase) {
                    0 -> {
                        fireEnemyBolt(boss, -3.6f, heavy = true)
                        fireEnemyBolt(boss, 0f, heavy = true)
                        fireEnemyBolt(boss, 3.6f, heavy = true)
                    }
                    1 -> {
                        fireEnemyBolt(boss, -4.0f, heavy = false)
                        fireEnemyBolt(boss, -1.8f, heavy = true)
                        fireEnemyBolt(boss, 1.8f, heavy = true)
                        fireEnemyBolt(boss, 4.0f, heavy = false)
                    }
                    else -> {
                        fireEnemyBolt(boss, -3.0f, heavy = true)
                        fireEnemyBolt(boss, -1.0f, heavy = false)
                        fireEnemyBolt(boss, 1.0f, heavy = false)
                        fireEnemyBolt(boss, 3.0f, heavy = true)
                    }
                }
            }
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (idx in projectilePool.indices) {
            val p = projectilePool[idx]
            if (!p.active) continue
            p.prevX = p.x; p.prevY = p.y; p.prevZ = p.z
            p.x += p.vx * dt; p.y += p.vy * dt; p.z += p.vz * dt
            p.life -= dt

            var deactivate = p.life <= 0f || p.z > 106f || p.z < -2f
            if (!deactivate && p.fromPlayer) {
                for (i in enemies.size - 1 downTo 0) {
                    val e = enemies[i]
                    val dx = p.x - e.x
                    val dy = p.y - e.y
                    val dz = p.z - e.z
                    val hitR = e.radius + 0.95f
                    if (abs(dz) < 4.6f && dx * dx + dy * dy <= hitR * hitR) {
                        val isWeakSpotCrit = e.weakSpotActive &&
                            hypot(p.x - (e.x + e.weakSpotOffsetX), p.y - (e.y + e.weakSpotOffsetY)) <= 2.25f
                        val finalDmg = if (isWeakSpotCrit) (p.damage * 2.2f).toInt() else p.damage
                        e.hp -= finalDmg
                        e.hitFlash = 1f
                        hitMarkerFlash = 1f
                        spawnHitSparks(p.x, p.y, p.z, if (isWeakSpotCrit) 13 else 7)
                        if (isWeakSpotCrit) {
                            critHitsRun++
                            player.specialCharge = (player.specialCharge + 0.055f).coerceIn(0f, 1f)
                            spawnScorePopup(p.x, p.y + 1.15f, p.z, "CRIT!", isComboBoost = true)
                            audioCues.add(AudioCue.CRIT_HIT)
                        }
                        if (e.hp <= 0) handleEnemyDestroyed(i, e) else {
                            score += if (isWeakSpotCrit) 45 else 15
                            if (!isWeakSpotCrit) audioCues.add(AudioCue.ENEMY_HIT)
                        }
                        deactivate = true
                        break
                    }
                }
            } else if (!deactivate && !p.fromPlayer && p.z <= player.droneZ + 1.1f && p.prevZ >= player.droneZ - 1.1f) {
                if (hypot(p.x - player.droneX, p.y - player.droneY) < 1.85f && player.damageGraceTimer <= 0f) {
                    applyPlayerDamage(p.damage, sourceX = p.x)
                    deactivate = true
                }
            }
            if (deactivate) p.active = false
        }
    }

    private fun handleEnemyDestroyed(index: Int, e: EnemyUnit, chargeSpecial: Boolean = true) {
        enemies.removeAt(index)
        destroyedCount++

        comboCount = if (comboTimer > 0f) comboCount + 1 else 1
        comboTimer = COMBO_WINDOW_SECONDS
        val mult = comboMultiplier
        if (mult > bestComboRun) bestComboRun = mult
        val earned = e.baseScore * mult
        score += earned
        val magnetScale = if (player.coinMagnetTimer > 0f) 2f else 1f
        val aceRewardScale = if (levelConfig.isAceMode) 2f else 1f
        val coinsGained = (e.coinReward * appliedStats.coinMultiplier * magnetScale * aceRewardScale).toInt().coerceAtLeast(1)
        coinsEarnedRun += coinsGained

        val isBoss = e.kind == EnemyKind.MINI_BOSS
        if (chargeSpecial) {
            player.specialCharge = (player.specialCharge + if (isBoss) 0.45f else 0.11f).coerceIn(0f, 1f)
        }
        val baseXp = when (e.kind) {
            EnemyKind.MINI_BOSS -> 240
            EnemyKind.INTERCEPTOR -> 42
            EnemyKind.TURRET -> 36
            EnemyKind.SCOUT -> 24
        }
        xpEarnedRun += (baseXp * appliedStats.xpMultiplier * aceRewardScale).toInt().coerceAtLeast(1)

        // Chance for collectable weapon/part drop on kill (guaranteed from bosses!)
        if (!levelConfig.isTutorial && droppedGearIdRun == null) {
            val dropChance = if (isBoss) 1f else 0.14f
            if (rng.nextFloat() < dropChance) {
                droppedGearIdRun = RpgCatalog.pickDropGear(levelConfig.world, isBoss, rng.nextFloat()).id
                spawnScorePopup(e.x, e.y + 1.9f, e.z, "GEAR DROP!", isComboBoost = true)
            }
        }
        // Chance for mid-flight power-up drop ring
        if (!levelConfig.isTutorial && (isBoss || rng.nextFloat() < 0.22f)) {
            spawnPowerUp(e.x, e.y, max(e.z, 26f))
        }

        spawnExplosion(e.x, e.y, e.z, big = isBoss)
        spawnFlyingCoins(e.x, e.y, e.z, count = if (isBoss) 9 else 3)
        spawnScorePopup(
            x = e.x, y = e.y + 0.9f, z = e.z,
            text = if (mult > 1) "+$earned x$mult" else "+$earned",
            isComboBoost = mult > 1 || isBoss,
        )

        shakeIntensity = min(1f, shakeIntensity + if (isBoss) 0.95f else 0.44f)
        if (isBoss) {
            hitStopTimer = 0.08f
            slowMoTimer = 1.25f
        }
        audioCues.add(AudioCue.ENEMY_EXPLODE)
        hapticCues.add(if (isBoss) HapticCue.HEAVY_HIT else HapticCue.EXPLOSION)

        if (isBoss) {
            bossDefeated = true
            bossesDefeatedRun++
        }
        if (tutorialStep == TutorialStep.SHOOT) {
            tutorialStep = TutorialStep.BOOST
            player.boostCooldownTimer = 0f
        }
    }

    private fun checkLevelVictory() {
        if (phase != GamePhase.PLAYING) return
        val won = if (levelConfig.hasMiniBoss) {
            bossDefeated && slowMoTimer <= 0f
        } else {
            elapsedSeconds >= levelConfig.durationSeconds
        }
        if (won) {
            phase = GamePhase.VICTORY
            score += player.hp * 10
            player.lockedEnemyId = null
            val rank = com.example.game.data.MissionRank.evaluate(
                hp = player.hp,
                maxHp = player.maxHp,
                score = score,
                targetScore = levelConfig.targetScore,
                bestCombo = bestComboRun,
                critHits = critHitsRun,
            )
            starResult = evaluateStars(player.hp, player.maxHp, score, levelConfig.targetScore).copy(
                rank = rank,
                isAceRun = levelConfig.isAceMode,
                critHitsRun = critHitsRun,
                bossRushStageReached = levelConfig.bossRushStage,
            )
            audioCues.add(AudioCue.LEVEL_CLEAR)
            hapticCues.add(HapticCue.BOOST)
        }
    }

    private fun applyPlayerDamage(amount: Int, sourceX: Float = player.droneX) {
        if (amount <= 0 || phase != GamePhase.PLAYING) return
        if (player.isRolling) {
            spawnScorePopup(player.droneX, player.droneY + 1.2f, player.droneZ, "EVADE!", isComboBoost = true)
            return
        }
        if (player.damageGraceTimer > 0f) return
        player.lastHitDirX = ((sourceX - player.droneX) / 5.0f).coerceIn(-1f, 1f)
        player.hitDirFlash = 1f
        if (player.shieldTimer > 0f) {
            player.shieldTimer = 0f
            player.damageGraceTimer = 0.65f
            shakeIntensity = min(1f, shakeIntensity + 0.35f)
            spawnScorePopup(player.droneX, player.droneY + 1.2f, player.droneZ, "BLOCKED!", isComboBoost = true)
            audioCues.add(AudioCue.ENEMY_HIT)
            hapticCues.add(HapticCue.LIGHT)
            return
        }
        val mitigated = (amount * appliedStats.damageTakenScale).toInt().coerceAtLeast(1)
        player.hp = max(0, player.hp - mitigated)
        player.damageFlash = 1f
        player.damageGraceTimer = 0.42f + appliedStats.damageGraceBonus
        comboCount = 0
        comboTimer = 0f
        shakeIntensity = min(1f, shakeIntensity + 0.80f)
        audioCues.add(AudioCue.PLAYER_HIT)
        hapticCues.add(HapticCue.HEAVY_HIT)
        if (player.hp <= 0) {
            phase = GamePhase.GAME_OVER
            player.lockedEnemyId = null
            starResult = StarGoalResult()
        }
    }

    private fun spawnHitSparks(x: Float, y: Float, z: Float, count: Int) {
        repeat(count) {
            allocParticle().apply {
                this.x = x; this.y = y; this.z = z
                vx = (rng.nextFloat() - 0.5f) * 16f
                vy = (rng.nextFloat() - 0.5f) * 13f
                vz = (rng.nextFloat() - 0.5f) * 10f - 4f
                life = 0.20f + rng.nextFloat() * 0.16f; maxLife = 0.36f
                size = 0.20f + rng.nextFloat() * 0.20f
                kind = ParticleKind.SPARK
                warmTint = rng.nextFloat()
            }
        }
    }

    private fun spawnExplosion(x: Float, y: Float, z: Float, big: Boolean) {
        val scale = if (big) 2.2f else 1f
        allocParticle().apply {
            this.x = x; this.y = y; this.z = z; vx = 0f; vy = 0f; vz = 0f
            life = 0.40f * scale; maxLife = 0.40f * scale; size = 5.6f * scale; kind = ParticleKind.SHOCKWAVE
        }
        allocParticle().apply {
            this.x = x; this.y = y; this.z = z; vx = 0f; vy = 0f; vz = 0f
            life = 0.22f * scale; maxLife = 0.22f * scale; size = 4.0f * scale; kind = ParticleKind.MUZZLE
        }
        repeat(if (big) 32 else 18) {
            val angle = rng.nextFloat() * 6.283f
            val speed = (6f + rng.nextFloat() * 19f) * (if (big) 1.35f else 1f)
            allocParticle().apply {
                this.x = x; this.y = y; this.z = z
                vx = cos(angle) * speed; vy = sin(angle) * speed + 1.8f; vz = (rng.nextFloat() - 0.5f) * 14f
                life = 0.38f + rng.nextFloat() * 0.32f; maxLife = 0.70f
                size = 0.28f + rng.nextFloat() * 0.36f; kind = ParticleKind.SPARK; warmTint = rng.nextFloat()
            }
        }
        repeat(if (big) 18 else 9) {
            val angle = rng.nextFloat() * 6.283f
            val speed = (5f + rng.nextFloat() * 16f) * (if (big) 1.25f else 1f)
            allocParticle().apply {
                this.x = x; this.y = y; this.z = z
                vx = cos(angle) * speed; vy = sin(angle) * speed + 4.5f; vz = (rng.nextFloat() - 0.5f) * 12f - 6f
                life = 0.75f + rng.nextFloat() * 0.45f; maxLife = 1.2f
                size = (0.48f + rng.nextFloat() * 0.46f) * (if (big) 1.35f else 1f)
                kind = ParticleKind.DEBRIS; warmTint = rng.nextFloat()
                rotDeg = rng.nextFloat() * 360f; rotSpeed = (rng.nextFloat() * 2f - 1f) * 520f
            }
        }
        repeat(if (big) 16 else 8) {
            allocParticle().apply {
                this.x = x + (rng.nextFloat() - 0.5f) * 1.6f * scale
                this.y = y + (rng.nextFloat() - 0.5f) * 1.2f * scale
                this.z = z + (rng.nextFloat() - 0.5f) * 1.2f * scale
                vx = (rng.nextFloat() - 0.5f) * 5.8f; vy = 1.8f + rng.nextFloat() * 4.4f; vz = -4f + rng.nextFloat() * 4f
                life = 0.65f + rng.nextFloat() * 0.45f; maxLife = 1.1f
                size = (1.45f + rng.nextFloat() * 1.6f) * (if (big) 1.3f else 1f); kind = ParticleKind.SMOKE
            }
        }
    }

    private fun spawnScorePopup(x: Float, y: Float, z: Float, text: String, isComboBoost: Boolean) {
        allocPopup().apply {
            this.x = x; this.y = y; this.z = z.coerceAtLeast(10f)
            vy = 2.8f; life = 0.85f; maxLife = 0.85f; this.text = text; this.isComboBoost = isComboBoost
        }
    }

    private fun updateParticles(dt: Float, currentSpeed: Float) {
        for (i in particlePool.indices) {
            val pt = particlePool[i]
            if (!pt.active) continue
            pt.life -= dt
            if (pt.life <= 0f) { pt.active = false; continue }
            pt.x += pt.vx * dt; pt.y += pt.vy * dt; pt.z += pt.vz * dt
            when (pt.kind) {
                ParticleKind.SPARK -> { pt.vy -= 14f * dt; pt.z -= currentSpeed * 0.22f * dt }
                ParticleKind.DEBRIS -> { pt.vy -= 19f * dt; pt.z -= currentSpeed * 0.35f * dt; pt.rotDeg += pt.rotSpeed * dt }
                ParticleKind.SMOKE -> { pt.vx *= 0.96f; pt.z -= currentSpeed * 0.30f * dt }
                ParticleKind.DUST -> if (pt.z < 1.4f) pt.active = false
                else -> Unit
            }
        }
    }

    private fun updatePopups(dt: Float) {
        for (i in popupPool.indices) {
            val pop = popupPool[i]
            if (!pop.active) continue
            pop.life -= dt
            if (pop.life <= 0f) { pop.active = false; continue }
            pop.y += pop.vy * dt
        }
    }

    private fun spawnFlyingCoins(wx: Float, wy: Float, wz: Float, count: Int) {
        val safeZ = wz.coerceAtLeast(4f)
        val startFracX = (0.5f + ((wx - player.camX) / safeZ) * 0.62f).coerceIn(0.12f, 0.88f)
        val startFracY = (0.44f - ((wy - player.camY) / safeZ) * 1.05f).coerceIn(0.18f, 0.78f)
        repeat(count) { i ->
            val fc = allocFlyingCoin()
            fc.startX = startFracX + (rng.nextFloat() - 0.5f) * 0.06f
            fc.startY = startFracY + (rng.nextFloat() - 0.5f) * 0.06f
            fc.controlX = (fc.startX + 0.54f) * 0.5f + (rng.nextFloat() - 0.5f) * 0.28f
            fc.controlY = min(fc.startY, 0.14f) - rng.nextFloat() * 0.18f
            fc.elapsed = -i * 0.055f
            fc.duration = 0.58f + rng.nextFloat() * 0.14f
            fc.spinPhase = rng.nextFloat() * 6.283f
        }
    }

    private fun updateFlyingCoins(dt: Float) {
        for (i in flyingCoinPool.indices) {
            val fc = flyingCoinPool[i]
            if (!fc.active) continue
            fc.elapsed += dt
            fc.spinPhase += dt * 14f
            if (fc.elapsed >= fc.duration) {
                fc.active = false
                coinCounterPulse = 1f
            }
        }
    }

    private fun updateScreenShake(dt: Float) {
        if (shakeIntensity > 0.005f) {
            shakeOffsetX = (rng.nextFloat() * 2f - 1f) * shakeIntensity * 18f
            shakeOffsetY = (rng.nextFloat() * 2f - 1f) * shakeIntensity * 14f
            shakeIntensity = max(0f, shakeIntensity - dt * 2.8f)
        } else {
            shakeIntensity = 0f; shakeOffsetX = 0f; shakeOffsetY = 0f
        }
    }

    private fun seedInitialCanyonProps() {
        canyonProps.clear()
        lastPropVariantLeft = -1
        lastPropVariantRight = -1
        lastPropColorLeft = -1
        lastPropColorRight = -1
        landmarkCounterLeft = 0
        landmarkCounterRight = 1
        var zLeft = 10f
        var zRight = 14.5f
        for (i in 0 until PROPS_PER_SIDE) {
            val left = CanyonProp(0f, -4.2f, zLeft, 6f, 10f, 5f, -1, 0, 0.5f)
            configureBuilding(left, -1, zLeft)
            canyonProps.add(left)
            zLeft += left.depth + MIN_PROP_GAP + rng.nextFloat() * (MAX_PROP_GAP - MIN_PROP_GAP)

            val right = CanyonProp(0f, -4.2f, zRight, 6f, 10f, 5f, 1, 0, 0.5f)
            configureBuilding(right, 1, zRight)
            canyonProps.add(right)
            zRight += right.depth + MIN_PROP_GAP + rng.nextFloat() * (MAX_PROP_GAP - MIN_PROP_GAP)
        }
    }

    /**
     * Reuses a CanyonProp in-place with one of 9 varied building silhouettes, colors,
     * window patterns, and rooftop details—never repeating the immediately preceding type or color.
     */
    private fun configureBuilding(prop: CanyonProp, side: Int, z: Float) {
        val prevVariant = if (side < 0) lastPropVariantLeft else lastPropVariantRight
        val prevColor = if (side < 0) lastPropColorLeft else lastPropColorRight

        var variant = rng.nextInt(BUILDING_TYPE_COUNT)
        if (variant == prevVariant) variant = (variant + 1 + rng.nextInt(BUILDING_TYPE_COUNT - 1)) % BUILDING_TYPE_COUNT

        var colorIndex = rng.nextInt(BUILDING_COLOR_COUNT)
        if (colorIndex == prevColor) colorIndex = (colorIndex + 1 + rng.nextInt(BUILDING_COLOR_COUNT - 1)) % BUILDING_COLOR_COUNT

        if (side < 0) {
            lastPropVariantLeft = variant
            lastPropColorLeft = colorIndex
        } else {
            lastPropVariantRight = variant
            lastPropColorRight = colorIndex
        }

        // Varied footprint, height, depth, and roof silhouette per building type (0..8)
        val width = when (variant) {
            0 -> 5.2f + rng.nextFloat() * 3.0f  // Classic Flat Tower
            1 -> 6.8f + rng.nextFloat() * 3.4f  // Stepped Ziggurat
            2 -> 3.0f + rng.nextFloat() * 1.6f  // Spire Needle
            3 -> 5.6f + rng.nextFloat() * 2.8f  // Slanted Wedge Atrium
            4 -> 8.2f + rng.nextFloat() * 3.8f  // Twin-Wing Complex
            5 -> 6.0f + rng.nextFloat() * 2.8f  // Dome Observatory
            6 -> 7.6f + rng.nextFloat() * 3.4f  // Industrial Hangar
            7 -> 6.0f + rng.nextFloat() * 2.6f  // Billboard Plaza
            else -> 5.8f + rng.nextFloat() * 2.8f // Cantilever Mesa Tower
        }
        val height = when (variant) {
            0 -> 9.5f + rng.nextFloat() * 10.0f
            1 -> 12.5f + rng.nextFloat() * 11.5f
            2 -> 18.0f + rng.nextFloat() * 12.0f
            3 -> 8.0f + rng.nextFloat() * 8.0f
            4 -> 6.0f + rng.nextFloat() * 5.2f
            5 -> 5.8f + rng.nextFloat() * 4.2f
            6 -> 5.2f + rng.nextFloat() * 3.6f
            7 -> 6.5f + rng.nextFloat() * 5.8f
            else -> 11.0f + rng.nextFloat() * 9.0f
        }
        val depth = when (variant) {
            2 -> 3.0f + rng.nextFloat() * 1.6f
            4, 6 -> 6.8f + rng.nextFloat() * 3.8f
            else -> 4.6f + rng.nextFloat() * 3.6f
        }
        // Keep most buildings safely framing the corridor, with occasional closer landmarks at 8.2f
        val innerEdge = if (rng.nextFloat() < 0.22f) 8.2f + rng.nextFloat() * 1.2f else 9.8f + rng.nextFloat() * 5.0f
        val rooftopDetail = when (variant) {
            0 -> 1 + rng.nextInt(5) // AC / antenna / water tank / solar / helipad
            1 -> 2                  // Twin beacon antennas
            2 -> 0                  // Spire mast built into type 2
            3 -> 4                  // Solar panels
            4 -> 5                  // Helipad
            5 -> 7                  // Satellite dish
            6 -> 8                  // Exhaust stacks
            7 -> 6                  // Giant rooftop billboard
            else -> 2               // Radio mast
        }

        prop.side = side
        prop.z = z
        prop.width = width
        prop.height = height
        prop.depth = depth
        prop.x = side * (innerEdge + width * 0.5f)
        prop.yBase = -4.2f
        prop.variant = variant
        prop.shadeBias = rng.nextFloat()
        prop.colorIndex = colorIndex
        prop.windowCols = (width / 1.85f).toInt().coerceIn(2, 5)
        prop.windowRows = (height / 2.2f).toInt().coerceIn(3, 8)
        prop.windowSeed = rng.nextInt(1000)
        prop.rooftopDetail = rooftopDetail
        prop.roofSlope = when (variant) {
            2 -> 3.8f + rng.nextFloat() * 2.2f
            3 -> 1.8f + rng.nextFloat() * 1.8f
            else -> 0f
        }
        prop.hitCooldown = 0f

        // Assign 7 Wonders / Historical Monuments periodically, or Space structures in DEEP SPACE
        val counter = if (side < 0) ++landmarkCounterLeft else ++landmarkCounterRight
        val world = levelConfig.world
        prop.landmarkKind = when {
            world == WorldId.SPACE && counter % 2 == 0 -> 11 + rng.nextInt(4) // 11..14: Bio-Dome, Monolith, Ringed Station, Lunar Butte
            world != WorldId.SPACE && counter % 4 == 0 -> pickMonumentForWorld(world)
            else -> 0
        }
        if (prop.landmarkKind in 1..10) {
            // Keep iconic landmarks safely framed off-corridor & generous in height/width
            prop.width = max(prop.width, 7.6f)
            prop.height = max(prop.height, 12.5f)
            prop.x = side * (12.2f + rng.nextFloat() * 3.0f + prop.width * 0.5f)
        }
    }

    private fun pickMonumentForWorld(world: WorldId): Int {
        // 1=Giza Pyramid, 2=Great Wall, 3=Taj Mahal, 4=Colosseum, 5=Petra,
        // 6=Chichen Itza, 7=Machu Picchu, 8=Christ Redeemer, 9=Eiffel Tower, 10=Parthenon
        val pool = when (world) {
            WorldId.DESERT_CANYON -> intArrayOf(1, 5, 4, 6, 10)
            WorldId.NEON_CITY -> intArrayOf(9, 4, 3, 8, 2)
            WorldId.SNOWY_MOUNTAINS -> intArrayOf(7, 2, 3, 9, 10)
            WorldId.ROADWAYS -> intArrayOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10)
            WorldId.SPACE -> intArrayOf(11, 12, 13, 14)
        }
        return pool[rng.nextInt(pool.size)]
    }

    private fun seedInitialCritters() {
        for (i in critterPool.indices) {
            val c = critterPool[i]
            val z = 12f + (i.toFloat() / critterPool.size) * (PROP_FAR_SPAWN_Z - 14f)
            configureCritter(c, z, i)
        }
    }

    private fun configureCritter(c: WorldCritter, z: Float, slotIndex: Int) {
        val world = levelConfig.world
        val side = if (slotIndex % 2 == 0) -1 else 1
        val kind = when (world) {
            WorldId.DESERT_CANYON -> when (slotIndex % 5) {
                0 -> CritterKind.CAMEL
                1 -> CritterKind.BIRD
                2 -> CritterKind.PERSON
                3 -> CritterKind.CAMEL
                else -> CritterKind.BIRD
            }
            WorldId.NEON_CITY -> when (slotIndex % 4) {
                0 -> CritterKind.CAR
                1 -> CritterKind.PERSON
                2 -> CritterKind.LAMP
                else -> CritterKind.CAR
            }
            WorldId.SNOWY_MOUNTAINS -> when (slotIndex % 7) {
                0 -> CritterKind.PENGUIN
                1 -> CritterKind.POLAR_BEAR
                2 -> CritterKind.SEAL
                3 -> CritterKind.GLACIER
                4 -> CritterKind.GRIZZLY_BEAR
                5 -> CritterKind.PENGUIN
                else -> CritterKind.GLACIER
            }
            WorldId.ROADWAYS -> when (slotIndex % 7) {
                0 -> CritterKind.CAR
                1 -> CritterKind.BUS
                2 -> CritterKind.TRUCK
                3 -> CritterKind.TREE
                4 -> CritterKind.LAMP
                5 -> CritterKind.PERSON
                else -> CritterKind.CAR
            }
            WorldId.SPACE -> when (slotIndex % 6) {
                0 -> CritterKind.CRATER
                1 -> CritterKind.UFO
                2 -> CritterKind.ALIEN
                3 -> CritterKind.PLANET
                4 -> CritterKind.ASTEROID
                else -> CritterKind.CRATER
            }
        }
        c.active = true
        c.kind = kind
        c.side = side
        c.z = z
        c.phase = rng.nextFloat() * 6.283f
        c.colorIndex = rng.nextInt(6)
        c.speedZ = when (kind) {
            CritterKind.CAR, CritterKind.BUS, CritterKind.TRUCK -> if (side > 0) -18f else 22f
            CritterKind.UFO -> -6f + rng.nextFloat() * 12f
            CritterKind.BIRD -> -5f
            else -> 0f
        }
        c.driftX = when (kind) {
            CritterKind.BIRD, CritterKind.UFO, CritterKind.SKIER -> side * (0.4f + rng.nextFloat() * 0.8f)
            CritterKind.CAMEL, CritterKind.DEER, CritterKind.PENGUIN, CritterKind.POLAR_BEAR, CritterKind.GRIZZLY_BEAR -> side * 0.2f
            else -> 0f
        }
        when (kind) {
            CritterKind.CAR, CritterKind.BUS, CritterKind.TRUCK -> {
                val laneX = if (side < 0) -7.4f else 7.4f
                c.x = if (world == WorldId.ROADWAYS) laneX + (rng.nextFloat() - 0.5f) * 2.2f else side * 8.6f
                c.y = -4.05f
                c.scale = if (kind == CritterKind.CAR) 1.05f else 1.25f
            }
            CritterKind.TREE -> {
                c.x = side * (11.6f + rng.nextFloat() * 4.5f)
                c.y = -4.2f
                c.scale = 1.25f + rng.nextFloat() * 0.65f
            }
            CritterKind.LAMP -> {
                c.x = side * 10.6f
                c.y = -4.2f
                c.scale = 1.15f
            }
            CritterKind.CRATER -> {
                c.x = (rng.nextFloat() - 0.5f) * 24f
                c.y = -4.18f
                c.scale = 0.85f + rng.nextFloat() * 1.15f
            }
            CritterKind.PLANET -> {
                c.x = side * (18f + rng.nextFloat() * 18f)
                c.y = 8f + rng.nextFloat() * 11f
                c.scale = 1.4f + rng.nextFloat() * 1.6f
            }
            CritterKind.ASTEROID -> {
                c.x = side * (12f + rng.nextFloat() * 10f)
                c.y = 2.5f + rng.nextFloat() * 7.5f
                c.scale = 0.85f + rng.nextFloat() * 0.9f
            }
            CritterKind.UFO -> {
                c.x = side * (8.5f + rng.nextFloat() * 8.5f)
                c.y = 3.2f + rng.nextFloat() * 4.8f
                c.scale = 1.1f + rng.nextFloat() * 0.45f
            }
            CritterKind.BIRD -> {
                c.x = side * (4f + rng.nextFloat() * 12f)
                c.y = 4.5f + rng.nextFloat() * 5.0f
                c.scale = 0.85f + rng.nextFloat() * 0.4f
            }
            CritterKind.GLACIER -> {
                c.x = side * (12.8f + rng.nextFloat() * 8.2f)
                c.y = -4.2f
                c.scale = 1.05f + rng.nextFloat() * 0.65f
            }
            CritterKind.SEAL -> {
                c.x = side * (8.4f + rng.nextFloat() * 4.0f)
                c.y = -4.2f
                c.scale = 1.0f + rng.nextFloat() * 0.3f
            }
            CritterKind.POLAR_BEAR, CritterKind.GRIZZLY_BEAR -> {
                c.x = side * (9.0f + rng.nextFloat() * 4.5f)
                c.y = -4.2f
                c.scale = 1.05f + rng.nextFloat() * 0.32f
            }
            CritterKind.ALIEN -> {
                c.x = side * (8.8f + rng.nextFloat() * 4.2f)
                c.y = -4.2f
                c.scale = 1.1f + rng.nextFloat() * 0.35f
            }
            else -> {
                c.x = side * (8.6f + rng.nextFloat() * 4.4f)
                c.y = -4.2f
                c.scale = 0.95f + rng.nextFloat() * 0.35f
            }
        }
    }

    private fun updateCritters(dt: Float, currentSpeed: Float) {
        for (i in critterPool.indices) {
            val c = critterPool[i]
            if (!c.active) continue
            c.z -= (currentSpeed + c.speedZ) * dt
            if (c.kind == CritterKind.BIRD || c.kind == CritterKind.UFO) {
                c.x += sin(elapsedSeconds * 0.9f + c.phase) * c.driftX * dt * 2.2f
            } else if (c.driftX != 0f) {
                c.x += sin(elapsedSeconds * 0.5f + c.phase) * c.driftX * dt
            }
            if (c.z < 1.2f || c.z > PROP_FAR_SPAWN_Z + 18f) {
                configureCritter(c, PROP_FAR_SPAWN_Z - rng.nextFloat() * 10f, i)
            }
        }
    }

    private fun updateCanyonProps(dt: Float, currentSpeed: Float) {
        var maxZLeft = PROP_FAR_SPAWN_Z
        var maxZRight = PROP_FAR_SPAWN_Z
        for (i in 0 until canyonProps.size) {
            val prop = canyonProps[i]
            prop.z -= currentSpeed * dt
            if (prop.hitCooldown > 0f) prop.hitCooldown = max(0f, prop.hitCooldown - dt)
            val farEdge = prop.z + prop.depth
            if (prop.side < 0 && farEdge > maxZLeft) maxZLeft = farEdge
            if (prop.side > 0 && farEdge > maxZRight) maxZRight = farEdge
        }

        // Check exact 3D collision against visible building bounds + recycle passed props in-place
        for (i in 0 until canyonProps.size) {
            val prop = canyonProps[i]
            checkBuildingCollision(prop)
            if (prop.z + prop.depth < 1.0f) {
                val gap = MIN_PROP_GAP + rng.nextFloat() * (MAX_PROP_GAP - MIN_PROP_GAP)
                val spawnZ = if (prop.side < 0) {
                    val target = max(PROP_FAR_SPAWN_Z, maxZLeft + gap)
                    configureBuilding(prop, -1, target)
                    maxZLeft = target + prop.depth
                    target
                } else {
                    val target = max(PROP_FAR_SPAWN_Z, maxZRight + gap)
                    configureBuilding(prop, 1, target)
                    maxZRight = target + prop.depth
                    target
                }
                prop.z = spawnZ
            }
        }
    }

    private fun checkBuildingCollision(prop: CanyonProp) {
        if (prop.hitCooldown > 0f || phase != GamePhase.PLAYING) return
        val zFront = prop.z
        val zBack = prop.z + prop.depth
        if (player.droneZ + DRONE_HIT_HALF_Z < zFront || player.droneZ - DRONE_HIT_HALF_Z > zBack) return

        val halfW = prop.width * 0.5f
        val innerX = prop.x - prop.side * halfW
        val outerX = prop.x + prop.side * halfW
        var minX = min(innerX, outerX)
        var maxX = max(innerX, outerX)
        val topY = prop.yBase + prop.height + if (prop.variant == 3) prop.roofSlope * 0.5f else 0f

        // Account for stepped setback (variant 1) when drone flies higher than lower tier
        if (prop.variant == 1 && player.droneY > prop.yBase + prop.height * 0.58f) {
            val step = prop.width * 0.19f
            minX += step
            maxX -= step
        }
        // Account for cantilever overhang (variant 8) when drone is beside the overhanging upper deck
        if (prop.variant == 8 && player.droneY > prop.yBase + prop.height * 0.68f) {
            val overhang = prop.width * 0.16f
            if (prop.side > 0) minX -= overhang else maxX += overhang
        }

        if (player.droneY - DRONE_HIT_HALF_Y <= topY &&
            player.droneY + DRONE_HIT_HALF_Y >= prop.yBase &&
            player.droneX + DRONE_HIT_HALF_X >= minX &&
            player.droneX - DRONE_HIT_HALF_X <= maxX
        ) {
            prop.hitCooldown = 0.65f
            // Gently deflect the drone back out toward the flight corridor
            val bounceDir = -prop.side.toFloat()
            player.droneVx = bounceDir * 6.5f
            player.droneX += bounceDir * 0.9f
            spawnHitSparks(player.droneX, player.droneY, player.droneZ, 12)
            applyPlayerDamage(18, sourceX = prop.x)
        }
    }

    private fun allocProjectile(): Projectile {
        for (attempt in 0 until projectilePool.size) {
            val idx = (projectileCursor + attempt) % projectilePool.size
            val c = projectilePool[idx]
            if (!c.active) { projectileCursor = (idx + 1) % projectilePool.size; c.active = true; return c }
        }
        val fb = projectilePool[projectileCursor]
        projectileCursor = (projectileCursor + 1) % projectilePool.size; fb.active = true; return fb
    }

    private fun allocParticle(): Particle {
        for (attempt in 0 until particlePool.size) {
            val idx = (particleCursor + attempt) % particlePool.size
            val c = particlePool[idx]
            if (!c.active) { particleCursor = (idx + 1) % particlePool.size; c.active = true; return c }
        }
        val fb = particlePool[particleCursor]
        particleCursor = (particleCursor + 1) % particlePool.size; fb.active = true; return fb
    }

    private fun allocPopup(): ScorePopup {
        for (attempt in 0 until popupPool.size) {
            val idx = (popupCursor + attempt) % popupPool.size
            val c = popupPool[idx]
            if (!c.active) { popupCursor = (idx + 1) % popupPool.size; c.active = true; return c }
        }
        val fb = popupPool[popupCursor]
        popupCursor = (popupCursor + 1) % popupPool.size; fb.active = true; return fb
    }

    private fun allocFlyingCoin(): FlyingCoin {
        for (attempt in 0 until flyingCoinPool.size) {
            val idx = (flyingCoinCursor + attempt) % flyingCoinPool.size
            val c = flyingCoinPool[idx]
            if (!c.active) { flyingCoinCursor = (idx + 1) % flyingCoinPool.size; c.active = true; return c }
        }
        val fb = flyingCoinPool[flyingCoinCursor]
        flyingCoinCursor = (flyingCoinCursor + 1) % flyingCoinPool.size; fb.active = true; return fb
    }

    private fun allocPowerUp(): PowerUpItem {
        for (attempt in 0 until powerUpPool.size) {
            val idx = (powerUpCursor + attempt) % powerUpPool.size
            val c = powerUpPool[idx]
            if (!c.active) { powerUpCursor = (idx + 1) % powerUpPool.size; c.active = true; return c }
        }
        val fb = powerUpPool[powerUpCursor]
        powerUpCursor = (powerUpCursor + 1) % powerUpPool.size; fb.active = true; return fb
    }

    fun applyBossRushCarryover(carryHp: Int, carryScore: Int, carryCoins: Int, carryXp: Int, carryCrits: Int) {
        player.hp = carryHp.coerceIn(1, player.maxHp)
        score = carryScore
        coinsEarnedRun = carryCoins
        xpEarnedRun = carryXp
        critHitsRun = carryCrits
    }

    companion object {
        const val MAX_PROJECTILES = 120
        const val MAX_PARTICLES = 260
        const val MAX_POPUPS = 16
        const val MAX_FLYING_COINS = 28
        const val MAX_TRAIL_SAMPLES = 22
        const val MAX_CRITTERS = 28
        const val MAX_POWER_UPS = 8
        const val MAX_CHECKPOINTS = 16
        const val AIM_CONVERGE_Z = 28f
        const val PROPS_PER_SIDE = 22
        const val PROP_FAR_SPAWN_Z = 156f
        const val BUILDING_TYPE_COUNT = 9
        const val BUILDING_COLOR_COUNT = 8
        const val MIN_PROP_GAP = 4.8f
        const val MAX_PROP_GAP = 10.2f
        const val DRONE_HIT_HALF_X = 0.65f
        const val DRONE_HIT_HALF_Y = 0.38f
        const val DRONE_HIT_HALF_Z = 0.55f
        const val MAX_COMBO_MULTIPLIER = 5
        const val COMBO_WINDOW_SECONDS = 4.0f
        const val ROLL_DURATION = 0.44f
        const val ROLL_COOLDOWN = 2.6f
        const val ROLL_IFRAMES = 0.52f
        const val ACE_HP_MULTIPLIER = 1.45f
        const val ACE_FIRE_CADENCE_SCALE = 0.82f
        const val ACE_SHOT_SPEED_MULTIPLIER = 1.25f
        private const val MAX_DT = 0.05f
        private const val LOCK_ASSIST_RADIUS = 0.085f
        private const val PLAYER_FIRE_INTERVAL = 0.135f

        fun evaluateStars(hp: Int, maxHp: Int, score: Int, targetScore: Int): StarGoalResult {
            val aboveHalf = hp > maxHp / 2
            val reachedTarget = score >= targetScore
            var stars = 1
            if (aboveHalf) stars++
            if (reachedTarget) stars++
            return StarGoalResult(completed = true, aboveHalfHealth = aboveHalf, reachedTargetScore = reachedTarget, starsEarned = stars)
        }
    }
}
