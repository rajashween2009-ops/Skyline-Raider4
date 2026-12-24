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
import com.example.game.model.CanyonProp
import com.example.game.model.FlyingCoin
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.CloudLavender
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.CreamPanel
import com.example.ui.theme.CreamShadow
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenDeep
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.SunbeamGoldDeep
import com.example.ui.theme.TangerineDeep
import com.example.ui.theme.TangerinePop
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Hand-made cartoon renderer helpers for World 1 (Desert Canyon).
 * All helpers reuse caller-provided Paths and avoid per-frame allocations to stay locked at 60 FPS.
 */
internal fun DrawScope.drawDesertCartoonSky(
    w: Float,
    h: Float,
    horizonY: Float,
    camX: Float,
    timeSec: Float,
) {
    // 1. Warm comic sky gradient (SkyTeal -> Buttercream -> Warm Peach)
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFF42BED4), Color(0xFF9EE4E6), Color(0xFFFFE6B8), Color(0xFFFFC387)),
            startY = -h * 0.28f,
            endY = horizonY + h * 0.08f,
        ),
        topLeft = Offset(-w * 0.25f, -h * 0.28f),
        size = Size(w * 1.5f, horizonY + h * 0.42f),
    )

    // 2. Stylized rotating sun rays behind the horizon sun
    val sunCenter = Offset(w * 0.52f - camX * 16f, horizonY - h * 0.14f)
    val sunR = h * 0.135f
    rotate(degrees = timeSec * 4.5f, pivot = sunCenter) {
        val rayCount = 12
        val maxRay = max(w, h) * 0.65f
        for (i in 0 until rayCount) {
            val a = (i.toFloat() / rayCount) * 360f
            rotate(degrees = a, pivot = sunCenter) {
                drawLine(
                    color = CreamHighlight.copy(alpha = 0.22f),
                    start = Offset(sunCenter.x, sunCenter.y - sunR * 1.1f),
                    end = Offset(sunCenter.x, sunCenter.y - maxRay),
                    strokeWidth = h * 0.048f,
                    cap = StrokeCap.Butt,
                )
            }
        }
    }

    // 3. Bold ink-outlined sun disc with cel highlight
    drawCircle(SunbeamGold, sunR, sunCenter)
    drawCircle(CreamHighlight, sunR * 0.68f, Offset(sunCenter.x - sunR * 0.12f, sunCenter.y - sunR * 0.12f))
    drawCircle(InkEspresso, sunR, sunCenter, style = Stroke(width = 4.5f))

    // 4. Drifting puffy cartoon clouds with single espresso ink silhouette
    val sway = -camX * 22f
    drawCartoonCloud(w * (((0.14f + timeSec * 0.011f) % 1.38f) - 0.19f) + sway, horizonY * 0.28f, h * 0.088f)
    drawCartoonCloud(w * (((0.48f + timeSec * 0.008f) % 1.38f) - 0.19f) + sway * 0.7f, horizonY * 0.44f, h * 0.068f)
    drawCartoonCloud(w * (((0.84f + timeSec * 0.013f) % 1.38f) - 0.19f) + sway * 1.15f, horizonY * 0.22f, h * 0.095f)
    drawCartoonCloud(w * (((1.12f + timeSec * 0.009f) % 1.38f) - 0.19f) + sway * 0.9f, horizonY * 0.56f, h * 0.056f)
}

private fun DrawScope.drawCartoonCloud(cx: Float, cy: Float, s: Float) {
    val outlinePad = 3.8f
    // Outer espresso ink silhouette behind all puffs so outline never cuts inside the cloud
    drawRoundRect(
        color = InkEspresso,
        topLeft = Offset(cx - s * 1.45f - outlinePad, cy - s * 0.16f - outlinePad),
        size = Size(s * 2.9f + outlinePad * 2f, s * 0.88f + outlinePad * 2f),
        cornerRadius = CornerRadius(s * 0.48f, s * 0.48f),
    )
    drawCircle(InkEspresso, s * 0.66f + outlinePad, Offset(cx - s * 0.46f, cy - s * 0.26f))
    drawCircle(InkEspresso, s * 0.80f + outlinePad, Offset(cx + s * 0.26f, cy - s * 0.36f))
    drawCircle(InkEspresso, s * 0.46f + outlinePad, Offset(cx + s * 0.88f, cy - s * 0.12f))

    // Lavender lower cel shadow
    drawRoundRect(
        color = CloudLavender,
        topLeft = Offset(cx - s * 1.45f, cy - s * 0.16f),
        size = Size(s * 2.9f, s * 0.88f),
        cornerRadius = CornerRadius(s * 0.45f, s * 0.45f),
    )
    // Cream top puffs covering seams
    drawCircle(CreamHighlight, s * 0.66f, Offset(cx - s * 0.46f, cy - s * 0.26f))
    drawCircle(CreamHighlight, s * 0.80f, Offset(cx + s * 0.26f, cy - s * 0.36f))
    drawCircle(CreamHighlight, s * 0.46f, Offset(cx + s * 0.88f, cy - s * 0.12f))
    drawRoundRect(
        color = CreamHighlight,
        topLeft = Offset(cx - s * 1.38f, cy - s * 0.12f),
        size = Size(s * 2.76f, s * 0.58f),
        cornerRadius = CornerRadius(s * 0.34f, s * 0.34f),
    )
    // Tiny glossy comic dot
    drawCircle(Color.White, s * 0.13f, Offset(cx + s * 0.48f, cy - s * 0.60f))
}

internal fun DrawScope.drawDesertCartoonMesas(
    path: Path,
    w: Float,
    h: Float,
    horizonY: Float,
    camX: Float,
) {
    val farShift = -camX * 26f
    val baseY = horizonY + 18f

    // Far rounded mesas (warm pastel peach)
    path.reset()
    path.moveTo(-w * 0.25f, baseY + 40f)
    path.lineTo(-w * 0.25f, baseY - h * 0.08f)
    path.lineTo(-w * 0.08f + farShift, baseY - h * 0.16f)
    path.lineTo(w * 0.10f + farShift, baseY - h * 0.16f)
    path.lineTo(w * 0.18f + farShift, baseY - h * 0.05f)
    path.lineTo(w * 0.34f + farShift, baseY - h * 0.03f)
    path.lineTo(w * 0.42f + farShift, baseY - h * 0.09f)
    path.lineTo(w * 0.56f + farShift, baseY - h * 0.09f)
    path.lineTo(w * 0.64f + farShift, baseY - h * 0.04f)
    path.lineTo(w * 0.76f + farShift, baseY - h * 0.19f)
    path.lineTo(w * 0.96f + farShift, baseY - h * 0.19f)
    path.lineTo(w * 1.06f + farShift, baseY - h * 0.07f)
    path.lineTo(w * 1.3f, baseY - h * 0.08f)
    path.lineTo(w * 1.3f, baseY + 40f)
    path.close()
    drawPath(path, Color(0xFFF3A775))
    drawPath(path, InkEspresso.copy(alpha = 0.78f), style = Stroke(width = 4f, join = StrokeJoin.Round))

    // Closer mid-ridge silhouettes (terracotta)
    val midShift = -camX * 42f
    path.reset()
    path.moveTo(-w * 0.25f, baseY + 40f)
    path.lineTo(-w * 0.18f + midShift, baseY - h * 0.09f)
    path.lineTo(w * 0.02f + midShift, baseY - h * 0.09f)
    path.lineTo(w * 0.11f + midShift, baseY - h * 0.01f)
    path.lineTo(w * 0.28f + midShift, baseY - h * 0.01f)
    path.lineTo(w * 0.35f + midShift, baseY - h * 0.04f)
    path.lineTo(w * 0.68f + midShift, baseY - h * 0.03f)
    path.lineTo(w * 0.78f + midShift, baseY - h * 0.11f)
    path.lineTo(w * 0.95f + midShift, baseY - h * 0.11f)
    path.lineTo(w * 1.05f + midShift, baseY - h * 0.02f)
    path.lineTo(w * 1.3f, baseY - h * 0.02f)
    path.lineTo(w * 1.3f, baseY + 40f)
    path.close()
    drawPath(path, Color(0xFFE3854F))
    drawPath(path, InkEspresso, style = Stroke(width = 4.5f, join = StrokeJoin.Round))
}

internal fun DrawScope.drawDesertCartoonFloor(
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
    val floorBottomY = h * 1.3f

    // Warm sunlit golden sand base
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(Color(0xFFF6C67D), Color(0xFFEEAE5E), Color(0xFFD98744)),
            startY = horizonY,
            endY = floorBottomY,
        ),
        topLeft = Offset(-w * 0.25f, horizonY),
        size = Size(w * 1.5f, floorBottomY - horizonY),
    )

    // Crisp comic horizon ink line separating mesas from canyon floor
    drawLine(InkEspresso, Offset(-w * 0.25f, horizonY), Offset(w * 1.25f, horizonY), strokeWidth = 3.5f)

    // Alternating cel-shaded sand ripples for brisk speed sensation
    val bandSpacing = 12f
    var zFar = 104f - (scrollZ % bandSpacing)
    while (zFar > 2.2f) {
        val zNear = (zFar - bandSpacing * 0.45f).coerceAtLeast(1.8f)
        val y1 = horizonY - ((floorYWorld - camY) / zFar) * focal
        val y2 = horizonY - ((floorYWorld - camY) / zNear) * focal
        if (y2 > horizonY && y1 < floorBottomY) {
            val fade = (1f - (zFar / 108f)).coerceIn(0f, 1f)
            drawRect(
                color = Color(0xFFC96F36).copy(alpha = fade * 0.34f),
                topLeft = Offset(-w * 0.25f, y1),
                size = Size(w * 1.5f, (y2 - y1).coerceAtLeast(1f)),
            )
        }
        zFar -= bandSpacing
    }

    // Playful sandy canyon corridor track edges
    val leftEdgeFar = Offset(centerX + ((-9.5f - camX) / 96f) * focal, horizonY - ((floorYWorld - camY) / 96f) * focal)
    val leftEdgeNear = Offset(centerX + ((-9.5f - camX) / 2.2f) * focal, horizonY - ((floorYWorld - camY) / 2.2f) * focal)
    val rightEdgeFar = Offset(centerX + ((9.5f - camX) / 96f) * focal, horizonY - ((floorYWorld - camY) / 96f) * focal)
    val rightEdgeNear = Offset(centerX + ((9.5f - camX) / 2.2f) * focal, horizonY - ((floorYWorld - camY) / 2.2f) * focal)

    drawLine(InkEspresso.copy(alpha = 0.45f), leftEdgeFar, leftEdgeNear, strokeWidth = 3.5f)
    drawLine(InkEspresso.copy(alpha = 0.45f), rightEdgeFar, rightEdgeNear, strokeWidth = 3.5f)

    // Bold cream comic center dashes with ink backing
    val dashSpacing = 14f
    var dz = 98f - (scrollZ % dashSpacing)
    while (dz > 3f) {
        val dz2 = (dz - 4.6f).coerceAtLeast(2.2f)
        val p1 = Offset(centerX + (-camX / dz) * focal, horizonY - ((floorYWorld - camY) / dz) * focal)
        val p2 = Offset(centerX + (-camX / dz2) * focal, horizonY - ((floorYWorld - camY) / dz2) * focal)
        val sw = (12f / dz * 8f).coerceIn(2f, 11f)
        val fade = (1f - (dz / 100f)).coerceIn(0f, 1f)
        drawLine(InkEspresso.copy(alpha = fade * 0.65f), p1, p2, strokeWidth = sw + 4f, cap = StrokeCap.Round)
        drawLine(CreamHighlight.copy(alpha = fade * 0.85f), p1, p2, strokeWidth = sw, cap = StrokeCap.Round)
        dz -= dashSpacing
    }

    // Small scrolling desert details: cartoon saguaro cacti, pebbles & scrub tufts along edges
    val detailSpacing = 11f
    val baseIndex = (scrollZ / detailSpacing).toInt()
    val localOffset = scrollZ % detailSpacing
    for (k in 8 downTo 0) {
        val z = (k + 1) * detailSpacing - localOffset
        if (z <= 2.4f || z > 96f) continue
        val worldSlot = baseIndex + k
        val scale = focal / z

        for (side in -1..1 step 2) {
            val hash = abs((worldSlot * 73 + side * 31) % 11)
            val worldX = side * (11.2f + (hash % 4) * 1.4f)
            val sx = centerX + ((worldX - camX) / z) * focal
            val sy = horizonY - ((floorYWorld - camY) / z) * focal
            if (sx < -w * 0.2f || sx > w * 1.2f || sy < horizonY || sy > h * 1.25f) continue

            if (hash < 4) {
                drawScrollingCactus(sx, sy, (scale * 1.15f).coerceIn(6f, 88f))
            } else if (hash < 8) {
                drawScrollingPebbles(sx, sy, (scale * 0.65f).coerceIn(4f, 44f), side)
            } else {
                drawScrollingScrub(sx, sy, (scale * 0.72f).coerceIn(5f, 42f))
            }
        }
    }
}

private fun DrawScope.drawScrollingCactus(cx: Float, baseY: Float, s: Float) {
    val outline = (s * 0.085f).coerceIn(1.5f, 4.5f)
    // Contact shadow
    drawOval(InkEspresso.copy(alpha = 0.22f), Offset(cx - s * 0.48f, baseY - s * 0.1f), Size(s * 0.96f, s * 0.22f))
    // Trunk
    drawRoundRect(SageGreen, Offset(cx - s * 0.20f, baseY - s * 1.32f), Size(s * 0.40f, s * 1.35f), CornerRadius(s * 0.20f, s * 0.20f))
    drawRoundRect(SageGreenDeep, Offset(cx + s * 0.02f, baseY - s * 1.22f), Size(s * 0.16f, s * 1.20f), CornerRadius(s * 0.10f, s * 0.10f))
    drawRoundRect(InkEspresso, Offset(cx - s * 0.20f, baseY - s * 1.32f), Size(s * 0.40f, s * 1.35f), CornerRadius(s * 0.20f, s * 0.20f), style = Stroke(outline))
    // Left arm
    drawRoundRect(SageGreen, Offset(cx - s * 0.56f, baseY - s * 0.92f), Size(s * 0.28f, s * 0.52f), CornerRadius(s * 0.14f, s * 0.14f))
    drawRoundRect(InkEspresso, Offset(cx - s * 0.56f, baseY - s * 0.92f), Size(s * 0.28f, s * 0.52f), CornerRadius(s * 0.14f, s * 0.14f), style = Stroke(outline))
    // Right arm
    drawRoundRect(SageGreen, Offset(cx + s * 0.28f, baseY - s * 0.78f), Size(s * 0.26f, s * 0.44f), CornerRadius(s * 0.13f, s * 0.13f))
    drawRoundRect(InkEspresso, Offset(cx + s * 0.28f, baseY - s * 0.78f), Size(s * 0.26f, s * 0.44f), CornerRadius(s * 0.13f, s * 0.13f), style = Stroke(outline))
}

private fun DrawScope.drawScrollingPebbles(cx: Float, baseY: Float, s: Float, side: Int) {
    val outline = (s * 0.09f).coerceIn(1.2f, 3.5f)
    // Main boulder pebble
    drawOval(Color(0xFFC97848), Offset(cx - s * 0.48f, baseY - s * 0.44f), Size(s * 0.96f, s * 0.56f))
    drawOval(Color(0xFFEBA56A), Offset(cx - s * 0.42f, baseY - s * 0.40f), Size(s * 0.62f, s * 0.30f))
    drawOval(InkEspresso, Offset(cx - s * 0.48f, baseY - s * 0.44f), Size(s * 0.96f, s * 0.56f), style = Stroke(outline))
    // Side tiny rock
    val ox = cx + side * s * 0.56f
    drawOval(Color(0xFFBC683C), Offset(ox - s * 0.22f, baseY - s * 0.26f), Size(s * 0.44f, s * 0.30f))
    drawOval(InkEspresso, Offset(ox - s * 0.22f, baseY - s * 0.26f), Size(s * 0.44f, s * 0.30f), style = Stroke(outline))
}

private fun DrawScope.drawScrollingScrub(cx: Float, baseY: Float, s: Float) {
    val outline = (s * 0.09f).coerceIn(1.2f, 3.5f)
    drawLine(InkEspresso, Offset(cx, baseY), Offset(cx - s * 0.45f, baseY - s * 0.48f), outline + 2.2f, StrokeCap.Round)
    drawLine(InkEspresso, Offset(cx, baseY), Offset(cx, baseY - s * 0.60f), outline + 2.2f, StrokeCap.Round)
    drawLine(InkEspresso, Offset(cx, baseY), Offset(cx + s * 0.45f, baseY - s * 0.44f), outline + 2.2f, StrokeCap.Round)
    drawLine(Color(0xFF83B859), Offset(cx, baseY), Offset(cx - s * 0.45f, baseY - s * 0.48f), outline + 0.4f, StrokeCap.Round)
    drawLine(Color(0xFF9ED06B), Offset(cx, baseY), Offset(cx, baseY - s * 0.60f), outline + 0.4f, StrokeCap.Round)
    drawLine(Color(0xFF83B859), Offset(cx, baseY), Offset(cx + s * 0.45f, baseY - s * 0.44f), outline + 0.4f, StrokeCap.Round)
}

internal fun DrawScope.drawDesertCartoonProp(
    prop: CanyonProp,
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
    val topY = prop.yBase + prop.height

    val fxInner = centerX + ((innerX - camX) / z) * focal
    val fxOuter = centerX + ((outerX - camX) / z) * focal
    val fyBase = horizonY - ((prop.yBase - camY) / z) * focal
    val fyTop = horizonY - ((topY - camY) / z) * focal
    val bxInner = centerX + ((innerX - camX) / zBack) * focal
    val byBase = horizonY - ((prop.yBase - camY) / zBack) * focal
    val byTop = horizonY - ((topY - camY) / zBack) * focal

    val fog = ((z - 16f) / 96f).coerceIn(0f, 0.58f)
    val outlineW = (4.8f * (1f - fog * 0.48f)).coerceAtLeast(1.8f)

    // Flat two-tone comic rock colors
    val sideColor = if (prop.side < 0) Color(0xFFF39D5D) else Color(0xFFD16D3C)
    val frontColor = if (prop.shadeBias > 0.5f) Color(0xFFE07943) else Color(0xFFC45B32)
    val capColor = Color(0xFFFCC884)

    // Side extruded face
    accentPath.reset()
    accentPath.moveTo(fxInner, fyBase)
    accentPath.lineTo(fxInner, fyTop)
    accentPath.lineTo(bxInner, byTop)
    accentPath.lineTo(bxInner, byBase)
    accentPath.close()
    drawPath(accentPath, sideColor.copy(alpha = 1f - fog * 0.2f))
    drawPath(accentPath, InkEspresso.copy(alpha = 1f - fog * 0.35f), style = Stroke(outlineW, join = StrokeJoin.Round))

    // Main front mesa silhouette
    path.reset()
    when (prop.variant) {
        1 -> {
            val tipX = (fxInner + fxOuter) * 0.5f - prop.side * (fxOuter - fxInner) * 0.1f
            path.moveTo(fxInner, fyBase)
            path.lineTo(fxInner + (fxOuter - fxInner) * 0.18f, fyTop + (fyBase - fyTop) * 0.24f)
            path.lineTo(tipX, fyTop)
            path.lineTo(fxOuter, fyBase)
        }
        2 -> {
            val midX = (fxInner + fxOuter) * 0.52f
            val stepY = fyTop + (fyBase - fyTop) * 0.36f
            path.moveTo(fxInner, fyBase)
            path.lineTo(fxInner, stepY)
            path.lineTo(midX, stepY)
            path.lineTo(midX, fyTop)
            path.lineTo(fxOuter, fyTop)
            path.lineTo(fxOuter, fyBase)
        }
        else -> {
            val taper = (fxOuter - fxInner) * 0.10f
            path.moveTo(fxInner, fyBase)
            path.lineTo(fxInner + taper, fyTop)
            path.lineTo(fxOuter - taper, fyTop)
            path.lineTo(fxOuter, fyBase)
        }
    }
    path.close()
    drawPath(path, frontColor.copy(alpha = 1f - fog * 0.16f))

    // Clean horizontal canyon strata band for hand-painted desert flavor
    if (z < 76f) {
        val strataY = fyTop + (fyBase - fyTop) * 0.44f
        val leftX = min(fxInner, fxOuter)
        val rightX = max(fxInner, fxOuter)
        drawLine(
            color = capColor.copy(alpha = (1f - fog) * 0.55f),
            start = Offset(leftX + (rightX - leftX) * 0.12f, strataY),
            end = Offset(rightX - (rightX - leftX) * 0.12f, strataY),
            strokeWidth = (outlineW * 1.4f).coerceAtLeast(2f),
            cap = StrokeCap.Round,
        )
    }

    // Crisp bold outer espresso ink line
    drawPath(path, InkEspresso.copy(alpha = 1f - fog * 0.3f), style = Stroke(outlineW, join = StrokeJoin.Round))
}

internal fun DrawScope.drawComicBurst(
    sx: Float,
    sy: Float,
    r: Float,
    lifeRatio: Float,
    path: Path,
) {
    val spikes = 9
    val outerR = r * (0.65f + (1f - lifeRatio) * 1.15f)
    val innerR = outerR * 0.54f
    path.reset()
    for (i in 0 until spikes * 2) {
        val ang = (i.toFloat() / (spikes * 2)) * 2f * PI.toFloat() - 0.3f
        val rad = if (i % 2 == 0) outerR else innerR
        val px = sx + cos(ang) * rad
        val py = sy + sin(ang) * rad
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    val alpha = lifeRatio.coerceIn(0f, 1f)
    drawPath(path, TangerinePop.copy(alpha = alpha))
    drawPath(path, InkEspresso.copy(alpha = alpha), style = Stroke(width = 3.2f, join = StrokeJoin.Round))
    drawCircle(SunbeamGold.copy(alpha = alpha), innerR * 0.72f, Offset(sx, sy))
    drawCircle(CreamHighlight.copy(alpha = alpha), innerR * 0.38f, Offset(sx, sy))
}

internal fun DrawScope.drawCartoonFlyingCoins(
    coins: Array<FlyingCoin>,
    w: Float,
    h: Float,
    endXFrac: Float,
    endYFrac: Float,
) {
    val endX = w * endXFrac
    val endY = h * endYFrac
    val baseRadius = (h * 0.032f).coerceIn(11f, 20f)

    for (i in coins.indices) {
        val fc = coins[i]
        if (!fc.active) continue
        val t = (fc.elapsed / fc.duration).coerceIn(0f, 1f)
        // Ease-in-out curve for snappy pop & glide into counter
        val u = 1f - t
        val sx = fc.startX * w
        val sy = fc.startY * h
        val cx = fc.controlX * w
        val cy = fc.controlY * h

        val px = u * u * sx + 2f * u * t * cx + t * t * endX
        val py = u * u * sy + 2f * u * t * cy + t * t * endY

        val scale = if (t < 0.25f) 0.55f + (t / 0.25f) * 0.65f else 1.2f - ((t - 0.25f) / 0.75f) * 0.45f
        val spinWidth = (0.35f + 0.65f * abs(cos(fc.spinPhase))) * baseRadius * scale
        val coinH = baseRadius * scale

        // Outer espresso ink rim
        drawOval(
            color = InkEspresso,
            topLeft = Offset(px - spinWidth - 2.6f, py - coinH - 2.6f),
            size = Size((spinWidth + 2.6f) * 2f, (coinH + 2.6f) * 2f),
        )
        // Deep gold body edge
        drawOval(
            color = SunbeamGoldDeep,
            topLeft = Offset(px - spinWidth, py - coinH),
            size = Size(spinWidth * 2f, coinH * 2f),
        )
        // Sunbeam gold front face
        drawOval(
            color = SunbeamGold,
            topLeft = Offset(px - spinWidth * 0.82f, py - coinH * 0.84f),
            size = Size(spinWidth * 1.64f, coinH * 1.64f),
        )
        // Specular cream comic gleam
        drawOval(
            color = CreamHighlight,
            topLeft = Offset(px - spinWidth * 0.48f, py - coinH * 0.58f),
            size = Size(spinWidth * 0.52f, coinH * 0.48f),
        )
    }
}

/**
 * Helper to draw a chunky cartoon cockpit wing pod pair that visibly banks and tilts with steering.
 */
internal fun DrawScope.drawCartoonWingPods(
    w: Float,
    h: Float,
    aimX: Float,
    bankDeg: Float,
    muzzleLeft: Float,
    muzzleRight: Float,
    boostBlend: Float,
    podColor: Color,
    laserColor: Color,
    boostColor: Color,
    path: Path,
    timeSec: Float,
) {
    val swayX = -aimX * 34f
    val rL = muzzleLeft * 16f
    val rR = muzzleRight * 16f
    val accent = if (boostBlend > 0.35f) boostColor else laserColor

    // Subtle tilting nose frame rim at very bottom center for unmistakable FPV drone banking feel
    rotate(degrees = bankDeg * 1.15f, pivot = Offset(w * 0.5f, h * 1.06f)) {
        path.reset()
        path.moveTo(w * 0.32f, h + 16f)
        path.quadraticTo(w * 0.5f, h - 18f - boostBlend * 6f, w * 0.68f, h + 16f)
        path.close()
        drawPath(path, podColor)
        drawPath(path, InkEspresso, style = Stroke(4.5f, join = StrokeJoin.Round))
        drawOval(
            color = accent.copy(alpha = 0.65f + boostBlend * 0.35f),
            topLeft = Offset(w * 0.47f, h - 9f),
            size = Size(w * 0.06f, 8f),
        )

        // Left wing gun pod
        val lx = w * 0.145f + swayX
        drawCartoonPodBody(path, lx, h + 10f, -1f, rL, podColor, accent, muzzleLeft, timeSec)
        // Right wing gun pod
        val rx = w * 0.855f + swayX
        drawCartoonPodBody(path, rx, h + 10f, 1f, rR, podColor, accent, muzzleRight, timeSec)
    }
}

private fun DrawScope.drawCartoonPodBody(
    path: Path,
    baseX: Float,
    baseY: Float,
    sideSign: Float,
    recoil: Float,
    podColor: Color,
    accent: Color,
    muzzle: Float,
    timeSec: Float,
) {
    val tipX = baseX - sideSign * 14f
    val tipY = baseY - 62f + recoil

    // Pod silhouette
    path.reset()
    path.moveTo(baseX + sideSign * 42f, baseY + 12f)
    path.lineTo(tipX + sideSign * 14f, tipY)
    path.lineTo(tipX - sideSign * 18f, tipY + 6f)
    path.lineTo(baseX - sideSign * 20f, baseY + 12f)
    path.close()
    drawPath(path, podColor)
    // Gloss stripe
    drawLine(CreamHighlight.copy(alpha = 0.35f), Offset(tipX + sideSign * 2f, tipY + 8f), Offset(baseX + sideSign * 16f, baseY - 4f), 6f, StrokeCap.Round)
    // Bold espresso ink outline
    drawPath(path, InkEspresso, style = Stroke(4.5f, join = StrokeJoin.Round))

    // Glowing barrel strip
    drawLine(accent, Offset(tipX - sideSign * 2f, tipY + 10f), Offset(baseX - sideSign * 2f, baseY - 12f), 7f, StrokeCap.Round)
    drawLine(CreamHighlight, Offset(tipX - sideSign * 2f, tipY + 12f), Offset(baseX - sideSign * 2f, baseY - 22f), 2.5f, StrokeCap.Round)

    // Comic starburst muzzle flash
    if (muzzle > 0.06f) {
        val fx = tipX - sideSign * 4f
        val fy = tipY - 8f
        val fr = 32f * muzzle * (0.9f + 0.1f * sin(timeSec * 60f))
        drawCircle(InkEspresso, fr + 3.5f, Offset(fx, fy))
        drawCircle(SunbeamGold, fr, Offset(fx, fy))
        drawCircle(CreamHighlight, fr * 0.56f, Offset(fx, fy))
    }
}
