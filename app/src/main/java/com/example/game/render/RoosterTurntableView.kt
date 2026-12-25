package com.example.game.render

import android.content.Context
import android.graphics.PixelFormat
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.BreedAccessory
import com.example.game.RoosterBreed
import com.example.game.RoosterElement
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.sin

/**
 * Compact spinning 3D low-poly rooster turntable preview used in Coop & Hatch Reveal.
 */
class RoosterTurntableView(context: Context) : GLSurfaceView(context) {
    private val previewRenderer = RoosterPreviewRenderer()

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        setZOrderOnTop(true)
        preserveEGLContextOnPause = true
        setRenderer(previewRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun setBreed(breed: RoosterBreed, starLevel: Int, element: RoosterElement = RoosterElement.NONE) {
        previewRenderer.breed = breed
        previewRenderer.starLevel = starLevel
        previewRenderer.element = element
    }
}

private class RoosterPreviewRenderer : GLSurfaceView.Renderer {
    @Volatile var breed: RoosterBreed = com.example.game.BreedCatalog.PULA
    @Volatile var starLevel: Int = 1
    @Volatile var element: RoosterElement = RoosterElement.NONE

    private lateinit var shader: FlatShader
    private lateinit var roosterMeshes: RoosterMeshSet
    private lateinit var cylinderMesh: Mesh
    private lateinit var ringMesh: Mesh
    private lateinit var coneMesh: Mesh
    private lateinit var sphereMesh: Mesh
    private lateinit var starMesh: Mesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)
    private val stack = Array(10) { FloatArray(16) }
    private var stackTop = 0
    private var startNs = 0L

    private val lightDir = floatArrayOf(0.55f, 0.85f, 0.65f)
    private val fogColor = floatArrayOf(0.14f, 0.08f, 0.24f)

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader = FlatShader()
        roosterMeshes = RoosterMeshSet()
        cylinderMesh = MeshBuilder.cylinder(sides = 12)
        ringMesh = MeshBuilder.ring(segments = 24, inner = 0.78f, outer = 1.0f, height = 0.08f)
        coneMesh = MeshBuilder.cone(sides = 6)
        sphereMesh = MeshBuilder.sphere(rings = 5, segments = 8)
        starMesh = MeshBuilder.star()
        startNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 38f, aspect, 0.5f, 20f)
        Matrix.setLookAtM(viewMatrix, 0, 0f, 1.48f, 4.35f, 0f, 0.84f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
    }

    override fun onDrawFrame(gl: GL10?) {
        val t = (System.nanoTime() - startNs) / 1_000_000_000f
        val b = breed
        val stars = starLevel
        val el = element
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        shader.use()
        GLES20.glUniform3fv(shader.uLightDir, 1, lightDir, 0)
        GLES20.glUniform3f(shader.uCameraPos, 0f, 1.48f, 4.35f)
        GLES20.glUniform3fv(shader.uFogColor, 1, fogColor, 0)

        stackTop = 0

        // Glowing pedestal disc & rarity/element ring
        push()
        Matrix.translateM(top(), 0, 0f, 0.02f, 0f)
        Matrix.scaleM(top(), 0, 2.20f, 0.14f, 2.20f)
        drawMesh(cylinderMesh, 0.18f, 0.12f, 0.30f, specular = 0.45f)
        pop()

        push()
        Matrix.translateM(top(), 0, 0f, 0.10f, 0f)
        Matrix.rotateM(top(), 0, t * 40f, 0f, 1f, 0f)
        Matrix.scaleM(top(), 0, 1.18f, 1.0f, 1.18f)
        val rc = if (el != RoosterElement.NONE) el.primaryRgb else b.rarity.auraRgb
        drawMesh(ringMesh, rc[0], rc[1], rc[2], emissive = 0.9f)
        pop()

        if (stars >= 3) {
            push()
            Matrix.translateM(top(), 0, 0f, 0.16f, 0f)
            Matrix.scaleM(top(), 0, 1.38f, 0.8f, 1.38f)
            drawMesh(ringMesh, 1f, 0.86f, 0.18f, emissive = 0.85f, alpha = 0.72f)
            pop()
        }

        // Spinning detailed sculpted Rooster model
        val bob = sin(t * 3.4f) * 0.04f
        val flap = 14f + sin(t * 4.8f) * 14f

        push()
        Matrix.translateM(top(), 0, 0f, 0.97f + bob, 0f)
        Matrix.rotateM(top(), 0, t * 48f + 35f, 0f, 1f, 0f)
        Matrix.scaleM(top(), 0, 1.04f, 1.04f, 1.04f)
        RoosterModelDrawer.draw(
            meshes = roosterMeshes,
            breed = b,
            t = t,
            flash = 0f,
            rimAmt = if (el != RoosterElement.NONE) 0.72f else 0.42f,
            flapAngleDeg = flap,
            strideDeg = 0f,
            headPitchDeg = sin(t * 2.2f) * 5f,
            headYawDeg = sin(t * 1.5f) * 10f,
            tailWagDeg = sin(t * 2.6f) * 6f,
            push = ::push,
            pop = ::pop,
            top = ::top,
            drawMesh = { mesh, r, g, bl, fl, em, al, sp, rs, rr, rg, rb ->
                drawMesh(
                    mesh, r, g, bl, flash = fl, emissive = em, alpha = al, specular = sp, rimStrength = rs,
                    rimR = if (el != RoosterElement.NONE) el.primaryRgb[0] else rr,
                    rimG = if (el != RoosterElement.NONE) el.primaryRgb[1] else rg,
                    rimB = if (el != RoosterElement.NONE) el.primaryRgb[2] else rb
                )
            }
        )
        pop()

        if (el != RoosterElement.NONE) {
            ElementAuraDrawer.draw(
                element = el,
                x = 0f, y = 0.06f, z = 0f, t = t, scale = 1.06f,
                coneMesh = coneMesh, sphereMesh = sphereMesh, ringMesh = ringMesh, starMesh = starMesh,
                push = ::push, pop = ::pop, top = ::top,
                drawMesh = { mesh, r, g, bl, em, al -> drawMesh(mesh, r, g, bl, emissive = em, alpha = al) }
            )
        }
    }

    private fun push() {
        if (stackTop == 0) Matrix.setIdentityM(stack[0], 0)
        else System.arraycopy(stack[stackTop - 1], 0, stack[stackTop], 0, 16)
        stackTop++
    }

    private fun pop() {
        if (stackTop > 0) stackTop--
    }

    private fun top(): FloatArray = stack[stackTop - 1]

    private fun drawMesh(
        mesh: Mesh, r: Float, g: Float, b: Float,
        flash: Float = 0f,
        emissive: Float = 0f,
        alpha: Float = 1f,
        specular: Float = 0.18f,
        rimStrength: Float = 0.28f,
        rimR: Float = 1f,
        rimG: Float = 0.88f,
        rimB: Float = 0.55f
    ) {
        val m = top()
        System.arraycopy(m, 0, modelMatrix, 0, 16)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        normalMatrix[0] = modelMatrix[0]; normalMatrix[1] = modelMatrix[1]; normalMatrix[2] = modelMatrix[2]
        normalMatrix[3] = modelMatrix[4]; normalMatrix[4] = modelMatrix[5]; normalMatrix[5] = modelMatrix[6]
        normalMatrix[6] = modelMatrix[8]; normalMatrix[7] = modelMatrix[9]; normalMatrix[8] = modelMatrix[10]
        GLES20.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix3fv(shader.uNormalMatrix, 1, false, normalMatrix, 0)
        GLES20.glUniform3f(shader.uColor, r, g, b)
        GLES20.glUniform1f(shader.uFlash, flash)
        GLES20.glUniform1f(shader.uEmissive, emissive)
        GLES20.glUniform1f(shader.uSpecular, specular)
        GLES20.glUniform1f(shader.uRimStrength, rimStrength)
        GLES20.glUniform3f(shader.uRimColor, rimR, rimG, rimB)
        GLES20.glUniform1f(shader.uAlpha, alpha)
        mesh.draw(shader)
    }
}
