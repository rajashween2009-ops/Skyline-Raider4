package com.example.game.render3d

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interleaved vertex buffer mesh (pos xyz + normal xyz + uv xy = 8 floats/vertex)
 * uploaded to OpenGL ES VBO/IBO for zero-allocation hardware-accelerated rendering.
 */
class GlMesh(
    private val vertices: FloatArray,
    private val indices: ShortArray,
) {
    private var vboId = 0
    private var iboId = 0
    val indexCount: Int = indices.size

    fun upload() {
        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(vertices); position(0) }
        val iBuf: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .apply { put(indices); position(0) }

        val ids = IntArray(2)
        GLES20.glGenBuffers(2, ids, 0)
        vboId = ids[0]
        iboId = ids[1]

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun draw(aPos: Int, aNorm: Int, aUv: Int) {
        if (vboId == 0 || iboId == 0) return
        val stride = 8 * 4
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)

        GLES20.glEnableVertexAttribArray(aPos)
        GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, stride, 0)
        if (aNorm >= 0) {
            GLES20.glEnableVertexAttribArray(aNorm)
            GLES20.glVertexAttribPointer(aNorm, 3, GLES20.GL_FLOAT, false, stride, 3 * 4)
        }
        if (aUv >= 0) {
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, stride, 6 * 4)
        }

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun release() {
        if (vboId != 0 || iboId != 0) {
            GLES20.glDeleteBuffers(2, intArrayOf(vboId, iboId), 0)
            vboId = 0
            iboId = 0
        }
    }
}

private class MeshBuilder {
    private val verts = ArrayList<Float>(512)
    private val inds = ArrayList<Short>(512)

    fun vert(x: Float, y: Float, z: Float, nx: Float, ny: Float, nz: Float, u: Float, v: Float): Short {
        val idx = (verts.size / 8).toShort()
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(u); verts.add(v)
        return idx
    }

    fun tri(a: Short, b: Short, c: Short) {
        inds.add(a); inds.add(b); inds.add(c)
    }

    fun quad(a: Short, b: Short, c: Short, d: Short) {
        tri(a, b, c)
        tri(a, c, d)
    }

    fun build(): GlMesh = GlMesh(verts.toFloatArray(), inds.toShortArray())
}

/**
 * Procedural 3D mesh factory for realistic quadcopter airframes, spinning propellers,
 * terrain, skyscrapers, peaks, turrets, bosses, power-up rings, and FX primitives.
 */
object ProceduralMeshes {

    fun createBox(): GlMesh {
        val b = MeshBuilder()
        // Front (+Z)
        var v0 = b.vert(-0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 0f, 1f)
        var v1 = b.vert(0.5f, -0.5f, 0.5f, 0f, 0f, 1f, 1f, 1f)
        var v2 = b.vert(0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 1f, 0f)
        var v3 = b.vert(-0.5f, 0.5f, 0.5f, 0f, 0f, 1f, 0f, 0f)
        b.quad(v0, v1, v2, v3)
        // Back (-Z)
        v0 = b.vert(0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 0f, 1f)
        v1 = b.vert(-0.5f, -0.5f, -0.5f, 0f, 0f, -1f, 1f, 1f)
        v2 = b.vert(-0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 1f, 0f)
        v3 = b.vert(0.5f, 0.5f, -0.5f, 0f, 0f, -1f, 0f, 0f)
        b.quad(v0, v1, v2, v3)
        // Right (+X)
        v0 = b.vert(0.5f, -0.5f, 0.5f, 1f, 0f, 0f, 0f, 1f)
        v1 = b.vert(0.5f, -0.5f, -0.5f, 1f, 0f, 0f, 1f, 1f)
        v2 = b.vert(0.5f, 0.5f, -0.5f, 1f, 0f, 0f, 1f, 0f)
        v3 = b.vert(0.5f, 0.5f, 0.5f, 1f, 0f, 0f, 0f, 0f)
        b.quad(v0, v1, v2, v3)
        // Left (-X)
        v0 = b.vert(-0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f)
        v1 = b.vert(-0.5f, -0.5f, 0.5f, -1f, 0f, 0f, 1f, 1f)
        v2 = b.vert(-0.5f, 0.5f, 0.5f, -1f, 0f, 0f, 1f, 0f)
        v3 = b.vert(-0.5f, 0.5f, -0.5f, -1f, 0f, 0f, 0f, 0f)
        b.quad(v0, v1, v2, v3)
        // Top (+Y)
        v0 = b.vert(-0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 0f, 1f)
        v1 = b.vert(0.5f, 0.5f, 0.5f, 0f, 1f, 0f, 1f, 1f)
        v2 = b.vert(0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 1f, 0f)
        v3 = b.vert(-0.5f, 0.5f, -0.5f, 0f, 1f, 0f, 0f, 0f)
        b.quad(v0, v1, v2, v3)
        // Bottom (-Y)
        v0 = b.vert(-0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 0f, 1f)
        v1 = b.vert(0.5f, -0.5f, -0.5f, 0f, -1f, 0f, 1f, 1f)
        v2 = b.vert(0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 1f, 0f)
        v3 = b.vert(-0.5f, -0.5f, 0.5f, 0f, -1f, 0f, 0f, 0f)
        b.quad(v0, v1, v2, v3)
        return b.build()
    }

    fun createGroundQuad(): GlMesh {
        val b = MeshBuilder()
        val v0 = b.vert(-0.5f, 0f, 0.5f, 0f, 1f, 0f, 0f, 0f)
        val v1 = b.vert(0.5f, 0f, 0.5f, 0f, 1f, 0f, 1f, 0f)
        val v2 = b.vert(0.5f, 0f, -0.5f, 0f, 1f, 0f, 1f, 1f)
        val v3 = b.vert(-0.5f, 0f, -0.5f, 0f, 1f, 0f, 0f, 1f)
        b.quad(v0, v1, v2, v3)
        return b.build()
    }

    fun createFullscreenQuad(): GlMesh {
        val b = MeshBuilder()
        val v0 = b.vert(-1f, -1f, 0f, 0f, 0f, 1f, 0f, 0f)
        val v1 = b.vert(1f, -1f, 0f, 0f, 0f, 1f, 1f, 0f)
        val v2 = b.vert(1f, 1f, 0f, 0f, 0f, 1f, 1f, 1f)
        val v3 = b.vert(-1f, 1f, 0f, 0f, 0f, 1f, 0f, 1f)
        b.quad(v0, v1, v2, v3)
        return b.build()
    }

    fun createCylinder(segments: Int = 14): GlMesh {
        val b = MeshBuilder()
        val topCenter = b.vert(0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0.5f)
        val botCenter = b.vert(0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
        for (i in 0 until segments) {
            val a0 = (i.toDouble() / segments) * 2.0 * PI
            val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
            val x0 = (cos(a0) * 0.5).toFloat()
            val z0 = (sin(a0) * 0.5).toFloat()
            val x1 = (cos(a1) * 0.5).toFloat()
            val z1 = (sin(a1) * 0.5).toFloat()
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            val s0 = b.vert(x0, -0.5f, z0, x0 * 2f, 0f, z0 * 2f, u0, 1f)
            val s1 = b.vert(x1, -0.5f, z1, x1 * 2f, 0f, z1 * 2f, u1, 1f)
            val s2 = b.vert(x1, 0.5f, z1, x1 * 2f, 0f, z1 * 2f, u1, 0f)
            val s3 = b.vert(x0, 0.5f, z0, x0 * 2f, 0f, z0 * 2f, u0, 0f)
            b.quad(s0, s1, s2, s3)
            val t0 = b.vert(x0, 0.5f, z0, 0f, 1f, 0f, x0 + 0.5f, z0 + 0.5f)
            val t1 = b.vert(x1, 0.5f, z1, 0f, 1f, 0f, x1 + 0.5f, z1 + 0.5f)
            b.tri(topCenter, t1, t0)
            val bt0 = b.vert(x0, -0.5f, z0, 0f, -1f, 0f, x0 + 0.5f, z0 + 0.5f)
            val bt1 = b.vert(x1, -0.5f, z1, 0f, -1f, 0f, x1 + 0.5f, z1 + 0.5f)
            b.tri(botCenter, bt0, bt1)
        }
        return b.build()
    }

    fun createCone(segments: Int = 12): GlMesh {
        val b = MeshBuilder()
        val apex = b.vert(0f, 0.5f, 0f, 0f, 1f, 0f, 0.5f, 0f)
        val botCenter = b.vert(0f, -0.5f, 0f, 0f, -1f, 0f, 0.5f, 0.5f)
        for (i in 0 until segments) {
            val a0 = (i.toDouble() / segments) * 2.0 * PI
            val a1 = ((i + 1).toDouble() / segments) * 2.0 * PI
            val x0 = (cos(a0) * 0.5).toFloat()
            val z0 = (sin(a0) * 0.5).toFloat()
            val x1 = (cos(a1) * 0.5).toFloat()
            val z1 = (sin(a1) * 0.5).toFloat()
            val nLen = 1.118f
            val v0 = b.vert(x0, -0.5f, z0, x0 * 2f / nLen, 0.5f / nLen, z0 * 2f / nLen, i.toFloat() / segments, 1f)
            val v1 = b.vert(x1, -0.5f, z1, x1 * 2f / nLen, 0.5f / nLen, z1 * 2f / nLen, (i + 1).toFloat() / segments, 1f)
            b.tri(v0, v1, apex)
            val b0 = b.vert(x0, -0.5f, z0, 0f, -1f, 0f, x0 + 0.5f, z0 + 0.5f)
            val b1 = b.vert(x1, -0.5f, z1, 0f, -1f, 0f, x1 + 0.5f, z1 + 0.5f)
            b.tri(botCenter, b0, b1)
        }
        return b.build()
    }

    fun createSphere(latSegs: Int = 10, lonSegs: Int = 16): GlMesh {
        val b = MeshBuilder()
        for (lat in 0 until latSegs) {
            val t0 = (lat.toDouble() / latSegs) * PI
            val t1 = ((lat + 1).toDouble() / latSegs) * PI
            for (lon in 0 until lonSegs) {
                val p0 = (lon.toDouble() / lonSegs) * 2.0 * PI
                val p1 = ((lon + 1).toDouble() / lonSegs) * 2.0 * PI
                val v0 = sphereVert(b, t0, p0, lon.toFloat() / lonSegs, lat.toFloat() / latSegs)
                val v1 = sphereVert(b, t1, p0, lon.toFloat() / lonSegs, (lat + 1).toFloat() / latSegs)
                val v2 = sphereVert(b, t1, p1, (lon + 1).toFloat() / lonSegs, (lat + 1).toFloat() / latSegs)
                val v3 = sphereVert(b, t0, p1, (lon + 1).toFloat() / lonSegs, lat.toFloat() / latSegs)
                b.quad(v0, v1, v2, v3)
            }
        }
        return b.build()
    }

    private fun sphereVert(b: MeshBuilder, theta: Double, phi: Double, u: Float, v: Float): Short {
        val st = sin(theta).toFloat()
        val ct = cos(theta).toFloat()
        val sp = sin(phi).toFloat()
        val cp = cos(phi).toFloat()
        val x = st * cp
        val y = ct
        val z = st * sp
        return b.vert(x * 0.5f, y * 0.5f, z * 0.5f, x, y, z, u, v)
    }

    fun createTorus(majorSegs: Int = 24, minorSegs: Int = 8, majorR: Float = 0.5f, minorR: Float = 0.085f): GlMesh {
        val b = MeshBuilder()
        for (i in 0 until majorSegs) {
            val u0 = (i.toDouble() / majorSegs) * 2.0 * PI
            val u1 = ((i + 1).toDouble() / majorSegs) * 2.0 * PI
            for (j in 0 until minorSegs) {
                val v0 = (j.toDouble() / minorSegs) * 2.0 * PI
                val v1 = ((j + 1).toDouble() / minorSegs) * 2.0 * PI
                val p0 = torusVert(b, u0, v0, majorR, minorR)
                val p1 = torusVert(b, u1, v0, majorR, minorR)
                val p2 = torusVert(b, u1, v1, majorR, minorR)
                val p3 = torusVert(b, u0, v1, majorR, minorR)
                b.quad(p0, p1, p2, p3)
            }
        }
        return b.build()
    }

    private fun torusVert(b: MeshBuilder, u: Double, v: Double, majorR: Float, minorR: Float): Short {
        val cu = cos(u).toFloat(); val su = sin(u).toFloat()
        val cv = cos(v).toFloat(); val sv = sin(v).toFloat()
        val r = majorR + minorR * cv
        val x = r * cu
        val y = r * su
        val z = minorR * sv
        val nx = cv * cu
        val ny = cv * su
        val nz = sv
        return b.vert(x, y, z, nx, ny, nz, (u / (2.0 * PI)).toFloat(), (v / (2.0 * PI)).toFloat())
    }

    /**
     * Sculpted dual-blade aerodynamic rotor propeller spinning on the Y axis.
     */
    fun createRotorBlade(): GlMesh {
        val b = MeshBuilder()
        val bladeLen = 0.52f
        val bladeW = 0.068f
        val thick = 0.014f
        // Two opposed blades + central hub
        for (sign in -1..1 step 2) {
            val s = sign.toFloat()
            val x0 = 0.02f * s
            val x1 = bladeLen * s
            val p0 = b.vert(x0, thick, -bladeW * 0.65f, 0f, 1f, 0f, 0f, 0f)
            val p1 = b.vert(x1, thick * 0.4f, -bladeW, 0f, 1f, 0f, 1f, 0f)
            val p2 = b.vert(x1, thick * 0.4f, bladeW, 0f, 1f, 0f, 1f, 1f)
            val p3 = b.vert(x0, thick, bladeW * 0.65f, 0f, 1f, 0f, 0f, 1f)
            if (sign > 0) b.quad(p0, p1, p2, p3) else b.quad(p3, p2, p1, p0)

            val q0 = b.vert(x0, -thick, bladeW * 0.65f, 0f, -1f, 0f, 0f, 0f)
            val q1 = b.vert(x1, -thick * 0.4f, bladeW, 0f, -1f, 0f, 1f, 0f)
            val q2 = b.vert(x1, -thick * 0.4f, -bladeW, 0f, -1f, 0f, 1f, 1f)
            val q3 = b.vert(x0, -thick, -bladeW * 0.65f, 0f, -1f, 0f, 0f, 1f)
            if (sign > 0) b.quad(q0, q1, q2, q3) else b.quad(q3, q2, q1, q0)
        }
        return b.build()
    }

    /**
     * Tapered sculpted quadcopter fuselage / aerodynamic fairing pointing along +Z.
     */
    fun createFuselage(): GlMesh {
        val b = MeshBuilder()
        // Rear section (z=-0.52), mid widest (z=0.04), sleek nose (z=0.66)
        val rings = arrayOf(
            floatArrayOf(-0.56f, 0.20f, 0.10f),
            floatArrayOf(-0.22f, 0.36f, 0.17f),
            floatArrayOf(0.18f, 0.33f, 0.16f),
            floatArrayOf(0.50f, 0.18f, 0.10f),
            floatArrayOf(0.72f, 0.05f, 0.04f),
        )
        val sides = 8
        for (r in 0 until rings.size - 1) {
            val z0 = rings[r][0]; val rx0 = rings[r][1]; val ry0 = rings[r][2]
            val z1 = rings[r + 1][0]; val rx1 = rings[r + 1][1]; val ry1 = rings[r + 1][2]
            for (s in 0 until sides) {
                val a0 = (s.toDouble() / sides) * 2.0 * PI
                val a1 = ((s + 1).toDouble() / sides) * 2.0 * PI
                val c0 = cos(a0).toFloat(); val s0 = sin(a0).toFloat()
                val c1 = cos(a1).toFloat(); val s1 = sin(a1).toFloat()
                val v0 = b.vert(c0 * rx0, s0 * ry0, z0, c0, s0, 0.15f, s.toFloat() / sides, r.toFloat() / rings.size)
                val v1 = b.vert(c1 * rx0, s1 * ry0, z0, c1, s1, 0.15f, (s + 1).toFloat() / sides, r.toFloat() / rings.size)
                val v2 = b.vert(c1 * rx1, s1 * ry1, z1, c1, s1, 0.25f, (s + 1).toFloat() / sides, (r + 1).toFloat() / rings.size)
                val v3 = b.vert(c0 * rx1, s0 * ry1, z1, c0, s0, 0.25f, s.toFloat() / sides, (r + 1).toFloat() / rings.size)
                b.quad(v0, v1, v2, v3)
            }
        }
        return b.build()
    }

    /**
     * Swept sculpted wing fin for distinct drone skins (forward-swept, delta, stealth, etc.).
     */
    fun createSweptWing(sweepBack: Float = 0.28f, span: Float = 0.95f, tipChord: Float = 0.24f): GlMesh {
        val b = MeshBuilder()
        val yT = 0.032f
        // Right wing (+X) top & bottom & outer leading/trailing faces
        for (side in -1..1 step 2) {
            val s = side.toFloat()
            val xRoot = 0.22f * s
            val xTip = span * s
            val rLead = 0.22f; val rTrail = -0.34f
            val tLead = 0.22f - sweepBack; val tTrail = tLead - tipChord

            val top0 = b.vert(xRoot, yT, rLead, 0f, 1f, 0f, 0f, 0f)
            val top1 = b.vert(xTip, yT * 0.45f, tLead, 0f, 1f, 0f, 1f, 0f)
            val top2 = b.vert(xTip, yT * 0.45f, tTrail, 0f, 1f, 0f, 1f, 1f)
            val top3 = b.vert(xRoot, yT, rTrail, 0f, 1f, 0f, 0f, 1f)
            if (side > 0) b.quad(top0, top1, top2, top3) else b.quad(top3, top2, top1, top0)

            val bot0 = b.vert(xRoot, -yT, rTrail, 0f, -1f, 0f, 0f, 0f)
            val bot1 = b.vert(xTip, -yT * 0.45f, tTrail, 0f, -1f, 0f, 1f, 0f)
            val bot2 = b.vert(xTip, -yT * 0.45f, tLead, 0f, -1f, 0f, 1f, 1f)
            val bot3 = b.vert(xRoot, -yT, rLead, 0f, -1f, 0f, 0f, 1f)
            if (side > 0) b.quad(bot0, bot1, bot2, bot3) else b.quad(bot3, bot2, bot1, bot0)
        }
        return b.build()
    }
}
