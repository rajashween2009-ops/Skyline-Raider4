package com.example.game.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.model.CameraMode
import com.example.game.model.HudState
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SkyTeal
import com.example.ui.theme.SunbeamGold
import com.example.ui.theme.TangerinePop
import kotlin.math.hypot

/**
 * Tactile left-side virtual joystick driving responsive 3D pitch/roll/lateral steering.
 */
@Composable
fun VirtualJoystick(
    onSteeringDelta: (deltaNx: Float, deltaNy: Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadiusPx = 92f

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(Color(0x5516181F))
            .border(2.dp, SkyTeal.copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { },
                    onDragEnd = { knobOffset = Offset.Zero },
                    onDragCancel = { knobOffset = Offset.Zero },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val next = knobOffset + dragAmount
                        val dist = hypot(next.x, next.y)
                        knobOffset = if (dist > maxRadiusPx) {
                            Offset(next.x / dist * maxRadiusPx, next.y / dist * maxRadiusPx)
                        } else next
                        onSteeringDelta(
                            (knobOffset.x / maxRadiusPx) * 0.036f,
                            -(knobOffset.y / maxRadiusPx) * 0.032f,
                        )
                    },
                )
            }
            .testTag("virtual_joystick"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            drawCircle(
                color = Color.White.copy(alpha = 0.16f),
                radius = size.minDimension * 0.34f,
                center = c,
                style = Stroke(width = 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 8f))),
            )
            // Center crosshair ticks
            drawLine(SkyTeal.copy(alpha = 0.35f), Offset(c.x - 16f, c.y), Offset(c.x + 16f, c.y), 2f)
            drawLine(SkyTeal.copy(alpha = 0.35f), Offset(c.x, c.y - 16f), Offset(c.x, c.y + 16f), 2f)

            val kCenter = Offset(c.x + knobOffset.x * 0.45f, c.y + knobOffset.y * 0.45f)
            drawCircle(Color(0xCC202632), 26f, kCenter)
            drawCircle(SkyTeal, 26f, kCenter, style = Stroke(width = 4f))
            drawCircle(CreamHighlight.copy(alpha = 0.85f), 8f, kCenter)
        }
    }
}

/**
 * Compact aviation glass telemetry strip showing real simulated altitude, speed, heading, wind, and mode checkpoints.
 */
@Composable
fun FlightTelemetryBar(
    hud: HudState,
    modifier: Modifier = Modifier,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xB312151C))
            .border(1.2.dp, SkyTeal.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
            .testTag("flight_telemetry_bar"),
    ) {
        TelemetryItem("ALT", "${hud.altitudeMeters}m", if (hud.isLanded) SunbeamGold else SageGreen)
        TelemetryDivider()
        TelemetryItem("SPD", "${hud.groundSpeedKmh}", SkyTeal)
        TelemetryDivider()
        TelemetryItem("HDG", "${"%03d".format(hud.headingDeg)}°", CreamHighlight)
        if (hud.windSpeedKmh > 0) {
            TelemetryDivider()
            TelemetryItem("WND", "${hud.windSpeedKmh}", SunbeamGold)
        }
        if (hud.isTimeTrial || hud.isObstacleCourse) {
            TelemetryDivider()
            TelemetryItem("GATES", "${hud.checkpointsHit}/${hud.checkpointsTotal}", TangerinePop)
        }
        if (hud.isLanded) {
            TelemetryDivider()
            Text(
                text = "LANDED",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = SunbeamGold,
            )
        }
    }
}

@Composable
private fun TelemetryItem(label: String, value: String, valueColor: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = CreamHighlight.copy(alpha = 0.6f),
        )
        Text(
            text = value,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun TelemetryDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(10.dp)
            .background(CreamHighlight.copy(alpha = 0.22f)),
    )
}

/**
 * Right-side vertical altitude climb/descend controls for responsive 3D height & takeoff/landing control.
 */
@Composable
fun AltitudeRockerControls(
    onAltitudeChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xA6161922))
                .border(2.dp, SageGreen.copy(alpha = 0.78f), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onAltitudeChange(1f)
                            tryAwaitRelease()
                            onAltitudeChange(0f)
                        },
                    )
                }
                .testTag("alt_up_button"),
        ) {
            Icon(Icons.Rounded.KeyboardArrowUp, "Climb altitude", tint = SageGreen, modifier = Modifier.size(28.dp))
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(Color(0xA6161922))
                .border(2.dp, SkyTeal.copy(alpha = 0.78f), CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            onAltitudeChange(-1f)
                            tryAwaitRelease()
                            onAltitudeChange(0f)
                        },
                    )
                }
                .testTag("alt_down_button"),
        ) {
            Icon(Icons.Rounded.KeyboardArrowDown, "Descend altitude", tint = SkyTeal, modifier = Modifier.size(28.dp))
        }
    }
}

/**
 * Compact CHASE <-> FPV camera mode switcher button.
 */
@Composable
fun CameraToggleButton(
    mode: CameraMode,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    CartoonButton(
        onClick = onToggle,
        fillColor = if (mode == CameraMode.FPV) TangerinePop else Color(0xCC1E2633),
        shadowColor = if (mode == CameraMode.FPV) Color(0xFF8C2D0E) else InkEspresso,
        cornerRadius = 12.dp,
        lipHeight = 3.dp,
        borderWidth = 2.dp,
        contentPaddingHorizontal = 9.dp,
        modifier = modifier
            .height(48.dp)
            .testTag("camera_toggle_button"),
    ) {
        Icon(Icons.Rounded.Videocam, "Switch camera view", tint = CreamHighlight, modifier = Modifier.size(16.dp))
        Text(
            text = " ${mode.label}",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CreamHighlight,
        )
    }
}

/**
 * Crisp translucent FPV cockpit artificial horizon & 3D-projected enemy lock reticle overlay.
 */
@Composable
fun FpvCockpitOverlay(
    cameraBlendFpv: Float,
    bankAngleRad: Float,
    pitchRad: Float,
    lockNx: Float,
    lockNy: Float,
    isLocked: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f

        if (cameraBlendFpv > 0.25f) {
            val alpha = (cameraBlendFpv * 0.58f).coerceIn(0f, 0.58f)
            val rollDeg = Math.toDegrees(bankAngleRad.toDouble()).toFloat()
            val pitchOffset = pitchRad * size.height * 0.35f
            rotate(degrees = rollDeg, pivot = Offset(cx, cy)) {
                val horizonColor = SkyTeal.copy(alpha = alpha)
                // Artificial horizon wing bars
                drawLine(horizonColor, Offset(cx - 140f, cy + pitchOffset), Offset(cx - 48f, cy + pitchOffset), 3f)
                drawLine(horizonColor, Offset(cx + 48f, cy + pitchOffset), Offset(cx + 140f, cy + pitchOffset), 3f)
                // Pitch ladder ticks
                for (step in -2..2) {
                    if (step == 0) continue
                    val y = cy + pitchOffset + step * 44f
                    val half = if (step % 2 == 0) 36f else 22f
                    drawLine(horizonColor.copy(alpha = alpha * 0.65f), Offset(cx - half, y), Offset(cx + half, y), 2f)
                }
            }
            // Center fixed reticle dot
            drawCircle(TangerinePop.copy(alpha = alpha), 5f, Offset(cx, cy))
            drawCircle(SkyTeal.copy(alpha = alpha), 18f, Offset(cx, cy), style = Stroke(2f))
        }

        // Dynamic 3D-projected enemy target lock diamond
        if (isLocked && lockNx in 0.02f..0.98f && lockNy in 0.02f..0.98f) {
            val lx = lockNx * size.width
            val ly = lockNy * size.height
            val r = 24f
            rotate(degrees = 45f, pivot = Offset(lx, ly)) {
                drawRect(
                    color = SunbeamGold.copy(alpha = 0.92f),
                    topLeft = Offset(lx - r * 0.7f, ly - r * 0.7f),
                    size = androidx.compose.ui.geometry.Size(r * 1.4f, r * 1.4f),
                    style = Stroke(width = 3.5f),
                )
            }
            drawCircle(TangerinePop, 4f, Offset(lx, ly))
        }
    }
}
