package com.example.game.data

/**
 * Offline pilot achievements granting bonus coins and XP once their milestones are met.
 */
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rewardCoins: Int,
    val rewardXp: Int,
    val target: Int,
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
    val ALL: List<AchievementDef> = listOf(
        AchievementDef("first_clear", "First Sortie", "Earn your first mission star", 75, 80, 1),
        AchievementDef("combo_king", "Combo Ace", "Reach a 5x kill combo", 100, 100, 5),
        AchievementDef("boss_slayer", "Boss Hunter", "Defeat a sector boss", 150, 150, 1),
        AchievementDef("neon_unlock", "City Raider", "Earn 12 stars (Neon City)", 120, 120, 12),
        AchievementDef("snow_unlock", "Frost Pilot", "Earn 28 stars (Snow Land)", 180, 180, 28),
        AchievementDef("space_unlock", "Star Captain", "Earn 60 stars (Deep Space)", 250, 250, 60),
        AchievementDef("drone_3", "Squad Leader", "Own 3 different drones", 140, 140, 3),
        AchievementDef("drone_all", "Full Hangar", "Collect all 6 drones", 400, 300, 6),
        AchievementDef("endless_90", "Survivor", "Last 90s in Endless Mode", 180, 180, 90),
        AchievementDef("max_upgrade", "Maxed Out", "Upgrade any stat to level 5", 200, 160, 5),
    )

    fun byId(id: String): AchievementDef? = ALL.firstOrNull { it.id == id }

    fun evaluateAll(
        totalStars: Int,
        ownedDroneCount: Int,
        maxUpgradeLevel: Int,
        bestCombo: Int,
        bossesDefeated: Int,
        bestEndlessSeconds: Int,
        claimedIds: Set<String>,
    ): List<AchievementStatus> = ALL.map { def ->
        val progress = when (def.id) {
            "first_clear", "neon_unlock", "snow_unlock", "space_unlock" -> totalStars
            "combo_king" -> bestCombo
            "boss_slayer" -> bossesDefeated
            "drone_3", "drone_all" -> ownedDroneCount
            "endless_90" -> bestEndlessSeconds
            "max_upgrade" -> maxUpgradeLevel
            else -> 0
        }.coerceAtMost(def.target)
        AchievementStatus(def = def, current = progress, claimed = def.id in claimedIds)
    }
}
