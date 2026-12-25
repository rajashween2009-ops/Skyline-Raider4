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
import com.example.game.model.CanyonProp
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SunbeamGold
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Draws the 7 Wonders of the World, iconic historical monuments, and Space-themed structures
 * in crisp perspective with smooth horizon fog fade-in and zero per-frame allocations.
 *
 * landmarkKind values:
 *  1 = Great Pyramid of Giza
 *  2 = Great Wall of China
 *  3 = Taj Mahal
 *  4 = Colosseum
 *  5 = Petra (The Treasury)
 *  6 = Chichen Itza (El Castillo)
 *  7 = Machu Picchu
 *  8 = Christ the Redeemer
 *  9 = Eiffel Tower
 * 10 = Parthenon
 * 11 = Space Orbital Bio-Dome
 * 12 = Space Alien Monolith Spire
 * 13 = Space Ringed Station Tower
 * 14 = Space Cratered Lunar Butte
 */
internal fun DrawScope.drawMonumentOrSpaceStructure(
    prop: CanyonProp,
    palette: WorldPalette,
    world: WorldId,
    isCartoon: Boolean,
    path: Path,
    accentPath: Path,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    timeSec: Float,
) {
    val z = prop.z
    if (z <= 1.2f || z >= GameEngine.PROP_FAR_SPAWN_Z + 12f) return

    val fogT = ((z - 28f) / (GameEngine.PROP_FAR_SPAWN_Z - 36f)).coerceIn(0f, 1f)
    val fadeIn = ((GameEngine.PROP_FAR_SPAWN_Z - z) / 34f).coerceIn(0f, 1f)
    val nearFade = ((z - 1.2f) / 1.8f).coerceIn(0f, 1f)
    val alpha = fadeIn * nearFade
    if (alpha <= 0.015f) return

    val fogTarget = if (isCartoon) Color(0xFFFFCEA2) else palette.fogColor
    val scale = focal / z
    val sx = centerX + ((prop.x - camX) / z) * focal
    val baseY = horizonY - ((prop.yBase - camY) / z) * focal
    val w = (prop.width * scale).coerceAtLeast(4f)
    val h = (prop.height * scale).coerceAtLeast(6f)
    val fogBlend = fogT * if (isCartoon) 0.65f else 0.80f
    val outlineW = (if (isCartoon || world == WorldId.ROADWAYS) 3.4f else 2.2f) * (1f - fogT * 0.55f)
    val outline = InkEspresso.copy(alpha = alpha * (1f - fogT * 0.45f))

    fun shade(c: Color): Color = lerp(c, fogTarget, fogBlend).copy(alpha = alpha)

    when (prop.landmarkKind) {
        1 -> drawGreatPyramid(sx, baseY, w, h, path, accentPath, ::shade, outline, outlineW)
        2 -> drawGreatWall(sx, baseY, w, h, prop.side, path, ::shade, outline, outlineW)
        3 -> drawTajMahal(sx, baseY, w, h, path, ::shade, outline, outlineW)
        4 -> drawColosseum(sx, baseY, w, h, ::shade, outline, outlineW)
        5 -> drawPetra(sx, baseY, w, h, path, ::shade, outline, outlineW)
        6 -> drawChichenItza(sx, baseY, w, h, path, ::shade, outline, outlineW)
        7 -> drawMachuPicchu(sx, baseY, w, h, path, accentPath, ::shade, outline, outlineW)
        8 -> drawChristRedeemer(sx, baseY, w, h, path, ::shade, outline, outlineW)
        9 -> drawEiffelTower(sx, baseY, w, h, path, ::shade, outline, outlineW, world, timeSec)
        10 -> drawParthenon(sx, baseY, w, h, path, ::shade, outline, outlineW)
        11 -> drawSpaceBioDome(sx, baseY, w, h, ::shade, outline, outlineW, timeSec, prop.windowSeed)
        12 -> drawAlienMonolith(sx, baseY, w, h, path, ::shade, outline, outlineW, timeSec, prop.windowSeed)
        13 -> drawSpaceStationTower(sx, baseY, w, h, ::shade, outline, outlineW, timeSec, prop.windowSeed)
        else -> drawLunarButte(sx, baseY, w, h, path, accentPath, ::shade, outline, outlineW)
    }
}

private fun DrawScope.drawGreatPyramid(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, accent: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val hw = w * 0.72f
    val apexY = baseY - h * 0.92f
    val ridgeX = sx - hw * 0.08f
    // Sunlit left face
    path.reset()
    path.moveTo(sx - hw, baseY); path.lineTo(ridgeX, apexY); path.lineTo(sx + hw * 0.14f, baseY); path.close()
    drawPath(path, shade(Color(0xFFF2C16E)))
    // Shaded right face
    accent.reset()
    accent.moveTo(sx + hw * 0.14f, baseY); accent.lineTo(ridgeX, apexY)
    accent.lineTo(sx + hw, baseY); accent.close()
    drawPath(accent, shade(Color(0xFFC98B42)))
    // Golden pyramidion capstone
    path.reset()
    path.moveTo(ridgeX - hw * 0.16f, apexY + h * 0.16f)
    path.lineTo(ridgeX, apexY)
    path.lineTo(ridgeX + hw * 0.18f, apexY + h * 0.16f)
    path.close()
    drawPath(path, shade(Color(0xFFFFE79A)))
    // Subtle sandstone tier lines
    for (t in 1..4) {
        val frac = t / 5f
        val y = apexY + h * 0.92f * frac
        drawLine(outline.copy(alpha = outline.alpha * 0.3f), Offset(ridgeX - hw * frac * 0.95f, y), Offset(ridgeX + hw * frac * 0.95f, y), strokeWidth = (ow * 0.5f).coerceAtLeast(1f))
    }
    if (ow > 0.8f) {
        path.reset()
        path.moveTo(sx - hw, baseY); path.lineTo(ridgeX, apexY); path.lineTo(sx + hw, baseY); path.close()
        drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
        drawLine(outline, Offset(ridgeX, apexY), Offset(sx + hw * 0.14f, baseY), strokeWidth = ow * 0.7f)
    }
}

private fun DrawScope.drawGreatWall(
    sx: Float, baseY: Float, w: Float, h: Float, side: Int,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val wallH = h * 0.42f
    val towerW = w * 0.46f
    val towerH = h * 0.72f
    // Sloping stone rampart stretching into side background
    path.reset()
    val endX = sx + side * w * 0.82f
    path.moveTo(sx - w * 0.4f, baseY)
    path.lineTo(sx - w * 0.4f, baseY - wallH)
    path.lineTo(endX, baseY - wallH * 0.68f)
    path.lineTo(endX, baseY)
    path.close()
    drawPath(path, shade(Color(0xFF9E8D78)))
    if (ow > 0.8f) drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
    // Watchtower
    drawRect(shade(Color(0xFFBBA992)), Offset(sx - towerW * 0.5f, baseY - towerH), Size(towerW, towerH))
    // Battlement crenels
    val crenelW = towerW / 5f
    for (i in 0 until 3) {
        drawRect(shade(Color(0xFFD6C5AE)), Offset(sx - towerW * 0.5f + i * crenelW * 2f, baseY - towerH - towerW * 0.16f), Size(crenelW, towerW * 0.18f))
    }
    // Arched gateway
    drawArc(shade(Color(0xFF42362C)), 180f, 180f, true, Offset(sx - towerW * 0.2f, baseY - towerH * 0.34f), Size(towerW * 0.4f, towerH * 0.36f))
    if (ow > 0.8f) drawRect(outline, Offset(sx - towerW * 0.5f, baseY - towerH), Size(towerW, towerH), style = Stroke(ow))
}

private fun DrawScope.drawTajMahal(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val marble = shade(Color(0xFFF6F2E9))
    val marbleShade = shade(Color(0xFFD9D3C7))
    val plinthH = h * 0.16f
    // Plinth base
    drawRect(marbleShade, Offset(sx - w * 0.64f, baseY - plinthH), Size(w * 1.28f, plinthH))
    if (ow > 0.8f) drawRect(outline, Offset(sx - w * 0.64f, baseY - plinthH), Size(w * 1.28f, plinthH), style = Stroke(ow))
    // Main mausoleum block
    val bodyW = w * 0.72f
    val bodyH = h * 0.42f
    val bodyTop = baseY - plinthH - bodyH
    drawRect(marble, Offset(sx - bodyW * 0.5f, bodyTop), Size(bodyW, bodyH))
    // Central grand iwan arch
    drawRoundRect(shade(Color(0xFF5A5363)), Offset(sx - bodyW * 0.18f, bodyTop + bodyH * 0.24f), Size(bodyW * 0.36f, bodyH * 0.76f), CornerRadius(bodyW * 0.18f, bodyW * 0.18f))
    if (ow > 0.8f) drawRect(outline, Offset(sx - bodyW * 0.5f, bodyTop), Size(bodyW, bodyH), style = Stroke(ow))
    // Iconic bulbous onion dome
    val domeW = bodyW * 0.54f
    val domeH = h * 0.34f
    drawOval(marble, Offset(sx - domeW * 0.5f, bodyTop - domeH * 0.86f), Size(domeW, domeH))
    drawLine(shade(SunbeamGold), Offset(sx, bodyTop - domeH * 0.86f), Offset(sx, bodyTop - domeH * 1.12f), strokeWidth = (ow * 0.8f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
    if (ow > 0.8f) drawOval(outline, Offset(sx - domeW * 0.5f, bodyTop - domeH * 0.86f), Size(domeW, domeH), style = Stroke(ow))
    // Flanking minarets
    val mW = (w * 0.085f).coerceAtLeast(2.5f)
    val mH = h * 0.66f
    for (dir in listOf(-1f, 1f)) {
        val mx = sx + dir * w * 0.56f
        drawRect(marble, Offset(mx - mW * 0.5f, baseY - plinthH - mH), Size(mW, mH))
        drawOval(marbleShade, Offset(mx - mW * 0.6f, baseY - plinthH - mH - mW * 0.9f), Size(mW * 1.2f, mW * 1.1f))
        if (ow > 0.8f) drawRect(outline, Offset(mx - mW * 0.5f, baseY - plinthH - mH), Size(mW, mH), style = Stroke(ow * 0.8f))
    }
}

private fun DrawScope.drawColosseum(
    sx: Float, baseY: Float, w: Float, h: Float,
    shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val ch = h * 0.56f
    val cw = w * 1.18f
    val left = sx - cw * 0.5f
    val top = baseY - ch
    // Main curved sandstone facade
    drawRoundRect(shade(Color(0xFFD6B283)), Offset(left, top), Size(cw, ch), CornerRadius(cw * 0.14f, ch * 0.18f))
    // Broken sloped eastern rim
    drawRect(shade(Color(0xFFC29B6C)), Offset(left + cw * 0.66f, top + ch * 0.22f), Size(cw * 0.34f, ch * 0.78f))
    // 3 rows of arched arcade windows
    val archCol = shade(Color(0xFF473728))
    val rows = 3
    val cols = 6
    val cellW = cw * 0.82f / cols
    val cellH = ch * 0.24f
    for (r in 0 until rows) {
        val ry = top + ch * (0.14f + r * 0.28f)
        for (c in 0 until cols) {
            if (r == 0 && c >= 4) continue // Ruined top tier
            val rx = left + cw * 0.09f + c * cellW + cellW * 0.16f
            drawRoundRect(archCol, Offset(rx, ry), Size(cellW * 0.68f, cellH * 0.82f), CornerRadius(cellW * 0.34f, cellW * 0.34f))
        }
    }
    if (ow > 0.8f) drawRoundRect(outline, Offset(left, top), Size(cw, ch), CornerRadius(cw * 0.14f, ch * 0.18f), style = Stroke(ow))
}

private fun DrawScope.drawPetra(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val rose = shade(Color(0xFFD27B65))
    val roseDark = shade(Color(0xFF9C4D3E))
    val tw = w * 0.92f
    val th = h * 0.78f
    val left = sx - tw * 0.5f
    val top = baseY - th
    // Carved cliff backing
    drawRect(roseDark, Offset(left - tw * 0.14f, top - th * 0.12f), Size(tw * 1.28f, th * 1.12f))
    // Main facade
    drawRect(rose, Offset(left, top), Size(tw, th))
    // Dark doorway & columns
    drawRect(shade(Color(0xFF341C18)), Offset(sx - tw * 0.14f, baseY - th * 0.38f), Size(tw * 0.28f, th * 0.38f))
    for (i in 0 until 4) {
        val cx = left + tw * (0.14f + i * 0.24f)
        drawRect(shade(Color(0xFFE79982)), Offset(cx - tw * 0.035f, top + th * 0.38f), Size(tw * 0.07f, th * 0.62f))
    }
    // Classical pediment triangle
    path.reset()
    path.moveTo(left + tw * 0.04f, top + th * 0.38f)
    path.lineTo(sx, top + th * 0.18f)
    path.lineTo(left + tw * 0.96f, top + th * 0.38f)
    path.close()
    drawPath(path, shade(Color(0xFFEA9C84)))
    // Upper urn cupola
    drawCircle(shade(Color(0xFFEFAC93)), tw * 0.10f, Offset(sx, top + th * 0.10f))
    if (ow > 0.8f) drawRect(outline, Offset(left, top), Size(tw, th), style = Stroke(ow))
}

private fun DrawScope.drawChichenItza(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val tiers = 5
    val totalH = h * 0.68f
    val tierH = totalH / tiers
    for (i in 0 until tiers) {
        val frac = 1f - i * 0.16f
        val tw = w * 1.15f * frac
        val ty = baseY - (i + 1) * tierH
        val c = if (i % 2 == 0) Color(0xFFD2BE95) else Color(0xFFBFB088)
        drawRect(shade(c), Offset(sx - tw * 0.5f, ty), Size(tw, tierH))
        if (ow > 0.8f) drawRect(outline, Offset(sx - tw * 0.5f, ty), Size(tw, tierH), style = Stroke(ow * 0.75f))
    }
    // Grand central staircase
    path.reset()
    path.moveTo(sx - w * 0.20f, baseY)
    path.lineTo(sx - w * 0.09f, baseY - totalH)
    path.lineTo(sx + w * 0.09f, baseY - totalH)
    path.lineTo(sx + w * 0.20f, baseY)
    path.close()
    drawPath(path, shade(Color(0xFFE6D5B0)))
    if (ow > 0.8f) drawPath(path, outline, style = Stroke(ow * 0.75f))
    // Top sanctuary temple
    val sw = w * 0.34f
    val sh = h * 0.16f
    drawRect(shade(Color(0xFFCCB993)), Offset(sx - sw * 0.5f, baseY - totalH - sh), Size(sw, sh))
    drawRect(shade(Color(0xFF3E352A)), Offset(sx - sw * 0.16f, baseY - totalH - sh * 0.6f), Size(sw * 0.32f, sh * 0.6f))
    if (ow > 0.8f) drawRect(outline, Offset(sx - sw * 0.5f, baseY - totalH - sh), Size(sw, sh), style = Stroke(ow * 0.8f))
}

private fun DrawScope.drawMachuPicchu(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, accent: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    // Iconic steep Huayna Picchu peak behind
    path.reset()
    path.moveTo(sx - w * 0.78f, baseY)
    path.lineTo(sx - w * 0.25f, baseY - h * 0.78f)
    path.lineTo(sx + w * 0.06f, baseY - h * 0.96f)
    path.lineTo(sx + w * 0.38f, baseY - h * 0.58f)
    path.lineTo(sx + w * 0.78f, baseY)
    path.close()
    drawPath(path, shade(Color(0xFF4C7C59)))
    if (ow > 0.8f) drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
    // Terraced green ledges + stone citadel walls
    for (t in 0 until 3) {
        val tw = w * (0.98f - t * 0.22f)
        val th = h * 0.13f
        val ty = baseY - (t + 1) * th
        drawRect(shade(Color(0xFF6B9E63)), Offset(sx - tw * 0.5f, ty), Size(tw, th * 0.5f))
        drawRect(shade(Color(0xFFBEB7A4)), Offset(sx - tw * 0.5f, ty + th * 0.5f), Size(tw, th * 0.5f))
    }
    // Small gabled Inca stone house
    accent.reset()
    val hx = sx - w * 0.18f; val hy = baseY - h * 0.39f; val hw = w * 0.36f; val hh = h * 0.18f
    accent.moveTo(hx, hy); accent.lineTo(hx, hy - hh * 0.65f); accent.lineTo(hx + hw * 0.5f, hy - hh); accent.lineTo(hx + hw, hy - hh * 0.65f); accent.lineTo(hx + hw, hy); accent.close()
    drawPath(accent, shade(Color(0xFFD1C8B4)))
    if (ow > 0.8f) drawPath(accent, outline, style = Stroke(ow * 0.75f))
}

private fun DrawScope.drawChristRedeemer(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    // Steep rocky Corcovado peak
    path.reset()
    path.moveTo(sx - w * 0.68f, baseY)
    path.lineTo(sx - w * 0.26f, baseY - h * 0.50f)
    path.lineTo(sx + w * 0.26f, baseY - h * 0.50f)
    path.lineTo(sx + w * 0.68f, baseY)
    path.close()
    drawPath(path, shade(Color(0xFF567A59)))
    if (ow > 0.8f) drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
    // Pedestal
    val pedW = w * 0.26f; val pedH = h * 0.12f; val pedTop = baseY - h * 0.50f - pedH
    drawRect(shade(Color(0xFF8C8780)), Offset(sx - pedW * 0.5f, pedTop), Size(pedW, pedH))
    // Outstretched arms statue silhouette
    val statCol = shade(Color(0xFFEAECE8))
    val robeH = h * 0.36f
    val armY = pedTop - robeH * 0.78f
    drawLine(statCol, Offset(sx, pedTop), Offset(sx, pedTop - robeH), strokeWidth = (w * 0.11f).coerceAtLeast(4f), cap = StrokeCap.Round)
    drawLine(statCol, Offset(sx - w * 0.34f, armY), Offset(sx + w * 0.34f, armY), strokeWidth = (w * 0.08f).coerceAtLeast(3f), cap = StrokeCap.Round)
    drawCircle(statCol, (w * 0.065f).coerceAtLeast(2.5f), Offset(sx, pedTop - robeH - w * 0.04f))
    if (ow > 0.8f) {
        drawLine(outline, Offset(sx - w * 0.34f, armY), Offset(sx + w * 0.34f, armY), strokeWidth = ow * 0.45f)
    }
}

private fun DrawScope.drawEiffelTower(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float,
    world: WorldId, timeSec: Float,
) {
    val iron = shade(if (world == WorldId.NEON_CITY) Color(0xFF3E4A75) else Color(0xFF8F6B4E))
    val lattice = shade(if (world == WorldId.NEON_CITY) Color(0xFF39F2FF) else Color(0xFFD6AE83))
    val totalH = h * 1.15f
    val bw = w * 0.78f
    path.reset()
    path.moveTo(sx - bw * 0.5f, baseY)
    path.quadraticTo(sx - bw * 0.18f, baseY - totalH * 0.45f, sx - bw * 0.07f, baseY - totalH * 0.86f)
    path.lineTo(sx, baseY - totalH)
    path.lineTo(sx + bw * 0.07f, baseY - totalH * 0.86f)
    path.quadraticTo(sx + bw * 0.18f, baseY - totalH * 0.45f, sx + bw * 0.5f, baseY)
    path.close()
    drawPath(path, iron)
    // Lower iconic arch opening
    drawArc(shade(Color(0xFF1F1D2E).copy(alpha = 0.7f)), 180f, 180f, true, Offset(sx - bw * 0.25f, baseY - totalH * 0.20f), Size(bw * 0.5f, totalH * 0.40f))
    // Two horizontal viewing decks
    drawRect(lattice, Offset(sx - bw * 0.30f, baseY - totalH * 0.32f), Size(bw * 0.60f, (totalH * 0.045f).coerceAtLeast(3f)))
    drawRect(lattice, Offset(sx - bw * 0.16f, baseY - totalH * 0.60f), Size(bw * 0.32f, (totalH * 0.04f).coerceAtLeast(2.5f)))
    // Beacon tip
    val blink = 0.45f + 0.55f * sin(timeSec * 5f)
    drawCircle(SunbeamGold.copy(alpha = blink), (w * 0.06f).coerceIn(2f, 6f), Offset(sx, baseY - totalH))
    if (ow > 0.8f) drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
}

private fun DrawScope.drawParthenon(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val cream = shade(Color(0xFFEEE4CE))
    val shadow = shade(Color(0xFFC6BA9F))
    val tw = w * 1.12f
    val th = h * 0.52f
    val left = sx - tw * 0.5f
    // Stepped stylobate base
    drawRect(shadow, Offset(left, baseY - th * 0.18f), Size(tw, th * 0.18f))
    // Dark inner cella
    drawRect(shade(Color(0xFF4F463B)), Offset(left + tw * 0.08f, baseY - th * 0.72f), Size(tw * 0.84f, th * 0.54f))
    // 6 Doric columns
    val colCount = 6
    val step = tw * 0.86f / (colCount - 1)
    for (i in 0 until colCount) {
        val cx = left + tw * 0.07f + i * step
        drawRect(cream, Offset(cx - tw * 0.036f, baseY - th * 0.72f), Size(tw * 0.072f, th * 0.54f))
    }
    // Architrave + triangular pediment roof
    drawRect(cream, Offset(left - tw * 0.02f, baseY - th * 0.82f), Size(tw * 1.04f, th * 0.12f))
    path.reset()
    path.moveTo(left - tw * 0.04f, baseY - th * 0.82f)
    path.lineTo(sx, baseY - th * 1.08f)
    path.lineTo(left + tw * 1.04f, baseY - th * 0.82f)
    path.close()
    drawPath(path, cream)
    if (ow > 0.8f) {
        drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
        drawRect(outline, Offset(left, baseY - th * 0.18f), Size(tw, th * 0.18f), style = Stroke(ow * 0.8f))
    }
}

private fun DrawScope.drawSpaceBioDome(
    sx: Float, baseY: Float, w: Float, h: Float,
    shade: (Color) -> Color, outline: Color, ow: Float, timeSec: Float, seed: Int,
) {
    val dw = w * 1.06f
    val dh = h * 0.62f
    // Metallic lunar base ring
    drawRoundRect(shade(Color(0xFF5D6284)), Offset(sx - dw * 0.55f, baseY - dh * 0.24f), Size(dw * 1.1f, dh * 0.24f), CornerRadius(dw * 0.1f, dh * 0.12f))
    // Glowing translucent glass hemisphere
    drawArc(shade(Color(0xFF42C5E8)), 180f, 180f, true, Offset(sx - dw * 0.48f, baseY - dh * 0.96f), Size(dw * 0.96f, dh * 1.44f))
    // Miniature alien green forest inside bio-dome
    drawCircle(shade(Color(0xFF4BD98A)), dw * 0.16f, Offset(sx - dw * 0.16f, baseY - dh * 0.34f))
    drawCircle(shade(Color(0xFF69F0A6)), dw * 0.12f, Offset(sx + dw * 0.14f, baseY - dh * 0.32f))
    // Glossy specular glass reflection arc
    drawArc(CreamHighlight.copy(alpha = 0.55f), 205f, 55f, false, Offset(sx - dw * 0.40f, baseY - dh * 0.86f), Size(dw * 0.80f, dh * 1.2f), style = Stroke((ow * 1.1f).coerceAtLeast(2f), cap = StrokeCap.Round))
    val pulse = 0.55f + 0.45f * sin(timeSec * 3.5f + seed)
    drawCircle(Color(0xFF8AF5FF).copy(alpha = pulse), (dw * 0.05f).coerceIn(2f, 6f), Offset(sx, baseY - dh * 0.96f))
    if (ow > 0.8f) {
        drawArc(outline, 180f, 180f, true, Offset(sx - dw * 0.48f, baseY - dh * 0.96f), Size(dw * 0.96f, dh * 1.44f), style = Stroke(ow))
    }
}

private fun DrawScope.drawAlienMonolith(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, shade: (Color) -> Color, outline: Color, ow: Float, timeSec: Float, seed: Int,
) {
    val mw = w * 0.52f
    val mh = h * 1.18f
    path.reset()
    path.moveTo(sx - mw * 0.5f, baseY)
    path.lineTo(sx - mw * 0.28f, baseY - mh * 0.84f)
    path.lineTo(sx, baseY - mh)
    path.lineTo(sx + mw * 0.28f, baseY - mh * 0.84f)
    path.lineTo(sx + mw * 0.5f, baseY)
    path.close()
    drawPath(path, shade(Color(0xFF2B244A)))
    // Glowing alien energy runes pulsing down center
    val pulse = 0.5f + 0.5f * sin(timeSec * 4.5f + seed)
    val runeCol = Color(0xFF69F0A6).copy(alpha = 0.45f + pulse * 0.5f)
    drawLine(runeCol, Offset(sx, baseY - mh * 0.14f), Offset(sx, baseY - mh * 0.82f), strokeWidth = (mw * 0.14f).coerceIn(2f, 9f), cap = StrokeCap.Round)
    drawCircle(Color(0xFF8AF5FF).copy(alpha = pulse), (mw * 0.16f).coerceIn(3f, 11f), Offset(sx, baseY - mh * 0.62f))
    if (ow > 0.8f) drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
}

private fun DrawScope.drawSpaceStationTower(
    sx: Float, baseY: Float, w: Float, h: Float,
    shade: (Color) -> Color, outline: Color, ow: Float, timeSec: Float, seed: Int,
) {
    val tw = w * 0.34f
    val th = h * 1.05f
    drawRect(shade(Color(0xFF7B85A8)), Offset(sx - tw * 0.5f, baseY - th), Size(tw, th))
    // Glowing habitat ring around tower
    val ringW = w * 1.08f
    val ringH = ringW * 0.26f
    val ringY = baseY - th * 0.66f
    drawOval(shade(Color(0xFF425078)), Offset(sx - ringW * 0.5f, ringY - ringH * 0.5f), Size(ringW, ringH))
    drawOval(shade(Color(0xFF8AF5FF)), Offset(sx - ringW * 0.5f, ringY - ringH * 0.5f), Size(ringW, ringH), style = Stroke((ow * 0.9f).coerceAtLeast(1.8f)))
    // Beacon spire
    drawLine(outline, Offset(sx, baseY - th), Offset(sx, baseY - th * 1.24f), strokeWidth = (ow * 0.9f).coerceAtLeast(2f))
    val blink = 0.4f + 0.6f * sin(timeSec * 6f + seed)
    drawCircle(Color(0xFFFF5E8E).copy(alpha = blink), (w * 0.06f).coerceIn(2.5f, 7f), Offset(sx, baseY - th * 1.24f))
}

private fun DrawScope.drawLunarButte(
    sx: Float, baseY: Float, w: Float, h: Float,
    path: Path, accent: Path, shade: (Color) -> Color, outline: Color, ow: Float,
) {
    val bw = w * 1.08f
    val bh = h * 0.54f
    path.reset()
    path.moveTo(sx - bw * 0.58f, baseY)
    path.lineTo(sx - bw * 0.34f, baseY - bh * 0.85f)
    path.lineTo(sx, baseY - bh)
    path.lineTo(sx + bw * 0.38f, baseY - bh * 0.72f)
    path.lineTo(sx + bw * 0.58f, baseY)
    path.close()
    drawPath(path, shade(Color(0xFF6B688E)))
    // Shaded side plane
    accent.reset()
    accent.moveTo(sx, baseY - bh)
    accent.lineTo(sx + bw * 0.38f, baseY - bh * 0.72f)
    accent.lineTo(sx + bw * 0.58f, baseY)
    accent.lineTo(sx + bw * 0.08f, baseY)
    accent.close()
    drawPath(accent, shade(Color(0xFF423F63)))
    // Small crater scar on rock face
    drawOval(shade(Color(0xFF2C2947)), Offset(sx - bw * 0.22f, baseY - bh * 0.54f), Size(bw * 0.22f, bh * 0.16f))
    if (ow > 0.8f) drawPath(path, outline, style = Stroke(ow, join = StrokeJoin.Round))
}
