package com.example.game.data

/**
 * Arcade mission mastery grades computed at the end of every sortie.
 */
enum class MissionRank(val label: String, val ordinalScore: Int) {
    C("C", 1),
    B("B", 2),
    A("A", 3),
    S("S", 4);

    companion object {
        fun fromOrdinalScore(value: Int): MissionRank? = entries.firstOrNull { it.ordinalScore == value }

        /**
         * Evaluates S / A / B / C rank using hull remaining, score vs target,
         * peak combo multiplier, and critical hits landed.
         */
        fun evaluate(
            hp: Int,
            maxHp: Int,
            score: Int,
            targetScore: Int,
            bestCombo: Int,
            critHits: Int,
        ): MissionRank {
            val hpFrac = (hp.toFloat() / maxHp.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val scoreFrac = (score.toFloat() / targetScore.coerceAtLeast(1).toFloat()).coerceAtLeast(0f)
            var points = 0
            if (hpFrac >= 0.75f) points += 3 else if (hpFrac >= 0.50f) points += 2 else if (hpFrac >= 0.25f) points += 1
            if (scoreFrac >= 1.35f) points += 3 else if (scoreFrac >= 1.0f) points += 2 else if (scoreFrac >= 0.70f) points += 1
            if (bestCombo >= 5) points += 2 else if (bestCombo >= 3) points += 1
            if (critHits >= 3) points += 1
            return when {
                points >= 7 -> S
                points >= 5 -> A
                points >= 3 -> B
                else -> C
            }
        }
    }
}

/**
 * 7-day escalating Daily Challenge streak rewards.
 */
object DailyStreakCatalog {
    val REWARD_COINS = intArrayOf(250, 300, 360, 420, 500, 620, 850)
    val REWARD_XP = intArrayOf(180, 210, 250, 300, 360, 440, 600)

    fun coinsForDay(day: Int): Int = REWARD_COINS[(day.coerceIn(1, 7)) - 1]
    fun xpForDay(day: Int): Int = REWARD_XP[(day.coerceIn(1, 7)) - 1]
}
