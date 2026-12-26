package com.example.game.assets

import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.ui.graphics.Color
import com.example.R

enum class WorldId(
    val index: Int,
    val displayName: String,
    val shortName: String,
    val starsRequired: Int,
    val firstLevel: Int,
    val lastLevel: Int,
    val sceneryCostCoins: Int,
    val sceneryTagline: String,
) {
    DESERT_CANYON(0, "DESERT CANYON", "DESERT", 0, 1, 10, 0, "Sunlit mesa canyon"),
    NEON_CITY(1, "NEON CITY", "NEON", 12, 11, 20, 40_000, "Cyberpunk skyline night"),
    SNOWY_MOUNTAINS(2, "SNOW LAND", "SNOW", 28, 21, 30, 90_000, "Glacial alpine peaks"),
    ROADWAYS(3, "SKY ROADWAYS", "ROADS", 44, 31, 40, 160_000, "Elevated cloud highways"),
    SPACE(4, "DEEP SPACE", "SPACE", 60, 41, 50, 250_000, "Deep orbital nebula"),
}

/**
 * Central registry of replaceable art and audio resource IDs.
 * Replace any file in res/drawable or res/raw using the exact same filename.
 */
object GameAssetIds {
    @DrawableRes val desertCanyonHorizon: Int = R.drawable.img_bg_desert_canyon_horizon
    @DrawableRes val neonCityHorizon: Int = R.drawable.img_bg_neon_city_horizon
    @DrawableRes val snowyMountainsHorizon: Int = R.drawable.img_bg_snowy_mountains_horizon
    @DrawableRes val roadwaysHorizon: Int = R.drawable.img_bg_roadways_horizon_1798215214177
    @DrawableRes val spaceHorizon: Int = R.drawable.img_bg_space_horizon_1798215219441

    @RawRes val sfxLaserShot: Int = R.raw.sfx_laser_shot
    @RawRes val sfxEnemyHit: Int = R.raw.sfx_enemy_hit
    @RawRes val sfxEnemyExplode: Int = R.raw.sfx_enemy_explode
    @RawRes val sfxPlayerHit: Int = R.raw.sfx_player_hit
    @RawRes val sfxLevelClear: Int = R.raw.sfx_level_clear
    @RawRes val sfxBoost: Int = R.raw.sfx_boost
    @RawRes val sfxEnemyCharge: Int = R.raw.sfx_enemy_charge
    @RawRes val bgmSkylinePulse: Int = R.raw.bgm_skyline_pulse

    @DrawableRes
    fun horizonFor(world: WorldId): Int = when (world) {
        WorldId.DESERT_CANYON -> desertCanyonHorizon
        WorldId.NEON_CITY -> neonCityHorizon
        WorldId.SNOWY_MOUNTAINS -> snowyMountainsHorizon
        WorldId.ROADWAYS -> roadwaysHorizon
        WorldId.SPACE -> spaceHorizon
    }
}

/**
 * Color palette bundle for rendering each world's sky, fog, terrain, props, obstacles, and boss.
 */
data class WorldPalette(
    val skyTop: Color,
    val skyMid: Color,
    val skyHorizon: Color,
    val fogColor: Color,
    val sunGlowCore: Color,
    val sunGlowOuter: Color,
    val mesaMid: Color,
    val groundFar: Color,
    val groundNear: Color,
    val groundBandAlt: Color,
    val trackLane: Color,
    val propSunlit: Color,
    val propMid: Color,
    val propShadow: Color,
    val propRim: Color,
    val obstacleBody: Color,
    val obstacleAccent: Color,
    val obstacleWarning: Color,
    val bossHull: Color,
    val bossArmor: Color,
    val bossTrim: Color,
    val bossCore: Color,
    val accentColor: Color,
    val ambientParticleColor: Color,
)

object DesertCanyonPalette {
    val starGold = Color(0xFFFFC845)
    val starEmpty = Color(0xFF5E4333)
    val boostGlow = Color(0xFF4CE8FF)
    val lockReticle = Color(0xFFFF8F3F)
    val reticleIdle = Color(0xFF39D9E8)
    val enemyHull = Color(0xFF282B34)
    val enemyWing = Color(0xFF424754)
    val enemyTrim = Color(0xFFFF5E4A)
    val enemyCore = Color(0xFFFFB28A)
    val enemyLaserCore = Color(0xFFFFF3E0)
    val enemyLaserGlow = Color(0xFFFF463D)
    val interceptorHull = Color(0xFF2D161A)
    val interceptorWing = Color(0xFF6E262E)
    val interceptorTrim = Color(0xFFFFB340)
    val turretBase = Color(0xFF3E312B)
    val turretArmor = Color(0xFF5C4B42)

    val DESERT = WorldPalette(
        skyTop = Color(0xFF1F2238),
        skyMid = Color(0xFF8B5842),
        skyHorizon = Color(0xFFF3B372),
        fogColor = Color(0xFFEAAB6D),
        sunGlowCore = Color(0xFFFFF1CE),
        sunGlowOuter = Color(0x00FFAA55),
        mesaMid = Color(0xFF7D402C),
        groundFar = Color(0xFFC27A49),
        groundNear = Color(0xFF5A2A1A),
        groundBandAlt = Color(0xFF6B3420),
        trackLane = Color(0x33FFD29D),
        propSunlit = Color(0xFFD17A47),
        propMid = Color(0xFF8A3F25),
        propShadow = Color(0xFF421C12),
        propRim = Color(0xFFF6C282),
        obstacleBody = Color(0xFF2B2320),
        obstacleAccent = Color(0xFFFFA726),
        obstacleWarning = Color(0xFFFF4D4A),
        bossHull = Color(0xFF1F212B),
        bossArmor = Color(0xFF453B42),
        bossTrim = Color(0xFFFF5244),
        bossCore = Color(0xFFFFD166),
        accentColor = Color(0xFFFF8F3F),
        ambientParticleColor = Color(0xFFFFF1CE),
    )

    val NEON_CITY = WorldPalette(
        skyTop = Color(0xFF0A081C),
        skyMid = Color(0xFF1C1438),
        skyHorizon = Color(0xFF4A1E62),
        fogColor = Color(0xFF2B1C54),
        sunGlowCore = Color(0xFF5CF2FF),
        sunGlowOuter = Color(0x00FF2E9F),
        mesaMid = Color(0xFF191636),
        groundFar = Color(0xFF231942),
        groundNear = Color(0xFF090A14),
        groundBandAlt = Color(0xFF13152A),
        trackLane = Color(0x5539D9E8),
        propSunlit = Color(0xFF27345E),
        propMid = Color(0xFF1A1F3C),
        propShadow = Color(0xFF0D1024),
        propRim = Color(0xFF39F2FF),
        obstacleBody = Color(0xFF161329),
        obstacleAccent = Color(0xFFFF38B8),
        obstacleWarning = Color(0xFF39F2FF),
        bossHull = Color(0xFF151226),
        bossArmor = Color(0xFF2E224A),
        bossTrim = Color(0xFFFF38B8),
        bossCore = Color(0xFF39F2FF),
        accentColor = Color(0xFF39F2FF),
        ambientParticleColor = Color(0xFF8BEFFF),
    )

    val SNOWY_MOUNTAINS = WorldPalette(
        skyTop = Color(0xFF10213A),
        skyMid = Color(0xFF4A6D8C),
        skyHorizon = Color(0xFFE7C7C0),
        fogColor = Color(0xFFBBD2E4),
        sunGlowCore = Color(0xFFFFFFFF),
        sunGlowOuter = Color(0x00A6D8F5),
        mesaMid = Color(0xFF6A8EA9),
        groundFar = Color(0xFFD7E8F5),
        groundNear = Color(0xFF6F8FA9),
        groundBandAlt = Color(0xFF8EB0CC),
        trackLane = Color(0x44FFFFFF),
        propSunlit = Color(0xFFE8F4FC),
        propMid = Color(0xFF8FB1CA),
        propShadow = Color(0xFF3E5A72),
        propRim = Color(0xFFFFFFFF),
        obstacleBody = Color(0xFF2C4D66),
        obstacleAccent = Color(0xFF7BE8FF),
        obstacleWarning = Color(0xFFFF6B6B),
        bossHull = Color(0xFF1B2B3A),
        bossArmor = Color(0xFF4C728C),
        bossTrim = Color(0xFF7CE8FF),
        bossCore = Color(0xFFFFFFFF),
        accentColor = Color(0xFF7BE8FF),
        ambientParticleColor = Color(0xFFFFFFFF),
    )

    val ROADWAYS = WorldPalette(
        skyTop = Color(0xFF287C94),
        skyMid = Color(0xFF7CB4A6),
        skyHorizon = Color(0xFFFFCA85),
        fogColor = Color(0xFFF6C68E),
        sunGlowCore = Color(0xFFFFF4CC),
        sunGlowOuter = Color(0x00FFAA55),
        mesaMid = Color(0xFF5D8F59),
        groundFar = Color(0xFF57606B),
        groundNear = Color(0xFF363C45),
        groundBandAlt = Color(0xFF454D59),
        trackLane = Color(0xD9FFD45C),
        propSunlit = Color(0xFF83B36C),
        propMid = Color(0xFF528047),
        propShadow = Color(0xFF324F2E),
        propRim = Color(0xFFFFE082),
        obstacleBody = Color(0xFFE06D3E),
        obstacleAccent = Color(0xFFFFD166),
        obstacleWarning = Color(0xFFFF4D4A),
        bossHull = Color(0xFF262A34),
        bossArmor = Color(0xFFCE4E3C),
        bossTrim = Color(0xFFFFD166),
        bossCore = Color(0xFF59E3FF),
        accentColor = Color(0xFFFFC845),
        ambientParticleColor = Color(0xFFFFF2CC),
    )

    val SPACE = WorldPalette(
        skyTop = Color(0xFF0A0B24),
        skyMid = Color(0xFF1F1648),
        skyHorizon = Color(0xFF432A7A),
        fogColor = Color(0xFF251D57),
        sunGlowCore = Color(0xFF7CE8FF),
        sunGlowOuter = Color(0x006A4DFF),
        mesaMid = Color(0xFF2C2552),
        groundFar = Color(0xFF4B476B),
        groundNear = Color(0xFF24213B),
        groundBandAlt = Color(0xFF343052),
        trackLane = Color(0x448BEFFF),
        propSunlit = Color(0xFF8280A8),
        propMid = Color(0xFF514F75),
        propShadow = Color(0xFF25233E),
        propRim = Color(0xFF8AF5FF),
        obstacleBody = Color(0xFF4E486B),
        obstacleAccent = Color(0xFF69F0A6),
        obstacleWarning = Color(0xFFFF5E8E),
        bossHull = Color(0xFF1B1933),
        bossArmor = Color(0xFF4A3B7A),
        bossTrim = Color(0xFF69F0A6),
        bossCore = Color(0xFF8AF5FF),
        accentColor = Color(0xFF69F0A6),
        ambientParticleColor = Color(0xFFFFFFFF),
    )

    fun paletteFor(world: WorldId): WorldPalette = when (world) {
        WorldId.DESERT_CANYON -> DESERT
        WorldId.NEON_CITY -> NEON_CITY
        WorldId.SNOWY_MOUNTAINS -> SNOWY_MOUNTAINS
        WorldId.ROADWAYS -> ROADWAYS
        WorldId.SPACE -> SPACE
    }
}

/**
 * 6 unlockable combat drones purchasable with coins in the Garage.
 * Higher-priced drones grant meaningfully stronger stats and distinct wing geometry.
 */
data class DroneSkin(
    val id: String,
    val name: String,
    val costCoins: Int,
    val podColor: Color,
    val laserColor: Color,
    val reticleColor: Color,
    val boostColor: Color,
    val tagline: String,
    val wingStyle: Int = 0, // 0=Delta, 1=Dart, 2=Stealth, 3=TwinBoom, 4=Crescent, 5=AceQuad
    val hpBonus: Int = 0,
    val damageBonus: Int = 0,
    val fireIntervalScale: Float = 1f,
    val boostDurationBonus: Float = 0f,
    val agilityScale: Float = 1f,
    val tierLabel: String = "MK-I",
)

object DroneSkinCatalog {
    val ALL_SKINS: List<DroneSkin> = listOf(
        DroneSkin(
            id = "vanguard",
            name = "Vanguard",
            costCoins = 0,
            podColor = Color(0xFF262A30),
            laserColor = Color(0xFF39D9E8),
            reticleColor = Color(0xFF39D9E8),
            boostColor = Color(0xFF4CE8FF),
            tagline = "Balanced starter frame",
            wingStyle = 0,
            hpBonus = 0,
            damageBonus = 0,
            fireIntervalScale = 1.00f,
            boostDurationBonus = 0.0f,
            agilityScale = 1.00f,
            tierLabel = "MK-I",
        ),
        DroneSkin(
            id = "solar_viper",
            name = "Solar Viper",
            costCoins = 25_000,
            podColor = Color(0xFF3C2512),
            laserColor = Color(0xFFFFB74D),
            reticleColor = Color(0xFFFFC845),
            boostColor = Color(0xFFFF8F3F),
            tagline = "Fast amber striker",
            wingStyle = 1,
            hpBonus = 20,
            damageBonus = 4,
            fireIntervalScale = 0.93f,
            boostDurationBonus = 0.35f,
            agilityScale = 1.07f,
            tierLabel = "MK-II",
        ),
        DroneSkin(
            id = "neon_phantom",
            name = "Neon Phantom",
            costCoins = 75_000,
            podColor = Color(0xFF261438),
            laserColor = Color(0xFFFF40C8),
            reticleColor = Color(0xFFFF5CE1),
            boostColor = Color(0xFFB366FF),
            tagline = "Forward-swept stealth",
            wingStyle = 2,
            hpBonus = 35,
            damageBonus = 7,
            fireIntervalScale = 0.87f,
            boostDurationBonus = 0.65f,
            agilityScale = 1.14f,
            tierLabel = "MK-III",
        ),
        DroneSkin(
            id = "frost_edge",
            name = "Frost Edge",
            costCoins = 150_000,
            podColor = Color(0xFF2B4358),
            laserColor = Color(0xFFA8F1FF),
            reticleColor = Color(0xFFE0FAFF),
            boostColor = Color(0xFF7BE8FF),
            tagline = "Twin-boom heavy hull",
            wingStyle = 3,
            hpBonus = 55,
            damageBonus = 10,
            fireIntervalScale = 0.84f,
            boostDurationBonus = 0.90f,
            agilityScale = 1.18f,
            tierLabel = "MK-IV",
        ),
        DroneSkin(
            id = "venom_pulse",
            name = "Venom Pulse",
            costCoins = 300_000,
            podColor = Color(0xFF15291E),
            laserColor = Color(0xFF4BE38D),
            reticleColor = Color(0xFF69F0A6),
            boostColor = Color(0xFF38D47C),
            tagline = "Crescent plasma raider",
            wingStyle = 4,
            hpBonus = 75,
            damageBonus = 14,
            fireIntervalScale = 0.79f,
            boostDurationBonus = 1.20f,
            agilityScale = 1.24f,
            tierLabel = "MK-V",
        ),
        DroneSkin(
            id = "crimson_apex",
            name = "Crimson Apex",
            costCoins = 500_000,
            podColor = Color(0xFF3D1418),
            laserColor = Color(0xFFFF5C59),
            reticleColor = Color(0xFFFF7A6B),
            boostColor = Color(0xFFFFB74D),
            tagline = "Ace quad-fin prototype",
            wingStyle = 5,
            hpBonus = 105,
            damageBonus = 19,
            fireIntervalScale = 0.74f,
            boostDurationBonus = 1.55f,
            agilityScale = 1.30f,
            tierLabel = "APEX",
        ),
    )

    fun getById(id: String): DroneSkin = ALL_SKINS.firstOrNull { it.id == id } ?: ALL_SKINS.first()
}
