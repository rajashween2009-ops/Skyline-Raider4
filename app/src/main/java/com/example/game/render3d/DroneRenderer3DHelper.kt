package com.example.game.render3d

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.game.assets.DroneSkin
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared mesh bank uploaded once per EGL context for zero-GC-allocation rendering.
 */
class SceneMeshes {
    val box = ProceduralMeshes.createBox()
    val ground = ProceduralMeshes.createGroundQuad()
    val skyQuad = ProceduralMeshes.createFullscreenQuad()
    val cylinder = ProceduralMeshes.createCylinder(12)
    val cone = ProceduralMeshes.createCone(10)
    val sphere = ProceduralMeshes.createSphere(8, 12)
    val torus = ProceduralMeshes.createTorus(22, 7, 0.5f, 0.09f)
    val rotor = ProceduralMeshes.createRotorBlade()
    val fuselage = ProceduralMeshes.createFuselage()
    val wingDelta = ProceduralMeshes.createSweptWing(sweepBack = 0.28f, span = 0.92f, tipChord = 0.26f)
    val wingDart = ProceduralMeshes.createSweptWing(sweepBack = 0.48f, span = 1.12f, tipChord = 0.16f)
    val wingStealth = ProceduralMeshes.createSweptWing(sweepBack = -0.18f, span = 1.05f, tipChord = 0.28f)
    val wingHeavy = ProceduralMeshes.createSweptWing(sweepBack = 0.12f, span = 1.02f, tipChord = 0.36f)
    val wingCrescent = ProceduralMeshes.createSweptWing(sweepBack = 0.36f, span = 1.18f, tipChord = 0.20f)
    val wingApex = ProceduralMeshes.createSweptWing(sweepBack = 0.22f, span = 1.24f, tipChord = 0.24f)

    fun uploadAll() {
        box.upload()
        ground.upload()
        skyQuad.upload()
        cylinder.upload()
        cone.upload()
        sphere.upload()
        torus.upload()
        rotor.upload()
        fuselage.upload()
        wingDelta.upload()
        wingDart.upload()
        wingStealth.upload()
        wingHeavy.upload()
        wingCrescent.upload()
        wingApex.upload()
    }

    fun wingFor(style: Int): GlMesh = when (style) {
        1 -> wingDart
        2 -> wingStealth
        3 -> wingHeavy
        4 -> wingCrescent
        5 -> wingApex
        else -> wingDelta
    }

    fun releaseAll() {
        box.release(); ground.release(); skyQuad.release(); cylinder.release()
        cone.release(); sphere.release(); torus.release(); rotor.release()
        fuselage.release(); wingDelta.release(); wingDart.release(); wingStealth.release()
        wingHeavy.release(); wingCrescent.release(); wingApex.release()
    }
}

/**
 * Reusable zero-allocation multi-part 3D quadcopter renderer used in both live gameplay
 * and the interactive 3D Garage turntable preview.
 * Draws sculpted body, canopy, nose gimbal, 4 carbon-fiber arms, 4 motor bells,
 * 4 animated spinning propellers + blur discs, landing skids, skin wings, and thruster plumes.
 */
object DroneMeshDrawer {

    private val ARM_ANGLES_DEG = floatArrayOf(42f, -42f, 138f, -138f)

    fun drawQuadcopter(
        pbr: Shaders3D.PbrProgram,
        meshes: SceneMeshes,
        vpMatrix: FloatArray,
        droneMatrix: FloatArray,
        tmpMat: FloatArray,
        mvpMat: FloatArray,
        skin: DroneSkin,
        rotorAngleDeg: Float,
        boostBlend: Float,
        timeSec: Float,
        hitFlash: Float,
    ) {
        val podR = skin.podColor.red
        val podG = skin.podColor.green
        val podB = skin.podColor.blue
        val boostR = skin.boostColor.red
        val boostG = skin.boostColor.green
        val boostB = skin.boostColor.blue
        val accR = skin.laserColor.red
        val accG = skin.laserColor.green
        val accB = skin.laserColor.blue

        // 1. Sculpted metallic fuselage
        drawPart(pbr, meshes.fuselage, vpMatrix, droneMatrix, tmpMat, mvpMat,
            0f, 0f, 0f, 0f, 0f, 0f, 1.05f, 1.02f, 1.15f,
            podR, podG, podB, accR, accG, accB,
            metallic = 0.72f, roughness = 0.28f, emissive = 0.04f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)

        // 2. Top armored spine strip & glossy tinted cockpit canopy
        drawPart(pbr, meshes.sphere, vpMatrix, droneMatrix, tmpMat, mvpMat,
            0f, 0.14f, 0.24f, 0f, 0f, 0f, 0.40f, 0.22f, 0.62f,
            0.09f, 0.16f, 0.24f, accR, accG, accB,
            metallic = 0.94f, roughness = 0.09f, emissive = 0.18f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)

        // 3. Nose FPV gimbal camera pod + glowing lens ring
        drawPart(pbr, meshes.sphere, vpMatrix, droneMatrix, tmpMat, mvpMat,
            0f, -0.10f, 0.54f, 0f, 0f, 0f, 0.24f, 0.22f, 0.24f,
            0.14f, 0.16f, 0.20f, accR, accG, accB,
            metallic = 0.85f, roughness = 0.18f, emissive = 0.05f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)
        drawPart(pbr, meshes.sphere, vpMatrix, droneMatrix, tmpMat, mvpMat,
            0f, -0.10f, 0.64f, 0f, 0f, 0f, 0.12f, 0.12f, 0.08f,
            accR, accG, accB, accR, accG, accB,
            metallic = 0.4f, roughness = 0.1f, emissive = 1.2f, hitFlash = 0f, alpha = 1f, surfaceMode = 0)

        // 4. Unique sculpted wing fairing for the equipped drone skin (styles 0..5)
        drawPart(pbr, meshes.wingFor(skin.wingStyle), vpMatrix, droneMatrix, tmpMat, mvpMat,
            0f, 0.02f, -0.04f, 0f, 0f, 0f, 0.96f, 1.0f, 0.98f,
            podR * 1.15f, podG * 1.15f, podB * 1.15f, accR, accG, accB,
            metallic = 0.68f, roughness = 0.30f, emissive = 0.06f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)

        // 5. Twin vertical tail fins / stabilizers
        for (side in -1..1 step 2) {
            drawPart(pbr, meshes.box, vpMatrix, droneMatrix, tmpMat, mvpMat,
                side * 0.28f, 0.20f, -0.44f, -14f, 0f, side * -18f, 0.04f, 0.34f, 0.36f,
                podR, podG, podB, accR, accG, accB,
                metallic = 0.7f, roughness = 0.3f, emissive = 0.12f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)
        }

        // 6. Landing gear skids underneath body
        for (side in -1..1 step 2) {
            val sx = side * 0.34f
            // Horizontal carbon skid rail
            drawPart(pbr, meshes.cylinder, vpMatrix, droneMatrix, tmpMat, mvpMat,
                sx, -0.34f, -0.02f, 90f, 0f, 0f, 0.055f, 0.88f, 0.055f,
                0.14f, 0.15f, 0.17f, accR, accG, accB,
                metallic = 0.82f, roughness = 0.35f, emissive = 0f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)
            // Front & rear support struts
            drawPart(pbr, meshes.cylinder, vpMatrix, droneMatrix, tmpMat, mvpMat,
                sx * 0.86f, -0.21f, 0.20f, 0f, 0f, side * 22f, 0.04f, 0.28f, 0.04f,
                0.16f, 0.17f, 0.19f, accR, accG, accB,
                metallic = 0.75f, roughness = 0.38f, emissive = 0f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)
            drawPart(pbr, meshes.cylinder, vpMatrix, droneMatrix, tmpMat, mvpMat,
                sx * 0.86f, -0.21f, -0.22f, 0f, 0f, side * 22f, 0.04f, 0.28f, 0.04f,
                0.16f, 0.17f, 0.19f, accR, accG, accB,
                metallic = 0.75f, roughness = 0.38f, emissive = 0f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)
        }

        // 7. Four angled carbon-fiber quadcopter arms, brushless motor bells, nav LEDs & spinning rotors
        for (i in 0 until 4) {
            val angleDeg = ARM_ANGLES_DEG[i]
            val rad = Math.toRadians(angleDeg.toDouble())
            val mx = (sin(rad) * 0.86).toFloat()
            val mz = (cos(rad) * 0.78).toFloat()
            val my = 0.08f
            val spinSign = if (i % 2 == 0) 1f else -1f

            // Carbon arm strut connecting hub to motor
            drawPart(pbr, meshes.box, vpMatrix, droneMatrix, tmpMat, mvpMat,
                mx * 0.54f, my * 0.65f, mz * 0.54f, 0f, angleDeg, 0f, 0.11f, 0.065f, 0.96f,
                0.13f, 0.14f, 0.16f, accR, accG, accB,
                metallic = 0.78f, roughness = 0.32f, emissive = 0f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)

            // Brushless motor bell housing
            drawPart(pbr, meshes.cylinder, vpMatrix, droneMatrix, tmpMat, mvpMat,
                mx, my + 0.06f, mz, 0f, 0f, 0f, 0.22f, 0.16f, 0.22f,
                0.22f, 0.24f, 0.28f, accR, accG, accB,
                metallic = 0.92f, roughness = 0.22f, emissive = 0.08f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)

            // Navigation LED ring under motor (red/green aviation front, cyan/amber rear)
            val isFront = mz > 0f
            val ledR = if (isFront) (if (mx > 0f) 0.20f else 1.0f) else accR
            val ledG = if (isFront) (if (mx > 0f) 0.98f else 0.24f) else accG
            val ledB = if (isFront) (if (mx > 0f) 0.48f else 0.26f) else accB
            drawPart(pbr, meshes.sphere, vpMatrix, droneMatrix, tmpMat, mvpMat,
                mx, my - 0.03f, mz, 0f, 0f, 0f, 0.11f, 0.08f, 0.11f,
                ledR, ledG, ledB, ledR, ledG, ledB,
                metallic = 0.2f, roughness = 0.1f, emissive = 1.6f, hitFlash = 0f, alpha = 1f, surfaceMode = 0)

            // Spinning dual airfoil propeller blades
            drawPart(pbr, meshes.rotor, vpMatrix, droneMatrix, tmpMat, mvpMat,
                mx, my + 0.165f, mz, 0f, rotorAngleDeg * spinSign + i * 37f, 0f, 0.96f, 1.0f, 0.96f,
                0.10f, 0.11f, 0.13f, accR, accG, accB,
                metallic = 0.55f, roughness = 0.25f, emissive = 0.05f, hitFlash = 0f, alpha = 1f, surfaceMode = 0)
        }

        // 8. Twin rear thruster nozzles + dynamic boost plasma cones
        val flicker = 0.85f + 0.15f * sin(timeSec * 42f)
        val plumeLen = (0.48f + boostBlend * 1.15f) * flicker
        val plumeW = (0.17f + boostBlend * 0.12f) * flicker
        for (side in -1..1 step 2) {
            val nx = side * 0.19f
            drawPart(pbr, meshes.cylinder, vpMatrix, droneMatrix, tmpMat, mvpMat,
                nx, -0.01f, -0.54f, 90f, 0f, 0f, 0.17f, 0.20f, 0.17f,
                0.22f, 0.24f, 0.28f, boostR, boostG, boostB,
                metallic = 0.90f, roughness = 0.22f, emissive = 0.25f, hitFlash = hitFlash, alpha = 1f, surfaceMode = 0)
            drawPart(pbr, meshes.cone, vpMatrix, droneMatrix, tmpMat, mvpMat,
                nx, -0.01f, -0.60f - plumeLen * 0.5f, -90f, 0f, 0f, plumeW, plumeLen, plumeW,
                boostR, boostG, boostB, 1f, 1f, 1f,
                metallic = 0.0f, roughness = 0.1f, emissive = 2.0f, hitFlash = 0f, alpha = 0.86f, surfaceMode = 0)
        }

        // 9. Translucent spinning rotor blur discs (alpha pass)
        GLES20.glDepthMask(false)
        for (i in 0 until 4) {
            val angleDeg = ARM_ANGLES_DEG[i]
            val rad = Math.toRadians(angleDeg.toDouble())
            val mx = (sin(rad) * 0.86).toFloat()
            val mz = (cos(rad) * 0.78).toFloat()
            drawPart(pbr, meshes.ground, vpMatrix, droneMatrix, tmpMat, mvpMat,
                mx, 0.245f, mz, 0f, 0f, 0f, 1.06f, 1.0f, 1.06f,
                0.85f, 0.92f, 1.0f, accR, accG, accB,
                metallic = 0.0f, roughness = 0.5f, emissive = 0.1f, hitFlash = 0f, alpha = 0.88f, surfaceMode = 3)
        }
        GLES20.glDepthMask(true)
    }

    fun drawPart(
        pbr: Shaders3D.PbrProgram,
        mesh: GlMesh,
        vpMatrix: FloatArray,
        parentMatrix: FloatArray,
        tmpMat: FloatArray,
        mvpMat: FloatArray,
        tx: Float, ty: Float, tz: Float,
        rx: Float, ry: Float, rz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        ar: Float, ag: Float, ab: Float,
        metallic: Float,
        roughness: Float,
        emissive: Float,
        hitFlash: Float,
        alpha: Float,
        surfaceMode: Int,
    ) {
        System.arraycopy(parentMatrix, 0, tmpMat, 0, 16)
        if (tx != 0f || ty != 0f || tz != 0f) Matrix.translateM(tmpMat, 0, tx, ty, tz)
        if (ry != 0f) Matrix.rotateM(tmpMat, 0, ry, 0f, 1f, 0f)
        if (rx != 0f) Matrix.rotateM(tmpMat, 0, rx, 1f, 0f, 0f)
        if (rz != 0f) Matrix.rotateM(tmpMat, 0, rz, 0f, 0f, 1f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(tmpMat, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMat, 0, vpMatrix, 0, tmpMat, 0)

        GLES20.glUniformMatrix4fv(pbr.uModel, 1, false, tmpMat, 0)
        GLES20.glUniformMatrix4fv(pbr.uMvp, 1, false, mvpMat, 0)
        GLES20.glUniform3f(pbr.uBaseColor, r, g, b)
        GLES20.glUniform3f(pbr.uAccentColor, ar, ag, ab)
        GLES20.glUniform1f(pbr.uMetallic, metallic)
        GLES20.glUniform1f(pbr.uRoughness, roughness)
        GLES20.glUniform1f(pbr.uEmissive, emissive)
        GLES20.glUniform1f(pbr.uHitFlash, hitFlash)
        GLES20.glUniform1f(pbr.uAlpha, alpha)
        GLES20.glUniform1i(pbr.uSurfaceMode, surfaceMode)
        mesh.draw(pbr.aPosition, pbr.aNormal, pbr.aTexCoord)
    }
}
