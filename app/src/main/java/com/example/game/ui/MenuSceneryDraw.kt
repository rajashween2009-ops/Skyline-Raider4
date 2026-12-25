package com.example.game.ui

import androidx.compose.ui.geometry.CornerRadius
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
import com.example.game.assets.DroneSkin
import com.example.game.assets.WorldId
import com.example.ui.theme.CloudLavender
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SunbeamGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws the live animated cartoon backdrop for whichever scenery world is active,
 * finished with the player's currently equipped drone bobbing on the right side.
 */
internal fun DrawScope.drawMenuSceneryBackdrop(
    world: WorldId,
    activeSkin: DroneSkin,
    t: Float,
    path: Path,
) {
    when (world) {
        WorldId.DESERT_CANYON -> drawDesertMenuBackdrop(t, path)
        WorldId.NEON_CITY -> drawNeonMenuBackdrop(t, path)
        WorldId.SNOWY_MOUNTAINS -> drawSnowMenuBackdrop(t, path)
        WorldId.ROADWAYS -> drawRoadwaysMenuBackdrop(t, path)
        WorldId.SPACE -> drawSpaceMenuBackdrop(t, path)
    }
    drawHeroMenuDrone(activeSkin, t, path)
}

private fun DrawScope.drawDesertMenuBackdrop(t: Float, path: Path) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.62f

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF42C2D4), Color(0xFF91DCE0), Color(0xFFFFD8A6), Color(0xFFFFB570)),
            startY = 0f,
            endY = horizonY + h * 0.08f,
        ),
        size = Size(w, horizonY + h * 0.1f),
    )

    val sunCenter = Offset(w * 0.74f, h * 0.34f)
    rotate(degrees = t * 7f, pivot = sunCenter) {
        for (i in 0 until 12) {
            val a = (i.toFloat() / 12f) * (2f * PI.toFloat())
            drawLine(
                color = CreamHighlight.copy(alpha = 0.25f),
                start = Offset(sunCenter.x + cos(a) * h * 0.15f, sunCenter.y + sin(a) * h * 0.15f),
                end = Offset(sunCenter.x + cos(a) * h * 0.62f, sunCenter.y + sin(a) * h * 0.62f),
                strokeWidth = 22f,
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(SunbeamGold, radius = h * 0.13f, center = sunCenter)
    drawCircle(CreamHighlight.copy(alpha = 0.55f), radius = h * 0.095f, center = Offset(sunCenter.x - h * 0.02f, sunCenter.y - h * 0.02f))
    drawCircle(InkEspresso, radius = h * 0.13f, center = sunCenter, style = Stroke(width = 5f))

    drawMenuCloud(w, (0.14f + t * 0.018f) % 1.32f - 0.16f, h * 0.19f, h * 0.0014f)
    drawMenuCloud(w, (0.56f + t * 0.012f) % 1.32f - 0.16f, h * 0.13f, h * 0.00115f)
    drawMenuCloud(w, (0.86f + t * 0.022f) % 1.32f - 0.16f, h * 0.29f, h * 0.00155f)

    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, horizonY - h * 0.05f)
    path.lineTo(w * 0.10f, horizonY - h * 0.05f)
    path.lineTo(w * 0.16f, horizonY - h * 0.16f)
    path.lineTo(w * 0.30f, horizonY - h * 0.16f)
    path.lineTo(w * 0.35f, horizonY - h * 0.03f)
    path.lineTo(w * 0.49f, horizonY - h * 0.03f)
    path.lineTo(w * 0.56f, horizonY - h * 0.20f)
    path.lineTo(w * 0.72f, horizonY - h * 0.20f)
    path.lineTo(w * 0.78f, horizonY - h * 0.06f)
    path.lineTo(w * 0.88f, horizonY - h * 0.14f)
    path.lineTo(w + 20f, horizonY - h * 0.14f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, color = Color(0xFFE9965E))
    drawPath(path, color = InkEspresso, style = Stroke(width = 4.5f, join = StrokeJoin.Round))

    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, horizonY + h * 0.02f)
    path.quadraticTo(w * 0.26f, horizonY - h * 0.04f, w * 0.55f, horizonY + h * 0.05f)
    path.quadraticTo(w * 0.82f, horizonY + h * 0.11f, w + 20f, horizonY + h * 0.01f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, color = Color(0xFFF3C37D))
    drawPath(path, color = InkEspresso, style = Stroke(width = 5f, join = StrokeJoin.Round))

    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, h * 0.82f)
    path.quadraticTo(w * 0.35f, h * 0.77f, w * 0.68f, h * 0.85f)
    path.quadraticTo(w * 0.88f, h * 0.88f, w + 20f, h * 0.80f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, color = Color(0xFFD67844))
    drawPath(path, color = InkEspresso, style = Stroke(width = 4.5f, join = StrokeJoin.Round))

    drawMenuCactus(Offset(w * 0.60f, h * 0.82f), h * 0.0014f)
    drawMenuCactus(Offset(w * 0.89f, h * 0.80f), h * 0.00175f)
    drawMenuCactus(Offset(w * 0.46f, h * 0.76f), h * 0.0009f)

    for (i in 0 until 6) {
        val px = ((i * 0.21f + t * (0.05f + i * 0.006f)) % 1.15f - 0.08f) * w
        val py = h * (0.66f + (i % 3) * 0.08f) + sin(t * 2.5f + i) * 6f
        drawCircle(CreamHighlight.copy(alpha = 0.55f), 5f + (i % 2) * 3f, Offset(px, py))
    }
}

private fun DrawScope.drawNeonMenuBackdrop(t: Float, path: Path) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.62f

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF0E0B29), Color(0xFF281856), Color(0xFF6B2380), Color(0xFFFF59B0)),
            startY = 0f,
            endY = horizonY + h * 0.04f,
        ),
        size = Size(w, h),
    )

    // Retro neon sun disc
    val sunCenter = Offset(w * 0.73f, h * 0.40f)
    val sunR = h * 0.17f
    drawCircle(
        brush = Brush.verticalGradient(listOf(Color(0xFFFFE16B), Color(0xFFFF46B8))),
        radius = sunR,
        center = sunCenter,
    )
    drawCircle(Color(0xFF4CF4FF), radius = sunR, center = sunCenter, style = Stroke(4f))

    // Distant city silhouettes with lit windows
    val towers = listOf(
        0.04f to 0.28f, 0.12f to 0.38f, 0.20f to 0.22f, 0.28f to 0.42f, 0.38f to 0.30f,
        0.47f to 0.46f, 0.57f to 0.24f, 0.66f to 0.33f, 0.82f to 0.40f, 0.91f to 0.29f,
    )
    towers.forEachIndexed { i, (xf, hf) ->
        val bx = w * xf
        val bw = w * 0.072f
        val bh = h * hf
        val top = horizonY - bh * 0.65f
        drawRect(Color(0xFF171336), Offset(bx, top), Size(bw, horizonY - top + 12f))
        drawRect(
            color = if (i % 2 == 0) Color(0xFF39F2FF) else Color(0xFFFF38B8),
            topLeft = Offset(bx, top),
            size = Size(bw, horizonY - top + 12f),
            style = Stroke(2.5f),
        )
        for (wy in 0 until 4) {
            for (wx in 0 until 2) {
                val glow = if ((i + wy + wx) % 2 == 0) Color(0xFF5CF2FF) else Color(0xFFFFC1E8)
                drawRect(
                    glow.copy(alpha = 0.72f),
                    Offset(bx + bw * (0.20f + wx * 0.42f), top + 14f + wy * 20f),
                    Size(bw * 0.18f, 9f),
                )
            }
        }
    }

    // Glowing synth grid floor
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF211145), Color(0xFF0A081E))),
        topLeft = Offset(0f, horizonY),
        size = Size(w, h - horizonY),
    )
    for (i in 0 until 8) {
        val prog = ((i / 8f + t * 0.25f) % 1f)
        val y = horizonY + (prog * prog) * (h - horizonY)
        drawLine(Color(0xFF39F2FF).copy(alpha = 0.22f + prog * 0.5f), Offset(0f, y), Offset(w, y), 2.5f)
    }
    for (i in -6..6) {
        val topX = w * 0.5f + i * (w * 0.04f)
        val botX = w * 0.5f + i * (w * 0.18f)
        drawLine(Color(0xFFFF38B8).copy(alpha = 0.45f), Offset(topX, horizonY), Offset(botX, h), 2.2f)
    }
    drawLine(Color(0xFF5CF2FF), Offset(0f, horizonY), Offset(w, horizonY), 4.5f)
}

private fun DrawScope.drawSnowMenuBackdrop(t: Float, path: Path) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.62f

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF1F4E79), Color(0xFF5DA5D2), Color(0xFFCAEAF7), Color(0xFFEAF7FC)),
            startY = 0f,
            endY = horizonY + h * 0.1f,
        ),
        size = Size(w, h),
    )

    // Soft glowing arctic sun
    val sunCenter = Offset(w * 0.74f, h * 0.27f)
    drawCircle(Color.White.copy(alpha = 0.3f), h * 0.18f, sunCenter)
    drawCircle(Color(0xFFE8FAFF), h * 0.11f, sunCenter)
    drawCircle(InkEspresso, h * 0.11f, sunCenter, style = Stroke(4.5f))

    // Distant icy peaks + glacier facets
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(w * 0.08f, horizonY - h * 0.20f)
    path.lineTo(w * 0.22f, horizonY - h * 0.05f)
    path.lineTo(w * 0.36f, horizonY - h * 0.26f)
    path.lineTo(w * 0.52f, horizonY - h * 0.06f)
    path.lineTo(w * 0.66f, horizonY - h * 0.22f)
    path.lineTo(w * 0.80f, horizonY - h * 0.08f)
    path.lineTo(w * 0.92f, horizonY - h * 0.24f)
    path.lineTo(w + 20f, horizonY - h * 0.06f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, Color(0xFF79C4E4))
    drawPath(path, InkEspresso, style = Stroke(4.5f, join = StrokeJoin.Round))

    // Mid snowbank
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, horizonY + h * 0.01f)
    path.quadraticTo(w * 0.32f, horizonY - h * 0.06f, w * 0.62f, horizonY + h * 0.05f)
    path.quadraticTo(w * 0.84f, horizonY + h * 0.09f, w + 20f, horizonY + h * 0.01f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, Color(0xFFEFF9FE))
    drawPath(path, InkEspresso, style = Stroke(5f, join = StrokeJoin.Round))

    // Foreground glacier ice ridge
    path.reset()
    path.moveTo(w * 0.44f, h * 0.84f)
    path.lineTo(w * 0.52f, h * 0.64f)
    path.lineTo(w * 0.61f, h * 0.72f)
    path.lineTo(w * 0.69f, h * 0.60f)
    path.lineTo(w * 0.79f, h * 0.84f)
    path.close()
    drawPath(path, Color(0xFF9EE4FF))
    drawPath(path, InkEspresso, style = Stroke(4.5f, join = StrokeJoin.Round))

    // Foreground crisp blue-white snow band
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, h * 0.82f)
    path.quadraticTo(w * 0.35f, h * 0.78f, w * 0.70f, h * 0.85f)
    path.quadraticTo(w * 0.90f, h * 0.88f, w + 20f, h * 0.81f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, Color(0xFFBBDDF0))
    drawPath(path, InkEspresso, style = Stroke(4.5f, join = StrokeJoin.Round))

    // Cute tiny waddling penguin silhouette
    val px = w * 0.86f
    val py = h * 0.83f + sin(t * 5f) * 3f
    drawOval(Color(0xFF1F2B38), Offset(px - 14f, py - 34f), Size(28f, 38f))
    drawOval(Color.White, Offset(px - 9f, py - 24f), Size(18f, 24f))
    drawCircle(Color.White, 4f, Offset(px - 4f, py - 25f))
    drawCircle(Color.White, 4f, Offset(px + 4f, py - 25f))
    drawCircle(InkEspresso, 2f, Offset(px - 4f, py - 25f))
    drawCircle(InkEspresso, 2f, Offset(px + 4f, py - 25f))
    drawOval(Color(0xFFFF9A2E), Offset(px - 4f, py - 21f), Size(8f, 5f))

    // Falling cartoon snowflakes
    for (i in 0 until 18) {
        val sx = ((i * 0.083f + t * (0.015f + (i % 3) * 0.008f)) % 1.05f) * w
        val sy = ((i * 0.137f + t * (0.07f + (i % 4) * 0.02f)) % 1.05f) * h
        drawCircle(Color.White.copy(alpha = 0.85f), 3.5f + (i % 3) * 1.6f, Offset(sx, sy))
    }
}

private fun DrawScope.drawRoadwaysMenuBackdrop(t: Float, path: Path) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.62f

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF2889A8), Color(0xFF7AD0CE), Color(0xFFFFE1A3), Color(0xFFFFBF75)),
            startY = 0f,
            endY = horizonY + h * 0.1f,
        ),
        size = Size(w, h),
    )

    val sunCenter = Offset(w * 0.72f, h * 0.34f)
    drawCircle(SunbeamGold, h * 0.12f, sunCenter)
    drawCircle(InkEspresso, h * 0.12f, sunCenter, style = Stroke(4.5f))

    drawMenuCloud(w, (0.20f + t * 0.016f) % 1.32f - 0.16f, h * 0.18f, h * 0.0013f)
    drawMenuCloud(w, (0.62f + t * 0.02f) % 1.32f - 0.16f, h * 0.14f, h * 0.0011f)

    // Rolling green hills
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, horizonY - h * 0.02f)
    path.quadraticTo(w * 0.25f, horizonY - h * 0.16f, w * 0.55f, horizonY - h * 0.01f)
    path.quadraticTo(w * 0.82f, horizonY - h * 0.17f, w + 20f, horizonY - h * 0.02f)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, SageGreen)
    drawPath(path, InkEspresso, style = Stroke(4.5f, join = StrokeJoin.Round))

    // Asphalt highway sweeping toward the viewer
    drawRect(SageGreenDeep, Offset(0f, horizonY), Size(w, h - horizonY))
    path.reset()
    path.moveTo(w * 0.44f, horizonY)
    path.lineTo(w * 0.56f, horizonY)
    path.lineTo(w * 0.90f, h)
    path.lineTo(w * 0.10f, h)
    path.close()
    drawPath(path, Color(0xFF3E4552))
    drawPath(path, InkEspresso, style = Stroke(5f, join = StrokeJoin.Round))

    // Moving golden center dashes
    for (i in 0 until 6) {
        val p = ((i / 6f + t * 0.45f) % 1f)
        val y0 = horizonY + p * p * (h - horizonY)
        val y1 = horizonY + ((p + 0.09f).coerceAtMost(1f)).let { it * it } * (h - horizonY)
        drawLine(
            color = SunbeamGold,
            start = Offset(w * 0.5f, y0),
            end = Offset(w * 0.5f, y1),
            strokeWidth = 4f + p * 12f,
            cap = StrokeCap.Round,
        )
    }
}

private fun DrawScope.drawSpaceMenuBackdrop(t: Float, path: Path) {
    val w = size.width
    val h = size.height
    val horizonY = h * 0.65f

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF090A22), Color(0xFF1F164A), Color(0xFF42287A)),
            startY = 0f,
            endY = h,
        ),
        size = Size(w, h),
    )

    // Twinkling starfield
    for (i in 0 until 28) {
        val sx = ((i * 0.139f) % 1f) * w
        val sy = ((i * 0.097f) % 0.64f) * h
        val pulse = 0.55f + 0.45f * sin(t * 2.8f + i * 1.4f)
        drawCircle(Color.White.copy(alpha = pulse), 2.2f + (i % 3) * 1.3f, Offset(sx, sy))
    }

    // Ringed planet
    val planetC = Offset(w * 0.72f, h * 0.30f)
    val planetR = h * 0.125f
    drawOval(
        color = Color(0xFF8BEFFF).copy(alpha = 0.6f),
        topLeft = Offset(planetC.x - planetR * 1.9f, planetC.y - planetR * 0.35f),
        size = Size(planetR * 3.8f, planetR * 0.70f),
        style = Stroke(width = 14f),
    )
    drawCircle(Color(0xFF6B59CC), planetR, planetC)
    drawCircle(Color(0xFFA68BFF).copy(alpha = 0.5f), planetR * 0.72f, Offset(planetC.x - planetR * 0.22f, planetC.y - planetR * 0.18f))
    drawCircle(InkEspresso, planetR, planetC, style = Stroke(4.5f))

    // Tiny saucer drifting in sky
    val ufoX = w * (0.48f + sin(t * 0.8f) * 0.05f)
    val ufoY = h * 0.23f + cos(t * 2.1f) * 8f
    drawOval(Color(0xFF69F0A6), Offset(ufoX - 24f, ufoY - 8f), Size(48f, 16f))
    drawOval(InkEspresso, Offset(ufoX - 24f, ufoY - 8f), Size(48f, 16f), style = Stroke(3.2f))
    drawCircle(Color(0xFFA8F5FF), 10f, Offset(ufoX, ufoY - 10f))
    drawCircle(InkEspresso, 10f, Offset(ufoX, ufoY - 10f), style = Stroke(3f))

    // Cratered moon horizon
    path.reset()
    path.moveTo(-20f, h)
    path.lineTo(-20f, horizonY + h * 0.04f)
    path.quadraticTo(w * 0.35f, horizonY - h * 0.08f, w * 0.70f, horizonY + h * 0.02f)
    path.quadraticTo(w * 0.88f, horizonY + h * 0.07f, w + 20f, horizonY)
    path.lineTo(w + 20f, h)
    path.close()
    drawPath(path, Color(0xFF47426B))
    drawPath(path, InkEspresso, style = Stroke(5f, join = StrokeJoin.Round))

    drawOval(Color(0xFF2D2847), Offset(w * 0.56f, h * 0.75f), Size(74f, 22f))
    drawOval(InkEspresso, Offset(w * 0.56f, h * 0.75f), Size(74f, 22f), style = Stroke(3f))
    drawOval(Color(0xFF2D2847), Offset(w * 0.78f, h * 0.81f), Size(96f, 28f))
    drawOval(InkEspresso, Offset(w * 0.78f, h * 0.81f), Size(96f, 28f), style = Stroke(3f))
}

private fun DrawScope.drawHeroMenuDrone(skin: DroneSkin, t: Float, path: Path) {
    val w = size.width
    val h = size.height
    val droneX = w * 0.75f + sin(t * 1.4f) * 16f
    val droneY = h * 0.50f + cos(t * 2.3f) * 14f
    val droneTilt = sin(t * 1.8f) * 9f
    val ds = h * 0.0022f

    // Exhaust cartoon puffs trailing behind the drone
    for (i in 0 until 4) {
        val age = ((t * 2.6f + i * 0.25f) % 1f)
        val ex = droneX - ds * (36f + age * 70f)
        val ey = droneY + ds * (8f + sin(t * 5f + i) * 4f)
        val er = ds * (14f * (1f - age * 0.55f))
        drawCircle(CreamHighlight.copy(alpha = (1f - age) * 0.85f), er, Offset(ex, ey))
        drawCircle(InkEspresso.copy(alpha = (1f - age) * 0.75f), er, Offset(ex, ey), style = Stroke(3f))
    }

    rotate(degrees = droneTilt, pivot = Offset(droneX, droneY)) {
        // Chunky wings tinted with active drone skin
        path.reset()
        path.moveTo(droneX - ds * 42f, droneY - ds * 12f)
        path.lineTo(droneX + ds * 16f, droneY - ds * 24f)
        path.lineTo(droneX + ds * 56f, droneY + ds * 6f)
        path.lineTo(droneX + ds * 8f, droneY + ds * 24f)
        path.lineTo(droneX - ds * 46f, droneY + ds * 16f)
        path.close()
        drawPath(path, skin.podColor)
        drawPath(path, InkEspresso, style = Stroke(width = 5f, join = StrokeJoin.Round))

        // Comic accent wing stripe
        path.reset()
        path.moveTo(droneX - ds * 16f, droneY - ds * 14f)
        path.lineTo(droneX + ds * 14f, droneY - ds * 18f)
        path.lineTo(droneX + ds * 26f, droneY + ds * 10f)
        path.lineTo(droneX - ds * 8f, droneY + ds * 18f)
        path.close()
        drawPath(path, skin.laserColor)
        drawPath(path, InkEspresso, style = Stroke(width = 4f, join = StrokeJoin.Round))

        // Rounded glossy cockpit canopy bubble
        drawOval(CreamHighlight, Offset(droneX + ds * 2f, droneY - ds * 22f), Size(ds * 34f, ds * 22f))
        drawOval(skin.boostColor, Offset(droneX + ds * 6f, droneY - ds * 19f), Size(ds * 26f, ds * 15f))
        drawOval(CreamHighlight.copy(alpha = 0.85f), Offset(droneX + ds * 10f, droneY - ds * 17f), Size(ds * 11f, ds * 5f))
        drawOval(InkEspresso, Offset(droneX + ds * 2f, droneY - ds * 22f), Size(ds * 34f, ds * 22f), style = Stroke(width = 4.5f))

        // Glowing rear thruster nozzle
        val flicker = 0.85f + sin(t * 28f) * 0.15f
        drawCircle(skin.boostColor, ds * 13f * flicker, Offset(droneX - ds * 44f, droneY + ds * 3f))
        drawCircle(CreamHighlight, ds * 7f * flicker, Offset(droneX - ds * 44f, droneY + ds * 3f))
        drawCircle(InkEspresso, ds * 13f * flicker, Offset(droneX - ds * 44f, droneY + ds * 3f), style = Stroke(4f))
    }
}

private fun DrawScope.drawMenuCloud(w: Float, xFrac: Float, y: Float, scale: Float) {
    val cx = w * xFrac
    val s = scale * 46f
    drawRoundRect(InkEspresso, Offset(cx - s * 1.4f - 3f, y - s * 0.15f - 3f), Size(s * 2.8f + 6f, s * 0.9f + 6f), CornerRadius(s * 0.48f, s * 0.48f))
    drawCircle(InkEspresso, s * 0.68f + 3f, Offset(cx - s * 0.45f, y - s * 0.25f))
    drawCircle(InkEspresso, s * 0.82f + 3f, Offset(cx + s * 0.25f, y - s * 0.36f))

    drawRoundRect(CloudLavender, Offset(cx - s * 1.4f, y - s * 0.15f), Size(s * 2.8f, s * 0.9f), CornerRadius(s * 0.45f, s * 0.45f))
    drawCircle(CreamHighlight, s * 0.68f, Offset(cx - s * 0.45f, y - s * 0.25f))
    drawCircle(CreamHighlight, s * 0.82f, Offset(cx + s * 0.25f, y - s * 0.36f))
    drawRoundRect(CreamHighlight, Offset(cx - s * 1.32f, y - s * 0.12f), Size(s * 2.64f, s * 0.64f), CornerRadius(s * 0.38f, s * 0.38f))
    drawCircle(Color.White, s * 0.14f, Offset(cx + s * 0.48f, y - s * 0.62f))
}

private fun DrawScope.drawMenuCactus(base: Offset, scale: Float) {
    val s = scale * 42f
    drawRoundRect(SageGreen, Offset(base.x - s * 0.22f, base.y - s * 1.35f), Size(s * 0.44f, s * 1.4f), CornerRadius(s * 0.22f, s * 0.22f))
    drawRoundRect(SageGreenDeep, Offset(base.x + s * 0.02f, base.y - s * 1.25f), Size(s * 0.18f, s * 1.25f), CornerRadius(s * 0.12f, s * 0.12f))
    drawRoundRect(InkEspresso, Offset(base.x - s * 0.22f, base.y - s * 1.35f), Size(s * 0.44f, s * 1.4f), CornerRadius(s * 0.22f, s * 0.22f), style = Stroke(3.8f))
    drawRoundRect(SageGreen, Offset(base.x - s * 0.62f, base.y - s * 0.96f), Size(s * 0.30f, s * 0.56f), CornerRadius(s * 0.15f, s * 0.15f))
    drawRoundRect(InkEspresso, Offset(base.x - s * 0.62f, base.y - s * 0.96f), Size(s * 0.30f, s * 0.56f), CornerRadius(s * 0.15f, s * 0.15f), style = Stroke(3.5f))
    drawRoundRect(SageGreen, Offset(base.x + s * 0.32f, base.y - s * 0.80f), Size(s * 0.28f, s * 0.48f), CornerRadius(s * 0.14f, s * 0.14f))
    drawRoundRect(InkEspresso, Offset(base.x + s * 0.32f, base.y - s * 0.80f), Size(s * 0.28f, s * 0.48f), CornerRadius(s * 0.14f, s * 0.14f), style = Stroke(3.5f))
}
