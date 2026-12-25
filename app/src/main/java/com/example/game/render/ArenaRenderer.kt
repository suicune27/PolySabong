package com.example.game.render

import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.ArenaTheme
import com.example.game.BreedAccessory
import com.example.game.FighterAction
import com.example.game.FighterState
import com.example.game.GameEngine
import com.example.game.GraphicsQuality
import com.example.game.HudSnapshot
import com.example.game.MatchPhase
import com.example.game.RenderSnapshot
import com.example.game.UltimateType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class ArenaRenderer(
    private val engine: GameEngine,
    private val onHudTick: (HudSnapshot) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var shader: FlatShader
    private lateinit var skyShader: SkyShader
    private lateinit var skyQuadBuffer: FloatBuffer

    private lateinit var boxMesh: Mesh
    private lateinit var octagonMesh: Mesh
    private lateinit var cylinderMesh: Mesh
    private lateinit var coneMesh: Mesh
    private lateinit var lightBeamMesh: Mesh
    private lateinit var sphereMesh: Mesh
    private lateinit var ringMesh: Mesh
    private lateinit var slashMesh: Mesh
    private lateinit var featherMesh: Mesh
    private lateinit var sparkMesh: Mesh
    private lateinit var pennantMesh: Mesh
    private lateinit var palmFrondMesh: Mesh
    private lateinit var starMesh: Mesh
    private lateinit var discMesh: Mesh
    private lateinit var roosterMeshes: RoosterMeshSet

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)

    private val stack = Array(14) { FloatArray(16) }
    private var stackTop = 0

    private var camTargetX = 0f
    private var camTargetY = 1.05f
    private var camTargetZ = 0f
    private var camPosX = 0f
    private var camPosY = 7.4f
    private var camPosZ = 12.2f

    private var lastFrameNs = 0L
    private var hudAccum = 0f

    // Material uniform cache to skip redundant GL state updates each frame
    private var uCacheValid = false
    private var cachedFlash = 0f
    private var cachedEmissive = 0f
    private var cachedSpecular = 0f
    private var cachedRimStrength = 0f
    private var cachedRimR = 0f
    private var cachedRimG = 0f
    private var cachedRimB = 0f
    private var cachedAlpha = 0f

    private val radToDeg = 57.29578f

    private val lightDir = floatArrayOf(0.55f, 0.85f, 0.45f)
    private val fogColor = floatArrayOf(0.24f, 0.13f, 0.30f)

    private val fiestaPalette = arrayOf(
        floatArrayOf(0.98f, 0.22f, 0.34f), // Crimson
        floatArrayOf(1.00f, 0.78f, 0.16f), // Gold
        floatArrayOf(0.08f, 0.86f, 0.96f), // Cyan
        floatArrayOf(1.00f, 0.44f, 0.16f), // Orange
        floatArrayOf(0.18f, 0.88f, 0.52f), // Emerald
        floatArrayOf(0.92f, 0.22f, 0.78f)  // Magenta
    )

    private data class Spectator(
        val angle: Float,
        val radius: Float,
        val yBase: Float,
        val color: FloatArray,
        val headColor: FloatArray,
        val phase: Float,
        val scale: Float
    )

    private data class AmbientEmber(
        val baseAngle: Float,
        val radius: Float,
        val speed: Float,
        val phase: Float,
        val color: FloatArray
    )

    private val embers: List<AmbientEmber> = List(26) { i ->
        AmbientEmber(
            baseAngle = (i / 26f) * 2f * PI.toFloat(),
            radius = 3.5f + (i % 6) * 1.65f,
            speed = 0.28f + (i % 4) * 0.08f,
            phase = i * 1.37f,
            color = if (i % 3 == 0) floatArrayOf(1.0f, 0.85f, 0.30f) else floatArrayOf(1.0f, 0.52f, 0.28f)
        )
    }

    private val spectators: List<Spectator> = buildList {
        val skins = arrayOf(
            floatArrayOf(0.92f, 0.73f, 0.56f),
            floatArrayOf(0.76f, 0.54f, 0.38f),
            floatArrayOf(0.96f, 0.82f, 0.66f),
            floatArrayOf(0.56f, 0.38f, 0.27f)
        )
        for (tier in 0..1) {
            val count = if (tier == 0) 28 else 38
            val radius = if (tier == 0) 11.9f else 14.9f
            val yBase = if (tier == 0) 0.72f else 1.50f
            for (i in 0 until count) {
                val angle = (i.toFloat() / count) * 2f * PI.toFloat() + tier * 0.14f
                add(
                    Spectator(
                        angle = angle,
                        radius = radius + ((i % 3) - 1) * 0.22f,
                        yBase = yBase,
                        color = fiestaPalette[(i + tier * 3) % fiestaPalette.size],
                        headColor = skins[(i * 3 + tier) % skins.size],
                        phase = i * 0.9f + tier * 1.7f,
                        scale = 0.92f + (i % 3) * 0.12f
                    )
                )
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader = FlatShader()
        skyShader = SkyShader()
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        skyQuadBuffer = ByteBuffer.allocateDirect(quad.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(quad); position(0) }

        boxMesh = MeshBuilder.box()
        octagonMesh = MeshBuilder.cylinder(sides = 8)
        cylinderMesh = MeshBuilder.cylinder(sides = 10)
        coneMesh = MeshBuilder.cone(sides = 6)
        lightBeamMesh = MeshBuilder.lightBeam(sides = 12)
        sphereMesh = MeshBuilder.sphere(rings = 5, segments = 8)
        ringMesh = MeshBuilder.ring(segments = 24, inner = 0.78f, outer = 1.0f, height = 0.08f)
        slashMesh = MeshBuilder.slashArc(segments = 12)
        featherMesh = MeshBuilder.feather()
        sparkMesh = MeshBuilder.sparkShard()
        pennantMesh = MeshBuilder.pennant()
        palmFrondMesh = MeshBuilder.palmFrond()
        starMesh = MeshBuilder.star()
        discMesh = MeshBuilder.disc(segments = 16)
        roosterMeshes = RoosterMeshSet()

        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        val fov = if (aspect < 1.0f) 56f else 46f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.5f, 118f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastFrameNs == 0L) 0.016f else ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNs = now

        engine.step(dt)
        hudAccum += dt
        if (hudAccum >= 0.033f) {
            hudAccum = 0f
            onHudTick(engine.snapshot())
        }

        val snap = engine.renderSnapshot()
        updateCamera(snap, dt)

        val theme = snap.arenaTheme
        GLES20.glClearColor(theme.fogRgb[0], theme.fogRgb[1], theme.fogRgb[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Dynamic Arena Gradient Sky Backdrop
        drawSkyGradient(theme)

        shader.use()
        uCacheValid = false
        GLES20.glUniform3fv(shader.uLightDir, 1, lightDir, 0)
        GLES20.glUniform3f(shader.uCameraPos, camPosX, camPosY, camPosZ)
        GLES20.glUniform3fv(shader.uFogColor, 1, theme.fogRgb, 0)

        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        engine.updateViewProjection(vpMatrix)

        drawBackdrop(snap.globalTime, theme)
        drawPalmTrees(snap.globalTime)
        drawArena(snap.globalTime, snap.crowdExcitement, theme, snap.ropeFlex)
        drawGroundDecals(snap)
        drawSpectators(snap.globalTime, snap.crowdExcitement, snap.phase)
        if (snap.graphicsQuality != GraphicsQuality.LOW) {
            drawGhosts(snap)
        }
        drawRoosterShadow(snap.p1)
        drawRoosterShadow(snap.p2)
        drawHypeAura(snap.p1, snap.globalTime)
        drawHypeAura(snap.p2, snap.globalTime)
        drawRooster(snap.p1, snap.globalTime)
        drawRooster(snap.p2, snap.globalTime)
        drawPowerUps(snap)
        drawDust(snap)
        drawFeathers(snap)
        drawSlashes(snap)
        drawProjectiles(snap)
        drawSparks(snap)
        drawShockwaves(snap)
        if (snap.graphicsQuality != GraphicsQuality.LOW) {
            drawAmbientEmbers(snap.globalTime, theme)
        }
        if (snap.graphicsQuality == GraphicsQuality.HIGH) {
            drawSpotlightBeams(snap.globalTime, snap.crowdExcitement, theme)
        }
    }

    private fun drawSkyGradient(theme: com.example.game.ArenaTheme) {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        skyShader.use()
        GLES20.glUniform3f(skyShader.uTopColor, theme.skyTop[0], theme.skyTop[1], theme.skyTop[2])
        GLES20.glUniform3f(skyShader.uMidColor, theme.skyMid[0], theme.skyMid[1], theme.skyMid[2])
        GLES20.glUniform3f(skyShader.uHorizonColor, theme.skyHorizon[0], theme.skyHorizon[1], theme.skyHorizon[2])
        GLES20.glEnableVertexAttribArray(skyShader.aPosition)
        GLES20.glVertexAttribPointer(skyShader.aPosition, 2, GLES20.GL_FLOAT, false, 0, skyQuadBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
    }

    private fun updateCamera(snap: RenderSnapshot, dt: Float) {
        val midX = (snap.p1.x + snap.p2.x) * 0.5f
        val midY = (snap.p1.y + snap.p2.y) * 0.5f
        val midZ = (snap.p1.z + snap.p2.z) * 0.5f
        val fighterDist = hypot(snap.p2.x - snap.p1.x, snap.p2.z - snap.p1.z)

        val targetPosX: Float
        val targetPosY: Float
        val targetPosZ: Float
        val lookX: Float
        val lookY: Float
        val lookZ: Float

        if (snap.phase == MatchPhase.MENU) {
            val orbit = snap.globalTime * 0.22f
            targetPosX = sin(orbit) * 16.5f
            targetPosZ = cos(orbit) * 16.5f
            targetPosY = 7.0f + sin(snap.globalTime * 0.4f) * 0.35f
            lookX = 0f
            lookY = 1.25f
            lookZ = 0f
        } else if (snap.phase == MatchPhase.ROUND_INTRO) {
            val sweep = sin(snap.globalTime * 1.15f)
            targetPosX = sweep * 4.8f
            targetPosZ = (6.8f + fighterDist * 0.55f - snap.cameraZoomBonus * 0.4f).coerceIn(5.8f, 11.4f)
            targetPosY = 2.65f + (fighterDist * 0.16f).coerceIn(0f, 1.4f)
            lookX = midX
            lookY = 1.05f
            lookZ = midZ
        } else if (snap.phase == MatchPhase.ROUND_KO) {
            val focus = if (snap.p1.action == FighterAction.KO) snap.p1 else snap.p2
            val fx = (focus.x * 0.65f + midX * 0.35f)
            val fz = (focus.z * 0.65f + midZ * 0.35f)
            val orbit = snap.globalTime * 0.85f
            targetPosX = fx + sin(orbit) * 7.8f
            targetPosZ = fz + cos(orbit) * 7.8f
            targetPosY = 3.4f + sin(snap.globalTime * 1.1f) * 0.3f
            lookX = fx
            lookY = 0.9f
            lookZ = fz
        } else if (snap.phase == MatchPhase.MATCH_OVER) {
            val champ = if (snap.p1.roundsWon >= 2) snap.p1 else snap.p2
            val orbit = snap.globalTime * 0.65f
            targetPosX = champ.x + sin(orbit) * 6.2f
            targetPosZ = champ.z + cos(orbit) * 6.2f
            targetPosY = 2.9f + sin(snap.globalTime * 0.9f) * 0.25f
            lookX = champ.x
            lookY = 1.15f + champ.y * 0.3f
            lookZ = champ.z
        } else {
            val distFactor = (fighterDist * 0.72f).coerceIn(0f, 5.4f)
            val baseDist = (10.6f + distFactor * 1.05f - snap.cameraZoomBonus).coerceIn(7.0f, 16.5f)
            val baseHeight = (5.1f + distFactor * 0.42f + midY * 0.32f - snap.cameraZoomBonus * 0.42f).coerceIn(3.2f, 8.8f)
            targetPosX = midX * 0.65f
            targetPosZ = midZ * 0.48f + baseDist
            targetPosY = baseHeight
            lookX = midX
            lookY = 1.05f + midY * 0.38f
            lookZ = midZ
        }

        val lerp = (dt * 5.8f).coerceAtMost(1f)
        camTargetX += (lookX - camTargetX) * lerp
        camTargetY += (lookY - camTargetY) * lerp
        camTargetZ += (lookZ - camTargetZ) * lerp
        camPosX += (targetPosX - camPosX) * lerp
        camPosY += (targetPosY - camPosY) * lerp
        camPosZ += (targetPosZ - camPosZ) * lerp

        val shake = snap.cameraShake
        val shakeX = if (shake > 0.01f) sin(snap.globalTime * 68f) * shake * 0.34f else 0f
        val shakeY = if (shake > 0.01f) cos(snap.globalTime * 54f) * shake * 0.26f else 0f

        Matrix.setLookAtM(
            viewMatrix, 0,
            camPosX + shakeX, camPosY + shakeY, camPosZ,
            camTargetX, camTargetY, camTargetZ,
            0f, 1f, 0f
        )
    }

    private fun drawBackdrop(t: Float, theme: com.example.game.ArenaTheme) {
        // Multi-layered themed sun / moon / synthwave disc + glowing halo ring
        push()
        Matrix.translateM(top(), 0, -7.5f, 11.2f, -38f)
        Matrix.rotateM(top(), 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(top(), 0, 19.5f, 1f, 19.5f)
        drawMesh(discMesh, theme.skyHorizon[0], theme.skyHorizon[1], theme.skyHorizon[2], emissive = 0.90f, alpha = 0.42f)
        pop()

        push()
        Matrix.translateM(top(), 0, -7.5f, 11.2f, -37.2f)
        Matrix.rotateM(top(), 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(top(), 0, 13.2f, 1f, 13.2f)
        drawMesh(discMesh, theme.ringInnerRgb[0], theme.ringInnerRgb[1], theme.ringInnerRgb[2], emissive = 0.95f)
        pop()

        // Drifting stylized low-poly sunset clouds
        for (i in 0 until 6) {
            val angle = (i / 6f) * 2f * PI.toFloat() + t * 0.025f
            val r = 30f + (i % 2) * 5f
            val cy = 11.6f + (i % 3) * 1.6f
            push()
            Matrix.translateM(top(), 0, cos(angle) * r, cy, sin(angle) * r)
            Matrix.rotateM(top(), 0, Math.toDegrees(-angle.toDouble()).toFloat(), 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 4.4f, 1.0f, 2.1f)
            drawMesh(sphereMesh, 1.0f, 0.72f, 0.62f, emissive = 0.45f, alpha = 0.85f)
            push()
            Matrix.translateM(top(), 0, 0.4f, 0.35f, 0.1f)
            Matrix.scaleM(top(), 0, 0.65f, 0.8f, 0.75f)
            drawMesh(sphereMesh, 1.0f, 0.86f, 0.74f, emissive = 0.55f, alpha = 0.85f)
            pop()
            pop()
        }

        // Layered low-poly mountain silhouettes
        val mountainCount = 14
        for (i in 0 until mountainCount) {
            val angle = (i.toFloat() / mountainCount) * 2f * PI.toFloat()
            val rad = 36.0f + (i % 3) * 4.5f
            val h = 6.2f + (i % 4) * 2.8f
            push()
            Matrix.translateM(top(), 0, cos(angle) * rad, h * 0.42f - 1.5f, sin(angle) * rad)
            Matrix.rotateM(top(), 0, i * 32f, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 14.5f + (i % 2) * 4f, h, 11.5f)
            val tint = if (i % 2 == 0) 0.24f else 0.18f
            drawMesh(coneMesh, tint, 0.13f, 0.34f, emissive = 0.14f)
            pop()
        }

        // Hanging glowing octagonal fiesta lanterns orbiting high overhead
        for (i in 0 until 8) {
            val a = (i.toFloat() / 8f) * 2f * PI.toFloat() + 0.39f
            val c = fiestaPalette[i % fiestaPalette.size]
            val lx = cos(a) * 10.6f
            val lz = sin(a) * 10.6f
            val bob = sin(t * 1.6f + i) * 0.08f
            push()
            Matrix.translateM(top(), 0, lx, 6.0f + bob, lz)
            // Lantern glow body
            push()
            Matrix.scaleM(top(), 0, 0.60f, 0.78f, 0.60f)
            drawMesh(octagonMesh, c[0], c[1], c[2], emissive = 0.90f)
            pop()
            // Gold top & bottom caps
            push()
            Matrix.translateM(top(), 0, 0f, 0.40f, 0f)
            Matrix.scaleM(top(), 0, 0.38f, 0.10f, 0.38f)
            drawMesh(octagonMesh, 1.0f, 0.84f, 0.22f, emissive = 0.25f)
            pop()
            push()
            Matrix.translateM(top(), 0, 0f, -0.40f, 0f)
            Matrix.scaleM(top(), 0, 0.34f, 0.10f, 0.34f)
            drawMesh(octagonMesh, 1.0f, 0.84f, 0.22f, emissive = 0.25f)
            pop()
            // Tassel
            push()
            Matrix.translateM(top(), 0, 0f, -0.66f, 0f)
            Matrix.scaleM(top(), 0, 0.09f, 0.38f, 0.09f)
            drawMesh(boxMesh, 1.0f, 0.82f, 0.18f, emissive = 0.45f)
            pop()
            pop()
        }
    }

    private fun drawPalmTrees(t: Float) {
        val treeAngles = floatArrayOf(0.55f, 1.48f, 2.38f, 3.65f, 4.72f, 5.65f)
        for ((idx, angle) in treeAngles.withIndex()) {
            val rad = 17.6f + (idx % 2) * 1.8f
            val tx = cos(angle) * rad
            val tz = sin(angle) * rad
            val sway = sin(t * 1.5f + idx * 1.3f) * 3.5f

            push()
            Matrix.translateM(top(), 0, tx, -0.8f, tz)
            Matrix.rotateM(top(), 0, Math.toDegrees(-angle.toDouble()).toFloat() + 180f, 0f, 1f, 0f)

            // Gently curving 5-segment trunk
            var curY = 0f
            var curZ = 0f
            for (seg in 0 until 5) {
                push()
                Matrix.translateM(top(), 0, 0f, curY + 0.65f, curZ)
                Matrix.rotateM(top(), 0, seg * 4.5f + sway * 0.25f, 1f, 0f, 0f)
                val thick = 0.56f - seg * 0.06f
                Matrix.scaleM(top(), 0, thick, 1.35f, thick)
                drawMesh(cylinderMesh, 0.46f, 0.28f, 0.15f)
                pop()
                curY += 1.24f
                curZ += seg * 0.08f
            }

            // Crown of 6 swaying drooping palm fronds
            push()
            Matrix.translateM(top(), 0, 0f, curY + 0.1f, curZ + 0.1f)
            for (f in 0 until 6) {
                push()
                Matrix.rotateM(top(), 0, f * 60f, 0f, 1f, 0f)
                Matrix.rotateM(top(), 0, -14f + sway, 1f, 0f, 0f)
                Matrix.scaleM(top(), 0, 1.35f, 1.15f, 1.35f)
                val g = if (f % 2 == 0) 0.58f else 0.46f
                drawMesh(palmFrondMesh, 0.14f, g, 0.24f, specular = 0.12f)
                pop()
            }
            pop()

            pop()
        }
    }

    private fun drawArena(t: Float, excitement: Float, theme: com.example.game.ArenaTheme, ropeFlex: FloatArray) {
        // Themed courtyard base
        push()
        Matrix.translateM(top(), 0, 0f, -1.2f, 0f)
        Matrix.scaleM(top(), 0, 74f, 0.6f, 74f)
        drawMesh(cylinderMesh, theme.groundRgb[0], theme.groundRgb[1], theme.groundRgb[2])
        pop()

        // Tiered HOLLOW bleacher rings strictly OUTSIDE the fighting pit (so they never cover the floor or chickens!)
        push()
        Matrix.translateM(top(), 0, 0f, -0.25f, 0f)
        Matrix.scaleM(top(), 0, 13.6f, 16.0f, 13.6f)
        drawMesh(ringMesh, theme.deckRgb[0] * 0.72f, theme.deckRgb[1] * 0.72f, theme.deckRgb[2] * 0.72f)
        pop()

        push()
        Matrix.translateM(top(), 0, 0f, 0.05f, 0f)
        Matrix.scaleM(top(), 0, 16.8f, 28.0f, 16.8f)
        drawMesh(ringMesh, theme.deckRgb[0] * 0.56f, theme.deckRgb[1] * 0.56f, theme.deckRgb[2] * 0.56f)
        pop()

        // Raised Octagonal Deck Skirt (top at y = -0.02f)
        push()
        Matrix.translateM(top(), 0, 0f, -0.47f, 0f)
        Matrix.scaleM(top(), 0, 19.6f, 0.90f, 19.6f)
        drawMesh(octagonMesh, theme.deckRgb[0], theme.deckRgb[1], theme.deckRgb[2], specular = 0.24f)
        pop()

        // Decorative carved trim collar around deck edge (top at y = +0.025f, strictly outside pit floor)
        push()
        Matrix.translateM(top(), 0, 0f, -0.015f, 0f)
        Matrix.scaleM(top(), 0, 9.65f, 0.95f, 9.65f)
        drawMesh(ringMesh, theme.ringInnerRgb[0], theme.ringInnerRgb[1], theme.ringInnerRgb[2], specular = 0.55f, rimStrength = 0.25f)
        pop()

        // Fighting Pit Floor (top sits cleanly at y = 0.00f)
        push()
        Matrix.translateM(top(), 0, 0f, -0.04f, 0f)
        Matrix.scaleM(top(), 0, 18.2f, 0.08f, 18.2f)
        drawMesh(octagonMesh, theme.floorRgb[0], theme.floorRgb[1], theme.floorRgb[2], specular = if (theme == com.example.game.ArenaTheme.CYBER) 0.4f else 0.08f)
        pop()

        // 8-Ray Sunburst / Dojo / Cyber Grid Arena Floor Inlay Pattern
        val cyberGlow = if (theme == com.example.game.ArenaTheme.CYBER) 0.58f else 0.08f
        for (i in 0 until 8) {
            push()
            Matrix.rotateM(top(), 0, i * 45f, 0f, 1f, 0f)
            Matrix.translateM(top(), 0, 0f, 0.005f, 4.85f)
            Matrix.scaleM(top(), 0, 0.48f, 0.010f, 3.85f)
            drawMesh(boxMesh, theme.inlayRgb[0], theme.inlayRgb[1], theme.inlayRgb[2], emissive = cyberGlow)
            pop()
        }

        // Painted Arena Center Rings (flush decals sitting at y = 0.006f..0.016f)
        push()
        Matrix.translateM(top(), 0, 0f, 0.006f, 0f)
        Matrix.scaleM(top(), 0, 6.80f, 0.14f, 6.80f)
        drawMesh(ringMesh, theme.ringOuterRgb[0], theme.ringOuterRgb[1], theme.ringOuterRgb[2], emissive = cyberGlow * 0.8f)
        pop()

        push()
        Matrix.translateM(top(), 0, 0f, 0.009f, 0f)
        Matrix.scaleM(top(), 0, 2.85f, 0.14f, 2.85f)
        drawMesh(ringMesh, theme.ringInnerRgb[0], theme.ringInnerRgb[1], theme.ringInnerRgb[2], specular = 0.45f, emissive = 0.18f + cyberGlow * 0.6f)
        pop()

        // 8 Corner Posts, dual ropes, overhead string lights & fiesta banderitas
        val postRadius = 9.05f
        for (i in 0 until 8) {
            val a0 = (i.toFloat() / 8f) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / 8f) * 2f * PI.toFloat()
            val px = cos(a0) * postRadius
            val pz = sin(a0) * postRadius
            val nx = cos(a1) * postRadius
            val nz = sin(a1) * postRadius

            // Post with metallic base collar
            push()
            Matrix.translateM(top(), 0, px, 1.48f, pz)
            Matrix.scaleM(top(), 0, 0.28f, 3.05f, 0.28f)
            drawMesh(cylinderMesh, theme.postRgb[0], theme.postRgb[1], theme.postRgb[2], specular = 0.25f)
            pop()
            push()
            Matrix.translateM(top(), 0, px, 0.14f, pz)
            Matrix.scaleM(top(), 0, 0.40f, 0.24f, 0.40f)
            drawMesh(cylinderMesh, 0.98f, 0.78f, 0.18f, specular = 0.65f)
            pop()

            // Post glowing festival orb cap
            push()
            Matrix.translateM(top(), 0, px, 3.08f, pz)
            Matrix.scaleM(top(), 0, 0.44f, 0.44f, 0.44f)
            val postColor = fiestaPalette[i % fiestaPalette.size]
            drawMesh(sphereMesh, postColor[0], postColor[1], postColor[2], emissive = 0.55f, specular = 0.45f)
            pop()

            // Overhead diagonal arch bamboo pole holding string lights
            push()
            Matrix.translateM(top(), 0, px * 1.15f, 4.15f, pz * 1.15f)
            Matrix.scaleM(top(), 0, 0.14f, 2.5f, 0.14f)
            drawMesh(cylinderMesh, 0.62f, 0.45f, 0.22f)
            pop()

            // Dual arena ropes between posts (elastic outward flex + glow on bounce!)
            val mx = (px + nx) * 0.5f
            val mz = (pz + nz) * 0.5f
            val segLen = hypot(nx - px, nz - pz)
            val segAngle = Math.toDegrees(atan2((nx - px).toDouble(), (nz - pz).toDouble())).toFloat()
            val flexVal = if (i < ropeFlex.size) ropeFlex[i] else 0f
            val midDist = hypot(mx, mz).coerceAtLeast(0.001f)
            val outX = mx / midDist
            val outZ = mz / midDist
            val flexOffset = if (flexVal > 0.001f) {
                (sin(t * 28f) * 0.34f + 0.44f) * flexVal
            } else 0f

            for (ropeIdx in 0..1) {
                val ry = (if (ropeIdx == 0) 0.72f else 1.50f) + flexOffset * 0.14f
                push()
                Matrix.translateM(top(), 0, mx + outX * flexOffset, ry, mz + outZ * flexOffset)
                Matrix.rotateM(top(), 0, segAngle, 0f, 1f, 0f)
                Matrix.scaleM(top(), 0, 0.09f + flexVal * 0.045f, 0.09f + flexVal * 0.045f, segLen * (1f + flexVal * 0.03f))
                if (ropeIdx == 0) {
                    drawMesh(boxMesh, 0.98f, 0.88f, 0.68f, emissive = flexVal * 0.65f)
                } else {
                    drawMesh(boxMesh, 0.92f, 0.20f, 0.24f, emissive = flexVal * 0.85f)
                }
                pop()
            }

            // Fiesta pennant flags ("banderitas") gently rippling in the sunset breeze
            val flagCount = 5
            for (f in 0 until flagCount) {
                val u = (f + 0.5f) / flagCount
                val fx = px + (nx - px) * u
                val fz = pz + (nz - pz) * u
                val fc = fiestaPalette[(i * 2 + f) % fiestaPalette.size]
                val sway = sin(t * 3.8f + i * 1.1f + f * 0.7f) * (10f + excitement * 14f)
                push()
                Matrix.translateM(top(), 0, fx, 2.66f - sin(u * PI.toFloat()) * 0.20f, fz)
                Matrix.rotateM(top(), 0, segAngle + 90f, 0f, 1f, 0f)
                Matrix.rotateM(top(), 0, sway, 1f, 0f, 0f)
                Matrix.scaleM(top(), 0, 0.98f, 0.98f, 0.98f)
                drawMesh(pennantMesh, fc[0], fc[1], fc[2], emissive = 0.28f)
                pop()
            }

            // Rope line holding banderitas
            push()
            Matrix.translateM(top(), 0, mx, 2.64f, mz)
            Matrix.rotateM(top(), 0, segAngle, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 0.04f, 0.04f, segLen)
            drawMesh(boxMesh, 0.98f, 0.92f, 0.82f)
            pop()
        }
    }

    private fun drawSpectators(t: Float, excitement: Float, phase: MatchPhase) {
        val waveActive = excitement > 0.35f ||
            phase == MatchPhase.ROUND_INTRO ||
            phase == MatchPhase.ROUND_KO ||
            phase == MatchPhase.MATCH_OVER
        val bounceSpeed = 4.2f + excitement * 8.2f
        val bounceAmp = 0.08f + excitement * 0.30f
        for ((idx, s) in spectators.withIndex()) {
            val wavePulse = if (waveActive) sin(t * 4.5f - s.angle * 2.0f).coerceAtLeast(0f) else 0f
            val waveHeight = wavePulse * wavePulse * (0.48f + excitement * 0.35f)
            val bounce = abs(sin(t * bounceSpeed + s.phase)) * bounceAmp + waveHeight
            val sx = cos(s.angle) * s.radius
            val sz = sin(s.angle) * s.radius
            val faceDeg = Math.toDegrees(atan2(-sx.toDouble(), -sz.toDouble())).toFloat()

            push()
            Matrix.translateM(top(), 0, sx, s.yBase + bounce, sz)
            Matrix.rotateM(top(), 0, faceDeg, 0f, 1f, 0f)

            // Torso block
            push()
            Matrix.scaleM(top(), 0, 0.56f * s.scale, 0.72f * s.scale, 0.42f * s.scale)
            drawMesh(boxMesh, s.color[0], s.color[1], s.color[2])
            pop()

            // Head block
            push()
            Matrix.translateM(top(), 0, 0f, 0.58f * s.scale, 0f)
            Matrix.scaleM(top(), 0, 0.36f * s.scale, 0.36f * s.scale, 0.36f * s.scale)
            drawMesh(boxMesh, s.headColor[0], s.headColor[1], s.headColor[2])
            pop()

            // Cheering little waving arms boosted by stadium Mexican wave!
            val armWave = if (wavePulse > 0.25f) {
                34f + sin(t * 15f + s.phase) * 26f
            } else if (excitement > 0.4f) {
                sin(t * 14f + s.phase) * 32f
            } else {
                10f
            }
            for (side in -1..1 step 2) {
                push()
                Matrix.translateM(top(), 0, side * 0.36f * s.scale, 0.28f * s.scale, 0f)
                Matrix.rotateM(top(), 0, side * (120f + armWave), 0f, 0f, 1f)
                Matrix.translateM(top(), 0, 0f, 0.18f * s.scale, 0f)
                Matrix.scaleM(top(), 0, 0.14f * s.scale, 0.36f * s.scale, 0.14f * s.scale)
                drawMesh(boxMesh, s.headColor[0], s.headColor[1], s.headColor[2])
                pop()
            }

            // Occasional camera-flash strobe sparkle in the crowd when excited!
            if (excitement > 0.65f && ((t * 12f).toInt() + idx * 7) % 37 == 0) {
                push()
                Matrix.translateM(top(), 0, 0f, 0.45f * s.scale, 0.38f)
                Matrix.scaleM(top(), 0, 0.48f, 0.48f, 0.48f)
                drawMesh(starMesh, 1.0f, 0.98f, 0.88f, emissive = 1.0f)
                pop()
            }

            pop()
        }
    }

    private fun drawGhosts(snap: RenderSnapshot) {
        if (snap.ghosts.isEmpty()) return
        GLES20.glDepthMask(false)
        for (g in snap.ghosts) {
            val alpha = (g.life / g.maxLife).coerceIn(0f, 1f) * 0.44f
            val yawDeg = g.yaw * radToDeg
            push()
            Matrix.translateM(top(), 0, g.x, g.y + 0.86f, g.z)
            Matrix.rotateM(top(), 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, g.pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(top(), 0, g.rollDeg, 0f, 0f, 1f)
            // Sculpted Naruto shadow-clone silhouette (torso + head + swept tail)
            push()
            Matrix.scaleM(top(), 0, 1.04f, 0.96f, 1.06f)
            drawMesh(roosterMeshes.body, g.r, g.g, g.b, emissive = 0.92f, alpha = alpha)
            pop()
            push()
            Matrix.translateM(top(), 0, 0f, 0.72f, 0.38f)
            drawMesh(roosterMeshes.head, g.r, g.g, g.b, emissive = 0.95f, alpha = alpha)
            pop()
            push()
            Matrix.translateM(top(), 0, 0f, 0.16f, -0.44f)
            Matrix.rotateM(top(), 0, -10f - g.wingSweepDeg * 0.2f, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, 0.95f, 1.05f, 1.05f)
            drawMesh(roosterMeshes.tailPlume, g.r, g.g, g.b, emissive = 0.95f, alpha = alpha * 0.85f)
            pop()
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawHypeAura(f: FighterState, t: Float) {
        if (f.action == FighterAction.KO) return
        val isHighRarity = f.breed.rarity == com.example.game.BreedRarity.LEGEND || f.breed.rarity == com.example.game.BreedRarity.EPIC
        val fullHype = f.hype >= 100f
        val chakraActive = f.chakraAuraTimer > 0.01f
        val diving = f.action == FighterAction.METEOR_DIVE
        val kicking = f.action == FighterAction.KUNG_FU_KICK
        val el = f.element
        val hasEl = el != com.example.game.RoosterElement.NONE
        if (!fullHype && !isHighRarity && !chakraActive && !diving && !kicking && !hasEl && f.action != FighterAction.GUARD) return

        val pulse = 1.0f + sin(t * 11f) * 0.14f
        val ac = when {
            kicking -> f.activeUltimate.rgb
            diving -> floatArrayOf(1.0f, 0.56f, 0.10f)
            chakraActive -> floatArrayOf(0.16f, 0.96f, 1.0f)
            hasEl -> el.primaryRgb
            else -> f.breed.rarity.auraRgb
        }
        GLES20.glDepthMask(false)

        if (hasEl) {
            ElementAuraDrawer.draw(
                element = el,
                x = f.x,
                y = f.y,
                z = f.z,
                t = t,
                scale = 1.0f,
                ringMesh = ringMesh,
                coneMesh = coneMesh,
                sphereMesh = sphereMesh,
                starMesh = starMesh,
                push = ::push,
                pop = ::pop,
                top = ::top,
                drawMesh = { mesh, r, g, b, em, al ->
                    drawMesh(mesh, r, g, b, emissive = em, alpha = al)
                }
            )
        }

        if (fullHype || isHighRarity) {
            push()
            Matrix.translateM(top(), 0, f.x, 0.08f, f.z)
            Matrix.rotateM(top(), 0, t * (if (fullHype) 180f else 65f), 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, (if (fullHype) 1.48f else 1.12f) * pulse, 1.5f, (if (fullHype) 1.48f else 1.12f) * pulse)
            drawMesh(ringMesh, ac[0], ac[1], ac[2], emissive = 0.98f, alpha = if (fullHype) 0.86f else 0.45f)
            pop()
        }

        // Unique 3D ultimate jutsu visuals per accessory archetype!
        if (kicking) {
            val prog = (1f - (f.actionTimer / f.actionDuration.coerceAtLeast(0.01f))).coerceIn(0f, 1f)
            when (f.activeUltimate) {
                UltimateType.BLAZING_FLURRY -> {
                    for (ri in 0..2) {
                        val rScale = (1.35f + ri * 0.36f) * pulse
                        push()
                        Matrix.translateM(top(), 0, f.x, f.y + 0.65f + ri * 0.32f, f.z)
                        Matrix.rotateM(top(), 0, t * (480f + ri * 140f) * if (ri % 2 == 0) 1f else -1f, 0f, 1f, 0f)
                        Matrix.rotateM(top(), 0, 20f * (ri - 1), 1f, 0f, 0f)
                        Matrix.scaleM(top(), 0, rScale, 1.9f, rScale)
                        drawMesh(ringMesh, 1.0f, 0.28f + ri * 0.22f, 0.08f, emissive = 1.0f, alpha = 0.84f)
                        pop()
                    }
                    push()
                    Matrix.translateM(top(), 0, f.x, f.y + 0.95f, f.z)
                    Matrix.rotateM(top(), 0, t * 560f, 0f, 1f, 0f)
                    Matrix.scaleM(top(), 0, 1.75f * pulse, 1.95f, 1.75f * pulse)
                    drawMesh(coneMesh, 1.0f, 0.46f, 0.10f, emissive = 1.0f, alpha = 0.40f)
                    pop()
                }
                UltimateType.SOLAR_NOVA -> {
                    val domeScale = 1.8f + sin(prog * PI.toFloat()) * 2.2f
                    push()
                    Matrix.translateM(top(), 0, f.x, f.y + 0.95f, f.z)
                    Matrix.scaleM(top(), 0, domeScale, domeScale, domeScale)
                    drawMesh(sphereMesh, 1.0f, 0.84f, 0.16f, emissive = 1.0f, alpha = 0.34f)
                    pop()
                    for (side in -1..1 step 2) {
                        push()
                        Matrix.translateM(top(), 0, f.x, f.y + 0.95f, f.z)
                        Matrix.rotateM(top(), 0, t * 320f * side, 0f, 1f, 0f)
                        Matrix.rotateM(top(), 0, side * 42f, 1f, 0f, 0f)
                        Matrix.scaleM(top(), 0, (1.9f + prog * 1.1f) * pulse, 2.0f, (1.9f + prog * 1.1f) * pulse)
                        drawMesh(ringMesh, 1.0f, 0.92f, 0.30f, emissive = 1.0f, alpha = 0.88f)
                        pop()
                    }
                }
                UltimateType.THUNDER_BLINK -> {
                    val jitter = sin(t * 90f) * 0.22f
                    for (ri in 0..2) {
                        push()
                        Matrix.translateM(top(), 0, f.x + jitter * (ri - 1), f.y + 0.95f, f.z - jitter)
                        Matrix.rotateM(top(), 0, t * (620f + ri * 180f), ri * 0.5f, 1f, 0.4f)
                        Matrix.rotateM(top(), 0, 62f * (ri - 1), 1f, 0f, 1f)
                        Matrix.scaleM(top(), 0, (1.42f + ri * 0.30f) * pulse, 1.6f, (1.42f + ri * 0.30f) * pulse)
                        drawMesh(ringMesh, 0.08f, 0.96f, 1.0f, emissive = 1.0f, alpha = 0.92f)
                        pop()
                    }
                    push()
                    Matrix.translateM(top(), 0, f.x, f.y + 0.98f, f.z)
                    Matrix.rotateM(top(), 0, t * 720f, 0f, 1f, 0f)
                    Matrix.scaleM(top(), 0, 2.2f * pulse, 0.32f, 2.2f * pulse)
                    drawMesh(starMesh, 0.55f, 0.98f, 1.0f, emissive = 1.0f, alpha = 0.78f)
                    pop()
                }
                UltimateType.RASEN_CYCLONE -> {
                    for (ri in 0..3) {
                        val spin = t * 680f * (if (ri % 2 == 0) 1f else -1f)
                        val rScale = (1.15f + ri * 0.30f) * pulse
                        push()
                        Matrix.translateM(top(), 0, f.x, f.y + 0.35f + ri * 0.36f, f.z)
                        Matrix.rotateM(top(), 0, spin, 0f, 1f, 0f)
                        Matrix.rotateM(top(), 0, if (ri % 2 == 0) 28f else -28f, 1f, 0f, 0f)
                        Matrix.scaleM(top(), 0, rScale, 2.0f, rScale)
                        val useCyan = ri % 2 == 1
                        drawMesh(
                            ringMesh,
                            if (useCyan) 0.14f else 0.76f,
                            if (useCyan) 0.94f else 0.34f,
                            1.0f,
                            emissive = 1.0f,
                            alpha = 0.88f
                        )
                        pop()
                    }
                }
            }
        } else if (fullHype || chakraActive || diving) {
            // Swirling Naruto-style diagonal chakra energy ribbons around body during dashes/flips/dives!
            val auraScale = if (diving) 1.45f else 1.24f
            val auraAlpha = if (fullHype || diving) 0.82f else (f.chakraAuraTimer * 1.4f).coerceIn(0f, 0.72f)
            push()
            Matrix.translateM(top(), 0, f.x, f.y + 0.92f, f.z)
            Matrix.rotateM(top(), 0, t * 420f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, 56f, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, auraScale * pulse, 1.8f, auraScale * pulse)
            drawMesh(ringMesh, ac[0], ac[1], ac[2], emissive = 1.0f, alpha = auraAlpha)
            pop()

            push()
            Matrix.translateM(top(), 0, f.x, f.y + 0.92f, f.z)
            Matrix.rotateM(top(), 0, -t * 500f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, -52f, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, (auraScale * 0.86f) * pulse, 1.5f, (auraScale * 0.86f) * pulse)
            drawMesh(ringMesh, f.breed.accentRgb[0], f.breed.accentRgb[1], f.breed.accentRgb[2], emissive = 1.0f, alpha = auraAlpha * 0.88f)
            pop()
        }

        // Fiery meteor shroud cone while slamming down!
        if (diving && f.vy < 1f) {
            push()
            Matrix.translateM(top(), 0, f.x, f.y + 0.95f, f.z)
            Matrix.rotateM(top(), 0, 180f, 1f, 0f, 0f)
            Matrix.rotateM(top(), 0, t * 480f, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 1.8f, 2.3f, 1.8f)
            drawMesh(coneMesh, 1.0f, 0.50f, 0.08f, emissive = 1.0f, alpha = 0.52f)
            pop()
        }

        // Glowing cyan substitution-ready barrier bubble when Guarding!
        if (f.action == FighterAction.GUARD) {
            push()
            Matrix.translateM(top(), 0, f.x, 0.95f + f.y, f.z)
            Matrix.scaleM(top(), 0, 1.98f * pulse, 1.98f * pulse, 1.98f * pulse)
            drawMesh(sphereMesh, 0.18f, 0.94f, 1.0f, emissive = 0.96f, alpha = 0.36f)
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawRoosterShadow(f: FighterState) {
        val heightScale = (1f - f.y * 0.14f).coerceIn(0.42f, 1.0f)
        val alpha = (0.46f - f.y * 0.08f).coerceIn(0.14f, 0.46f)
        push()
        Matrix.translateM(top(), 0, f.x, 0.022f, f.z)
        Matrix.scaleM(top(), 0, 1.56f * heightScale, 1f, 1.56f * heightScale)
        drawMesh(discMesh, 0.08f, 0.04f, 0.12f, alpha = alpha)
        pop()
    }

    private fun drawRooster(f: FighterState, t: Float) {
        val breed = f.breed
        val flash = (f.hitFlashTimer / 0.16f).coerceIn(0f, 1f)
        val yawDeg = f.yaw * radToDeg
        val el = f.element
        val hasEl = el != com.example.game.RoosterElement.NONE
        val rimAmt = when {
            f.hype >= 100f || f.chakraAuraTimer > 0f -> 0.82f
            hasEl -> 0.72f
            else -> 0.36f
        }

        // Smooth spring-damped parkour pose combined with action accents
        var pitchDeg = f.leanPitch + f.flipPitch
        var spinDeg = 0f
        var rollDeg = f.leanRoll
        var bodyBob = sin(f.walkCycle * 2f) * if (f.action == FighterAction.MOVE) 0.09f else 0.028f
        val sq = f.landingSquash
        var squashY = (1.0f - sq).coerceIn(0.72f, 1.28f)
        var squashXZ = (1.0f + sq * 0.65f).coerceIn(0.82f, 1.24f)

        when (f.action) {
            FighterAction.PECK -> {
                val p = 1f - (f.actionTimer / f.actionDuration.coerceAtLeast(0.01f))
                pitchDeg += sin(p * PI.toFloat()) * 40f
                squashXZ *= 1.0f + sin(p * PI.toFloat()) * 0.08f
                squashY *= 1.0f - sin(p * PI.toFloat()) * 0.07f
                bodyBob = -0.05f * sin(p * PI.toFloat())
            }
            FighterAction.DASH -> {
                rollDeg += 14f * sin(t * 28f)
                squashXZ *= 0.92f
                squashY *= 1.10f
            }
            FighterAction.KUNG_FU_KICK -> {
                val p = 1f - (f.actionTimer / f.actionDuration.coerceAtLeast(0.01f))
                spinDeg = p * 900f
                pitchDeg = -22f
            }
            FighterAction.HITSTUN -> {
                pitchDeg = -28f
                rollDeg = sin(t * 48f) * 16f
                squashY = 0.88f
                squashXZ = 1.12f
            }
            FighterAction.TAUNT -> {
                // Proud chest-puff victory strut + rhythmic crowing sway!
                pitchDeg = -14f + sin(t * 7.5f) * 9f
                rollDeg = sin(t * 9.0f) * 10f
                bodyBob = abs(sin(t * 8.0f)) * 0.12f
                squashY = 1.08f + sin(t * 8.0f) * 0.05f
                squashXZ = 0.96f - sin(t * 8.0f) * 0.03f
            }
            FighterAction.KO -> {
                pitchDeg = -84f
                rollDeg = 25f
                bodyBob = -0.45f
            }
            else -> {}
        }

        val footOffset = 0.86f * squashY
        push()
        Matrix.translateM(top(), 0, f.x, f.y + footOffset + bodyBob.coerceAtLeast(-0.015f), f.z)
        Matrix.rotateM(top(), 0, yawDeg + spinDeg, 0f, 1f, 0f)
        Matrix.rotateM(top(), 0, pitchDeg, 1f, 0f, 0f)
        Matrix.rotateM(top(), 0, rollDeg, 0f, 0f, 1f)
        Matrix.scaleM(top(), 0, squashXZ, squashY, squashXZ)

        // Unique double-slash colors surrounding rooster during Ultimate Jutsu!
        if (f.action == FighterAction.KUNG_FU_KICK) {
            val uRgb = f.activeUltimate.rgb
            val secRgb = when (f.activeUltimate) {
                UltimateType.BLAZING_FLURRY -> floatArrayOf(1.0f, 0.76f, 0.12f)
                UltimateType.SOLAR_NOVA -> floatArrayOf(1.0f, 0.96f, 0.62f)
                UltimateType.THUNDER_BLINK -> floatArrayOf(0.86f, 0.98f, 1.0f)
                UltimateType.RASEN_CYCLONE -> floatArrayOf(0.14f, 0.94f, 1.0f)
            }
            push()
            Matrix.translateM(top(), 0, 0f, 0.05f, 0f)
            Matrix.scaleM(top(), 0, 1.95f, 2.3f, 1.95f)
            drawMesh(slashMesh, uRgb[0], uRgb[1], uRgb[2], emissive = 1.0f, alpha = 0.90f)
            pop()
            push()
            Matrix.rotateM(top(), 0, 180f, 0f, 1f, 0f)
            Matrix.translateM(top(), 0, 0f, -0.15f, 0f)
            Matrix.scaleM(top(), 0, 1.65f, 1.9f, 1.65f)
            drawMesh(slashMesh, secRgb[0], secRgb[1], secRgb[2], emissive = 0.98f, alpha = 0.86f)
            pop()
        }

        val flapAngle = 14f + sin(f.wingFlap) * when (f.action) {
            FighterAction.KUNG_FU_KICK, FighterAction.DASH -> 54f
            FighterAction.TAUNT -> 60f
            FighterAction.JUMP -> 46f
            FighterAction.PECK -> 34f
            else -> 16f
        }
        val stride = when (f.action) {
            FighterAction.KUNG_FU_KICK -> 58f
            FighterAction.TAUNT -> sin(t * 9f) * 26f
            FighterAction.JUMP -> 28f * if (f.vy > 0f) 1f else -0.6f
            FighterAction.DASH -> -42f
            FighterAction.MOVE -> sin(f.walkCycle) * 38f
            else -> 0f
        }
        val headPitch = when (f.action) {
            FighterAction.PECK -> 18f
            FighterAction.TAUNT -> -24f + sin(t * 6.5f) * 10f // Head tilted up crowing proudly!
            FighterAction.HITSTUN -> -16f
            FighterAction.DASH -> -22f // Keep eyes fiercely locked ahead while body leans!
            else -> (-f.leanPitch * 0.42f).coerceIn(-18f, 14f)
        }
        val tailWag = if (f.action == FighterAction.MOVE) sin(f.walkCycle) * 10f else sin(t * 2.8f) * 3.5f
        val wingSweep = f.ninjaRunBlend * 54f

        RoosterModelDrawer.draw(
            meshes = roosterMeshes,
            breed = breed,
            t = t,
            flash = flash,
            rimAmt = rimAmt,
            flapAngleDeg = flapAngle,
            strideDeg = stride,
            headPitchDeg = headPitch,
            headYawDeg = f.headLookDeg,
            tailWagDeg = tailWag,
            wingSweepDeg = wingSweep,
            ninjaRun = f.ninjaRunBlend,
            push = ::push,
            pop = ::pop,
            top = ::top,
            drawMesh = { mesh, r, g, b, fl, em, al, sp, rs, rr, rg, rb ->
                val er = if (hasEl) el.primaryRgb[0] else rr
                val eg = if (hasEl) el.primaryRgb[1] else rg
                val eb = if (hasEl) el.primaryRgb[2] else rb
                drawMesh(mesh, r, g, b, flash = fl, emissive = em, alpha = al, specular = sp, rimStrength = rs, rimR = er, rimG = eg, rimB = eb)
            }
        )

        pop()

        // 7. Spinning Dizzy Stars on KO
        if (f.action == FighterAction.KO) {
            for (s in 0 until 3) {
                val a = t * 5.2f + s * (2f * PI.toFloat() / 3f)
                push()
                Matrix.translateM(top(), 0, f.x + cos(a) * 0.76f, 1.58f, f.z + sin(a) * 0.76f)
                Matrix.rotateM(top(), 0, t * 200f, 0f, 1f, 0f)
                Matrix.scaleM(top(), 0, 0.38f, 0.38f, 0.38f)
                drawMesh(starMesh, 1.0f, 0.92f, 0.16f, emissive = 0.95f)
                pop()
            }
        }
    }

    private fun drawDust(snap: RenderSnapshot) {
        if (snap.dust.isEmpty()) return
        GLES20.glDepthMask(false)
        for (d in snap.dust) {
            val alpha = (d.life / d.maxLife).coerceIn(0f, 1f) * 0.64f
            push()
            Matrix.translateM(top(), 0, d.x, d.y, d.z)
            Matrix.scaleM(top(), 0, d.scale, d.scale * 0.80f, d.scale)
            drawMesh(sphereMesh, d.r, d.g, d.b, emissive = 0.25f, alpha = alpha)
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawFeathers(snap: RenderSnapshot) {
        if (snap.feathers.isEmpty()) return
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        for (p in snap.feathers) {
            val alpha = (p.life / 0.45f).coerceIn(0f, 1f)
            push()
            Matrix.translateM(top(), 0, p.x, p.y, p.z)
            Matrix.rotateM(top(), 0, p.rotX * radToDeg, 1f, 0f, 0f)
            Matrix.rotateM(top(), 0, p.rotY * radToDeg, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, p.scale, p.scale, p.scale)
            drawMesh(featherMesh, p.r, p.g, p.b, emissive = 0.45f, alpha = alpha)
            pop()
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawSlashes(snap: RenderSnapshot) {
        if (snap.slashes.isEmpty()) return
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(false)
        for (sl in snap.slashes) {
            val alpha = (sl.life / sl.maxLife).coerceIn(0f, 1f) * 0.94f
            push()
            Matrix.translateM(top(), 0, sl.x, sl.y, sl.z)
            Matrix.rotateM(top(), 0, sl.yawDeg - 90f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, sl.pitchDeg, 1f, 0f, 0f)
            Matrix.rotateM(top(), 0, sl.rollDeg, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, sl.scale, sl.scale * 0.8f, sl.scale)
            drawMesh(slashMesh, sl.r, sl.g, sl.b, emissive = 1.0f, alpha = alpha)
            pop()
        }
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
    }

    private fun drawProjectiles(snap: RenderSnapshot) {
        if (snap.projectiles.isEmpty()) return
        GLES20.glDepthMask(false)
        for (p in snap.projectiles) {
            val spinDeg = p.rotY * radToDeg
            push()
            Matrix.translateM(top(), 0, p.x, p.y, p.z)
            Matrix.rotateM(top(), 0, spinDeg, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, 1.05f, 1.05f, 1.05f)
            drawMesh(starMesh, p.r, p.g, p.b, emissive = 1.0f, alpha = 0.98f)
            pop()
            push()
            Matrix.translateM(top(), 0, p.x, p.y, p.z)
            Matrix.rotateM(top(), 0, spinDeg + 45f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, 90f, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, 0.78f, 0.78f, 0.78f)
            drawMesh(starMesh, 1f, 1f, 1f, emissive = 1.0f, alpha = 0.95f)
            pop()
            // Spinning wind-chakra vortex ring around the shuriken!
            push()
            Matrix.translateM(top(), 0, p.x, p.y, p.z)
            Matrix.rotateM(top(), 0, -spinDeg * 0.8f, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 0.78f, 0.9f, 0.78f)
            drawMesh(ringMesh, 0.20f, 0.96f, 1.0f, emissive = 1.0f, alpha = 0.84f)
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawSparks(snap: RenderSnapshot) {
        GLES20.glDepthMask(false)
        for (s in snap.sparks) {
            val alpha = (s.life / s.maxLife).coerceIn(0f, 1f)
            push()
            Matrix.translateM(top(), 0, s.x, s.y, s.z)
            val rotZ = Math.toDegrees(atan2(-s.vx.toDouble(), s.vy.toDouble())).toFloat()
            Matrix.rotateM(top(), 0, rotZ, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, s.scale * 0.65f, s.scale * 1.45f, s.scale * 0.65f)
            drawMesh(sparkMesh, s.r, s.g, s.b, emissive = 1.0f, alpha = alpha)
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawShockwaves(snap: RenderSnapshot) {
        GLES20.glDepthMask(false)
        for (r in snap.rings) {
            val alpha = (r.life / r.maxLife).coerceIn(0f, 1f) * 0.90f
            push()
            Matrix.translateM(top(), 0, r.x, r.y, r.z)
            Matrix.scaleM(top(), 0, r.radius, 1.3f, r.radius)
            drawMesh(ringMesh, r.r, r.g, r.b, emissive = 1.0f, alpha = alpha)
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawGroundDecals(snap: RenderSnapshot) {
        if (snap.decals.isEmpty()) return
        GLES20.glDepthMask(false)
        for (d in snap.decals) {
            val fade = (d.life / d.maxLife.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
            // Dark scorch outer crater disc flush on pit floor
            push()
            Matrix.translateM(top(), 0, d.x, 0.015f, d.z)
            Matrix.scaleM(top(), 0, d.radius, 1f, d.radius)
            drawMesh(discMesh, 0.11f, 0.07f, 0.06f, emissive = 0.02f, alpha = fade * 0.62f)
            pop()
            // Glowing inner ember / energy crater ring
            push()
            Matrix.translateM(top(), 0, d.x, 0.019f, d.z)
            Matrix.scaleM(top(), 0, d.radius * 0.68f, 0.35f, d.radius * 0.68f)
            if (d.isSolar) {
                drawMesh(ringMesh, 1.0f, 0.78f, 0.14f, emissive = 0.95f, alpha = fade * 0.58f)
            } else {
                drawMesh(ringMesh, 0.98f, 0.42f, 0.12f, emissive = 0.72f, alpha = fade * 0.45f)
            }
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawPowerUps(snap: RenderSnapshot) {
        if (snap.powerUps.isEmpty()) return
        val t = snap.globalTime
        GLES20.glDepthMask(false)
        for (pu in snap.powerUps) {
            val bob = sin(t * 4.5f + pu.id) * 0.16f
            val c = pu.type.rgb
            // Ground beacon halo
            push()
            Matrix.translateM(top(), 0, pu.x, 0.08f, pu.z)
            val pulse = 0.78f + sin(t * 6f + pu.id) * 0.18f
            Matrix.scaleM(top(), 0, pulse, 1f, pulse)
            drawMesh(ringMesh, c[0], c[1], c[2], emissive = 1.0f, alpha = 0.75f)
            pop()
            // Hovering rotating crystal gem
            push()
            Matrix.translateM(top(), 0, pu.x, 0.88f + bob, pu.z)
            Matrix.rotateM(top(), 0, t * 140f + pu.id * 40f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, 45f, 1f, 0f, 1f)
            Matrix.scaleM(top(), 0, 0.44f, 0.44f, 0.44f)
            drawMesh(boxMesh, c[0], c[1], c[2], emissive = 0.92f, specular = 0.9f)
            pop()
            // Orbiting star spark ring
            push()
            Matrix.translateM(top(), 0, pu.x, 0.88f + bob, pu.z)
            Matrix.rotateM(top(), 0, -t * 110f, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 0.62f, 0.62f, 0.62f)
            drawMesh(ringMesh, 1f, 1f, 1f, emissive = 1.0f, alpha = 0.70f)
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun drawAmbientEmbers(t: Float, theme: ArenaTheme) {
        GLES20.glDepthMask(false)
        when (theme) {
            ArenaTheme.SUNSET -> {
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                for ((idx, e) in embers.withIndex()) {
                    val cycle = (t * e.speed + e.phase) % 1f
                    val y = 0.4f + cycle * 6.5f
                    val a = e.baseAngle + sin(t * 0.7f + e.phase) * 0.28f
                    val alpha = sin(cycle * PI.toFloat()) * 0.78f
                    push()
                    Matrix.translateM(top(), 0, cos(a) * e.radius, y, sin(a) * e.radius)
                    if (idx % 2 == 0) {
                        val fc = fiestaPalette[idx % fiestaPalette.size]
                        Matrix.rotateM(top(), 0, t * 140f + idx * 35f, 1f, 0.6f, 0.2f)
                        Matrix.scaleM(top(), 0, 0.42f, 0.42f, 0.42f)
                        drawMesh(featherMesh, fc[0], fc[1], fc[2], emissive = 0.65f, alpha = alpha)
                    } else {
                        Matrix.scaleM(top(), 0, 0.15f, 0.15f, 0.15f)
                        drawMesh(sphereMesh, theme.emberRgb[0], theme.emberRgb[1], theme.emberRgb[2], emissive = 1.0f, alpha = alpha)
                    }
                    pop()
                }
                GLES20.glEnable(GLES20.GL_CULL_FACE)
            }
            ArenaTheme.BAMBOO -> {
                GLES20.glDisable(GLES20.GL_CULL_FACE)
                for ((idx, e) in embers.withIndex()) {
                    val cycle = (t * (e.speed * 0.72f) + e.phase) % 1f
                    val y = 7.4f - cycle * 7.2f
                    val sway = sin(t * 1.8f + e.phase) * 0.9f
                    val a = e.baseAngle + cycle * 0.5f
                    val alpha = sin(cycle * PI.toFloat()) * 0.85f
                    val green = if (idx % 2 == 0) 0.88f else 0.72f
                    push()
                    Matrix.translateM(top(), 0, cos(a) * e.radius + sway, y, sin(a) * e.radius)
                    Matrix.rotateM(top(), 0, t * 95f + idx * 42f, 0.4f, 1f, 0.3f)
                    Matrix.rotateM(top(), 0, sin(t * 2.6f + e.phase) * 32f, 1f, 0f, 0f)
                    Matrix.scaleM(top(), 0, 0.64f, 0.46f, 0.46f)
                    drawMesh(featherMesh, 0.26f, green, 0.44f, emissive = 0.38f, alpha = alpha)
                    pop()
                }
                GLES20.glEnable(GLES20.GL_CULL_FACE)
            }
            ArenaTheme.CYBER -> {
                for ((idx, e) in embers.withIndex()) {
                    val cycle = (t * (e.speed * 3.8f) + e.phase) % 1f
                    val y = 9.5f - cycle * 9.8f
                    val a = e.baseAngle
                    val alpha = sin(cycle * PI.toFloat()) * 0.76f
                    val magenta = idx % 3 == 0
                    push()
                    Matrix.translateM(top(), 0, cos(a) * e.radius, y, sin(a) * e.radius)
                    Matrix.rotateM(top(), 0, 12f, 0f, 0f, 1f)
                    Matrix.scaleM(top(), 0, 0.045f, 1.35f, 0.045f)
                    drawMesh(
                        boxMesh,
                        if (magenta) 0.98f else 0.08f,
                        if (magenta) 0.18f else 0.94f,
                        if (magenta) 0.72f else 1.0f,
                        emissive = 1.0f,
                        alpha = alpha
                    )
                    pop()
                }
            }
        }
        GLES20.glDepthMask(true)
    }

    private fun drawSpotlightBeams(t: Float, excitement: Float, theme: com.example.game.ArenaTheme) {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        val alpha = 0.06f + excitement * 0.04f
        for (side in -1..1 step 2) {
            val sway = sin(t * 0.9f + side) * 6f
            push()
            Matrix.translateM(top(), 0, side * 5.8f, 4.4f, -2.4f)
            Matrix.rotateM(top(), 0, side * 26f + sway, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, 3.6f, 9.8f, 3.6f)
            drawMesh(lightBeamMesh, theme.ringInnerRgb[0], theme.ringInnerRgb[1], theme.ringInnerRgb[2], emissive = 1.0f, alpha = alpha)
            pop()
        }
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
    }

    private fun push() {
        if (stackTop == 0) {
            Matrix.setIdentityM(stack[0], 0)
        } else {
            System.arraycopy(stack[stackTop - 1], 0, stack[stackTop], 0, 16)
        }
        stackTop++
    }

    private fun pop() {
        if (stackTop > 0) stackTop--
    }

    private fun top(): FloatArray = stack[stackTop - 1]

    private fun drawMesh(
        mesh: Mesh,
        r: Float,
        g: Float,
        b: Float,
        flash: Float = 0f,
        emissive: Float = 0f,
        alpha: Float = 1f,
        specular: Float = 0.14f,
        rimStrength: Float = 0.18f,
        rimR: Float = 1.0f,
        rimG: Float = 0.82f,
        rimB: Float = 0.45f
    ) {
        val m = top()
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, m, 0)

        normalMatrix[0] = m[0]
        normalMatrix[1] = m[1]
        normalMatrix[2] = m[2]
        normalMatrix[3] = m[4]
        normalMatrix[4] = m[5]
        normalMatrix[5] = m[6]
        normalMatrix[6] = m[8]
        normalMatrix[7] = m[9]
        normalMatrix[8] = m[10]

        GLES20.glUniformMatrix4fv(shader.uMvpMatrix, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(shader.uModelMatrix, 1, false, m, 0)
        GLES20.glUniformMatrix3fv(shader.uNormalMatrix, 1, false, normalMatrix, 0)
        GLES20.glUniform3f(shader.uColor, r, g, b)

        if (!uCacheValid || flash != cachedFlash) {
            cachedFlash = flash
            GLES20.glUniform1f(shader.uFlash, flash)
        }
        if (!uCacheValid || emissive != cachedEmissive) {
            cachedEmissive = emissive
            GLES20.glUniform1f(shader.uEmissive, emissive)
        }
        if (!uCacheValid || specular != cachedSpecular) {
            cachedSpecular = specular
            GLES20.glUniform1f(shader.uSpecular, specular)
        }
        if (!uCacheValid || rimStrength != cachedRimStrength) {
            cachedRimStrength = rimStrength
            GLES20.glUniform1f(shader.uRimStrength, rimStrength)
        }
        if (!uCacheValid || rimR != cachedRimR || rimG != cachedRimG || rimB != cachedRimB) {
            cachedRimR = rimR; cachedRimG = rimG; cachedRimB = rimB
            GLES20.glUniform3f(shader.uRimColor, rimR, rimG, rimB)
        }
        if (!uCacheValid || alpha != cachedAlpha) {
            cachedAlpha = alpha
            GLES20.glUniform1f(shader.uAlpha, alpha)
        }
        uCacheValid = true
        mesh.draw(shader)
    }
}
