package com.example.game.render

import android.opengl.GLES20
import android.opengl.Matrix
import com.example.game.RoosterElement
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Shared 3D elemental aura renderer used by ArenaRenderer, FarmRenderer, and RoosterTurntableView.
 * Renders unmistakable stylized burning flames, frost crystals, storm arcs, wind vortexes,
 * void shadow wisps, earth boulders, and solar emperor halos around blessed roosters.
 */
object ElementAuraDrawer {
    fun draw(
        element: RoosterElement,
        x: Float,
        y: Float,
        z: Float,
        t: Float,
        scale: Float = 1.0f,
        coneMesh: Mesh,
        sphereMesh: Mesh,
        ringMesh: Mesh,
        starMesh: Mesh,
        push: () -> Unit,
        pop: () -> Unit,
        top: () -> FloatArray,
        drawMesh: (
            mesh: Mesh, r: Float, g: Float, b: Float,
            emissive: Float, alpha: Float
        ) -> Unit
    ) {
        if (element == RoosterElement.NONE) return
        val c1 = element.primaryRgb
        val c2 = element.secondaryRgb

        GLES20.glDepthMask(false)
        when (element) {
            RoosterElement.FIRE -> {
                // Pulsing molten ground ring
                val p = 1.0f + sin(t * 7.5f) * 0.08f
                push()
                Matrix.translateM(top(), 0, x, y + 0.04f, z)
                Matrix.scaleM(top(), 0, 1.05f * p * scale, 0.35f, 1.05f * p * scale)
                drawMesh(ringMesh, c1[0], c1[1], c1[2], 1.0f, 0.72f)
                pop()

                // 6 flickering burning flame tongues climbing around the chicken!
                for (i in 0 until 6) {
                    val phase = t * 9.5f + i * 1.08f
                    val ang = i * (2f * PI.toFloat() / 6f) + sin(phase * 0.4f) * 0.25f
                    val dist = (0.58f + sin(phase * 0.7f) * 0.14f) * scale
                    val rise = ((t * 1.85f + i * 0.29f) % 1f)
                    val flameY = y + (0.28f + rise * 1.38f) * scale
                    val w = (0.36f + (1f - rise) * 0.22f) * scale
                    val h = (0.85f + abs(sin(phase)) * 0.45f) * scale
                    val alpha = (1f - rise * 0.78f).coerceIn(0.12f, 0.92f)
                    val isInner = i % 2 == 0
                    push()
                    Matrix.translateM(top(), 0, x + cos(ang) * dist, flameY, z + sin(ang) * dist)
                    Matrix.rotateM(top(), 0, sin(phase) * 14f, 0f, 0f, 1f)
                    Matrix.scaleM(top(), 0, w, h, w)
                    drawMesh(
                        coneMesh,
                        if (isInner) c2[0] else c1[0],
                        if (isInner) c2[1] else c1[1],
                        if (isInner) c2[2] else c1[2],
                        1.0f,
                        alpha
                    )
                    pop()
                }
            }

            RoosterElement.ICE -> {
                // Frosty floor ring
                push()
                Matrix.translateM(top(), 0, x, y + 0.04f, z)
                Matrix.rotateM(top(), 0, -t * 32f, 0f, 1f, 0f)
                Matrix.scaleM(top(), 0, 1.08f * scale, 0.35f, 1.08f * scale)
                drawMesh(ringMesh, c1[0], c1[1], c1[2], 0.95f, 0.68f)
                pop()

                // 4 floating faceted frost crystals orbiting gently
                for (i in 0 until 4) {
                    val ang = t * 1.9f + i * (PI.toFloat() / 2f)
                    val rad = 0.88f * scale
                    val cy = y + (0.95f + sin(t * 3.8f + i * 1.5f) * 0.22f) * scale
                    push()
                    Matrix.translateM(top(), 0, x + cos(ang) * rad, cy, z + sin(ang) * rad)
                    Matrix.rotateM(top(), 0, t * 120f + i * 45f, 0f, 1f, 0f)
                    Matrix.rotateM(top(), 0, 18f, 1f, 0f, 0f)
                    Matrix.scaleM(top(), 0, 0.24f * scale, 0.62f * scale, 0.24f * scale)
                    drawMesh(coneMesh, if (i % 2 == 0) c1[0] else c2[0], if (i % 2 == 0) c1[1] else c2[1], if (i % 2 == 0) c1[2] else c2[2], 0.95f, 0.85f)
                    pop()
                }
            }

            RoosterElement.LIGHTNING -> {
                // Electric crackling storm halo rings
                val jit = sin(t * 58f) * 0.08f * scale
                for (ri in 0..1) {
                    push()
                    Matrix.translateM(top(), 0, x + jit * (if (ri == 0) 1f else -1f), y + (0.85f + ri * 0.22f) * scale, z - jit)
                    Matrix.rotateM(top(), 0, t * (340f + ri * 140f) * (if (ri == 0) 1f else -1f), 0f, 1f, 0f)
                    Matrix.rotateM(top(), 0, if (ri == 0) 48f else -52f, 1f, 0f, 0f)
                    Matrix.scaleM(top(), 0, (1.02f + ri * 0.16f) * scale, 0.55f, (1.02f + ri * 0.16f) * scale)
                    val col = if (ri == 0) c1 else c2
                    drawMesh(ringMesh, col[0], col[1], col[2], 1.0f, 0.84f)
                    pop()
                }
                // Snapping spark stars
                for (i in 0 until 4) {
                    val ang = t * 5.2f + i * (PI.toFloat() / 2f)
                    val rad = (0.78f + sin(t * 28f + i * 2.1f) * 0.20f) * scale
                    val sy = y + (0.65f + (i % 2) * 0.65f + sin(t * 22f + i) * 0.18f) * scale
                    push()
                    Matrix.translateM(top(), 0, x + cos(ang) * rad, sy, z + sin(ang) * rad)
                    Matrix.rotateM(top(), 0, t * 420f + i * 90f, 0f, 1f, 0f)
                    Matrix.scaleM(top(), 0, 0.34f * scale, 0.34f * scale, 0.34f * scale)
                    drawMesh(starMesh, if (i % 2 == 0) c1[0] else c2[0], if (i % 2 == 0) c1[1] else c2[1], if (i % 2 == 0) c1[2] else c2[2], 1.0f, 0.94f)
                    pop()
                }
            }

            RoosterElement.WIND -> {
                // Double spiraling gale ribbons
                for (ri in 0..1) {
                    val rise = ((t * 1.15f + ri * 0.5f) % 1f)
                    val ry = y + (0.28f + rise * 1.45f) * scale
                    val rs = (1.18f - rise * 0.25f) * scale
                    val alpha = sin(rise * PI.toFloat()) * 0.78f
                    push()
                    Matrix.translateM(top(), 0, x, ry, z)
                    Matrix.rotateM(top(), 0, t * 380f * (if (ri == 0) 1f else -1f), 0f, 1f, 0f)
                    Matrix.rotateM(top(), 0, 14f * (if (ri == 0) 1f else -1f), 1f, 0f, 0f)
                    Matrix.scaleM(top(), 0, rs, 0.45f, rs)
                    val col = if (ri == 0) c1 else c2
                    drawMesh(ringMesh, col[0], col[1], col[2], 0.92f, alpha)
                    pop()
                }
                // Swirling wind orbs
                for (i in 0 until 3) {
                    val ang = t * 4.4f + i * (2f * PI.toFloat() / 3f)
                    val sy = y + (0.55f + sin(t * 4f + i * 2f) * 0.45f) * scale
                    push()
                    Matrix.translateM(top(), 0, x + cos(ang) * 0.92f * scale, sy, z + sin(ang) * 0.92f * scale)
                    Matrix.scaleM(top(), 0, 0.22f * scale, 0.14f * scale, 0.36f * scale)
                    drawMesh(sphereMesh, c2[0], c2[1], c2[2], 0.95f, 0.80f)
                    pop()
                }
            }

            RoosterElement.SHADOW -> {
                // Dark void ground eclipse ring
                push()
                Matrix.translateM(top(), 0, x, y + 0.05f, z)
                Matrix.rotateM(top(), 0, -t * 70f, 0f, 1f, 0f)
                Matrix.scaleM(top(), 0, 1.12f * scale, 0.45f, 1.12f * scale)
                drawMesh(ringMesh, c1[0], c1[1], c1[2], 0.95f, 0.78f)
                pop()

                // Rising dark-violet eclipse wisps
                for (i in 0 until 5) {
                    val rise = ((t * 1.1f + i * 0.2f) % 1f)
                    val ang = t * 1.5f + i * (2f * PI.toFloat() / 5f)
                    val wy = y + (0.25f + rise * 1.65f) * scale
                    val rad = (0.72f + rise * 0.18f) * scale
                    val alpha = sin(rise * PI.toFloat()) * 0.82f
                    val s = (0.34f - rise * 0.12f) * scale
                    push()
                    Matrix.translateM(top(), 0, x + cos(ang) * rad, wy, z + sin(ang) * rad)
                    Matrix.scaleM(top(), 0, s, s * 1.65f, s)
                    val col = if (i % 2 == 0) c1 else c2
                    drawMesh(sphereMesh, col[0], col[1], col[2], 0.88f, alpha)
                    pop()
                }
            }

            RoosterElement.EARTH -> {
                // Sturdy tectonic ground ring
                push()
                Matrix.translateM(top(), 0, x, y + 0.05f, z)
                Matrix.scaleM(top(), 0, 1.14f * scale, 0.48f, 1.14f * scale)
                drawMesh(ringMesh, c1[0], c1[1], c1[2], 0.48f, 0.76f)
                pop()

                // 4 orbiting golden-bronze earth shards
                for (i in 0 until 4) {
                    val ang = t * 1.35f + i * (PI.toFloat() / 2f)
                    val ey = y + (0.62f + sin(t * 2.6f + i * 1.4f) * 0.16f) * scale
                    push()
                    Matrix.translateM(top(), 0, x + cos(ang) * 0.96f * scale, ey, z + sin(ang) * 0.96f * scale)
                    Matrix.rotateM(top(), 0, t * 70f + i * 40f, 0.4f, 1f, 0.3f)
                    Matrix.scaleM(top(), 0, 0.30f * scale, 0.42f * scale, 0.28f * scale)
                    drawMesh(coneMesh, if (i % 2 == 0) c1[0] else c2[0], if (i % 2 == 0) c1[1] else c2[1], if (i % 2 == 0) c1[2] else c2[2], 0.42f, 0.92f)
                    pop()
                }
            }

            RoosterElement.SOLAR -> {
                // Radiant Sun Emperor dual crown halo + spinning solar spikes!
                val pulse = 1.0f + sin(t * 5.2f) * 0.08f
                push()
                Matrix.translateM(top(), 0, x, y + 0.05f, z)
                Matrix.rotateM(top(), 0, t * 48f, 0f, 1f, 0f)
                Matrix.scaleM(top(), 0, 1.26f * pulse * scale, 0.42f, 1.26f * pulse * scale)
                drawMesh(ringMesh, c1[0], c1[1], c1[2], 1.0f, 0.86f)
                pop()

                for (ri in 0..1) {
                    push()
                    Matrix.translateM(top(), 0, x, y + 1.06f * scale, z)
                    Matrix.rotateM(top(), 0, t * 92f * (if (ri == 0) 1f else -1f), 0f, 1f, 0f)
                    Matrix.rotateM(top(), 0, if (ri == 0) 68f else -68f, 1f, 0f, 0f)
                    Matrix.scaleM(top(), 0, 1.18f * pulse * scale, 0.45f, 1.18f * pulse * scale)
                    val col = if (ri == 0) c1 else c2
                    drawMesh(ringMesh, col[0], col[1], col[2], 1.0f, 0.84f)
                    pop()
                }

                // 6 glowing solar flare stars rising behind
                for (i in 0 until 6) {
                    val ang = t * 1.4f + i * (2f * PI.toFloat() / 6f)
                    val sy = y + (1.05f + sin(t * 3.8f + i) * 0.25f) * scale
                    push()
                    Matrix.translateM(top(), 0, x + cos(ang) * 1.08f * scale, sy, z + sin(ang) * 1.08f * scale)
                    Matrix.rotateM(top(), 0, t * 180f, 0f, 1f, 0f)
                    Matrix.scaleM(top(), 0, 0.30f * scale, 0.30f * scale, 0.30f * scale)
                    drawMesh(starMesh, c1[0], c1[1], c1[2], 1.0f, 0.94f)
                    pop()
                }
            }

            RoosterElement.NONE -> {}
        }
        GLES20.glDepthMask(true)
    }
}
