package com.example.game.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.example.game.assets.DroneSkin
import com.example.game.model.DroneTrailSample
import com.example.game.model.PlayerState
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.TangerinePop
import kotlin.math.cos
import kotlin.math.sin

private const val FLOOR_Y_WORLD = -4.2f

/**
 * Draws the player drone's ground shadow straight below it so height and lateral lane position read unmistakably.
 */
internal fun DrawScope.drawPlayerDroneShadow(
    player: PlayerState,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    isCartoon: Boolean,
) {
    val z = player.droneZ.coerceAtLeast(2f)
    val sx = centerX + ((player.droneX - camX) / z) * focal
    val sy = horizonY - ((FLOOR_Y_WORLD - camY) / z) * focal
    val scale = focal / z
    val heightAboveFloor = (player.droneY - FLOOR_Y_WORLD).coerceIn(0.6f, 10f)
    val sizeFactor = (1.28f - heightAboveFloor * 0.085f).coerceIn(0.45f, 1.15f)
    val alphaFactor = (0.36f - heightAboveFloor * 0.022f).coerceIn(0.14f, 0.34f)
    val rx = scale * 1.95f * sizeFactor
    val ry = scale * 0.42f * sizeFactor

    drawOval(
        color = (if (isCartoon) InkEspresso else Color.Black).copy(alpha = alphaFactor),
        topLeft = Offset(sx - rx, sy - ry),
        size = Size(rx * 2f, ry * 2f),
    )
}

/**
 * Draws smooth twin wingtip/thruster ribbons trailing behind the third-person drone as it banks and boosts.
 */
internal fun DrawScope.drawPlayerThrusterTrails(
    samples: Array<DroneTrailSample>,
    activeSkin: DroneSkin,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    isCartoon: Boolean,
) {
    val nozzleOffset = 0.62f
    for (side in -1..1 step 2) {
        var prevX = 0f
        var prevY = 0f
        var hasPrev = false

        for (i in 0 until samples.size) {
            val s = samples[i]
            if (!s.active || s.z < 1.1f) {
                hasPrev = false
                continue
            }
            val cosB = cos(s.bankRad)
            val sinB = sin(s.bankRad)
            val wx = s.x + side * nozzleOffset * cosB
            val wy = s.y + side * nozzleOffset * sinB - 0.06f
            val sx = centerX + ((wx - camX) / s.z) * focal
            val sy = horizonY - ((wy - camY) / s.z) * focal

            if (hasPrev) {
                val ageFrac = (s.age / 0.55f).coerceIn(0f, 1f)
                val life = (1f - ageFrac).coerceIn(0f, 1f)
                val width = ((focal / s.z) * (0.28f + s.boostBlend * 0.24f) * life).coerceIn(2f, 22f)
                val trailCol = lerp(
                    if (isCartoon) SkyTeal else activeSkin.boostColor,
                    SunbeamGold,
                    s.boostBlend * 0.85f,
                )
                if (isCartoon) {
                    drawLine(
                        color = InkEspresso.copy(alpha = life * 0.52f),
                        start = Offset(prevX, prevY),
                        end = Offset(sx, sy),
                        strokeWidth = width + 4.5f * life,
                        cap = StrokeCap.Round,
                    )
                }
                drawLine(
                    color = trailCol.copy(alpha = life * (0.62f + s.boostBlend * 0.28f)),
                    start = Offset(prevX, prevY),
                    end = Offset(sx, sy),
                    strokeWidth = width,
                    cap = StrokeCap.Round,
                )
                drawLine(
                    color = CreamHighlight.copy(alpha = life * (0.48f + s.boostBlend * 0.42f)),
                    start = Offset(prevX, prevY),
                    end = Offset(sx, sy),
                    strokeWidth = (width * 0.42f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round,
                )
            }
            prevX = sx
            prevY = sy
            hasPrev = true
        }
    }
}

/**
 * Draws the player combat drone in expressive rear-above third-person chase view,
 * banking cleanly into momentum turns, pitching on climbs/boost, and flashing on hits/shots.
 */
internal fun DrawScope.drawThirdPersonPlayerDrone(
    player: PlayerState,
    activeSkin: DroneSkin,
    path: Path,
    accentPath: Path,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    isCartoon: Boolean,
    timeSec: Float,
) {
    val z = player.droneZ.coerceAtLeast(2f)
    val sx = centerX + ((player.droneX - camX) / z) * focal
    val sy = horizonY - ((player.droneY - camY) / z) * focal
    val r = (focal / z) * 1.48f
    val bankDeg = Math.toDegrees((player.droneBankRad + player.rollSpinRad).toDouble()).toFloat()
    val pitchShift = player.dronePitchRad * r * 0.72f
    val boost = player.boostBlend
    val damaged = player.damageFlash > 0.35f
    val isRolling = player.isRolling

    val hullBase = when {
        damaged -> BerryCoral
        isRolling -> lerp(activeSkin.podColor, SkyTeal, 0.45f)
        else -> activeSkin.podColor
    }
    val stripeColor = if (damaged) CreamHighlight else if (isRolling) CreamHighlight else if (boost > 0.35f) SunbeamGold else activeSkin.laserColor
    val accentColor = if (isCartoon) TangerinePop else activeSkin.boostColor
    val outlineW = (r * 0.085f).coerceIn(2.6f, 5.2f)

    rotate(degrees = bankDeg, pivot = Offset(sx, sy)) {
        // 1. Twin flickering thruster plumes extending out the rear nozzles
        val flicker = 0.85f + 0.15f * sin(timeSec * 44f)
        val flameR = r * (0.28f + boost * 0.24f) * flicker
        val nozzleY = sy + r * 0.22f + pitchShift * 0.3f
        for (side in -1..1 step 2) {
            val nx = sx + side * r * 0.42f
            if (isCartoon) {
                drawCircle(InkEspresso, flameR * 1.24f + 2f, Offset(nx, nozzleY + flameR * 0.22f))
                drawCircle(lerp(SkyTeal, TangerinePop, boost), flameR * 1.15f, Offset(nx, nozzleY + flameR * 0.22f))
                drawCircle(SunbeamGold, flameR * 0.78f, Offset(nx, nozzleY + flameR * 0.10f))
                drawCircle(CreamHighlight, flameR * 0.42f, Offset(nx, nozzleY))
            } else {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color.White, lerp(activeSkin.boostColor, SunbeamGold, boost), Color.Transparent),
                        center = Offset(nx, nozzleY + flameR * 0.18f),
                        radius = flameR * 1.9f,
                    ),
                    radius = flameR * 1.9f,
                    center = Offset(nx, nozzleY + flameR * 0.18f),
                )
            }
        }

        // 2. Distinct swept wing silhouette per combat drone model (0..5)
        path.reset()
        when (activeSkin.wingStyle) {
            1 -> { // Solar Viper: narrow swept dart wings
                path.moveTo(sx, sy - r * 0.66f + pitchShift)
                path.lineTo(sx + r * 0.44f, sy - r * 0.08f + pitchShift)
                path.lineTo(sx + r * 1.48f, sy + r * 0.40f)
                path.lineTo(sx + r * 0.52f, sy + r * 0.24f)
                path.lineTo(sx, sy + r * 0.42f)
                path.lineTo(sx - r * 0.52f, sy + r * 0.24f)
                path.lineTo(sx - r * 1.48f, sy + r * 0.40f)
                path.lineTo(sx - r * 0.44f, sy - r * 0.08f + pitchShift)
            }
            2 -> { // Neon Phantom: aggressive forward-swept stealth wings
                path.moveTo(sx, sy - r * 0.62f + pitchShift)
                path.lineTo(sx + r * 0.56f, sy - r * 0.20f + pitchShift)
                path.lineTo(sx + r * 1.42f, sy - r * 0.14f + pitchShift * 0.4f)
                path.lineTo(sx + r * 1.62f, sy + r * 0.16f)
                path.lineTo(sx + r * 0.48f, sy + r * 0.30f)
                path.lineTo(sx, sy + r * 0.44f)
                path.lineTo(sx - r * 0.48f, sy + r * 0.30f)
                path.lineTo(sx - r * 1.62f, sy + r * 0.16f)
                path.lineTo(sx - r * 1.42f, sy - r * 0.14f + pitchShift * 0.4f)
                path.lineTo(sx - r * 0.56f, sy - r * 0.20f + pitchShift)
            }
            3 -> { // Frost Edge: armored twin-boom heavy hull
                path.moveTo(sx, sy - r * 0.58f + pitchShift)
                path.lineTo(sx + r * 0.62f, sy - r * 0.18f + pitchShift)
                path.lineTo(sx + r * 1.64f, sy + r * 0.10f)
                path.lineTo(sx + r * 1.64f, sy + r * 0.46f)
                path.lineTo(sx + r * 1.05f, sy + r * 0.38f)
                path.lineTo(sx + r * 0.46f, sy + r * 0.28f)
                path.lineTo(sx, sy + r * 0.42f)
                path.lineTo(sx - r * 0.46f, sy + r * 0.28f)
                path.lineTo(sx - r * 1.05f, sy + r * 0.38f)
                path.lineTo(sx - r * 1.64f, sy + r * 0.46f)
                path.lineTo(sx - r * 1.64f, sy + r * 0.10f)
                path.lineTo(sx - r * 0.62f, sy - r * 0.18f + pitchShift)
            }
            4 -> { // Venom Pulse: wide crescent plasma wings
                path.moveTo(sx, sy - r * 0.62f + pitchShift)
                path.lineTo(sx + r * 0.60f, sy - r * 0.18f + pitchShift)
                path.quadraticTo(sx + r * 1.56f, sy - r * 0.04f, sx + r * 1.70f, sy + r * 0.44f)
                path.quadraticTo(sx + r * 0.96f, sy + r * 0.20f, sx + r * 0.46f, sy + r * 0.32f)
                path.lineTo(sx, sy + r * 0.48f)
                path.lineTo(sx - r * 0.46f, sy + r * 0.32f)
                path.quadraticTo(sx - r * 0.96f, sy + r * 0.20f, sx - r * 1.70f, sy + r * 0.44f)
                path.quadraticTo(sx - r * 1.56f, sy - r * 0.04f, sx - r * 0.60f, sy - r * 0.18f + pitchShift)
            }
            5 -> { // Crimson Apex: wide ace prototype quad-wing silhouette
                path.moveTo(sx, sy - r * 0.70f + pitchShift)
                path.lineTo(sx + r * 0.56f, sy - r * 0.26f + pitchShift)
                path.lineTo(sx + r * 1.24f, sy - r * 0.04f + pitchShift * 0.4f)
                path.lineTo(sx + r * 1.82f, sy + r * 0.22f)
                path.lineTo(sx + r * 1.60f, sy + r * 0.48f)
                path.lineTo(sx + r * 0.96f, sy + r * 0.34f)
                path.lineTo(sx + r * 0.52f, sy + r * 0.44f)
                path.lineTo(sx, sy + r * 0.32f)
                path.lineTo(sx - r * 0.52f, sy + r * 0.44f)
                path.lineTo(sx - r * 0.96f, sy + r * 0.34f)
                path.lineTo(sx - r * 1.60f, sy + r * 0.48f)
                path.lineTo(sx - r * 1.82f, sy + r * 0.22f)
                path.lineTo(sx - r * 1.24f, sy - r * 0.04f + pitchShift * 0.4f)
                path.lineTo(sx - r * 0.56f, sy - r * 0.26f + pitchShift)
            }
            else -> { // Vanguard: balanced delta wing
                path.moveTo(sx, sy - r * 0.56f + pitchShift)
                path.lineTo(sx + r * 0.52f, sy - r * 0.14f + pitchShift)
                path.lineTo(sx + r * 1.56f, sy + r * 0.26f)
                path.lineTo(sx + r * 1.40f, sy + r * 0.44f)
                path.lineTo(sx + r * 0.44f, sy + r * 0.28f)
                path.lineTo(sx, sy + r * 0.42f)
                path.lineTo(sx - r * 0.44f, sy + r * 0.28f)
                path.lineTo(sx - r * 1.40f, sy + r * 0.44f)
                path.lineTo(sx - r * 1.56f, sy + r * 0.26f)
                path.lineTo(sx - r * 0.52f, sy - r * 0.14f + pitchShift)
            }
        }
        path.close()
        drawPath(path, hullBase)

        // Wing accent racing stripes
        accentPath.reset()
        accentPath.moveTo(sx - r * 1.24f, sy + r * 0.22f)
        accentPath.lineTo(sx - r * 0.58f, sy - r * 0.04f + pitchShift * 0.5f)
        accentPath.lineTo(sx - r * 0.48f, sy + r * 0.20f)
        accentPath.lineTo(sx - r * 1.12f, sy + r * 0.34f)
        accentPath.close()
        drawPath(accentPath, stripeColor)

        accentPath.reset()
        accentPath.moveTo(sx + r * 1.24f, sy + r * 0.22f)
        accentPath.lineTo(sx + r * 0.58f, sy - r * 0.04f + pitchShift * 0.5f)
        accentPath.lineTo(sx + r * 0.48f, sy + r * 0.20f)
        accentPath.lineTo(sx + r * 1.12f, sy + r * 0.34f)
        accentPath.close()
        drawPath(accentPath, stripeColor)

        // Dynamic metallic specular reflection sweeping across wings when banking
        val glintShift = (player.droneBankRad * 1.4f).coerceIn(-0.45f, 0.45f)
        drawLine(
            color = CreamHighlight.copy(alpha = 0.26f + kotlin.math.abs(glintShift) * 0.35f),
            start = Offset(sx + (glintShift - 0.55f) * r, sy - r * 0.08f + pitchShift * 0.4f),
            end = Offset(sx + (glintShift + 0.55f) * r, sy + r * 0.16f),
            strokeWidth = (r * 0.12f).coerceIn(2f, 7f),
            cap = StrokeCap.Round,
        )

        // Bold espresso outline (or sleek dark contour on non-cartoon worlds)
        drawPath(path, if (isCartoon) InkEspresso else Color(0xFF161215), style = Stroke(outlineW, join = StrokeJoin.Round))

        // 3. Under-wing blaster pods & muzzle flashes
        for (side in -1..1 step 2) {
            val px = sx + side * r * 0.88f
            val py = sy + r * 0.26f
            val flash = if (side < 0) player.muzzleFlashLeft else player.muzzleFlashRight
            drawOval(
                color = accentColor,
                topLeft = Offset(px - r * 0.16f, py - r * 0.12f),
                size = Size(r * 0.32f, r * 0.24f),
            )
            drawOval(
                color = InkEspresso,
                topLeft = Offset(px - r * 0.16f, py - r * 0.12f),
                size = Size(r * 0.32f, r * 0.24f),
                style = Stroke(outlineW * 0.72f),
            )
            if (flash > 0.08f) {
                val fr = r * 0.38f * flash
                drawCircle(InkEspresso, fr + 2.5f, Offset(px, py - r * 0.28f))
                drawCircle(SunbeamGold, fr, Offset(px, py - r * 0.28f))
                drawCircle(CreamHighlight, fr * 0.52f, Offset(px, py - r * 0.28f))
            }
        }

        // 4. Sculpted center fuselage hump & glossy canopy with reactive reflection glint
        val bodyTop = sy - r * 0.42f + pitchShift * 0.8f
        drawOval(
            color = lerp(hullBase, CreamHighlight, 0.22f),
            topLeft = Offset(sx - r * 0.48f, bodyTop),
            size = Size(r * 0.96f, r * 0.72f),
        )
        drawOval(
            color = activeSkin.reticleColor,
            topLeft = Offset(sx - r * 0.28f, bodyTop + r * 0.06f),
            size = Size(r * 0.56f, r * 0.36f),
        )
        drawOval(
            color = CreamHighlight.copy(alpha = 0.82f),
            topLeft = Offset(sx - r * 0.18f + glintShift * r * 0.28f, bodyTop + r * 0.10f),
            size = Size(r * 0.26f, r * 0.13f),
        )
        drawOval(
            color = InkEspresso,
            topLeft = Offset(sx - r * 0.48f, bodyTop),
            size = Size(r * 0.96f, r * 0.72f),
            style = Stroke(outlineW * 0.88f),
        )

        // 5. Twin canted rear vertical tail fins
        for (side in -1..1 step 2) {
            path.reset()
            path.moveTo(sx + side * r * 0.46f, sy + r * 0.06f + pitchShift * 0.3f)
            path.lineTo(sx + side * r * 0.70f, sy - r * 0.38f + pitchShift * 0.5f)
            path.lineTo(sx + side * r * 0.62f, sy + r * 0.26f)
            path.close()
            drawPath(path, accentColor)
            drawPath(path, InkEspresso, style = Stroke(outlineW * 0.75f, join = StrokeJoin.Round))
        }
    }
}
