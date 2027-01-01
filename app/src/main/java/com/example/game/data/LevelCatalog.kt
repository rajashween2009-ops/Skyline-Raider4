package com.example.game.data

import com.example.game.assets.WorldId
import java.util.Calendar
import kotlin.random.Random

/**
 * Single editable data definition for all 30 levels across 3 worlds + Daily Challenge.
 */
data class LevelConfig(
    val number: Int,
    val world: WorldId,
    val worldLevelNumber: Int,
    val title: String,
    val tag: String,
    val durationSeconds: Float,
    val targetScore: Int,
    val forwardSpeed: Float,
    val maxSimultaneousEnemies: Int,
    val spawnIntervalSeconds: Float,
    val enemyFireCooldownScale: Float,
    val enableMovingObstacles: Boolean = false,
    val obstacleIntervalSeconds: Float = 5.5f,
    val enableTurrets: Boolean = false,
    val enableInterceptors: Boolean = false,
    val isBreather: Boolean = false,
    val hasMiniBoss: Boolean = false,
    val bossHp: Int = 0,
    val bossName: String = "",
    val isDailyChallenge: Boolean = false,
    val isEndless: Boolean = false,
    val isBossRush: Boolean = false,
    val bossRushStage: Int = 0,
    val isAceMode: Boolean = false,
    val isTutorial: Boolean = false,
    val isFreeFlight: Boolean = false,
    val isTimeTrial: Boolean = false,
    val isObstacleCourse: Boolean = false,
    val checkpointCount: Int = 0,
)

object LevelCatalog {

    private fun buildWorldLevels(
        world: WorldId,
        titles: List<String>,
        bossName: String,
        baseSpeed: Float,
        baseTargetScore: Int,
        baseFireScale: Float,
        baseBossHp: Int,
    ): List<LevelConfig> {
        val start = world.firstLevel
        return (1..10).map { wl ->
            val globalNum = start + wl - 1
            val isBreather = wl == 5
            val isBoss = wl == 10
            val enableObstacles = wl >= 3
            val enableTurrets = wl >= 6
            val enableInterceptors = wl >= 8
            val tag = when {
                isBoss -> "BOSS"
                isBreather -> "BREATHER"
                wl == 3 && world == WorldId.DESERT_CANYON -> "OBSTACLES"
                wl == 6 && world == WorldId.DESERT_CANYON -> "TURRETS"
                wl == 8 && world == WorldId.DESERT_CANYON -> "INTERCEPT"
                wl == 3 && world == WorldId.NEON_CITY -> "GATES"
                wl == 3 && world == WorldId.SNOWY_MOUNTAINS -> "GLACIERS"
                wl == 3 && world == WorldId.ROADWAYS -> "TRAFFIC"
                wl == 3 && world == WorldId.SPACE -> "ASTEROIDS"
                wl >= 8 -> "ASSAULT"
                wl >= 6 -> "TURRETS"
                wl >= 3 -> "HAZARDS"
                wl == 2 -> "PATTERNS"
                else -> "SCOUTS"
            }
            val duration = when {
                isBreather -> 60f
                isBoss -> 105f
                else -> (60f + (wl - 1) * 4.5f).coerceAtMost(100f)
            }
            val targetScore = when {
                isBreather -> (baseTargetScore * 1.15f).toInt()
                isBoss -> (baseTargetScore * 3.8f).toInt()
                else -> (baseTargetScore + (wl - 1) * (baseTargetScore * 0.30f)).toInt()
            }
            val maxEnemies = when {
                isBreather -> 3
                isBoss -> 5
                else -> (3 + ((wl + 1) / 2)).coerceAtMost(7)
            }
            LevelConfig(
                number = globalNum,
                world = world,
                worldLevelNumber = wl,
                title = titles[wl - 1],
                tag = tag,
                durationSeconds = duration,
                targetScore = targetScore,
                forwardSpeed = baseSpeed + wl * 1.4f,
                maxSimultaneousEnemies = maxEnemies,
                spawnIntervalSeconds = (if (isBreather) 2.8f else 2.85f - wl * 0.13f).coerceAtLeast(1.55f),
                enemyFireCooldownScale = (if (isBreather) baseFireScale * 1.18f else baseFireScale - wl * 0.035f).coerceAtLeast(0.48f),
                enableMovingObstacles = enableObstacles,
                obstacleIntervalSeconds = (if (isBreather) 6.0f else 5.0f - wl * 0.18f).coerceAtLeast(2.9f),
                enableTurrets = enableTurrets,
                enableInterceptors = enableInterceptors,
                isBreather = isBreather,
                hasMiniBoss = isBoss,
                bossHp = if (isBoss) baseBossHp else 0,
                bossName = if (isBoss) bossName else "",
            )
        }
    }

    val DESERT_LEVELS: List<LevelConfig> = buildWorldLevels(
        world = WorldId.DESERT_CANYON,
        titles = listOf(
            "Redrock Entry", "Heatwave Run", "Shifting Gates", "Dust Corridor", "Sunset Drift",
            "Turret Ridge", "Crossfire Gorge", "Razor Wind", "Scorched Spire", "Canyon Sovereign",
        ),
        bossName = "REDLINE DREADNOUGHT",
        baseSpeed = 38f,
        baseTargetScore = 1700,
        baseFireScale = 0.96f,
        baseBossHp = 1050,
    )

    val NEON_LEVELS: List<LevelConfig> = buildWorldLevels(
        world = WorldId.NEON_CITY,
        titles = listOf(
            "Skyline Gate", "Pulse Avenue", "Holo Barriers", "Laser District", "Midnight Glide",
            "Tower Defense", "Chrome Overpass", "Grid Runners", "Signal Storm", "Neon Citadel",
        ),
        bossName = "CYBER AEGIS",
        baseSpeed = 43f,
        baseTargetScore = 2700,
        baseFireScale = 0.80f,
        baseBossHp = 1550,
    )

    val SNOWY_LEVELS: List<LevelConfig> = buildWorldLevels(
        world = WorldId.SNOWY_MOUNTAINS,
        titles = listOf(
            "Frost Pass", "Whiteout Run", "Ice Slabs", "Glacier Rift", "Aurora Drift",
            "Alpine Sentry", "Crystal Basin", "Blizzard Wing", "Summit Fury", "Frozen Crown",
        ),
        bossName = "GLACIER TITAN",
        baseSpeed = 47f,
        baseTargetScore = 3800,
        baseFireScale = 0.68f,
        baseBossHp = 2200,
    )

    val ROADWAYS_LEVELS: List<LevelConfig> = buildWorldLevels(
        world = WorldId.ROADWAYS,
        titles = listOf(
            "Coastal Highway", "Overpass Dash", "Expressway Run", "Bridge Crossing", "Sunset Cruise",
            "Tollbooth Siege", "Metro Interchange", "Skyway Sprint", "Grand Tour", "Highway Colossus",
        ),
        bossName = "HIGHWAY COLOSSUS",
        baseSpeed = 50f,
        baseTargetScore = 4800,
        baseFireScale = 0.62f,
        baseBossHp = 2600,
    )

    val SPACE_LEVELS: List<LevelConfig> = buildWorldLevels(
        world = WorldId.SPACE,
        titles = listOf(
            "Lunar Approach", "Crater Rim", "Asteroid Belt", "Ringed Horizon", "Starlight Drift",
            "Saucer Squadron", "Alien Outpost", "Nebula Breach", "Deep Orbit", "Orbital Overlord",
        ),
        bossName = "ORBITAL OVERLORD",
        baseSpeed = 54f,
        baseTargetScore = 6000,
        baseFireScale = 0.56f,
        baseBossHp = 3100,
    )

    val ALL_LEVELS: List<LevelConfig> = DESERT_LEVELS + NEON_LEVELS + SNOWY_LEVELS + ROADWAYS_LEVELS + SPACE_LEVELS
    val TOTAL_LEVELS: Int = ALL_LEVELS.size

    fun levelsForWorld(world: WorldId): List<LevelConfig> = when (world) {
        WorldId.DESERT_CANYON -> DESERT_LEVELS
        WorldId.NEON_CITY -> NEON_LEVELS
        WorldId.SNOWY_MOUNTAINS -> SNOWY_LEVELS
        WorldId.ROADWAYS -> ROADWAYS_LEVELS
        WorldId.SPACE -> SPACE_LEVELS
    }

    fun getLevel(number: Int): LevelConfig {
        return ALL_LEVELS.firstOrNull { it.number == number } ?: ALL_LEVELS.first()
    }

    fun todayDateKey(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.YEAR) * 10000 + (cal.get(Calendar.MONTH) + 1) * 100 + cal.get(Calendar.DAY_OF_MONTH)
    }

    /**
     * Deterministic offline Daily Challenge generated solely from YYYYMMDD date key.
     * Same level, world, enemy mix, and target score all day long.
     */
    fun buildDailyChallenge(dateKey: Int = todayDateKey()): LevelConfig {
        val rng = Random(dateKey.toLong() * 31L + 9973L)
        val worlds = WorldId.entries
        val world = worlds[rng.nextInt(worlds.size)]
        val duration = 70f + rng.nextInt(4) * 10f
        val speed = when (world) {
            WorldId.DESERT_CANYON -> 45f
            WorldId.NEON_CITY -> 49f
            WorldId.SNOWY_MOUNTAINS -> 52f
            WorldId.ROADWAYS -> 54f
            WorldId.SPACE -> 58f
        }
        val names = listOf("Vanguard Run", "Blitz Corridor", "Iron Gauntlet", "Apex Trial")
        val title = names[rng.nextInt(names.size)]
        return LevelConfig(
            number = 900,
            world = world,
            worldLevelNumber = 0,
            title = "Daily: $title",
            tag = "DAILY",
            durationSeconds = duration,
            targetScore = 4400 + rng.nextInt(5) * 450,
            forwardSpeed = speed,
            maxSimultaneousEnemies = 6,
            spawnIntervalSeconds = 1.95f,
            enemyFireCooldownScale = 0.72f,
            enableMovingObstacles = true,
            obstacleIntervalSeconds = 4.0f,
            enableTurrets = true,
            enableInterceptors = true,
            isDailyChallenge = true,
        )
    }

    fun buildEndlessLevel(world: WorldId): LevelConfig {
        val baseSpeed = when (world) {
            WorldId.DESERT_CANYON -> 41f
            WorldId.NEON_CITY -> 46f
            WorldId.SNOWY_MOUNTAINS -> 49f
            WorldId.ROADWAYS -> 52f
            WorldId.SPACE -> 56f
        }
        val bossName = when (world) {
            WorldId.DESERT_CANYON -> "REDLINE DREADNOUGHT"
            WorldId.NEON_CITY -> "CYBER AEGIS"
            WorldId.SNOWY_MOUNTAINS -> "GLACIER TITAN"
            WorldId.ROADWAYS -> "HIGHWAY COLOSSUS"
            WorldId.SPACE -> "ORBITAL OVERLORD"
        }
        return LevelConfig(
            number = 950 + world.index,
            world = world,
            worldLevelNumber = 0,
            title = "Endless: ${world.shortName}",
            tag = "ENDLESS",
            durationSeconds = 9999f,
            targetScore = 5000,
            forwardSpeed = baseSpeed,
            maxSimultaneousEnemies = 6,
            spawnIntervalSeconds = 2.0f,
            enemyFireCooldownScale = 0.78f,
            enableMovingObstacles = true,
            obstacleIntervalSeconds = 4.4f,
            enableTurrets = true,
            enableInterceptors = true,
            hasMiniBoss = false,
            bossHp = 1100 + world.index * 320,
            bossName = bossName,
            isEndless = true,
        )
    }

    /**
     * Five-boss Boss Rush gauntlet stepping sequentially through all 5 worlds (1..5).
     */
    fun buildBossRushLevel(stage: Int, aceMode: Boolean = false): LevelConfig {
        val clamped = stage.coerceIn(1, WorldId.entries.size)
        val world = WorldId.entries[clamped - 1]
        val bossName = when (world) {
            WorldId.DESERT_CANYON -> "REDLINE DREADNOUGHT"
            WorldId.NEON_CITY -> "CYBER AEGIS"
            WorldId.SNOWY_MOUNTAINS -> "GLACIER TITAN"
            WorldId.ROADWAYS -> "HIGHWAY COLOSSUS"
            WorldId.SPACE -> "ORBITAL OVERLORD"
        }
        val baseBossHp = when (world) {
            WorldId.DESERT_CANYON -> 950
            WorldId.NEON_CITY -> 1300
            WorldId.SNOWY_MOUNTAINS -> 1650
            WorldId.ROADWAYS -> 2000
            WorldId.SPACE -> 2400
        }
        return LevelConfig(
            number = 980 + clamped,
            world = world,
            worldLevelNumber = clamped,
            title = "Boss Rush $clamped/5",
            tag = "RUSH $clamped/5",
            durationSeconds = 999f,
            targetScore = 2500 * clamped,
            forwardSpeed = 42f + clamped * 3.5f,
            maxSimultaneousEnemies = 3,
            spawnIntervalSeconds = 4.5f,
            enemyFireCooldownScale = (0.85f - clamped * 0.05f).coerceAtLeast(0.58f),
            enableMovingObstacles = clamped >= 2,
            obstacleIntervalSeconds = 5.4f,
            enableTurrets = false,
            enableInterceptors = clamped >= 3,
            hasMiniBoss = true,
            bossHp = baseBossHp,
            bossName = bossName,
            isBossRush = true,
            bossRushStage = clamped,
            isAceMode = aceMode,
        )
    }

    fun buildFreeFlightLevel(world: WorldId): LevelConfig = LevelConfig(
        number = 960 + world.index,
        world = world,
        worldLevelNumber = 0,
        title = "Free Flight: ${world.shortName}",
        tag = "FREE FLIGHT",
        durationSeconds = 99999f,
        targetScore = 0,
        forwardSpeed = 36f,
        maxSimultaneousEnemies = 0,
        spawnIntervalSeconds = 9999f,
        enemyFireCooldownScale = 999f,
        enableMovingObstacles = false,
        isFreeFlight = true,
    )

    fun buildTimeTrialLevel(world: WorldId): LevelConfig = LevelConfig(
        number = 970 + world.index,
        world = world,
        worldLevelNumber = 0,
        title = "Time Trial: ${world.shortName}",
        tag = "TIME TRIAL",
        durationSeconds = 95f,
        targetScore = 1800,
        forwardSpeed = 48f + world.index * 3f,
        maxSimultaneousEnemies = 0,
        spawnIntervalSeconds = 9999f,
        enemyFireCooldownScale = 999f,
        enableMovingObstacles = true,
        obstacleIntervalSeconds = 4.6f,
        isTimeTrial = true,
        checkpointCount = 12,
    )

    fun buildObstacleCourseLevel(world: WorldId): LevelConfig = LevelConfig(
        number = 990 + world.index,
        world = world,
        worldLevelNumber = 0,
        title = "Gauntlet: ${world.shortName}",
        tag = "OBSTACLES",
        durationSeconds = 90f,
        targetScore = 2200,
        forwardSpeed = 46f + world.index * 2.5f,
        maxSimultaneousEnemies = 2,
        spawnIntervalSeconds = 4.2f,
        enemyFireCooldownScale = 1.05f,
        enableMovingObstacles = true,
        obstacleIntervalSeconds = 2.6f,
        isObstacleCourse = true,
        checkpointCount = 10,
    )

    fun buildTutorialLevel(): LevelConfig = LevelConfig(
        number = 0,
        world = WorldId.DESERT_CANYON,
        worldLevelNumber = 0,
        title = "Flight Training",
        tag = "TUTORIAL",
        durationSeconds = 999f,
        targetScore = 300,
        forwardSpeed = 34f,
        maxSimultaneousEnemies = 1,
        spawnIntervalSeconds = 999f,
        enemyFireCooldownScale = 99f,
        isTutorial = true,
    )
}
