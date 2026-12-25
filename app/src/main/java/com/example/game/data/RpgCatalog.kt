package com.example.game.data

import com.example.game.assets.WorldId

enum class SkillBranch(val label: String) {
    STRIKER("Striker"),
    GUARDIAN("Guardian"),
    ACE("Ace"),
}

data class SkillNode(
    val id: String,
    val branch: SkillBranch,
    val tier: Int, // 1..3
    val name: String,
    val effectText: String,
    val prerequisiteId: String? = null,
)

enum class GearSlot(val label: String) {
    WEAPON("Weapon"),
    WINGS("Wings"),
    CORE("Core"),
}

enum class GearRarity(val label: String, val salvageCoins: Int) {
    COMMON("Common", 35),
    RARE("Rare", 85),
    EPIC("Epic", 175),
}

data class GearItem(
    val id: String,
    val slot: GearSlot,
    val rarity: GearRarity,
    val name: String,
    val statLine: String,
    val damageBonus: Int = 0,
    val fireRateScale: Float = 1f,
    val maxHpBonus: Int = 0,
    val boostDurationBonus: Float = 0f,
    val boostCooldownScale: Float = 1f,
    val xpBonusPct: Float = 0f,
    val coinBonusPct: Float = 0f,
)

data class GearLoadout(
    val weaponId: String = RpgCatalog.STARTER_WEAPON_ID,
    val wingsId: String = RpgCatalog.STARTER_WINGS_ID,
    val coreId: String = RpgCatalog.STARTER_CORE_ID,
) {
    fun idFor(slot: GearSlot): String = when (slot) {
        GearSlot.WEAPON -> weaponId
        GearSlot.WINGS -> wingsId
        GearSlot.CORE -> coreId
    }
}

/**
 * Combined combat & progression stats feeding GameEngine from existing upgrades + RPG skills + gear.
 */
data class EffectiveDroneStats(
    val maxHp: Int = 100,
    val boltDamage: Int = 12,
    val fireIntervalScale: Float = 1f,
    val boostDuration: Float = 2.4f,
    val boostCooldown: Float = 6.0f,
    val hpRegenPerSec: Float = 0f,
    val damageTakenScale: Float = 1f,
    val damageGraceBonus: Float = 0f,
    val lockAssistBonus: Float = 0f,
    val agilityScale: Float = 1f,
    val xpMultiplier: Float = 1f,
    val coinMultiplier: Float = 1f,
)

data class PilotLevelInfo(
    val level: Int,
    val totalXp: Int,
    val xpIntoLevel: Int,
    val xpForNextLevel: Int,
    val skillPointsAvailable: Int,
) {
    val fraction: Float
        get() = (xpIntoLevel.toFloat() / xpForNextLevel.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class StoryBriefing(
    val levelNumber: Int,
    val chapterTitle: String,
    val codename: String,
    val brief: String,
    val bonusXp: Int,
    val lootHint: String,
)

object RpgCatalog {
    const val STARTER_WEAPON_ID = "wpn_pulse"
    const val STARTER_WINGS_ID = "wing_scout"
    const val STARTER_CORE_ID = "core_basic"

    val SKILL_TREE: List<SkillNode> = listOf(
        // Striker (Offense)
        SkillNode("striker_rapid", SkillBranch.STRIKER, 1, "Rapid Bolts", "+15% fire rate"),
        SkillNode("striker_core", SkillBranch.STRIKER, 2, "Overcharge", "+22% bolt damage", "striker_rapid"),
        SkillNode("striker_bounty", SkillBranch.STRIKER, 3, "Bounty Hunter", "+25% coins & XP", "striker_core"),
        // Guardian (Defense)
        SkillNode("guard_frame", SkillBranch.GUARDIAN, 1, "Alloy Frame", "+25 max hull HP"),
        SkillNode("guard_nano", SkillBranch.GUARDIAN, 2, "Nano Repair", "Slowly repairs hull", "guard_frame"),
        SkillNode("guard_shield", SkillBranch.GUARDIAN, 3, "Shield Buffer", "-18% damage taken", "guard_nano"),
        // Ace (Flight / Boost)
        SkillNode("ace_afterburner", SkillBranch.ACE, 1, "Afterburner", "+25% boost duration"),
        SkillNode("ace_vent", SkillBranch.ACE, 2, "Quick Vent", "-22% boost cooldown", "ace_afterburner"),
        SkillNode("ace_magnet", SkillBranch.ACE, 3, "Smart Lock", "Wider lock & sharper turn", "ace_vent"),
    )

    val ALL_GEAR: List<GearItem> = listOf(
        // Weapons
        GearItem(STARTER_WEAPON_ID, GearSlot.WEAPON, GearRarity.COMMON, "Pulse Twin-Guns", "Standard blasters"),
        GearItem("wpn_repeater", GearSlot.WEAPON, GearRarity.COMMON, "Twin Repeater", "+3 DMG  ·  +12% ROF", damageBonus = 3, fireRateScale = 0.89f),
        GearItem("wpn_rail", GearSlot.WEAPON, GearRarity.RARE, "Rail Lance", "+7 DMG  ·  Piercing punch", damageBonus = 7, fireRateScale = 0.96f),
        GearItem("wpn_plasma", GearSlot.WEAPON, GearRarity.RARE, "Plasma Scatter", "+5 DMG  ·  +20% ROF", damageBonus = 5, fireRateScale = 0.83f),
        GearItem("wpn_sunfire", GearSlot.WEAPON, GearRarity.EPIC, "Sunfire Nova", "+11 DMG  ·  +18% ROF", damageBonus = 11, fireRateScale = 0.85f),
        // Wings
        GearItem(STARTER_WINGS_ID, GearSlot.WINGS, GearRarity.COMMON, "Scout Fins", "Balanced airframe"),
        GearItem("wing_glider", GearSlot.WINGS, GearRarity.COMMON, "Glider Vanes", "+0.4s Boost  ·  -6% CD", boostDurationBonus = 0.4f, boostCooldownScale = 0.94f),
        GearItem("wing_viper", GearSlot.WINGS, GearRarity.RARE, "Viper Sweeps", "+0.7s Boost  ·  -12% CD", boostDurationBonus = 0.7f, boostCooldownScale = 0.88f),
        GearItem("wing_storm", GearSlot.WINGS, GearRarity.EPIC, "Stormfoil", "+1.1s Boost  ·  -20% CD", boostDurationBonus = 1.1f, boostCooldownScale = 0.80f),
        // Cores
        GearItem(STARTER_CORE_ID, GearSlot.CORE, GearRarity.COMMON, "Basic Cell", "Standard reactor"),
        GearItem("core_cap", GearSlot.CORE, GearRarity.COMMON, "Capacitor Core", "+20 HP  ·  +10% XP", maxHpBonus = 20, xpBonusPct = 0.10f),
        GearItem("core_titan", GearSlot.CORE, GearRarity.RARE, "Titan Reactor", "+45 HP  ·  +15% Coins", maxHpBonus = 45, coinBonusPct = 0.15f),
        GearItem("core_phoenix", GearSlot.CORE, GearRarity.EPIC, "Phoenix Matrix", "+70 HP  ·  +20% XP/Coins", maxHpBonus = 70, xpBonusPct = 0.20f, coinBonusPct = 0.20f),
    )

    val STARTER_GEAR_IDS: Set<String> = setOf(STARTER_WEAPON_ID, STARTER_WINGS_ID, STARTER_CORE_ID)

    fun skillById(id: String): SkillNode? = SKILL_TREE.firstOrNull { it.id == id }

    fun gearById(id: String): GearItem? = ALL_GEAR.firstOrNull { it.id == id }

    fun gearForSlot(slot: GearSlot): List<GearItem> = ALL_GEAR.filter { it.slot == slot }

    fun xpRequiredForLevel(level: Int): Int = 200 + (level.coerceAtLeast(1) - 1) * 140

    fun computePilotLevel(totalXp: Int, unlockedSkillCount: Int): PilotLevelInfo {
        var remaining = totalXp.coerceAtLeast(0)
        var lvl = 1
        while (remaining >= xpRequiredForLevel(lvl) && lvl < 50) {
            remaining -= xpRequiredForLevel(lvl)
            lvl++
        }
        val earnedPoints = lvl - 1
        return PilotLevelInfo(
            level = lvl,
            totalXp = totalXp.coerceAtLeast(0),
            xpIntoLevel = remaining,
            xpForNextLevel = xpRequiredForLevel(lvl),
            skillPointsAvailable = (earnedPoints - unlockedSkillCount).coerceAtLeast(0),
        )
    }

    fun computeEffectiveStats(
        upgrades: DroneUpgrades,
        unlockedSkillIds: Set<String>,
        loadout: GearLoadout,
        droneSkin: com.example.game.assets.DroneSkin = com.example.game.assets.DroneSkinCatalog.getById("vanguard"),
    ): EffectiveDroneStats {
        val weapon = gearById(loadout.weaponId) ?: gearById(STARTER_WEAPON_ID)!!
        val wings = gearById(loadout.wingsId) ?: gearById(STARTER_WINGS_ID)!!
        val core = gearById(loadout.coreId) ?: gearById(STARTER_CORE_ID)!!

        var maxHp = upgrades.maxHp + core.maxHpBonus + droneSkin.hpBonus
        var damage = upgrades.boltDamage + weapon.damageBonus + droneSkin.damageBonus
        var fireScale = upgrades.fireIntervalScale * weapon.fireRateScale * droneSkin.fireIntervalScale
        var boostDur = upgrades.boostDuration + wings.boostDurationBonus + droneSkin.boostDurationBonus
        var boostCd = upgrades.boostCooldown * wings.boostCooldownScale
        var regen = 0f
        var dmgTakenScale = 1f
        var graceBonus = 0f
        var lockBonus = 0f
        var agility = upgrades.agilityScale * droneSkin.agilityScale
        var xpMult = 1f + core.xpBonusPct
        var coinMult = 1f + core.coinBonusPct

        if ("striker_rapid" in unlockedSkillIds) fireScale *= 0.85f
        if ("striker_core" in unlockedSkillIds) damage = (damage * 1.22f).toInt()
        if ("striker_bounty" in unlockedSkillIds) {
            xpMult += 0.25f
            coinMult += 0.25f
        }
        if ("guard_frame" in unlockedSkillIds) maxHp += 25
        if ("guard_nano" in unlockedSkillIds) regen += 2.2f
        if ("guard_shield" in unlockedSkillIds) {
            dmgTakenScale = 0.82f
            graceBonus = 0.22f
        }
        if ("ace_afterburner" in unlockedSkillIds) boostDur *= 1.25f
        if ("ace_vent" in unlockedSkillIds) boostCd *= 0.78f
        if ("ace_magnet" in unlockedSkillIds) {
            lockBonus = 0.045f
            agility *= 1.22f
        }

        return EffectiveDroneStats(
            maxHp = maxHp.coerceAtLeast(100),
            boltDamage = damage.coerceAtLeast(12),
            fireIntervalScale = fireScale.coerceIn(0.42f, 1.1f),
            boostDuration = boostDur.coerceIn(2.0f, 9.5f),
            boostCooldown = boostCd.coerceIn(2.0f, 6.5f),
            hpRegenPerSec = regen,
            damageTakenScale = dmgTakenScale,
            damageGraceBonus = graceBonus,
            lockAssistBonus = lockBonus,
            agilityScale = agility.coerceIn(0.9f, 2.0f),
            xpMultiplier = xpMult,
            coinMultiplier = coinMult,
        )
    }

    /**
     * Picks a loot drop weighted by world progression & boss flag. Non-starter items only.
     */
    fun pickDropGear(world: WorldId, isBoss: Boolean, roll: Float): GearItem {
        val r = roll.coerceIn(0f, 0.9999f)
        val desiredRarity = when {
            isBoss && r > 0.45f -> GearRarity.EPIC
            isBoss -> GearRarity.RARE
            world == WorldId.SPACE && r > 0.58f -> GearRarity.EPIC
            (world == WorldId.SNOWY_MOUNTAINS || world == WorldId.ROADWAYS) && r > 0.72f -> GearRarity.EPIC
            world != WorldId.DESERT_CANYON && r > 0.50f -> GearRarity.RARE
            r > 0.84f -> GearRarity.RARE
            else -> GearRarity.COMMON
        }
        val pool = ALL_GEAR.filter { it.id !in STARTER_GEAR_IDS && it.rarity == desiredRarity }
        val fallback = ALL_GEAR.filter { it.id !in STARTER_GEAR_IDS }
        val chosen = if (pool.isNotEmpty()) pool else fallback
        val idx = ((r * 100f).toInt().coerceAtLeast(0)) % chosen.size
        return chosen[idx]
    }

    fun storyBriefingFor(levelNumber: Int): StoryBriefing {
        val cfg = LevelCatalog.getLevel(levelNumber)
        val chapter = when (cfg.world) {
            WorldId.DESERT_CANYON -> "Ch. 1 · Sunbleached Outpost"
            WorldId.NEON_CITY -> "Ch. 2 · Midnight Overdrive"
            WorldId.SNOWY_MOUNTAINS -> "Ch. 3 · Snow Land Citadel"
            WorldId.ROADWAYS -> "Ch. 4 · Grand Sky Roadways"
            WorldId.SPACE -> "Ch. 5 · Deep Space Frontier"
        }
        val brief = when {
            cfg.hasMiniBoss -> "Command alert: ${cfg.bossName} blocks the corridor. Break its volley and clear the sector!"
            cfg.isBreather -> "Supply run through calm skies. Grab bonus coins, XP, and salvage gear before the next push."
            cfg.world == WorldId.SPACE && cfg.enableInterceptors -> "Alien saucers and raiders sweep past the craters. Dodge their beams and clear orbit!"
            cfg.world == WorldId.SPACE -> "Navigate lunar craters, drifting UFOs, and monolith spires across the cosmic frontier."
            cfg.world == WorldId.ROADWAYS -> "Fly low above bustling highways and iconic world wonders. Watch the traffic below!"
            cfg.enableInterceptors -> "Fast interceptors are overtaking from behind. Watch your flanks and bank sharply!"
            cfg.enableTurrets -> "Ground turrets have locked onto the flight path. Weave wide and clear their firing arcs."
            cfg.enableMovingObstacles -> "Patrol barriers now slide across the lane. Drift early and use boost to punch through."
            cfg.worldLevelNumber == 1 -> "Launch out of base camp, master your chase rig, and intercept the first scout patrol."
            else -> "Enemy drones are circling ahead. Stay sharp, chain combos, and bring back fresh salvage."
        }
        val lootHint = when {
            cfg.hasMiniBoss -> "High chance: Rare / Epic Part"
            cfg.world == WorldId.SPACE -> "Drops: Epic Space Parts"
            cfg.world == WorldId.ROADWAYS || cfg.world == WorldId.SNOWY_MOUNTAINS -> "Drops: Rare / Epic Parts"
            cfg.world == WorldId.NEON_CITY -> "Drops: Common / Rare Parts"
            else -> "Drops: Starter Parts & XP"
        }
        val bonusXp = 90 + cfg.number * 18 + if (cfg.hasMiniBoss) 180 else 0
        return StoryBriefing(
            levelNumber = cfg.number,
            chapterTitle = chapter,
            codename = cfg.title,
            brief = brief,
            bonusXp = bonusXp,
            lootHint = lootHint,
        )
    }
}
