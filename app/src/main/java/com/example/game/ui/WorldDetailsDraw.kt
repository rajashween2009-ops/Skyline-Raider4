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
import androidx.compose.ui.graphics.lerp
import com.example.game.assets.WorldId
import com.example.game.assets.WorldPalette
import com.example.game.engine.GameEngine
import com.example.game.model.CritterKind
import com.example.game.model.WorldCritter
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.TangerinePop
import kotlin.math.abs
import kotlin.math.sin

private val CAR_COLORS = arrayOf(
    Color(0xFFE8524A), // Cherry red
    Color(0xFF39A8E8), // Highway blue
    Color(0xFFFFC845), // Taxi gold
    Color(0xFF56C271), // Mint green
    Color(0xFFFF8F3F), // Tangerine
    Color(0xFFF2F0E8), // Cream sedan
)

private val PERSON_COATS = arrayOf(
    Color(0xFFE86A53),
    Color(0xFF4CA8D8),
    Color(0xFFF5B942),
    Color(0xFF6AB86E),
    Color(0xFF9C69D1),
)

private val PLANET_COLORS = arrayOf(
    Color(0xFFE89362), // Ringed amber
    Color(0xFF5EC4E8), // Ice giant
    Color(0xFFD971A6), // Coral gas world
    Color(0xFF7AD69E), // Mint moon
)

/**
 * Renders animated background life & environmental details tailored per world:
 * animals (camels, birds, penguins, polar bears, deer), people & skiers,
 * roadway cars/buses/trucks/trees/lamps, and space craters/planets/asteroids/UFOs/aliens.
 */
internal fun DrawScope.drawWorldCritter(
    c: WorldCritter,
    palette: WorldPalette,
    world: WorldId,
    isCartoon: Boolean,
    path: Path,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    timeSec: Float,
) {
    if (!c.active || c.z <= 1.5f || c.z >= GameEngine.PROP_FAR_SPAWN_Z) return

    val fadeIn = ((GameEngine.PROP_FAR_SPAWN_Z - c.z) / 30f).coerceIn(0f, 1f)
    val fogT = ((c.z - 26f) / (GameEngine.PROP_FAR_SPAWN_Z - 34f)).coerceIn(0f, 1f)
    val alpha = fadeIn * ((c.z - 1.5f) / 2.2f).coerceIn(0f, 1f)
    if (alpha <= 0.02f) return

    val fogTarget = if (isCartoon) Color(0xFFFFCEA2) else palette.fogColor
    val fogBlend = fogT * if (isCartoon) 0.58f else 0.72f
    fun col(raw: Color): Color = lerp(raw, fogTarget, fogBlend).copy(alpha = alpha)

    val s = (focal / c.z) * c.scale
    val sx = centerX + ((c.x - camX) / c.z) * focal
    val sy = horizonY - ((c.y - camY) / c.z) * focal
    val outline = InkEspresso.copy(alpha = alpha * (1f - fogT * 0.5f))
    val ow = (s * 0.08f).coerceIn(1.2f, 3.2f)

    // Subtle ground contact shadow for grounded critters
    if (c.kind != CritterKind.BIRD && c.kind != CritterKind.PLANET && c.kind != CritterKind.ASTEROID && c.kind != CritterKind.CRATER) {
        val floorY = horizonY - ((-4.2f - camY) / c.z) * focal
        val shRx = (s * if (c.kind == CritterKind.BUS || c.kind == CritterKind.TRUCK) 1.5f else if (c.kind == CritterKind.UFO) 1.7f else 0.7f).coerceAtLeast(3f)
        val shRy = (shRx * 0.24f).coerceAtLeast(1.5f)
        drawOval(Color.Black.copy(alpha = alpha * (1f - fogT) * 0.24f), Offset(sx - shRx, floorY - shRy * 0.5f), Size(shRx * 2f, shRy))
    }

    when (c.kind) {
        CritterKind.CRATER -> {
            val rx = (s * 2.5f).coerceAtLeast(5f)
            val ry = (rx * 0.28f).coerceAtLeast(2f)
            // Bright sunlit rim
            drawOval(col(Color(0xFF8B88B3)), Offset(sx - rx * 1.12f, sy - ry * 1.12f), Size(rx * 2.24f, ry * 2.24f))
            // Recessed dark crater bowl
            drawOval(col(Color(0xFF1A1733)), Offset(sx - rx * 0.88f, sy - ry * 0.82f), Size(rx * 1.76f, ry * 1.64f))
            // Inner bounce crescent
            drawArc(col(Color(0xFF53507A)), 18f, 145f, false, Offset(sx - rx * 0.84f, sy - ry * 0.76f), Size(rx * 1.68f, ry * 1.52f), style = Stroke((ow * 0.8f).coerceAtLeast(1.2f)))
        }
        CritterKind.PLANET -> {
            val r = (s * 2.8f).coerceIn(8f, 110f)
            val pCol = PLANET_COLORS[abs(c.colorIndex) % PLANET_COLORS.size]
            // Back ring half
            if (c.colorIndex % 2 == 0) {
                drawArc(col(Color(0xFFF2D49C)), 180f, 180f, false, Offset(sx - r * 1.85f, sy - r * 0.34f), Size(r * 3.7f, r * 0.68f), style = Stroke((r * 0.16f).coerceAtLeast(2.2f)))
            }
            drawCircle(col(pCol), r, Offset(sx, sy))
            // Crescent night shadow on right hemisphere
            drawArc(Color(0xFF0A081C).copy(alpha = alpha * 0.42f), -70f, 140f, true, Offset(sx - r, sy - r), Size(r * 2f, r * 2f))
            drawCircle(CreamHighlight.copy(alpha = alpha * 0.35f), r * 0.25f, Offset(sx - r * 0.36f, sy - r * 0.32f))
            if (c.colorIndex % 2 == 0) {
                // Front ring half
                drawArc(col(Color(0xFFFFE5B4)), 0f, 180f, false, Offset(sx - r * 1.85f, sy - r * 0.34f), Size(r * 3.7f, r * 0.68f), style = Stroke((r * 0.16f).coerceAtLeast(2.2f)))
            }
        }
        CritterKind.ASTEROID -> {
            val r = (s * 1.15f).coerceIn(4f, 44f)
            path.reset()
            path.moveTo(sx - r * 0.9f, sy - r * 0.25f)
            path.lineTo(sx - r * 0.35f, sy - r * 0.85f)
            path.lineTo(sx + r * 0.55f, sy - r * 0.65f)
            path.lineTo(sx + r * 0.95f, sy + r * 0.15f)
            path.lineTo(sx + r * 0.25f, sy + r * 0.82f)
            path.lineTo(sx - r * 0.68f, sy + r * 0.55f)
            path.close()
            drawPath(path, col(Color(0xFF6B658A)))
            drawCircle(col(Color(0xFF3E3A59)), r * 0.24f, Offset(sx - r * 0.18f, sy - r * 0.12f))
            drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
        }
        CritterKind.UFO -> {
            val bob = sin(timeSec * 3.8f + c.phase) * s * 0.22f
            val uy = sy + bob
            val rx = (s * 1.55f).coerceAtLeast(7f)
            val ry = (rx * 0.34f).coerceAtLeast(3f)
            // Soft tractor beam cone below saucer
            val beamCol = Color(0xFF69F0A6).copy(alpha = alpha * (1f - fogT) * 0.26f)
            path.reset()
            path.moveTo(sx - rx * 0.32f, uy + ry * 0.4f)
            path.lineTo(sx + rx * 0.32f, uy + ry * 0.4f)
            path.lineTo(sx + rx * 0.78f, uy + rx * 1.15f)
            path.lineTo(sx - rx * 0.78f, uy + rx * 1.15f)
            path.close()
            drawPath(path, brush = Brush.verticalGradient(listOf(beamCol, Color.Transparent), startY = uy, endY = uy + rx * 1.15f))
            // Glass dome with tiny green alien silhouette inside
            drawArc(col(Color(0xFF8AF5FF)), 180f, 180f, true, Offset(sx - rx * 0.46f, uy - ry * 1.55f), Size(rx * 0.92f, ry * 2.1f))
            drawCircle(col(Color(0xFF64E687)), rx * 0.16f, Offset(sx, uy - ry * 0.65f))
            // Saucer disc
            drawOval(col(Color(0xFF9AA3C2)), Offset(sx - rx, uy - ry), Size(rx * 2f, ry * 2f))
            drawOval(outline, Offset(sx - rx, uy - ry), Size(rx * 2f, ry * 2f), style = Stroke(ow))
            // Blinking rim lights
            for (i in -2..2) {
                val lit = ((timeSec * 6f + c.phase + i).toInt() and 1) == 0
                drawCircle(if (lit) Color(0xFF69F0A6) else SunbeamGold, (rx * 0.085f).coerceAtLeast(1.5f), Offset(sx + i * rx * 0.34f, uy + ry * 0.15f))
            }
        }
        CritterKind.ALIEN -> {
            val h = (s * 1.25f).coerceAtLeast(5f)
            val wave = sin(timeSec * 6.5f + c.phase) * h * 0.22f
            val skin = col(Color(0xFF65E88A))
            // Body & legs
            drawRoundRect(skin, Offset(sx - h * 0.22f, sy - h * 0.68f), Size(h * 0.44f, h * 0.44f), CornerRadius(h * 0.15f, h * 0.15f))
            drawLine(skin, Offset(sx - h * 0.12f, sy - h * 0.26f), Offset(sx - h * 0.16f, sy), strokeWidth = (h * 0.12f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
            drawLine(skin, Offset(sx + h * 0.12f, sy - h * 0.26f), Offset(sx + h * 0.16f, sy), strokeWidth = (h * 0.12f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
            // Waving arms
            drawLine(skin, Offset(sx - h * 0.22f, sy - h * 0.56f), Offset(sx - h * 0.44f, sy - h * 0.82f + wave), strokeWidth = (h * 0.10f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            drawLine(skin, Offset(sx + h * 0.22f, sy - h * 0.56f), Offset(sx + h * 0.44f, sy - h * 0.82f - wave), strokeWidth = (h * 0.10f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            // Big alien head + bubble helmet + antennae + large dark eyes
            val hy = sy - h * 0.92f
            drawCircle(skin, h * 0.28f, Offset(sx, hy))
            drawLine(skin, Offset(sx - h * 0.12f, hy - h * 0.24f), Offset(sx - h * 0.22f, hy - h * 0.44f), strokeWidth = (h * 0.06f).coerceAtLeast(1.2f))
            drawLine(skin, Offset(sx + h * 0.12f, hy - h * 0.24f), Offset(sx + h * 0.22f, hy - h * 0.44f), strokeWidth = (h * 0.06f).coerceAtLeast(1.2f))
            drawCircle(SunbeamGold, (h * 0.06f).coerceAtLeast(1.4f), Offset(sx - h * 0.22f, hy - h * 0.44f))
            drawCircle(SunbeamGold, (h * 0.06f).coerceAtLeast(1.4f), Offset(sx + h * 0.22f, hy - h * 0.44f))
            drawOval(InkEspresso.copy(alpha = alpha), Offset(sx - h * 0.16f, hy - h * 0.08f), Size(h * 0.12f, h * 0.16f))
            drawOval(InkEspresso.copy(alpha = alpha), Offset(sx + h * 0.04f, hy - h * 0.08f), Size(h * 0.12f, h * 0.16f))
            drawCircle(CreamHighlight.copy(alpha = alpha * 0.35f), h * 0.36f, Offset(sx, hy), style = Stroke((ow * 0.6f).coerceAtLeast(1.2f)))
        }
        CritterKind.CAR, CritterKind.BUS, CritterKind.TRUCK -> {
            val isWide = c.kind != CritterKind.CAR
            val cw = (s * if (c.kind == CritterKind.BUS) 1.65f else if (c.kind == CritterKind.TRUCK) 1.55f else 1.25f).coerceAtLeast(6f)
            val ch = (cw * if (c.kind == CritterKind.BUS) 0.78f else if (c.kind == CritterKind.TRUCK) 0.72f else 0.56f).coerceAtLeast(4f)
            val bodyCol = col(CAR_COLORS[abs(c.colorIndex) % CAR_COLORS.size])
            // Lower chassis
            drawRoundRect(bodyCol, Offset(sx - cw * 0.5f, sy - ch * 0.78f), Size(cw, ch * 0.62f), CornerRadius(cw * 0.12f, cw * 0.12f))
            // Upper cabin / windshield
            val cabW = cw * if (isWide) 0.90f else 0.74f
            val cabH = ch * if (isWide) 0.48f else 0.34f
            drawRoundRect(col(if (isWide) lerp(bodyCol, CreamHighlight, 0.25f) else Color(0xFF9BE6FF)), Offset(sx - cabW * 0.5f, sy - ch * 0.78f - cabH * 0.62f), Size(cabW, cabH), CornerRadius(cw * 0.10f, cw * 0.10f))
            // Rear taillights (or headlights depending on direction)
            val lightCol = if (c.side > 0) BerryCoral else Color(0xFFFFF4BD)
            drawCircle(lightCol.copy(alpha = alpha), (cw * 0.085f).coerceAtLeast(1.5f), Offset(sx - cw * 0.34f, sy - ch * 0.42f))
            drawCircle(lightCol.copy(alpha = alpha), (cw * 0.085f).coerceAtLeast(1.5f), Offset(sx + cw * 0.34f, sy - ch * 0.42f))
            // Wheels
            val wr = (cw * 0.15f).coerceAtLeast(2f)
            drawCircle(InkEspresso.copy(alpha = alpha), wr, Offset(sx - cw * 0.34f, sy - wr * 0.6f))
            drawCircle(InkEspresso.copy(alpha = alpha), wr, Offset(sx + cw * 0.34f, sy - wr * 0.6f))
            drawRoundRect(outline, Offset(sx - cw * 0.5f, sy - ch * 0.78f), Size(cw, ch * 0.62f), CornerRadius(cw * 0.12f, cw * 0.12f), style = Stroke(ow * 0.85f))
        }
        CritterKind.TREE -> {
            val th = (s * 2.2f).coerceAtLeast(8f)
            val trunkW = (th * 0.18f).coerceAtLeast(2f)
            drawRect(col(Color(0xFF7A4E32)), Offset(sx - trunkW * 0.5f, sy - th * 0.42f), Size(trunkW, th * 0.42f))
            if (world == WorldId.SNOWY_MOUNTAINS) {
                // Snowy pine tree
                path.reset()
                path.moveTo(sx, sy - th)
                path.lineTo(sx + th * 0.38f, sy - th * 0.32f)
                path.lineTo(sx - th * 0.38f, sy - th * 0.32f)
                path.close()
                drawPath(path, col(Color(0xFF2D6B52)))
                path.reset()
                path.moveTo(sx, sy - th)
                path.lineTo(sx + th * 0.22f, sy - th * 0.66f)
                path.lineTo(sx - th * 0.22f, sy - th * 0.66f)
                path.close()
                drawPath(path, col(Color(0xFFF2F8FF)))
            } else {
                drawCircle(col(Color(0xFF4CA859)), th * 0.34f, Offset(sx, sy - th * 0.66f))
                drawCircle(col(Color(0xFF6BC772)), th * 0.24f, Offset(sx - th * 0.12f, sy - th * 0.78f))
                drawCircle(outline, th * 0.34f, Offset(sx, sy - th * 0.66f), style = Stroke(ow * 0.75f))
            }
        }
        CritterKind.LAMP -> {
            val lh = (s * 2.8f).coerceAtLeast(8f)
            val arm = -c.side * lh * 0.24f
            drawLine(col(Color(0xFF5A6270)), Offset(sx, sy), Offset(sx, sy - lh), strokeWidth = (ow * 1.1f).coerceAtLeast(1.8f))
            drawLine(col(Color(0xFF5A6270)), Offset(sx, sy - lh), Offset(sx + arm, sy - lh), strokeWidth = (ow * 0.9f).coerceAtLeast(1.6f))
            drawCircle(Color(0xFFFFE599).copy(alpha = alpha * 0.9f), (lh * 0.085f).coerceAtLeast(2f), Offset(sx + arm, sy - lh))
        }
        CritterKind.CAMEL -> {
            val h = (s * 1.45f).coerceAtLeast(6f)
            val legSwing = sin(timeSec * 5f + c.phase) * h * 0.12f
            val tan = col(Color(0xFFD99A52))
            // Legs
            drawLine(tan, Offset(sx - h * 0.36f, sy - h * 0.36f), Offset(sx - h * 0.40f + legSwing, sy), strokeWidth = (h * 0.10f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
            drawLine(tan, Offset(sx + h * 0.36f, sy - h * 0.36f), Offset(sx + h * 0.40f - legSwing, sy), strokeWidth = (h * 0.10f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
            // Body & twin humps
            drawOval(tan, Offset(sx - h * 0.56f, sy - h * 0.74f), Size(h * 1.12f, h * 0.46f))
            drawCircle(tan, h * 0.22f, Offset(sx - h * 0.20f, sy - h * 0.74f))
            drawCircle(tan, h * 0.20f, Offset(sx + h * 0.20f, sy - h * 0.74f))
            // Long curved neck & head
            drawLine(tan, Offset(sx + h * 0.44f, sy - h * 0.56f), Offset(sx + h * 0.68f, sy - h * 0.98f), strokeWidth = (h * 0.14f).coerceAtLeast(2f), cap = StrokeCap.Round)
            drawOval(tan, Offset(sx + h * 0.58f, sy - h * 1.10f), Size(h * 0.32f, h * 0.18f))
            drawOval(outline, Offset(sx - h * 0.56f, sy - h * 0.74f), Size(h * 1.12f, h * 0.46f), style = Stroke(ow * 0.7f))
        }
        CritterKind.PENGUIN -> {
            val h = (s * 1.05f).coerceAtLeast(5f)
            val waddle = sin(timeSec * 7.5f + c.phase) * h * 0.14f
            val flap = sin(timeSec * 9f + c.phase) * h * 0.12f
            // Orange webbed feet
            drawOval(col(TangerinePop), Offset(sx - h * 0.24f + waddle, sy - h * 0.12f), Size(h * 0.20f, h * 0.12f))
            drawOval(col(TangerinePop), Offset(sx + h * 0.04f + waddle, sy - h * 0.12f), Size(h * 0.20f, h * 0.12f))
            // Flapping flippers
            drawLine(col(Color(0xFF1E222B)), Offset(sx - h * 0.28f + waddle, sy - h * 0.56f), Offset(sx - h * 0.50f + waddle, sy - h * 0.34f + flap), strokeWidth = (h * 0.13f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
            drawLine(col(Color(0xFF1E222B)), Offset(sx + h * 0.28f + waddle, sy - h * 0.56f), Offset(sx + h * 0.50f + waddle, sy - h * 0.34f - flap), strokeWidth = (h * 0.13f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
            // Tuxedo body & bright white belly
            drawOval(col(Color(0xFF1E222B)), Offset(sx - h * 0.34f + waddle, sy - h * 0.96f), Size(h * 0.68f, h * 0.90f))
            drawOval(col(Color(0xFFF7FAFC)), Offset(sx - h * 0.22f + waddle, sy - h * 0.70f), Size(h * 0.44f, h * 0.58f))
            drawOval(outline, Offset(sx - h * 0.34f + waddle, sy - h * 0.96f), Size(h * 0.68f, h * 0.90f), style = Stroke(ow * 0.65f))
            // Eyes & orange beak
            drawCircle(col(Color(0xFFF7FAFC)), (h * 0.07f).coerceAtLeast(1.4f), Offset(sx - h * 0.11f + waddle, sy - h * 0.80f))
            drawCircle(col(Color(0xFFF7FAFC)), (h * 0.07f).coerceAtLeast(1.4f), Offset(sx + h * 0.11f + waddle, sy - h * 0.80f))
            drawCircle(col(TangerinePop), (h * 0.11f).coerceAtLeast(1.6f), Offset(sx + waddle, sy - h * 0.71f))
        }
        CritterKind.POLAR_BEAR, CritterKind.GRIZZLY_BEAR -> {
            val isPolar = c.kind == CritterKind.POLAR_BEAR
            val h = (s * 1.65f).coerceAtLeast(7f)
            val step = sin(timeSec * 4.2f + c.phase) * h * 0.10f
            val coat = col(if (isPolar) Color(0xFFF3F8FD) else Color(0xFF8B5634))
            val snoutCol = col(if (isPolar) Color(0xFFDCE6F2) else Color(0xFFC4926C))
            // Chunky walking legs
            drawLine(coat, Offset(sx - h * 0.42f, sy - h * 0.34f), Offset(sx - h * 0.44f + step, sy), strokeWidth = (h * 0.18f).coerceAtLeast(2.4f), cap = StrokeCap.Round)
            drawLine(coat, Offset(sx - h * 0.16f, sy - h * 0.34f), Offset(sx - h * 0.14f - step, sy), strokeWidth = (h * 0.16f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
            drawLine(coat, Offset(sx + h * 0.22f, sy - h * 0.34f), Offset(sx + h * 0.20f - step, sy), strokeWidth = (h * 0.16f).coerceAtLeast(2.2f), cap = StrokeCap.Round)
            drawLine(coat, Offset(sx + h * 0.44f, sy - h * 0.34f), Offset(sx + h * 0.46f + step, sy), strokeWidth = (h * 0.18f).coerceAtLeast(2.4f), cap = StrokeCap.Round)
            // Broad bear body + shoulder hump
            drawOval(coat, Offset(sx - h * 0.66f, sy - h * 0.80f), Size(h * 1.32f, h * 0.58f))
            drawCircle(coat, h * 0.24f, Offset(sx + h * 0.24f, sy - h * 0.68f))
            // Rounded bear ears & head
            drawCircle(coat, h * 0.10f, Offset(sx + h * 0.46f, sy - h * 0.90f))
            drawCircle(coat, h * 0.10f, Offset(sx + h * 0.66f, sy - h * 0.88f))
            drawCircle(coat, h * 0.26f, Offset(sx + h * 0.58f, sy - h * 0.68f))
            drawOval(snoutCol, Offset(sx + h * 0.66f, sy - h * 0.72f), Size(h * 0.24f, h * 0.16f))
            drawCircle(InkEspresso.copy(alpha = alpha), (h * 0.06f).coerceAtLeast(1.4f), Offset(sx + h * 0.86f, sy - h * 0.67f))
            drawCircle(InkEspresso.copy(alpha = alpha), (h * 0.045f).coerceAtLeast(1.2f), Offset(sx + h * 0.64f, sy - h * 0.72f))
            drawOval(outline, Offset(sx - h * 0.66f, sy - h * 0.80f), Size(h * 1.32f, h * 0.58f), style = Stroke(ow * 0.72f))
        }
        CritterKind.SEAL -> {
            val h = (s * 1.25f).coerceAtLeast(6f)
            val wag = sin(timeSec * 5.2f + c.phase) * h * 0.14f
            val bodyCol = col(Color(0xFF7D93A8))
            val bellyCol = col(Color(0xFFD5E1EB))
            // Sleek curved tail flipper bobbing up
            path.reset()
            path.moveTo(sx - h * 0.48f, sy - h * 0.18f)
            path.lineTo(sx - h * 0.84f, sy - h * 0.42f + wag)
            path.lineTo(sx - h * 0.74f, sy - h * 0.14f + wag * 0.5f)
            path.close()
            drawPath(path, bodyCol)
            // Lounging rounded body & pale belly
            drawOval(bodyCol, Offset(sx - h * 0.58f, sy - h * 0.48f), Size(h * 1.16f, h * 0.48f))
            drawOval(bellyCol, Offset(sx - h * 0.42f, sy - h * 0.28f), Size(h * 0.82f, h * 0.24f))
            // Front flipper tucked forward
            drawOval(col(Color(0xFF5D7387)), Offset(sx + h * 0.04f, sy - h * 0.16f), Size(h * 0.34f, h * 0.14f))
            // Cute raised head, dark eye, nose & whiskers
            drawCircle(bodyCol, h * 0.24f, Offset(sx + h * 0.44f, sy - h * 0.48f))
            drawCircle(col(Color(0xFF51667A)), (h * 0.06f).coerceAtLeast(1.2f), Offset(sx - h * 0.18f, sy - h * 0.34f))
            drawCircle(col(Color(0xFF51667A)), (h * 0.05f).coerceAtLeast(1.2f), Offset(sx + h * 0.02f, sy - h * 0.38f))
            drawCircle(InkEspresso.copy(alpha = alpha), (h * 0.045f).coerceAtLeast(1.2f), Offset(sx + h * 0.52f, sy - h * 0.52f))
            drawCircle(InkEspresso.copy(alpha = alpha), (h * 0.055f).coerceAtLeast(1.3f), Offset(sx + h * 0.66f, sy - h * 0.44f))
            drawLine(outline.copy(alpha = outline.alpha * 0.7f), Offset(sx + h * 0.64f, sy - h * 0.42f), Offset(sx + h * 0.82f, sy - h * 0.46f), strokeWidth = 1.2f)
            drawLine(outline.copy(alpha = outline.alpha * 0.7f), Offset(sx + h * 0.64f, sy - h * 0.40f), Offset(sx + h * 0.82f, sy - h * 0.36f), strokeWidth = 1.2f)
            drawOval(outline, Offset(sx - h * 0.58f, sy - h * 0.48f), Size(h * 1.16f, h * 0.48f), style = Stroke(ow * 0.68f))
        }
        CritterKind.GLACIER -> {
            val gw = (s * 4.4f).coerceAtLeast(14f)
            val gh = (s * 5.2f).coerceAtLeast(16f)
            // Broad sunlit icy glacier mass
            path.reset()
            path.moveTo(sx - gw * 0.62f, sy)
            path.lineTo(sx - gw * 0.44f, sy - gh * 0.62f)
            path.lineTo(sx - gw * 0.14f, sy - gh * 0.96f)
            path.lineTo(sx + gw * 0.18f, sy - gh * 0.78f)
            path.lineTo(sx + gw * 0.46f, sy - gh * 0.48f)
            path.lineTo(sx + gw * 0.62f, sy)
            path.close()
            drawPath(path, col(Color(0xFF9EE4FF)))
            // Deep turquoise shaded crystal facet
            path.reset()
            path.moveTo(sx - gw * 0.14f, sy - gh * 0.96f)
            path.lineTo(sx + gw * 0.18f, sy - gh * 0.78f)
            path.lineTo(sx + gw * 0.46f, sy - gh * 0.48f)
            path.lineTo(sx + gw * 0.62f, sy)
            path.lineTo(sx + gw * 0.04f, sy)
            path.close()
            drawPath(path, col(Color(0xFF4F9CC4)))
            // Crisp snow crest highlight ridge
            path.reset()
            path.moveTo(sx - gw * 0.44f, sy - gh * 0.62f)
            path.lineTo(sx - gw * 0.14f, sy - gh * 0.96f)
            path.lineTo(sx + gw * 0.02f, sy - gh * 0.60f)
            path.lineTo(sx - gw * 0.24f, sy - gh * 0.50f)
            path.close()
            drawPath(path, col(Color(0xFFF2FAFF)))
            // Subtle ice reflection slash
            drawLine(CreamHighlight.copy(alpha = alpha * (1f - fogT) * 0.65f), Offset(sx - gw * 0.28f, sy - gh * 0.42f), Offset(sx - gw * 0.08f, sy - gh * 0.72f), strokeWidth = (ow * 1.1f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
            // Outer bold cartoon contour
            path.reset()
            path.moveTo(sx - gw * 0.62f, sy)
            path.lineTo(sx - gw * 0.44f, sy - gh * 0.62f)
            path.lineTo(sx - gw * 0.14f, sy - gh * 0.96f)
            path.lineTo(sx + gw * 0.18f, sy - gh * 0.78f)
            path.lineTo(sx + gw * 0.46f, sy - gh * 0.48f)
            path.lineTo(sx + gw * 0.62f, sy)
            path.close()
            drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
        }
        CritterKind.DEER -> {
            val h = (s * 1.35f).coerceAtLeast(5f)
            val fur = col(Color(0xFF9C6942))
            drawOval(fur, Offset(sx - h * 0.46f, sy - h * 0.68f), Size(h * 0.92f, h * 0.38f))
            drawLine(fur, Offset(sx - h * 0.32f, sy - h * 0.36f), Offset(sx - h * 0.32f, sy), strokeWidth = (h * 0.08f).coerceAtLeast(1.4f))
            drawLine(fur, Offset(sx + h * 0.32f, sy - h * 0.36f), Offset(sx + h * 0.32f, sy), strokeWidth = (h * 0.08f).coerceAtLeast(1.4f))
            drawLine(fur, Offset(sx + h * 0.34f, sy - h * 0.60f), Offset(sx + h * 0.48f, sy - h * 0.98f), strokeWidth = (h * 0.10f).coerceAtLeast(1.6f))
            drawCircle(fur, h * 0.15f, Offset(sx + h * 0.52f, sy - h * 1.00f))
            // Antlers
            drawLine(outline, Offset(sx + h * 0.48f, sy - h * 1.12f), Offset(sx + h * 0.36f, sy - h * 1.34f), strokeWidth = 1.4f)
            drawLine(outline, Offset(sx + h * 0.54f, sy - h * 1.12f), Offset(sx + h * 0.66f, sy - h * 1.34f), strokeWidth = 1.4f)
        }
        CritterKind.BIRD -> {
            val bw = (s * 1.05f).coerceAtLeast(4f)
            val flap = sin(timeSec * 10f + c.phase) * bw * 0.42f
            val birdCol = col(if (world == WorldId.SNOWY_MOUNTAINS) CreamHighlight else InkEspresso)
            drawLine(birdCol, Offset(sx - bw, sy - flap), Offset(sx, sy), strokeWidth = (ow * 0.9f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
            drawLine(birdCol, Offset(sx, sy), Offset(sx + bw, sy - flap), strokeWidth = (ow * 0.9f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
        }
        CritterKind.PERSON, CritterKind.SKIER -> {
            val h = (s * 1.15f).coerceAtLeast(5f)
            val stride = sin(timeSec * 6f + c.phase) * h * 0.16f
            val coat = col(PERSON_COATS[abs(c.colorIndex) % PERSON_COATS.size])
            // Skis under skier
            if (c.kind == CritterKind.SKIER) {
                drawLine(col(SunbeamGold), Offset(sx - h * 0.42f, sy), Offset(sx + h * 0.42f, sy - h * 0.06f), strokeWidth = (h * 0.08f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
            }
            // Legs
            drawLine(col(Color(0xFF34303B)), Offset(sx - h * 0.10f, sy - h * 0.34f), Offset(sx - h * 0.12f + stride, sy), strokeWidth = (h * 0.10f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            drawLine(col(Color(0xFF34303B)), Offset(sx + h * 0.10f, sy - h * 0.34f), Offset(sx + h * 0.12f - stride, sy), strokeWidth = (h * 0.10f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
            // Torso jacket
            drawRoundRect(coat, Offset(sx - h * 0.20f, sy - h * 0.72f), Size(h * 0.40f, h * 0.40f), CornerRadius(h * 0.12f, h * 0.12f))
            // Waving arm + head
            drawLine(coat, Offset(sx + h * 0.18f, sy - h * 0.64f), Offset(sx + h * 0.38f, sy - h * 0.88f + stride * 0.5f), strokeWidth = (h * 0.08f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
            drawCircle(col(Color(0xFFF2C8A0)), h * 0.16f, Offset(sx, sy - h * 0.88f))
            if (c.kind == CritterKind.SKIER) {
                drawCircle(col(SkyTeal), h * 0.14f, Offset(sx, sy - h * 0.96f))
            }
        }
    }
}
