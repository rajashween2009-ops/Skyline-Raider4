package com.example.game.data

import android.content.Context
import android.content.SharedPreferences
import com.example.game.assets.DroneSkinCatalog
import com.example.game.assets.WorldId

enum class UpgradeType(val title: String, val key: String) {
    ARMOUR("Armour", "upgrade_armour"),
    FIREPOWER("Firepower", "upgrade_firepower"),
    FIRE_RATE("Fire Rate", "upgrade_firerate"),
    BOOST("Boost", "upgrade_boost"),
    HANDLING("Handling", "upgrade_handling"),
}

data class DroneUpgrades(
    val armourLevel: Int = 1,
    val firepowerLevel: Int = 1,
    val boostLevel: Int = 1,
    val fireRateLevel: Int = 1,
    val handlingLevel: Int = 1,
) {
    val maxHp: Int get() = 100 + (armourLevel - 1) * 25
    val boltDamage: Int get() = when (firepowerLevel) {
        1 -> 12
        2 -> 15
        3 -> 19
        4 -> 23
        else -> 28
    }
    val fireIntervalScale: Float get() = (1f - (fireRateLevel - 1) * 0.07f).coerceAtLeast(0.72f)
    val boostDuration: Float get() = 2.4f + (boostLevel - 1) * 0.525f
    val boostCooldown: Float get() = (6.0f - (boostLevel - 1) * 0.625f).coerceAtLeast(3.5f)
    val agilityScale: Float get() = 1f + (handlingLevel - 1) * 0.08f

    fun levelOf(type: UpgradeType): Int = when (type) {
        UpgradeType.ARMOUR -> armourLevel
        UpgradeType.FIREPOWER -> firepowerLevel
        UpgradeType.FIRE_RATE -> fireRateLevel
        UpgradeType.BOOST -> boostLevel
        UpgradeType.HANDLING -> handlingLevel
    }

    companion object {
        const val MAX_LEVEL = 5
        val COSTS = intArrayOf(5_000, 18_000, 55_000, 150_000)

        fun nextCost(currentLevel: Int): Int? {
            if (currentLevel >= MAX_LEVEL) return null
            val idx = (currentLevel - 1).coerceIn(0, COSTS.lastIndex)
            return COSTS[idx]
        }
    }
}

data class GameSettings(
    val sfxEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val steeringSensitivity: Float = 1.45f,
    val controlMode: com.example.game.model.ControlMode = com.example.game.model.ControlMode.JOYSTICK,
    val defaultCameraMode: com.example.game.model.CameraMode = com.example.game.model.CameraMode.CHASE,
    val graphicsQuality: com.example.game.model.GraphicsQuality = com.example.game.model.GraphicsQuality.HIGH,
    val dynamicFogEnabled: Boolean = true,
)

data class LevelRecord(
    val levelNumber: Int,
    val bestStars: Int = 0,
    val bestScore: Int = 0,
    val isUnlocked: Boolean = false,
)

data class ProgressSnapshot(
    val records: List<LevelRecord>,
    val totalStars: Int,
    val maxStars: Int,
    val coins: Int,
    val upgrades: DroneUpgrades,
    val ownedSkinIds: Set<String>,
    val selectedSkinId: String,
    val unlockedWorlds: Set<WorldId>,
    val dailyDateKey: Int,
    val dailyCompletedToday: Boolean,
    val tutorialCompleted: Boolean,
    val settings: GameSettings,
    val pilotLevelInfo: PilotLevelInfo = RpgCatalog.computePilotLevel(0, 0),
    val unlockedSkillIds: Set<String> = emptySet(),
    val ownedGearIds: Set<String> = RpgCatalog.STARTER_GEAR_IDS,
    val equippedLoadout: GearLoadout = GearLoadout(),
    val selectedScenery: WorldId = WorldId.DESERT_CANYON,
    val achievements: List<AchievementStatus> = emptyList(),
    val claimableAchievementsCount: Int = 0,
    val endlessBestScores: Map<WorldId, Int> = emptyMap(),
    val endlessBestSeconds: Int = 0,
    val aceModeEnabled: Boolean = false,
    val bestRanks: Map<Int, MissionRank> = emptyMap(),
    val aceClearedLevels: Set<Int> = emptySet(),
    val bossRushBestStage: Int = 0,
    val bossRushBestSeconds: Int = 0,
    val dailyStreakDays: Int = 0,
    val ownedSceneryWorlds: Set<WorldId> = setOf(WorldId.DESERT_CANYON),
) {
    val effectiveStats: EffectiveDroneStats
        get() = RpgCatalog.computeEffectiveStats(
            upgrades = upgrades,
            unlockedSkillIds = unlockedSkillIds,
            loadout = equippedLoadout,
            droneSkin = DroneSkinCatalog.getById(selectedSkinId),
        )
}

data class XpGainResult(
    val previousLevel: Int,
    val info: PilotLevelInfo,
    val leveledUp: Boolean,
)

data class GearGrantResult(
    val item: GearItem,
    val wasDuplicate: Boolean,
    val salvageCoins: Int,
)

interface ProgressStorage {
    fun getInt(key: String, defaultValue: Int): Int
    fun putInt(key: String, value: Int)
    fun getBoolean(key: String, defaultValue: Boolean): Boolean
    fun putBoolean(key: String, value: Boolean)
    fun getFloat(key: String, defaultValue: Float): Float
    fun putFloat(key: String, value: Float)
    fun getString(key: String, defaultValue: String): String
    fun putString(key: String, value: String)
}

class SharedPrefsProgressStorage(context: Context) : ProgressStorage {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    override fun getInt(key: String, defaultValue: Int): Int = prefs.getInt(key, defaultValue)
    override fun putInt(key: String, value: Int) = prefs.edit().putInt(key, value).apply()
    override fun getBoolean(key: String, defaultValue: Boolean): Boolean = prefs.getBoolean(key, defaultValue)
    override fun putBoolean(key: String, value: Boolean) = prefs.edit().putBoolean(key, value).apply()
    override fun getFloat(key: String, defaultValue: Float): Float = prefs.getFloat(key, defaultValue)
    override fun putFloat(key: String, value: Float) = prefs.edit().putFloat(key, value).apply()
    override fun getString(key: String, defaultValue: String): String = prefs.getString(key, defaultValue) ?: defaultValue
    override fun putString(key: String, value: String) = prefs.edit().putString(key, value).apply()

    companion object {
        private const val PREFS_NAME = "skyline_raider_progress"
    }
}

data class CompletionRewardSummary(
    val isNewBestScore: Boolean,
    val newlyEarnedStars: Int,
    val coinsFromStars: Int,
    val dailyBonusCoins: Int,
    val totalBonusCoins: Int,
)

/**
 * Offline local store for all 30 levels, star unlocks, coins, upgrades, 6 skins, daily challenge, settings, and tutorial flag.
 */
class LevelProgressStore(
    private val storage: ProgressStorage,
) {
    fun getCoins(): Int = storage.getInt(KEY_COINS, 0).coerceAtLeast(0)

    fun addCoins(amount: Int) {
        if (amount <= 0) return
        storage.putInt(KEY_COINS, getCoins() + amount)
    }

    fun spendCoins(amount: Int): Boolean {
        val current = getCoins()
        if (amount < 0 || current < amount) return false
        storage.putInt(KEY_COINS, current - amount)
        return true
    }

    fun getBestStars(levelNumber: Int): Int = storage.getInt(starsKey(levelNumber), 0).coerceIn(0, 3)

    fun getBestScore(levelNumber: Int): Int = storage.getInt(scoreKey(levelNumber), 0).coerceAtLeast(0)

    fun getTotalStars(): Int {
        var total = 0
        for (i in 1..LevelCatalog.TOTAL_LEVELS) {
            total += getBestStars(i)
        }
        return total
    }

    fun getHighestUnlockedInWorld(world: WorldId): Int {
        if (!isWorldUnlocked(world)) return -1
        return storage.getInt(worldUnlockedKey(world), world.firstLevel)
            .coerceIn(world.firstLevel, world.lastLevel)
    }

    fun isWorldUnlocked(world: WorldId): Boolean = getTotalStars() >= world.starsRequired

    fun isLevelUnlocked(levelNumber: Int): Boolean {
        val cfg = LevelCatalog.getLevel(levelNumber)
        if (!isWorldUnlocked(cfg.world)) return false
        return levelNumber <= getHighestUnlockedInWorld(cfg.world)
    }

    fun recordLevelCompletion(levelNumber: Int, starsEarned: Int, score: Int): CompletionRewardSummary {
        val cfg = LevelCatalog.getLevel(levelNumber)
        val clampedStars = starsEarned.coerceIn(1, 3)
        val prevBestScore = getBestScore(levelNumber)
        val prevBestStars = getBestStars(levelNumber)
        val isNewBestScore = score > prevBestScore
        val newlyEarnedStars = (clampedStars - prevBestStars).coerceAtLeast(0)

        if (clampedStars > prevBestStars) {
            storage.putInt(starsKey(levelNumber), clampedStars)
        }
        if (isNewBestScore) {
            storage.putInt(scoreKey(levelNumber), score)
        }

        val nextLevel = (levelNumber + 1).coerceAtMost(cfg.world.lastLevel)
        if (nextLevel > getHighestUnlockedInWorld(cfg.world)) {
            storage.putInt(worldUnlockedKey(cfg.world), nextLevel)
        }

        val coinsFromStars = newlyEarnedStars * COINS_PER_NEW_STAR + COMPLETION_BASE_COINS
        addCoins(coinsFromStars)

        return CompletionRewardSummary(
            isNewBestScore = isNewBestScore,
            newlyEarnedStars = newlyEarnedStars,
            coinsFromStars = coinsFromStars,
            dailyBonusCoins = 0,
            totalBonusCoins = coinsFromStars,
        )
    }

    fun isDailyCompletedToday(dateKey: Int = LevelCatalog.todayDateKey()): Boolean {
        return storage.getInt(KEY_DAILY_CLAIMED_DATE, 0) == dateKey
    }

    fun claimDailyChallenge(dateKey: Int = LevelCatalog.todayDateKey()): Int {
        if (isDailyCompletedToday(dateKey)) return 0
        storage.putInt(KEY_DAILY_CLAIMED_DATE, dateKey)
        addCoins(DAILY_CHALLENGE_REWARD_COINS)
        return DAILY_CHALLENGE_REWARD_COINS
    }

    fun getDailyStreakDays(): Int = storage.getInt(KEY_DAILY_STREAK_DAYS, 0).coerceIn(0, 7)

    /**
     * Claims today's Daily Challenge with a 7-day escalating streak bonus.
     * Consecutive YYYYMMDD days increment the streak (1..7); gaps reset to Day 1.
     */
    fun claimDailyChallengeWithStreak(dateKey: Int = LevelCatalog.todayDateKey()): Pair<Int, Int> {
        if (isDailyCompletedToday(dateKey)) return getDailyStreakDays() to 0
        val prevDate = storage.getInt(KEY_DAILY_CLAIMED_DATE, 0)
        val prevStreak = getDailyStreakDays()
        val nextStreak = if (isConsecutiveDateKey(prevDate, dateKey)) {
            if (prevStreak >= 7) 1 else prevStreak + 1
        } else {
            1
        }
        storage.putInt(KEY_DAILY_CLAIMED_DATE, dateKey)
        storage.putInt(KEY_DAILY_STREAK_DAYS, nextStreak)
        val rewardCoins = DailyStreakCatalog.coinsForDay(nextStreak)
        addCoins(rewardCoins)
        return nextStreak to rewardCoins
    }

    private fun isConsecutiveDateKey(prevKey: Int, todayKey: Int): Boolean {
        if (prevKey <= 0 || todayKey <= prevKey) return false
        val cal = java.util.Calendar.getInstance()
        cal.set(prevKey / 10000, ((prevKey / 100) % 100) - 1, prevKey % 100, 12, 0, 0)
        cal.add(java.util.Calendar.DAY_OF_MONTH, 1)
        val expected = cal.get(java.util.Calendar.YEAR) * 10000 +
            (cal.get(java.util.Calendar.MONTH) + 1) * 100 +
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        return expected == todayKey
    }

    fun getUpgrades(): DroneUpgrades = DroneUpgrades(
        armourLevel = storage.getInt(UpgradeType.ARMOUR.key, 1).coerceIn(1, DroneUpgrades.MAX_LEVEL),
        firepowerLevel = storage.getInt(UpgradeType.FIREPOWER.key, 1).coerceIn(1, DroneUpgrades.MAX_LEVEL),
        boostLevel = storage.getInt(UpgradeType.BOOST.key, 1).coerceIn(1, DroneUpgrades.MAX_LEVEL),
        fireRateLevel = storage.getInt(UpgradeType.FIRE_RATE.key, 1).coerceIn(1, DroneUpgrades.MAX_LEVEL),
        handlingLevel = storage.getInt(UpgradeType.HANDLING.key, 1).coerceIn(1, DroneUpgrades.MAX_LEVEL),
    )

    fun buyUpgrade(type: UpgradeType): Boolean {
        val current = getUpgrades().levelOf(type)
        val cost = DroneUpgrades.nextCost(current) ?: return false
        if (!spendCoins(cost)) return false
        storage.putInt(type.key, current + 1)
        return true
    }

    fun getOwnedSkinIds(): Set<String> {
        val raw = storage.getString(KEY_OWNED_SKINS, DEFAULT_SKIN_ID)
        return raw.split(",").filter { it.isNotBlank() }.toSet() + DEFAULT_SKIN_ID
    }

    fun getSelectedSkinId(): String {
        val id = storage.getString(KEY_SELECTED_SKIN, DEFAULT_SKIN_ID)
        return if (id in getOwnedSkinIds()) id else DEFAULT_SKIN_ID
    }

    fun buyOrEquipSkin(skinId: String): Boolean {
        val skin = DroneSkinCatalog.getById(skinId)
        val owned = getOwnedSkinIds()
        if (skin.id in owned) {
            storage.putString(KEY_SELECTED_SKIN, skin.id)
            return true
        }
        if (!spendCoins(skin.costCoins)) return false
        val updated = (owned + skin.id).joinToString(",")
        storage.putString(KEY_OWNED_SKINS, updated)
        storage.putString(KEY_SELECTED_SKIN, skin.id)
        return true
    }

    fun getSettings(): GameSettings {
        val ctrlIdx = storage.getInt(KEY_CONTROL_MODE, com.example.game.model.ControlMode.JOYSTICK.ordinal)
        val camIdx = storage.getInt(KEY_CAMERA_MODE, com.example.game.model.CameraMode.CHASE.ordinal)
        val gfxIdx = storage.getInt(KEY_GRAPHICS_QUALITY, com.example.game.model.GraphicsQuality.HIGH.ordinal)
        return GameSettings(
            sfxEnabled = storage.getBoolean(KEY_SFX_ENABLED, true),
            musicEnabled = storage.getBoolean(KEY_MUSIC_ENABLED, true),
            vibrationEnabled = storage.getBoolean(KEY_VIBRATION_ENABLED, true),
            steeringSensitivity = storage.getFloat(KEY_STEERING_SENSITIVITY, 1.45f).coerceIn(0.7f, 2.2f),
            controlMode = com.example.game.model.ControlMode.entries.getOrElse(ctrlIdx) { com.example.game.model.ControlMode.JOYSTICK },
            defaultCameraMode = com.example.game.model.CameraMode.entries.getOrElse(camIdx) { com.example.game.model.CameraMode.CHASE },
            graphicsQuality = com.example.game.model.GraphicsQuality.entries.getOrElse(gfxIdx) { com.example.game.model.GraphicsQuality.HIGH },
            dynamicFogEnabled = storage.getBoolean(KEY_DYNAMIC_FOG, true),
        )
    }

    fun saveSettings(settings: GameSettings) {
        storage.putBoolean(KEY_SFX_ENABLED, settings.sfxEnabled)
        storage.putBoolean(KEY_MUSIC_ENABLED, settings.musicEnabled)
        storage.putBoolean(KEY_VIBRATION_ENABLED, settings.vibrationEnabled)
        storage.putFloat(KEY_STEERING_SENSITIVITY, settings.steeringSensitivity.coerceIn(0.7f, 2.2f))
        storage.putInt(KEY_CONTROL_MODE, settings.controlMode.ordinal)
        storage.putInt(KEY_CAMERA_MODE, settings.defaultCameraMode.ordinal)
        storage.putInt(KEY_GRAPHICS_QUALITY, settings.graphicsQuality.ordinal)
        storage.putBoolean(KEY_DYNAMIC_FOG, settings.dynamicFogEnabled)
    }

    fun getTimeTrialBestSeconds(world: WorldId): Int =
        storage.getInt(timeTrialBestKey(world), 0).coerceAtLeast(0)

    fun recordTimeTrialFinish(world: WorldId, seconds: Int): Boolean {
        val prev = getTimeTrialBestSeconds(world)
        val isNewBest = seconds > 0 && (prev == 0 || seconds < prev)
        if (isNewBest) storage.putInt(timeTrialBestKey(world), seconds)
        return isNewBest
    }

    fun isTutorialCompleted(): Boolean = storage.getBoolean(KEY_TUTORIAL_DONE, false)

    fun markTutorialCompleted() {
        storage.putBoolean(KEY_TUTORIAL_DONE, true)
    }

    // ---- Light RPG Persistence (XP, Pilot Levels, Skill Tree, Gear Loadout) ----

    fun getTotalXp(): Int = storage.getInt(KEY_PILOT_XP, 0).coerceAtLeast(0)

    fun getUnlockedSkillIds(): Set<String> {
        val raw = storage.getString(KEY_UNLOCKED_SKILLS, "")
        return raw.split(",").filter { it.isNotBlank() && RpgCatalog.skillById(it) != null }.toSet()
    }

    fun getPilotLevelInfo(): PilotLevelInfo =
        RpgCatalog.computePilotLevel(getTotalXp(), getUnlockedSkillIds().size)

    fun addXp(amount: Int): XpGainResult {
        val prevInfo = getPilotLevelInfo()
        val safeAmount = amount.coerceAtLeast(0)
        if (safeAmount > 0) {
            storage.putInt(KEY_PILOT_XP, getTotalXp() + safeAmount)
        }
        val nextInfo = getPilotLevelInfo()
        return XpGainResult(
            previousLevel = prevInfo.level,
            info = nextInfo,
            leveledUp = nextInfo.level > prevInfo.level,
        )
    }

    fun unlockSkill(skillId: String): Boolean {
        val skill = RpgCatalog.skillById(skillId) ?: return false
        val unlocked = getUnlockedSkillIds()
        if (skill.id in unlocked) return false
        if (skill.prerequisiteId != null && skill.prerequisiteId !in unlocked) return false
        val info = getPilotLevelInfo()
        if (info.skillPointsAvailable <= 0) return false
        if (skill.coinCost > 0 && !spendCoins(skill.coinCost)) return false
        val updated = (unlocked + skill.id).joinToString(",")
        storage.putString(KEY_UNLOCKED_SKILLS, updated)
        return true
    }

    fun getOwnedGearIds(): Set<String> {
        val raw = storage.getString(KEY_OWNED_GEAR, "")
        val parsed = raw.split(",").filter { it.isNotBlank() && RpgCatalog.gearById(it) != null }.toSet()
        return parsed + RpgCatalog.STARTER_GEAR_IDS
    }

    fun getEquippedLoadout(): GearLoadout {
        val owned = getOwnedGearIds()
        val w = storage.getString(KEY_EQUIPPED_WEAPON, RpgCatalog.STARTER_WEAPON_ID)
        val wi = storage.getString(KEY_EQUIPPED_WINGS, RpgCatalog.STARTER_WINGS_ID)
        val c = storage.getString(KEY_EQUIPPED_CORE, RpgCatalog.STARTER_CORE_ID)
        return GearLoadout(
            weaponId = if (w in owned && RpgCatalog.gearById(w)?.slot == GearSlot.WEAPON) w else RpgCatalog.STARTER_WEAPON_ID,
            wingsId = if (wi in owned && RpgCatalog.gearById(wi)?.slot == GearSlot.WINGS) wi else RpgCatalog.STARTER_WINGS_ID,
            coreId = if (c in owned && RpgCatalog.gearById(c)?.slot == GearSlot.CORE) c else RpgCatalog.STARTER_CORE_ID,
        )
    }

    fun grantGear(gearId: String): GearGrantResult? {
        val item = RpgCatalog.gearById(gearId) ?: return null
        val owned = getOwnedGearIds()
        return if (item.id in owned) {
            val salvage = item.rarity.salvageCoins
            addCoins(salvage)
            GearGrantResult(item = item, wasDuplicate = true, salvageCoins = salvage)
        } else {
            val updated = (owned + item.id).joinToString(",")
            storage.putString(KEY_OWNED_GEAR, updated)
            GearGrantResult(item = item, wasDuplicate = false, salvageCoins = 0)
        }
    }

    fun equipGear(gearId: String): Boolean {
        val item = RpgCatalog.gearById(gearId) ?: return false
        if (item.id !in getOwnedGearIds()) return false
        val key = when (item.slot) {
            GearSlot.WEAPON -> KEY_EQUIPPED_WEAPON
            GearSlot.WINGS -> KEY_EQUIPPED_WINGS
            GearSlot.CORE -> KEY_EQUIPPED_CORE
        }
        storage.putString(key, item.id)
        return true
    }

    // ---- Saved & Purchasable Scenery, Endless Records & Achievements ----

    fun getPurchasedSceneryWorlds(): Set<WorldId> {
        val raw = storage.getString(KEY_PURCHASED_SCENERY, "")
        val parsed = raw.split(",")
            .mapNotNull { token -> token.trim().toIntOrNull() }
            .mapNotNull { idx -> WorldId.entries.firstOrNull { it.index == idx } }
            .toSet()
        return parsed + WorldId.DESERT_CANYON
    }

    fun isSceneryOwned(world: WorldId): Boolean =
        world == WorldId.DESERT_CANYON || world in getPurchasedSceneryWorlds() || isWorldUnlocked(world)

    fun buyOrSelectScenery(world: WorldId): Boolean {
        if (isSceneryOwned(world)) {
            storage.putInt(KEY_SELECTED_SCENERY, world.index)
            return true
        }
        val cost = world.sceneryCostCoins
        if (cost > 0 && !spendCoins(cost)) return false
        val updated = (getPurchasedSceneryWorlds() + world).joinToString(",") { it.index.toString() }
        storage.putString(KEY_PURCHASED_SCENERY, updated)
        storage.putInt(KEY_SELECTED_SCENERY, world.index)
        return true
    }

    fun getSelectedScenery(): WorldId {
        val raw = storage.getInt(KEY_SELECTED_SCENERY, WorldId.DESERT_CANYON.index)
        val candidate = WorldId.entries.firstOrNull { it.index == raw } ?: WorldId.DESERT_CANYON
        return if (isSceneryOwned(candidate)) candidate else WorldId.DESERT_CANYON
    }

    fun setSelectedScenery(world: WorldId): Boolean {
        if (!isSceneryOwned(world)) return false
        storage.putInt(KEY_SELECTED_SCENERY, world.index)
        return true
    }

    fun getBestCombo(): Int = storage.getInt(KEY_BEST_COMBO, 0).coerceAtLeast(0)

    fun recordBestCombo(combo: Int) {
        if (combo > getBestCombo()) storage.putInt(KEY_BEST_COMBO, combo)
    }

    fun getBossesDefeated(): Int = storage.getInt(KEY_BOSSES_DEFEATED, 0).coerceAtLeast(0)

    fun addBossDefeated() {
        storage.putInt(KEY_BOSSES_DEFEATED, getBossesDefeated() + 1)
    }

    fun getEndlessBestScore(world: WorldId): Int =
        storage.getInt(endlessScoreKey(world), 0).coerceAtLeast(0)

    fun getEndlessBestSecondsOverall(): Int =
        storage.getInt(KEY_ENDLESS_BEST_SEC, 0).coerceAtLeast(0)

    fun recordEndlessRun(world: WorldId, score: Int, seconds: Int): Boolean {
        val prevBest = getEndlessBestScore(world)
        val isNewBest = score > prevBest
        if (isNewBest) storage.putInt(endlessScoreKey(world), score)
        if (seconds > getEndlessBestSecondsOverall()) {
            storage.putInt(KEY_ENDLESS_BEST_SEC, seconds)
        }
        return isNewBest
    }

    fun getClaimedAchievementIds(): Set<String> {
        val raw = storage.getString(KEY_CLAIMED_ACHIEVEMENTS, "")
        return raw.split(",").filter { it.isNotBlank() && AchievementCatalog.byId(it) != null }.toSet()
    }

    fun evaluateAchievements(): List<AchievementStatus> {
        val up = getUpgrades()
        val maxUp = maxOf(up.armourLevel, up.firepowerLevel, up.boostLevel, up.fireRateLevel, up.handlingLevel)
        val totalUp = up.armourLevel + up.firepowerLevel + up.boostLevel + up.fireRateLevel + up.handlingLevel
        return AchievementCatalog.evaluateAll(
            totalStars = getTotalStars(),
            ownedDroneCount = getOwnedSkinIds().size,
            maxUpgradeLevel = maxUp,
            bestCombo = getBestCombo(),
            bossesDefeated = getBossesDefeated(),
            bestEndlessSeconds = getEndlessBestSecondsOverall(),
            claimedIds = getClaimedAchievementIds(),
            unlockedSkillsCount = getUnlockedSkillIds().size,
            totalUpgradeLevels = totalUp,
        )
    }

    fun claimAchievement(id: String): AchievementDef? {
        val status = evaluateAchievements().firstOrNull { it.def.id == id } ?: return null
        if (!status.canClaim) return null
        val updated = (getClaimedAchievementIds() + id).joinToString(",")
        storage.putString(KEY_CLAIMED_ACHIEVEMENTS, updated)
        addCoins(status.def.rewardCoins)
        addXp(status.def.rewardXp)
        return status.def
    }

    // ---- Ace Hardcore, Mission Ranks & Boss Rush Persistence ----

    fun isAceModeEnabled(): Boolean = storage.getBoolean(KEY_ACE_MODE, false)

    fun setAceModeEnabled(enabled: Boolean) {
        storage.putBoolean(KEY_ACE_MODE, enabled)
    }

    fun getBestRank(levelNumber: Int): MissionRank? =
        MissionRank.fromOrdinalScore(storage.getInt(rankKey(levelNumber), 0))

    fun isAceCleared(levelNumber: Int): Boolean =
        storage.getBoolean(aceClearKey(levelNumber), false)

    fun recordRankAndAce(levelNumber: Int, rank: MissionRank, isAce: Boolean) {
        val prev = getBestRank(levelNumber)
        if (prev == null || rank.ordinalScore > prev.ordinalScore) {
            storage.putInt(rankKey(levelNumber), rank.ordinalScore)
        }
        if (isAce) {
            storage.putBoolean(aceClearKey(levelNumber), true)
        }
    }

    fun getBossRushBestStage(): Int = storage.getInt(KEY_BOSS_RUSH_STAGE, 0).coerceIn(0, 5)

    fun getBossRushBestSeconds(): Int = storage.getInt(KEY_BOSS_RUSH_BEST_SEC, 0).coerceAtLeast(0)

    fun recordBossRushRun(stageReached: Int, completedAll: Boolean, seconds: Int): Boolean {
        val clamped = stageReached.coerceIn(0, 5)
        if (clamped > getBossRushBestStage()) {
            storage.putInt(KEY_BOSS_RUSH_STAGE, clamped)
        }
        if (!completedAll) return false
        val prevSec = getBossRushBestSeconds()
        val isNewBest = prevSec == 0 || seconds < prevSec
        if (isNewBest && seconds > 0) {
            storage.putInt(KEY_BOSS_RUSH_BEST_SEC, seconds)
        }
        return isNewBest
    }

    fun snapshot(dateKey: Int = LevelCatalog.todayDateKey()): ProgressSnapshot {
        val total = getTotalStars()
        val unlockedWorlds = WorldId.entries.filter { total >= it.starsRequired }.toSet()
        val list = LevelCatalog.ALL_LEVELS.map { cfg ->
            LevelRecord(
                levelNumber = cfg.number,
                bestStars = getBestStars(cfg.number),
                bestScore = getBestScore(cfg.number),
                isUnlocked = cfg.world in unlockedWorlds && cfg.number <= getHighestUnlockedInWorld(cfg.world),
            )
        }
        val skills = getUnlockedSkillIds()
        val achievementList = evaluateAchievements()
        val endlessMap = WorldId.entries.associateWith { getEndlessBestScore(it) }
        val rankMap = mutableMapOf<Int, MissionRank>()
        val aceSet = mutableSetOf<Int>()
        for (i in 1..LevelCatalog.TOTAL_LEVELS) {
            getBestRank(i)?.let { rankMap[i] = it }
            if (isAceCleared(i)) aceSet.add(i)
        }
        return ProgressSnapshot(
            records = list,
            totalStars = total,
            maxStars = LevelCatalog.TOTAL_LEVELS * 3,
            coins = getCoins(),
            upgrades = getUpgrades(),
            ownedSkinIds = getOwnedSkinIds(),
            selectedSkinId = getSelectedSkinId(),
            unlockedWorlds = unlockedWorlds,
            dailyDateKey = dateKey,
            dailyCompletedToday = isDailyCompletedToday(dateKey),
            tutorialCompleted = isTutorialCompleted(),
            settings = getSettings(),
            pilotLevelInfo = RpgCatalog.computePilotLevel(getTotalXp(), skills.size),
            unlockedSkillIds = skills,
            ownedGearIds = getOwnedGearIds(),
            equippedLoadout = getEquippedLoadout(),
            selectedScenery = getSelectedScenery(),
            achievements = achievementList,
            claimableAchievementsCount = achievementList.count { it.canClaim },
            endlessBestScores = endlessMap,
            endlessBestSeconds = getEndlessBestSecondsOverall(),
            aceModeEnabled = isAceModeEnabled(),
            bestRanks = rankMap,
            aceClearedLevels = aceSet,
            bossRushBestStage = getBossRushBestStage(),
            bossRushBestSeconds = getBossRushBestSeconds(),
            dailyStreakDays = getDailyStreakDays(),
            ownedSceneryWorlds = WorldId.entries.filter { isSceneryOwned(it) }.toSet(),
        )
    }

    companion object {
        const val COINS_PER_NEW_STAR = 50
        const val COMPLETION_BASE_COINS = 25
        const val DAILY_CHALLENGE_REWARD_COINS = 250
        const val DEFAULT_SKIN_ID = "vanguard"

        private const val KEY_COINS = "coins_balance"
        private const val KEY_DAILY_CLAIMED_DATE = "daily_last_claimed_date"
        private const val KEY_OWNED_SKINS = "owned_drone_skins"
        private const val KEY_SELECTED_SKIN = "selected_drone_skin"
        private const val KEY_SFX_ENABLED = "setting_sfx_enabled"
        private const val KEY_MUSIC_ENABLED = "setting_music_enabled"
        private const val KEY_VIBRATION_ENABLED = "setting_vibration_enabled"
        private const val KEY_STEERING_SENSITIVITY = "setting_steering_sensitivity"
        private const val KEY_TUTORIAL_DONE = "tutorial_completed"
        private const val KEY_PILOT_XP = "rpg_pilot_xp"
        private const val KEY_UNLOCKED_SKILLS = "rpg_unlocked_skills"
        private const val KEY_OWNED_GEAR = "rpg_owned_gear"
        private const val KEY_EQUIPPED_WEAPON = "rpg_equipped_weapon"
        private const val KEY_EQUIPPED_WINGS = "rpg_equipped_wings"
        private const val KEY_EQUIPPED_CORE = "rpg_equipped_core"
        private const val KEY_SELECTED_SCENERY = "selected_menu_scenery"
        private const val KEY_PURCHASED_SCENERY = "purchased_scenery_worlds"
        private const val KEY_BEST_COMBO = "ach_best_combo"
        private const val KEY_BOSSES_DEFEATED = "ach_bosses_defeated"
        private const val KEY_ENDLESS_BEST_SEC = "endless_best_seconds"
        private const val KEY_CLAIMED_ACHIEVEMENTS = "ach_claimed_ids"
        private const val KEY_ACE_MODE = "pref_ace_mode_enabled"
        private const val KEY_BOSS_RUSH_STAGE = "boss_rush_best_stage"
        private const val KEY_BOSS_RUSH_BEST_SEC = "boss_rush_best_seconds"
        private const val KEY_DAILY_STREAK_DAYS = "daily_streak_days"
        private const val KEY_CONTROL_MODE = "setting_control_mode"
        private const val KEY_CAMERA_MODE = "setting_camera_mode"
        private const val KEY_GRAPHICS_QUALITY = "setting_graphics_quality"
        private const val KEY_DYNAMIC_FOG = "setting_dynamic_fog"

        private fun starsKey(level: Int) = "level_${level}_stars"
        private fun scoreKey(level: Int) = "level_${level}_best_score"
        private fun rankKey(level: Int) = "level_${level}_best_rank"
        private fun aceClearKey(level: Int) = "level_${level}_ace_cleared"
        private fun worldUnlockedKey(world: WorldId) = "world_${world.index}_unlocked_level"
        private fun endlessScoreKey(world: WorldId) = "endless_best_score_${world.index}"
        private fun timeTrialBestKey(world: WorldId) = "time_trial_best_sec_${world.index}"
    }
}
