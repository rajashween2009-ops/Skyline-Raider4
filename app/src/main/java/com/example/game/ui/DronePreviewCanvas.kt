package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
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
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.TangerinePop
import kotlin.math.cos
import kotlin.math.sin

/**
 * Live rotating/hovering drone preview pedestal displaying each drone's real wing silhouette
 * (wingStyle 0..5), colors, racing stripes, glowing canopy, and animated thruster jets.
 */
@Composable
fun DronePreviewCanvas(
    skin: DroneSkin,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
) {
    val frameTick = remember { mutableLongStateOf(0L) }
    val wingPath = remember { Path() }
    val stripePath = remember { Path() }

    if (animate) {
        LaunchedEffect(Unit) {
            while (true) {
                withFrameNanos { frameTick.longValue = it }
            }
        }
    }

    Canvas(modifier = modifier) {
        val t = frameTick.longValue * 0.000_000_001f + skin.wingStyle * 0.9f
        val cx = size.width * 0.5f
        val cy = size.height * 0.48f + sin(t * 2.6f) * (size.height * 0.045f)
        val radius = (minOf(size.width * 0.24f, size.height * 0.40f))
        val bankDeg = sin(t * 1.9f) * 14f

        // Subtle glowing turntable pad underneath
        drawOval(
            brush = Brush.radialGradient(
                listOf(skin.laserColor.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx, size.height * 0.80f),
                radius = size.width * 0.36f,
            ),
            topLeft = Offset(cx - size.width * 0.38f, size.height * 0.66f),
            size = Size(size.width * 0.76f, size.height * 0.28f),
        )
        drawOval(
            color = InkEspresso.copy(alpha = 0.16f),
            topLeft = Offset(cx - radius * 0.95f, size.height * 0.74f),
            size = Size(radius * 1.9f, size.height * 0.14f),
        )

        drawDroneSilhouette(
            skin = skin,
            cx = cx,
            cy = cy,
            r = radius,
            bankDeg = bankDeg,
            timeSec = t,
            wingPath = wingPath,
            stripePath = stripePath,
        )
    }
}

/**
 * Shared stylized top-rear drone silhouette drawing all 6 unique wingStyle designs (0..5).
 * Used in both the Drones Shop turntable preview and the Main Menu hero preview.
 */
internal fun DrawScope.drawDroneSilhouette(
    skin: DroneSkin,
    cx: Float,
    cy: Float,
    r: Float,
    bankDeg: Float,
    timeSec: Float,
    wingPath: Path,
    stripePath: Path,
) {
    val outlineW = (r * 0.095f).coerceIn(2.2f, 5.2f)
    rotate(degrees = bankDeg, pivot = Offset(cx, cy)) {
        // Thruster plumes
        val flicker = 0.84f + 0.16f * sin(timeSec * 36f)
        val flameR = r * 0.26f * flicker
        for (side in -1..1 step 2) {
            val nx = cx + side * r * 0.42f
            val ny = cy + r * 0.32f
            drawCircle(InkEspresso, flameR * 1.2f, Offset(nx, ny))
            drawCircle(skin.boostColor, flameR * 1.0f, Offset(nx, ny))
            drawCircle(CreamHighlight, flameR * 0.48f, Offset(nx, ny - flameR * 0.12f))
        }

        // Exact wing silhouette matching gameplay ThirdPersonDroneDraw
        wingPath.reset()
        when (skin.wingStyle) {
            1 -> { // Solar Viper: narrow dart
                wingPath.moveTo(cx, cy - r * 0.68f)
                wingPath.lineTo(cx + r * 0.42f, cy - r * 0.08f)
                wingPath.lineTo(cx + r * 1.48f, cy + r * 0.40f)
                wingPath.lineTo(cx + r * 0.50f, cy + r * 0.24f)
                wingPath.lineTo(cx, cy + r * 0.44f)
                wingPath.lineTo(cx - r * 0.50f, cy + r * 0.24f)
                wingPath.lineTo(cx - r * 1.48f, cy + r * 0.40f)
                wingPath.lineTo(cx - r * 0.42f, cy - r * 0.08f)
            }
            2 -> { // Neon Phantom: forward-swept stealth
                wingPath.moveTo(cx, cy - r * 0.62f)
                wingPath.lineTo(cx + r * 0.55f, cy - r * 0.20f)
                wingPath.lineTo(cx + r * 1.42f, cy - r * 0.14f)
                wingPath.lineTo(cx + r * 1.62f, cy + r * 0.18f)
                wingPath.lineTo(cx + r * 0.48f, cy + r * 0.30f)
                wingPath.lineTo(cx, cy + r * 0.46f)
                wingPath.lineTo(cx - r * 0.48f, cy + r * 0.30f)
                wingPath.lineTo(cx - r * 1.62f, cy + r * 0.18f)
                wingPath.lineTo(cx - r * 1.42f, cy - r * 0.14f)
                wingPath.lineTo(cx - r * 0.55f, cy - r * 0.20f)
            }
            3 -> { // Frost Edge: twin-boom heavy hull
                wingPath.moveTo(cx, cy - r * 0.58f)
                wingPath.lineTo(cx + r * 0.62f, cy - r * 0.18f)
                wingPath.lineTo(cx + r * 1.62f, cy + r * 0.10f)
                wingPath.lineTo(cx + r * 1.62f, cy + r * 0.46f)
                wingPath.lineTo(cx + r * 1.04f, cy + r * 0.36f)
                wingPath.lineTo(cx + r * 0.46f, cy + r * 0.28f)
                wingPath.lineTo(cx, cy + r * 0.44f)
                wingPath.lineTo(cx - r * 0.46f, cy + r * 0.28f)
                wingPath.lineTo(cx - r * 1.04f, cy + r * 0.36f)
                wingPath.lineTo(cx - r * 1.62f, cy + r * 0.46f)
                wingPath.lineTo(cx - r * 1.62f, cy + r * 0.10f)
                wingPath.lineTo(cx - r * 0.62f, cy - r * 0.18f)
            }
            4 -> { // Venom Pulse: crescent plasma wings
                wingPath.moveTo(cx, cy - r * 0.62f)
                wingPath.lineTo(cx + r * 0.58f, cy - r * 0.18f)
                wingPath.quadraticTo(cx + r * 1.54f, cy - r * 0.04f, cx + r * 1.68f, cy + r * 0.44f)
                wingPath.quadraticTo(cx + r * 0.94f, cy + r * 0.20f, cx + r * 0.46f, cy + r * 0.32f)
                wingPath.lineTo(cx, cy + r * 0.48f)
                wingPath.lineTo(cx - r * 0.46f, cy + r * 0.32f)
                wingPath.quadraticTo(cx - r * 0.94f, cy + r * 0.20f, cx - r * 1.68f, cy + r * 0.44f)
                wingPath.quadraticTo(cx - r * 1.54f, cy - r * 0.04f, cx - r * 0.58f, cy - r * 0.18f)
            }
            5 -> { // Crimson Apex: wide quad-fin prototype
                wingPath.moveTo(cx, cy - r * 0.72f)
                wingPath.lineTo(cx + r * 0.56f, cy - r * 0.24f)
                wingPath.lineTo(cx + r * 1.24f, cy - r * 0.04f)
                wingPath.lineTo(cx + r * 1.80f, cy + r * 0.22f)
                wingPath.lineTo(cx + r * 1.58f, cy + r * 0.48f)
                wingPath.lineTo(cx + r * 0.96f, cy + r * 0.34f)
                wingPath.lineTo(cx + r * 0.52f, cy + r * 0.46f)
                wingPath.lineTo(cx, cy + r * 0.32f)
                wingPath.lineTo(cx - r * 0.52f, cy + r * 0.46f)
                wingPath.lineTo(cx - r * 0.96f, cy + r * 0.34f)
                wingPath.lineTo(cx - r * 1.58f, cy + r * 0.48f)
                wingPath.lineTo(cx - r * 1.80f, cy + r * 0.22f)
                wingPath.lineTo(cx - r * 1.24f, cy - r * 0.04f)
                wingPath.lineTo(cx - r * 0.56f, cy - r * 0.24f)
            }
            else -> { // Vanguard: balanced delta
                wingPath.moveTo(cx, cy - r * 0.58f)
                wingPath.lineTo(cx + r * 0.52f, cy - r * 0.14f)
                wingPath.lineTo(cx + r * 1.54f, cy + r * 0.26f)
                wingPath.lineTo(cx + r * 1.38f, cy + r * 0.44f)
                wingPath.lineTo(cx + r * 0.44f, cy + r * 0.28f)
                wingPath.lineTo(cx, cy + r * 0.44f)
                wingPath.lineTo(cx - r * 0.44f, cy + r * 0.28f)
                wingPath.lineTo(cx - r * 1.38f, cy + r * 0.44f)
                wingPath.lineTo(cx - r * 1.54f, cy + r * 0.26f)
                wingPath.lineTo(cx - r * 0.52f, cy - r * 0.14f)
            }
        }
        wingPath.close()
        drawPath(wingPath, skin.podColor)

        // Racing stripes
        for (side in -1..1 step 2) {
            stripePath.reset()
            stripePath.moveTo(cx + side * r * 1.20f, cy + r * 0.22f)
            stripePath.lineTo(cx + side * r * 0.58f, cy - r * 0.04f)
            stripePath.lineTo(cx + side * r * 0.48f, cy + r * 0.20f)
            stripePath.lineTo(cx + side * r * 1.08f, cy + r * 0.34f)
            stripePath.close()
            drawPath(stripePath, skin.laserColor)
        }

        // Glint line
        val glintX = cos(timeSec * 1.8f) * r * 0.22f
        drawLine(
            CreamHighlight.copy(alpha = 0.35f),
            Offset(cx + glintX - r * 0.45f, cy - r * 0.04f),
            Offset(cx + glintX + r * 0.45f, cy + r * 0.14f),
            strokeWidth = (r * 0.10f).coerceIn(1.8f, 5f),
            cap = StrokeCap.Round,
        )

        drawPath(wingPath, InkEspresso, style = Stroke(outlineW, join = StrokeJoin.Round))

        // Glossy cockpit canopy
        drawOval(lerp(skin.podColor, CreamHighlight, 0.22f), Offset(cx - r * 0.44f, cy - r * 0.42f), Size(r * 0.88f, r * 0.68f))
        drawOval(skin.reticleColor, Offset(cx - r * 0.26f, cy - r * 0.34f), Size(r * 0.52f, r * 0.34f))
        drawOval(CreamHighlight.copy(alpha = 0.85f), Offset(cx - r * 0.16f, cy - r * 0.30f), Size(r * 0.24f, r * 0.12f))
        drawOval(InkEspresso, Offset(cx - r * 0.44f, cy - r * 0.42f), Size(r * 0.88f, r * 0.68f), style = Stroke(outlineW * 0.85f))

        // Vertical tail fins
        for (side in -1..1 step 2) {
            stripePath.reset()
            stripePath.moveTo(cx + side * r * 0.44f, cy + r * 0.08f)
            stripePath.lineTo(cx + side * r * 0.68f, cy - r * 0.36f)
            stripePath.lineTo(cx + side * r * 0.60f, cy + r * 0.26f)
            stripePath.close()
            drawPath(stripePath, if (skin.wingStyle == 5) SunbeamGold else TangerinePop)
            drawPath(stripePath, InkEspresso, style = Stroke(outlineW * 0.72f, join = StrokeJoin.Round))
        }
    }
}
