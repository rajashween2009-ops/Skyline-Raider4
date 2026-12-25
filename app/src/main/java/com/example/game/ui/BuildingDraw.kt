package com.example.game.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import com.example.game.model.MovingObstacle
import com.example.ui.theme.BerryCoral
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SunbeamGold
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private val DESERT_CARTOON_COLORS = arrayOf(
    Color(0xFFE07943), // Terracotta
    Color(0xFFF0B473), // Sandstone cream
    Color(0xFFD96548), // Coral brick
    Color(0xFF4CA5A8), // Dusty teal
    Color(0xFF8AB068), // Sage adobe
    Color(0xFFE89A4B), // Warm ochre
    Color(0xFFC25C4F), // Clay rose
    Color(0xFFDFC07A), // Sunlit butter
)

private val DESERT_REAL_COLORS = arrayOf(
    Color(0xFFB5633B),
    Color(0xFFC98A54),
    Color(0xFFA04E38),
    Color(0xFF8C6E52),
    Color(0xFF9F5B3C),
    Color(0xFFBF7942),
    Color(0xFF8D4F3E),
    Color(0xFFC99D66),
)

private val NEON_COLORS = arrayOf(
    Color(0xFF282E5C), // Deep indigo
    Color(0xFF39295D), // Slate violet
    Color(0xFF1F3C5E), // Midnight cyan
    Color(0xFF472550), // Plum steel
    Color(0xFF1E2B44), // Obsidian navy
    Color(0xFF2E3868), // Graphite blue
    Color(0xFF3E264F), // Magenta chrome
    Color(0xFF1D4454), // Teal glass
)

private val SNOW_COLORS = arrayOf(
    Color(0xFF4D6078), // Alpine slate
    Color(0xFF6B594B), // Frosted cedar
    Color(0xFF567494), // Glacier blue
    Color(0xFF6E7785), // Stone lodge
    Color(0xFF485E56), // Pine timber
    Color(0xFF7B8796), // Pale granite
    Color(0xFF5A6B7D), // Ice concrete
    Color(0xFF826652), // Warm chalet
)

private val NEON_ACCENTS = arrayOf(
    Color(0xFF39F2FF),
    Color(0xFFFF46C6),
    Color(0xFFFFD166),
    Color(0xFF5EF2A5),
)

/**
 * Draws a single reusable building/structure with true 3D perspective (front, side, AND roof),
 * distinct 3-plane shading, 9 architectural silhouettes, windows, rooftop details, and smooth
 * horizon fog fade-in so nothing pops in.
 * Zero allocations: reuses caller-supplied Path objects.
 */
internal fun DrawScope.drawBuilding3D(
    prop: CanyonProp,
    palette: WorldPalette,
    world: WorldId,
    isCartoon: Boolean,
    frontPath: Path,
    sidePath: Path,
    roofPath: Path,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    timeSec: Float,
) {
    val z = prop.z
    if (z <= 1.2f || z >= GameEngine.PROP_FAR_SPAWN_Z + 12f) return
    val zBack = z + prop.depth

    // Smooth atmospheric fog + horizon alpha fade-in (zero pop-in!)
    val fogT = ((z - 28f) / (GameEngine.PROP_FAR_SPAWN_Z - 36f)).coerceIn(0f, 1f)
    val fadeInAlpha = ((GameEngine.PROP_FAR_SPAWN_Z - z) / 34f).coerceIn(0f, 1f)
    val nearFadeAlpha = ((z - 1.2f) / 1.8f).coerceIn(0f, 1f)
    val alpha = fadeInAlpha * nearFadeAlpha
    if (alpha <= 0.015f) return

    val fogTarget = if (isCartoon) Color(0xFFFFCEA2) else palette.fogColor
    val halfW = prop.width * 0.5f
    val innerX = prop.x - prop.side * halfW
    val outerX = prop.x + prop.side * halfW
    val yBase = prop.yBase
    val topY = yBase + prop.height

    // Project all 8 prism corners
    val fxInner = centerX + ((innerX - camX) / z) * focal
    val fxOuter = centerX + ((outerX - camX) / z) * focal
    val fyBase = horizonY - ((yBase - camY) / z) * focal
    val fyTop = horizonY - ((topY - camY) / z) * focal

    val bxInner = centerX + ((innerX - camX) / zBack) * focal
    val bxOuter = centerX + ((outerX - camX) / zBack) * focal
    val byBase = horizonY - ((yBase - camY) / zBack) * focal
    val byTop = horizonY - ((topY - camY) / zBack) * focal

    val screenW = abs(fxOuter - fxInner)
    val screenH = abs(fyBase - fyTop)
    if (screenW < 1.2f || screenH < 1.2f) return

    // Distinct 3-plane palette shading: sunlit roof > crisp front > shaded/contrasting side
    val baseColor = pickBuildingColor(world, isCartoon, prop.colorIndex)
    val frontRaw = baseColor
    val sideRaw = if (prop.side < 0) lerp(baseColor, Color.White, 0.16f) else lerp(baseColor, Color.Black, 0.24f)
    val roofRaw = if (world == WorldId.SNOWY_MOUNTAINS) {
        lerp(Color(0xFFF0F6FF), baseColor, 0.18f)
    } else {
        lerp(baseColor, Color.White, 0.30f)
    }

    val fogBlend = fogT * if (isCartoon) 0.72f else 0.88f
    val frontColor = lerp(frontRaw, fogTarget, fogBlend).copy(alpha = alpha)
    val sideColor = lerp(sideRaw, fogTarget, fogBlend).copy(alpha = alpha)
    val roofColor = lerp(roofRaw, fogTarget, fogBlend * 0.85f).copy(alpha = alpha)
    val outlineW = (if (isCartoon) 3.8f else 1.5f) * (1f - fogT * 0.55f)
    val outlineColor = (if (isCartoon) InkEspresso else lerp(palette.propRim, fogTarget, fogT)).copy(
        alpha = alpha * (if (isCartoon) (1f - fogT * 0.45f) else (0.55f - fogT * 0.35f)),
    )

    val detailLod = z < 105f && screenW >= 11f
    val winAccent = pickWindowColor(world, isCartoon, prop.windowSeed, prop.colorIndex)

    // 1. SIDE FACE (facing the flight corridor — always drawn before front for clean depth)
    val showSide = (innerX - camX) * prop.side > -0.35f
    if (showSide) {
        val sideTopFrontY = if (prop.variant == 3) horizonY - ((topY + prop.roofSlope - camY) / z) * focal else fyTop
        val sideTopBackY = if (prop.variant == 3) horizonY - ((topY + prop.roofSlope - camY) / zBack) * focal else byTop
        sidePath.reset()
        sidePath.moveTo(fxInner, fyBase)
        sidePath.lineTo(fxInner, sideTopFrontY)
        sidePath.lineTo(bxInner, sideTopBackY)
        sidePath.lineTo(bxInner, byBase)
        sidePath.close()
        drawPath(sidePath, sideColor)
        if (detailLod && prop.variant != 2) {
            drawPerspectiveSideWindows(
                fxInner = fxInner, fyBase = fyBase, fyTop = sideTopFrontY,
                bxInner = bxInner, byBase = byBase, byTop = sideTopBackY,
                rows = prop.windowRows.coerceAtLeast(2),
                winColor = winAccent,
                fogT = fogT,
                alpha = alpha,
                isCartoon = isCartoon,
                seed = prop.windowSeed + 7,
            )
        }
        if (outlineW > 0.8f) {
            drawPath(sidePath, outlineColor, style = Stroke(outlineW, join = StrokeJoin.Round))
        }
    }

    // 2. ROOF FACE (visible whenever roof is below camera OR slanted/stepped/domed/spired)
    val roofVisible = topY < camY + 1.8f || prop.variant == 2 || prop.variant == 3 || prop.variant == 5 || prop.variant == 6
    if (roofVisible) {
        when (prop.variant) {
            3 -> {
                // Slanted wedge roof tilted toward the corridor (true 3D sloped plane!)
                val innerTopY = topY + prop.roofSlope
                val fyInTop = horizonY - ((innerTopY - camY) / z) * focal
                val byInTop = horizonY - ((innerTopY - camY) / zBack) * focal
                roofPath.reset()
                roofPath.moveTo(fxInner, fyInTop)
                roofPath.lineTo(fxOuter, fyTop)
                roofPath.lineTo(bxOuter, byTop)
                roofPath.lineTo(bxInner, byInTop)
                roofPath.close()
                drawPath(roofPath, roofColor)
                if (outlineW > 0.8f) drawPath(roofPath, outlineColor, style = Stroke(outlineW, join = StrokeJoin.Round))
            }
            2 -> {
                // Spire needle pyramid roof cap
                val peakXWorld = (innerX + outerX) * 0.5f
                val peakZWorld = (z + zBack) * 0.5f
                val peakYWorld = topY + prop.roofSlope.coerceAtLeast(3.8f)
                val px = centerX + ((peakXWorld - camX) / peakZWorld) * focal
                val py = horizonY - ((peakYWorld - camY) / peakZWorld) * focal
                // Side pyramid triangle
                roofPath.reset()
                roofPath.moveTo(fxInner, fyTop)
                roofPath.lineTo(px, py)
                roofPath.lineTo(bxInner, byTop)
                roofPath.close()
                drawPath(roofPath, lerp(sideRaw, roofRaw, 0.4f).copy(alpha = alpha))
                // Front pyramid triangle
                roofPath.reset()
                roofPath.moveTo(fxInner, fyTop)
                roofPath.lineTo(px, py)
                roofPath.lineTo(fxOuter, fyTop)
                roofPath.close()
                drawPath(roofPath, roofColor)
                if (outlineW > 0.8f) drawPath(roofPath, outlineColor, style = Stroke(outlineW, join = StrokeJoin.Round))
            }
            else -> {
                roofPath.reset()
                roofPath.moveTo(fxInner, fyTop)
                roofPath.lineTo(fxOuter, fyTop)
                roofPath.lineTo(bxOuter, byTop)
                roofPath.lineTo(bxInner, byTop)
                roofPath.close()
                drawPath(roofPath, roofColor)
                if (outlineW > 0.8f) drawPath(roofPath, outlineColor, style = Stroke(outlineW, join = StrokeJoin.Round))
            }
        }
    }

    // 3. FRONT FACE (silhouette depends on building type 0..8)
    frontPath.reset()
    val fyInnerTop = if (prop.variant == 3) horizonY - ((topY + prop.roofSlope - camY) / z) * focal else fyTop
    when (prop.variant) {
        1 -> {
            // Stepped ziggurat skyscraper
            val midY = fyTop + (fyBase - fyTop) * 0.42f
            val stepIn = (fxOuter - fxInner) * 0.19f
            frontPath.moveTo(fxInner, fyBase)
            frontPath.lineTo(fxInner, midY)
            frontPath.lineTo(fxInner + stepIn, midY)
            frontPath.lineTo(fxInner + stepIn, fyTop)
            frontPath.lineTo(fxOuter - stepIn, fyTop)
            frontPath.lineTo(fxOuter - stepIn, midY)
            frontPath.lineTo(fxOuter, midY)
            frontPath.lineTo(fxOuter, fyBase)
        }
        4 -> {
            // Twin-wing complex with central roof dip
            val dipY = fyTop + (fyBase - fyTop) * 0.16f
            val leftW = (fxOuter - fxInner) * 0.30f
            val rightW = (fxOuter - fxInner) * 0.70f
            frontPath.moveTo(fxInner, fyBase)
            frontPath.lineTo(fxInner, fyTop)
            frontPath.lineTo(fxInner + leftW, fyTop)
            frontPath.lineTo(fxInner + leftW, dipY)
            frontPath.lineTo(fxInner + rightW, dipY)
            frontPath.lineTo(fxInner + rightW, fyTop)
            frontPath.lineTo(fxOuter, fyTop)
            frontPath.lineTo(fxOuter, fyBase)
        }
        8 -> {
            // Cantilever overhang tower
            val deckY = fyTop + (fyBase - fyTop) * 0.32f
            val shift = prop.side * screenW * 0.16f
            frontPath.moveTo(fxInner, fyBase)
            frontPath.lineTo(fxInner, deckY)
            frontPath.lineTo(fxInner - shift, deckY)
            frontPath.lineTo(fxInner - shift, fyTop)
            frontPath.lineTo(fxOuter, fyTop)
            frontPath.lineTo(fxOuter, fyBase)
        }
        else -> {
            // Classic rectangular / wedge / dome / hangar / billboard base
            frontPath.moveTo(fxInner, fyBase)
            frontPath.lineTo(fxInner, fyInnerTop)
            frontPath.lineTo(fxOuter, fyTop)
            frontPath.lineTo(fxOuter, fyBase)
        }
    }
    frontPath.close()
    drawPath(frontPath, frontColor)

    // Parapet trim / snow ledge / desert band on top edge
    if (screenH > 12f) {
        val trimColor = when {
            world == WorldId.SNOWY_MOUNTAINS -> Color.White.copy(alpha = alpha * (1f - fogT * 0.5f))
            world == WorldId.NEON_CITY -> winAccent.copy(alpha = alpha * (1f - fogT * 0.45f) * 0.9f)
            isCartoon -> lerp(roofRaw, CreamHighlight, 0.35f).copy(alpha = alpha * (1f - fogT * 0.35f))
            else -> lerp(palette.propRim, fogTarget, fogT).copy(alpha = alpha * 0.7f)
        }
        val trimW = (if (isCartoon) 4.2f else 2.6f) * (1f - fogT * 0.45f)
        drawLine(trimColor, Offset(fxInner, fyInnerTop), Offset(fxOuter, fyTop), strokeWidth = trimW.coerceAtLeast(1.2f), cap = StrokeCap.Round)
    }

    // Front face windows & architectural markings
    if (detailLod) {
        drawFrontFacadeDetails(
            prop = prop,
            world = world,
            isCartoon = isCartoon,
            leftX = min(fxInner, fxOuter),
            rightX = max(fxInner, fxOuter),
            topY = fyTop,
            baseY = fyBase,
            winColor = winAccent,
            fogT = fogT,
            alpha = alpha,
        )
    }

    // Ambient Occlusion base skirt + diagonal fresnel glass/sky reflection sweep on close buildings
    if (z < 92f && screenW >= 14f && screenH >= 20f) {
        val leftX = min(fxInner, fxOuter)
        val aoH = (screenH * 0.20f).coerceIn(6f, 44f)
        drawRect(
            brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                colors = listOf(Color.Transparent, (if (isCartoon) InkEspresso else Color.Black).copy(alpha = alpha * (1f - fogT) * 0.28f)),
                startY = fyBase - aoH,
                endY = fyBase,
            ),
            topLeft = Offset(leftX, fyBase - aoH),
            size = Size(screenW, aoH),
        )
        // Subtle moving reflection band reacting to camera X parallax
        val shift = ((camX * 0.04f + prop.colorIndex * 0.17f) % 1f).let { if (it < 0f) it + 1f else it }
        val sheenX1 = leftX + screenW * (0.12f + shift * 0.42f)
        val sheenAlpha = alpha * (1f - fogT) * (if (world == WorldId.NEON_CITY) 0.20f else if (world == WorldId.SNOWY_MOUNTAINS) 0.18f else 0.11f)
        val sheenTint = if (world == WorldId.NEON_CITY) winAccent else CreamHighlight
        drawLine(
            color = sheenTint.copy(alpha = sheenAlpha),
            start = Offset(sheenX1, fyTop + screenH * 0.08f),
            end = Offset((sheenX1 + screenW * 0.18f).coerceAtMost(leftX + screenW - 2f), fyBase - screenH * 0.22f),
            strokeWidth = (screenW * 0.14f).coerceIn(3f, 18f),
            cap = StrokeCap.Round,
        )
    }

    // Crisp outer outline on front face
    if (outlineW > 0.8f) {
        drawPath(frontPath, outlineColor, style = Stroke(outlineW, join = StrokeJoin.Round))
    }

    // Soft corner crease AO darkening + crisp corner ridge separating front & side planes
    if (z < 76f) {
        drawLine(
            color = (if (isCartoon) InkEspresso else Color.Black).copy(alpha = alpha * (1f - fogT) * 0.22f),
            start = Offset(fxInner, fyInnerTop),
            end = Offset(fxInner, fyBase),
            strokeWidth = (outlineW * 2.8f).coerceAtLeast(3f),
        )
    }
    val ridgeCol = if (world == WorldId.NEON_CITY) winAccent.copy(alpha = alpha * (0.78f - fogT * 0.55f)) else outlineColor
    drawLine(ridgeCol, Offset(fxInner, fyInnerTop), Offset(fxInner, fyBase), strokeWidth = (outlineW * 0.95f).coerceAtLeast(1f))

    // 4. VARIED ROOFTOP DETAILS & SPECIAL ROOFS (Dome / Vault / Billboard / Spire / Helipad / AC / Water Tank / Solar / Dish)
    if (z < 118f && screenW >= 9f) {
        drawRoofStructureAndDetails(
            prop = prop,
            world = world,
            isCartoon = isCartoon,
            fxInner = fxInner,
            fxOuter = fxOuter,
            fyTop = fyTop,
            bxInner = bxInner,
            bxOuter = bxOuter,
            byTop = byTop,
            roofColor = roofColor,
            frontColor = frontColor,
            outlineColor = outlineColor,
            outlineW = outlineW.coerceAtLeast(1.2f),
            winColor = winAccent,
            fogT = fogT,
            alpha = alpha,
            timeSec = timeSec,
            roofPath = roofPath,
        )
    }
}

private fun DrawScope.drawFrontFacadeDetails(
    prop: CanyonProp,
    world: WorldId,
    isCartoon: Boolean,
    leftX: Float,
    rightX: Float,
    topY: Float,
    baseY: Float,
    winColor: Color,
    fogT: Float,
    alpha: Float,
) {
    val w = rightX - leftX
    val h = baseY - topY
    if (w < 12f || h < 18f) return

    val vis = alpha * (1f - fogT * 0.82f)
    if (vis <= 0.06f) return

    val cols = prop.windowCols.coerceIn(2, 5)
    val rows = prop.windowRows.coerceIn(3, 8)
    val padX = w * 0.14f
    val padTop = h * if (prop.variant == 1) 0.45f else if (prop.variant == 4) 0.22f else 0.12f
    val padBot = h * 0.12f
    val usableW = (w - padX * 2f).coerceAtLeast(2f)
    val usableH = (h - padTop - padBot).coerceAtLeast(2f)
    val cellW = usableW / cols
    val cellH = usableH / rows

    val darkWin = (if (isCartoon) InkEspresso else Color(0xFF101828)).copy(alpha = vis * 0.55f)
    val litWin = winColor.copy(alpha = vis * (if (world == WorldId.NEON_CITY) 0.92f else 0.78f))

    if (prop.variant == 6) {
        // Industrial hangar horizontal shutter bands
        for (r in 0 until 3) {
            val y = topY + h * (0.28f + r * 0.22f)
            drawLine(darkWin, Offset(leftX + padX, y), Offset(rightX - padX, y), strokeWidth = (cellH * 0.24f).coerceIn(2f, 8f), cap = StrokeCap.Round)
        }
        return
    }

    if (prop.variant == 3) {
        // Wide ribbon glass windows for modern slanted atrium
        for (r in 0 until min(rows, 5)) {
            val wy = topY + padTop + r * cellH
            drawRoundRect(
                color = if ((r + prop.windowSeed) % 2 == 0) litWin else darkWin,
                topLeft = Offset(leftX + padX * 0.8f, wy),
                size = Size(usableW + padX * 0.4f, (cellH * 0.46f).coerceAtLeast(2f)),
                cornerRadius = CornerRadius(2f, 2f),
            )
        }
        return
    }

    for (r in 0 until rows) {
        for (c in 0 until cols) {
            val hash = ((r * 31 + c * 17 + prop.windowSeed * 13) and 15)
            val isLit = if (world == WorldId.NEON_CITY) hash > 5 else hash > 7
            val wx = leftX + padX + c * cellW + cellW * 0.14f
            val wy = topY + padTop + r * cellH + cellH * 0.14f
            val ww = (cellW * 0.72f).coerceAtLeast(2f)
            val wh = (cellH * 0.58f).coerceAtLeast(2f)
            drawRect(
                color = if (isLit) litWin else darkWin,
                topLeft = Offset(wx, wy),
                size = Size(ww, wh),
            )
        }
    }
}

private fun DrawScope.drawPerspectiveSideWindows(
    fxInner: Float,
    fyBase: Float,
    fyTop: Float,
    bxInner: Float,
    byBase: Float,
    byTop: Float,
    rows: Int,
    winColor: Color,
    fogT: Float,
    alpha: Float,
    isCartoon: Boolean,
    seed: Int,
) {
    val vis = alpha * (1f - fogT * 0.85f) * 0.65f
    if (vis <= 0.06f) return
    val clampedRows = rows.coerceIn(2, 6)
    for (r in 1..clampedRows) {
        val v = r.toFloat() / (clampedRows + 1)
        val yF = fyTop + (fyBase - fyTop) * v
        val yB = byTop + (byBase - byTop) * v
        val t1 = 0.22f
        val t2 = 0.78f
        val sx1 = fxInner + (bxInner - fxInner) * t1
        val sy1 = yF + (yB - yF) * t1
        val sx2 = fxInner + (bxInner - fxInner) * t2
        val sy2 = yF + (yB - yF) * t2
        val col = if ((r + seed) % 2 == 0) winColor.copy(alpha = vis) else (if (isCartoon) InkEspresso else Color.Black).copy(alpha = vis * 0.55f)
        drawLine(col, Offset(sx1, sy1), Offset(sx2, sy2), strokeWidth = (3.2f * (1f - fogT * 0.6f)).coerceAtLeast(1.2f), cap = StrokeCap.Round)
    }
}

private fun DrawScope.drawRoofStructureAndDetails(
    prop: CanyonProp,
    world: WorldId,
    isCartoon: Boolean,
    fxInner: Float,
    fxOuter: Float,
    fyTop: Float,
    bxInner: Float,
    bxOuter: Float,
    byTop: Float,
    roofColor: Color,
    frontColor: Color,
    outlineColor: Color,
    outlineW: Float,
    winColor: Color,
    fogT: Float,
    alpha: Float,
    timeSec: Float,
    roofPath: Path,
) {
    val cx = (fxInner + fxOuter) * 0.5f
    val rxBack = (bxInner + bxOuter) * 0.5f
    val midX = (cx + rxBack) * 0.5f
    val midY = (fyTop + byTop) * 0.5f
    val rw = abs(fxOuter - fxInner)
    val vis = alpha * (1f - fogT * 0.65f)

    // Type-specific roof geometry first
    when (prop.variant) {
        5 -> {
            // Observatory rounded dome
            val domeW = rw * 0.72f
            val domeH = domeW * 0.58f
            val dCol = if (world == WorldId.SNOWY_MOUNTAINS) Color(0xFFEAF4FF) else lerp(roofColor, CreamHighlight, 0.35f)
            drawArc(
                color = dCol.copy(alpha = alpha),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(midX - domeW * 0.5f, fyTop - domeH * 0.68f),
                size = Size(domeW, domeH * 1.36f),
            )
            drawArc(
                color = outlineColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(midX - domeW * 0.5f, fyTop - domeH * 0.68f),
                size = Size(domeW, domeH * 1.36f),
                style = Stroke(outlineW.coerceAtLeast(1.2f)),
            )
        }
        6 -> {
            // Curved vaulted industrial roof
            roofPath.reset()
            roofPath.moveTo(fxInner, fyTop)
            roofPath.quadraticTo(cx, fyTop - rw * 0.28f, fxOuter, fyTop)
            roofPath.close()
            drawPath(roofPath, lerp(roofColor, frontColor, 0.25f).copy(alpha = alpha))
            drawPath(roofPath, outlineColor, style = Stroke(outlineW))
        }
        2 -> {
            // Glowing spire needle tip
            val spireH = rw * 0.85f
            val tipY = fyTop - spireH * 1.15f
            drawLine(outlineColor, Offset(cx, fyTop - spireH * 0.35f), Offset(cx, tipY), strokeWidth = (outlineW * 1.05f).coerceAtLeast(1.8f))
            val blink = 0.45f + 0.55f * sin(timeSec * 6f + prop.windowSeed)
            drawCircle(BerryCoral.copy(alpha = vis * blink), (rw * 0.09f).coerceIn(2.5f, 7f), Offset(cx, tipY))
        }
    }

    // Secondary rooftop details
    when (prop.rooftopDetail) {
        1 -> {
            // AC box units
            val bw = (rw * 0.24f).coerceAtLeast(4f)
            val bh = (bw * 0.62f).coerceAtLeast(3f)
            drawRect(frontColor.copy(alpha = alpha), Offset(midX - bw * 0.9f, midY - bh * 0.8f), Size(bw, bh))
            drawRect(outlineColor, Offset(midX - bw * 0.9f, midY - bh * 0.8f), Size(bw, bh), style = Stroke(1.4f))
            drawRect(roofColor.copy(alpha = alpha), Offset(midX + bw * 0.1f, midY - bh * 0.65f), Size(bw * 0.78f, bh * 0.82f))
            drawRect(outlineColor, Offset(midX + bw * 0.1f, midY - bh * 0.65f), Size(bw * 0.78f, bh * 0.82f), style = Stroke(1.4f))
        }
        2 -> {
            // Twin radio antennas with blinking beacon
            val ah = (rw * 0.48f).coerceAtLeast(8f)
            val blink = 0.4f + 0.6f * sin(timeSec * 5f + prop.colorIndex)
            drawLine(outlineColor, Offset(midX - rw * 0.16f, midY), Offset(midX - rw * 0.16f, midY - ah), strokeWidth = 2f)
            drawLine(outlineColor, Offset(midX + rw * 0.14f, midY), Offset(midX + rw * 0.14f, midY - ah * 0.72f), strokeWidth = 1.6f)
            drawCircle(BerryCoral.copy(alpha = vis * blink), (rw * 0.06f).coerceIn(2f, 5f), Offset(midX - rw * 0.16f, midY - ah))
        }
        3 -> {
            // Rooftop water tank on stilts
            val tw = (rw * 0.28f).coerceAtLeast(5f)
            val th = (tw * 0.78f).coerceAtLeast(4f)
            val baseY = midY - th * 0.45f
            drawLine(outlineColor, Offset(midX - tw * 0.35f, midY), Offset(midX - tw * 0.35f, baseY), strokeWidth = 1.6f)
            drawLine(outlineColor, Offset(midX + tw * 0.35f, midY), Offset(midX + tw * 0.35f, baseY), strokeWidth = 1.6f)
            drawRoundRect(
                color = lerp(Color(0xFFD9C7A7), roofColor, 0.35f).copy(alpha = alpha),
                topLeft = Offset(midX - tw * 0.5f, baseY - th),
                size = Size(tw, th),
                cornerRadius = CornerRadius(3f, 3f),
            )
            drawRoundRect(outlineColor, Offset(midX - tw * 0.5f, baseY - th), Size(tw, th), CornerRadius(3f, 3f), style = Stroke(1.4f))
        }
        4 -> {
            // Tilted solar panel array
            val pw = (rw * 0.46f).coerceAtLeast(7f)
            val ph = (pw * 0.32f).coerceAtLeast(4f)
            drawRect(Color(0xFF2B6F99).copy(alpha = alpha), Offset(midX - pw * 0.5f, midY - ph * 0.7f), Size(pw, ph))
            drawLine(Color(0xFF9DE6FF).copy(alpha = vis), Offset(midX, midY - ph * 0.7f), Offset(midX, midY + ph * 0.3f), strokeWidth = 1.2f)
            drawRect(outlineColor, Offset(midX - pw * 0.5f, midY - ph * 0.7f), Size(pw, ph), style = Stroke(1.3f))
        }
        5 -> {
            // Helipad ring on flat roof
            if (prop.variant != 2 && prop.variant != 5 && prop.variant != 6) {
                val hrx = (rw * 0.24f).coerceAtLeast(5f)
                val hry = (hrx * 0.32f).coerceAtLeast(2.5f)
                drawOval(SunbeamGold.copy(alpha = vis * 0.85f), Offset(midX - hrx, midY - hry), Size(hrx * 2f, hry * 2f), style = Stroke(2.2f))
                drawLine(SunbeamGold.copy(alpha = vis * 0.85f), Offset(midX - hrx * 0.35f, midY - hry * 0.5f), Offset(midX - hrx * 0.35f, midY + hry * 0.5f), strokeWidth = 2f)
                drawLine(SunbeamGold.copy(alpha = vis * 0.85f), Offset(midX + hrx * 0.35f, midY - hry * 0.5f), Offset(midX + hrx * 0.35f, midY + hry * 0.5f), strokeWidth = 2f)
                drawLine(SunbeamGold.copy(alpha = vis * 0.85f), Offset(midX - hrx * 0.35f, midY), Offset(midX + hrx * 0.35f, midY), strokeWidth = 1.8f)
            }
        }
        6 -> {
            // Rooftop billboard sign on twin struts
            val sw = (rw * 0.62f).coerceAtLeast(10f)
            val sh = (sw * 0.42f).coerceAtLeast(6f)
            val sy = fyTop - sh - (sw * 0.16f)
            drawLine(outlineColor, Offset(cx - sw * 0.30f, fyTop), Offset(cx - sw * 0.30f, sy + sh), strokeWidth = 2f)
            drawLine(outlineColor, Offset(cx + sw * 0.30f, fyTop), Offset(cx + sw * 0.30f, sy + sh), strokeWidth = 2f)
            drawRoundRect(winColor.copy(alpha = alpha), Offset(cx - sw * 0.5f, sy), Size(sw, sh), CornerRadius(3f, 3f))
            drawLine(CreamHighlight.copy(alpha = vis * 0.85f), Offset(cx - sw * 0.32f, sy + sh * 0.5f), Offset(cx + sw * 0.32f, sy + sh * 0.5f), strokeWidth = (sh * 0.2f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
            drawRoundRect(outlineColor, Offset(cx - sw * 0.5f, sy), Size(sw, sh), CornerRadius(3f, 3f), style = Stroke(outlineW.coerceAtLeast(1.4f)))
        }
        7 -> {
            // Satellite dish
            val dr = (rw * 0.18f).coerceAtLeast(4f)
            drawLine(outlineColor, Offset(midX, midY), Offset(midX, midY - dr * 0.85f), strokeWidth = 1.8f)
            drawArc(CreamHighlight.copy(alpha = alpha), 15f, 190f, false, Offset(midX - dr, midY - dr * 1.9f), Size(dr * 2f, dr * 1.5f), style = Stroke(2.2f))
        }
        8 -> {
            // Twin industrial exhaust stacks
            val stW = (rw * 0.10f).coerceAtLeast(3f)
            val stH = (rw * 0.34f).coerceAtLeast(7f)
            drawRect(Color(0xFF5D575A).copy(alpha = alpha), Offset(midX - stW * 1.6f, midY - stH), Size(stW, stH))
            drawRect(Color(0xFF5D575A).copy(alpha = alpha), Offset(midX + stW * 0.6f, midY - stH * 0.8f), Size(stW, stH * 0.8f))
            drawRect(outlineColor, Offset(midX - stW * 1.6f, midY - stH), Size(stW, stH), style = Stroke(1.3f))
            drawRect(outlineColor, Offset(midX + stW * 0.6f, midY - stH * 0.8f), Size(stW, stH * 0.8f), style = Stroke(1.3f))
        }
    }
}

/**
 * Draws a MovingObstacle as a true 3D perspective block (front + inner side + top face)
 * whose screen silhouette matches its exact collision box (x ± halfWidth, y ± halfHeight, z ± halfDepth).
 */
internal fun DrawScope.drawMovingObstacle3D(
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
    path: Path,
) {
    val zFront = ob.z - ob.halfDepth
    if (zFront <= 1.2f || zFront >= GameEngine.PROP_FAR_SPAWN_Z) return
    val zBack = ob.z + ob.halfDepth
    val left = ob.x - ob.halfWidth
    val right = ob.x + ob.halfWidth
    val bottom = ob.y - ob.halfHeight
    val top = ob.y + ob.halfHeight

    val fadeIn = ((GameEngine.PROP_FAR_SPAWN_Z - ob.z) / 34f).coerceIn(0f, 1f)
    val fog = ((ob.z - 28f) / (GameEngine.PROP_FAR_SPAWN_Z - 36f)).coerceIn(0f, 0.78f)
    val closeWarn = ((24f - ob.z) / 18f).coerceIn(0f, 1f)
    val pulse = 0.6f + 0.4f * sin(timeSec * 14f)

    // Projected front & back corners
    val flx = centerX + ((left - camX) / zFront) * focal
    val frx = centerX + ((right - camX) / zFront) * focal
    val fty = horizonY - ((top - camY) / zFront) * focal
    val fby = horizonY - ((bottom - camY) / zFront) * focal

    val blx = centerX + ((left - camX) / zBack) * focal
    val brx = centerX + ((right - camX) / zBack) * focal
    val bty = horizonY - ((top - camY) / zBack) * focal
    val bby = horizonY - ((bottom - camY) / zBack) * focal

    // Ground shadow directly beneath obstacle
    val shadowY = horizonY - ((-4.15f - camY) / ob.z) * focal
    val shHw = (frx - flx) * 0.56f
    val shHh = ((fby - fty) * 0.14f).coerceIn(4f, 20f)
    val shCx = (flx + frx) * 0.5f
    drawOval(
        color = (if (isCartoon) InkEspresso else Color.Black).copy(alpha = fadeIn * (1f - fog) * 0.28f),
        topLeft = Offset(shCx - shHw, shadowY - shHh * 0.5f),
        size = Size(shHw * 2f, shHh),
    )

    val baseFill = if (isCartoon) lerp(Color(0xFF9C4D34), Color(0xFFFFB74D), closeWarn * 0.30f) else palette.obstacleBody
    val fogTarget = if (isCartoon) Color(0xFFFFCEA2) else palette.fogColor
    val frontCol = lerp(baseFill, fogTarget, fog * 0.58f).copy(alpha = fadeIn * (if (world == WorldId.NEON_CITY) 0.85f else 1f))
    val sideCol = lerp(lerp(baseFill, Color.Black, 0.25f), fogTarget, fog * 0.62f).copy(alpha = fadeIn)
    val topCol = lerp(lerp(baseFill, Color.White, 0.28f), fogTarget, fog * 0.52f).copy(alpha = fadeIn)
    val outlineCol = (if (isCartoon) InkEspresso else lerp(palette.obstacleAccent, palette.obstacleWarning, closeWarn)).copy(alpha = fadeIn * (0.75f + 0.25f * pulse))
    val outlineW = (if (isCartoon) 4.2f else 2.8f) * (1f - fog * 0.45f)

    // Visible side face toward camera X
    if (camX < left) {
        path.reset()
        path.moveTo(flx, fty); path.lineTo(blx, bty); path.lineTo(blx, bby); path.lineTo(flx, fby); path.close()
        drawPath(path, sideCol)
        drawPath(path, outlineCol, style = Stroke(outlineW.coerceAtLeast(1.4f), join = StrokeJoin.Round))
    } else if (camX > right) {
        path.reset()
        path.moveTo(frx, fty); path.lineTo(brx, bty); path.lineTo(brx, bby); path.lineTo(frx, fby); path.close()
        drawPath(path, sideCol)
        drawPath(path, outlineCol, style = Stroke(outlineW.coerceAtLeast(1.4f), join = StrokeJoin.Round))
    }

    // Visible top face when below camera Y
    if (top < camY) {
        path.reset()
        path.moveTo(flx, fty); path.lineTo(frx, fty); path.lineTo(brx, bty); path.lineTo(blx, bty); path.close()
        drawPath(path, topCol)
        drawPath(path, outlineCol, style = Stroke(outlineW.coerceAtLeast(1.4f), join = StrokeJoin.Round))
    }

    // Front face (exact collision rectangle!)
    drawRect(frontCol, Offset(flx, fty), Size((frx - flx).coerceAtLeast(1f), (fby - fty).coerceAtLeast(1f)))

    // Diagonal hazard warning stripes
    val stripeCol = (if (isCartoon) lerp(SunbeamGold, BerryCoral, closeWarn) else lerp(palette.obstacleAccent, palette.obstacleWarning, closeWarn)).copy(alpha = fadeIn * (1f - fog * 0.45f))
    val hw = (frx - flx) * 0.5f
    val hh = (fby - fty) * 0.5f
    val sx = (flx + frx) * 0.5f
    val sy = (fty + fby) * 0.5f
    if (hw > 8f && hh > 8f) {
        for (i in 0 until 3) {
            val frac = (i + 0.5f) / 3f
            val lx = flx + hw * 0.28f + frac * hw * 1.44f
            drawLine(stripeCol, Offset(lx - hw * 0.10f, sy + hh * 0.52f), Offset(lx + hw * 0.10f, sy - hh * 0.52f), strokeWidth = (hw * 0.14f).coerceIn(2f, 9f), cap = StrokeCap.Round)
        }
    }
    drawRect(outlineCol, Offset(flx, fty), Size((frx - flx).coerceAtLeast(1f), (fby - fty).coerceAtLeast(1f)), style = Stroke(outlineW.coerceAtLeast(1.5f)))
}

private val ROADWAYS_COLORS = arrayOf(
    Color(0xFFC9684B), // Brick apartment
    Color(0xFFE8D7B9), // Coastal stucco
    Color(0xFF4F87A3), // Glass office
    Color(0xFF6B9E78), // Garden townhome
    Color(0xFFD99543), // Highway diner
    Color(0xFF8C7A6B), // Stone plaza
    Color(0xFFE07A6B), // Coral motel
    Color(0xFF5D6B82), // Metro hotel
)

private val SPACE_COLORS = arrayOf(
    Color(0xFF5E628A), // Lunar titanium
    Color(0xFF3E356B), // Deep nebula
    Color(0xFF46688A), // Orbital steel
    Color(0xFF6A4C82), // Alien quartz
    Color(0xFF314D63), // Pressurized hull
    Color(0xFF7D7B9E), // Crater basalt
    Color(0xFF4A3C70), // Obsidian dome
    Color(0xFF3F6E7A), // Bio-pod teal
)

private fun pickBuildingColor(world: WorldId, isCartoon: Boolean, colorIndex: Int): Color {
    val palette = when {
        world == WorldId.DESERT_CANYON && isCartoon -> DESERT_CARTOON_COLORS
        world == WorldId.DESERT_CANYON -> DESERT_REAL_COLORS
        world == WorldId.NEON_CITY -> NEON_COLORS
        world == WorldId.ROADWAYS -> ROADWAYS_COLORS
        world == WorldId.SPACE -> SPACE_COLORS
        else -> SNOW_COLORS
    }
    return palette[abs(colorIndex) % palette.size]
}

private fun pickWindowColor(world: WorldId, isCartoon: Boolean, seed: Int, colorIndex: Int): Color = when {
    world == WorldId.NEON_CITY -> NEON_ACCENTS[abs(seed + colorIndex) % NEON_ACCENTS.size]
    world == WorldId.SPACE -> if (seed % 2 == 0) Color(0xFF69F0A6) else Color(0xFF8AF5FF)
    world == WorldId.ROADWAYS -> if (seed % 3 == 0) Color(0xFFFFE599) else Color(0xFFA8E6FF)
    world == WorldId.SNOWY_MOUNTAINS -> if (seed % 2 == 0) Color(0xFFFFD98A) else Color(0xFFA7E9FF)
    isCartoon -> if (seed % 2 == 0) Color(0xFFFFE599) else Color(0xFF9DF0FF)
    else -> Color(0xFFFFD38C)
}
