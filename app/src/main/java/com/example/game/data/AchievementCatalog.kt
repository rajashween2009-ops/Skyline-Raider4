package com.example.game.data

enum class AchievementCategory(val label: String) {
    STARS("Stars"),
    COMBOS("Combos"),
    BOSSES("Bosses"),
    ENDLESS("Endless"),
    SKILLS("Skills"),
    ENGINEERING("Upgrades"),
}

/**
 * Offline pilot achievements granting bonus coins and XP once their milestones are met.
 * Contains 300 escalating achievements across 6 tracks — each step harder than the last.
 */
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val rewardXp: Int,
    val target: Int,
    val category: AchievementCategory = AchievementCategory.STARS,
)

data class AchievementStatus(
    val def: AchievementDef,
    val current: Int,
    val claimed: Boolean,
) {
    val unlocked: Boolean get() = current >= def.target
    val canClaim: Boolean get() = unlocked && !claimed
    val fraction: Float get() = (current.toFloat() / def.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

object AchievementCatalog {
    val ALL: List<AchievementDef> = buildAll()

    private val BY_ID: Map<String, AchievementDef> = ALL.associateBy { it.id }

    private fun buildAll(): List<AchievementDef> {
        val list = ArrayList<AchievementDef>(300)

        // Core legacy IDs preserved for backward compatibility & existing save data/tests
        list.add(AchievementDef("first_clear", "First Sortie", "Earn your first mission star", 500, 80, 1, AchievementCategory.STARS))
        list.add(AchievementDef("neon_unlock", "City Raider", "Earn 12 stars (Neon City)", 2_500, 150, 12, AchievementCategory.STARS))
        list.add(AchievementDef("snow_unlock", "Frost Pilot", "Earn 28 stars (Snow Land)", 6_000, 220, 28, AchievementCategory.STARS))
        list.add(AchievementDef("space_unlock", "Star Captain", "Earn 60 stars (Deep Space)", 15_000, 350, 60, AchievementCategory.STARS))
        list.add(AchievementDef("combo_king", "Combo Ace", "Reach a 5x kill combo", 1_500, 120, 5, AchievementCategory.COMBOS))
        list.add(AchievementDef("boss_slayer", "Boss Hunter", "Defeat a sector boss", 3_000, 180, 1, AchievementCategory.BOSSES))
        list.add(AchievementDef("drone_3", "Squad Leader", "Own 3 different drones", 10_000, 250, 3, AchievementCategory.ENGINEERING))
        list.add(AchievementDef("drone_all", "Full Hangar", "Collect all 6 drones", 120_000, 1_500, 6, AchievementCategory.ENGINEERING))
        list.add(AchievementDef("endless_90", "Survivor", "Last 90s in Endless Mode", 4_500, 220, 90, AchievementCategory.ENDLESS))
        list.add(AchievementDef("max_upgrade", "Maxed Out", "Upgrade any stat to level 5", 12_000, 300, 5, AchievementCategory.ENGINEERING))

        // 1) STARS Track (+46 -> 50 total) — strictly ascending star targets from 2 up to 150
        val starExtra = (2..150).filter { it !in setOf(12, 28, 60) }.let { pool ->
            val picked = ArrayList<Int>(46)
            for (i in 0 until 46) {
                val idx = ((i * (pool.size - 1)) / 45.0).toInt().coerceIn(0, pool.lastIndex)
                var candidate = pool[idx]
                while (candidate in picked || candidate in setOf(1, 12, 28, 60)) candidate++
                picked.add(candidate.coerceAtMost(150))
            }
            picked.distinct().sorted().take(46)
        }
        // Guarantee exact 46 strictly ascending unique star milestones (fill remaining cleanly if needed)
        val starTargets = ArrayList<Int>(starExtra)
        var sFill = 3
        while (starTargets.size < 46 && sFill <= 150) {
            if (sFill !in starTargets && sFill !in setOf(1, 12, 28, 60)) starTargets.add(sFill)
            sFill++
        }
        starTargets.sort()
        starTargets.take(46).forEachIndexed { idx, target ->
            val tier = idx + 1
            list.add(
                AchievementDef(
                    id = "stars_tier_$tier",
                    title = "Star Vanguard $tier",
                    description = "Earn $target total mission stars",
                    rewardCoins = 800 + tier * tier * 40 + tier * 350,
                    rewardXp = 100 + tier * 35,
                    target = target,
                    category = AchievementCategory.STARS,
                ),
            )
        }

        // 2) COMBOS Track (+49 -> 50 total) — strictly ascending kill combos from 6x up to 152x
        for (tier in 1..49) {
            val target = 5 + tier * 3 // 8, 11, 14 ... 152 (strictly harder every single tier)
            list.add(
                AchievementDef(
                    id = "combo_tier_$tier",
                    title = "Chain Striker $tier",
                    description = "Reach a ${target}x kill combo",
                    rewardCoins = 1_000 + tier * tier * 45 + tier * 400,
                    rewardXp = 110 + tier * 40,
                    target = target,
                    category = AchievementCategory.COMBOS,
                ),
            )
        }

        // 3) BOSSES Track (+49 -> 50 total) — strictly ascending bosses defeated from 2 up to 247
        for (tier in 1..49) {
            val target = if (tier <= 10) tier + 1 else 11 + (tier - 10) * 6 // 2..11, 17, 23... 245
            list.add(
                AchievementDef(
                    id = "boss_tier_$tier",
                    title = "Titan Breaker $tier",
                    description = "Defeat $target sector bosses",
                    rewardCoins = 2_000 + tier * tier * 80 + tier * 700,
                    rewardXp = 160 + tier * 65,
                    target = target,
                    category = AchievementCategory.BOSSES,
                ),
            )
        }

        // 4) ENDLESS Track (+49 -> 50 total) — strictly ascending survival seconds from 30s up to 1,500s
        for (tier in 1..49) {
            val target = when {
                tier == 1 -> 30
                tier == 2 -> 60
                else -> 90 + (tier - 2) * 30 // 120, 150, 180 ... 1500s
            }
            list.add(
                AchievementDef(
                    id = "endless_tier_$tier",
                    title = "Horizon Runner $tier",
                    description = "Survive ${target}s in Endless Mode",
                    rewardCoins = 1_200 + tier * tier * 55 + tier * 450,
                    rewardXp = 120 + tier * 45,
                    target = target,
                    category = AchievementCategory.ENDLESS,
                ),
            )
        }

        // 5) SKILLS Track (50 achievements) — strictly ascending skills unlocked from 2 up to 210
        for (tier in 1..50) {
            val target = when {
                tier == 50 -> RpgCatalog.SKILL_TREE.size // 210
                else -> (1 + tier * 4).coerceAtMost(RpgCatalog.SKILL_TREE.size - 1) // 5, 9, 13 ... 201
            }
            list.add(
                AchievementDef(
                    id = "skills_tier_$tier",
                    title = "Tactical Scholar $tier",
                    description = "Unlock $target pilot skills",
                    rewardCoins = 1_500 + tier * tier * 75 + tier * 600,
                    rewardXp = 140 + tier * 55,
                    target = target,
                    category = AchievementCategory.SKILLS,
                ),
            )
        }

        // 6) ENGINEERING / UPGRADES & FLEET Track (+47 -> 50 total with drone_3, drone_all, max_upgrade)
        // Tracks cumulative upgrade points across all 5 stats (5..25) plus high-value coin/fleet milestones
        for (tier in 1..20) {
            val target = 5 + tier // 6..25 total upgrade levels across 5 stats
            list.add(
                AchievementDef(
                    id = "upgrade_sum_$tier",
                    title = "Chief Engineer $tier",
                    description = "Reach $target total upgrade levels",
                    rewardCoins = 2_500 + tier * tier * 150 + tier * 1_000,
                    rewardXp = 180 + tier * 60,
                    target = target,
                    category = AchievementCategory.ENGINEERING,
                ),
            )
        }
        // Plus 27 Fleet & Ace combined score milestones (totalStars + bosses + skills + drones)
        for (tier in 1..27) {
            val target = tier * 15 // 15, 30, 45 ... 405 combined mastery points
            list.add(
                AchievementDef(
                    id = "mastery_rank_$tier",
                    title = "Skyline Legend $tier",
                    description = "Reach $target Mastery (Stars+Skills+Bosses)",
                    rewardCoins = 3_500 + tier * tier * 180 + tier * 1_200,
                    rewardXp = 220 + tier * 80,
                    target = target,
                    category = AchievementCategory.ENGINEERING,
                ),
            )
        }

        return list
    }

    fun byId(id: String): AchievementDef? = BY_ID[id]

    fun evaluateAll(
        totalStars: Int,
        ownedDroneCount: Int,
        maxUpgradeLevel: Int,
        bestCombo: Int,
        bossesDefeated: Int,
        bestEndlessSeconds: Int,
        claimedIds: Set<String>,
        unlockedSkillsCount: Int = 0,
        totalUpgradeLevels: Int = maxUpgradeLevel,
    ): List<AchievementStatus> {
        val mastery = totalStars + unlockedSkillsCount + bossesDefeated
        return ALL.map { def ->
            val progress = when {
                def.id == "first_clear" || def.id == "neon_unlock" || def.id == "snow_unlock" || def.id == "space_unlock" -> totalStars
                def.id.startsWith("stars_tier_") -> totalStars
                def.id == "combo_king" || def.id.startsWith("combo_tier_") -> bestCombo
                def.id == "boss_slayer" || def.id.startsWith("boss_tier_") -> bossesDefeated
                def.id == "endless_90" || def.id.startsWith("endless_tier_") -> bestEndlessSeconds
                def.id.startsWith("skills_tier_") -> unlockedSkillsCount
                def.id == "drone_3" || def.id == "drone_all" -> ownedDroneCount
                def.id == "max_upgrade" -> maxUpgradeLevel
                def.id.startsWith("upgrade_sum_") -> totalUpgradeLevels
                def.id.startsWith("mastery_rank_") -> mastery
                else -> 0
            }.coerceAtMost(def.target)
            AchievementStatus(def = def, current = progress, claimed = def.id in claimedIds)
        }
    }
}
