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
import com.example.game.assets.WorldId
import com.example.game.model.EnemyUnit
import com.example.game.model.PlayerState
import com.example.game.model.PowerUpItem
import com.example.game.model.PowerUpKind
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.TangerinePop
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Dynamic world weather overlays: snow squalls, neon rain + lightning flashes,
 * sand gusts, warm speed pollen, and deep-space meteor showers. Zero allocations per frame.
 */
internal fun DrawScope.drawDynamicWeather(
    world: WorldId,
    w: Float,
    h: Float,
    horizonY: Float,
    timeSec: Float,
    boostBlend: Float,
) {
    when (world) {
        WorldId.SNOWY_MOUNTAINS -> {
            // Slanted blizzard snow squalls
            val drift = 0.08f + boostBlend * 0.14f
            for (i in 0 until 28) {
                val fx = ((i * 0.091f + timeSec * drift * (0.7f + (i % 3) * 0.35f)) % 1.1f) * w
                val fy = ((i * 0.137f + timeSec * (0.28f + (i % 4) * 0.09f)) % 1.08f) * h
                val r = 2.4f + (i % 3) * 1.9f
                drawCircle(Color.White.copy(alpha = 0.58f), r, Offset(fx, fy))
            }
        }
        WorldId.NEON_CITY -> {
            // Diagonal synth rain streaks + rare atmospheric lightning flash
            val speed = 1.15f + boostBlend * 0.65f
            for (i in 0 until 24) {
                val x = ((i * 0.073f - timeSec * 0.12f) % 1.0f + 1.0f) % 1.0f * w
                val y = ((i * 0.119f + timeSec * speed * (0.8f + (i % 3) * 0.25f)) % 1.1f) * h
                val col = if (i % 3 == 0) Color(0xFF5CF2FF) else Color(0xFFFF68CE)
                drawLine(col.copy(alpha = 0.28f), Offset(x, y), Offset(x - 10f, y + 34f), 2.0f, StrokeCap.Round)
            }
            val flashPhase = (timeSec % 7.5f)
            if (flashPhase < 0.11f) {
                val alpha = (1f - flashPhase / 0.11f) * 0.20f
                drawRect(Color(0xFFCFF8FF).copy(alpha = alpha), Offset.Zero, Size(w, horizonY + 80f))
            }
        }
        WorldId.SPACE -> {
            // Occasional shooting stars / meteors across upper sky
            for (i in 0 until 4) {
                val cycle = ((timeSec * 0.26f + i * 0.27f) % 1.0f)
                if (cycle < 0.26f) {
                    val p = cycle / 0.26f
                    val sx = w * (0.12f + i * 0.23f + p * 0.22f)
                    val sy = h * (0.06f + (i % 2) * 0.09f + p * 0.16f)
                    val fade = 1f - p
                    drawLine(
                        color = Color(0xFFB4F6FF).copy(alpha = fade * 0.85f),
                        start = Offset(sx, sy),
                        end = Offset(sx - 56f * fade, sy - 32f * fade),
                        strokeWidth = 3.2f,
                        cap = StrokeCap.Round,
                    )
                    drawCircle(Color.White.copy(alpha = fade), 3.4f, Offset(sx, sy))
                }
            }
        }
        WorldId.DESERT_CANYON -> {
            // Warm horizontal canyon sand gusts
            for (i in 0 until 12) {
                val x = ((i * 0.17f - timeSec * (0.28f + boostBlend * 0.35f)) % 1.2f + 1.2f) % 1.2f * w - w * 0.1f
                val y = horizonY + ((i * 0.09f) % 0.55f) * h
                drawLine(Color(0xFFFFE0B2).copy(alpha = 0.24f), Offset(x, y), Offset(x + 70f + (i % 3) * 35f, y + 6f), 2.8f, StrokeCap.Round)
            }
        }
        WorldId.ROADWAYS -> {
            // Sunlit breeze motes drifting sideways
            for (i in 0 until 14) {
                val x = ((i * 0.14f + timeSec * (0.10f + boostBlend * 0.22f)) % 1.08f) * w
                val y = ((i * 0.11f + sin(timeSec * 1.4f + i) * 0.03f) % 0.85f) * h
                drawCircle(Color(0xFFFFF4C2).copy(alpha = 0.42f), 2.2f + (i % 2) * 1.6f, Offset(x, y))
            }
        }
    }
}

/**
 * Draws a spinning collectible power-up ring (Shield, Rapid Fire, or Coin Magnet).
 */
internal fun DrawScope.drawPowerUpRing(
    item: PowerUpItem,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    path: Path,
) {
    if (!item.active || item.z <= 1.8f) return
    val scale = focal / item.z
    val bob = sin(item.phase) * 0.28f
    val sx = centerX + ((item.x - camX) / item.z) * focal
    val sy = horizonY - ((item.y + bob - camY) / item.z) * focal
    val r = (scale * 1.25f).coerceIn(10f, 72f)

    // Floor contact shadow
    val shY = horizonY - ((-4.15f - camY) / item.z) * focal
    drawOval(
        InkEspresso.copy(alpha = 0.24f),
        Offset(sx - r * 0.72f, shY - r * 0.14f),
        Size(r * 1.44f, r * 0.28f),
    )

    val ringCol = when (item.kind) {
        PowerUpKind.SHIELD -> SkyTeal
        PowerUpKind.RAPID_FIRE -> TangerinePop
        PowerUpKind.COIN_MAGNET -> SunbeamGold
    }

    // Glowing halo + bold cartoon ring
    drawCircle(ringCol.copy(alpha = 0.28f), r * 1.28f, Offset(sx, sy))
    rotate(degrees = item.phase * 48f, pivot = Offset(sx, sy)) {
        drawCircle(InkEspresso, r + 3.5f, Offset(sx, sy), style = Stroke(width = (r * 0.24f).coerceIn(4f, 11f)))
        drawCircle(ringCol, r, Offset(sx, sy), style = Stroke(width = (r * 0.16f).coerceIn(2.5f, 8f)))
    }
    drawCircle(CreamHighlight.copy(alpha = 0.90f), r * 0.70f, Offset(sx, sy))
    drawCircle(InkEspresso, r * 0.70f, Offset(sx, sy), style = Stroke(width = 2.6f))

    // Unmistakable center glyph per power-up type
    path.reset()
    when (item.kind) {
        PowerUpKind.SHIELD -> {
            path.moveTo(sx, sy - r * 0.42f)
            path.lineTo(sx + r * 0.34f, sy - r * 0.24f)
            path.lineTo(sx + r * 0.26f, sy + r * 0.18f)
            path.lineTo(sx, sy + r * 0.42f)
            path.lineTo(sx - r * 0.26f, sy + r * 0.18f)
            path.lineTo(sx - r * 0.34f, sy - r * 0.24f)
            path.close()
            drawPath(path, SkyTeal)
            drawPath(path, InkEspresso, style = Stroke(2.2f, join = StrokeJoin.Round))
        }
        PowerUpKind.RAPID_FIRE -> {
            path.moveTo(sx + r * 0.12f, sy - r * 0.44f)
            path.lineTo(sx - r * 0.26f, sy + r * 0.04f)
            path.lineTo(sx + r * 0.02f, sy + r * 0.04f)
            path.lineTo(sx - r * 0.14f, sy + r * 0.44f)
            path.lineTo(sx + r * 0.28f, sy - r * 0.06f)
            path.lineTo(sx - r * 0.02f, sy - r * 0.06f)
            path.close()
            drawPath(path, TangerinePop)
            drawPath(path, InkEspresso, style = Stroke(2.0f, join = StrokeJoin.Round))
        }
        PowerUpKind.COIN_MAGNET -> {
            drawCircle(SunbeamGold, r * 0.34f, Offset(sx, sy))
            drawCircle(InkEspresso, r * 0.34f, Offset(sx, sy), style = Stroke(2.4f))
            drawCircle(SageGreen, r * 0.14f, Offset(sx, sy))
        }
    }
}

/**
 * Energy shield bubble around the player drone when a Shield power-up is active.
 */
internal fun DrawScope.drawPlayerShieldBubble(
    player: PlayerState,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    timeSec: Float,
) {
    if (player.shieldTimer <= 0f) return
    val z = player.droneZ.coerceAtLeast(2f)
    val sx = centerX + ((player.droneX - camX) / z) * focal
    val sy = horizonY - ((player.droneY - camY) / z) * focal
    val pulse = 1f + sin(timeSec * 8f) * 0.05f
    val rx = (focal / z) * 2.45f * pulse
    val ry = (focal / z) * 1.48f * pulse
    val flashAlpha = if (player.shieldTimer < 2f) 0.35f + 0.35f * sin(timeSec * 22f) else 0.72f
    drawOval(SkyTeal.copy(alpha = 0.20f * flashAlpha), Offset(sx - rx, sy - ry), Size(rx * 2f, ry * 2f))
    drawOval(Color(0xFF91F3FF).copy(alpha = flashAlpha), Offset(sx - rx, sy - ry), Size(rx * 2f, ry * 2f), style = Stroke(4.5f))
    drawOval(CreamHighlight.copy(alpha = 0.55f * flashAlpha), Offset(sx - rx * 0.62f, sy - ry * 0.72f), Size(rx * 0.55f, ry * 0.24f))
}

/**
 * Expanding EMP Special shockwave ring radiating from the player drone.
 */
internal fun DrawScope.drawEmpShockwave(
    player: PlayerState,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
) {
    if (player.empWaveTimer <= 0f) return
    val progress = 1f - player.empWaveTimer
    val z = player.droneZ.coerceAtLeast(2f)
    val sx = centerX + ((player.droneX - camX) / z) * focal
    val sy = horizonY - ((player.droneY - camY) / z) * focal
    val maxR = size.width * 0.95f
    val r = 24f + progress * maxR
    val alpha = (1f - progress).coerceIn(0f, 1f)
    drawRect(Color(0xFF7BE8FF).copy(alpha = alpha * 0.22f), Offset.Zero, size)
    drawCircle(Color(0xFF7BE8FF).copy(alpha = alpha * 0.92f), r, Offset(sx, sy), style = Stroke(width = 18f * alpha + 4f))
    drawCircle(SunbeamGold.copy(alpha = alpha * 0.78f), (r * 0.76f).coerceAtLeast(8f), Offset(sx, sy), style = Stroke(width = 9f * alpha + 2f))
}

/**
 * Crisp directional damage chevron along screen left/right/top edge when hit off-center.
 */
internal fun DrawScope.drawDirectionalDamageArrow(
    w: Float,
    h: Float,
    hitDirFlash: Float,
    hitDirX: Float,
    path: Path,
) {
    if (hitDirFlash <= 0.05f) return
    val alpha = hitDirFlash.coerceIn(0f, 1f)
    val cx = w * 0.5f + hitDirX * w * 0.34f
    val cy = h * 0.5f
    val angleDeg = when {
        hitDirX < -0.22f -> 180f
        hitDirX > 0.22f -> 0f
        else -> -90f
    }
    rotate(degrees = angleDeg, pivot = Offset(cx, cy)) {
        path.reset()
        path.moveTo(cx + 34f, cy)
        path.lineTo(cx - 12f, cy - 28f)
        path.lineTo(cx + 2f, cy)
        path.lineTo(cx - 12f, cy + 28f)
        path.close()
        drawPath(path, InkEspresso.copy(alpha = alpha * 0.72f), style = Stroke(9f, join = StrokeJoin.Round))
        drawPath(path, BerryCoral.copy(alpha = alpha * 0.95f))
    }
}

/**
 * Dynamic Dawn -> Noon -> Dusk -> Twilight atmospheric wash driven by mission progress.
 */
internal fun DrawScope.drawTimeOfDayOverlay(
    todPhase: Float,
    world: WorldId,
    w: Float,
    h: Float,
    horizonY: Float,
) {
    val p = todPhase.coerceIn(0f, 1f)
    val strengthScale = when (world) {
        WorldId.SPACE -> 0.22f
        WorldId.NEON_CITY -> 0.35f
        else -> 1f
    }
    val topTint: Color
    val horizonTint: Color
    val alpha: Float
    when {
        p < 0.33f -> {
            val t = p / 0.33f
            topTint = lerp(Color(0xFFFFB27D), Color(0xFFFFE5B4), t)
            horizonTint = lerp(Color(0xFFFF8F6B), Color(0xFFFFF4D2), t)
            alpha = (0.16f - t * 0.11f) * strengthScale
        }
        p < 0.68f -> {
            val t = (p - 0.33f) / 0.35f
            topTint = lerp(Color(0xFFFFF0C8), Color(0xFFFF8E53), t)
            horizonTint = lerp(Color(0xFFFFF7DC), Color(0xFFFF5E66), t)
            alpha = (0.04f + t * 0.14f) * strengthScale
        }
        else -> {
            val t = (p - 0.68f) / 0.32f
            topTint = lerp(Color(0xFFFF7A45), Color(0xFF3E296B), t)
            horizonTint = lerp(Color(0xFFFF5E66), Color(0xFFB3578E), t)
            alpha = (0.18f + t * 0.08f) * strengthScale
        }
    }
    if (alpha <= 0.005f) return
    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(
                topTint.copy(alpha = alpha),
                horizonTint.copy(alpha = alpha * 0.85f),
                horizonTint.copy(alpha = alpha * 0.15f),
            ),
            startY = 0f,
            endY = horizonY + h * 0.32f,
        ),
        topLeft = Offset.Zero,
        size = Size(w, h),
    )
}

/**
 * Glowing golden bullseye weak-spot oscillating across the Mini-Boss hull for 2.2x CRIT hits.
 */
internal fun DrawScope.drawBossWeakSpot(
    boss: EnemyUnit,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    timeSec: Float,
) {
    if (!boss.weakSpotActive || boss.z <= 2f) return
    val wx = boss.x + boss.weakSpotOffsetX
    val wy = boss.y + boss.weakSpotOffsetY
    val sx = centerX + ((wx - camX) / boss.z) * focal
    val sy = horizonY - ((wy - camY) / boss.z) * focal
    val pulse = 0.88f + 0.16f * sin(timeSec * 14f)
    val r = ((focal / boss.z) * 1.15f * pulse).coerceIn(10f, 52f)

    // Soft glowing beacon halo
    drawCircle(SunbeamGold.copy(alpha = 0.28f), r * 1.55f, Offset(sx, sy))
    drawCircle(InkEspresso, r * 0.96f, Offset(sx, sy), style = Stroke(width = (r * 0.22f).coerceIn(3f, 8f)))
    drawCircle(SunbeamGold, r * 0.86f, Offset(sx, sy), style = Stroke(width = (r * 0.14f).coerceIn(2f, 6f)))

    // Spinning crosshairs
    rotate(degrees = timeSec * 90f, pivot = Offset(sx, sy)) {
        for (i in 0 until 4) {
            val ang = i * (Math.PI / 2.0)
            val cosA = cos(ang).toFloat()
            val sinA = sin(ang).toFloat()
            drawLine(
                color = CreamHighlight,
                start = Offset(sx + cosA * r * 0.45f, sy + sinA * r * 0.45f),
                end = Offset(sx + cosA * r * 1.18f, sy + sinA * r * 1.18f),
                strokeWidth = (r * 0.11f).coerceIn(2f, 5f),
                cap = StrokeCap.Round,
            )
        }
    }
    drawCircle(BerryCoral, r * 0.42f, Offset(sx, sy))
    drawCircle(CreamHighlight, r * 0.18f, Offset(sx, sy))
}

/**
 * Swirling SkyTeal slipstream vortex halo surrounding the player drone during Barrel Roll i-frames.
 */
internal fun DrawScope.drawRollSlipstream(
    player: PlayerState,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    timeSec: Float,
) {
    if (!player.isRolling) return
    val z = player.droneZ.coerceAtLeast(2f)
    val sx = centerX + ((player.droneX - camX) / z) * focal
    val sy = horizonY - ((player.droneY - camY) / z) * focal
    val r = (focal / z) * 2.25f
    val spinDeg = Math.toDegrees(player.rollSpinRad.toDouble()).toFloat()
    rotate(degrees = spinDeg, pivot = Offset(sx, sy)) {
        drawArc(
            color = SkyTeal.copy(alpha = 0.85f),
            startAngle = 0f,
            sweepAngle = 115f,
            useCenter = false,
            topLeft = Offset(sx - r, sy - r * 0.65f),
            size = Size(r * 2f, r * 1.3f),
            style = Stroke(width = 7f, cap = StrokeCap.Round),
        )
        drawArc(
            color = CreamHighlight.copy(alpha = 0.90f),
            startAngle = 180f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = Offset(sx - r * 0.85f, sy - r * 0.55f),
            size = Size(r * 1.7f, r * 1.1f),
            style = Stroke(width = 4.5f, cap = StrokeCap.Round),
        )
    }
    drawCircle(SkyTeal.copy(alpha = 0.14f + 0.08f * sin(timeSec * 36f)), r * 1.05f, Offset(sx, sy))
}

/**
 * Radial comic action speedlines along the viewport perimeter during Boost & Barrel Roll.
 */
internal fun DrawScope.drawSpeedlines(
    w: Float,
    h: Float,
    intensity: Float,
    timeSec: Float,
    color: Color,
) {
    val amt = intensity.coerceIn(0f, 1f)
    if (amt <= 0.05f) return
    val cx = w * 0.5f
    val cy = h * 0.44f
    val outerR = min(w, h) * 0.92f
    val count = 18
    for (i in 0 until count) {
        val baseAngle = (i.toFloat() / count) * 6.28318f + (i % 2) * 0.11f
        val pulse = ((timeSec * 14f + i * 0.67f) % 1.0f)
        val innerR = outerR * (0.46f + pulse * 0.22f)
        val len = outerR * (0.24f + amt * 0.20f)
        val cosA = cos(baseAngle)
        val sinA = sin(baseAngle)
        val start = Offset(cx + cosA * innerR, cy + sinA * innerR)
        val end = Offset(cx + cosA * (innerR + len), cy + sinA * (innerR + len))
        drawLine(
            color = color.copy(alpha = amt * (0.35f + (i % 3) * 0.12f)),
            start = start,
            end = end,
            strokeWidth = (2.2f + (i % 2) * 2.2f) * amt + 1f,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Pulsing coral edge heartbeat vignette when player hull drops below 30%.
 */
internal fun DrawScope.drawLowHullVignette(
    w: Float,
    h: Float,
    hpFraction: Float,
    timeSec: Float,
) {
    if (hpFraction >= 0.30f) return
    val severity = ((0.30f - hpFraction) / 0.30f).coerceIn(0f, 1f)
    val heartbeat = (0.55f + 0.45f * sin(timeSec * (6.5f + severity * 5f))).coerceIn(0.2f, 1f)
    val alpha = (0.14f + severity * 0.28f) * heartbeat
    val maxDim = if (w > h) w else h
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color.Transparent, Color.Transparent, BerryCoral.copy(alpha = alpha)),
            center = Offset(w * 0.5f, h * 0.5f),
            radius = maxDim * 0.68f,
        ),
        topLeft = Offset.Zero,
        size = Size(w, h),
    )
}
