package com.example.game.engine

import com.example.game.assets.WorldId
import com.example.game.model.CameraMode
import com.example.game.model.PlayerState
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Fixed-timestep simulated quadcopter flight physics:
 * gravity, aerodynamic lift, quadratic drag, inertia, pitch/roll/yaw coupling,
 * wind gusts & turbulence, rotor RPM spooling, and takeoff/landing ground contact.
 */
class FlightPhysicsEngine {

    private var accumulator = 0f

    fun reset() {
        accumulator = 0f
    }

    /**
     * Advances flight physics in deterministic fixed substeps (120 Hz) for rock-solid feel
     * across 60Hz / 90Hz / 120Hz Android screens.
     */
    fun step(
        dt: Float,
        player: PlayerState,
        world: WorldId,
        forwardSpeed: Float,
        agilityScale: Float,
        isFreeFlight: Boolean,
        cameraMode: CameraMode,
    ) {
        val safeDt = dt.coerceIn(0f, 0.05f)
        accumulator += safeDt
        var steps = 0
        while (accumulator >= FIXED_DT && steps < MAX_SUBSTEPS) {
            integrateSubstep(FIXED_DT, player, world, forwardSpeed, agilityScale, isFreeFlight, cameraMode)
            accumulator -= FIXED_DT
            steps++
        }
        // Prevent spiral-of-death lag if a frame stalls
        if (steps >= MAX_SUBSTEPS) {
            accumulator = 0f
        }
    }

    private fun integrateSubstep(
        dt: Float,
        player: PlayerState,
        world: WorldId,
        forwardSpeed: Float,
        agilityScale: Float,
        isFreeFlight: Boolean,
        cameraMode: CameraMode,
    ) {
        val prevAimX = player.aimX
        val smoothRate = if (player.isBoosting) 20f else 15f
        val smooth = 1f - exp(-smoothRate * dt)
        player.aimX += (player.targetAimX - player.aimX) * smooth
        player.aimY += (player.targetAimY - player.aimY) * smooth
        player.aimVx = (player.aimX - prevAimX) / max(dt, 0.001f)

        // Atmospheric wind & turbulence tuned per world
        player.turbulencePhase += dt * (when (world) {
            WorldId.SPACE -> 0.35f
            WorldId.SNOWY_MOUNTAINS -> 1.85f
            WorldId.DESERT_CANYON -> 1.25f
            WorldId.ROADWAYS -> 1.05f
            WorldId.NEON_CITY -> 0.90f
        })
        val windStrength = when (world) {
            WorldId.SPACE -> 0.0f
            WorldId.SNOWY_MOUNTAINS -> 2.1f
            WorldId.DESERT_CANYON -> 1.15f
            WorldId.ROADWAYS -> 0.95f
            WorldId.NEON_CITY -> 0.72f
        }
        player.windX = (sin(player.turbulencePhase * 0.7f) + 0.45f * sin(player.turbulencePhase * 2.1f)) * windStrength
        player.windY = (cos(player.turbulencePhase * 0.53f) * 0.55f) * windStrength * 0.6f

        // Smooth camera FPV <-> Chase transition
        val targetFpv = if (cameraMode == CameraMode.FPV) 1f else 0f
        player.cameraBlendFpv += (targetFpv - player.cameraBlendFpv) * (1f - exp(-9.5f * dt))

        // Hover wobble & altitude input
        player.hoverBobPhase += dt * (if (player.isBoosting) 6.5f else 3.4f)
        val bobAmp = if (player.isLanded) 0f else if (player.isBoosting) 0.12f else 0.09f
        val bobY = sin(player.hoverBobPhase) * bobAmp

        // Optional vertical altitude control (Right ALT ▲ / ▼ buttons)
        if (abs(player.altitudeInput) > 0.01f) {
            player.targetAimY = (player.targetAimY + player.altitudeInput * dt * 0.52f)
                .coerceIn(PlayerState.AIM_MIN_Y, PlayerState.AIM_MAX_Y)
        }

        val targetDroneX = (player.aimX * 13.8f).coerceIn(-PlayerState.DRONE_MAX_X, PlayerState.DRONE_MAX_X)
        val targetDroneY = (PlayerState.DRONE_BASE_Y + player.aimY * 9.2f + bobY)
            .coerceIn(PlayerState.DRONE_MIN_Y, PlayerState.DRONE_MAX_Y)

        // Check gentle takeoff / landing state in Free Flight near terrain deck
        if (isFreeFlight && player.droneY <= LANDING_Y + 0.08f && player.altitudeInput <= 0f && player.targetAimY <= PlayerState.AIM_MIN_Y + 0.04f) {
            player.isLanded = true
            player.landedTimer += dt
            player.droneY = LANDING_Y
            player.droneVy = 0f
            player.droneVx *= (1f - exp(-10f * dt))
            player.rotorRpm += (0.28f - player.rotorRpm) * (1f - exp(-5.0f * dt))
            player.liftForce = 2.4f
        } else {
            if (player.isLanded && (player.altitudeInput > 0.05f || player.targetAimY > PlayerState.AIM_MIN_Y + 0.06f || player.isBoosting)) {
                player.isLanded = false
                player.landedTimer = 0f
                player.droneVy = 2.8f // crisp liftoff impulse
            }
            val stiffness = (if (player.isBoosting) 44f else 34f) * agilityScale
            val damping = if (player.isBoosting) 7.8f else 6.8f

            // Gravity + Lift balance + quadratic aerodynamic drag + gentle wind gust
            val speedMag = hypot(player.droneVx, player.droneVy)
            val aeroDragX = -player.droneVx * speedMag * DRAG_COEFF
            val aeroDragY = -player.droneVy * speedMag * DRAG_COEFF
            val windInfluence = if (player.isBoosting) 0.12f else 0.28f

            val liftCommand = (targetDroneY - player.droneY) * stiffness + GRAVITY
            player.liftForce = liftCommand.coerceIn(0f, 34f)
            player.dragForce = hypot(aeroDragX, aeroDragY)

            val ax = (targetDroneX - player.droneX) * stiffness - player.droneVx * damping + aeroDragX + player.windX * windInfluence
            val ay = (player.liftForce - GRAVITY) - player.droneVy * damping + aeroDragY + player.windY * windInfluence

            player.droneVx += ax * dt
            player.droneVy += ay * dt
            player.droneX = (player.droneX + player.droneVx * dt).coerceIn(-PlayerState.DRONE_MAX_X, PlayerState.DRONE_MAX_X)
            val minY = if (isFreeFlight) LANDING_Y else PlayerState.DRONE_MIN_Y
            player.droneY = (player.droneY + player.droneVy * dt).coerceIn(minY, PlayerState.DRONE_MAX_Y)
            if (isFreeFlight && player.droneY <= LANDING_Y + 0.01f && player.droneVy < 0f) {
                player.droneVy = 0f
            }

            // Rotor RPM responds smoothly to lift effort, banking, and boost overdrive
            val desiredRpm = (0.78f + (player.liftForce / GRAVITY) * 0.16f + abs(player.droneBankRad) * 0.24f + player.boostBlend * 0.55f)
                .coerceIn(0.45f, 1.75f)
            player.rotorRpm += (desiredRpm - player.rotorRpm) * (1f - exp(-9.0f * dt))
        }

        // Longitudinal boost surge with inertia
        val targetDroneZ = PlayerState.DRONE_BASE_Z + player.boostBlend * (PlayerState.DRONE_BOOST_Z - PlayerState.DRONE_BASE_Z)
        val prevZ = player.droneZ
        player.droneZ += (targetDroneZ - player.droneZ) * (1f - exp(-7.5f * dt))
        player.droneVz = (player.droneZ - prevZ) / dt

        // Expressive roll (bank), pitch, and yaw coupling into lateral velocity
        val desiredDroneBank = if (player.isLanded) 0f else (-player.droneVx * 0.052f - player.aimX * 0.22f).coerceIn(-0.66f, 0.66f)
        player.droneBankRad += (desiredDroneBank - player.droneBankRad) * (1f - exp(-9.5f * dt))
        val desiredPitch = if (player.isLanded) 0f else (player.droneVy * 0.038f - player.boostBlend * 0.14f).coerceIn(-0.30f, 0.30f)
        player.pitchTorque = desiredPitch - player.dronePitchRad
        player.dronePitchRad += player.pitchTorque * (1f - exp(-8.0f * dt))
        val desiredYaw = if (player.isLanded) 0f else (player.droneVx * 0.028f + player.aimX * 0.16f).coerceIn(-0.42f, 0.42f)
        player.yawRad += (desiredYaw - player.yawRad) * (1f - exp(-7.5f * dt))

        // Delayed 3rd-person chase camera with smooth lag
        val camLagX = 1f - exp(-4.1f * dt)
        val camLagY = 1f - exp(-4.5f * dt)
        player.camX += (player.droneX * 0.62f - player.camX) * camLagX
        val desiredCamY = (player.droneY + PlayerState.CHASE_CAM_HEIGHT_OFFSET - player.boostBlend * 0.28f)
        player.camY += (desiredCamY - player.camY) * camLagY

        // Subtle horizon roll follows drone bank without discomfort
        val desiredCamBank = (player.droneBankRad * 0.26f).coerceIn(-0.18f, 0.18f)
        player.bankAngleRad += (desiredCamBank - player.bankAngleRad) * (1f - exp(-6.0f * dt))

        // Real-world telemetry for tactical HUD
        player.altitudeMeters = ((player.droneY - TERRAIN_DECK_Y) * 6.5f).coerceAtLeast(0f)
        val totalSpeedUnits = hypot(forwardSpeed + player.droneVz * 0.5f, hypot(player.droneVx, player.droneVy))
        player.groundSpeedKmh = totalSpeedUnits * 3.1f
        player.throttleInput = if (player.isLanded) 0.08f else (0.52f + player.boostBlend * 0.48f + (player.altitudeInput * 0.18f)).coerceIn(0f, 1f)
    }

    companion object {
        const val FIXED_DT = 1f / 120f
        const val MAX_SUBSTEPS = 6
        const val GRAVITY = 9.81f
        const val DRAG_COEFF = 0.028f
        const val TERRAIN_DECK_Y = -4.2f
        const val LANDING_Y = -3.45f
    }
}
