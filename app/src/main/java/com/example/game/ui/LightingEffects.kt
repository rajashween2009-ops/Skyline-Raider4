package com.example.game.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.example.game.assets.DroneSkin
import com.example.game.assets.WorldId
import com.example.game.engine.GameEngine
import com.example.game.model.CanyonProp
import com.example.game.model.EnemyUnit
import com.example.game.model.PlayerState
import com.example.ui.theme.CreamHighlight
import com.example.ui.theme.InkEspresso
import com.example.ui.theme.SunbeamGold
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

private const val LIGHTING_FLOOR_Y = -4.2f

/**
 * Per-world key-light ray direction & reflection parameters.
 */
internal data class WorldLighting(
    val shadowCastXPerM: Float, // Shadow shift along X per meter of object height
    val shadowCastZPerM: Float, // Shadow shift along Z per meter of object height
    val shadowColor: Color,
    val aoColor: Color,
    val reflectionStrength: Float,
    val specularTint: Color,
)

internal fun lightingForWorld(world: WorldId, isCartoon: Boolean): WorldLighting = when {
    world == WorldId.DESERT_CANYON && isCartoon -> WorldLighting(
        shadowCastXPerM = 0.56f,
        shadowCastZPerM = 0.16f,
        shadowColor = InkEspresso.copy(alpha = 0.28f),
        aoColor = InkEspresso.copy(alpha = 0.34f),
        reflectionStrength = 0.22f,
        specularTint = CreamHighlight,
    )
    world == WorldId.NEON_CITY -> WorldLighting(
        shadowCastXPerM = -0.34f,
        shadowCastZPerM = 0.22f,
        shadowColor = Color(0xFF060412).copy(alpha = 0.44f),
        aoColor = Color(0xFF05020F).copy(alpha = 0.56f),
        reflectionStrength = 0.58f,
        specularTint = Color(0xFF67F5FF),
    )
    world == WorldId.SNOWY_MOUNTAINS -> WorldLighting(
        shadowCastXPerM = -0.48f,
        shadowCastZPerM = 0.18f,
        shadowColor = Color(0xFF1F385C).copy(alpha = 0.34f),
        aoColor = Color(0xFF172B47).copy(alpha = 0.38f),
        reflectionStrength = 0.42f,
        specularTint = Color(0xFFEAF6FF),
    )
    world == WorldId.ROADWAYS -> WorldLighting(
        shadowCastXPerM = 0.50f,
        shadowCastZPerM = 0.15f,
        shadowColor = Color(0xFF21242E).copy(alpha = 0.32f),
        aoColor = Color(0xFF1B1F27).copy(alpha = 0.40f),
        reflectionStrength = 0.32f,
        specularTint = Color(0xFFFFF0C8),
    )
    world == WorldId.SPACE -> WorldLighting(
        shadowCastXPerM = -0.62f,
        shadowCastZPerM = 0.24f,
        shadowColor = Color(0xFF07051A).copy(alpha = 0.52f),
        aoColor = Color(0xFF050414).copy(alpha = 0.58f),
        reflectionStrength = 0.46f,
        specularTint = Color(0xFF8AF5FF),
    )
    else -> WorldLighting(
        shadowCastXPerM = 0.52f,
        shadowCastZPerM = 0.16f,
        shadowColor = Color(0xFF1E110B).copy(alpha = 0.36f),
        aoColor = Color(0xFF1A0F0A).copy(alpha = 0.42f),
        reflectionStrength = 0.24f,
        specularTint = Color(0xFFFFE5B8),
    )
}

/**
 * Draws corridor-edge Ambient Occlusion gradients grounding the side buildings into the floor.
 */
internal fun DrawScope.drawCorridorAmbientOcclusion(
    lighting: WorldLighting,
    w: Float,
    h: Float,
    horizonY: Float,
) {
    val edgeW = w * 0.26f
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(lighting.aoColor, lighting.aoColor.copy(alpha = 0f)),
            startX = -w * 0.05f,
            endX = edgeW,
        ),
        topLeft = Offset(-w * 0.05f, horizonY),
        size = Size(edgeW + w * 0.05f, h * 0.65f),
    )
    drawRect(
        brush = Brush.horizontalGradient(
            colors = listOf(lighting.aoColor.copy(alpha = 0f), lighting.aoColor),
            startX = w - edgeW,
            endX = w * 1.05f,
        ),
        topLeft = Offset(w - edgeW, horizonY),
        size = Size(edgeW + w * 0.05f, h * 0.65f),
    )
}

/**
 * Projects a directional ray-cast shadow polygon from a building onto the ground plane,
 * plus a soft contact Ambient Occlusion band right along the foundation seam.
 */
internal fun DrawScope.drawBuildingRayShadowAndAO(
    prop: CanyonProp,
    lighting: WorldLighting,
    world: WorldId,
    isCartoon: Boolean,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    path: Path,
) {
    val z = prop.z
    if (z <= 1.2f || z >= 122f) return
    val zBack = z + prop.depth
    val fade = ((GameEngine.PROP_FAR_SPAWN_Z - z) / 34f).coerceIn(0f, 1f) *
        (1f - ((z - 28f) / 96f).coerceIn(0f, 1f))
    if (fade <= 0.04f) return

    val halfW = prop.width * 0.5f
    val innerX = prop.x - prop.side * halfW
    val outerX = prop.x + prop.side * halfW
    val castDx = (lighting.shadowCastXPerM * prop.height).coerceIn(-16f, 16f)
    val castDz = (lighting.shadowCastZPerM * prop.height).coerceIn(0.6f, 7f)

    // Base projected coordinates
    val fxIn = centerX + ((innerX - camX) / z) * focal
    val fyBase = horizonY - ((LIGHTING_FLOOR_Y - camY) / z) * focal
    val bxIn = centerX + ((innerX - camX) / zBack) * focal
    val byBase = horizonY - ((LIGHTING_FLOOR_Y - camY) / zBack) * focal

    // Tip projected coordinates along key-light ray
    val tipZFront = (z + castDz).coerceAtLeast(1.8f)
    val tipZBack = (zBack + castDz).coerceAtLeast(2.0f)
    val tipFx = centerX + ((innerX + castDx - camX) / tipZFront) * focal
    val tipFy = horizonY - ((LIGHTING_FLOOR_Y - camY) / tipZFront) * focal
    val tipBx = centerX + ((innerX + castDx - camX) / tipZBack) * focal
    val tipBy = horizonY - ((LIGHTING_FLOOR_Y - camY) / tipZBack) * focal

    // Cast ground ray shadow when the sun shines across the corridor
    if ((prop.side < 0 && castDx > 0f) || (prop.side > 0 && castDx < 0f)) {
        path.reset()
        path.moveTo(fxIn, fyBase)
        path.lineTo(tipFx, tipFy)
        path.lineTo(tipBx, tipBy)
        path.lineTo(bxIn, byBase)
        path.close()
        drawPath(path, lighting.shadowColor.copy(alpha = lighting.shadowColor.alpha * fade))
    }

    // Contact Ambient Occlusion skirt hugging building base seam
    val aoSpreadX = (prop.side * -1f) * max(6f, (focal / z) * 1.15f)
    path.reset()
    path.moveTo(fxIn, fyBase)
    path.lineTo(fxIn + aoSpreadX, fyBase + 2f)
    path.lineTo(bxIn + aoSpreadX * (z / zBack), byBase + 1f)
    path.lineTo(bxIn, byBase)
    path.close()
    drawPath(path, lighting.aoColor.copy(alpha = lighting.aoColor.alpha * fade * 0.85f))

    // Floor reflection streak (strong on wet Neon City asphalt & Snowy glacier ice!)
    if (lighting.reflectionStrength > 0.28f && z < 96f) {
        val reflColor = when (world) {
            WorldId.NEON_CITY -> if (prop.windowSeed % 2 == 0) Color(0xFF39F2FF) else Color(0xFFFF46C6)
            WorldId.SNOWY_MOUNTAINS -> Color(0xFFD8F2FF)
            WorldId.SPACE -> if (prop.windowSeed % 2 == 0) Color(0xFF69F0A6) else Color(0xFF8AF5FF)
            WorldId.ROADWAYS -> Color(0xFFFFE6A8)
            else -> SunbeamGold
        }
        val refW = abs(centerX + ((outerX - camX) / z) * focal - fxIn).coerceIn(8f, 180f)
        val refH = (refW * 0.55f).coerceIn(10f, 130f)
        val refAlpha = lighting.reflectionStrength * fade * 0.28f
        val startX = min(fxIn, centerX + ((outerX - camX) / z) * focal)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(reflColor.copy(alpha = refAlpha), Color.Transparent),
                startY = fyBase,
                endY = fyBase + refH,
            ),
            topLeft = Offset(startX, fyBase),
            size = Size(refW, refH),
        )
    }

    // Outer base AO anchor dot on close buildings
    if (!isCartoon && z < 55f) {
        drawLine(
            color = lighting.aoColor.copy(alpha = fade * 0.7f),
            start = Offset(fxIn, fyBase),
            end = Offset(centerX + ((outerX - camX) / z) * focal, fyBase),
            strokeWidth = (focal / z * 0.22f).coerceIn(2f, 10f),
            cap = StrokeCap.Round,
        )
    }
}

/**
 * Draws the player drone's ray-projected directional shadow + tight contact AO core
 * + live colored thruster reflection glow onto the ground plane below it.
 */
internal fun DrawScope.drawPlayerDroneLighting(
    player: PlayerState,
    activeSkin: DroneSkin,
    lighting: WorldLighting,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
    isCartoon: Boolean,
) {
    val z = player.droneZ.coerceAtLeast(2f)
    val heightAboveFloor = (player.droneY - LIGHTING_FLOOR_Y).coerceIn(0.6f, 10f)
    val scale = focal / z

    // 1. Live thruster / energy reflection on the floor directly beneath the drone
    val underX = centerX + ((player.droneX - camX) / z) * focal
    val underY = horizonY - ((LIGHTING_FLOOR_Y - camY) / z) * focal
    val reflAlpha = (lighting.reflectionStrength * (0.42f + player.boostBlend * 0.35f) *
        (1f - (heightAboveFloor - 1f) * 0.06f)).coerceIn(0.06f, 0.45f)
    val reflColor = lerp(activeSkin.laserColor, SunbeamGold, player.boostBlend * 0.75f)
    val refRx = scale * (2.4f + player.boostBlend * 1.1f)
    val refRy = scale * (0.58f + player.boostBlend * 0.24f)
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(reflColor.copy(alpha = reflAlpha), Color.Transparent),
            center = Offset(underX, underY),
            radius = refRx,
        ),
        topLeft = Offset(underX - refRx, underY - refRy),
        size = Size(refRx * 2f, refRy * 2f),
    )

    // 2. Ray-projected cast shadow shifted along the world key-light vector
    val castX = player.droneX + lighting.shadowCastXPerM * heightAboveFloor * 0.62f
    val castZ = (player.droneZ + lighting.shadowCastZPerM * heightAboveFloor * 0.45f).coerceAtLeast(2.2f)
    val shX = centerX + ((castX - camX) / castZ) * focal
    val shY = horizonY - ((LIGHTING_FLOOR_Y - camY) / castZ) * focal
    val sizeFactor = (1.28f - heightAboveFloor * 0.072f).coerceIn(0.50f, 1.18f)
    val rx = scale * 2.15f * sizeFactor
    val ry = scale * 0.44f * sizeFactor

    // Soft outer penumbra
    drawOval(
        color = lighting.shadowColor.copy(alpha = lighting.shadowColor.alpha * 0.72f),
        topLeft = Offset(shX - rx * 1.18f, shY - ry * 1.25f),
        size = Size(rx * 2.36f, ry * 2.5f),
    )
    // Sharp inner ray-cast shadow core
    drawOval(
        color = (if (isCartoon) InkEspresso else Color.Black).copy(
            alpha = (0.38f - heightAboveFloor * 0.022f).coerceIn(0.14f, 0.34f),
        ),
        topLeft = Offset(shX - rx * 0.85f, shY - ry * 0.85f),
        size = Size(rx * 1.7f, ry * 1.7f),
    )

    // 3. Soft contact AO directly beneath drone footprint
    val aoRx = rx * 0.62f
    val aoRy = ry * 0.56f
    drawOval(
        color = lighting.aoColor.copy(alpha = (0.26f - heightAboveFloor * 0.018f).coerceIn(0.05f, 0.22f)),
        topLeft = Offset(underX - aoRx, underY - aoRy),
        size = Size(aoRx * 2f, aoRy * 2f),
    )
}

/**
 * Ray-projected shadow + contact AO core for enemy drones.
 */
internal fun DrawScope.drawEnemyRayShadow(
    drone: EnemyUnit,
    lighting: WorldLighting,
    centerX: Float,
    horizonY: Float,
    focal: Float,
    camX: Float,
    camY: Float,
) {
    if (drone.z <= 2f || drone.z >= 105f) return
    val heightAboveFloor = (drone.y - LIGHTING_FLOOR_Y).coerceIn(0.5f, 12f)
    val fade = (1f - (drone.z / 98f).coerceIn(0f, 1f))
    val castX = drone.x + lighting.shadowCastXPerM * heightAboveFloor * 0.55f
    val castZ = (drone.z + lighting.shadowCastZPerM * heightAboveFloor * 0.35f).coerceAtLeast(2.2f)
    val shX = centerX + ((castX - camX) / castZ) * focal
    val shY = horizonY - ((LIGHTING_FLOOR_Y - camY) / castZ) * focal
    val scale = focal / castZ
    val rx = scale * drone.radius * 1.05f
    val ry = scale * drone.radius * 0.24f

    drawOval(
        color = lighting.shadowColor.copy(alpha = lighting.shadowColor.alpha * fade),
        topLeft = Offset(shX - rx, shY - ry),
        size = Size(rx * 2f, ry * 2f),
    )
    drawOval(
        color = lighting.aoColor.copy(alpha = lighting.aoColor.alpha * fade * 0.65f),
        topLeft = Offset(shX - rx * 0.55f, shY - ry * 0.55f),
        size = Size(rx * 1.1f, ry * 1.1f),
    )
}
