package com.example.game.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.example.game.assets.WorldPalette
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SunbeamGold
import kotlin.math.sin

/**
 * Custom floor & sky rendering for the new Sky Roadways highway world and Deep Space cosmic world.
 */
internal fun DrawScope.drawRoadwaysFloor(
    palette: WorldPalette,
    path: Path,
    w: Float,
    h: Float,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    scrollZ: Float,
) {
    val floorY = -4.2f
    val bottomY = h * 1.28f

    // Lush rolling green countryside flanking the multi-lane highway
    drawRect(
        brush = Brush.verticalGradient(listOf(Color(0xFF91C270), Color(0xFF568E49), Color(0xFF345E32)), startY = horizonY, endY = bottomY),
        topLeft = Offset(-w * 0.25f, horizonY),
        size = Size(w * 1.5f, bottomY - horizonY),
    )

    // Wide asphalt highway deck spanning -10.5 .. +10.5
    path.reset()
    val roadPath = path
    val zFar = 118f
    val zNear = 1.6f
    val xLFar = centerX + ((-10.6f - camX) / zFar) * focal
    val xRFar = centerX + ((10.6f - camX) / zFar) * focal
    val yFar = horizonY - ((floorY - camY) / zFar) * focal
    val xLNear = centerX + ((-10.6f - camX) / zNear) * focal
    val xRNear = centerX + ((10.6f - camX) / zNear) * focal
    val yNear = horizonY - ((floorY - camY) / zNear) * focal

    roadPath.moveTo(xLFar, yFar)
    roadPath.lineTo(xRFar, yFar)
    roadPath.lineTo(xRNear, yNear)
    roadPath.lineTo(xLNear, yNear)
    roadPath.close()
    drawPath(roadPath, brush = Brush.verticalGradient(listOf(palette.groundFar, Color(0xFF424A56), palette.groundNear), startY = horizonY, endY = bottomY))

    // White shoulder lines & concrete guardrails
    for (edge in floatArrayOf(-10.2f, 10.2f)) {
        val xf = centerX + ((edge - camX) / zFar) * focal
        val xn = centerX + ((edge - camX) / zNear) * focal
        drawLine(CreamHighlight.copy(alpha = 0.85f), Offset(xf, yFar), Offset(xn, yNear), strokeWidth = 4.2f)
    }
    // Bold double yellow centerline
    for (cx in floatArrayOf(-0.22f, 0.22f)) {
        val xf = centerX + ((cx - camX) / zFar) * focal
        val xn = centerX + ((cx - camX) / zNear) * focal
        drawLine(SunbeamGold.copy(alpha = 0.90f), Offset(xf, yFar), Offset(xn, yNear), strokeWidth = 2.8f)
    }

    // Animated dashed lane dividers in 4 lanes
    val dashSpacing = 12f
    for (laneX in floatArrayOf(-5.1f, 5.1f)) {
        var dz = 104f - (scrollZ % dashSpacing)
        while (dz > 2.4f) {
            val dz2 = (dz - 4.8f).coerceAtLeast(1.8f)
            val p1 = Offset(centerX + ((laneX - camX) / dz) * focal, horizonY - ((floorY - camY) / dz) * focal)
            val p2 = Offset(centerX + ((laneX - camX) / dz2) * focal, horizonY - ((floorY - camY) / dz2) * focal)
            val fog = (dz / 104f).coerceIn(0f, 1f)
            drawLine(CreamHighlight.copy(alpha = (1f - fog) * 0.78f), p1, p2, strokeWidth = (11f / dz * 8f).coerceIn(1.6f, 8f), cap = StrokeCap.Round)
            dz -= dashSpacing
        }
    }
}

internal fun DrawScope.drawSpaceStarsOverlay(
    w: Float,
    h: Float,
    horizonY: Float,
    camX: Float,
    timeSec: Float,
) {
    // Twinkling multi-layer starfield above the cosmic horizon
    for (i in 0 until 42) {
        val sx = (((i * 197.3f) % 1000f) / 1000f) * w * 1.2f - w * 0.1f - camX * (4f + (i % 3) * 3f)
        val sy = (((i * 313.7f) % 1000f) / 1000f) * (horizonY * 0.96f)
        val twinkle = 0.35f + 0.65f * sin(timeSec * (1.8f + (i % 4) * 0.6f) + i * 2.1f)
        val r = (1.5f + (i % 3) * 1.1f).coerceAtLeast(1.4f)
        val col = when (i % 4) {
            0 -> Color(0xFF9DF2FF)
            1 -> Color(0xFFFFD8A8)
            else -> Color.White
        }
        drawCircle(col.copy(alpha = twinkle * 0.85f), r, Offset(sx, sy))
    }
}

internal fun DrawScope.drawSpaceFloor(
    palette: WorldPalette,
    w: Float,
    h: Float,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    scrollZ: Float,
) {
    val floorY = -4.2f
    val bottomY = h * 1.28f

    // Cratered purple-slate lunar surface
    drawRect(
        brush = Brush.verticalGradient(listOf(palette.groundFar, palette.groundBandAlt, palette.groundNear), startY = horizonY, endY = bottomY),
        topLeft = Offset(-w * 0.25f, horizonY),
        size = Size(w * 1.5f, bottomY - horizonY),
    )

    // Scrolling faint topographic horizon bands
    val spacing = 14f
    var zFar = 108f - (scrollZ % spacing)
    while (zFar > 2.2f) {
        val zNear = (zFar - spacing * 0.22f).coerceAtLeast(1.8f)
        val y1 = horizonY - ((floorY - camY) / zFar) * focal
        val y2 = horizonY - ((floorY - camY) / zNear) * focal
        if (y2 > horizonY && y1 < bottomY) {
            val fog = (zFar / 108f).coerceIn(0f, 1f)
            val bandCol = lerp(Color(0xFF6B6399), palette.fogColor, fog * 0.72f).copy(alpha = (1f - fog * 0.65f) * 0.32f)
            drawRect(bandCol, Offset(-w * 0.25f, y1), Size(w * 1.5f, (y2 - y1).coerceAtLeast(1f)))
        }
        zFar -= spacing
    }

    // Subtle alien flight-corridor runway beacons
    for (lx in floatArrayOf(-9.8f, 9.8f)) {
        val xf = centerX + ((lx - camX) / 100f) * focal
        val yf = horizonY - ((floorY - camY) / 100f) * focal
        val xn = centerX + ((lx - camX) / 2.2f) * focal
        val yn = horizonY - ((floorY - camY) / 2.2f) * focal
        drawLine(Color(0xFF69F0A6).copy(alpha = 0.42f), Offset(xf, yf), Offset(xn, yn), strokeWidth = 2.6f)
    }
    var bz = 96f - (scrollZ % 16f)
    while (bz > 3.2f) {
        val fog = (bz / 96f).coerceIn(0f, 1f)
        for (lx in floatArrayOf(-9.8f, 9.8f)) {
            val bx = centerX + ((lx - camX) / bz) * focal
            val by = horizonY - ((floorY - camY) / bz) * focal
            drawCircle(Color(0xFF8AF5FF).copy(alpha = (1f - fog) * 0.85f), (focal / bz * 0.22f).coerceIn(2f, 8f), Offset(bx, by))
        }
        bz -= 16f
    }
}
