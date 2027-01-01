package com.example.game.render3d

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.assets.DesertCanyonPalette
import com.example.game.assets.DroneSkin
import com.example.game.assets.WorldId
import com.example.game.engine.GameEngine
import com.example.game.model.CritterKind
import com.example.game.model.EnemyKind
import com.example.game.model.GraphicsQuality
import com.example.game.model.ParticleKind
import com.example.game.model.PowerUpKind
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

/**
 * Hardware-accelerated OpenGL ES 3D renderer for Skyline Raider.
 * Renders dynamic day/night sky dome, procedural textured terrain, contact shadows,
 * skyscrapers/mesas/peaks/bridges/space landmarks, detailed 3D quadcopters with 4 spinning
 * rotors, enemy drones, multi-part bosses with weak spots, checkpoint gates, power-ups,
 * thruster ribbons, lasers, shockwaves, and smooth Chase <-> FPV camera transitions.
 */
class SkylineGlRenderer(
    private val engine: GameEngine,
    private val skinProvider: () -> DroneSkin,
    private val qualityProvider: () -> GraphicsQuality,
    private val fogEnabledProvider: () -> Boolean,
    private val onStepFrame: (dtSec: Float, nowNanos: Long) -> Unit,
    private val onLockScreenPos: (nx: Float, ny: Float, locked: Boolean) -> Unit,
    private val onRenderFallback: () -> Unit,
) : GLSurfaceView.Renderer {

    private var pbr: Shaders3D.PbrProgram? = null
    private var sky: Shaders3D.SkyProgram? = null
    private var fx: Shaders3D.FxProgram? = null
    private val meshes = SceneMeshes()

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val droneMatrix = FloatArray(16)
    private val entityMatrix = FloatArray(16)
    private val tmpMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private val projVec = FloatArray(4)
    private val worldVec = FloatArray(4)

    private var lastFrameNanos = 0L
    private var rotorAngleDeg = 0f
    private var totalTimeSec = 0f
    private var glReady = false
    private var viewportW = 1920
    private var viewportH = 1080

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        pbr = Shaders3D.compilePbr()
        sky = Shaders3D.compileSky()
        fx = Shaders3D.compileFx()
        if (pbr == null || sky == null || fx == null) {
            glReady = false
            onRenderFallback()
            return
        }
        meshes.uploadAll()
        lastFrameNanos = System.nanoTime()
        glReady = true
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewportW = width.coerceAtLeast(1)
        viewportH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewportW, viewportH)
    }

    override fun onDrawFrame(gl: GL10?) {
        if (!glReady) return
        val pbrProg = pbr ?: return
        val skyProg = sky ?: return

        val now = System.nanoTime()
        val dt = if (lastFrameNanos == 0L) 1f / 60f else ((now - lastFrameNanos) * 1e-9f).coerceIn(0f, 0.05f)
        lastFrameNanos = now
        totalTimeSec += dt

        // Advance simulation synchronized with the GL render loop
        onStepFrame(dt, now)

        val player = engine.player
        val world = engine.levelConfig.world
        val palette = DesertCanyonPalette.paletteFor(world)
        val quality = qualityProvider()
        val skin = skinProvider()
        val fogOn = fogEnabledProvider()
        val tod = engine.todPhase
        val nightBlend = when (world) {
            WorldId.NEON_CITY -> 0.85f
            WorldId.SPACE -> 1.0f
            else -> (sin((tod - 0.5f) * PI).toFloat() * 0.5f + 0.5f).let { 1f - it }.coerceIn(0f, 0.82f)
        }

        // Advance animated rotors proportional to physical rotor RPM
        if (!engine.isPaused) {
            rotorAngleDeg = (rotorAngleDeg + dt * 1550f * player.rotorRpm) % 360f
        }

        GLES20.glClearColor(palette.fogColor.red, palette.fogColor.green, palette.fogColor.blue, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Dynamic Day/Night Atmospheric Sky Dome
        val sunElev = (0.48f + sin(tod * PI * 2f).toFloat() * 0.34f).coerceIn(0.32f, 0.90f)
        val sunScreenX = (0.5f - player.camX * 0.012f + cos(tod * PI * 2f).toFloat() * 0.14f).coerceIn(0.15f, 0.85f)
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(skyProg.handle)
        GLES20.glUniform3f(skyProg.uSkyTop, palette.skyTop.red * (1f - nightBlend * 0.4f), palette.skyTop.green * (1f - nightBlend * 0.4f), palette.skyTop.blue * (1f - nightBlend * 0.2f))
        GLES20.glUniform3f(skyProg.uSkyMid, palette.skyMid.red * (1f - nightBlend * 0.3f), palette.skyMid.green * (1f - nightBlend * 0.3f), palette.skyMid.blue * (1f - nightBlend * 0.2f))
        GLES20.glUniform3f(skyProg.uSkyHorizon, palette.skyHorizon.red, palette.skyHorizon.green, palette.skyHorizon.blue)
        GLES20.glUniform3f(skyProg.uSunColor, palette.sunGlowCore.red, palette.sunGlowCore.green, palette.sunGlowCore.blue)
        GLES20.glUniform2f(skyProg.uSunScreenPos, sunScreenX, sunElev)
        GLES20.glUniform1f(skyProg.uTime, totalTimeSec)
        GLES20.glUniform1f(skyProg.uCamYaw, player.yawRad * 0.4f + player.camX * 0.02f)
        GLES20.glUniform1i(skyProg.uWorldId, world.index)
        GLES20.glUniform1f(skyProg.uNightBlend, nightBlend)
        meshes.skyQuad.draw(skyProg.aPosition, -1, skyProg.aTexCoord)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)

        // 2. Smooth 3D Camera (3rd-Person Chase <-> 1st-Person Cockpit FPV)
        val aspect = viewportW.toFloat() / viewportH.toFloat()
        val fovDeg = (58f + player.boostBlend * 14f + player.cameraBlendFpv * 10f).coerceIn(50f, 82f)
        Matrix.perspectiveM(projMatrix, 0, fovDeg, aspect, 0.25f, quality.drawDistance + 45f)

        val fpv = player.cameraBlendFpv
        val shakeX = engine.shakeOffsetX * 0.012f
        val shakeY = engine.shakeOffsetY * 0.012f

        val chaseX = player.camX + shakeX
        val chaseY = player.camY + shakeY
        val chaseZ = -0.2f
        val chaseTargetX = player.droneX * 0.72f + player.aimX * 4.2f
        val chaseTargetY = player.droneY * 0.86f + player.aimY * 3.0f
        val chaseTargetZ = player.droneZ + 28f

        val fpvX = player.droneX + shakeX * 0.5f
        val fpvY = player.droneY + 0.28f + shakeY * 0.5f
        val fpvZ = player.droneZ + 0.78f
        val fpvTargetX = player.droneX + player.aimX * 14f + sin(player.yawRad) * 8f
        val fpvTargetY = player.droneY + player.aimY * 10f + sin(player.dronePitchRad) * 8f
        val fpvTargetZ = player.droneZ + 32f

        val camX = chaseX + (fpvX - chaseX) * fpv
        val camY = chaseY + (fpvY - chaseY) * fpv
        val camZ = chaseZ + (fpvZ - chaseZ) * fpv
        val lookX = chaseTargetX + (fpvTargetX - chaseTargetX) * fpv
        val lookY = chaseTargetY + (fpvTargetY - chaseTargetY) * fpv
        val lookZ = chaseTargetZ + (fpvTargetZ - chaseTargetZ) * fpv

        val camRollRad = player.bankAngleRad * (1f - fpv * 0.3f) + player.droneBankRad * fpv * 0.5f
        val upX = sin(camRollRad)
        val upY = cos(camRollRad)
        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, upX, upY, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // Update 3D -> screen lock indicator projection
        val lockedId = player.lockedEnemyId
        if (lockedId != null) {
            val target = engine.enemies.firstOrNull { it.id == lockedId }
            if (target != null) {
                worldVec[0] = target.x; worldVec[1] = target.y; worldVec[2] = target.z; worldVec[3] = 1f
                Matrix.multiplyMV(projVec, 0, vpMatrix, 0, worldVec, 0)
                if (projVec[3] > 0.1f) {
                    val nx = (projVec[0] / projVec[3]) * 0.5f + 0.5f
                    val ny = 0.5f - (projVec[1] / projVec[3]) * 0.5f
                    onLockScreenPos(nx, ny, true)
                } else onLockScreenPos(0.5f, 0.5f, false)
            } else onLockScreenPos(0.5f, 0.5f, false)
        } else onLockScreenPos(0.5f, 0.5f, false)

        // Bind PBR lighting uniforms once per frame
        GLES20.glUseProgram(pbrProg.handle)
        GLES20.glUniform3f(pbrProg.uCamPos, camX, camY, camZ)
        GLES20.glUniform3f(pbrProg.uSunDir, (sunScreenX - 0.5f) * 2.2f, 0.88f, -0.45f)
        GLES20.glUniform3f(pbrProg.uSunColor, palette.sunGlowCore.red * 1.15f, palette.sunGlowCore.green * 1.08f, palette.sunGlowCore.blue)
        val ambScale = 1f - nightBlend * 0.35f
        GLES20.glUniform3f(pbrProg.uSkyAmbient, palette.skyMid.red * 0.72f * ambScale + 0.16f, palette.skyMid.green * 0.72f * ambScale + 0.16f, palette.skyMid.blue * 0.82f * ambScale + 0.22f)
        GLES20.glUniform3f(pbrProg.uGroundAmbient, palette.groundNear.red * 0.62f + 0.08f, palette.groundNear.green * 0.62f + 0.08f, palette.groundNear.blue * 0.62f + 0.08f)
        GLES20.glUniform3f(pbrProg.uFogColor, palette.fogColor.red, palette.fogColor.green, palette.fogColor.blue)
        val fogDensity = if (fogOn) (if (quality == GraphicsQuality.LOW) 0.0115f else 0.0085f) else 0.001f
        GLES20.glUniform1f(pbrProg.uFogDensity, fogDensity)
        GLES20.glUniform1f(pbrProg.uTime, totalTimeSec)
        GLES20.glUniform1f(pbrProg.uScrollZ, engine.worldScrollDistance)
        GLES20.glUniform1i(pbrProg.uWorldId, world.index)

        // 3. Procedural 3D Terrain / Highway / Orbital Deck
        Matrix.setIdentityM(entityMatrix, 0)
        DroneMeshDrawer.drawPart(
            pbrProg, meshes.ground, vpMatrix, entityMatrix, tmpMat, mvpMat,
            0f, -4.25f, quality.drawDistance * 0.5f, 0f, 0f, 0f, 220f, 1f, quality.drawDistance + 40f,
            palette.groundFar.red, palette.groundFar.green, palette.groundFar.blue,
            palette.accentColor.red, palette.accentColor.green, palette.accentColor.blue,
            metallic = 0.25f, roughness = 0.72f, emissive = 0.02f, hitFlash = 0f, alpha = 1f, surfaceMode = 2,
        )

        // 4. 3D Buildings, Mesas, Alpine Peaks, Landmarks
        val maxProps = quality.propLimit
        var drawnProps = 0
        for (i in 0 until engine.canyonProps.size) {
            if (drawnProps >= maxProps) break
            val prop = engine.canyonProps[i]
            if (prop.z < -8f || prop.z > quality.drawDistance) continue
            drawnProps++
            val pShade = (0.72f + prop.shadeBias * 0.45f).coerceIn(0.6f, 1.25f)
            val useCone = world == WorldId.SNOWY_MOUNTAINS && prop.variant % 3 == 0
            val mesh = if (useCone) meshes.cone else meshes.box
            Matrix.setIdentityM(entityMatrix, 0)
            DroneMeshDrawer.drawPart(
                pbrProg, mesh, vpMatrix, entityMatrix, tmpMat, mvpMat,
                prop.x, prop.yBase + prop.height * 0.5f, prop.z, 0f, if (prop.variant % 4 == 0) 8f else 0f, 0f,
                prop.width, prop.height, prop.depth,
                palette.propMid.red * pShade, palette.propMid.green * pShade, palette.propMid.blue * pShade,
                palette.propRim.red, palette.propRim.green, palette.propRim.blue,
                metallic = if (world == WorldId.NEON_CITY) 0.55f else 0.12f,
                roughness = if (world == WorldId.SNOWY_MOUNTAINS) 0.35f else 0.75f,
                emissive = if (world == WorldId.NEON_CITY) 0.08f else 0f,
                hitFlash = 0f, alpha = 1f, surfaceMode = 1,
            )
            // Rooftop spire / antenna detail on tall urban towers
            if (world == WorldId.NEON_CITY || world == WorldId.ROADWAYS) {
                if (prop.rooftopDetail % 2 == 1 && quality != GraphicsQuality.LOW) {
                    DroneMeshDrawer.drawPart(
                        pbrProg, meshes.cylinder, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        prop.x, prop.yBase + prop.height + 2.4f, prop.z, 0f, 0f, 0f, 0.35f, 4.8f, 0.35f,
                        palette.propRim.red, palette.propRim.green, palette.propRim.blue,
                        palette.accentColor.red, palette.accentColor.green, palette.accentColor.blue,
                        metallic = 0.8f, roughness = 0.25f, emissive = 0.75f, hitFlash = 0f, alpha = 1f, surfaceMode = 0,
                    )
                }
            }
        }

        // 5. Moving Obstacles / Traffic / Barriers / Asteroids
        for (i in 0 until engine.obstacles.size) {
            val ob = engine.obstacles[i]
            if (ob.z < -6f || ob.z > quality.drawDistance) continue
            Matrix.setIdentityM(entityMatrix, 0)
            DroneMeshDrawer.drawPart(
                pbrProg, meshes.box, vpMatrix, entityMatrix, tmpMat, mvpMat,
                ob.x, ob.y, ob.z, 0f, 0f, 0f, ob.halfWidth * 2f, ob.halfHeight * 2f, ob.halfDepth * 2f,
                palette.obstacleBody.red, palette.obstacleBody.green, palette.obstacleBody.blue,
                palette.obstacleWarning.red, palette.obstacleWarning.green, palette.obstacleWarning.blue,
                metallic = 0.72f, roughness = 0.28f, emissive = 0.15f, hitFlash = 0f, alpha = 1f, surfaceMode = 0,
            )
            // Glowing warning strip
            DroneMeshDrawer.drawPart(
                pbrProg, meshes.box, vpMatrix, entityMatrix, tmpMat, mvpMat,
                ob.x, ob.y, ob.z - ob.halfDepth - 0.05f, 0f, 0f, 0f,
                ob.halfWidth * 1.9f, ob.halfHeight * 0.26f, 0.14f,
                palette.obstacleWarning.red, palette.obstacleWarning.green, palette.obstacleWarning.blue,
                1f, 1f, 1f, metallic = 0.2f, roughness = 0.2f, emissive = 1.4f, hitFlash = 0f, alpha = 1f, surfaceMode = 0,
            )
        }

        // 6. Background Critters (Cars, UFOs, Planets, Asteroids, Glaciers)
        for (i in 0 until engine.critterPool.size) {
            val c = engine.critterPool[i]
            if (!c.active || c.z < -6f || c.z > quality.drawDistance) continue
            Matrix.setIdentityM(entityMatrix, 0)
            val mesh = when (c.kind) {
                CritterKind.PLANET, CritterKind.ASTEROID -> meshes.sphere
                CritterKind.UFO -> meshes.cylinder
                CritterKind.GLACIER -> meshes.cone
                else -> meshes.box
            }
            val cr = when (c.kind) {
                CritterKind.CAR, CritterKind.BUS, CritterKind.TRUCK -> 0.88f
                CritterKind.UFO -> 0.45f
                CritterKind.PLANET -> 0.56f
                else -> palette.propSunlit.red
            }
            val cg = when (c.kind) {
                CritterKind.CAR -> 0.28f
                CritterKind.BUS -> 0.72f
                CritterKind.UFO -> 0.96f
                CritterKind.PLANET -> 0.42f
                else -> palette.propSunlit.green
            }
            val cb = when (c.kind) {
                CritterKind.CAR -> 0.24f
                CritterKind.TRUCK -> 0.85f
                CritterKind.UFO -> 0.76f
                CritterKind.PLANET -> 0.92f
                else -> palette.propSunlit.blue
            }
            val sc = c.scale.coerceIn(0.6f, 4.0f)
            DroneMeshDrawer.drawPart(
                pbrProg, mesh, vpMatrix, entityMatrix, tmpMat, mvpMat,
                c.x, c.y + sc * 0.4f, c.z, 0f, c.phase * 15f, 0f,
                sc * 1.1f, if (c.kind == CritterKind.UFO) sc * 0.35f else sc * 0.9f, sc * 1.4f,
                cr, cg, cb, palette.accentColor.red, palette.accentColor.green, palette.accentColor.blue,
                metallic = 0.45f, roughness = 0.42f, emissive = if (c.kind == CritterKind.UFO) 0.55f else 0f,
                hitFlash = 0f, alpha = 1f, surfaceMode = 0,
            )
        }

        // 7. Player 3D Quadcopter (hidden when fully blended into FPV Cockpit view)
        if (fpv < 0.72f) {
            // Soft contact ground shadow directly beneath drone
            GLES20.glDepthMask(false)
            val shadowScale = (3.4f - (player.droneY + 4.2f) * 0.16f).coerceIn(1.3f, 3.6f)
            Matrix.setIdentityM(entityMatrix, 0)
            DroneMeshDrawer.drawPart(
                pbrProg, meshes.ground, vpMatrix, entityMatrix, tmpMat, mvpMat,
                player.droneX, -4.18f, player.droneZ, 0f, 0f, 0f, shadowScale, 1f, shadowScale * 1.15f,
                0f, 0f, 0f, 0f, 0f, 0f, 0f, 1f, 0f, 0f, 0.42f, surfaceMode = 4,
            )
            GLES20.glDepthMask(true)

            Matrix.setIdentityM(droneMatrix, 0)
            Matrix.translateM(droneMatrix, 0, player.droneX, player.droneY, player.droneZ)
            Matrix.rotateM(droneMatrix, 0, Math.toDegrees(player.yawRad.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.rotateM(droneMatrix, 0, Math.toDegrees(player.dronePitchRad.toDouble()).toFloat(), 1f, 0f, 0f)
            Matrix.rotateM(droneMatrix, 0, Math.toDegrees((player.droneBankRad + player.rollSpinRad).toDouble()).toFloat(), 0f, 0f, 1f)
            val scaleDrone = 1.28f
            Matrix.scaleM(droneMatrix, 0, scaleDrone, scaleDrone, scaleDrone)

            DroneMeshDrawer.drawQuadcopter(
                pbr = pbrProg,
                meshes = meshes,
                vpMatrix = vpMatrix,
                droneMatrix = droneMatrix,
                tmpMat = tmpMat,
                mvpMat = mvpMat,
                skin = skin,
                rotorAngleDeg = rotorAngleDeg,
                boostBlend = player.boostBlend,
                timeSec = totalTimeSec,
                hitFlash = player.damageFlash * 0.7f,
            )

            // Active Shield translucent dome
            if (player.shieldTimer > 0f) {
                GLES20.glDepthMask(false)
                DroneMeshDrawer.drawPart(
                    pbrProg, meshes.sphere, vpMatrix, droneMatrix, tmpMat, mvpMat,
                    0f, 0f, 0f, 0f, totalTimeSec * 45f, 0f, 2.5f, 1.55f, 2.6f,
                    0.26f, 0.90f, 1.0f, 0.8f, 1f, 1f,
                    metallic = 0.2f, roughness = 0.1f, emissive = 0.9f, hitFlash = 0f, alpha = 0.24f, surfaceMode = 0,
                )
                GLES20.glDepthMask(true)
            }
        }

        // 8. Enemy 3D Drones, Turrets, Interceptors & Colossal Multi-Part Bosses
        for (i in 0 until engine.enemies.size) {
            val e = engine.enemies[i]
            if (e.z < -6f || e.z > quality.drawDistance) continue
            Matrix.setIdentityM(entityMatrix, 0)
            Matrix.translateM(entityMatrix, 0, e.x, e.y, e.z)
            Matrix.rotateM(entityMatrix, 0, 180f, 0f, 1f, 0f) // face toward player
            Matrix.rotateM(entityMatrix, 0, Math.toDegrees(e.bankRad.toDouble()).toFloat(), 0f, 0f, 1f)

            when (e.kind) {
                EnemyKind.SCOUT -> {
                    val sc = 1.08f
                    Matrix.scaleM(entityMatrix, 0, sc, sc, sc)
                    DroneMeshDrawer.drawPart(pbrProg, meshes.fuselage, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0f, 0f, 0f, 0f, 0f, 1.1f, 1.0f, 1.0f,
                        0.22f, 0.22f, 0.27f, 1f, 0.34f, 0.32f, 0.78f, 0.28f, 0.08f, e.hitFlash, 1f, 0)
                    DroneMeshDrawer.drawPart(pbrProg, meshes.wingDelta, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0f, 0f, 0f, 0f, 0f, 1.05f, 1.0f, 1.0f,
                        0.82f, 0.24f, 0.26f, 1f, 0.45f, 0.35f, 0.6f, 0.32f, 0.14f, e.hitFlash, 1f, 0)
                    // Glowing sensor eye
                    DroneMeshDrawer.drawPart(pbrProg, meshes.sphere, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0.04f, 0.56f, 0f, 0f, 0f, 0.28f, 0.24f, 0.22f,
                        1f, 0.36f + e.telegraphCharge * 0.6f, 0.24f, 1f, 1f, 0.6f, 0.2f, 0.1f, 1.4f + e.telegraphCharge * 1.4f, 0f, 1f, 0)
                }
                EnemyKind.INTERCEPTOR -> {
                    val sc = 1.25f
                    Matrix.scaleM(entityMatrix, 0, sc, sc, sc)
                    DroneMeshDrawer.drawPart(pbrProg, meshes.fuselage, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0f, 0f, 0f, 0f, 0f, 1.25f, 0.9f, 1.35f,
                        0.32f, 0.12f, 0.18f, 1f, 0.72f, 0.22f, 0.84f, 0.22f, 0.12f, e.hitFlash, 1f, 0)
                    DroneMeshDrawer.drawPart(pbrProg, meshes.wingDart, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0.04f, -0.05f, 0f, 0f, 0f, 1.18f, 1.0f, 1.05f,
                        0.68f, 0.18f, 0.26f, 1f, 0.75f, 0.25f, 0.74f, 0.26f, 0.16f, e.hitFlash, 1f, 0)
                }
                EnemyKind.TURRET -> {
                    DroneMeshDrawer.drawPart(pbrProg, meshes.cylinder, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, -0.2f, 0f, 0f, totalTimeSec * 30f, 0f, 2.2f, 1.35f, 2.2f,
                        0.30f, 0.26f, 0.25f, 1f, 0.56f, 0.22f, 0.82f, 0.35f, 0.08f, e.hitFlash, 1f, 0)
                    DroneMeshDrawer.drawPart(pbrProg, meshes.sphere, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0.45f, 0f, 0f, 0f, 0f, 1.5f, 1.2f, 1.5f,
                        0.38f, 0.32f, 0.30f, 1f, 0.38f, 0.24f, 0.86f, 0.25f, 0.1f, e.hitFlash, 1f, 0)
                    DroneMeshDrawer.drawPart(pbrProg, meshes.cylinder, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0.38f, 1.0f, 90f, 0f, 0f, 0.42f, 1.45f, 0.42f,
                        1f, 0.4f + e.telegraphCharge * 0.5f, 0.25f, 1f, 1f, 0.5f, 0.7f, 0.2f, 0.5f + e.telegraphCharge * 1.4f, 0f, 1f, 0)
                }
                EnemyKind.MINI_BOSS -> {
                    val bHull = palette.bossHull
                    val bArmor = palette.bossArmor
                    val bTrim = palette.bossTrim
                    val bCore = palette.bossCore
                    // Central Dreadnought citadel body
                    DroneMeshDrawer.drawPart(pbrProg, meshes.box, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0f, 0f, 0f, 0f, 0f, 5.2f, 3.2f, 3.8f,
                        bHull.red, bHull.green, bHull.blue, bTrim.red, bTrim.green, bTrim.blue,
                        0.88f, 0.22f, 0.08f, e.hitFlash, 1f, 0)
                    // Armored sweeping shoulder wings + twin cannon pods
                    for (side in -1..1 step 2) {
                        DroneMeshDrawer.drawPart(pbrProg, meshes.box, vpMatrix, entityMatrix, tmpMat, mvpMat,
                            side * 4.4f, 0.4f, -0.2f, 0f, side * -12f, side * -14f, 4.4f, 1.15f, 2.8f,
                            bArmor.red, bArmor.green, bArmor.blue, bTrim.red, bTrim.green, bTrim.blue,
                            0.85f, 0.24f, 0.14f, e.hitFlash, 1f, 0)
                        DroneMeshDrawer.drawPart(pbrProg, meshes.cylinder, vpMatrix, entityMatrix, tmpMat, mvpMat,
                            side * 5.6f, -0.45f, 1.1f, 90f, 0f, 0f, 1.05f, 2.8f, 1.05f,
                            bTrim.red, bTrim.green, bTrim.blue, bCore.red, bCore.green, bCore.blue,
                            0.8f, 0.2f, 0.45f, e.hitFlash, 1f, 0)
                    }
                    // Rotating holographic energy ring around Dreadnought
                    DroneMeshDrawer.drawPart(pbrProg, meshes.torus, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        0f, 0f, 0.2f, totalTimeSec * 40f, totalTimeSec * 65f, 0f, 9.6f, 9.6f, 9.6f,
                        bTrim.red, bTrim.green, bTrim.blue, bCore.red, bCore.green, bCore.blue,
                        0.3f, 0.15f, 1.35f, 0f, 0.72f, 0)
                    // Pulsing weak-spot CRIT core!
                    val pulse = 1.0f + sin(totalTimeSec * 12f) * 0.18f
                    DroneMeshDrawer.drawPart(pbrProg, meshes.sphere, vpMatrix, entityMatrix, tmpMat, mvpMat,
                        -e.weakSpotOffsetX, e.weakSpotOffsetY, 2.1f, 0f, 0f, 0f,
                        (if (e.weakSpotActive) 1.85f else 1.2f) * pulse,
                        (if (e.weakSpotActive) 1.85f else 1.2f) * pulse,
                        1.4f,
                        bCore.red, bCore.green, bCore.blue, 1f, 0.9f, 0.4f,
                        0.2f, 0.08f, if (e.weakSpotActive) 2.2f else 1.2f, 0f, 1f, 0)
                }
            }
        }

        // 9. Additive Glowing FX Pass: Projectiles, Power-Up Rings, Checkpoint Gates, EMP Shockwave, Particles
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)

        // Power-up collectible torus rings
        for (i in 0 until engine.powerUpPool.size) {
            val pu = engine.powerUpPool[i]
            if (!pu.active || pu.collected) continue
            val (pr, pg, pb) = when (pu.kind) {
                PowerUpKind.SHIELD -> Triple(0.24f, 0.90f, 1.0f)
                PowerUpKind.RAPID_FIRE -> Triple(1.0f, 0.56f, 0.22f)
                PowerUpKind.COIN_MAGNET -> Triple(1.0f, 0.85f, 0.22f)
            }
            Matrix.setIdentityM(entityMatrix, 0)
            DroneMeshDrawer.drawPart(pbrProg, meshes.torus, vpMatrix, entityMatrix, tmpMat, mvpMat,
                pu.x, pu.y + sin(pu.phase) * 0.25f, pu.z, 0f, totalTimeSec * 120f, 0f, 2.4f, 2.4f, 2.4f,
                pr, pg, pb, 1f, 1f, 1f, 0f, 0.1f, 2.2f, 0f, 0.95f, 0)
        }

        // Glowing 3D Checkpoint Rings (Time Trial / Obstacle Course)
        for (i in 0 until engine.checkpointPool.size) {
            val ring = engine.checkpointPool[i]
            if (!ring.active || ring.passed || ring.z < -4f) continue
            val pulse = 1.0f + sin(ring.pulsePhase) * 0.05f
            val dia = ring.radius * 2f * pulse
            Matrix.setIdentityM(entityMatrix, 0)
            DroneMeshDrawer.drawPart(pbrProg, meshes.torus, vpMatrix, entityMatrix, tmpMat, mvpMat,
                ring.x, ring.y, ring.z, 0f, 0f, totalTimeSec * 45f, dia, dia, 1.6f,
                0.24f, 0.95f, 0.72f, 1f, 0.92f, 0.3f, 0f, 0.1f, 2.0f, 0f, 0.92f, 0)
        }

        // Player & Enemy 3D Laser Bolts
        for (i in 0 until engine.projectilePool.size) {
            val p = engine.projectilePool[i]
            if (!p.active || p.z < -4f || p.z > quality.drawDistance) continue
            Matrix.setIdentityM(entityMatrix, 0)
            val lr = if (p.fromPlayer) skin.laserColor.red else 1.0f
            val lg = if (p.fromPlayer) skin.laserColor.green else 0.30f
            val lb = if (p.fromPlayer) skin.laserColor.blue else 0.24f
            val sz = if (p.fromPlayer) 0.20f else if (p.isHeavy) 0.52f else 0.36f
            val len = if (p.fromPlayer) 2.6f else 1.2f
            DroneMeshDrawer.drawPart(pbrProg, meshes.sphere, vpMatrix, entityMatrix, tmpMat, mvpMat,
                p.x, p.y, p.z, 0f, 0f, 0f, sz, sz, len,
                lr, lg, lb, 1f, 1f, 1f, 0f, 0.05f, 2.6f, 0f, 0.98f, 0)
        }

        // EMP Expanding 3D Shockwave Ring
        if (player.empWaveTimer > 0f) {
            val expand = (1f - player.empWaveTimer) * 44f + 2f
            Matrix.setIdentityM(entityMatrix, 0)
            DroneMeshDrawer.drawPart(pbrProg, meshes.torus, vpMatrix, entityMatrix, tmpMat, mvpMat,
                player.droneX, player.droneY, player.droneZ + 4f, 0f, 0f, 0f, expand, expand, 2.2f,
                0.35f, 0.95f, 1.0f, 1f, 1f, 1f, 0f, 0.1f, 2.8f, 0f, player.empWaveTimer * 0.9f, 0)
        }

        // 3D Sparks, Debris, Explosions & Smoke Puffs
        val maxParticles = (engine.particlePool.size * quality.particleScale).toInt()
        var drawnPt = 0
        for (i in 0 until engine.particlePool.size) {
            val pt = engine.particlePool[i]
            if (!pt.active || drawnPt >= maxParticles || pt.z < -2f || pt.z > quality.drawDistance) continue
            drawnPt++
            val lifeFrac = (pt.life / pt.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            val (r, g, b) = when (pt.kind) {
                ParticleKind.SPARK -> Triple(1.0f, 0.72f + pt.warmTint * 0.25f, 0.22f)
                ParticleKind.SMOKE -> Triple(0.28f, 0.26f, 0.28f)
                ParticleKind.SHOCKWAVE -> Triple(1.0f, 0.62f, 0.28f)
                ParticleKind.DEBRIS -> Triple(0.45f, 0.34f, 0.28f)
                ParticleKind.DUST -> Triple(palette.ambientParticleColor.red, palette.ambientParticleColor.green, palette.ambientParticleColor.blue)
                ParticleKind.MUZZLE -> Triple(skin.laserColor.red, skin.laserColor.green, skin.laserColor.blue)
            }
            val mesh = if (pt.kind == ParticleKind.SHOCKWAVE) meshes.torus else meshes.sphere
            val sz = (pt.size * (if (pt.kind == ParticleKind.SMOKE) (1.8f - lifeFrac * 0.6f) else 1.2f)).coerceAtLeast(0.12f)
            Matrix.setIdentityM(entityMatrix, 0)
            DroneMeshDrawer.drawPart(pbrProg, mesh, vpMatrix, entityMatrix, tmpMat, mvpMat,
                pt.x, pt.y, pt.z, 0f, pt.rotDeg, 0f, sz, sz, sz,
                r, g, b, 1f, 1f, 1f, 0f, 0.2f,
                if (pt.kind == ParticleKind.SMOKE || pt.kind == ParticleKind.DUST) 0.1f else 2.0f,
                0f, lifeFrac * (if (pt.kind == ParticleKind.DUST) 0.45f else 0.88f), 0)
        }

        // Restore default blend & depth state
        GLES20.glDepthMask(true)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
    }

    fun release() {
        meshes.releaseAll()
        pbr?.let { GLES20.glDeleteProgram(it.handle) }
        sky?.let { GLES20.glDeleteProgram(it.handle) }
        fx?.let { GLES20.glDeleteProgram(it.handle) }
        pbr = null; sky = null; fx = null
    }
}

/**
 * Interactive 3D Garage Turntable renderer allowing players to inspect and spin all 6 drones
 * under crisp studio rim lighting.
 */
class DroneTurntableRenderer(
    private val skinProvider: () -> DroneSkin,
    private val yawOffsetProvider: () -> Float,
) : GLSurfaceView.Renderer {
    private var pbr: Shaders3D.PbrProgram? = null
    private val meshes = SceneMeshes()
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val droneMatrix = FloatArray(16)
    private val padMatrix = FloatArray(16)
    private val tmpMat = FloatArray(16)
    private val mvpMat = FloatArray(16)
    private var totalTime = 0f
    private var lastNanos = 0L

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        pbr = Shaders3D.compilePbr()
        meshes.uploadAll()
        lastNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, w, h)
        Matrix.perspectiveM(projMatrix, 0, 42f, w.toFloat() / h.toFloat(), 0.2f, 30f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val p = pbr ?: return
        val now = System.nanoTime()
        val dt = ((now - lastNanos) * 1e-9f).coerceIn(0f, 0.05f)
        lastNanos = now
        totalTime += dt
        val skin = skinProvider()

        GLES20.glClearColor(0.14f, 0.09f, 0.07f, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        Matrix.setLookAtM(viewMatrix, 0, 0f, 1.35f, -3.55f, 0f, 0.05f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glUseProgram(p.handle)
        GLES20.glUniform3f(p.uCamPos, 0f, 1.35f, -3.55f)
        GLES20.glUniform3f(p.uSunDir, 0.6f, 0.9f, -0.6f)
        GLES20.glUniform3f(p.uSunColor, 1.15f, 1.08f, 0.98f)
        GLES20.glUniform3f(p.uSkyAmbient, 0.35f, 0.38f, 0.48f)
        GLES20.glUniform3f(p.uGroundAmbient, 0.18f, 0.12f, 0.09f)
        GLES20.glUniform3f(p.uFogColor, 0.14f, 0.09f, 0.07f)
        GLES20.glUniform1f(p.uFogDensity, 0.001f)
        GLES20.glUniform1f(p.uTime, totalTime)
        GLES20.glUniform1f(p.uScrollZ, 0f)
        GLES20.glUniform1i(p.uWorldId, 0)

        // Glowing circular showroom turntable pad
        Matrix.setIdentityM(padMatrix, 0)
        DroneMeshDrawer.drawPart(p, meshes.cylinder, vpMatrix, padMatrix, tmpMat, mvpMat,
            0f, -0.78f, 0f, 0f, 0f, 0f, 2.55f, 0.12f, 2.55f,
            0.22f, 0.15f, 0.12f, skin.laserColor.red, skin.laserColor.green, skin.laserColor.blue,
            0.85f, 0.25f, 0.12f, 0f, 1f, 0)
        DroneMeshDrawer.drawPart(p, meshes.torus, vpMatrix, padMatrix, tmpMat, mvpMat,
            0f, -0.71f, 0f, 90f, 0f, 0f, 2.6f, 2.6f, 0.55f,
            skin.laserColor.red, skin.laserColor.green, skin.laserColor.blue, 1f, 1f, 1f,
            0.2f, 0.1f, 1.5f, 0f, 0.85f, 0)

        Matrix.setIdentityM(droneMatrix, 0)
        Matrix.translateM(droneMatrix, 0, 0f, sin(totalTime * 2.4f) * 0.08f, 0f)
        Matrix.rotateM(droneMatrix, 0, (totalTime * 28f + yawOffsetProvider()) % 360f, 0f, 1f, 0f)
        Matrix.rotateM(droneMatrix, 0, 10f, 1f, 0f, 0f)
        Matrix.scaleM(droneMatrix, 0, 1.25f, 1.25f, 1.25f)

        DroneMeshDrawer.drawQuadcopter(
            pbr = p, meshes = meshes, vpMatrix = vpMatrix, droneMatrix = droneMatrix,
            tmpMat = tmpMat, mvpMat = mvpMat, skin = skin,
            rotorAngleDeg = (totalTime * 1150f) % 360f, boostBlend = 0.22f,
            timeSec = totalTime, hitFlash = 0f,
        )
    }
}
