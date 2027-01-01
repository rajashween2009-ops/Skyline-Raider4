package com.example.game.model

import com.example.game.assets.WorldId

enum class GamePhase {
    PLAYING,
    VICTORY,
    GAME_OVER,
}

enum class CameraMode(val label: String) {
    CHASE("CHASE"),
    FPV("FPV"),
}

enum class ControlMode(val label: String) {
    JOYSTICK("JOYSTICK"),
    DRAG("TOUCH DRAG"),
    TILT("TILT"),
}

enum class GraphicsQuality(val label: String, val drawDistance: Float, val propLimit: Int, val particleScale: Float) {
    LOW("LOW", 95f, 22, 0.55f),
    MEDIUM("MEDIUM", 125f, 32, 0.85f),
    HIGH("HIGH", 155f, 44, 1.0f),
}

/**
 * Pooled 3D holographic ring gate for Time Trial / Checkpoint Challenge / Obstacle Course.
 */
class CheckpointRing {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0.8f
    var z: Float = 0f
    var radius: Float = 3.2f
    var index: Int = 0
    var passed: Boolean = false
    var pulsePhase: Float = 0f
}

enum class TutorialStep {
    NONE,
    STEER,
    SHOOT,
    BOOST,
    COMPLETE,
}

enum class AudioCue {
    LASER,
    ENEMY_HIT,
    ENEMY_EXPLODE,
    ENEMY_CHARGE,
    PLAYER_HIT,
    BOOST,
    LEVEL_CLEAR,
    POWER_UP,
    EMP_PULSE,
    BARREL_ROLL,
    BOSS_WARNING,
    CRIT_HIT,
}

enum class HapticCue {
    LIGHT,
    EXPLOSION,
    HEAVY_HIT,
    BOOST,
}

enum class ParticleKind {
    SPARK,
    DEBRIS,
    SMOKE,
    SHOCKWAVE,
    MUZZLE,
    DUST,
}

enum class EnemyKind {
    SCOUT,
    TURRET,
    INTERCEPTOR,
    MINI_BOSS,
}

enum class MovePattern {
    WEAVE,
    SWOOP,
    FLANK,
    CIRCLE,
    OVERTAKE,
    ANCHORED,
    BOSS_SWEEP,
}

enum class EnemyFlightState {
    APPROACHING,
    OVERTAKING,
    ENGAGING,
    CIRCLING,
    RETREATING,
}

/**
 * Sampled world-space position of the player drone for smooth continuous thruster ribbons.
 */
class DroneTrailSample {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 8.4f
    var bankRad: Float = 0f
    var boostBlend: Float = 0f
    var age: Float = 0f
}

data class PlayerState(
    var aimX: Float = 0f,
    var aimY: Float = 0f,
    var targetAimX: Float = 0f,
    var targetAimY: Float = 0f,
    var aimVx: Float = 0f,
    // Third-person player drone world coordinates & momentum physics
    var droneX: Float = 0f,
    var droneY: Float = DRONE_BASE_Y,
    var droneZ: Float = DRONE_BASE_Z,
    var droneVx: Float = 0f,
    var droneVy: Float = 0f,
    var droneBankRad: Float = 0f,
    var dronePitchRad: Float = 0f,
    var hoverBobPhase: Float = 0f,
    // Delayed chase camera position (behind at z=0 and slightly above droneY)
    var camX: Float = 0f,
    var camY: Float = DRONE_BASE_Y + CHASE_CAM_HEIGHT_OFFSET,
    var bankAngleRad: Float = 0f,
    var hp: Int = MAX_HP_DEFAULT,
    var maxHp: Int = MAX_HP_DEFAULT,
    var damageFlash: Float = 0f,
    var damageGraceTimer: Float = 0f,
    var fireCooldown: Float = 0f,
    var muzzleFlashLeft: Float = 0f,
    var muzzleFlashRight: Float = 0f,
    var alternateGun: Boolean = false,
    var lockedEnemyId: Int? = null,
    var lockPulse: Float = 0f,
    var boostActiveTimer: Float = 0f,
    var boostCooldownTimer: Float = 0f,
    var boostBlend: Float = 0f,
    var boostDuration: Float = 2.4f,
    var boostCooldownMax: Float = 6.0f,
    var boltDamage: Int = 12,
    // Mid-flight power-ups, chargeable EMP special & directional damage arrow
    var shieldTimer: Float = 0f,
    var rapidFireTimer: Float = 0f,
    var coinMagnetTimer: Float = 0f,
    var specialCharge: Float = 0f,
    var empWaveTimer: Float = 0f,
    var lastHitDirX: Float = 0f,
    var hitDirFlash: Float = 0f,
    // Barrel roll dodge + invulnerability window
    var rollTimer: Float = 0f,
    var rollCooldownTimer: Float = 0f,
    var rollDirection: Float = 1f,
    var rollSpinRad: Float = 0f,
    // Advanced quadcopter flight physics & telemetry
    var droneVz: Float = 0f,
    var yawRad: Float = 0f,
    var rotorRpm: Float = 0.92f,
    var throttleInput: Float = 0.5f,
    var altitudeInput: Float = 0f,
    var windX: Float = 0f,
    var windY: Float = 0f,
    var turbulencePhase: Float = 0f,
    var altitudeMeters: Float = 26f,
    var groundSpeedKmh: Float = 128f,
    var isLanded: Boolean = false,
    var landedTimer: Float = 0f,
    var cameraBlendFpv: Float = 0f,
    var liftForce: Float = 9.81f,
    var dragForce: Float = 0f,
    var pitchTorque: Float = 0f,
) {
    val isBoosting: Boolean get() = boostActiveTimer > 0f
    val canBoost: Boolean get() = boostActiveTimer <= 0f && boostCooldownTimer <= 0f
    val canSpecial: Boolean get() = specialCharge >= 1f
    val isRolling: Boolean get() = rollTimer > 0f
    val canRoll: Boolean get() = rollTimer <= 0f && rollCooldownTimer <= 0f

    companion object {
        const val MAX_HP_DEFAULT = 100
        const val AIM_LIMIT_X = 0.56f
        const val AIM_MIN_Y = -0.24f
        const val AIM_MAX_Y = 0.28f
        const val DRONE_BASE_Y = 0.65f
        const val DRONE_BASE_Z = 8.4f
        const val DRONE_BOOST_Z = 11.4f
        const val CHASE_CAM_HEIGHT_OFFSET = 2.45f
        const val DRONE_MAX_X = 9.0f
        const val DRONE_MIN_Y = -2.1f
        const val DRONE_MAX_Y = 3.6f
    }
}

data class EnemyUnit(
    val id: Int,
    val kind: EnemyKind,
    val pattern: MovePattern,
    var x: Float,
    var y: Float,
    var z: Float,
    var anchorX: Float,
    var anchorY: Float,
    var hoverZ: Float,
    var bobPhase: Float,
    var weaveSpeed: Float,
    var weaveAmpX: Float,
    var weaveAmpY: Float,
    var hp: Int,
    val maxHp: Int,
    var hitFlash: Float = 0f,
    var fireCooldown: Float = 1.8f,
    var age: Float = 0f,
    var stayDuration: Float = 10f,
    var isRetreating: Boolean = false,
    var flightState: EnemyFlightState = EnemyFlightState.APPROACHING,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var vz: Float = 0f,
    var bankRad: Float = 0f,
    var retreatDirX: Float = 1f,
    var retreatDirY: Float = 1f,
    var circleRadius: Float = 4.6f,
    var orbitAngle: Float = 0f,
    var radius: Float = 1.55f,
    var telegraphCharge: Float = 0f,
    var chargeSoundPlayed: Boolean = false,
    var baseScore: Int = 150,
    var coinReward: Int = 10,
    var damageOnCrash: Int = 20,
    var bossPhase: Int = 0,
    // Boss weak-spot critical hit node & formation metadata
    var weakSpotPhase: Float = 0f,
    var weakSpotOffsetX: Float = 0f,
    var weakSpotOffsetY: Float = 0f,
    var weakSpotActive: Boolean = false,
)

data class MovingObstacle(
    val id: Int,
    var x: Float,
    var y: Float,
    var z: Float,
    val baseX: Float,
    val baseY: Float,
    val halfWidth: Float,
    val halfHeight: Float,
    val moveAmp: Float,
    val moveSpeed: Float,
    var phase: Float,
    val isVertical: Boolean,
    var hitCooldown: Float = 0f,
    val halfDepth: Float = 1.25f,
)

class Projectile {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 0f
    var prevX: Float = 0f
    var prevY: Float = 0f
    var prevZ: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var fromPlayer: Boolean = true
    var damage: Int = 12
    var isHeavy: Boolean = false
    var life: Float = 0f
    var maxLife: Float = 1f
}

class Particle {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 0f
    var vx: Float = 0f
    var vy: Float = 0f
    var vz: Float = 0f
    var life: Float = 0f
    var maxLife: Float = 1f
    var size: Float = 0.3f
    var kind: ParticleKind = ParticleKind.SPARK
    var warmTint: Float = 0f
    var rotDeg: Float = 0f
    var rotSpeed: Float = 0f
}

class ScorePopup {
    var active: Boolean = false
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 20f
    var vy: Float = 2.4f
    var life: Float = 0f
    var maxLife: Float = 0.9f
    var text: String = ""
    var isComboBoost: Boolean = false
}

/**
 * Pooled cartoon coin that bursts out of defeated enemies and arcs smoothly into the top Coin counter.
 */
class FlyingCoin {
    var active: Boolean = false
    var startX: Float = 0f // Normalized screen fraction [0..1]
    var startY: Float = 0f // Normalized screen fraction [0..1]
    var controlX: Float = 0f
    var controlY: Float = 0f
    var elapsed: Float = 0f
    var duration: Float = 0.65f
    var spinPhase: Float = 0f
}

/**
 * Reusable pooled building / scenery structure drawn with 3D perspective (front, side, roof),
 * fog fade-in, 9 architectural types, windows, rooftop details, and exact collision bounds.
 */
data class CanyonProp(
    var x: Float,
    var yBase: Float,
    var z: Float,
    var width: Float,
    var height: Float,
    var depth: Float,
    var side: Int,
    var variant: Int,       // 0..8 (9 distinct building types)
    var shadeBias: Float,
    var colorIndex: Int = 0,
    var windowCols: Int = 3,
    var windowRows: Int = 5,
    var windowSeed: Int = 0,
    var rooftopDetail: Int = 0, // 0=none, 1=ac_units, 2=antenna, 3=water_tank, 4=solar, 5=helipad, 6=billboard, 7=dish, 8=stacks
    var roofSlope: Float = 0f,  // Extra height or taper for roof geometry
    var hitCooldown: Float = 0f,
    var landmarkKind: Int = 0,  // 0=normal building, 1..10=Wonders & Monuments, 11..14=Space structures
)

enum class CritterKind {
    // Ground people & wildlife
    CAMEL,
    BIRD,
    PERSON,
    PENGUIN,
    POLAR_BEAR,
    GRIZZLY_BEAR,
    SEAL,
    GLACIER,
    SKIER,
    DEER,
    // Roadway life
    CAR,
    BUS,
    TRUCK,
    TREE,
    LAMP,
    // Space phenomena & aliens
    CRATER,
    UFO,
    ALIEN,
    PLANET,
    ASTEROID,
}

/**
 * Pooled animated background subject (animals, people, traffic, trees, UFOs, aliens, craters, planets).
 * Reused in-place with zero allocations per frame.
 */
class WorldCritter {
    var active: Boolean = false
    var kind: CritterKind = CritterKind.PERSON
    var x: Float = 0f
    var y: Float = -4.2f
    var z: Float = 0f
    var speedZ: Float = 0f     // Relative speed along road/ground
    var driftX: Float = 0f     // Gentle lateral sway/walk
    var scale: Float = 1f
    var phase: Float = 0f
    var colorIndex: Int = 0
    var side: Int = 1
}

data class StarGoalResult(
    val completed: Boolean = false,
    val aboveHalfHealth: Boolean = false,
    val reachedTargetScore: Boolean = false,
    val starsEarned: Int = 0,
    val isNewBestScore: Boolean = false,
    val coinsEarnedTotal: Int = 0,
    val dailyBonusCoins: Int = 0,
    val xpEarnedTotal: Int = 0,
    val leveledUp: Boolean = false,
    val newPilotLevel: Int = 0,
    val droppedGearLabel: String = "",
    val droppedGearWasDuplicate: Boolean = false,
    val salvageCoins: Int = 0,
    val rank: com.example.game.data.MissionRank? = null,
    val isAceRun: Boolean = false,
    val critHitsRun: Int = 0,
    val streakDay: Int = 0,
    val streakBonusCoins: Int = 0,
    val bossRushStageReached: Int = 0,
)

enum class PowerUpKind {
    SHIELD,
    RAPID_FIRE,
    COIN_MAGNET,
}

/**
 * Pooled mid-flight collectible ring granting temporary Shield, Rapid Fire, or Coin Magnet.
 */
class PowerUpItem {
    var active: Boolean = false
    var kind: PowerUpKind = PowerUpKind.SHIELD
    var x: Float = 0f
    var y: Float = 0f
    var z: Float = 0f
    var phase: Float = 0f
    var collected: Boolean = false
}

data class HudState(
    val levelNumber: Int = 1,
    val world: WorldId = WorldId.DESERT_CANYON,
    val worldLevelNumber: Int = 1,
    val levelTitle: String = "",
    val phase: GamePhase = GamePhase.PLAYING,
    val isPaused: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val isEndless: Boolean = false,
    val endlessWave: Int = 1,
    val bestEndlessScore: Int = 0,
    val isAceMode: Boolean = false,
    val isBossRush: Boolean = false,
    val bossRushStage: Int = 0,
    val tutorialStep: TutorialStep = TutorialStep.NONE,
    val hp: Int = PlayerState.MAX_HP_DEFAULT,
    val maxHp: Int = PlayerState.MAX_HP_DEFAULT,
    val score: Int = 0,
    val targetScore: Int = 1500,
    val coinsRun: Int = 0,
    val xpRun: Int = 0,
    val destroyedCount: Int = 0,
    val progress: Float = 0f,
    val elapsedSeconds: Int = 0,
    val isLocked: Boolean = false,
    val showHint: Boolean = true,
    val isSfxEnabled: Boolean = true,
    val comboMultiplier: Int = 1,
    val comboTimerFraction: Float = 0f,
    val isBoosting: Boolean = false,
    val boostReadyFraction: Float = 1f,
    val boostCooldownSeconds: Int = 0,
    val isRolling: Boolean = false,
    val rollReadyFraction: Float = 1f,
    val rollCooldownSeconds: Int = 0,
    val specialChargeFraction: Float = 0f,
    val shieldSeconds: Int = 0,
    val rapidFireSeconds: Int = 0,
    val coinMagnetSeconds: Int = 0,
    val hitDirFlash: Float = 0f,
    val hitDirX: Float = 0f,
    val bossName: String = "",
    val bossHpFraction: Float = 0f,
    val hasActiveBoss: Boolean = false,
    val bossIntroTimer: Float = 0f,
    val bossIntroName: String = "",
    val slowMoActive: Boolean = false,
    val critHitsRun: Int = 0,
    val todPhase: Float = 0.25f,
    val cameraMode: CameraMode = CameraMode.CHASE,
    val altitudeMeters: Int = 26,
    val groundSpeedKmh: Int = 128,
    val headingDeg: Int = 0,
    val windSpeedKmh: Int = 8,
    val rotorRpmFraction: Float = 0.92f,
    val isLanded: Boolean = false,
    val isFreeFlight: Boolean = false,
    val isTimeTrial: Boolean = false,
    val isObstacleCourse: Boolean = false,
    val checkpointsHit: Int = 0,
    val checkpointsTotal: Int = 0,
    val starResult: StarGoalResult = StarGoalResult(),
)
