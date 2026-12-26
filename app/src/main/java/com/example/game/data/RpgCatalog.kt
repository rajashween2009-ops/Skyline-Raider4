package com.example.game.data

import com.example.game.assets.WorldId

enum class SkillBranch(val label: String) {
    STRIKER("Striker"),
    GUARDIAN("Guardian"),
    ACE("Ace"),
}

enum class SkillStatType {
    RAPID_LEGACY,
    CORE_LEGACY,
    BOUNTY_LEGACY,
    FRAME_LEGACY,
    NANO_LEGACY,
    SHIELD_LEGACY,
    AFTERBURNER_LEGACY,
    VENT_LEGACY,
    MAGNET_LEGACY,
    DAMAGE,
    FIRE_RATE,
    BOUNTY,
    MAX_HP,
    HP_REGEN,
    DAMAGE_RESIST,
    BOOST_DUR,
    BOOST_CD,
    AGILITY,
    LOCK_ASSIST,
}

data class SkillNode(
    val id: String,
    val branch: SkillBranch,
    val tier: Int, // 1..70 per branch (210 skills total)
    val name: String,
    val effectText: String,
    val prerequisiteId: String? = null,
    val coinCost: Int = 0,
    val statType: SkillStatType = SkillStatType.DAMAGE,
    val statValue: Float = 0f,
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
    const val MAX_PILOT_LEVEL = 250
    const val SKILLS_PER_BRANCH = 70 // 3 * 70 = 210 distinct skills

    /**
     * Level-scaled coin cost for a skill tier:
     * T1–T3 core skills cost 0 coins (1 SP each); T4–T70 escalate steeply up to 750,000 coins.
     */
    fun skillCoinCostForTier(tier: Int): Int {
        if (tier <= 3) return 0
        val step = tier - 3 // 1..67
        return ((2_000 + step * step * 140 + step * 1_650) / 500) * 500
    }

    private val STRIKER_PREFIXES = listOf(
        "Solar", "Plasma", "Hyper", "Ion", "Vortex", "Thermal", "Pulse", "Nova", "Fusion", "Apex",
        "Crimson", "Radiant", "Photon", "Arc", "Comet", "Rail", "Vector", "Volt", "Meteor", "Blaze",
        "Titan", "Omega", "Quantum", "Nitro", "Stellar", "Fury", "Magnetar", "Pulsefire", "Obsidian", "Zenith",
    )
    private val STRIKER_NOUNS = listOf(
        "Salvo", "Lance", "Core", "Bolts", "Barrage", "Breaker", "Focus", "Edge", "Trigger", "Payload",
        "Array", "Driver", "Capacitor", "Overload", "Cannon", "Striker", "Coil", "Shredder", "Ignitor", "Chamber",
    )

    private val GUARDIAN_PREFIXES = listOf(
        "Alloy", "Titanium", "Carbon", "Aegis", "Bastion", "Crystal", "Kinetic", "Fortress", "Reactive", "Sentinel",
        "Nano", "Diamond", "Ceramic", "Ironclad", "Reflective", "Shielded", "Hardened", "Bulwark", "Adamant", "Steel",
        "Prism", "Obsidian", "Magnetic", "Gilded", "Vanguard", "Stalwart", "Phoenix", "Horizon", "Citadel", "Immortal",
    )
    private val GUARDIAN_NOUNS = listOf(
        "Hull", "Plate", "Weave", "Frame", "Barrier", "Shell", "Mesh", "Matrix", "Buffer", "Core",
        "Suture", "Carapace", "Deflector", "Bulkhead", "Patcher", "Mantle", "Ribs", "Aegis", "Reinforce", "Skin",
    )

    private val ACE_PREFIXES = listOf(
        "Glide", "Aero", "Drift", "Mach", "Turbo", "Jet", "Sky", "Sonic", "Falcon", "Tempest",
        "Stratos", "Cyclone", "Zephyr", "Slipstream", "Vector", "Thrust", "Flash", "Mirage", "Kestrel", "Valkyrie",
        "Comet", "Nebula", "Rift", "Gale", "Hawk", "Swift", "Pulse", "Apex", "Astro", "Hyper",
    )
    private val ACE_NOUNS = listOf(
        "Vanes", "Thruster", "Fins", "Intake", "Nozzle", "Rudder", "Sweeps", "Trim", "Turbine", "Booster",
        "Roll", "Gyro", "Bank", "Vent", "Stabilizer", "Spoiler", "Track", "Aileron", "Sight", "Vector",
    )

    val SKILL_TREE: List<SkillNode> = buildSkillTree()

    private val SKILL_BY_ID: Map<String, SkillNode> = SKILL_TREE.associateBy { it.id }

    private fun buildSkillTree(): List<SkillNode> {
        val list = ArrayList<SkillNode>(SKILLS_PER_BRANCH * 3)

        // Core Tier 1–3 starter skills (free in coins, 1 SP each, preserves starter balance & tests)
        list.add(SkillNode("striker_rapid", SkillBranch.STRIKER, 1, "Rapid Bolts", "+15% fire rate", null, 0, SkillStatType.RAPID_LEGACY, 0.15f))
        list.add(SkillNode("striker_core", SkillBranch.STRIKER, 2, "Overcharge", "+22% bolt damage", "striker_rapid", 0, SkillStatType.CORE_LEGACY, 0.22f))
        list.add(SkillNode("striker_bounty", SkillBranch.STRIKER, 3, "Bounty Hunter", "+25% coins & XP", "striker_core", 0, SkillStatType.BOUNTY_LEGACY, 0.25f))

        list.add(SkillNode("guard_frame", SkillBranch.GUARDIAN, 1, "Alloy Frame", "+25 max hull HP", null, 0, SkillStatType.FRAME_LEGACY, 25f))
        list.add(SkillNode("guard_nano", SkillBranch.GUARDIAN, 2, "Nano Repair", "Slowly repairs hull", "guard_frame", 0, SkillStatType.NANO_LEGACY, 2.2f))
        list.add(SkillNode("guard_shield", SkillBranch.GUARDIAN, 3, "Shield Buffer", "-18% damage taken", "guard_nano", 0, SkillStatType.SHIELD_LEGACY, 0.18f))

        list.add(SkillNode("ace_afterburner", SkillBranch.ACE, 1, "Afterburner", "+25% boost duration", null, 0, SkillStatType.AFTERBURNER_LEGACY, 0.25f))
        list.add(SkillNode("ace_vent", SkillBranch.ACE, 2, "Quick Vent", "-22% boost cooldown", "ace_afterburner", 0, SkillStatType.VENT_LEGACY, 0.22f))
        list.add(SkillNode("ace_magnet", SkillBranch.ACE, 3, "Smart Lock", "Wider lock & sharper turn", "ace_vent", 0, SkillStatType.MAGNET_LEGACY, 0.045f))

        // Build Tiers 4..70 for each branch (67 * 3 = 201 additional skills -> 210 total!)
        var prevStriker = "striker_bounty"
        var prevGuardian = "guard_shield"
        var prevAce = "ace_magnet"

        for (tier in 4..SKILLS_PER_BRANCH) {
            val idx = tier - 4
            val cost = skillCoinCostForTier(tier)
            val tierScale = 1 + (tier / 12)

            // Striker skill
            val sId = "striker_t$tier"
            val sName = "${STRIKER_PREFIXES[idx % STRIKER_PREFIXES.size]} ${STRIKER_NOUNS[(idx * 3 + tier / 7) % STRIKER_NOUNS.size]}"
            val (sType, sVal, sEffect) = when (idx % 3) {
                0 -> Triple(SkillStatType.DAMAGE, (2 + tierScale).toFloat(), "+${2 + tierScale} bolt DMG")
                1 -> Triple(SkillStatType.FIRE_RATE, 0.012f, "+1.2% fire rate")
                else -> Triple(SkillStatType.BOUNTY, 0.04f, "+4% coins & XP")
            }
            list.add(SkillNode(sId, SkillBranch.STRIKER, tier, sName, sEffect, prevStriker, cost, sType, sVal))
            prevStriker = sId

            // Guardian skill
            val gId = "guard_t$tier"
            val gName = "${GUARDIAN_PREFIXES[idx % GUARDIAN_PREFIXES.size]} ${GUARDIAN_NOUNS[(idx * 3 + tier / 7) % GUARDIAN_NOUNS.size]}"
            val (gType, gVal, gEffect) = when (idx % 3) {
                0 -> Triple(SkillStatType.MAX_HP, (10 + tierScale * 4).toFloat(), "+${10 + tierScale * 4} max hull HP")
                1 -> Triple(SkillStatType.HP_REGEN, 0.25f, "+0.25 HP/s repair")
                else -> Triple(SkillStatType.DAMAGE_RESIST, 0.008f, "-0.8% dmg taken")
            }
            list.add(SkillNode(gId, SkillBranch.GUARDIAN, tier, gName, gEffect, prevGuardian, cost, gType, gVal))
            prevGuardian = gId

            // Ace skill
            val aId = "ace_t$tier"
            val aName = "${ACE_PREFIXES[idx % ACE_PREFIXES.size]} ${ACE_NOUNS[(idx * 3 + tier / 7) % ACE_NOUNS.size]}"
            val (aType, aVal, aEffect) = when (idx % 4) {
                0 -> Triple(SkillStatType.BOOST_DUR, 0.12f, "+0.12s boost dur")
                1 -> Triple(SkillStatType.BOOST_CD, 0.01f, "-1% boost cooldown")
                2 -> Triple(SkillStatType.AGILITY, 0.015f, "+1.5% turn agility")
                else -> Triple(SkillStatType.LOCK_ASSIST, 0.002f, "Wider auto-lock")
            }
            list.add(SkillNode(aId, SkillBranch.ACE, tier, aName, aEffect, prevAce, cost, aType, aVal))
            prevAce = aId
        }

        return list
    }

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

    fun skillById(id: String): SkillNode? = SKILL_BY_ID[id]

    fun gearById(id: String): GearItem? = ALL_GEAR.firstOrNull { it.id == id }

    fun gearForSlot(slot: GearSlot): List<GearItem> = ALL_GEAR.filter { it.slot == slot }

    fun xpRequiredForLevel(level: Int): Int = 200 + (level.coerceAtLeast(1) - 1) * 140

    fun computePilotLevel(totalXp: Int, unlockedSkillCount: Int): PilotLevelInfo {
        var remaining = totalXp.coerceAtLeast(0)
        var lvl = 1
        while (remaining >= xpRequiredForLevel(lvl) && lvl < MAX_PILOT_LEVEL) {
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

        // Apply starter T1–T3 skills first so percentage multipliers stay predictable
        if ("striker_rapid" in unlockedSkillIds) fireScale *= 0.85f
        if ("striker_core" in unlockedSkillIds) damage = (damage * 1.22f).toInt()
        if ("striker_bounty" in unlockedSkillIds) {
            xpMult += 0.25f
            coinMult += 0.25f
        }
        if ("guard_frame" in unlockedSkillIds) maxHp += 25
        if ("guard_nano" in unlockedSkillIds) regen += 2.2f
        if ("guard_shield" in unlockedSkillIds) {
            dmgTakenScale *= 0.82f
            graceBonus += 0.22f
        }
        if ("ace_afterburner" in unlockedSkillIds) boostDur *= 1.25f
        if ("ace_vent" in unlockedSkillIds) boostCd *= 0.78f
        if ("ace_magnet" in unlockedSkillIds) {
            lockBonus += 0.045f
            agility *= 1.22f
        }

        // Apply T4–T70 tiered skill bonuses
        for (id in unlockedSkillIds) {
            val node = SKILL_BY_ID[id] ?: continue
            when (node.statType) {
                SkillStatType.DAMAGE -> damage += node.statValue.toInt()
                SkillStatType.FIRE_RATE -> fireScale *= (1f - node.statValue)
                SkillStatType.BOUNTY -> {
                    xpMult += node.statValue
                    coinMult += node.statValue
                }
                SkillStatType.MAX_HP -> maxHp += node.statValue.toInt()
                SkillStatType.HP_REGEN -> regen += node.statValue
                SkillStatType.DAMAGE_RESIST -> dmgTakenScale *= (1f - node.statValue)
                SkillStatType.BOOST_DUR -> boostDur += node.statValue
                SkillStatType.BOOST_CD -> boostCd *= (1f - node.statValue)
                SkillStatType.AGILITY -> agility += node.statValue
                SkillStatType.LOCK_ASSIST -> lockBonus += node.statValue
                else -> Unit // Legacy T1–T3 already applied above
            }
        }

        return EffectiveDroneStats(
            maxHp = maxHp.coerceIn(100, 2500),
            boltDamage = damage.coerceIn(12, 320),
            fireIntervalScale = fireScale.coerceIn(0.28f, 1.1f),
            boostDuration = boostDur.coerceIn(2.0f, 14.0f),
            boostCooldown = boostCd.coerceIn(1.4f, 6.5f),
            hpRegenPerSec = regen.coerceIn(0f, 25f),
            damageTakenScale = dmgTakenScale.coerceIn(0.35f, 1.0f),
            damageGraceBonus = graceBonus.coerceIn(0f, 0.85f),
            lockAssistBonus = lockBonus.coerceIn(0f, 0.14f),
            agilityScale = agility.coerceIn(0.9f, 2.5f),
            xpMultiplier = xpMult.coerceIn(1f, 5.0f),
            coinMultiplier = coinMult.coerceIn(1f, 5.0f),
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
