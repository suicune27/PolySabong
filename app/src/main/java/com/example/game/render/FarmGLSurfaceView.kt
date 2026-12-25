package com.example.game.render

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import android.view.MotionEvent
import com.example.game.BreedCatalog
import com.example.game.BreedRarity
import com.example.game.RoosterBreed
import com.example.game.RoosterElement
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
import kotlin.random.Random

/**
 * Simple, grounded 3D chicken yard: sunlit green grass, rich brown soil scratching patch,
 * rustic wood fence, water trough & chick waterer, grain feed trough, burlap feed sacks,
 * and every unlocked rooster roaming freely with live elemental auras.
 */
class FarmGLSurfaceView(context: Context) : GLSurfaceView(context) {
    private val farmRenderer = FarmRenderer()
    private var lastTouchX = 0f
    private var lastTouchY = 0f

    init {
        setEGLContextClientVersion(2)
        setZOrderMediaOverlay(true)
        preserveEGLContextOnPause = true
        setRenderer(farmRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun setFlock(
        unlockedIds: Set<String>,
        breedStars: Map<String, Int>,
        breedElements: Map<String, String>,
        equippedId: String
    ) {
        farmRenderer.updateFlock(unlockedIds, breedStars, breedElements, equippedId)
    }

    fun setFeedLevel(feedBags: Int) {
        farmRenderer.updateFeedBags(feedBags)
    }

    fun focusOnBreed(breedId: String?) {
        farmRenderer.focusedBreedId = breedId
    }

    fun celebrateBreed(breedId: String) {
        farmRenderer.triggerCelebrate(breedId)
    }

    fun scatterFeed(targetBreedId: String? = null) {
        farmRenderer.triggerScatterFeed(targetBreedId)
    }

    fun zoomBy(delta: Float) {
        farmRenderer.adjustZoom(delta)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                return true
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                lastTouchX = event.x
                lastTouchY = event.y
                farmRenderer.orbitBy(dx * -0.0075f, dy * 0.004f)
                return true
            }
        }
        return super.onTouchEvent(event)
    }
}

private enum class ChickenMood { IDLE, WALK, PECK, FLAP }

private class FarmChicken(
    val breed: RoosterBreed,
    var starLevel: Int,
    var element: RoosterElement,
    var x: Float,
    var z: Float,
    var yaw: Float
) {
    var y: Float = 0f
    var vy: Float = 0f
    var targetX: Float = x
    var targetZ: Float = z
    var mood: ChickenMood = ChickenMood.IDLE
    var stateTimer: Float = Random.nextFloat() * 2.5f + 0.8f
    var walkCycle: Float = Random.nextFloat() * 6.28f
    var wingPhase: Float = Random.nextFloat() * 6.28f
    var peckPhase: Float = 0f
    var happyTimer: Float = 0f
}

private class FarmParticle(
    var x: Float, var y: Float, var z: Float,
    var vx: Float, var vy: Float, var vz: Float,
    var life: Float, val maxLife: Float,
    val r: Float, val g: Float, val b: Float,
    val isGrain: Boolean = false
)

private class FarmRenderer : GLSurfaceView.Renderer {
    @Volatile var focusedBreedId: String? = null
    @Volatile private var orbitAngle: Float = 0.28f
    @Volatile private var orbitPitch: Float = 0.38f
    @Volatile private var orbitDist: Float = 11.4f
    @Volatile private var feedBagsCount: Int = 5

    private var camPosX = 0f
    private var camPosY = 5.0f
    private var camPosZ = 11.0f
    private var camTargetX = 0f
    private var camTargetY = 0.55f
    private var camTargetZ = 0f

    private val chickens = mutableListOf<FarmChicken>()
    private val pendingLock = Any()
    private var pendingIds: Set<String> = emptySet()
    private var pendingStars: Map<String, Int> = emptyMap()
    private var pendingElements: Map<String, String> = emptyMap()
    private var equippedBreedId: String = "pula"
    private var flockDirty = false
    private val pendingCelebrate = mutableListOf<String>()
    private var pendingScatterCount = 0
    private var pendingScatterTarget: String? = null

    private val particles = mutableListOf<FarmParticle>()
    private var scatterGrainTimer = 0f
    private var elemSparkAccum = 0f

    private lateinit var shader: FlatShader
    private lateinit var skyShader: SkyShader
    private lateinit var skyQuadBuffer: FloatBuffer
    private lateinit var roosterMeshes: RoosterMeshSet
    private lateinit var boxMesh: Mesh
    private lateinit var cylinderMesh: Mesh
    private lateinit var coneMesh: Mesh
    private lateinit var sphereMesh: Mesh
    private lateinit var ringMesh: Mesh
    private lateinit var discMesh: Mesh
    private lateinit var starMesh: Mesh

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(9)
    private val stack = Array(12) { FloatArray(16) }
    private var stackTop = 0

    private var lastFrameNs = 0L
    private var globalTime = 0f
    private val lightDir = floatArrayOf(0.45f, 0.85f, 0.38f)
    private val fogColor = floatArrayOf(0.80f, 0.90f, 0.96f)

    // Pre-seeded natural soil stones, grass tufts, and scattered corn kernels
    private val grassTufts = Array(26) { i ->
        val a = (i / 26f) * 2f * PI.toFloat() + (i % 3) * 0.17f
        val r = 3.8f + (i % 5) * 0.65f
        floatArrayOf(cos(a) * r * 1.25f, sin(a) * r * 0.85f, 0.72f + (i % 4) * 0.14f, (i * 37f) % 360f)
    }
    private val soilPebbles = Array(16) { i ->
        val a = (i / 16f) * 2f * PI.toFloat() + 0.35f
        val r = 1.1f + (i % 4) * 0.85f
        floatArrayOf(cos(a) * r * 1.25f - 0.3f, sin(a) * r * 0.78f + 0.35f, 0.10f + (i % 3) * 0.05f)
    }
    private val grainSpots = Array(28) { i ->
        val a = i * 2.39996f
        val r = 0.25f + (i / 28f) * 2.4f
        floatArrayOf(-1.6f + cos(a) * r * 0.95f, 1.35f + sin(a) * r * 0.70f, 0.07f + (i % 3) * 0.015f)
    }

    fun updateFlock(
        ids: Set<String>,
        stars: Map<String, Int>,
        elements: Map<String, String>,
        equippedId: String
    ) {
        synchronized(pendingLock) {
            pendingIds = ids.ifEmpty { setOf("pula") }
            pendingStars = stars
            pendingElements = elements
            equippedBreedId = equippedId
            flockDirty = true
        }
    }

    fun updateFeedBags(count: Int) {
        feedBagsCount = count.coerceAtLeast(0)
    }

    fun triggerCelebrate(breedId: String) {
        synchronized(pendingLock) {
            pendingCelebrate.add(breedId)
        }
    }

    fun triggerScatterFeed(targetBreedId: String?) {
        synchronized(pendingLock) {
            pendingScatterCount += 1
            pendingScatterTarget = targetBreedId
        }
    }

    fun orbitBy(dYaw: Float, dPitch: Float) {
        orbitAngle += dYaw
        orbitPitch = (orbitPitch + dPitch).coerceIn(0.20f, 0.82f)
    }

    fun adjustZoom(delta: Float) {
        orbitDist = (orbitDist + delta).coerceIn(5.2f, 17.0f)
    }

    private fun syncPendingState() {
        val ids: Set<String>
        val stars: Map<String, Int>
        val elements: Map<String, String>
        val celebrates: List<String>
        val scatterCount: Int
        val scatterTarget: String?

        synchronized(pendingLock) {
            if (flockDirty) {
                ids = pendingIds
                stars = pendingStars
                elements = pendingElements
                flockDirty = false
            } else {
                ids = emptySet()
                stars = emptyMap()
                elements = emptyMap()
            }
            celebrates = if (pendingCelebrate.isNotEmpty()) {
                ArrayList(pendingCelebrate).also { pendingCelebrate.clear() }
            } else {
                emptyList()
            }
            scatterCount = pendingScatterCount
            scatterTarget = pendingScatterTarget
            pendingScatterCount = 0
            pendingScatterTarget = null
        }

        if (ids.isNotEmpty()) {
            val ordered = BreedCatalog.ALL.filter { it.id in ids }
            val existingById = chickens.associateBy { it.breed.id }
            chickens.clear()
            val count = ordered.size.coerceAtLeast(1)
            ordered.forEachIndexed { idx, breed ->
                val prev = existingById[breed.id]
                val star = (stars[breed.id] ?: 1).coerceIn(1, 5)
                val elem = RoosterElement.byId(elements[breed.id])
                if (prev != null) {
                    prev.starLevel = star
                    prev.element = elem
                    chickens.add(prev)
                } else {
                    val angle = (idx.toFloat() / count) * 2f * PI.toFloat()
                    val rad = if (count == 1) 0f else (1.25f + (idx % 3) * 0.95f).coerceAtMost(3.4f)
                    val cx = (cos(angle) * rad).coerceIn(-4.2f, 4.2f)
                    val cz = (sin(angle) * rad + 0.6f).coerceIn(-0.4f, 3.6f)
                    chickens.add(FarmChicken(breed, star, elem, cx, cz, angle + PI.toFloat()))
                }
            }
        }

        for (cid in celebrates) {
            val target = chickens.find { it.breed.id == cid } ?: continue
            target.vy = 5.0f
            target.happyTimer = 1.6f
            target.mood = ChickenMood.FLAP
            target.stateTimer = 1.4f
            val ec1 = if (target.element != RoosterElement.NONE) target.element.primaryRgb else floatArrayOf(1.0f, 0.86f, 0.16f)
            val ec2 = if (target.element != RoosterElement.NONE) target.element.secondaryRgb else target.breed.primaryRgb
            repeat(18) { i ->
                val a = (i / 18f) * 2f * PI.toFloat() + Random.nextFloat() * 0.2f
                val spd = 1.2f + Random.nextFloat() * 2.0f
                val col = if (i % 2 == 0) ec1 else ec2
                particles.add(
                    FarmParticle(
                        x = target.x, y = target.y + 1.2f, z = target.z,
                        vx = cos(a) * spd, vy = 2.6f + Random.nextFloat() * 2.2f, vz = sin(a) * spd,
                        life = 0.82f, maxLife = 0.82f,
                        r = col[0], g = col[1], b = col[2],
                        isGrain = false
                    )
                )
            }
        }

        if (scatterCount > 0) {
            scatterGrainTimer = 8.0f
            val focus = scatterTarget?.let { id -> chickens.find { it.breed.id == id } }
            val fx = focus?.x ?: -1.4f
            val fz = focus?.z ?: 1.35f
            repeat(30) {
                val a = Random.nextFloat() * 2f * PI.toFloat()
                val spd = 0.8f + Random.nextFloat() * 2.3f
                val isYellow = Random.nextFloat() < 0.72f
                particles.add(
                    FarmParticle(
                        x = fx + (Random.nextFloat() - 0.5f) * 0.4f,
                        y = 1.65f + Random.nextFloat() * 0.4f,
                        z = fz + (Random.nextFloat() - 0.5f) * 0.4f,
                        vx = cos(a) * spd,
                        vy = 2.2f + Random.nextFloat() * 2.4f,
                        vz = sin(a) * spd,
                        life = 1.05f,
                        maxLife = 1.05f,
                        r = if (isYellow) 1.0f else 0.90f,
                        g = if (isYellow) 0.84f else 0.62f,
                        b = if (isYellow) 0.16f else 0.24f,
                        isGrain = true
                    )
                )
            }
            for (c in chickens) {
                if (focus == null || c.breed.id == focus.breed.id) {
                    c.happyTimer = 1.5f
                    if (c.y == 0f) c.vy = 2.8f + Random.nextFloat() * 1.4f
                    c.mood = ChickenMood.WALK
                    c.targetX = fx + (Random.nextFloat() - 0.5f) * 2.2f
                    c.targetZ = fz + (Random.nextFloat() - 0.5f) * 1.8f
                    c.stateTimer = 2.2f
                }
            }
        }
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        shader = FlatShader()
        skyShader = SkyShader()
        val quad = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)
        skyQuadBuffer = ByteBuffer.allocateDirect(quad.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply { put(quad); position(0) }

        roosterMeshes = RoosterMeshSet()
        boxMesh = MeshBuilder.box()
        cylinderMesh = MeshBuilder.cylinder(sides = 12)
        coneMesh = MeshBuilder.cone(sides = 8)
        sphereMesh = MeshBuilder.sphere(rings = 6, segments = 10)
        ringMesh = MeshBuilder.ring(segments = 24, inner = 0.78f, outer = 1.0f, height = 0.08f)
        discMesh = MeshBuilder.disc(segments = 18)
        starMesh = MeshBuilder.star()
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 42f, aspect, 0.5f, 120f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = if (lastFrameNs == 0L) 0.016f else ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
        lastFrameNs = now
        globalTime += dt
        if (scatterGrainTimer > 0f) scatterGrainTimer = (scatterGrainTimer - dt).coerceAtLeast(0f)

        syncPendingState()
        updateChickens(dt)
        updateParticles(dt)
        updateCamera(dt)

        GLES20.glClearColor(fogColor[0], fogColor[1], fogColor[2], 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // Clean bright daylight sky
        GLES20.glDisable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthMask(false)
        skyShader.use()
        GLES20.glUniform3f(skyShader.uTopColor, 0.28f, 0.62f, 0.94f)
        GLES20.glUniform3f(skyShader.uMidColor, 0.62f, 0.84f, 0.98f)
        GLES20.glUniform3f(skyShader.uHorizonColor, 0.92f, 0.96f, 0.94f)
        GLES20.glEnableVertexAttribArray(skyShader.aPosition)
        GLES20.glVertexAttribPointer(skyShader.aPosition, 2, GLES20.GL_FLOAT, false, 0, skyQuadBuffer)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDepthMask(true)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)

        shader.use()
        GLES20.glUniform3fv(shader.uLightDir, 1, lightDir, 0)
        GLES20.glUniform3f(shader.uCameraPos, camPosX, camPosY, camPosZ)
        GLES20.glUniform3fv(shader.uFogColor, 1, fogColor, 0)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        stackTop = 0
        drawSimpleSky(globalTime)
        drawGrassAndSoil()
        drawWoodFence()
        drawWaterStation(globalTime)
        drawFeedStation()
        drawChickens(globalTime)
        drawParticles()
    }

    private fun updateChickens(dt: Float) {
        val count = chickens.size
        for (i in 0 until count) {
            val c = chickens[i]
            c.stateTimer -= dt
            c.wingPhase += dt * (if (c.mood == ChickenMood.FLAP || c.happyTimer > 0f) 18f else 4.2f)
            if (c.happyTimer > 0f) c.happyTimer -= dt

            if (c.y > 0f || c.vy > 0f) {
                c.y += c.vy * dt
                c.vy -= 14.5f * dt
                if (c.y <= 0f) {
                    c.y = 0f
                    c.vy = 0f
                }
            }

            if (c.stateTimer <= 0f) {
                val roll = Random.nextFloat()
                when {
                    roll < 0.20f -> {
                        // Wander over to the feed trough or feeder pan
                        c.mood = ChickenMood.WALK
                        c.targetX = -2.3f + (Random.nextFloat() - 0.5f) * 1.4f
                        c.targetZ = -0.35f + Random.nextFloat() * 2.2f
                        c.stateTimer = 2.4f + Random.nextFloat() * 1.8f
                    }
                    roll < 0.34f -> {
                        // Wander over to the water trough or waterer
                        c.mood = ChickenMood.WALK
                        c.targetX = 2.5f + (Random.nextFloat() - 0.5f) * 1.2f
                        c.targetZ = -0.35f + Random.nextFloat() * 2.2f
                        c.stateTimer = 2.4f + Random.nextFloat() * 1.8f
                    }
                    roll < 0.62f -> {
                        c.mood = ChickenMood.WALK
                        c.targetX = (Random.nextFloat() * 2f - 1f) * 4.4f
                        c.targetZ = -0.4f + Random.nextFloat() * 4.0f
                        c.stateTimer = 2.0f + Random.nextFloat() * 2.2f
                    }
                    roll < 0.84f -> {
                        c.mood = ChickenMood.PECK
                        c.peckPhase = 0f
                        c.stateTimer = 1.5f + Random.nextFloat() * 1.4f
                    }
                    roll < 0.92f -> {
                        c.mood = ChickenMood.FLAP
                        if (c.y == 0f) c.vy = 2.6f
                        c.stateTimer = 0.8f + Random.nextFloat() * 0.5f
                    }
                    else -> {
                        c.mood = ChickenMood.IDLE
                        c.stateTimer = 1.2f + Random.nextFloat() * 1.6f
                    }
                }
            }

            when (c.mood) {
                ChickenMood.WALK -> {
                    val dx = c.targetX - c.x
                    val dz = c.targetZ - c.z
                    val dist = hypot(dx, dz)
                    if (dist < 0.24f) {
                        c.mood = ChickenMood.PECK
                        c.stateTimer = 1.4f
                    } else {
                        val speed = 1.5f + (c.breed.speedRating - 3) * 0.16f
                        c.x += (dx / dist) * speed * dt
                        c.z += (dz / dist) * speed * dt
                        c.walkCycle += dt * 10.5f
                        val desiredYaw = atan2(dx, dz)
                        c.yaw = lerpAngle(c.yaw, desiredYaw, (dt * 6f).coerceAtMost(1f))
                    }
                }
                ChickenMood.PECK -> {
                    c.peckPhase += dt * 9.5f
                }
                else -> {}
            }

            // Soft separation between roosters
            for (j in i + 1 until count) {
                val o = chickens[j]
                val dx = c.x - o.x
                val dz = c.z - o.z
                val d = hypot(dx, dz)
                val minDist = 1.38f
                if (d in 0.001f..minDist) {
                    val push = (minDist - d) * 0.5f * dt * 6f
                    val nx = dx / d; val nz = dz / d
                    c.x += nx * push; c.z += nz * push
                    o.x -= nx * push; o.z -= nz * push
                }
            }

            // Keep inside the wooden fence and clear of troughs
            c.x = c.x.coerceIn(-4.8f, 4.8f)
            c.z = c.z.coerceIn(-0.9f, 3.85f)
            // Keep outside red feeder pan (-1.6, 1.55)
            val fdx = c.x - (-1.6f); val fdz = c.z - 1.55f
            val fd = hypot(fdx, fdz)
            if (fd < 0.92f && fd > 0.001f) {
                c.x = -1.6f + (fdx / fd) * 0.92f
                c.z = 1.55f + (fdz / fd) * 0.92f
            }
            // Keep outside red chick waterer (2.25, 1.55)
            val wdx = c.x - 2.25f; val wdz = c.z - 1.55f
            val wd = hypot(wdx, wdz)
            if (wd < 0.90f && wd > 0.001f) {
                c.x = 2.25f + (wdx / wd) * 0.90f
                c.z = 1.55f + (wdz / wd) * 0.90f
            }
        }
    }

    private fun updateParticles(dt: Float) {
        elemSparkAccum += dt
        if (elemSparkAccum >= 0.16f) {
            elemSparkAccum = 0f
            for (c in chickens) {
                if (c.element != RoosterElement.NONE && particles.size < 95 && Random.nextFloat() < 0.65f) {
                    val col = if (Random.nextBoolean()) c.element.primaryRgb else c.element.secondaryRgb
                    val a = Random.nextFloat() * 2f * PI.toFloat()
                    val r = 0.25f + Random.nextFloat() * 0.42f
                    particles.add(
                        FarmParticle(
                            x = c.x + cos(a) * r,
                            y = c.y + 0.45f + Random.nextFloat() * 0.78f,
                            z = c.z + sin(a) * r,
                            vx = (Random.nextFloat() - 0.5f) * 0.5f,
                            vy = if (c.element == RoosterElement.EARTH) 0.9f else 2.5f + Random.nextFloat() * 1.2f,
                            vz = (Random.nextFloat() - 0.5f) * 0.5f,
                            life = 0.65f, maxLife = 0.65f,
                            r = col[0], g = col[1], b = col[2],
                            isGrain = false
                        )
                    )
                }
            }
        }
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) {
                it.remove()
            } else {
                p.x += p.vx * dt
                p.y += p.vy * dt
                p.z += p.vz * dt
                if (p.isGrain) {
                    p.vy -= 12.5f * dt
                    if (p.y < 0.04f) {
                        p.y = 0.04f
                        p.vx *= 0.4f
                        p.vz *= 0.4f
                        p.vy = abs(p.vy) * 0.22f
                    }
                } else {
                    p.vy -= 3.0f * dt
                }
            }
        }
    }

    private fun updateCamera(dt: Float) {
        val focusId = focusedBreedId
        val focused = if (focusId != null) chickens.find { it.breed.id == focusId } else null

        val tgtX: Float
        val tgtY: Float
        val tgtZ: Float
        val desiredDist: Float
        val desiredPitch: Float

        if (focused != null) {
            tgtX = focused.x
            tgtY = focused.y + 0.92f
            tgtZ = focused.z
            desiredDist = orbitDist.coerceIn(4.0f, 5.8f)
            desiredPitch = orbitPitch.coerceIn(0.20f, 0.50f)
        } else {
            tgtX = 0f
            tgtY = 0.55f
            tgtZ = 0.1f
            desiredDist = orbitDist
            desiredPitch = orbitPitch
        }

        val desiredX = tgtX + sin(orbitAngle) * cos(desiredPitch) * desiredDist
        val desiredY = tgtY + sin(desiredPitch) * desiredDist
        val desiredZ = tgtZ + cos(orbitAngle) * cos(desiredPitch) * desiredDist

        val lerp = (dt * 4.5f).coerceAtMost(1f)
        camTargetX += (tgtX - camTargetX) * lerp
        camTargetY += (tgtY - camTargetY) * lerp
        camTargetZ += (tgtZ - camTargetZ) * lerp
        camPosX += (desiredX - camPosX) * lerp
        camPosY += (desiredY - camPosY) * lerp
        camPosZ += (desiredZ - camPosZ) * lerp

        Matrix.setLookAtM(viewMatrix, 0, camPosX, camPosY, camPosZ, camTargetX, camTargetY, camTargetZ, 0f, 1f, 0f)
    }

    private fun drawSimpleSky(t: Float) {
        // Warm daylight sun
        push()
        Matrix.translateM(top(), 0, -16f, 18f, -42f)
        Matrix.rotateM(top(), 0, 90f, 1f, 0f, 0f)
        Matrix.scaleM(top(), 0, 10f, 1f, 10f)
        drawMesh(discMesh, 1f, 0.98f, 0.84f, emissive = 1.0f, alpha = 0.9f)
        pop()

        // 4 soft white drifting clouds
        for (i in 0 until 4) {
            val a = (i / 4f) * 2f * PI.toFloat() + t * 0.012f
            val r = 28f + (i % 2) * 6f
            val cy = 11.5f + (i % 2) * 2.4f
            push()
            Matrix.translateM(top(), 0, cos(a) * r, cy, sin(a) * r)
            Matrix.rotateM(top(), 0, -Math.toDegrees(a.toDouble()).toFloat(), 0f, 1f, 0f)
            push()
            Matrix.scaleM(top(), 0, 3.8f, 1.15f, 1.9f)
            drawMesh(sphereMesh, 0.99f, 0.99f, 1.0f, emissive = 0.55f)
            pop()
            push()
            Matrix.translateM(top(), 0, 1.3f, 0.45f, 0f)
            Matrix.scaleM(top(), 0, 2.3f, 1.25f, 1.6f)
            drawMesh(sphereMesh, 1.0f, 1.0f, 1.0f, emissive = 0.58f)
            pop()
            pop()
        }
    }

    /** Expansive grounded green grass field with natural brown soil chicken scratch area. */
    private fun drawGrassAndSoil() {
        // Outer lush meadow grass stretching seamlessly into horizon fog (top strictly at y = 0.0f)
        push()
        Matrix.translateM(top(), 0, 0f, -0.15f, 0f)
        Matrix.scaleM(top(), 0, 96f, 0.30f, 96f)
        drawMesh(cylinderMesh, 0.30f, 0.62f, 0.26f, specular = 0.04f, rimStrength = 0.08f)
        pop()

        // Slightly brighter sunlit grass yard inside the fence
        push()
        Matrix.translateM(top(), 0, 0f, 0.004f, 0.0f)
        Matrix.scaleM(top(), 0, 12.2f, 0.008f, 9.4f)
        drawMesh(boxMesh, 0.36f, 0.70f, 0.29f, specular = 0.04f, rimStrength = 0.06f)
        pop()

        // Natural dark-brown moist soil base patch where chickens roam & scratch
        push()
        Matrix.translateM(top(), 0, -0.1f, 0.010f, 0.55f)
        Matrix.scaleM(top(), 0, 8.8f, 0.012f, 5.4f)
        drawMesh(cylinderMesh, 0.42f, 0.28f, 0.16f, specular = 0.03f, rimStrength = 0.04f)
        pop()
        // Overlapping softer soil lobe on left for feed area
        push()
        Matrix.translateM(top(), 0, -2.5f, 0.011f, -0.55f)
        Matrix.scaleM(top(), 0, 5.2f, 0.012f, 4.4f)
        drawMesh(cylinderMesh, 0.46f, 0.31f, 0.18f, specular = 0.03f, rimStrength = 0.04f)
        pop()
        // Overlapping soil lobe on right for water area
        push()
        Matrix.translateM(top(), 0, 2.4f, 0.011f, -0.45f)
        Matrix.scaleM(top(), 0, 4.8f, 0.012f, 4.2f)
        drawMesh(cylinderMesh, 0.40f, 0.26f, 0.15f, specular = 0.03f, rimStrength = 0.04f)
        pop()
        // Slightly lighter dry-earth center patch
        push()
        Matrix.translateM(top(), 0, -0.3f, 0.015f, 1.0f)
        Matrix.scaleM(top(), 0, 5.8f, 0.010f, 3.6f)
        drawMesh(cylinderMesh, 0.56f, 0.39f, 0.23f, specular = 0.03f, rimStrength = 0.04f)
        pop()

        // Small dirt clods / flat pebbles on the soil
        for (p in soilPebbles) {
            push()
            Matrix.translateM(top(), 0, p[0], p[2] * 0.35f, p[1])
            Matrix.scaleM(top(), 0, p[2] * 1.4f, p[2] * 0.65f, p[2] * 1.1f)
            drawMesh(sphereMesh, 0.52f, 0.46f, 0.38f, specular = 0.05f, rimStrength = 0.04f)
            pop()
        }

        // Low tufts of green grass around the border of the soil patch
        for (g in grassTufts) {
            push()
            Matrix.translateM(top(), 0, g[0], 0.10f, g[1])
            Matrix.rotateM(top(), 0, g[3], 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 0.22f * g[2], 0.28f * g[2], 0.22f * g[2])
            drawMesh(coneMesh, 0.28f, 0.64f, 0.24f, specular = 0.04f, rimStrength = 0.10f)
            pop()
        }
    }

    /** Simple rustic brown wooden fence outlining the chicken yard. */
    private fun drawWoodFence() {
        val minX = -6.0f
        val maxX = 6.0f
        val minZ = -4.0f
        val maxZ = 4.6f
        val postWood = floatArrayOf(0.46f, 0.30f, 0.17f)
        val railWood = floatArrayOf(0.56f, 0.38f, 0.22f)

        fun post(px: Float, pz: Float) {
            push()
            Matrix.translateM(top(), 0, px, 0.46f, pz)
            Matrix.scaleM(top(), 0, 0.18f, 0.92f, 0.18f)
            drawMesh(boxMesh, postWood[0], postWood[1], postWood[2], specular = 0.05f, rimStrength = 0.08f)
            pop()
        }

        fun rail(x0: Float, z0: Float, x1: Float, z1: Float) {
            val mx = (x0 + x1) * 0.5f
            val mz = (z0 + z1) * 0.5f
            val len = hypot(x1 - x0, z1 - z0)
            val ang = Math.toDegrees(atan2((x1 - x0).toDouble(), (z1 - z0).toDouble())).toFloat()
            for (ry in floatArrayOf(0.32f, 0.68f)) {
                push()
                Matrix.translateM(top(), 0, mx, ry, mz)
                Matrix.rotateM(top(), 0, ang, 0f, 1f, 0f)
                Matrix.scaleM(top(), 0, 0.08f, 0.10f, len)
                drawMesh(boxMesh, railWood[0], railWood[1], railWood[2], specular = 0.05f, rimStrength = 0.06f)
                pop()
            }
        }

        val xs = floatArrayOf(-6.0f, -3.6f, -1.2f, 1.2f, 3.6f, 6.0f)
        val zs = floatArrayOf(-4.0f, -1.8f, 0.4f, 2.5f, 4.6f)
        for (x in xs) {
            post(x, minZ)
            post(x, maxZ)
        }
        for (z in zs) {
            post(minX, z)
            post(maxX, z)
        }
        rail(minX, minZ, maxX, minZ)
        rail(minX, minZ, minX, maxZ)
        rail(maxX, minZ, maxX, maxZ)
        // Leave a neat open entrance gap in the front center so camera view is unobstructed
        rail(minX, maxZ, -1.2f, maxZ)
        rail(1.2f, maxZ, maxX, maxZ)
    }

    /** Clean wooden water trough with shimmering blue water + round red chick waterer. */
    private fun drawWaterStation(t: Float) {
        // 1. Long wooden watering trough (back-right of yard)
        push()
        Matrix.translateM(top(), 0, 2.85f, 0f, -2.05f)
        Matrix.rotateM(top(), 0, -14f, 0f, 1f, 0f)

        // Sturdy timber legs
        for (sx in -1..1 step 2) {
            for (sz in -1..1 step 2) {
                push()
                Matrix.translateM(top(), 0, sx * 1.10f, 0.14f, sz * 0.40f)
                Matrix.scaleM(top(), 0, 0.16f, 0.28f, 0.16f)
                drawMesh(boxMesh, 0.36f, 0.22f, 0.12f)
                pop()
            }
        }
        // Trough bottom
        push()
        Matrix.translateM(top(), 0, 0f, 0.28f, 0f)
        Matrix.scaleM(top(), 0, 2.65f, 0.10f, 1.05f)
        drawMesh(boxMesh, 0.42f, 0.26f, 0.15f)
        pop()
        // Side walls
        for (sz in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, 0f, 0.48f, sz * 0.48f)
            Matrix.scaleM(top(), 0, 2.65f, 0.36f, 0.12f)
            drawMesh(boxMesh, 0.50f, 0.32f, 0.18f)
            pop()
        }
        for (sx in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, sx * 1.28f, 0.48f, 0f)
            Matrix.scaleM(top(), 0, 0.12f, 0.36f, 1.05f)
            drawMesh(boxMesh, 0.50f, 0.32f, 0.18f)
            pop()
        }
        // Clear blue drinking water surface
        val shimmer = 0.22f + sin(t * 2.5f) * 0.06f
        push()
        Matrix.translateM(top(), 0, 0f, 0.55f, 0f)
        Matrix.scaleM(top(), 0, 2.44f, 0.06f, 0.84f)
        drawMesh(boxMesh, 0.14f, 0.66f, 0.94f, emissive = shimmer, specular = 0.92f)
        pop()
        // Gentle expanding ripple ring
        val rp = (t * 0.55f) % 1f
        GLES20.glDepthMask(false)
        push()
        Matrix.translateM(top(), 0, -0.35f, 0.59f, 0.02f)
        Matrix.scaleM(top(), 0, 0.14f + rp * 0.34f, 0.12f, 0.14f + rp * 0.28f)
        drawMesh(ringMesh, 0.86f, 0.97f, 1.0f, emissive = 0.6f, alpha = (1f - rp) * 0.72f)
        pop()
        GLES20.glDepthMask(true)
        pop()

        // 2. Classic round red/white gravity chick waterer on the right soil edge
        push()
        Matrix.translateM(top(), 0, 2.25f, 0f, 1.55f)
        // Red tray base
        push()
        Matrix.translateM(top(), 0, 0f, 0.09f, 0f)
        Matrix.scaleM(top(), 0, 1.15f, 0.18f, 1.15f)
        drawMesh(cylinderMesh, 0.84f, 0.20f, 0.18f, specular = 0.42f)
        pop()
        // Blue water ring inside tray
        push()
        Matrix.translateM(top(), 0, 0f, 0.185f, 0f)
        Matrix.scaleM(top(), 0, 0.98f, 0.03f, 0.98f)
        drawMesh(cylinderMesh, 0.16f, 0.70f, 0.96f, emissive = 0.24f, specular = 0.9f)
        pop()
        // White/translucent water jug dome
        push()
        Matrix.translateM(top(), 0, 0f, 0.48f, 0f)
        Matrix.scaleM(top(), 0, 0.66f, 0.62f, 0.66f)
        drawMesh(cylinderMesh, 0.92f, 0.96f, 1.0f, specular = 0.68f, alpha = 0.92f)
        pop()
        push()
        Matrix.translateM(top(), 0, 0f, 0.80f, 0f)
        Matrix.scaleM(top(), 0, 0.66f, 0.24f, 0.66f)
        drawMesh(sphereMesh, 0.90f, 0.96f, 1.0f, specular = 0.72f)
        pop()
        // Red carrying handle cap
        push()
        Matrix.translateM(top(), 0, 0f, 0.94f, 0f)
        Matrix.scaleM(top(), 0, 0.22f, 0.10f, 0.22f)
        drawMesh(cylinderMesh, 0.84f, 0.20f, 0.18f)
        pop()
        pop()
    }

    /** Wooden grain feed trough, burlap feed sacks, red feeder pan & scattered corn kernels. */
    private fun drawFeedStation() {
        // Fill ratio visually reflects how many feed bags the player owns!
        val fill = (feedBagsCount / 12f).coerceIn(0f, 1f)
        val hasScatteredFeed = feedBagsCount > 0 || scatterGrainTimer > 0f

        // 1. Long wooden feed trough (back-left of yard)
        push()
        Matrix.translateM(top(), 0, -2.55f, 0f, -2.05f)
        Matrix.rotateM(top(), 0, 14f, 0f, 1f, 0f)

        // Legs
        for (sx in -1..1 step 2) {
            for (sz in -1..1 step 2) {
                push()
                Matrix.translateM(top(), 0, sx * 1.15f, 0.12f, sz * 0.36f)
                Matrix.scaleM(top(), 0, 0.15f, 0.24f, 0.15f)
                drawMesh(boxMesh, 0.36f, 0.22f, 0.12f)
                pop()
            }
        }
        // Bottom & walls
        push()
        Matrix.translateM(top(), 0, 0f, 0.24f, 0f)
        Matrix.scaleM(top(), 0, 2.75f, 0.08f, 0.92f)
        drawMesh(boxMesh, 0.44f, 0.28f, 0.16f)
        pop()
        for (sz in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, 0f, 0.38f, sz * 0.42f)
            Matrix.scaleM(top(), 0, 2.75f, 0.26f, 0.10f)
            drawMesh(boxMesh, 0.56f, 0.37f, 0.21f)
            pop()
        }
        for (sx in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, sx * 1.32f, 0.38f, 0f)
            Matrix.scaleM(top(), 0, 0.10f, 0.26f, 0.92f)
            drawMesh(boxMesh, 0.56f, 0.37f, 0.21f)
            pop()
        }
        // Golden corn/grain heap inside the trough (grows with feedBags!)
        if (fill > 0.01f) {
            val h = 0.08f + fill * 0.22f
            push()
            Matrix.translateM(top(), 0, 0f, 0.32f + h * 0.4f, 0f)
            Matrix.scaleM(top(), 0, 2.50f, h, 0.72f)
            drawMesh(boxMesh, 0.98f, 0.80f, 0.20f, specular = 0.12f, emissive = 0.06f)
            pop()
            for (k in -2..2) {
                push()
                Matrix.translateM(top(), 0, k * 0.46f, 0.38f + h * 0.65f, ((k % 2) * 0.08f))
                Matrix.scaleM(top(), 0, 0.52f, 0.14f + fill * 0.12f, 0.52f)
                drawMesh(sphereMesh, 1.0f, 0.85f, 0.22f, emissive = 0.08f)
                pop()
            }
        }
        pop()

        // 2. Stacked burlap feed sacks right behind the feed trough
        val sackSpots = arrayOf(
            floatArrayOf(-4.55f, 0f, -2.55f, 0.95f, 0.92f, 0.35f, 0.22f), // red band
            floatArrayOf(-4.10f, 0f, -2.95f, 1.05f, 0.30f, 0.72f, 0.30f), // green band
            floatArrayOf(-3.60f, 0f, -2.78f, 0.88f, 0.96f, 0.60f, 0.16f)  // orange band
        )
        for ((i, s) in sackSpots.withIndex()) {
            push()
            Matrix.translateM(top(), 0, s[0], 0.42f * s[3], s[2])
            Matrix.rotateM(top(), 0, i * 18f - 10f, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, s[3], s[3], s[3])
            // Sack body
            push()
            Matrix.scaleM(top(), 0, 0.72f, 0.84f, 0.52f)
            drawMesh(sphereMesh, 0.80f, 0.66f, 0.44f, specular = 0.05f)
            pop()
            // Colored label band
            push()
            Matrix.translateM(top(), 0, 0f, -0.02f, 0f)
            Matrix.scaleM(top(), 0, 0.68f, 0.22f, 0.50f)
            drawMesh(cylinderMesh, s[4], s[5], s[6], specular = 0.08f)
            pop()
            // Tied bunched top
            push()
            Matrix.translateM(top(), 0, 0f, 0.46f, 0f)
            Matrix.scaleM(top(), 0, 0.26f, 0.20f, 0.22f)
            drawMesh(coneMesh, 0.76f, 0.60f, 0.38f)
            pop()
            pop()
        }

        // 3. Round red ground feeder pan on the soil
        push()
        Matrix.translateM(top(), 0, -1.6f, 0f, 1.55f)
        push()
        Matrix.translateM(top(), 0, 0f, 0.09f, 0f)
        Matrix.scaleM(top(), 0, 1.18f, 0.18f, 1.18f)
        drawMesh(cylinderMesh, 0.84f, 0.20f, 0.18f, specular = 0.38f)
        pop()
        if (hasScatteredFeed) {
            val panFill = if (scatterGrainTimer > 0f) 1f else fill.coerceAtLeast(0.25f)
            push()
            Matrix.translateM(top(), 0, 0f, 0.15f + panFill * 0.06f, 0f)
            Matrix.scaleM(top(), 0, 0.96f, 0.14f + panFill * 0.10f, 0.96f)
            drawMesh(sphereMesh, 1.0f, 0.84f, 0.20f, emissive = 0.08f)
            pop()
        }
        pop()

        // 4. Scattered golden corn kernels on the brown soil near the feeder
        if (hasScatteredFeed) {
            val showCount = if (scatterGrainTimer > 0f) grainSpots.size else (grainSpots.size * fill.coerceAtLeast(0.30f)).toInt()
            for (i in 0 until showCount) {
                val g = grainSpots[i]
                push()
                Matrix.translateM(top(), 0, g[0], 0.032f, g[1])
                Matrix.scaleM(top(), 0, g[2] * 1.1f, g[2] * 0.65f, g[2] * 0.9f)
                drawMesh(sphereMesh, if (i % 3 == 0) 0.94f else 1.0f, if (i % 3 == 0) 0.68f else 0.86f, 0.18f, emissive = 0.08f)
                pop()
            }
        }
    }

    private fun drawChickens(t: Float) {
        val focusId = focusedBreedId
        for (c in chickens) {
            val isFocused = c.breed.id == focusId
            val isEquipped = c.breed.id == equippedBreedId
            val yawDeg = Math.toDegrees(c.yaw.toDouble()).toFloat()
            val hasEl = c.element != RoosterElement.NONE

            val shadowScale = (1f - c.y * 0.14f).coerceIn(0.45f, 1f)
            push()
            Matrix.translateM(top(), 0, c.x, 0.024f, c.z)
            Matrix.scaleM(top(), 0, 1.44f * shadowScale, 1f, 1.44f * shadowScale)
            drawMesh(discMesh, 0.14f, 0.12f, 0.08f, alpha = 0.34f * shadowScale)
            pop()

            if (isFocused || isEquipped || c.breed.rarity.ordinal >= BreedRarity.RARE.ordinal) {
                GLES20.glDepthMask(false)
                push()
                Matrix.translateM(top(), 0, c.x, 0.034f, c.z)
                Matrix.rotateM(top(), 0, t * (if (isFocused) 90f else 35f), 0f, 1f, 0f)
                val ringScale = if (isFocused) 1.24f + sin(t * 6f) * 0.08f else 0.96f
                Matrix.scaleM(top(), 0, ringScale, 0.30f, ringScale)
                val rc = if (isFocused) floatArrayOf(1f, 0.9f, 0.2f) else if (hasEl) c.element.primaryRgb else c.breed.rarity.auraRgb
                drawMesh(ringMesh, rc[0], rc[1], rc[2], emissive = 0.92f, alpha = if (isFocused) 0.94f else 0.50f)
                pop()
                GLES20.glDepthMask(true)
            }

            val bob = when (c.mood) {
                ChickenMood.WALK -> abs(sin(c.walkCycle * 2f)) * 0.06f
                ChickenMood.PECK -> -abs(sin(c.peckPhase)) * 0.06f
                else -> sin(t * 3f + c.breed.id.hashCode()) * 0.025f
            }
            val bodyPitch = if (c.mood == ChickenMood.PECK) abs(sin(c.peckPhase)) * 38f else 0f
            val headPitch = if (c.mood == ChickenMood.PECK) abs(sin(c.peckPhase)) * 28f else sin(t * 2f + c.walkCycle) * 5f
            val flap = if (c.mood == ChickenMood.FLAP || c.happyTimer > 0f) 18f + sin(c.wingPhase) * 46f else 12f + sin(c.wingPhase) * 8f
            val stride = if (c.mood == ChickenMood.WALK) sin(c.walkCycle) * 32f else 0f
            val scale = if (c.breed.rarity == BreedRarity.LEGEND) 1.12f else 1.0f

            push()
            Matrix.translateM(top(), 0, c.x, c.y + 0.875f * scale + bob.coerceAtLeast(0f), c.z)
            Matrix.rotateM(top(), 0, yawDeg, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, bodyPitch, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, scale, scale, scale)

            RoosterModelDrawer.draw(
                meshes = roosterMeshes,
                breed = c.breed,
                t = t,
                flash = if (c.happyTimer > 1.35f) 0.30f else 0f,
                rimAmt = if (hasEl) 0.78f else if (isFocused) 0.58f else 0.32f,
                flapAngleDeg = flap,
                strideDeg = stride,
                headPitchDeg = headPitch,
                headYawDeg = if (c.mood == ChickenMood.IDLE) sin(t * 1.4f + c.breed.id.hashCode()) * 16f else 0f,
                tailWagDeg = sin(t * 3f + c.walkCycle) * 6f,
                push = ::push,
                pop = ::pop,
                top = ::top,
                drawMesh = { mesh, r, g, b, fl, em, al, sp, rs, rr, rg, rb ->
                    drawMesh(
                        mesh, r, g, b, flash = fl, emissive = em, alpha = al, specular = sp, rimStrength = rs,
                        rimR = if (hasEl) c.element.primaryRgb[0] else rr,
                        rimG = if (hasEl) c.element.primaryRgb[1] else rg,
                        rimB = if (hasEl) c.element.primaryRgb[2] else rb
                    )
                }
            )
            pop()

            if (hasEl) {
                ElementAuraDrawer.draw(
                    element = c.element,
                    x = c.x, y = c.y, z = c.z, t = t + c.breed.id.hashCode() * 0.13f, scale = scale,
                    coneMesh = coneMesh, sphereMesh = sphereMesh, ringMesh = ringMesh, starMesh = starMesh,
                    push = ::push, pop = ::pop, top = ::top,
                    drawMesh = { mesh, r, g, b, em, al -> drawMesh(mesh, r, g, b, emissive = em, alpha = al) }
                )
            }

            if (c.happyTimer > 0f || c.starLevel >= 4) {
                push()
                Matrix.translateM(top(), 0, c.x, c.y + 2.08f + sin(t * 5f + c.x) * 0.08f, c.z)
                Matrix.rotateM(top(), 0, t * 140f, 0f, 1f, 0f)
                Matrix.scaleM(top(), 0, 0.30f, 0.30f, 0.30f)
                drawMesh(starMesh, 1f, 0.88f, 0.16f, emissive = 0.90f)
                pop()
            }
        }
    }

    private fun drawParticles() {
        GLES20.glDepthMask(false)
        for (p in particles) {
            val a = (p.life / p.maxLife).coerceIn(0f, 1f)
            push()
            Matrix.translateM(top(), 0, p.x, p.y, p.z)
            if (p.isGrain) {
                Matrix.scaleM(top(), 0, 0.11f, 0.09f, 0.10f)
                drawMesh(sphereMesh, p.r, p.g, p.b, emissive = 0.25f, alpha = a.coerceAtLeast(0.4f))
            } else {
                Matrix.rotateM(top(), 0, globalTime * 220f, 0f, 1f, 0f)
                val sz = 0.24f * a + 0.06f
                Matrix.scaleM(top(), 0, sz, sz, sz)
                drawMesh(starMesh, p.r, p.g, p.b, emissive = 1.0f, alpha = a)
            }
            pop()
        }
        GLES20.glDepthMask(true)
    }

    private fun lerpAngle(a: Float, b: Float, t: Float): Float {
        var diff = b - a
        while (diff > PI.toFloat()) diff -= (2f * PI.toFloat())
        while (diff < -PI.toFloat()) diff += (2f * PI.toFloat())
        return a + diff * t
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
        specular: Float = 0.14f,
        rimStrength: Float = 0.20f,
        rimR: Float = 1f,
        rimG: Float = 0.96f,
        rimB: Float = 0.86f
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
