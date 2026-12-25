package com.example.game.render

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Mesh(positions: FloatArray, normals: FloatArray) {
    val vertexCount: Int = positions.size / 3
    private val posBuffer: FloatBuffer = floatBuffer(positions)
    private val normBuffer: FloatBuffer = floatBuffer(normals)

    fun draw(shader: FlatShader) {
        GLES20.glEnableVertexAttribArray(shader.aPosition)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, 0, posBuffer)
        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, 0, normBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }

    private fun floatBuffer(data: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(data.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(data)
                position(0)
            }
}

object MeshBuilder {
    private class Builder {
        private val pos = ArrayList<Float>()
        private val norm = ArrayList<Float>()

        fun tri(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float
        ) {
            val ux = bx - ax; val uy = by - ay; val uz = bz - az
            val vx = cx - ax; val vy = cy - ay; val vz = cz - az
            var nx = uy * vz - uz * vy
            var ny = uz * vx - ux * vz
            var nz = ux * vy - uy * vx
            val len = sqrt(nx * nx + ny * ny + nz * nz)
            if (len > 1e-6f) {
                nx /= len; ny /= len; nz /= len
            } else {
                nx = 0f; ny = 1f; nz = 0f
            }
            pos.add(ax); pos.add(ay); pos.add(az)
            pos.add(bx); pos.add(by); pos.add(bz)
            pos.add(cx); pos.add(cy); pos.add(cz)
            repeat(3) {
                norm.add(nx); norm.add(ny); norm.add(nz)
            }
        }

        fun quad(
            ax: Float, ay: Float, az: Float,
            bx: Float, by: Float, bz: Float,
            cx: Float, cy: Float, cz: Float,
            dx: Float, dy: Float, dz: Float
        ) {
            tri(ax, ay, az, bx, by, bz, cx, cy, cz)
            tri(ax, ay, az, cx, cy, cz, dx, dy, dz)
        }

        fun build(): Mesh = Mesh(pos.toFloatArray(), norm.toFloatArray())
    }

    /** Unit box centered at origin (-0.5..0.5) */
    fun box(): Mesh {
        val b = Builder()
        val h = 0.5f
        b.quad(-h, -h, h, h, -h, h, h, h, h, -h, h, h)
        b.quad(h, -h, -h, -h, -h, -h, -h, h, -h, h, h, -h)
        b.quad(-h, -h, -h, -h, -h, h, -h, h, h, -h, h, -h)
        b.quad(h, -h, h, h, -h, -h, h, h, -h, h, h, h)
        b.quad(-h, h, h, h, h, h, h, h, -h, -h, h, -h)
        b.quad(-h, -h, -h, h, -h, -h, h, -h, h, -h, -h, h)
        return b.build()
    }

    /** Faceted cylinder/prism along Y axis, height 1.0 */
    fun cylinder(sides: Int, topRadius: Float = 0.5f, bottomRadius: Float = 0.5f): Mesh {
        val b = Builder()
        val y0 = -0.5f
        val y1 = 0.5f
        for (i in 0 until sides) {
            val a0 = (i.toFloat() / sides) * (2f * PI.toFloat())
            val a1 = ((i + 1).toFloat() / sides) * (2f * PI.toFloat())
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val bx0 = c0 * bottomRadius; val bz0 = s0 * bottomRadius
            val bx1 = c1 * bottomRadius; val bz1 = s1 * bottomRadius
            val tx0 = c0 * topRadius; val tz0 = s0 * topRadius
            val tx1 = c1 * topRadius; val tz1 = s1 * topRadius
            b.quad(bx0, y0, bz0, bx1, y0, bz1, tx1, y1, tz1, tx0, y1, tz0)
            if (topRadius > 0.001f) {
                b.tri(0f, y1, 0f, tx1, y1, tz1, tx0, y1, tz0)
            }
            if (bottomRadius > 0.001f) {
                b.tri(0f, y0, 0f, bx0, y0, bz0, bx1, y0, bz1)
            }
        }
        return b.build()
    }

    /** Faceted cone pointing +Y, base radius 0.5, height 1.0 */
    fun cone(sides: Int): Mesh = cylinder(sides, topRadius = 0.0f, bottomRadius = 0.5f)

    /** Open-ended spotlight light beam cone tapering from top (narrow) to bottom (wide) */
    fun lightBeam(sides: Int = 12): Mesh {
        val b = Builder()
        val topR = 0.18f
        val botR = 1.0f
        val y0 = -0.5f
        val y1 = 0.5f
        for (i in 0 until sides) {
            val a0 = (i.toFloat() / sides) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / sides) * 2f * PI.toFloat()
            b.quad(
                cos(a0) * botR, y0, sin(a0) * botR,
                cos(a1) * botR, y0, sin(a1) * botR,
                cos(a1) * topR, y1, sin(a1) * topR,
                cos(a0) * topR, y1, sin(a0) * topR
            )
        }
        return b.build()
    }

    /** Low-poly faceted sphere radius 0.5 */
    fun sphere(rings: Int = 5, segments: Int = 8): Mesh {
        val b = Builder()
        val r = 0.5f
        for (i in 0 until rings) {
            val phi0 = (i.toFloat() / rings) * PI.toFloat()
            val phi1 = ((i + 1).toFloat() / rings) * PI.toFloat()
            val y0 = cos(phi0) * r; val sr0 = sin(phi0) * r
            val y1 = cos(phi1) * r; val sr1 = sin(phi1) * r
            for (j in 0 until segments) {
                val th0 = (j.toFloat() / segments) * 2f * PI.toFloat()
                val th1 = ((j + 1).toFloat() / segments) * 2f * PI.toFloat()
                val ax = cos(th0) * sr0; val az = sin(th0) * sr0
                val bx = cos(th1) * sr0; val bz = sin(th1) * sr0
                val cx = cos(th1) * sr1; val cz = sin(th1) * sr1
                val dx = cos(th0) * sr1; val dz = sin(th0) * sr1
                if (i == 0) {
                    b.tri(ax, y0, az, dx, y1, dz, cx, y1, cz)
                } else if (i == rings - 1) {
                    b.tri(ax, y0, az, dx, y1, dz, bx, y0, bz)
                } else {
                    b.quad(ax, y0, az, dx, y1, dz, cx, y1, cz, bx, y0, bz)
                }
            }
        }
        return b.build()
    }

    /** Flat shockwave ring in XZ plane with outward-facing normals */
    fun ring(segments: Int = 22, inner: Float = 0.72f, outer: Float = 1.0f, height: Float = 0.08f): Mesh {
        val b = Builder()
        val hy = height * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            // Top face (+Y normal)
            b.quad(
                c0 * inner, hy, s0 * inner,
                c1 * inner, hy, s1 * inner,
                c1 * outer, hy, s1 * outer,
                c0 * outer, hy, s0 * outer
            )
            // Outer wall (radially outward)
            b.quad(
                c0 * outer, -hy, s0 * outer,
                c0 * outer, hy, s0 * outer,
                c1 * outer, hy, s1 * outer,
                c1 * outer, -hy, s1 * outer
            )
            // Inner wall (radially inward)
            b.quad(
                c1 * inner, -hy, s1 * inner,
                c1 * inner, hy, s1 * inner,
                c0 * inner, hy, s0 * inner,
                c0 * inner, -hy, s0 * inner
            )
        }
        return b.build()
    }

    /** Swept glowing crescent slash arc for pecks and spinning Kung-Fu Kicks */
    fun slashArc(segments: Int = 10, arcRadians: Float = PI.toFloat() * 1.15f): Mesh {
        val b = Builder()
        val outerR = 1.0f
        val innerR = 0.56f
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            val a0 = -arcRadians * 0.5f + u0 * arcRadians
            val a1 = -arcRadians * 0.5f + u1 * arcRadians
            // Taper thickness smoothly to sharp points at both ends
            val t0 = sin(u0 * PI.toFloat())
            val t1 = sin(u1 * PI.toFloat())
            val rIn0 = outerR - (outerR - innerR) * t0
            val rIn1 = outerR - (outerR - innerR) * t1
            val h0 = 0.06f * t0
            val h1 = 0.06f * t1
            val ox0 = cos(a0) * outerR; val oz0 = sin(a0) * outerR
            val ox1 = cos(a1) * outerR; val oz1 = sin(a1) * outerR
            val ix0 = cos(a0) * rIn0; val iz0 = sin(a0) * rIn0
            val ix1 = cos(a1) * rIn1; val iz1 = sin(a1) * rIn1
            b.quad(ix0, h0, iz0, ox0, 0f, oz0, ox1, 0f, oz1, ix1, h1, iz1)
            b.quad(ox0, 0f, oz0, ix0, -h0, iz0, ix1, -h1, iz1, ox1, 0f, oz1)
        }
        return b.build()
    }

    /** Stylized diamond feather shard */
    fun feather(): Mesh {
        val b = Builder()
        val tipY = 0.55f
        val baseY = -0.55f
        val w = 0.24f
        val t = 0.05f
        b.tri(0f, tipY, 0f, -w, 0.05f, t, w, 0.05f, t)
        b.tri(0f, baseY, 0f, w, 0.05f, t, -w, 0.05f, t)
        b.tri(0f, tipY, 0f, w, 0.05f, -t, -w, 0.05f, -t)
        b.tri(0f, baseY, 0f, -w, 0.05f, -t, w, 0.05f, -t)
        return b.build()
    }

    /** Sharp elongated impact spark shard */
    fun sparkShard(): Mesh {
        val b = Builder()
        val len = 0.85f
        val w = 0.14f
        b.tri(0f, len, 0f, -w, 0f, 0f, w, 0f, 0f)
        b.tri(0f, -len * 0.45f, 0f, w, 0f, 0f, -w, 0f, 0f)
        b.tri(0f, len, 0f, 0f, 0f, w, 0f, 0f, -w)
        b.tri(0f, -len * 0.45f, 0f, 0f, 0f, -w, 0f, 0f, w)
        return b.build()
    }

    /** Fiesta triangle pennant ("banderita") hanging downward */
    fun pennant(): Mesh {
        val b = Builder()
        val hw = 0.24f
        val t = 0.03f
        b.tri(-hw, 0f, t, hw, 0f, t, 0f, -0.48f, t)
        b.tri(hw, 0f, -t, -hw, 0f, -t, 0f, -0.48f, -t)
        return b.build()
    }

    /** Drooping tropical low-poly palm frond leaf extending along +Z */
    fun palmFrond(): Mesh {
        val b = Builder()
        // Base -> mid arch -> drooping tip
        b.tri(0f, 0f, 0f, -0.34f, 0.16f, 0.9f, 0.34f, 0.16f, 0.9f)
        b.quad(-0.34f, 0.16f, 0.9f, -0.26f, -0.10f, 1.75f, 0.26f, -0.10f, 1.75f, 0.34f, 0.16f, 0.9f)
        b.tri(-0.26f, -0.10f, 1.75f, 0f, -0.58f, 2.45f, 0.26f, -0.10f, 1.75f)
        return b.build()
    }

    /** 5-point chunky arcade dizzy star */
    fun star(): Mesh {
        val b = Builder()
        val pts = 5
        val outerR = 0.52f
        val innerR = 0.21f
        val depth = 0.14f
        for (i in 0 until pts * 2) {
            val a0 = (i.toFloat() / (pts * 2)) * 2f * PI.toFloat() - PI.toFloat() / 2f
            val a1 = ((i + 1).toFloat() / (pts * 2)) * 2f * PI.toFloat() - PI.toFloat() / 2f
            val r0 = if (i % 2 == 0) outerR else innerR
            val r1 = if ((i + 1) % 2 == 0) outerR else innerR
            val x0 = cos(a0) * r0; val y0 = sin(a0) * r0
            val x1 = cos(a1) * r1; val y1 = sin(a1) * r1
            b.tri(0f, 0f, depth, x0, y0, 0f, x1, y1, 0f)
            b.tri(0f, 0f, -depth, x1, y1, 0f, x0, y0, 0f)
        }
        return b.build()
    }

    /** Flat circular disc in XZ plane */
    fun disc(segments: Int = 14): Mesh {
        val b = Builder()
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            b.tri(0f, 0f, 0f, cos(a1) * 0.5f, 0f, sin(a1) * 0.5f, cos(a0) * 0.5f, 0f, sin(a0) * 0.5f)
        }
        return b.build()
    }

    /**
     * Sculpted ovoid/teardrop torso with puffed breast forward (+Z) and tapered rump backward (-Z).
     * Replaces the plain cube torso for a proud athletic gamecock silhouette.
     */
    fun roosterBody(rings: Int = 8, segments: Int = 12): Mesh {
        val b = Builder()
        fun sample(u: Float, v: Float): FloatArray {
            // u: 0 (rear tail tip) .. 1 (front breast peak)
            val zNorm = -0.58f + u * 1.18f
            val baseRad = sin(u * PI.toFloat())
            // Wider and deeper at the chest (u ~ 0.65), sleeker toward the tail (u ~ 0.2)
            val chestCurve = 0.72f + 0.36f * sin((u - 0.15f).coerceIn(0f, 1f) * PI.toFloat())
            val rx = baseRad * 0.44f * chestCurve
            val ry = baseRad * (0.42f + 0.10f * u) * chestCurve
            val yLift = (u - 0.5f) * 0.14f - (1f - u) * 0.04f
            val a = v * 2f * PI.toFloat()
            val x = cos(a) * rx
            var y = sin(a) * ry + yLift
            // Slight flat-tuck on underside and proud curve on breast
            if (sin(a) < 0f) y -= sin(a) * 0.05f * u
            return floatArrayOf(x, y, zNorm)
        }

        for (i in 0 until rings) {
            val u0 = i.toFloat() / rings
            val u1 = (i + 1).toFloat() / rings
            for (j in 0 until segments) {
                val v0 = j.toFloat() / segments
                val v1 = (j + 1).toFloat() / segments
                val p00 = sample(u0, v0)
                val p01 = sample(u0, v1)
                val p10 = sample(u1, v0)
                val p11 = sample(u1, v1)
                if (i == 0) {
                    b.tri(p00[0], p00[1], p00[2], p11[0], p11[1], p11[2], p10[0], p10[1], p10[2])
                } else if (i == rings - 1) {
                    b.tri(p00[0], p00[1], p00[2], p01[0], p01[1], p01[2], p10[0], p10[1], p10[2])
                } else {
                    b.quad(
                        p00[0], p00[1], p00[2],
                        p01[0], p01[1], p01[2],
                        p11[0], p11[1], p11[2],
                        p10[0], p10[1], p10[2]
                    )
                }
            }
        }
        return b.build()
    }

    /** Tapered curved neck column flaring at the base into layered hackle feathers. */
    fun roosterNeck(rings: Int = 5, segments: Int = 10): Mesh {
        val b = Builder()
        fun sample(u: Float, v: Float): FloatArray {
            val y = -0.32f + u * 0.68f
            val r = 0.31f * (1f - u * 0.42f) + (if (u < 0.25f) (0.25f - u) * 0.26f else 0f)
            val zOff = -0.06f + sin(u * PI.toFloat() * 0.85f) * 0.10f
            val a = v * 2f * PI.toFloat()
            // Subtle feather scalloping around the lower hackle collar
            val ruffle = if (u < 0.4f) (1f + 0.09f * cos(a * 5f)) else 1f
            return floatArrayOf(cos(a) * r * ruffle, y, sin(a) * r * ruffle * 1.06f + zOff)
        }
        for (i in 0 until rings) {
            val u0 = i.toFloat() / rings
            val u1 = (i + 1).toFloat() / rings
            for (j in 0 until segments) {
                val v0 = j.toFloat() / segments
                val v1 = (j + 1).toFloat() / segments
                val p00 = sample(u0, v0)
                val p01 = sample(u0, v1)
                val p10 = sample(u1, v0)
                val p11 = sample(u1, v1)
                b.quad(
                    p00[0], p00[1], p00[2],
                    p10[0], p10[1], p10[2],
                    p11[0], p11[1], p11[2],
                    p01[0], p01[1], p01[2]
                )
            }
        }
        return b.build()
    }

    /** Rounded slightly elongated head skull with smooth jawline tapering toward the beak. */
    fun roosterHead(rings: Int = 6, segments: Int = 10): Mesh {
        val b = Builder()
        for (i in 0 until rings) {
            val phi0 = (i.toFloat() / rings) * PI.toFloat()
            val phi1 = ((i + 1).toFloat() / rings) * PI.toFloat()
            val y0 = cos(phi0) * 0.28f; val sr0 = sin(phi0)
            val y1 = cos(phi1) * 0.28f; val sr1 = sin(phi1)
            for (j in 0 until segments) {
                val th0 = (j.toFloat() / segments) * 2f * PI.toFloat()
                val th1 = ((j + 1).toFloat() / segments) * 2f * PI.toFloat()
                fun pt(sr: Float, th: Float, y: Float): FloatArray {
                    val frontFactor = if (sin(th) > 0f) 1.18f else 0.94f
                    val cheekSquash = if (y < 0f) 0.88f else 1.0f
                    return floatArrayOf(cos(th) * sr * 0.26f * cheekSquash, y, sin(th) * sr * 0.28f * frontFactor)
                }
                val a = pt(sr0, th0, y0)
                val d = pt(sr1, th0, y1)
                val c = pt(sr1, th1, y1)
                val bx = pt(sr0, th1, y0)
                if (i == 0) b.tri(a[0], a[1], a[2], d[0], d[1], d[2], c[0], c[1], c[2])
                else if (i == rings - 1) b.tri(a[0], a[1], a[2], d[0], d[1], d[2], bx[0], bx[1], bx[2])
                else b.quad(a[0], a[1], a[2], d[0], d[1], d[2], c[0], c[1], c[2], bx[0], bx[1], bx[2])
            }
        }
        return b.build()
    }

    /**
     * Arched sickle tail plume feather curving upward and backward with tapered tip.
     * Oriented along +Y with curve arching back toward -Z.
     */
    fun tailPlume(segments: Int = 7): Mesh {
        val b = Builder()
        val len = 1.05f
        val maxW = 0.16f
        val thick = 0.045f
        for (i in 0 until segments) {
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments
            fun spine(u: Float): FloatArray {
                val y = sin(u * PI.toFloat() * 0.72f) * len
                val z = -u * u * 0.78f
                val w = sin(u * PI.toFloat() * 0.92f).coerceAtLeast(0.06f) * maxW * (1f - u * 0.25f)
                return floatArrayOf(y, z, w)
            }
            val s0 = spine(u0)
            val s1 = spine(u1)
            val x0 = s0[2]; val x1 = s1[2]
            // Right face
            b.quad(-x0, s0[0], s0[1] + thick, x0, s0[0], s0[1] + thick, x1, s1[0], s1[1] + thick, -x1, s1[0], s1[1] + thick)
            // Back face
            b.quad(x0, s0[0], s0[1] - thick, -x0, s0[0], s0[1] - thick, -x1, s1[0], s1[1] - thick, x1, s1[0], s1[1] - thick)
            // Side bevels
            b.quad(x0, s0[0], s0[1] + thick, x0, s0[0], s0[1] - thick, x1, s1[0], s1[1] - thick, x1, s1[0], s1[1] + thick)
            b.quad(-x0, s0[0], s0[1] - thick, -x0, s0[0], s0[1] + thick, -x1, s1[0], s1[1] + thick, -x1, s1[0], s1[1] - thick)
        }
        return b.build()
    }

    /**
     * Sculpted arched airfoil wing feather plate extending backward (-Z) and down slightly.
     * Thickness tapers toward the tip for a clean feathered silhouette.
     */
    fun wingBlade(): Mesh {
        val b = Builder()
        // Outer and inner profile points along Z (front shoulder +0.30 to back tip -0.62)
        val zPts = floatArrayOf(0.32f, 0.08f, -0.22f, -0.52f, -0.72f)
        val hPts = floatArrayOf(0.18f, 0.27f, 0.25f, 0.16f, 0.04f)
        val tPts = floatArrayOf(0.08f, 0.11f, 0.09f, 0.05f, 0.015f)
        val yOff = floatArrayOf(0.06f, 0.05f, -0.02f, -0.10f, -0.16f)
        for (i in 0 until zPts.size - 1) {
            val z0 = zPts[i]; val z1 = zPts[i + 1]
            val h0 = hPts[i]; val h1 = hPts[i + 1]
            val t0 = tPts[i]; val t1 = tPts[i + 1]
            val o0 = yOff[i]; val o1 = yOff[i + 1]
            // Outer (+X)
            b.quad(t0, o0 - h0, z0, t0, o0 + h0, z0, t1, o1 + h1, z1, t1, o1 - h1, z1)
            // Inner (-X)
            b.quad(-t0, o0 + h0, z0, -t0, o0 - h0, z0, -t1, o1 - h1, z1, -t1, o1 + h1, z1)
            // Top ridge
            b.quad(t0, o0 + h0, z0, -t0, o0 + h0, z0, -t1, o1 + h1, z1, t1, o1 + h1, z1)
            // Bottom ridge
            b.quad(-t0, o0 - h0, z0, t0, o0 - h0, z0, t1, o1 - h1, z1, -t1, o1 - h1, z1)
        }
        // Front shoulder cap
        b.quad(-tPts[0], yOff[0] - hPts[0], zPts[0], tPts[0], yOff[0] - hPts[0], zPts[0], tPts[0], yOff[0] + hPts[0], zPts[0], -tPts[0], yOff[0] + hPts[0], zPts[0])
        // Back tip cap
        val l = zPts.lastIndex
        b.quad(tPts[l], yOff[l] - hPts[l], zPts[l], -tPts[l], yOff[l] - hPts[l], zPts[l], -tPts[l], yOff[l] + hPts[l], zPts[l], tPts[l], yOff[l] + hPts[l], zPts[l])
        return b.build()
    }

    /** Slightly hooked raptor/gamecock upper beak pointing along +Z. */
    fun hookedBeak(): Mesh {
        val b = Builder()
        val w = 0.11f; val h = 0.10f
        val mx = 0.065f; val my = 0.055f; val mz = 0.18f; val myOff = -0.01f
        val tipY = -0.09f; val tipZ = 0.34f
        // Base to mid
        b.quad(-w, -h * 0.4f, 0f, w, -h * 0.4f, 0f, mx, myOff - my * 0.35f, mz, -mx, myOff - my * 0.35f, mz)
        b.quad(w, -h * 0.4f, 0f, 0f, h, 0f, 0f, myOff + my, mz, mx, myOff - my * 0.35f, mz)
        b.quad(0f, h, 0f, -w, -h * 0.4f, 0f, -mx, myOff - my * 0.35f, mz, 0f, myOff + my, mz)
        // Mid to hooked tip
        b.tri(-mx, myOff - my * 0.35f, mz, mx, myOff - my * 0.35f, mz, 0f, tipY, tipZ)
        b.tri(mx, myOff - my * 0.35f, mz, 0f, myOff + my, mz, 0f, tipY, tipZ)
        b.tri(0f, myOff + my, mz, -mx, myOff - my * 0.35f, mz, 0f, tipY, tipZ)
        return b.build()
    }

    /** Chunky 3-toed stylized chicken claw foot pointing forward (+Z) with rear spur toe (outward normals). */
    fun chickenFoot(): Mesh {
        val b = Builder()
        fun toe(xOff: Float, zLen: Float, angleRad: Float, width: Float) {
            val dx = sin(angleRad) * zLen
            val dz = cos(angleRad) * zLen
            val nx = cos(angleRad) * width
            val nz = -sin(angleRad) * width
            val h = 0.068f
            val th = 0.028f
            val baseX = xOff
            val baseZ = -0.02f
            val tipX = baseX + dx
            val tipZ = baseZ + dz
            val tipNx = nx * 0.48f
            val tipNz = nz * 0.48f

            // Top face (+Y normal)
            b.quad(
                baseX - nx, h, baseZ - nz,
                tipX - tipNx, th, tipZ - tipNz,
                tipX + tipNx, th, tipZ + tipNz,
                baseX + nx, h, baseZ + nz
            )
            // Bottom face (-Y normal)
            b.quad(
                baseX + nx, 0f, baseZ + nz,
                tipX + tipNx, 0f, tipZ + tipNz,
                tipX - tipNx, 0f, tipZ - tipNz,
                baseX - nx, 0f, baseZ - nz
            )
            // Right side (+nx normal)
            b.quad(
                baseX + nx, 0f, baseZ + nz,
                baseX + nx, h, baseZ + nz,
                tipX + tipNx, th, tipZ + tipNz,
                tipX + tipNx, 0f, tipZ + tipNz
            )
            // Left side (-nx normal)
            b.quad(
                baseX - nx, h, baseZ - nz,
                baseX - nx, 0f, baseZ - nz,
                tipX - tipNx, 0f, tipZ - tipNz,
                tipX - tipNx, th, tipZ - tipNz
            )
            // Front tip cap (outward along toe direction)
            b.quad(
                tipX - tipNx, 0f, tipZ - tipNz,
                tipX + tipNx, 0f, tipZ + tipNz,
                tipX + tipNx, th, tipZ + tipNz,
                tipX - tipNx, th, tipZ - tipNz
            )
            // Back heel cap
            b.quad(
                baseX + nx, 0f, baseZ + nz,
                baseX - nx, 0f, baseZ - nz,
                baseX - nx, h, baseZ - nz,
                baseX + nx, h, baseZ + nz
            )
        }
        toe(0f, 0.34f, 0f, 0.068f)
        toe(-0.045f, 0.28f, -0.54f, 0.056f)
        toe(0.045f, 0.28f, 0.54f, 0.056f)
        toe(0f, 0.19f, PI.toFloat(), 0.050f)
        // Central ankle ball joint
        val hw = 0.08f
        b.quad(-hw, 0f, hw, hw, 0f, hw, hw, 0.09f, hw, -hw, 0.09f, hw)
        b.quad(hw, 0f, -hw, -hw, 0f, -hw, -hw, 0.09f, -hw, hw, 0.09f, -hw)
        b.quad(-hw, 0f, -hw, -hw, 0f, hw, -hw, 0.09f, hw, -hw, 0.09f, -hw)
        b.quad(hw, 0f, hw, hw, 0f, -hw, hw, 0.09f, -hw, hw, 0.09f, hw)
        b.quad(-hw, 0.09f, hw, hw, 0.09f, hw, hw, 0.09f, -hw, -hw, 0.09f, -hw)
        return b.build()
    }

    /** Gable prism roof for the wooden chicken coop barn (centered, ridge along Z). */
    fun gableRoof(): Mesh {
        val b = Builder()
        val w = 0.5f; val h = 0.5f; val d = 0.5f
        // Left slope
        b.quad(-w, -h, d, 0f, h, d, 0f, h, -d, -w, -h, -d)
        // Right slope
        b.quad(0f, h, d, w, -h, d, w, -h, -d, 0f, h, -d)
        // Bottom
        b.quad(-w, -h, -d, w, -h, -d, w, -h, d, -w, -h, d)
        // Front gable
        b.tri(-w, -h, d, w, -h, d, 0f, h, d)
        // Back gable
        b.tri(w, -h, -d, -w, -h, -d, 0f, h, -d)
        return b.build()
    }
}
