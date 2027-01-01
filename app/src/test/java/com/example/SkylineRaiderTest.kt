package com.example

import com.example.game.assets.DroneSkinCatalog
import com.example.game.assets.WorldId
import com.example.game.data.DroneUpgrades
import com.example.game.data.GameSettings
import com.example.game.data.LevelCatalog
import com.example.game.data.LevelProgressStore
import com.example.game.data.ProgressStorage
import com.example.game.data.UpgradeType
import com.example.game.engine.GameEngine
import com.example.game.model.GamePhase
import com.example.game.model.TutorialStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private class InMemoryProgressStorage : ProgressStorage {
    private val ints = mutableMapOf<String, Int>()
    private val bools = mutableMapOf<String, Boolean>()
    private val floats = mutableMapOf<String, Float>()
    private val strings = mutableMapOf<String, String>()

    override fun getInt(key: String, defaultValue: Int): Int = ints[key] ?: defaultValue
    override fun putInt(key: String, value: Int) { ints[key] = value }
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = bools[key] ?: defaultValue
    override fun putBoolean(key: String, value: Boolean) { bools[key] = value }
    override fun getFloat(key: String, defaultValue: Float): Float = floats[key] ?: defaultValue
    override fun putFloat(key: String, value: Float) { floats[key] = value }
    override fun getString(key: String, defaultValue: String): String = strings[key] ?: defaultValue
    override fun putString(key: String, value: String) { strings[key] = value }
}

class SkylineRaiderTest {

    @Test
    fun `catalog defines 50 levels across 5 worlds with breathers and bosses`() {
        assertEquals(50, LevelCatalog.TOTAL_LEVELS)
        assertEquals(10, LevelCatalog.levelsForWorld(WorldId.DESERT_CANYON).size)
        assertEquals(10, LevelCatalog.levelsForWorld(WorldId.NEON_CITY).size)
        assertEquals(10, LevelCatalog.levelsForWorld(WorldId.SNOWY_MOUNTAINS).size)
        assertEquals(10, LevelCatalog.levelsForWorld(WorldId.ROADWAYS).size)
        assertEquals(10, LevelCatalog.levelsForWorld(WorldId.SPACE).size)

        for (world in WorldId.entries) {
            val levels = LevelCatalog.levelsForWorld(world)
            assertFalse(levels[0].enableMovingObstacles)
            assertTrue(levels[2].enableMovingObstacles)
            assertTrue(levels[4].isBreather)
            assertTrue(levels[5].enableTurrets)
            assertTrue(levels[7].enableInterceptors)
            assertTrue(levels[9].hasMiniBoss)
            assertTrue(levels[9].bossName.isNotBlank())
        }
    }

    @Test
    fun `worlds unlock with stars and level progression saves accurately`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        assertTrue(store.isWorldUnlocked(WorldId.DESERT_CANYON))
        assertFalse(store.isWorldUnlocked(WorldId.NEON_CITY))
        assertFalse(store.isWorldUnlocked(WorldId.SNOWY_MOUNTAINS))
        assertTrue(store.isLevelUnlocked(1))
        assertFalse(store.isLevelUnlocked(2))

        // Earn 12 stars in Desert Canyon -> unlocks Neon City
        for (lvl in 1..4) {
            val reward = store.recordLevelCompletion(lvl, starsEarned = 3, score = 5000)
            assertEquals(3, reward.newlyEarnedStars)
            assertEquals(3 * LevelProgressStore.COINS_PER_NEW_STAR + LevelProgressStore.COMPLETION_BASE_COINS, reward.coinsFromStars)
        }
        assertEquals(12, store.getTotalStars())
        assertTrue(store.isWorldUnlocked(WorldId.NEON_CITY))
        assertTrue(store.isLevelUnlocked(11))
        assertFalse(store.isWorldUnlocked(WorldId.SNOWY_MOUNTAINS))

        // Replaying level 1 with fewer stars does not downgrade stars or double-pay star coins
        val replay = store.recordLevelCompletion(1, starsEarned = 2, score = 100)
        assertEquals(3, store.getBestStars(1))
        assertEquals(5000, store.getBestScore(1))
        assertEquals(0, replay.newlyEarnedStars)
        assertEquals(LevelProgressStore.COMPLETION_BASE_COINS, replay.coinsFromStars)
    }

    @Test
    fun `three star evaluation awards correct stars`() {
        assertEquals(1, GameEngine.evaluateStars(hp = 40, maxHp = 100, score = 100, targetScore = 2000).starsEarned)
        assertEquals(2, GameEngine.evaluateStars(hp = 70, maxHp = 100, score = 100, targetScore = 2000).starsEarned)
        assertEquals(2, GameEngine.evaluateStars(hp = 40, maxHp = 100, score = 2500, targetScore = 2000).starsEarned)
        assertEquals(3, GameEngine.evaluateStars(hp = 80, maxHp = 100, score = 2500, targetScore = 2000).starsEarned)
    }

    @Test
    fun `upgrades scale up 5 levels with rising cost and apply to GameEngine`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        assertFalse(store.buyUpgrade(UpgradeType.ARMOUR)) // 0 coins

        store.addCoins(250_000)
        assertTrue(store.buyUpgrade(UpgradeType.ARMOUR)) // Lv 2 (-5,000)
        assertTrue(store.buyUpgrade(UpgradeType.ARMOUR)) // Lv 3 (-18,000)
        assertTrue(store.buyUpgrade(UpgradeType.ARMOUR)) // Lv 4 (-55,000)
        assertTrue(store.buyUpgrade(UpgradeType.ARMOUR)) // Lv 5 (-150,000)
        assertFalse(store.buyUpgrade(UpgradeType.ARMOUR)) // maxed!
        assertNull(DroneUpgrades.nextCost(5))
        assertEquals(250_000 - (5_000 + 18_000 + 55_000 + 150_000), store.getCoins())

        val upgrades = store.getUpgrades()
        assertEquals(5, upgrades.armourLevel)
        assertEquals(200, upgrades.maxHp)

        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(1), upgrades)
        assertEquals(200, engine.player.maxHp)
        assertEquals(200, engine.player.hp)
    }

    @Test
    fun `six drone skins purchase and equip cleanly`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        assertEquals(6, DroneSkinCatalog.ALL_SKINS.size)
        assertEquals("vanguard", store.getSelectedSkinId())
        assertFalse(store.buyOrEquipSkin("solar_viper")) // insufficient coins

        store.addCoins(50_000)
        assertTrue(store.buyOrEquipSkin("solar_viper"))
        assertEquals("solar_viper", store.getSelectedSkinId())
        assertEquals(25_000, store.getCoins())

        // Re-equipping owned skin does not charge again
        assertTrue(store.buyOrEquipSkin("vanguard"))
        assertTrue(store.buyOrEquipSkin("solar_viper"))
        assertEquals(25_000, store.getCoins())
    }

    @Test
    fun `daily challenge is deterministic per date and awards reward once per day`() {
        val day1A = LevelCatalog.buildDailyChallenge(20261224)
        val day1B = LevelCatalog.buildDailyChallenge(20261224)
        assertEquals(day1A, day1B)
        assertTrue(day1A.isDailyChallenge)

        val day2 = LevelCatalog.buildDailyChallenge(20261225)
        assertNotEquals(day1A.title to day1A.world to day1A.targetScore, day2.title to day2.world to day2.targetScore)

        val store = LevelProgressStore(InMemoryProgressStorage())
        assertEquals(250, store.claimDailyChallenge(20261224))
        assertTrue(store.isDailyCompletedToday(20261224))
        assertEquals(0, store.claimDailyChallenge(20261224)) // already claimed today
        assertFalse(store.isDailyCompletedToday(20261225))
        assertEquals(250, store.claimDailyChallenge(20261225))
        assertEquals(500, store.getCoins())
    }

    @Test
    fun `settings persist and clamp steering sensitivity`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        store.saveSettings(GameSettings(sfxEnabled = false, musicEnabled = false, vibrationEnabled = false, steeringSensitivity = 9.0f))
        val loaded = store.getSettings()
        assertFalse(loaded.sfxEnabled)
        assertFalse(loaded.musicEnabled)
        assertFalse(loaded.vibrationEnabled)
        assertEquals(2.2f, loaded.steeringSensitivity, 0.001f)
    }

    @Test
    fun `boost widens FOV, enforces cooldown, pause freezes time, and tutorial advances`() {
        val engine = GameEngine()
        val baseFov = engine.fovFactor
        assertTrue(engine.triggerBoost())
        repeat(15) { engine.step(0.03f) }
        assertTrue(engine.fovFactor < baseFov)
        assertFalse(engine.triggerBoost()) // cooldown active

        val timeBeforePause = engine.elapsedSeconds
        engine.setPaused(true)
        engine.step(0.05f)
        assertEquals(timeBeforePause, engine.elapsedSeconds, 0.0001f)

        // Interactive tutorial steps
        engine.startLevelConfig(LevelCatalog.buildTutorialLevel())
        assertEquals(TutorialStep.STEER, engine.tutorialStep)
        engine.applyDragDelta(0.25f, 0f)
        assertEquals(TutorialStep.SHOOT, engine.tutorialStep)
        assertTrue(engine.enemies.isNotEmpty())
        engine.enemies.first().hp = 1
        // Aim squarely and let auto-fire destroy it
        val target = engine.enemies.first()
        target.x = 0f; target.y = 1.2f; target.z = 22f
        engine.player.aimX = 0f; engine.player.aimY = 0f
        engine.player.targetAimX = 0f; engine.player.targetAimY = 0f
        repeat(25) { engine.step(0.03f) }
        assertEquals(TutorialStep.BOOST, engine.tutorialStep)
        assertTrue(engine.triggerBoost())
        assertEquals(TutorialStep.COMPLETE, engine.tutorialStep)
        assertEquals(GamePhase.VICTORY, engine.phase)
    }

    @Test
    fun `object pools have fixed capacity and zero unbounded allocation`() {
        val engine = GameEngine()
        assertEquals(GameEngine.MAX_PROJECTILES, engine.projectilePool.size)
        assertEquals(GameEngine.MAX_PARTICLES, engine.particlePool.size)
        assertEquals(GameEngine.MAX_POPUPS, engine.popupPool.size)
        assertEquals(GameEngine.MAX_FLYING_COINS, engine.flyingCoinPool.size)
        repeat(600) { engine.step(1f / 60f) }
        assertEquals(GameEngine.MAX_PROJECTILES, engine.projectilePool.size)
        assertEquals(GameEngine.MAX_PARTICLES, engine.particlePool.size)
        assertEquals(GameEngine.MAX_FLYING_COINS, engine.flyingCoinPool.size)
    }

    @Test
    fun `destroying an enemy spawns flying coins that pulse the coin counter on arrival`() {
        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(1))
        repeat(20) { engine.step(0.05f) }
        assertTrue(engine.enemies.isNotEmpty())
        val target = engine.enemies.first()
        target.x = 0f; target.y = 1.2f; target.z = 22f; target.hp = 1
        engine.player.aimX = 0f; engine.player.aimY = 0f
        engine.player.targetAimX = 0f; engine.player.targetAimY = 0f

        var sawActiveCoin = false
        var sawPulse = false
        repeat(60) {
            engine.step(0.03f)
            if (engine.flyingCoinPool.any { it.active }) sawActiveCoin = true
            if (engine.coinCounterPulse > 0.1f) sawPulse = true
        }
        assertTrue(sawActiveCoin)
        assertTrue(sawPulse)
    }

    @Test
    fun `third-person drone drifts, banks, boosts forward, leaves trail, and chase camera lags`() {
        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(1))
        val startCamY = engine.player.camY
        val startDroneY = engine.player.droneY
        assertTrue("Chase camera must sit above drone", startCamY > startDroneY)

        // Drag sharply right -> drone moves right, banks, and camera lags behind proportionally
        engine.applyDragDelta(0.45f, 0f)
        repeat(8) { engine.step(0.025f) }
        assertTrue("Drone should move right on drag", engine.player.droneX > 1.5f)
        assertTrue("Drone should bank into right turn", kotlin.math.abs(engine.player.droneBankRad) > 0.08f)
        assertTrue("Chase camera should lag behind droneX", engine.player.camX < engine.player.droneX)
        assertTrue("Thruster trail should record active samples", engine.trailSamples.any { it.active })

        // Boost surges the drone forward in Z space
        val preBoostZ = engine.player.droneZ
        assertTrue(engine.triggerBoost())
        repeat(15) { engine.step(0.025f) }
        assertTrue("Boost should surge drone forward", engine.player.droneZ > preBoostZ + 0.5f)
    }

    @Test
    fun `enemies perform overtaking, circling, and retreating paths`() {
        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(8)) // Interceptors enabled

        val overtaker = com.example.game.model.EnemyUnit(
            id = 9001,
            kind = com.example.game.model.EnemyKind.INTERCEPTOR,
            pattern = com.example.game.model.MovePattern.OVERTAKE,
            x = -4.2f,
            y = 1.0f,
            z = 2.0f,
            anchorX = -2.2f,
            anchorY = 1.2f,
            hoverZ = 24f,
            bobPhase = 0f,
            weaveSpeed = 2f,
            weaveAmpX = 3f,
            weaveAmpY = 1.5f,
            hp = 40,
            maxHp = 40,
            stayDuration = 2.5f,
            flightState = com.example.game.model.EnemyFlightState.OVERTAKING,
        )
        engine.enemies.add(overtaker)

        repeat(45) { engine.step(0.03f) }
        assertTrue("Overtaker should zoom ahead of player drone", overtaker.z > engine.player.droneZ + 4f)

        // Force circling and retreating checks
        val circler = com.example.game.model.EnemyUnit(
            id = 9002,
            kind = com.example.game.model.EnemyKind.SCOUT,
            pattern = com.example.game.model.MovePattern.CIRCLE,
            x = 2.0f,
            y = 1.5f,
            z = 25f,
            anchorX = 0f,
            anchorY = 1.5f,
            hoverZ = 25f,
            bobPhase = 0f,
            weaveSpeed = 2f,
            weaveAmpX = 4f,
            weaveAmpY = 1.5f,
            hp = 35,
            maxHp = 35,
            stayDuration = 0.6f,
            flightState = com.example.game.model.EnemyFlightState.CIRCLING,
        )
        engine.enemies.add(circler)
        val initialX = circler.x
        repeat(15) { engine.step(0.03f) }
        assertNotEquals(initialX, circler.x)

        // Wait past stayDuration so circler transitions into RETREATING
        repeat(30) { engine.step(0.03f) }
        assertTrue("Circler should eventually retreat", circler.isRetreating || circler !in engine.enemies)
    }

    @Test
    fun `rpg xp, level ups, skill prerequisites, gear salvage, effective stats, and story briefings work`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        assertEquals(1, store.getPilotLevelInfo().level)
        assertEquals(0, store.getPilotLevelInfo().skillPointsAvailable)

        // Grant enough XP to reach level 3 (Lv1->2 needs 200, Lv2->3 needs 340)
        val gain = store.addXp(560)
        assertTrue(gain.leveledUp)
        assertEquals(3, gain.info.level)
        assertEquals(2, gain.info.skillPointsAvailable)

        // Cannot unlock tier-2 skill before tier-1 prerequisite
        assertFalse(store.unlockSkill("striker_core"))
        assertTrue(store.unlockSkill("striker_rapid"))
        assertTrue(store.unlockSkill("striker_core"))
        assertEquals(0, store.getPilotLevelInfo().skillPointsAvailable)

        // Granting new gear owns it; granting duplicate converts to salvage coins
        val firstDrop = store.grantGear("wpn_rail")!!
        assertFalse(firstDrop.wasDuplicate)
        assertTrue("wpn_rail" in store.getOwnedGearIds())
        assertTrue(store.equipGear("wpn_rail"))
        assertEquals("wpn_rail", store.getEquippedLoadout().weaponId)

        val coinsBefore = store.getCoins()
        val dupDrop = store.grantGear("wpn_rail")!!
        assertTrue(dupDrop.wasDuplicate)
        assertTrue(dupDrop.salvageCoins > 0)
        assertEquals(coinsBefore + dupDrop.salvageCoins, store.getCoins())

        // Combined effective stats include upgrades + skills + gear
        val combined = store.snapshot().effectiveStats
        val baseUpgrades = store.getUpgrades()
        assertTrue("Damage should reflect Rail Lance + Overcharge skill", combined.boltDamage > baseUpgrades.boltDamage + 7)
        assertTrue("Fire interval should be faster with Rapid Bolts + Rail Lance", combined.fireIntervalScale < 0.85f)

        // Every level 1..50 has a story briefing
        for (lvl in 1..50) {
            val brief = com.example.game.data.RpgCatalog.storyBriefingFor(lvl)
            assertEquals(lvl, brief.levelNumber)
            assertTrue(brief.chapterTitle.isNotBlank())
            assertTrue(brief.brief.isNotBlank())
            assertTrue(brief.bonusXp > 0)
        }
    }

    @Test
    fun `buildings recycle in-place past fog horizon with 9 types and no identical neighbors`() {
        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(1))
        val expectedCount = GameEngine.PROPS_PER_SIDE * 2
        assertEquals(expectedCount, engine.canyonProps.size)

        // Capture object identity of every pooled building
        val originalRefs = engine.canyonProps.toList()
        val left = engine.canyonProps.filter { it.side < 0 }.sortedBy { it.z }
        val right = engine.canyonProps.filter { it.side > 0 }.sortedBy { it.z }

        // Farthest buildings start beyond the horizon fog spawn distance
        assertTrue("Left buildings should extend far toward horizon", left.last().z >= GameEngine.PROP_FAR_SPAWN_Z)
        assertTrue("Right buildings should extend far toward horizon", right.last().z >= GameEngine.PROP_FAR_SPAWN_Z)

        // No identical adjacent building types or colors on either side
        for (i in 1 until left.size) {
            assertNotEquals("Adjacent left buildings must differ in type", left[i - 1].variant, left[i].variant)
            assertNotEquals("Adjacent left buildings must differ in color", left[i - 1].colorIndex, left[i].colorIndex)
        }
        for (i in 1 until right.size) {
            assertNotEquals("Adjacent right buildings must differ in type", right[i - 1].variant, right[i].variant)
            assertNotEquals("Adjacent right buildings must differ in color", right[i - 1].colorIndex, right[i].colorIndex)
        }

        // Advance simulation long enough to recycle many buildings; verify zero new allocations (same object refs) and variety
        val seenTypes = mutableSetOf<Int>()
        seenTypes.addAll(engine.canyonProps.map { it.variant })
        repeat(400) {
            engine.step(0.03f)
            seenTypes.addAll(engine.canyonProps.map { it.variant })
        }
        assertEquals(expectedCount, engine.canyonProps.size)
        for (i in originalRefs.indices) {
            assertTrue("Building pool must reuse objects in-place", originalRefs[i] === engine.canyonProps[i])
        }
        assertTrue("Expected at least 8 distinct building types across flight", seenTypes.size >= 8)
    }

    @Test
    fun `building and moving obstacle collisions match visible shapes`() {
        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(3))

        // Position a close building directly colliding with the player drone
        val b = engine.canyonProps.first { it.side > 0 }
        b.variant = 0
        b.width = 5f
        b.height = 10f
        b.depth = 5f
        b.x = 2.5f // minX = 0f, maxX = 5f
        b.yBase = -4.2f
        b.z = engine.player.droneZ - 1f
        b.hitCooldown = 0f
        engine.player.droneX = 0.2f
        engine.player.droneY = 0.65f
        val hpBeforeBuildingHit = engine.player.hp
        engine.step(0.016f)
        assertTrue("Hitting visible building bounds should damage drone", engine.player.hp < hpBeforeBuildingHit)

        // Reset grace & verify MovingObstacle uses its visible halfDepth
        engine.startLevelConfig(LevelCatalog.getLevel(3))
        val ob = com.example.game.model.MovingObstacle(
            id = 8888,
            x = 0f,
            y = engine.player.droneY,
            z = engine.player.droneZ + 4.5f, // outside halfDepth (1.25) + drone margin (0.55)
            baseX = 0f,
            baseY = engine.player.droneY,
            halfWidth = 2f,
            halfHeight = 1.5f,
            moveAmp = 0f,
            moveSpeed = 0f,
            phase = 0f,
            isVertical = false,
            halfDepth = 1.25f,
        )
        engine.obstacles.add(ob)
        val hpBeforeSafePass = engine.player.hp
        engine.step(0.016f)
        assertEquals("Outside visible obstacle depth should not hit yet", hpBeforeSafePass, engine.player.hp)
        ob.z = engine.player.droneZ
        engine.step(0.016f)
        assertTrue("Inside visible obstacle box should damage drone", engine.player.hp < hpBeforeSafePass)
    }

    @Test
    fun `drones scale strictly stronger with price and apply stats to effectiveStats`() {
        val skins = DroneSkinCatalog.ALL_SKINS
        assertEquals(6, skins.size)
        for (i in 1 until skins.size) {
            val prev = skins[i - 1]
            val curr = skins[i]
            assertTrue("${curr.name} should cost more than ${prev.name}", curr.costCoins > prev.costCoins)
            assertTrue("${curr.name} HP bonus should exceed ${prev.name}", curr.hpBonus > prev.hpBonus)
            assertTrue("${curr.name} damage bonus should exceed ${prev.name}", curr.damageBonus > prev.damageBonus)
            assertTrue("${curr.name} fire rate should be faster than ${prev.name}", curr.fireIntervalScale < prev.fireIntervalScale)
            assertTrue("${curr.name} boost bonus should exceed ${prev.name}", curr.boostDurationBonus > prev.boostDurationBonus)
            assertTrue("${curr.name} agility should exceed ${prev.name}", curr.agilityScale > prev.agilityScale)
        }

        val store = LevelProgressStore(InMemoryProgressStorage())
        val baseStats = store.snapshot().effectiveStats
        assertTrue("Top drone model must cost at least 500,000 coins", DroneSkinCatalog.getById("crimson_apex").costCoins >= 500_000)
        store.addCoins(600_000)
        assertTrue(store.buyOrEquipSkin("crimson_apex"))
        val apexStats = store.snapshot().effectiveStats
        assertEquals(baseStats.maxHp + 105, apexStats.maxHp)
        assertEquals(baseStats.boltDamage + 19, apexStats.boltDamage)
        assertTrue(apexStats.fireIntervalScale < baseStats.fireIntervalScale)
        assertTrue(apexStats.boostDuration > baseStats.boostDuration)
        assertTrue(apexStats.agilityScale > baseStats.agilityScale)
    }

    @Test
    fun `all five upgrade types persist max at 5 and affect effectiveStats`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        store.addCoins(1_200_000)
        for (type in UpgradeType.entries) {
            repeat(4) { assertTrue("Should buy $type upgrade", store.buyUpgrade(type)) }
            assertFalse("$type should be maxed at 5", store.buyUpgrade(type))
        }
        val upgrades = store.getUpgrades()
        assertEquals(5, upgrades.armourLevel)
        assertEquals(5, upgrades.firepowerLevel)
        assertEquals(5, upgrades.fireRateLevel)
        assertEquals(5, upgrades.boostLevel)
        assertEquals(5, upgrades.handlingLevel)

        val stats = store.snapshot().effectiveStats
        assertTrue(stats.maxHp >= 200)
        assertTrue(stats.boltDamage >= 28)
        assertTrue(stats.fireIntervalScale < 0.75f)
        assertTrue(stats.boostDuration > 4.0f)
        assertTrue(stats.agilityScale > 1.3f)
    }

    @Test
    fun `levels and bosses have increased toughness and enemy hp scaling`() {
        val desertBoss = LevelCatalog.getLevel(10)
        val neonBoss = LevelCatalog.getLevel(20)
        val snowBoss = LevelCatalog.getLevel(30)
        assertTrue("Desert boss HP should be >= 1000", desertBoss.bossHp >= 1000)
        assertTrue("Neon boss HP should exceed Desert boss", neonBoss.bossHp > desertBoss.bossHp)
        assertTrue("Snow boss HP should exceed Neon boss", snowBoss.bossHp > neonBoss.bossHp)

        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(1))
        repeat(40) { engine.step(0.05f) }
        assertTrue("Desert Lv1 should spawn tougher enemies", engine.enemies.isNotEmpty())
        assertTrue("Base scout HP should be >= 68", engine.enemies.first().maxHp >= 68)

        val engineHigh = GameEngine()
        engineHigh.startLevelConfig(LevelCatalog.getLevel(25))
        repeat(40) { engineHigh.step(0.05f) }
        assertTrue("Snow world enemies should be significantly tougher", engineHigh.enemies.isNotEmpty())
        assertTrue(
            "Snow world enemy HP should exceed Desert Lv1",
            engineHigh.enemies.maxOf { it.maxHp } > engine.enemies.maxOf { it.maxHp },
        )
    }

    @Test
    fun `monuments, 7 wonders, animals, people, roadways, and space subjects spawn properly`() {
        val engine = GameEngine()

        // Roadways world spawns cars/buses/trucks/trees/people AND iconic historical monuments
        engine.startLevelConfig(LevelCatalog.getLevel(31))
        val roadCritters = engine.critterPool.filter { it.active }.map { it.kind }.toSet()
        assertTrue("Roadways should include cars", com.example.game.model.CritterKind.CAR in roadCritters)
        assertTrue("Roadways should include people", com.example.game.model.CritterKind.PERSON in roadCritters)
        assertTrue("Roadways should include trees", com.example.game.model.CritterKind.TREE in roadCritters)
        val seenMonuments = mutableSetOf<Int>()
        seenMonuments.addAll(engine.canyonProps.map { it.landmarkKind }.filter { it in 1..10 })
        repeat(240) {
            engine.step(0.03f)
            seenMonuments.addAll(engine.canyonProps.map { it.landmarkKind }.filter { it in 1..10 })
        }
        assertTrue("Roadways should showcase multiple wonders/monuments", seenMonuments.size >= 5)

        // Space world spawns craters, planets, UFOs, aliens, asteroids & space structures
        engine.startLevelConfig(LevelCatalog.getLevel(41))
        val spaceCritters = engine.critterPool.filter { it.active }.map { it.kind }.toSet()
        assertTrue("Space should include craters", com.example.game.model.CritterKind.CRATER in spaceCritters)
        assertTrue("Space should include planets", com.example.game.model.CritterKind.PLANET in spaceCritters)
        assertTrue("Space should include UFOs", com.example.game.model.CritterKind.UFO in spaceCritters)
        assertTrue("Space should include aliens", com.example.game.model.CritterKind.ALIEN in spaceCritters)
        assertTrue("Space should spawn space structures", engine.canyonProps.any { it.landmarkKind in 11..14 })

        // Snow Land spawns polar bears, grizzly bears, seals, penguins, and glaciers
        engine.startLevelConfig(LevelCatalog.getLevel(21))
        val snowCritters = engine.critterPool.filter { it.active }.map { it.kind }.toSet()
        assertTrue("Snow Land should include penguins", com.example.game.model.CritterKind.PENGUIN in snowCritters)
        assertTrue("Snow Land should include polar bears", com.example.game.model.CritterKind.POLAR_BEAR in snowCritters)
        assertTrue("Snow Land should include grizzly bears", com.example.game.model.CritterKind.GRIZZLY_BEAR in snowCritters)
        assertTrue("Snow Land should include seals", com.example.game.model.CritterKind.SEAL in snowCritters)
        assertTrue("Snow Land should include glaciers", com.example.game.model.CritterKind.GLACIER in snowCritters)
    }

    @Test
    fun `saved scenery persists and strictly rejects locked worlds`() {
        val storage = InMemoryProgressStorage()
        val store = LevelProgressStore(storage)
        assertEquals(WorldId.DESERT_CANYON, store.getSelectedScenery())
        assertFalse(store.setSelectedScenery(WorldId.SNOWY_MOUNTAINS))
        assertEquals(WorldId.DESERT_CANYON, store.getSelectedScenery())

        // Earn 12 stars -> unlocks Neon City
        for (lvl in 1..4) store.recordLevelCompletion(lvl, starsEarned = 3, score = 4000)
        assertTrue(store.setSelectedScenery(WorldId.NEON_CITY))
        assertFalse(store.setSelectedScenery(WorldId.SNOWY_MOUNTAINS))

        // Reloading store from same storage keeps chosen scenery
        val reloaded = LevelProgressStore(storage)
        assertEquals(WorldId.NEON_CITY, reloaded.getSelectedScenery())
        assertEquals(WorldId.NEON_CITY, reloaded.snapshot().selectedScenery)
    }

    @Test
    fun `achievements unlock and claim idempotently awarding coins and xp once`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        assertNull(store.claimAchievement("first_clear"))

        store.recordLevelCompletion(1, starsEarned = 1, score = 1000)
        val snapUnlocked = store.snapshot()
        assertTrue(snapUnlocked.claimableAchievementsCount >= 1)

        val coinsBefore = store.getCoins()
        val xpBefore = store.getTotalXp()
        val claimed = store.claimAchievement("first_clear")!!
        assertEquals(coinsBefore + claimed.rewardCoins, store.getCoins())
        assertEquals(xpBefore + claimed.rewardXp, store.getTotalXp())

        // Double-claim must fail and grant nothing extra
        assertNull(store.claimAchievement("first_clear"))
        assertEquals(coinsBefore + claimed.rewardCoins, store.getCoins())
        assertEquals(xpBefore + claimed.rewardXp, store.getTotalXp())
    }

    @Test
    fun `endless mode records best score and survival time, and EMP clears enemy bolts and damages enemies`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        val endlessCfg = LevelCatalog.buildEndlessLevel(WorldId.DESERT_CANYON)
        assertTrue(endlessCfg.isEndless)
        assertTrue(endlessCfg.durationSeconds > 1000f)

        assertTrue(store.recordEndlessRun(WorldId.DESERT_CANYON, score = 2400, seconds = 95))
        assertEquals(2400, store.getEndlessBestScore(WorldId.DESERT_CANYON))
        assertEquals(95, store.getEndlessBestSecondsOverall())
        assertFalse(store.recordEndlessRun(WorldId.DESERT_CANYON, score = 1200, seconds = 40))
        assertEquals(2400, store.getEndlessBestScore(WorldId.DESERT_CANYON))
        assertEquals(95, store.getEndlessBestSecondsOverall())
        assertTrue(store.evaluateAchievements().first { it.def.id == "endless_90" }.canClaim)

        // EMP special wipes enemy projectiles and damages active enemies
        val engine = GameEngine()
        engine.startLevelConfig(endlessCfg)
        repeat(30) { engine.step(0.05f) }
        val bolt = engine.projectilePool.first()
        bolt.active = true
        bolt.fromPlayer = false
        bolt.x = 0f; bolt.y = 0f; bolt.z = 20f; bolt.life = 0f; bolt.maxLife = 5f
        val enemy = engine.enemies.firstOrNull()
        val hpBefore = enemy?.hp ?: 0

        assertFalse(engine.triggerSpecial()) // not charged yet
        engine.player.specialCharge = 1f
        assertTrue(engine.triggerSpecial())
        assertFalse("EMP must clear enemy projectiles", bolt.active)
        assertEquals(0f, engine.player.specialCharge, 0.001f)
        if (enemy != null) {
            assertTrue("EMP must damage or destroy enemies", enemy.hp < hpBefore || enemy !in engine.enemies)
        }
    }

    @Test
    fun `barrel roll grants i-frames, triggers cooldown, and evades enemy fire`() {
        val engine = GameEngine()
        engine.startLevelConfig(LevelCatalog.getLevel(1))
        assertTrue(engine.player.canRoll)
        assertTrue(engine.triggerBarrelRoll())
        assertTrue("Player should be rolling", engine.player.isRolling)
        assertFalse("Roll should be on cooldown immediately", engine.player.canRoll)
        assertFalse("Second roll must fail while cooling down", engine.triggerBarrelRoll())

        val hpBefore = engine.player.hp
        val enemyShot = engine.projectilePool.first()
        enemyShot.active = true
        enemyShot.fromPlayer = false
        enemyShot.x = engine.player.droneX
        enemyShot.y = engine.player.droneY
        enemyShot.prevZ = engine.player.droneZ + 1f
        enemyShot.z = engine.player.droneZ - 0.5f
        enemyShot.vz = -30f
        enemyShot.vx = 0f
        enemyShot.vy = 0f
        enemyShot.damage = 25
        enemyShot.life = 2f
        enemyShot.maxLife = 2f
        engine.step(0.016f)
        assertEquals("Barrel roll i-frames must prevent hit damage", hpBefore, engine.player.hp)

        repeat(60) { engine.step(0.05f) }
        assertTrue("Roll should be ready again after cooldown", engine.player.canRoll)
    }

    @Test
    fun `boss weak-spot deals 2_2x crit damage and increments critHitsRun`() {
        val engine = GameEngine()
        val rush1 = LevelCatalog.buildBossRushLevel(stage = 1)
        engine.startLevelConfig(rush1)
        // Advance until Boss Rush spawns the boss (~0.85s)
        repeat(30) { engine.step(0.05f) }
        val boss = engine.enemies.firstOrNull { it.kind == com.example.game.model.EnemyKind.MINI_BOSS }
        assertTrue("Boss Rush stage 1 should spawn mini-boss quickly", boss != null)
        assertTrue("Boss weak spot should be active", boss!!.weakSpotActive)
        assertTrue("Boss intro banner timer should trigger", engine.bossIntroTimer > 0f)

        val hpBefore = boss.hp
        val dmg = engine.player.boltDamage
        val shot = engine.projectilePool.first { !it.active }
        shot.active = true
        shot.fromPlayer = true
        shot.damage = dmg
        shot.x = boss.x + boss.weakSpotOffsetX
        shot.y = boss.y + boss.weakSpotOffsetY
        shot.z = boss.z
        shot.prevX = shot.x; shot.prevY = shot.y; shot.prevZ = boss.z - 2f
        shot.vx = 0f; shot.vy = 0f; shot.vz = 0f
        shot.life = 1f; shot.maxLife = 1f
        engine.step(0.005f)

        val expectedCritDmg = (dmg * 2.2f).toInt()
        assertEquals("Weak-spot hit must deal 2.2x crit damage", hpBefore - expectedCritDmg, boss.hp)
        assertEquals(1, engine.critHitsRun)
    }

    @Test
    fun `ace hardcore mode scales enemy hp and awards 2x coins and xp`() {
        val normalEngine = GameEngine(seed = 42L)
        normalEngine.startLevelConfig(LevelCatalog.getLevel(1).copy(isAceMode = false))
        val aceEngine = GameEngine(seed = 42L)
        aceEngine.startLevelConfig(LevelCatalog.getLevel(1).copy(isAceMode = true))

        assertTrue("Ace enemies should have higher HP than Normal", aceEngine.enemies.first().maxHp > normalEngine.enemies.first().maxHp)

        // Destroy one identical scout in both modes via EMP to verify exact 2x coins & XP
        val normalTarget = normalEngine.enemies.first()
        val aceTarget = aceEngine.enemies.first()
        normalTarget.hp = 10
        aceTarget.hp = 10
        normalEngine.player.specialCharge = 1f
        aceEngine.player.specialCharge = 1f
        assertTrue(normalEngine.triggerSpecial())
        assertTrue(aceEngine.triggerSpecial())
        assertEquals("Ace mode must award 2x coins", normalEngine.coinsEarnedRun * 2, aceEngine.coinsEarnedRun)
        assertEquals("Ace mode must award 2x XP", normalEngine.xpEarnedRun * 2, aceEngine.xpEarnedRun)
    }

    @Test
    fun `squad formations arrange symmetric v-formation and pincer flanks and power-ups spawn early`() {
        val engine = GameEngine(seed = 123L)
        engine.startLevelConfig(LevelCatalog.getLevel(11)) // Neon Lv1 (non-breather, non-tutorial)
        // Clear initial wave (wave 1) and force wave 2 & wave 3 via stepping
        engine.enemies.clear()
        engine.step(0.05f) // spawns wave 2
        engine.enemies.clear()
        engine.step(0.05f) // spawns wave 3 (V-FORMATION)
        val vSquad = engine.enemies.toList()
        assertTrue("V-formation should spawn at least 2 units", vSquad.size >= 2)
        val firstPhase = vSquad.first().bobPhase
        assertTrue(
            "V-formation should use synced bobPhase",
            vSquad.all { kotlin.math.abs(it.bobPhase - firstPhase) < 0.001f },
        )
        assertTrue("V-formation units should span opposite sides", vSquad.any { it.anchorX < 0f } && vSquad.any { it.anchorX > 0f })

        // Advance through waves 4, 5, 6 to confirm Pincer Squad flanks with MovePattern.FLANK
        repeat(3) {
            engine.enemies.clear()
            engine.step(0.05f)
        }
        val pincer = engine.enemies.toList()
        assertTrue("Pincer squad should spawn at least 2 units", pincer.size >= 2)
        assertTrue(
            "Pincer squad should use FLANK pattern",
            pincer.all { it.pattern == com.example.game.model.MovePattern.FLANK },
        )

        // Verify first power-up ring spawns within 6 seconds of flight
        repeat(120) { engine.step(0.05f) } // 6.0s total
        assertTrue("Power-up ring should spawn early in flight", engine.powerUpPool.any { it.active })
    }

    @Test
    fun `mission rank grades S A B C and persists best rank and ace flag`() {
        assertEquals(com.example.game.data.MissionRank.S, com.example.game.data.MissionRank.evaluate(95, 100, 4500, 2000, 5, 3))
        assertEquals(com.example.game.data.MissionRank.A, com.example.game.data.MissionRank.evaluate(75, 100, 2400, 2000, 3, 0))
        assertEquals(com.example.game.data.MissionRank.B, com.example.game.data.MissionRank.evaluate(55, 100, 1500, 2000, 1, 0))
        assertEquals(com.example.game.data.MissionRank.C, com.example.game.data.MissionRank.evaluate(20, 100, 500, 2000, 1, 0))

        val store = LevelProgressStore(InMemoryProgressStorage())
        store.recordRankAndAce(1, com.example.game.data.MissionRank.B, isAce = false)
        assertEquals(com.example.game.data.MissionRank.B, store.getBestRank(1))
        assertFalse(store.isAceCleared(1))

        // Higher rank upgrades; lower rank must not overwrite
        store.recordRankAndAce(1, com.example.game.data.MissionRank.S, isAce = true)
        store.recordRankAndAce(1, com.example.game.data.MissionRank.C, isAce = false)
        assertEquals(com.example.game.data.MissionRank.S, store.getBestRank(1))
        assertTrue(store.isAceCleared(1))
    }

    @Test
    fun `boss rush builds 5 world stages and persists best stage and fastest clear time`() {
        for (stage in 1..5) {
            val cfg = LevelCatalog.buildBossRushLevel(stage)
            assertTrue(cfg.isBossRush)
            assertEquals(stage, cfg.bossRushStage)
            assertTrue(cfg.hasMiniBoss)
        }
        val store = LevelProgressStore(InMemoryProgressStorage())
        assertEquals(0, store.getBossRushBestStage())
        assertEquals(0, store.getBossRushBestSeconds())

        store.recordBossRushRun(stageReached = 3, completedAll = false, seconds = 88)
        assertEquals(3, store.getBossRushBestStage())
        assertEquals(0, store.getBossRushBestSeconds())

        store.recordBossRushRun(stageReached = 5, completedAll = true, seconds = 140)
        assertEquals(5, store.getBossRushBestStage())
        assertEquals(140, store.getBossRushBestSeconds())

        store.recordBossRushRun(stageReached = 5, completedAll = true, seconds = 112)
        assertEquals(112, store.getBossRushBestSeconds())
    }

    @Test
    fun `daily challenge streak escalates across consecutive days and resets on gaps`() {
        val store = LevelProgressStore(InMemoryProgressStorage())
        val (day1Streak, day1Coins) = store.claimDailyChallengeWithStreak(20261201)
        assertEquals(1, day1Streak)
        assertTrue(day1Coins >= 250)

        // Same day repeat gives 0
        val (_, sameDayCoins) = store.claimDailyChallengeWithStreak(20261201)
        assertEquals(0, sameDayCoins)
        assertEquals(1, store.getDailyStreakDays())

        // Consecutive day advances streak & increases bonus
        val (day2Streak, day2Coins) = store.claimDailyChallengeWithStreak(20261202)
        assertEquals(2, day2Streak)
        assertTrue(day2Coins > day1Coins)

        // Missed day resets back to Day 1
        val (resetStreak, _) = store.claimDailyChallengeWithStreak(20261205)
        assertEquals(1, resetStreak)
    }

    @Test
    fun `scenery can be purchased with coins without bypassing campaign world star locks`() {
        val storage = InMemoryProgressStorage()
        val store = LevelProgressStore(storage)

        assertTrue(store.isSceneryOwned(WorldId.DESERT_CANYON))
        assertFalse(store.isSceneryOwned(WorldId.NEON_CITY))
        assertFalse(store.isWorldUnlocked(WorldId.NEON_CITY))

        // Insufficient coins fails purchase
        store.addCoins(100)
        assertFalse(store.buyOrSelectScenery(WorldId.NEON_CITY))
        assertEquals(100, store.getCoins())
        assertFalse(store.isSceneryOwned(WorldId.NEON_CITY))

        // Enough coins buys & selects scenery while keeping campaign world star-gated
        store.addCoins(WorldId.NEON_CITY.sceneryCostCoins)
        assertTrue(store.buyOrSelectScenery(WorldId.NEON_CITY))
        assertEquals(100, store.getCoins())
        assertTrue(store.isSceneryOwned(WorldId.NEON_CITY))
        assertEquals(WorldId.NEON_CITY, store.getSelectedScenery())
        assertFalse("Buying scenery must not bypass campaign star gate", store.isWorldUnlocked(WorldId.NEON_CITY))

        // Ownership & selection persist across reloads
        val reloaded = LevelProgressStore(storage)
        val snap = reloaded.snapshot()
        assertTrue(WorldId.NEON_CITY in snap.ownedSceneryWorlds)
        assertEquals(WorldId.NEON_CITY, snap.selectedScenery)
    }

    @Test
    fun `skill tree has at least 200 unique level-scaled skills and charges coins for tier 4 plus`() {
        val tree = com.example.game.data.RpgCatalog.SKILL_TREE
        assertTrue("Expected at least 200 skills, got ${tree.size}", tree.size >= 200)
        assertEquals("All skill IDs must be unique", tree.size, tree.map { it.id }.toSet().size)

        // Verify strictly increasing coin cost from T4..T70
        for (branch in com.example.game.data.SkillBranch.entries) {
            val tiered = tree.filter { it.branch == branch && it.tier >= 4 }.sortedBy { it.tier }
            for (i in 1 until tiered.size) {
                assertTrue(
                    "${tiered[i].id} cost should exceed ${tiered[i - 1].id}",
                    tiered[i].coinCost > tiered[i - 1].coinCost,
                )
            }
        }

        // Verify T4 skill charges both SP and coins
        val store = LevelProgressStore(InMemoryProgressStorage())
        store.addXp(5_000) // enough SP for T1..T4+
        assertTrue(store.unlockSkill("striker_rapid"))
        assertTrue(store.unlockSkill("striker_core"))
        assertTrue(store.unlockSkill("striker_bounty"))
        val t4 = com.example.game.data.RpgCatalog.skillById("striker_t4")!!
        assertTrue(t4.coinCost > 0)
        assertFalse("T4 skill requires coins", store.unlockSkill("striker_t4"))
        store.addCoins(t4.coinCost)
        assertTrue("T4 skill unlocks when SP and coins suffice", store.unlockSkill("striker_t4"))
        assertEquals(0, store.getCoins())
    }

    @Test
    fun `achievement catalog has 300 unique escalating achievements across all tracks`() {
        val all = com.example.game.data.AchievementCatalog.ALL
        assertEquals("Expected 300 achievements", 300, all.size)
        assertEquals("All achievement IDs must be unique", 300, all.map { it.id }.toSet().size)

        // Confirm every generated tier track strictly increases target difficulty & reward coins
        for (prefix in listOf("stars_tier_", "combo_tier_", "boss_tier_", "endless_tier_", "skills_tier_", "upgrade_sum_", "mastery_rank_")) {
            val track = all.filter { it.id.startsWith(prefix) }
                .sortedBy { it.id.removePrefix(prefix).toInt() }
            assertTrue("Track $prefix should be populated", track.size >= 20)
            for (i in 1 until track.size) {
                assertTrue("${track[i].id} target must exceed ${track[i - 1].id}", track[i].target > track[i - 1].target)
                assertTrue("${track[i].id} coins must exceed ${track[i - 1].id}", track[i].rewardCoins > track[i - 1].rewardCoins)
            }
        }
    }

    @Test
    fun `flight physics models world wind, takeoff landing, rotor rpm, and smooth fpv blend`() {
        val physics = com.example.game.engine.FlightPhysicsEngine()

        // Space has zero wind gusts while Snowy Mountains has strong turbulence
        val spacePlayer = com.example.game.model.PlayerState()
        val snowPlayer = com.example.game.model.PlayerState()
        repeat(90) {
            physics.step(1f / 60f, spacePlayer, WorldId.SPACE, 42f, 1.0f, false, com.example.game.model.CameraMode.CHASE)
            physics.step(1f / 60f, snowPlayer, WorldId.SNOWY_MOUNTAINS, 42f, 1.0f, false, com.example.game.model.CameraMode.FPV)
        }
        assertEquals(0f, spacePlayer.windX, 0.0001f)
        assertEquals(0f, spacePlayer.windY, 0.0001f)
        assertTrue("Snow world must produce active wind", kotlin.math.abs(snowPlayer.windX) + kotlin.math.abs(snowPlayer.windY) > 0.1f)
        assertTrue("FPV camera blend must smoothly rise toward 1", snowPlayer.cameraBlendFpv > 0.9f)
        assertTrue("Flight altitude telemetry must be positive", snowPlayer.altitudeMeters > 0f)
        assertTrue("Ground speed telemetry must be positive", snowPlayer.groundSpeedKmh > 0f)

        // Free Flight landing and takeoff cycle
        val freePlayer = com.example.game.model.PlayerState().apply {
            droneY = com.example.game.engine.FlightPhysicsEngine.LANDING_Y
            targetAimY = com.example.game.model.PlayerState.AIM_MIN_Y
            altitudeInput = -1f
        }
        repeat(20) {
            physics.step(1f / 60f, freePlayer, WorldId.DESERT_CANYON, 36f, 1.0f, true, com.example.game.model.CameraMode.CHASE)
        }
        assertTrue("Drone should land on deck when descending in Free Flight", freePlayer.isLanded)
        assertTrue("Landed idle rotor RPM should spool down", freePlayer.rotorRpm < 0.65f)

        freePlayer.altitudeInput = 1f
        freePlayer.targetAimY = 0.2f
        repeat(40) {
            physics.step(1f / 60f, freePlayer, WorldId.DESERT_CANYON, 36f, 1.0f, true, com.example.game.model.CameraMode.CHASE)
        }
        assertFalse("Drone should lift off when climbing", freePlayer.isLanded)
        assertTrue("Climbing rotor RPM should spool up", freePlayer.rotorRpm > 0.70f)
    }

    @Test
    fun `new 3d modes configure properly, checkpoints clear, and time trial best persists`() {
        val freeCfg = LevelCatalog.buildFreeFlightLevel(WorldId.NEON_CITY)
        assertTrue(freeCfg.isFreeFlight)
        assertEquals(0, freeCfg.maxSimultaneousEnemies)

        val trialCfg = LevelCatalog.buildTimeTrialLevel(WorldId.DESERT_CANYON)
        assertTrue(trialCfg.isTimeTrial)
        assertEquals(12, trialCfg.checkpointCount)

        val obstacleCfg = LevelCatalog.buildObstacleCourseLevel(WorldId.SNOWY_MOUNTAINS)
        assertTrue(obstacleCfg.isObstacleCourse)
        assertTrue(obstacleCfg.enableMovingObstacles)
        assertEquals(10, obstacleCfg.checkpointCount)

        val engine = GameEngine()
        engine.startLevelConfig(trialCfg)
        assertEquals(0, engine.checkpointsHit)
        // Advance until first checkpoint ring spawns (1.6s)
        repeat(40) { engine.step(0.05f) }
        val firstRing = engine.checkpointPool.first { it.active && !it.passed }
        firstRing.x = engine.player.droneX
        firstRing.y = engine.player.droneY
        firstRing.z = engine.player.droneZ
        engine.step(0.016f)
        assertEquals(1, engine.checkpointsHit)
        assertTrue("Clearing a checkpoint ring must award score", engine.score > 0)

        // Toggle camera mode cleanly
        assertEquals(com.example.game.model.CameraMode.CHASE, engine.cameraMode)
        engine.toggleCameraMode()
        assertEquals(com.example.game.model.CameraMode.FPV, engine.cameraMode)

        // Time trial best time & new 3D settings persist cleanly
        val storage = InMemoryProgressStorage()
        val store = LevelProgressStore(storage)
        assertEquals(0, store.getTimeTrialBestSeconds(WorldId.DESERT_CANYON))
        assertTrue(store.recordTimeTrialFinish(WorldId.DESERT_CANYON, 52))
        assertEquals(52, store.getTimeTrialBestSeconds(WorldId.DESERT_CANYON))
        assertFalse(store.recordTimeTrialFinish(WorldId.DESERT_CANYON, 65))
        assertEquals(52, store.getTimeTrialBestSeconds(WorldId.DESERT_CANYON))
        assertTrue(store.recordTimeTrialFinish(WorldId.DESERT_CANYON, 44))
        assertEquals(44, store.getTimeTrialBestSeconds(WorldId.DESERT_CANYON))

        store.saveSettings(
            GameSettings(
                sfxEnabled = true,
                musicEnabled = false,
                vibrationEnabled = true,
                steeringSensitivity = 1.8f,
                controlMode = com.example.game.model.ControlMode.TILT,
                defaultCameraMode = com.example.game.model.CameraMode.FPV,
                graphicsQuality = com.example.game.model.GraphicsQuality.MEDIUM,
                dynamicFogEnabled = false,
            ),
        )
        val reloaded = LevelProgressStore(storage).getSettings()
        assertEquals(com.example.game.model.ControlMode.TILT, reloaded.controlMode)
        assertEquals(com.example.game.model.CameraMode.FPV, reloaded.defaultCameraMode)
        assertEquals(com.example.game.model.GraphicsQuality.MEDIUM, reloaded.graphicsQuality)
        assertFalse(reloaded.dynamicFogEnabled)
    }
}
