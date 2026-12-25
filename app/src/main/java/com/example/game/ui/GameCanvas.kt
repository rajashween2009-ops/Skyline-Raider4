package com.example.game.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.game.assets.DesertCanyonPalette
import com.example.game.assets.DroneSkin
import com.example.game.assets.GameAssetIds
import com.example.game.assets.WorldId
import com.example.game.assets.WorldPalette
import com.example.game.engine.GameEngine
import com.example.game.model.CanyonProp
import com.example.game.model.CritterKind
import com.example.game.model.EnemyKind
import com.example.game.model.EnemyUnit
import com.example.game.model.MovingObstacle
import com.example.game.model.Particle
import com.example.game.model.ParticleKind
import com.example.game.model.Projectile
import com.example.game.model.ScorePopup
import com.example.game.model.WorldCritter
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.TangerinePop
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Multi-world 60 FPS Compose Canvas renderer supporting Desert Canyon, Neon City at Night,
 * Snowy Mountains, dynamic FOV boost, equipped drone skins, and zero-allocation pools.
 */
@Composable
fun GameCanvas(
    engine: GameEngine,
    activeSkin: DroneSkin,
    frameTickProvider: () -> Long,
    viewportDescription: String,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val desertBackdrop = remember(context) { ImageBitmap.imageResource(context.resources, GameAssetIds.desertCanyonHorizon) }
    val neonBackdrop = remember(context) { ImageBitmap.imageResource(context.resources, GameAssetIds.neonCityHorizon) }
    val snowyBackdrop = remember(context) { ImageBitmap.imageResource(context.resources, GameAssetIds.snowyMountainsHorizon) }
    val roadwaysBackdrop = remember(context) { ImageBitmap.imageResource(context.resources, GameAssetIds.roadwaysHorizon) }
    val spaceBackdrop = remember(context) { ImageBitmap.imageResource(context.resources, GameAssetIds.spaceHorizon) }

    val reusablePath = remember { Path() }
    val reusableAccentPath = remember { Path() }
    val reusableRoofPath = remember { Path() }
    val propSortBuffer = remember { ArrayList<CanyonProp>(52) }
    val critterSortBuffer = remember { ArrayList<WorldCritter>(32) }
    val enemySortBuffer = remember { ArrayList<EnemyUnit>(24) }
    val obstacleSortBuffer = remember { ArrayList<MovingObstacle>(16) }

    val popupPaint = remember(context) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = ResourcesCompat.getFont(context, R.font.fredoka) ?: Typeface.DEFAULT_BOLD
            isFakeBoldText = true
        }
    }
    val popupStrokePaint = remember(context) {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = ResourcesCompat.getFont(context, R.font.fredoka) ?: Typeface.DEFAULT_BOLD
            isFakeBoldText = true
            style = Paint.Style.STROKE
            strokeJoin = Paint.Join.ROUND
            strokeWidth = 8f
            color = InkEspresso.toArgb()
        }
    }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = viewportDescription },
    ) {
        val tick = frameTickProvider()
        val timeSec = tick * 0.000_000_001f

        val world = engine.levelConfig.world
        val isCartoon = world == WorldId.DESERT_CANYON
        val palette = DesertCanyonPalette.paletteFor(world)
        val backdrop = when (world) {
            WorldId.DESERT_CANYON -> desertBackdrop
            WorldId.NEON_CITY -> neonBackdrop
            WorldId.SNOWY_MOUNTAINS -> snowyBackdrop
            WorldId.ROADWAYS -> roadwaysBackdrop
            WorldId.SPACE -> spaceBackdrop
        }

        val w = size.width
        val h = size.height
        val focal = h * engine.fovFactor
        val horizonY = h * 0.42f - engine.player.aimY * h * 0.06f
        val centerX = w * 0.5f
        val bankDeg = Math.toDegrees(engine.player.bankAngleRad.toDouble()).toFloat()

        drawContext.canvas.save()
        drawContext.canvas.translate(engine.shakeOffsetX, engine.shakeOffsetY)
        rotate(degrees = bankDeg, pivot = Offset(centerX, horizonY)) {
            when (world) {
                WorldId.DESERT_CANYON -> {
                    drawDesertCartoonSky(w, h, horizonY, engine.player.camX, timeSec)
                    drawDesertCartoonMesas(reusablePath, w, h, horizonY, engine.player.camX)
                    drawDesertCartoonFloor(w, h, centerX, horizonY, focal, engine.player.camX, engine.player.camY, engine.worldScrollDistance)
                }
                WorldId.ROADWAYS -> {
                    drawSkyAndHorizon(backdrop, palette, w, h, horizonY, engine.player.camX)
                    drawRoadwaysFloor(palette, reusablePath, w, h, centerX, horizonY, focal, engine.player.camX, engine.player.camY, engine.worldScrollDistance)
                }
                WorldId.SPACE -> {
                    drawSkyAndHorizon(backdrop, palette, w, h, horizonY, engine.player.camX)
                    drawSpaceStarsOverlay(w, h, horizonY, engine.player.camX, timeSec)
                    drawSpaceFloor(palette, w, h, centerX, horizonY, focal, engine.player.camX, engine.player.camY, engine.worldScrollDistance)
                }
                else -> {
                    drawSkyAndHorizon(backdrop, palette, w, h, horizonY, engine.player.camX)
                    drawParallaxRidge(reusablePath, palette, world, w, horizonY, engine.player.camX)
                    drawWorldFloor(palette, world, w, h, centerX, horizonY, focal, engine.player.camX, engine.player.camY, engine.worldScrollDistance)
                }
            }

            // Sort critters once: deep-background planets & ground craters draw before buildings
            critterSortBuffer.clear()
            for (i in engine.critterPool.indices) {
                val c = engine.critterPool[i]
                if (c.active) critterSortBuffer.add(c)
            }
            sortCrittersFarToNear(critterSortBuffer)
            for (i in 0 until critterSortBuffer.size) {
                val c = critterSortBuffer[i]
                if (c.kind == CritterKind.PLANET || c.kind == CritterKind.CRATER || c.kind == CritterKind.GLACIER) {
                    drawWorldCritter(c, palette, world, isCartoon, reusablePath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                }
            }

            val lighting = lightingForWorld(world, isCartoon)
            drawCorridorAmbientOcclusion(lighting, w, h, horizonY)

            propSortBuffer.clear()
            for (i in 0 until engine.canyonProps.size) propSortBuffer.add(engine.canyonProps[i])
            sortPropsFarToNear(propSortBuffer)
            // First pass: ray-projected ground shadows, contact AO & floor reflections (far to near)
            for (i in 0 until propSortBuffer.size) {
                drawBuildingRayShadowAndAO(
                    prop = propSortBuffer[i],
                    lighting = lighting,
                    world = world,
                    isCartoon = isCartoon,
                    centerX = centerX,
                    horizonY = horizonY,
                    focal = focal,
                    camX = engine.player.camX,
                    camY = engine.player.camY,
                    path = reusableRoofPath,
                )
            }
            // Second pass: 3D perspective buildings, 7 Wonders & historical monuments (far to near)
            for (i in 0 until propSortBuffer.size) {
                val prop = propSortBuffer[i]
                if (prop.landmarkKind > 0) {
                    drawMonumentOrSpaceStructure(
                        prop = prop,
                        palette = palette,
                        world = world,
                        isCartoon = isCartoon,
                        path = reusablePath,
                        accentPath = reusableAccentPath,
                        centerX = centerX,
                        horizonY = horizonY,
                        focal = focal,
                        camX = engine.player.camX,
                        camY = engine.player.camY,
                        timeSec = timeSec,
                    )
                } else {
                    drawBuilding3D(
                        prop = prop,
                        palette = palette,
                        world = world,
                        isCartoon = isCartoon,
                        frontPath = reusablePath,
                        sidePath = reusableAccentPath,
                        roofPath = reusableRoofPath,
                        centerX = centerX,
                        horizonY = horizonY,
                        focal = focal,
                        camX = engine.player.camX,
                        camY = engine.player.camY,
                        timeSec = timeSec,
                    )
                }
            }

            // Animated background life: animals, people, cars/buses/trucks, trees, lamps, UFOs, aliens, asteroids
            for (i in 0 until critterSortBuffer.size) {
                val c = critterSortBuffer[i]
                if (c.kind != CritterKind.PLANET && c.kind != CritterKind.CRATER && c.kind != CritterKind.GLACIER) {
                    drawWorldCritter(c, palette, world, isCartoon, reusablePath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                }
            }

            // Atmospheric horizon fog band softens far building fade-in
            val fogAlpha = if (isCartoon) 0.24f else 0.48f
            val fogBandCol = if (isCartoon) Color(0xFFFFCEA2) else palette.fogColor
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(fogBandCol.copy(alpha = 0f), fogBandCol.copy(alpha = fogAlpha), fogBandCol.copy(alpha = 0f)),
                    startY = horizonY - h * 0.14f,
                    endY = horizonY + h * 0.18f,
                ),
                topLeft = Offset(-w * 0.2f, horizonY - h * 0.14f),
                size = Size(w * 1.4f, h * 0.32f),
            )

            // Moving obstacles sorted far to near and drawn as exact 3D collision boxes
            obstacleSortBuffer.clear()
            for (i in 0 until engine.obstacles.size) obstacleSortBuffer.add(engine.obstacles[i])
            for (i in 1 until obstacleSortBuffer.size) {
                val key = obstacleSortBuffer[i]; var j = i - 1
                while (j >= 0 && obstacleSortBuffer[j].z < key.z) { obstacleSortBuffer[j + 1] = obstacleSortBuffer[j]; j-- }
                obstacleSortBuffer[j + 1] = key
            }
            for (i in 0 until obstacleSortBuffer.size) {
                drawMovingObstacle3D(
                    ob = obstacleSortBuffer[i],
                    palette = palette,
                    world = world,
                    isCartoon = isCartoon,
                    centerX = centerX,
                    horizonY = horizonY,
                    focal = focal,
                    camX = engine.player.camX,
                    camY = engine.player.camY,
                    timeSec = timeSec,
                    path = reusablePath,
                )
            }

            // Ray-projected shadow + contact AO + live thruster reflection underneath the player's drone
            drawPlayerDroneLighting(engine.player, activeSkin, lighting, centerX, horizonY, focal, engine.player.camX, engine.player.camY, isCartoon)

            enemySortBuffer.clear()
            for (i in 0 until engine.enemies.size) enemySortBuffer.add(engine.enemies[i])
            sortEnemiesFarToNear(enemySortBuffer)
            // Enemies ahead of the player drone draw behind the drone
            for (i in 0 until enemySortBuffer.size) {
                val e = enemySortBuffer[i]
                if (e.z <= engine.player.droneZ) continue
                if (e.kind != EnemyKind.TURRET) {
                    drawEnemyRayShadow(e, lighting, centerX, horizonY, focal, engine.player.camX, engine.player.camY)
                }
                val isLocked = engine.player.lockedEnemyId == e.id
                when (e.kind) {
                    EnemyKind.SCOUT -> drawScoutDrone(e, palette, isLocked, isCartoon, reusablePath, reusableAccentPath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    EnemyKind.INTERCEPTOR -> drawInterceptorDrone(e, palette, isLocked, isCartoon, reusablePath, reusableAccentPath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    EnemyKind.TURRET -> drawTurret(e, palette, isLocked, isCartoon, reusablePath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    EnemyKind.MINI_BOSS -> {
                        drawMiniBoss(e, palette, isLocked, isCartoon, reusablePath, reusableAccentPath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                        drawBossWeakSpot(e, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    }
                }
            }

            for (i in engine.projectilePool.indices) {
                val p = engine.projectilePool[i]
                if (p.active && p.z > engine.player.droneZ) {
                    drawProjectile(p, activeSkin, isCartoon, centerX, horizonY, focal, engine.player.camX, engine.player.camY)
                }
            }

            // Collectible power-up rings ahead of the drone
            for (i in engine.powerUpPool.indices) {
                val pu = engine.powerUpPool[i]
                if (pu.active && pu.z > engine.player.droneZ) {
                    drawPowerUpRing(pu, centerX, horizonY, focal, engine.player.camX, engine.player.camY, reusablePath)
                }
            }

            // Player twin wingtip thruster ribbons & third-person chase drone + shield bubble
            drawPlayerThrusterTrails(engine.trailSamples, activeSkin, centerX, horizonY, focal, engine.player.camX, engine.player.camY, isCartoon)
            drawThirdPersonPlayerDrone(engine.player, activeSkin, reusablePath, reusableAccentPath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, isCartoon, timeSec)
            drawRollSlipstream(engine.player, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
            drawPlayerShieldBubble(engine.player, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)

            // Enemies overtaking/retreating closer to the chase camera draw in front of the player drone
            for (i in 0 until enemySortBuffer.size) {
                val e = enemySortBuffer[i]
                if (e.z > engine.player.droneZ) continue
                if (e.kind != EnemyKind.TURRET) {
                    drawEnemyRayShadow(e, lighting, centerX, horizonY, focal, engine.player.camX, engine.player.camY)
                }
                val isLocked = engine.player.lockedEnemyId == e.id
                when (e.kind) {
                    EnemyKind.SCOUT -> drawScoutDrone(e, palette, isLocked, isCartoon, reusablePath, reusableAccentPath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    EnemyKind.INTERCEPTOR -> drawInterceptorDrone(e, palette, isLocked, isCartoon, reusablePath, reusableAccentPath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    EnemyKind.TURRET -> drawTurret(e, palette, isLocked, isCartoon, reusablePath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    EnemyKind.MINI_BOSS -> {
                        drawMiniBoss(e, palette, isLocked, isCartoon, reusablePath, reusableAccentPath, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                        drawBossWeakSpot(e, centerX, horizonY, focal, engine.player.camX, engine.player.camY, timeSec)
                    }
                }
            }

            for (i in engine.powerUpPool.indices) {
                val pu = engine.powerUpPool[i]
                if (pu.active && pu.z <= engine.player.droneZ) {
                    drawPowerUpRing(pu, centerX, horizonY, focal, engine.player.camX, engine.player.camY, reusablePath)
                }
            }

            for (i in engine.projectilePool.indices) {
                val p = engine.projectilePool[i]
                if (p.active && p.z <= engine.player.droneZ) {
                    drawProjectile(p, activeSkin, isCartoon, centerX, horizonY, focal, engine.player.camX, engine.player.camY)
                }
            }

            for (i in engine.particlePool.indices) {
                val pt = engine.particlePool[i]
                if (pt.active) drawParticle(pt, palette, world, isCartoon, reusablePath, centerX, horizonY, focal, engine.player.camX, engine.player.camY)
            }

            for (i in engine.popupPool.indices) {
                val pop = engine.popupPool[i]
                if (pop.active) drawScorePopup(pop, popupPaint, popupStrokePaint, isCartoon, centerX, horizonY, focal, engine.player.camX, engine.player.camY)
            }

            // EMP shockwave expands outward from the player drone
            drawEmpShockwave(engine.player, centerX, horizonY, focal, engine.player.camX, engine.player.camY)
        }
        drawContext.canvas.restore()

        // Dynamic Dawn -> Noon -> Dusk -> Twilight atmospheric wash
        drawTimeOfDayOverlay(engine.todPhase, world, w, h, horizonY)

        // Dynamic world weather (snow squalls, neon rain + lightning, sand gusts, meteor showers)
        drawDynamicWeather(world, w, h, horizonY, timeSec, engine.player.boostBlend)

        if (engine.player.boostBlend > 0.02f) {
            drawBoostSpeedLines(w, h, centerX, horizonY, engine.player.boostBlend, if (isCartoon) CreamHighlight else activeSkin.boostColor, timeSec)
        }

        val speedlineIntensity = max(engine.player.boostBlend * 0.85f, if (engine.player.isRolling) 0.95f else 0f)
        if (speedlineIntensity > 0.05f) {
            drawSpeedlines(w, h, speedlineIntensity, timeSec, if (engine.player.isRolling) SkyTeal else CreamHighlight)
        }

        // Golden slow-mo rim wash on boss finisher
        if (engine.slowMoTimer > 0f) {
            val smAlpha = (engine.slowMoTimer / 1.25f).coerceIn(0f, 1f) * 0.24f
            drawRect(SunbeamGold.copy(alpha = smAlpha), Offset.Zero, Size(w, h))
        }

        // Coins fly smoothly outside camera shake/bank straight into the top-center Coin chip
        drawCartoonFlyingCoins(engine.flyingCoinPool, w, h, endXFrac = 0.54f, endYFrac = 0.08f)

        val reticleAimX = (engine.player.droneX - engine.player.camX) / GameEngine.AIM_CONVERGE_Z + engine.player.aimX * 0.42f
        val reticleAimY = (engine.player.droneY - engine.player.camY) / GameEngine.AIM_CONVERGE_Z + engine.player.aimY * 0.25f
        drawFpvReticleAndHorizon(centerX, horizonY, focal, reticleAimX, reticleAimY, engine.player.lockPulse, engine.hitMarkerFlash, if (isCartoon) CreamHighlight else activeSkin.reticleColor, isCartoon, bankDeg, timeSec)
        drawDirectionalDamageArrow(w, h, engine.player.hitDirFlash, engine.player.lastHitDirX, reusablePath)
        drawLowHullVignette(w, h, engine.player.hp.toFloat() / engine.player.maxHp.coerceAtLeast(1), timeSec)
        drawVignetteAndDamage(w, h, engine.player.damageFlash, engine.player.boostBlend, if (isCartoon) SunbeamGold else activeSkin.boostColor, isCartoon)
    }
}

private fun sortPropsFarToNear(list: ArrayList<CanyonProp>) {
    for (i in 1 until list.size) {
        val key = list[i]; var j = i - 1
        while (j >= 0 && list[j].z < key.z) { list[j + 1] = list[j]; j-- }
        list[j + 1] = key
    }
}

private fun sortCrittersFarToNear(list: ArrayList<WorldCritter>) {
    for (i in 1 until list.size) {
        val key = list[i]; var j = i - 1
        while (j >= 0 && list[j].z < key.z) { list[j + 1] = list[j]; j-- }
        list[j + 1] = key
    }
}

private fun sortEnemiesFarToNear(list: ArrayList<EnemyUnit>) {
    for (i in 1 until list.size) {
        val key = list[i]; var j = i - 1
        while (j >= 0 && list[j].z < key.z) { list[j + 1] = list[j]; j-- }
        list[j + 1] = key
    }
}

private fun DrawScope.drawSkyAndHorizon(
    backdrop: ImageBitmap,
    palette: WorldPalette,
    w: Float,
    h: Float,
    horizonY: Float,
    camX: Float,
) {
    drawRect(
        brush = Brush.verticalGradient(listOf(palette.skyTop, palette.skyMid, palette.skyHorizon), startY = -h * 0.25f, endY = horizonY + h * 0.1f),
        topLeft = Offset(-w * 0.25f, -h * 0.25f),
        size = Size(w * 1.5f, h * 0.9f),
    )
    val imgW = (w * 1.32f).toInt()
    val imgH = (horizonY + h * 0.26f).toInt().coerceAtLeast(1)
    drawImage(
        image = backdrop,
        dstOffset = IntOffset((-w * 0.16f - camX * w * 0.012f).toInt(), (-h * 0.12f).toInt()),
        dstSize = IntSize(imgW, imgH),
        alpha = 0.88f,
    )
    val sunCenter = Offset(w * 0.52f - camX * 12f, horizonY - h * 0.07f)
    drawCircle(
        brush = Brush.radialGradient(
            listOf(palette.sunGlowCore.copy(alpha = 0.56f), palette.fogColor.copy(alpha = 0.26f), palette.sunGlowOuter),
            center = sunCenter,
            radius = h * 0.34f,
        ),
        radius = h * 0.34f,
        center = sunCenter,
    )
}

private fun DrawScope.drawParallaxRidge(
    path: Path,
    palette: WorldPalette,
    world: WorldId,
    w: Float,
    horizonY: Float,
    camX: Float,
) {
    path.reset()
    val shift = -camX * 22f
    val baseY = horizonY + 8f
    path.moveTo(-w * 0.3f, baseY + 60f)
    val peaks = when (world) {
        WorldId.NEON_CITY -> listOf(
            -0.25f to 0.0f, -0.20f to 0.15f, -0.14f to 0.15f, -0.14f to 0.07f, -0.08f to 0.07f, -0.08f to 0.18f, -0.01f to 0.18f, 0.04f to 0.0f,
            0.70f to 0.0f, 0.74f to 0.16f, 0.81f to 0.16f, 0.81f to 0.09f, 0.88f to 0.09f, 0.88f to 0.21f, 0.96f to 0.21f, 1.05f to 0.08f, 1.25f to 0.0f,
        )
        WorldId.SNOWY_MOUNTAINS -> listOf(
            -0.25f to 0.0f, -0.16f to 0.16f, -0.07f to 0.05f, 0.02f to 0.14f, 0.11f to 0.03f, 0.22f to 0.10f, 0.32f to 0.0f,
            0.68f to 0.0f, 0.78f to 0.12f, 0.87f to 0.05f, 0.98f to 0.19f, 1.09f to 0.07f, 1.20f to 0.14f, 1.30f to 0.0f,
        )
        else -> listOf(
            -0.25f to 0.0f, -0.18f to 0.11f, -0.05f to 0.11f, 0.02f to 0.02f,
            0.12f to 0.02f, 0.17f to 0.07f, 0.26f to 0.07f, 0.31f to 0.0f,
            0.69f to 0.0f, 0.74f to 0.09f, 0.84f to 0.09f, 0.90f to 0.03f,
            0.99f to 0.13f, 1.15f to 0.13f, 1.25f to 0.0f,
        )
    }
    for ((nx, ny) in peaks) path.lineTo(w * nx + shift, baseY - size.height * ny)
    path.lineTo(w * 1.3f, baseY + 60f)
    path.close()
    drawPath(path, color = palette.mesaMid.copy(alpha = 0.48f))
}

private fun DrawScope.drawWorldFloor(
    palette: WorldPalette,
    world: WorldId,
    w: Float,
    h: Float,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    scrollZ: Float,
) {
    val floorYWorld = -4.2f
    val floorBottomY = h * 1.28f

    drawRect(
        brush = Brush.verticalGradient(listOf(palette.groundFar, palette.propMid, palette.groundNear), startY = horizonY, endY = floorBottomY),
        topLeft = Offset(-w * 0.25f, horizonY),
        size = Size(w * 1.5f, floorBottomY - horizonY),
    )

    val bandSpacing = 12f
    var zFar = 104f - (scrollZ % bandSpacing)
    while (zFar > 2.2f) {
        val zNear = (zFar - bandSpacing * (if (world == WorldId.NEON_CITY) 0.14f else 0.48f)).coerceAtLeast(1.8f)
        val y1 = horizonY - ((floorYWorld - camY) / zFar) * focal
        val y2 = horizonY - ((floorYWorld - camY) / zNear) * focal
        if (y2 > horizonY && y1 < floorBottomY) {
            val fog = (zFar / 105f).coerceIn(0f, 1f)
            val bandCol = if (world == WorldId.NEON_CITY) {
                lerp(palette.propRim, palette.fogColor, fog * 0.7f).copy(alpha = (1f - fog * 0.7f) * 0.36f)
            } else {
                lerp(palette.groundBandAlt, palette.fogColor, fog * 0.8f).copy(alpha = (1f - fog * 0.65f) * 0.55f)
            }
            drawRect(bandCol, Offset(-w * 0.25f, y1), Size(w * 1.5f, (y2 - y1).coerceAtLeast(1f)))
        }
        zFar -= bandSpacing
    }

    val laneXs = floatArrayOf(-10.5f, -5.2f, 0f, 5.2f, 10.5f)
    for (lx in laneXs) {
        val xFar = centerX + ((lx - camX) / 96f) * focal
        val yFar = horizonY - ((floorYWorld - camY) / 96f) * focal
        val xNear = centerX + ((lx - camX) / 2.2f) * focal
        val yNear = horizonY - ((floorYWorld - camY) / 2.2f) * focal
        val isCenter = lx == 0f
        val lineCol = if (world == WorldId.NEON_CITY && abs(lx) > 8f) {
            Color(0xFFFF38B8).copy(alpha = 0.52f)
        } else {
            palette.trackLane.copy(alpha = if (isCenter) 0.42f else 0.20f)
        }
        drawLine(lineCol, Offset(xFar, yFar), Offset(xNear, yNear), strokeWidth = if (isCenter) 2.4f else 1.8f)
    }

    val dashSpacing = 14f
    var dz = 98f - (scrollZ % dashSpacing)
    while (dz > 3f) {
        val dz2 = (dz - 4.5f).coerceAtLeast(2.2f)
        val p1 = Offset(centerX + (-camX / dz) * focal, horizonY - ((floorYWorld - camY) / dz) * focal)
        val p2 = Offset(centerX + (-camX / dz2) * focal, horizonY - ((floorYWorld - camY) / dz2) * focal)
        val fog = (dz / 98f).coerceIn(0f, 1f)
        drawLine(palette.propRim.copy(alpha = (1f - fog) * 0.32f), p1, p2, strokeWidth = (12f / dz * 8f).coerceIn(1.5f, 9f), cap = StrokeCap.Round)
        dz -= dashSpacing
    }
}

private fun DrawScope.drawWorldProp(
    prop: CanyonProp,
    palette: WorldPalette,
    world: WorldId,
    path: Path,
    accentPath: Path,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
) {
    val z = prop.z
    if (z <= 1.6f) return
    val zBack = z + prop.depth
    val halfW = prop.width * 0.5f
    val innerX = prop.x - prop.side * halfW
    val outerX = prop.x + prop.side * halfW
    val topY = prop.yBase + prop.height * (if (world == WorldId.NEON_CITY) 1.35f else 1.0f)
    val fog = ((z - 12f) / 96f).coerceIn(0f, 1f)

    val fxInner = centerX + ((innerX - camX) / z) * focal
    val fxOuter = centerX + ((outerX - camX) / z) * focal
    val fyBase = horizonY - ((prop.yBase - camY) / z) * focal
    val fyTop = horizonY - ((topY - camY) / z) * focal
    val bxInner = centerX + ((innerX - camX) / zBack) * focal
    val byBase = horizonY - ((prop.yBase - camY) / zBack) * focal
    val byTop = horizonY - ((topY - camY) / zBack) * focal

    val sideCol = lerp(if (prop.side < 0) palette.propSunlit else palette.propMid, palette.fogColor, fog * 0.85f)
    val frontCol = lerp(lerp(palette.propShadow, palette.propMid, prop.shadeBias * 0.65f), palette.fogColor, fog * 0.88f)
    val rimCol = lerp(palette.propRim, palette.fogColor, fog * 0.7f)

    accentPath.reset()
    accentPath.moveTo(fxInner, fyBase)
    accentPath.lineTo(fxInner, fyTop)
    accentPath.lineTo(bxInner, byTop)
    accentPath.lineTo(bxInner, byBase)
    accentPath.close()
    drawPath(accentPath, color = sideCol)

    path.reset()
    when (world) {
        WorldId.NEON_CITY -> {
            // Crisp vertical skyscrapers
            path.moveTo(fxInner, fyBase)
            path.lineTo(fxInner, fyTop)
            path.lineTo(fxOuter, fyTop)
            path.lineTo(fxOuter, fyBase)
        }
        WorldId.SNOWY_MOUNTAINS -> {
            // Sharp jagged alpine peaks
            val peakX = (fxInner + fxOuter) * 0.5f - prop.side * (fxOuter - fxInner) * 0.1f
            path.moveTo(fxInner, fyBase)
            path.lineTo(peakX, fyTop)
            path.lineTo(fxOuter, fyBase)
        }
        WorldId.DESERT_CANYON -> {
            when (prop.variant) {
                1 -> {
                    val tipX = (fxInner + fxOuter) * 0.5f - prop.side * (fxOuter - fxInner) * 0.12f
                    path.moveTo(fxInner, fyBase)
                    path.lineTo(fxInner + (fxOuter - fxInner) * 0.18f, fyTop + (fyBase - fyTop) * 0.25f)
                    path.lineTo(tipX, fyTop)
                    path.lineTo(fxOuter, fyBase)
                }
                2 -> {
                    val midX = (fxInner + fxOuter) * 0.52f
                    val stepY = fyTop + (fyBase - fyTop) * 0.34f
                    path.moveTo(fxInner, fyBase)
                    path.lineTo(fxInner, stepY)
                    path.lineTo(midX, stepY)
                    path.lineTo(midX, fyTop)
                    path.lineTo(fxOuter, fyTop)
                    path.lineTo(fxOuter, fyBase)
                }
                else -> {
                    val taper = (fxOuter - fxInner) * 0.12f
                    path.moveTo(fxInner, fyBase)
                    path.lineTo(fxInner + taper, fyTop)
                    path.lineTo(fxOuter - taper, fyTop)
                    path.lineTo(fxOuter, fyBase)
                }
            }
        }
        WorldId.ROADWAYS, WorldId.SPACE -> {
            path.moveTo(fxInner, fyBase)
            path.lineTo(fxInner, fyTop)
            path.lineTo(fxOuter, fyTop)
            path.lineTo(fxOuter, fyBase)
        }
    }
    path.close()
    drawPath(path, color = frontCol)

    val edgeCol = if (world == WorldId.NEON_CITY && prop.variant == 2) Color(0xFFFF38B8) else rimCol
    drawLine(edgeCol.copy(alpha = (1f - fog * 0.65f) * 0.85f), Offset(fxInner, fyTop), Offset(fxInner, fyBase), strokeWidth = (3f * (1f - fog * 0.5f)).coerceAtLeast(1.2f))

    // World-specific surface details
    if (world == WorldId.NEON_CITY && z < 72f) {
        val winCol = if (prop.shadeBias > 0.5f) Color(0xFF39F2FF) else Color(0xFFFF46C6)
        val rows = 4
        for (r in 1..rows) {
            val wy = fyTop + (fyBase - fyTop) * (r.toFloat() / (rows + 1))
            drawLine(winCol.copy(alpha = (1f - fog) * 0.45f), Offset(min(fxInner, fxOuter) + 3f, wy), Offset(max(fxInner, fxOuter) - 3f, wy), strokeWidth = 2.2f)
        }
    } else if (world == WorldId.DESERT_CANYON && prop.variant != 1 && z < 75f) {
        val strataY = fyTop + (fyBase - fyTop) * 0.45f
        drawLine(rimCol.copy(alpha = (1f - fog) * 0.26f), Offset(min(fxInner, fxOuter), strataY), Offset(max(fxInner, fxOuter), strataY), strokeWidth = 2f)
    } else if (world == WorldId.SNOWY_MOUNTAINS && z < 78f) {
        val capY = fyTop + (fyBase - fyTop) * 0.34f
        val peakX = (fxInner + fxOuter) * 0.5f - prop.side * (fxOuter - fxInner) * 0.1f
        drawLine(Color.White.copy(alpha = (1f - fog) * 0.65f), Offset(peakX, fyTop), Offset(fxInner + (peakX - fxInner) * 0.35f, capY), strokeWidth = 3f)
    }
}

private fun DrawScope.drawMovingObstacle(
    ob: MovingObstacle,
    palette: WorldPalette,
    world: WorldId,
    isCartoon: Boolean,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    timeSec: Float,
) {
    val z = ob.z
    if (z <= 1.8f) return
    val scale = focal / z
    val sx = centerX + ((ob.x - camX) / z) * focal
    val sy = horizonY - ((ob.y - camY) / z) * focal
    val hw = ob.halfWidth * scale
    val hh = ob.halfHeight * scale
    val fog = ((z - 22f) / 76f).coerceIn(0f, 0.75f)
    val closeWarn = ((22f - z) / 18f).coerceIn(0f, 1f)
    val pulse = 0.6f + 0.4f * sin(timeSec * 14f)

    val shadowY = horizonY - ((-4.15f - camY) / z) * focal
    drawOval((if (isCartoon) InkEspresso else Color.Black).copy(alpha = (1f - fog) * 0.28f), Offset(sx - hw * 1.1f, shadowY - hh * 0.14f), Size(hw * 2.2f, hh * 0.28f))

    if (isCartoon) {
        val corner = CornerRadius((scale * 0.34f).coerceIn(4f, 22f), (scale * 0.34f).coerceIn(4f, 22f))
        val outline = (scale * 0.13f).coerceIn(2.2f, 6f)
        val fillCol = lerp(Color(0xFF9C4D34), Color(0xFFFFB74D), closeWarn * 0.28f)
        drawRoundRect(fillCol, Offset(sx - hw, sy - hh), Size(hw * 2f, hh * 2f), corner)
        drawRoundRect(CreamHighlight.copy(alpha = 0.25f), Offset(sx - hw + outline, sy - hh + outline), Size((hw * 2f - outline * 2f).coerceAtLeast(1f), (hh * 0.45f).coerceAtLeast(1f)), corner)
        val stripeCol = lerp(SunbeamGold, BerryCoral, closeWarn)
        for (i in 0 until 3) {
            val frac = (i + 0.5f) / 3f
            val lx = sx - hw * 0.72f + frac * hw * 1.44f
            drawLine(stripeCol, Offset(lx - hw * 0.12f, sy + hh * 0.48f), Offset(lx + hw * 0.12f, sy - hh * 0.48f), strokeWidth = (scale * 0.22f).coerceIn(2f, 9f), cap = StrokeCap.Round)
        }
        drawRoundRect(InkEspresso, Offset(sx - hw, sy - hh), Size(hw * 2f, hh * 2f), corner, style = Stroke(outline))
        return
    }

    val bodyAlpha = if (world == WorldId.SNOWY_MOUNTAINS) 0.85f else if (world == WorldId.NEON_CITY) 0.68f else 1f
    val bodyCol = lerp(palette.obstacleBody, palette.fogColor, fog * 0.5f).copy(alpha = bodyAlpha)
    drawRoundRect(bodyCol, Offset(sx - hw, sy - hh), Size(hw * 2f, hh * 2f), CornerRadius(scale * 0.22f, scale * 0.22f))

    val borderCol = lerp(palette.obstacleAccent, palette.obstacleWarning, closeWarn)
    drawRoundRect(borderCol.copy(alpha = (1f - fog * 0.4f) * (0.65f + 0.35f * pulse)), Offset(sx - hw, sy - hh), Size(hw * 2f, hh * 2f), CornerRadius(scale * 0.22f, scale * 0.22f), style = Stroke((scale * 0.14f).coerceIn(2f, 8f)))

    for (i in 0 until 3) {
        val frac = (i + 0.5f) / 3f
        val lx = sx - hw * 0.72f + frac * hw * 1.44f
        drawLine(borderCol.copy(alpha = 0.55f * (1f - fog * 0.5f)), Offset(lx - hw * 0.12f, sy + hh * 0.5f), Offset(lx + hw * 0.12f, sy - hh * 0.5f), strokeWidth = (scale * 0.16f).coerceIn(1.5f, 6f), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawEnemyShadow(drone: EnemyUnit, isCartoon: Boolean, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float) {
    if (drone.z <= 2f) return
    val sx = centerX + ((drone.x - camX) / drone.z) * focal
    val sy = horizonY - ((-4.15f - camY) / drone.z) * focal
    val scale = focal / drone.z
    val rx = scale * drone.radius * 0.95f
    val ry = scale * drone.radius * 0.22f
    drawOval((if (isCartoon) InkEspresso else Color.Black).copy(alpha = (1f - (drone.z / 95f).coerceIn(0f, 1f)) * 0.26f), Offset(sx - rx, sy - ry), Size(rx * 2f, ry * 2f))
}

private fun DrawScope.drawScoutDrone(drone: EnemyUnit, palette: WorldPalette, isLocked: Boolean, isCartoon: Boolean, path: Path, accentPath: Path, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float, timeSec: Float) {
    val z = drone.z; if (z <= 2f) return
    val sx = centerX + ((drone.x - camX) / z) * focal
    val sy = horizonY - ((drone.y - camY) / z) * focal
    val r = (drone.radius / z) * focal
    val fog = ((z - 25f) / 70f).coerceIn(0f, 0.72f)
    val dynamicBankDeg = Math.toDegrees(drone.bankRad.toDouble()).toFloat() + sin(drone.bobPhase) * 7f
    rotate(degrees = dynamicBankDeg, pivot = Offset(sx, sy)) {
        val hullCol = if (drone.hitFlash > 0.25f) CreamHighlight else if (isCartoon) Color(0xFF49303B) else lerp(DesertCanyonPalette.enemyHull, palette.fogColor, fog * 0.5f)
        val wingCol = if (drone.hitFlash > 0.25f) SunbeamGold else if (isCartoon) BerryCoral else lerp(DesertCanyonPalette.enemyWing, palette.fogColor, fog * 0.42f)
        val outlineW = (r * 0.11f).coerceIn(2f, 5.5f)
        path.reset(); path.moveTo(sx - r * 1.15f, sy - r * 0.22f); path.lineTo(sx - r * 0.32f, sy - r * 0.42f); path.lineTo(sx + r * 0.32f, sy - r * 0.42f); path.lineTo(sx + r * 1.15f, sy - r * 0.22f); path.lineTo(sx + r * 0.92f, sy + r * 0.38f); path.lineTo(sx + r * 0.28f, sy + r * 0.16f); path.lineTo(sx - r * 0.28f, sy + r * 0.16f); path.lineTo(sx - r * 0.92f, sy + r * 0.38f); path.close(); drawPath(path, wingCol)
        if (isCartoon) drawPath(path, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))
        accentPath.reset(); accentPath.moveTo(sx, sy - r * 0.58f); accentPath.lineTo(sx + r * 0.48f, sy); accentPath.lineTo(sx, sy + r * 0.54f); accentPath.lineTo(sx - r * 0.48f, sy); accentPath.close(); drawPath(accentPath, hullCol)
        if (isCartoon) drawPath(accentPath, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))
        drawLine(if (isCartoon) SunbeamGold else DesertCanyonPalette.enemyTrim, Offset(sx - r * 0.95f, sy - r * 0.08f), Offset(sx - r * 0.48f, sy - r * 0.22f), (r * 0.11f).coerceAtLeast(1.5f), StrokeCap.Round)
        drawLine(if (isCartoon) SunbeamGold else DesertCanyonPalette.enemyTrim, Offset(sx + r * 0.95f, sy - r * 0.08f), Offset(sx + r * 0.48f, sy - r * 0.22f), (r * 0.11f).coerceAtLeast(1.5f), StrokeCap.Round)
        val tr = (r * 0.17f * (0.78f + sin(timeSec * 42f + drone.id) * 0.22f)).coerceAtLeast(2f)
        if (isCartoon) {
            drawCircle(InkEspresso, tr * 1.15f, Offset(sx - r * 0.56f, sy + r * 0.22f))
            drawCircle(SunbeamGold, tr * 0.9f, Offset(sx - r * 0.56f, sy + r * 0.22f))
            drawCircle(InkEspresso, tr * 1.15f, Offset(sx + r * 0.56f, sy + r * 0.22f))
            drawCircle(SunbeamGold, tr * 0.9f, Offset(sx + r * 0.56f, sy + r * 0.22f))
        } else {
            drawCircle(DesertCanyonPalette.enemyLaserGlow, tr * 1.4f, Offset(sx - r * 0.56f, sy + r * 0.22f))
            drawCircle(DesertCanyonPalette.enemyCore, tr * 0.75f, Offset(sx - r * 0.56f, sy + r * 0.22f))
            drawCircle(DesertCanyonPalette.enemyLaserGlow, tr * 1.4f, Offset(sx + r * 0.56f, sy + r * 0.22f))
            drawCircle(DesertCanyonPalette.enemyCore, tr * 0.75f, Offset(sx + r * 0.56f, sy + r * 0.22f))
        }
        drawTelegraphGlow(sx, sy, r, drone.telegraphCharge, if (isCartoon) SunbeamGold else palette.bossCore, isCartoon)
    }
    drawLockAndHealthBar(sx, sy, r, drone, isLocked, isCartoon, path, timeSec)
}

private fun DrawScope.drawInterceptorDrone(drone: EnemyUnit, palette: WorldPalette, isLocked: Boolean, isCartoon: Boolean, path: Path, accentPath: Path, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float, timeSec: Float) {
    val z = drone.z; if (z <= 2f) return
    val sx = centerX + ((drone.x - camX) / z) * focal
    val sy = horizonY - ((drone.y - camY) / z) * focal
    val r = (drone.radius / z) * focal
    val fog = ((z - 25f) / 70f).coerceIn(0f, 0.72f)
    val dynamicBankDeg = Math.toDegrees(drone.bankRad.toDouble()).toFloat() + sin(drone.bobPhase) * 12f
    rotate(degrees = dynamicBankDeg, pivot = Offset(sx, sy)) {
        val wingCol = if (drone.hitFlash > 0.25f) CreamHighlight else if (isCartoon) Color(0xFF9C54C7) else lerp(DesertCanyonPalette.interceptorWing, palette.fogColor, fog * 0.42f)
        val hullCol = if (drone.hitFlash > 0.25f) SunbeamGold else if (isCartoon) Color(0xFF3E294A) else lerp(DesertCanyonPalette.interceptorHull, palette.fogColor, fog * 0.52f)
        val outlineW = (r * 0.11f).coerceIn(2f, 5.5f)
        path.reset(); path.moveTo(sx, sy - r * 0.72f); path.lineTo(sx + r * 1.38f, sy + r * 0.28f); path.lineTo(sx + r * 0.48f, sy + r * 0.08f); path.lineTo(sx, sy + r * 0.46f); path.lineTo(sx - r * 0.48f, sy + r * 0.08f); path.lineTo(sx - r * 1.38f, sy + r * 0.28f); path.close(); drawPath(path, wingCol)
        if (isCartoon) drawPath(path, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))
        accentPath.reset(); accentPath.moveTo(sx, sy - r * 0.85f); accentPath.lineTo(sx + r * 0.34f, sy + r * 0.12f); accentPath.lineTo(sx, sy + r * 0.56f); accentPath.lineTo(sx - r * 0.34f, sy + r * 0.12f); accentPath.close(); drawPath(accentPath, hullCol)
        if (isCartoon) drawPath(accentPath, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))
        drawLine(if (isCartoon) SunbeamGold else DesertCanyonPalette.interceptorTrim, Offset(sx - r * 1.1f, sy + r * 0.16f), Offset(sx - r * 0.22f, sy - r * 0.35f), (r * 0.10f).coerceAtLeast(1.5f), StrokeCap.Round)
        drawLine(if (isCartoon) SunbeamGold else DesertCanyonPalette.interceptorTrim, Offset(sx + r * 1.1f, sy + r * 0.16f), Offset(sx + r * 0.22f, sy - r * 0.35f), (r * 0.10f).coerceAtLeast(1.5f), StrokeCap.Round)
        drawTelegraphGlow(sx, sy, r, drone.telegraphCharge, if (isCartoon) SunbeamGold else palette.bossCore, isCartoon)
    }
    drawLockAndHealthBar(sx, sy, r, drone, isLocked, isCartoon, path, timeSec)
}

private fun DrawScope.drawTurret(turret: EnemyUnit, palette: WorldPalette, isLocked: Boolean, isCartoon: Boolean, path: Path, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float, timeSec: Float) {
    val z = turret.z; if (z <= 2f) return
    val sx = centerX + ((turret.x - camX) / z) * focal
    val sy = horizonY - ((turret.y - camY) / z) * focal
    val r = (turret.radius / z) * focal
    val fog = ((z - 25f) / 72f).coerceIn(0f, 0.72f)
    val baseCol = if (turret.hitFlash > 0.25f) CreamHighlight else if (isCartoon) Color(0xFF6B4D42) else lerp(DesertCanyonPalette.turretBase, palette.fogColor, fog * 0.52f)
    val armorCol = if (turret.hitFlash > 0.25f) SunbeamGold else if (isCartoon) TangerinePop else lerp(DesertCanyonPalette.turretArmor, palette.fogColor, fog * 0.45f)
    val outlineW = (r * 0.11f).coerceIn(2f, 5.5f)
    path.reset(); path.moveTo(sx - r * 0.95f, sy + r * 0.95f); path.lineTo(sx - r * 0.65f, sy - r * 0.05f); path.lineTo(sx + r * 0.65f, sy - r * 0.05f); path.lineTo(sx + r * 0.95f, sy + r * 0.95f); path.close(); drawPath(path, baseCol)
    if (isCartoon) drawPath(path, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))
    drawRoundRect(armorCol, Offset(sx - r * 0.68f, sy - r * 0.62f), Size(r * 1.36f, r * 0.72f), CornerRadius(r * 0.25f, r * 0.25f))
    if (isCartoon) drawRoundRect(InkEspresso, Offset(sx - r * 0.68f, sy - r * 0.62f), Size(r * 1.36f, r * 0.72f), CornerRadius(r * 0.25f, r * 0.25f), style = Stroke(outlineW))
    drawLine(InkEspresso, Offset(sx - r * 0.34f, sy - r * 0.26f), Offset(sx - r * 0.34f, sy + r * 0.05f), (r * 0.2f).coerceAtLeast(3f), StrokeCap.Round)
    drawLine(InkEspresso, Offset(sx + r * 0.34f, sy - r * 0.26f), Offset(sx + r * 0.34f, sy + r * 0.05f), (r * 0.2f).coerceAtLeast(3f), StrokeCap.Round)
    drawTelegraphGlow(sx, sy - r * 0.25f, r * 1.15f, turret.telegraphCharge, if (isCartoon) SunbeamGold else palette.bossCore, isCartoon)
    drawLockAndHealthBar(sx, sy, r, turret, isLocked, isCartoon, path, timeSec)
}

private fun DrawScope.drawMiniBoss(boss: EnemyUnit, palette: WorldPalette, isLocked: Boolean, isCartoon: Boolean, path: Path, accentPath: Path, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float, timeSec: Float) {
    val z = boss.z; if (z <= 2f) return
    val sx = centerX + ((boss.x - camX) / z) * focal
    val sy = horizonY - ((boss.y - camY) / z) * focal
    val r = (boss.radius / z) * focal
    rotate(degrees = sin(boss.bobPhase * 0.8f) * 6f, pivot = Offset(sx, sy)) {
        val hullCol = if (boss.hitFlash > 0.25f) CreamHighlight else if (isCartoon) Color(0xFF49303B) else palette.bossHull
        val armorCol = if (boss.hitFlash > 0.25f) SunbeamGold else if (isCartoon) BerryCoral else palette.bossArmor
        val outlineW = (r * 0.09f).coerceIn(3f, 7f)
        path.reset(); path.moveTo(sx - r * 1.25f, sy - r * 0.14f); path.lineTo(sx - r * 0.88f, sy - r * 0.44f); path.lineTo(sx - r * 0.38f, sy - r * 0.38f); path.lineTo(sx, sy - r * 0.62f); path.lineTo(sx + r * 0.38f, sy - r * 0.38f); path.lineTo(sx + r * 0.88f, sy - r * 0.44f); path.lineTo(sx + r * 1.25f, sy - r * 0.14f); path.lineTo(sx + r * 1.08f, sy + r * 0.44f); path.lineTo(sx + r * 0.48f, sy + r * 0.28f); path.lineTo(sx, sy + r * 0.56f); path.lineTo(sx - r * 0.48f, sy + r * 0.28f); path.lineTo(sx - r * 1.08f, sy + r * 0.44f); path.close(); drawPath(path, armorCol)
        if (isCartoon) drawPath(path, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))
        accentPath.reset(); accentPath.moveTo(sx, sy - r * 0.58f); accentPath.lineTo(sx + r * 0.56f, sy); accentPath.lineTo(sx, sy + r * 0.48f); accentPath.lineTo(sx - r * 0.56f, sy); accentPath.close(); drawPath(accentPath, hullCol)
        if (isCartoon) drawPath(accentPath, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))
        drawLine(if (isCartoon) SunbeamGold else palette.bossTrim, Offset(sx - r * 1.06f, sy + r * 0.05f), Offset(sx - r * 0.56f, sy - r * 0.14f), (r * 0.08f).coerceAtLeast(3f), StrokeCap.Round)
        drawLine(if (isCartoon) SunbeamGold else palette.bossTrim, Offset(sx + r * 1.06f, sy + r * 0.05f), Offset(sx + r * 0.56f, sy - r * 0.14f), (r * 0.08f).coerceAtLeast(3f), StrokeCap.Round)
        val podR = r * 0.16f * (0.8f + sin(timeSec * 22f) * 0.2f)
        drawCircle(DesertCanyonPalette.enemyLaserGlow, podR * 1.5f, Offset(sx - r * 0.78f, sy + r * 0.16f))
        drawCircle(palette.bossCore, podR * 0.7f, Offset(sx - r * 0.78f, sy + r * 0.16f))
        drawCircle(DesertCanyonPalette.enemyLaserGlow, podR * 1.5f, Offset(sx + r * 0.78f, sy + r * 0.16f))
        drawCircle(palette.bossCore, podR * 0.7f, Offset(sx + r * 0.78f, sy + r * 0.16f))
        drawTelegraphGlow(sx, sy, r * 0.9f, boss.telegraphCharge, if (isCartoon) SunbeamGold else palette.bossCore, isCartoon)
    }
    if (isLocked) {
        val lockR = r * 0.95f + sin(timeSec * 16f) * 4f
        path.reset(); path.moveTo(sx, sy - lockR); path.lineTo(sx + lockR, sy); path.lineTo(sx, sy + lockR); path.lineTo(sx - lockR, sy); path.close()
        if (isCartoon) drawPath(path, InkEspresso, style = Stroke(7f, join = StrokeJoin.Round))
        drawPath(path, if (isCartoon) SunbeamGold else DesertCanyonPalette.lockReticle.copy(alpha = 0.9f), style = Stroke(3.8f))
    }
}

private fun DrawScope.drawTelegraphGlow(sx: Float, sy: Float, r: Float, charge: Float, ringCol: Color, isCartoon: Boolean) {
    val eyeRadius = (r * 0.22f * (1f + charge * 1.15f)).coerceAtLeast(2.4f)
    if (isCartoon) {
        drawCircle(InkEspresso, eyeRadius * 1.25f + 2f, Offset(sx, sy))
        drawCircle(lerp(SunbeamGold, BerryCoral, charge), eyeRadius * 1.15f, Offset(sx, sy))
        drawCircle(CreamHighlight, eyeRadius * 0.42f, Offset(sx - eyeRadius * 0.3f, sy - eyeRadius * 0.3f))
    } else {
        drawCircle(DesertCanyonPalette.enemyLaserGlow.copy(alpha = 0.52f + charge * 0.45f), eyeRadius * 1.85f, Offset(sx, sy))
        drawCircle(Color(0xFFFFF3E0), eyeRadius * 0.65f, Offset(sx, sy))
    }
    if (charge > 0.05f) {
        drawCircle(ringCol.copy(alpha = charge * 0.95f), r * (1.28f - charge * 0.72f), Offset(sx, sy), style = Stroke(3f + charge * 3f))
    }
}

private fun DrawScope.drawLockAndHealthBar(sx: Float, sy: Float, r: Float, unit: EnemyUnit, isLocked: Boolean, isCartoon: Boolean, path: Path, timeSec: Float) {
    if (isLocked) {
        val lockR = r * 1.38f + sin(timeSec * 16f) * 3f
        path.reset(); path.moveTo(sx, sy - lockR); path.lineTo(sx + lockR, sy); path.lineTo(sx, sy + lockR); path.lineTo(sx - lockR, sy); path.close()
        if (isCartoon) drawPath(path, InkEspresso, style = Stroke(6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(path, if (isCartoon) SunbeamGold else DesertCanyonPalette.lockReticle.copy(alpha = 0.92f), style = Stroke(3.2f, cap = StrokeCap.Round))
    }
    if (unit.hp < unit.maxHp) {
        val bw = (r * 1.65f).coerceIn(32f, 80f)
        val bh = if (isCartoon) 8f else 5f
        val bx = sx - bw * 0.5f; val by = sy - r * 1.12f
        val pct = (unit.hp.toFloat() / unit.maxHp.toFloat()).coerceIn(0f, 1f)
        drawRoundRect(if (isCartoon) InkEspresso else Color.Black.copy(alpha = 0.55f), Offset(bx, by), Size(bw, bh), CornerRadius(bh * 0.5f, bh * 0.5f))
        drawRoundRect(if (isCartoon) BerryCoral else DesertCanyonPalette.enemyTrim, Offset(bx + 1.5f, by + 1.5f), Size(((bw - 3f) * pct).coerceAtLeast(0f), bh - 3f), CornerRadius(bh * 0.5f, bh * 0.5f))
    }
}

private fun DrawScope.drawProjectile(p: Projectile, skin: DroneSkin, isCartoon: Boolean, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float) {
    if (p.z <= 1.2f) return
    val z1 = p.z.coerceAtLeast(1.2f); val z0 = p.prevZ.coerceAtLeast(1.2f)
    val x1 = centerX + ((p.x - camX) / z1) * focal; val y1 = horizonY - ((p.y - camY) / z1) * focal
    val x0 = centerX + ((p.prevX - camX) / z0) * focal; val y0 = horizonY - ((p.prevY - camY) / z0) * focal
    if (p.fromPlayer) {
        val w = (focal / z1 * 0.24f).coerceIn(3f, 13f)
        if (isCartoon) {
            drawLine(InkEspresso, Offset(x0, y0), Offset(x1, y1), w * 2.2f + 4f, StrokeCap.Round)
            drawLine(SkyTeal, Offset(x0, y0), Offset(x1, y1), w * 1.9f, StrokeCap.Round)
            drawLine(CreamHighlight, Offset(x0, y0), Offset(x1, y1), w * 0.8f, StrokeCap.Round)
        } else {
            drawLine(skin.laserColor.copy(alpha = 0.72f), Offset(x0, y0), Offset(x1, y1), w * 2.1f, StrokeCap.Round)
            drawLine(Color.White, Offset(x0, y0), Offset(x1, y1), w * 0.9f, StrokeCap.Round)
        }
    } else {
        val r = (focal / z1 * (if (p.isHeavy) 0.58f else 0.42f)).coerceIn(5f, 32f)
        if (isCartoon) {
            drawCircle(InkEspresso, r * 1.38f + 3f, Offset(x1, y1))
            drawCircle(BerryCoral, r * 1.32f, Offset(x1, y1))
            drawCircle(SunbeamGold, r * 0.82f, Offset(x1, y1))
            drawCircle(CreamHighlight, r * 0.36f, Offset(x1 - r * 0.25f, y1 - r * 0.25f))
        } else {
            drawCircle(Brush.radialGradient(listOf(DesertCanyonPalette.enemyLaserCore, DesertCanyonPalette.enemyLaserGlow, Color.Transparent), Offset(x1, y1), r * 2.15f), r * 2.15f, Offset(x1, y1))
        }
    }
}

private fun DrawScope.drawParticle(pt: Particle, palette: WorldPalette, world: WorldId, isCartoon: Boolean, path: Path, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float) {
    if (pt.z <= 1.2f) return
    val sx = centerX + ((pt.x - camX) / pt.z) * focal
    val sy = horizonY - ((pt.y - camY) / pt.z) * focal
    val lifeRatio = (pt.life / pt.maxLife).coerceIn(0f, 1f)
    val scale = focal / pt.z
    when (pt.kind) {
        ParticleKind.SPARK -> {
            val sr = (pt.size * scale).coerceIn(2.5f, 15f)
            if (isCartoon) drawCircle(InkEspresso.copy(alpha = lifeRatio), sr + 2f, Offset(sx, sy))
            drawCircle(lerp(TangerinePop, SunbeamGold, pt.warmTint).copy(alpha = lifeRatio), sr, Offset(sx, sy))
        }
        ParticleKind.DEBRIS -> {
            val s = (pt.size * scale).coerceIn(3.5f, 22f)
            rotate(degrees = pt.rotDeg, pivot = Offset(sx, sy)) {
                path.reset(); path.moveTo(sx - s, sy - s * 0.5f); path.lineTo(sx + s * 0.9f, sy - s * 0.25f); path.lineTo(sx + s * 0.35f, sy + s * 0.85f); path.lineTo(sx - s * 0.6f, sy + s * 0.4f); path.close()
                drawPath(path, lerp(Color(0xFF49303B), TangerinePop, pt.warmTint * lifeRatio * 0.7f).copy(alpha = lifeRatio))
                if (isCartoon) drawPath(path, InkEspresso.copy(alpha = lifeRatio), style = Stroke(2.4f, join = StrokeJoin.Round))
            }
        }
        ParticleKind.SMOKE -> {
            val sr = (pt.size * scale * (1.8f - lifeRatio * 0.7f)).coerceIn(7f, 64f)
            if (isCartoon) {
                drawCircle(CreamHighlight.copy(alpha = lifeRatio * 0.85f), sr, Offset(sx, sy))
                drawCircle(InkEspresso.copy(alpha = lifeRatio * 0.68f), sr, Offset(sx, sy), style = Stroke(2.8f))
            } else {
                drawCircle(Color(0xFF3E2920).copy(alpha = lifeRatio * 0.55f), sr, Offset(sx, sy))
            }
        }
        ParticleKind.SHOCKWAVE -> {
            if (isCartoon) {
                drawComicBurst(sx, sy, (pt.size * scale * 0.65f).coerceAtLeast(18f), lifeRatio, path)
            } else {
                drawCircle(Color(0xFFFFB86B).copy(alpha = lifeRatio * 0.85f), (pt.size * scale * (0.25f + (1f - lifeRatio) * 1.4f)).coerceAtLeast(4f), Offset(sx, sy), style = Stroke((8f * lifeRatio).coerceAtLeast(1.5f)))
            }
        }
        ParticleKind.MUZZLE -> {
            val r = (pt.size * scale * (0.5f + (1f - lifeRatio) * 0.8f)).coerceAtLeast(4f)
            if (isCartoon) {
                drawCircle(SunbeamGold.copy(alpha = lifeRatio), r * 0.85f, Offset(sx, sy))
                drawCircle(CreamHighlight.copy(alpha = lifeRatio), r * 0.45f, Offset(sx, sy))
            } else {
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = lifeRatio), Color(0xFFFFA94D).copy(alpha = lifeRatio * 0.75f), Color.Transparent), Offset(sx, sy), r), r, Offset(sx, sy))
            }
        }
        ParticleKind.DUST -> {
            if (world == WorldId.SNOWY_MOUNTAINS) {
                drawCircle(palette.ambientParticleColor.copy(alpha = lifeRatio * 0.65f), (pt.size * scale).coerceIn(1.5f, 6f), Offset(sx, sy))
            } else if (isCartoon) {
                val r = (pt.size * scale).coerceIn(2f, 7f)
                drawCircle(CreamHighlight.copy(alpha = lifeRatio * 0.55f), r, Offset(sx, sy))
            } else {
                val r = (pt.size * scale).coerceIn(1.2f, 5f)
                drawLine(palette.ambientParticleColor.copy(alpha = lifeRatio * 0.36f), Offset(sx, sy), Offset(sx + (sx - centerX) * 0.045f, sy + (sy - horizonY) * 0.045f), r, StrokeCap.Round)
            }
        }
    }
}

private fun DrawScope.drawScorePopup(pop: ScorePopup, paint: Paint, strokePaint: Paint, isCartoon: Boolean, centerX: Float, horizonY: Float, focal: Float, camX: Float, camY: Float) {
    val sx = centerX + ((pop.x - camX) / pop.z) * focal
    val sy = horizonY - ((pop.y - camY) / pop.z) * focal
    val lifeRatio = (pop.life / pop.maxLife).coerceIn(0f, 1f)
    val tSize = (if (pop.isComboBoost) 42f else 34f) * (0.94f + (1f - lifeRatio) * 0.18f)
    val alphaInt = (lifeRatio * 255).toInt().coerceIn(0, 255)
    if (isCartoon) {
        strokePaint.textSize = tSize
        strokePaint.alpha = alphaInt
        drawContext.canvas.nativeCanvas.drawText(pop.text, sx, sy, strokePaint)
    }
    paint.textSize = tSize
    paint.color = if (pop.isComboBoost) SunbeamGold.toArgb() else CreamHighlight.toArgb()
    paint.alpha = alphaInt
    drawContext.canvas.nativeCanvas.drawText(pop.text, sx, sy, paint)
}

private fun DrawScope.drawBoostSpeedLines(w: Float, h: Float, centerX: Float, horizonY: Float, boostBlend: Float, boostColor: Color, timeSec: Float) {
    val count = 22
    val maxR = max(w, h) * 0.65f
    for (i in 0 until count) {
        val angle = (i.toFloat() / count) * (2f * PI.toFloat()) + sin(i * 7.1f) * 0.08f
        val cycle = (timeSec * 3.8f + i * 0.27f) % 1f
        val rStart = maxR * (0.28f + cycle * 0.48f)
        val rEnd = rStart + maxR * (0.14f + 0.12f * boostBlend)
        val alpha = sin(cycle * PI.toFloat()).coerceIn(0f, 1f) * boostBlend * 0.65f
        drawLine(if (i % 3 == 0) CreamHighlight.copy(alpha = alpha) else boostColor.copy(alpha = alpha), Offset(centerX + cos(angle) * rStart, horizonY + sin(angle) * rStart), Offset(centerX + cos(angle) * rEnd, horizonY + sin(angle) * rEnd), 3.2f + (i % 2) * 1.8f, StrokeCap.Round)
    }
}

private fun DrawScope.drawWingGunPods(w: Float, h: Float, aimX: Float, muzzleLeft: Float, muzzleRight: Float, path: Path, skin: DroneSkin, boostBlend: Float) {
    val swayX = -aimX * 26f
    val rL = muzzleLeft * 12f; val rR = muzzleRight * 12f
    val accent = lerp(skin.laserColor, skin.boostColor, boostBlend)

    path.reset(); path.moveTo(w * 0.08f + swayX, h + 12f); path.lineTo(w * 0.145f + swayX, h - 42f + rL); path.lineTo(w * 0.19f + swayX, h - 38f + rL); path.lineTo(w * 0.175f + swayX, h + 12f); path.close(); drawPath(path, skin.podColor.copy(alpha = 0.94f))
    drawLine(accent.copy(alpha = 0.48f + muzzleLeft * 0.52f), Offset(w * 0.155f + swayX, h - 40f + rL), Offset(w * 0.16f + swayX, h - 8f + rL), 3.4f, StrokeCap.Round)
    if (muzzleLeft > 0.05f) drawCircle(Brush.radialGradient(listOf(Color.White, accent, Color.Transparent), Offset(w * 0.168f + swayX, h - 46f + rL), 44f * muzzleLeft), 44f * muzzleLeft, Offset(w * 0.168f + swayX, h - 46f + rL))

    path.reset(); path.moveTo(w * 0.92f + swayX, h + 12f); path.lineTo(w * 0.855f + swayX, h - 42f + rR); path.lineTo(w * 0.81f + swayX, h - 38f + rR); path.lineTo(w * 0.825f + swayX, h + 12f); path.close(); drawPath(path, skin.podColor.copy(alpha = 0.94f))
    drawLine(accent.copy(alpha = 0.48f + muzzleRight * 0.52f), Offset(w * 0.845f + swayX, h - 40f + rR), Offset(w * 0.84f + swayX, h - 8f + rR), 3.4f, StrokeCap.Round)
    if (muzzleRight > 0.05f) drawCircle(Brush.radialGradient(listOf(Color.White, accent, Color.Transparent), Offset(w * 0.832f + swayX, h - 46f + rR), 44f * muzzleRight), 44f * muzzleRight, Offset(w * 0.832f + swayX, h - 46f + rR))
}

private fun DrawScope.drawFpvReticleAndHorizon(centerX: Float, horizonY: Float, focal: Float, aimX: Float, aimY: Float, lockPulse: Float, hitMarker: Float, reticleIdleColor: Color, isCartoon: Boolean, bankDeg: Float, timeSec: Float) {
    rotate(degrees = bankDeg * 0.65f, pivot = Offset(centerX, horizonY)) {
        val c = if (isCartoon) InkEspresso.copy(alpha = 0.28f) else Color(0xFFFFF4E6).copy(alpha = 0.22f)
        drawLine(c, Offset(centerX - 74f, horizonY), Offset(centerX - 46f, horizonY), if (isCartoon) 2.8f else 1.6f, cap = StrokeCap.Round)
        drawLine(c, Offset(centerX + 46f, horizonY), Offset(centerX + 74f, horizonY), if (isCartoon) 2.8f else 1.6f, cap = StrokeCap.Round)
    }
    val rx = centerX + aimX * focal; val ry = horizonY - aimY * focal
    val color = lerp(reticleIdleColor, if (isCartoon) SunbeamGold else DesertCanyonPalette.lockReticle, lockPulse)
    val baseR = 26f + lockPulse * 6f + sin(timeSec * 14f) * (if (lockPulse > 0.2f) 2f else 0f)
    if (isCartoon) {
        val inkStroke = Stroke(width = 6.2f + lockPulse * 1.6f, cap = StrokeCap.Round)
        for (start in listOf(22f, 112f, 202f, 292f)) {
            drawArc(InkEspresso.copy(alpha = 0.85f), start, 48f + lockPulse * 18f, false, Offset(rx - baseR, ry - baseR), Size(baseR * 2f, baseR * 2f), style = inkStroke)
        }
    }
    val arcStroke = Stroke(width = (if (isCartoon) 3.4f else 2.6f) + lockPulse * 1.4f, cap = StrokeCap.Round)
    for (start in listOf(22f, 112f, 202f, 292f)) {
        drawArc(color.copy(alpha = 0.94f), start, 48f + lockPulse * 18f, false, Offset(rx - baseR, ry - baseR), Size(baseR * 2f, baseR * 2f), style = arcStroke)
    }
    if (isCartoon) drawCircle(InkEspresso, 6f, Offset(rx, ry))
    drawCircle(color, 3.6f, Offset(rx, ry))
    if (hitMarker > 0.05f) {
        val col = CreamHighlight.copy(alpha = hitMarker)
        for (angDeg in listOf(45.0, 135.0, 225.0, 315.0)) {
            val rad = angDeg * PI / 180.0
            if (isCartoon) {
                drawLine(InkEspresso.copy(alpha = hitMarker), Offset(rx + (cos(rad) * 9f).toFloat(), ry + (sin(rad) * 9f).toFloat()), Offset(rx + (cos(rad) * 21f).toFloat(), ry + (sin(rad) * 21f).toFloat()), 6f, StrokeCap.Round)
            }
            drawLine(col, Offset(rx + (cos(rad) * 9f).toFloat(), ry + (sin(rad) * 9f).toFloat()), Offset(rx + (cos(rad) * 21f).toFloat(), ry + (sin(rad) * 21f).toFloat()), 3.4f, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawVignetteAndDamage(w: Float, h: Float, damageFlash: Float, boostBlend: Float, boostColor: Color, isCartoon: Boolean) {
    val vigAlpha = if (isCartoon) 0.18f else 0.42f
    drawRect(Brush.radialGradient(listOf(Color.Transparent, InkEspresso.copy(alpha = vigAlpha)), Offset(w * 0.5f, h * 0.48f), max(w, h) * 0.72f), size = Size(w, h))
    if (boostBlend > 0.04f) drawRect(Brush.radialGradient(listOf(Color.Transparent, boostColor.copy(alpha = boostBlend * 0.20f)), Offset(w * 0.5f, h * 0.5f), max(w, h) * 0.65f), size = Size(w, h))
    if (damageFlash > 0.02f) drawRect(Brush.radialGradient(listOf(Color.Transparent, BerryCoral.copy(alpha = damageFlash * 0.55f)), Offset(w * 0.5f, h * 0.5f), max(w, h) * 0.62f), size = Size(w, h))
}
