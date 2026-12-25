package com.example.game.render

import android.opengl.Matrix
import com.example.game.BreedAccessory
import com.example.game.RoosterBreed
import kotlin.math.abs
import kotlin.math.sin

/**
 * Shared sculpted 3D geometry bundle for detailed stylized roosters
 * (used by ArenaRenderer, RoosterTurntableView, and FarmRenderer).
 */
class RoosterMeshSet {
    val body: Mesh = MeshBuilder.roosterBody(rings = 8, segments = 12)
    val neck: Mesh = MeshBuilder.roosterNeck(rings = 5, segments = 10)
    val head: Mesh = MeshBuilder.roosterHead(rings = 6, segments = 10)
    val tailPlume: Mesh = MeshBuilder.tailPlume(segments = 7)
    val wingBlade: Mesh = MeshBuilder.wingBlade()
    val hookedBeak: Mesh = MeshBuilder.hookedBeak()
    val foot: Mesh = MeshBuilder.chickenFoot()
    val sphere: Mesh = MeshBuilder.sphere(rings = 6, segments = 10)
    val cylinder: Mesh = MeshBuilder.cylinder(sides = 8)
    val cone: Mesh = MeshBuilder.cone(sides = 6)
    val box: Mesh = MeshBuilder.box()
}

/**
 * Draws a sculpted, articulated low-poly gamecock with curved torso, hackle collar,
 * layered ruffled wing blades, fanned sickle tail plumes, scalloped multi-fin comb,
 * hooked beak, glossy eyes with catchlights, earlobes, feathered thighs, and clawed feet.
 */
object RoosterModelDrawer {
    fun draw(
        meshes: RoosterMeshSet,
        breed: RoosterBreed,
        t: Float,
        flash: Float,
        rimAmt: Float,
        flapAngleDeg: Float,
        strideDeg: Float,
        headPitchDeg: Float = 0f,
        headYawDeg: Float = 0f,
        tailWagDeg: Float = 0f,
        wingSweepDeg: Float = 0f,
        ninjaRun: Float = 0f,
        push: () -> Unit,
        pop: () -> Unit,
        top: () -> FloatArray,
        drawMesh: (
            mesh: Mesh, r: Float, g: Float, b: Float,
            flash: Float, emissive: Float, alpha: Float,
            specular: Float, rimStrength: Float,
            rimR: Float, rimG: Float, rimB: Float
        ) -> Unit
    ) {
        val rimR = breed.accentRgb[0]
        val rimG = breed.accentRgb[1]
        val rimB = breed.accentRgb[2]
        val spec = 0.28f

        // 1. Sculpted Teardrop Gamecock Torso
        push()
        Matrix.scaleM(top(), 0, 1.04f, 0.96f, 1.06f)
        drawMesh(meshes.body, breed.primaryRgb[0], breed.primaryRgb[1], breed.primaryRgb[2], flash, 0f, 1f, spec, rimAmt, rimR, rimG, rimB)
        pop()

        // 2. Sculpted Overlapping Chest Feather Bib (two rounded puffs for rich silhouette)
        push()
        Matrix.translateM(top(), 0, 0f, 0.08f, 0.36f)
        Matrix.rotateM(top(), 0, 18f, 1f, 0f, 0f)
        Matrix.scaleM(top(), 0, 0.68f, 0.64f, 0.44f)
        drawMesh(meshes.sphere, breed.secondaryRgb[0], breed.secondaryRgb[1], breed.secondaryRgb[2], flash, 0f, 1f, 0.22f, rimAmt, rimR, rimG, rimB)
        pop()
        // Lower belly keel feather tuft
        push()
        Matrix.translateM(top(), 0, 0f, -0.24f, 0.14f)
        Matrix.scaleM(top(), 0, 0.56f, 0.34f, 0.62f)
        drawMesh(meshes.sphere, breed.secondaryRgb[0] * 0.92f, breed.secondaryRgb[1] * 0.92f, breed.secondaryRgb[2] * 0.92f, flash, 0f, 1f, 0.16f, rimAmt * 0.5f, rimR, rimG, rimB)
        pop()

        // 3. Layered Saddle Cape Feathers over Lower Back
        for (side in -1..1) {
            push()
            Matrix.translateM(top(), 0, side * 0.14f, 0.20f, -0.24f)
            Matrix.rotateM(top(), 0, -32f, 1f, 0f, 0f)
            Matrix.rotateM(top(), 0, side * 22f, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, 0.22f, 0.16f, 0.46f)
            drawMesh(meshes.sphere, breed.secondaryRgb[0], breed.secondaryRgb[1], breed.secondaryRgb[2], flash, 0f, 1f, 0.26f, rimAmt, rimR, rimG, rimB)
            pop()
        }

        // 4. Majestic Fan of 5 Curved Sickle Tail Plumes + 2 Shorter Side Plumes
        for (i in -2..2) {
            val archScale = if (i == 0) 1.08f else if (abs(i) == 1) 0.96f else 0.80f
            val flutter = sin(t * 5.0f + i * 0.8f) * 4.5f
            push()
            Matrix.translateM(top(), 0, i * 0.08f, 0.16f + (2 - abs(i)) * 0.05f, -0.44f)
            Matrix.rotateM(top(), 0, tailWagDeg + i * 16f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, -8f - abs(i) * 6f + flutter, 1f, 0f, 0f)
            Matrix.rotateM(top(), 0, i * 14f, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, 0.88f, archScale, archScale)
            val tailCol = if (i % 2 == 0) breed.tailRgb else breed.primaryRgb
            drawMesh(meshes.tailPlume, tailCol[0], tailCol[1], tailCol[2], flash, 0.08f, 1f, 0.34f, rimAmt, rimR, rimG, rimB)
            pop()
        }
        // Highlight tail tips (bright secondary sheen)
        for (side in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, side * 0.16f, 0.10f, -0.46f)
            Matrix.rotateM(top(), 0, tailWagDeg + side * 32f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, -24f, 1f, 0f, 0f)
            Matrix.rotateM(top(), 0, side * 24f, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, 0.62f, 0.56f, 0.62f)
            drawMesh(meshes.tailPlume, breed.accentRgb[0], breed.accentRgb[1], breed.accentRgb[2], flash, 0.14f, 1f, 0.38f, rimAmt, rimR, rimG, rimB)
            pop()
        }

        // 5. Sculpted Layered Wing Blades (primary coverts + lower flight feathers)
        for (side in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, side * 0.36f, 0.08f, 0.04f - ninjaRun * 0.06f)
            Matrix.rotateM(top(), 0, side * (flapAngleDeg - wingSweepDeg * 0.35f), 0f, 0f, 1f)
            Matrix.rotateM(top(), 0, side * -wingSweepDeg * 0.72f, 0f, 1f, 0f)
            Matrix.rotateM(top(), 0, -6f - wingSweepDeg * 0.55f, 1f, 0f, 0f)
            // Rounded wing shoulder cap
            push()
            Matrix.translateM(top(), 0, side * 0.04f, 0.06f, 0.12f)
            Matrix.scaleM(top(), 0, 0.24f, 0.30f, 0.42f)
            drawMesh(meshes.sphere, breed.wingRgb[0], breed.wingRgb[1], breed.wingRgb[2], flash, 0f, 1f, 0.26f, rimAmt, rimR, rimG, rimB)
            pop()
            // Upper main wing blade
            push()
            Matrix.translateM(top(), 0, side * 0.08f, 0.0f, -0.06f)
            Matrix.rotateM(top(), 0, side * -6f, 0f, 1f, 0f)
            Matrix.scaleM(top(), 0, 0.90f, 0.88f, 0.94f)
            drawMesh(meshes.wingBlade, breed.wingRgb[0], breed.wingRgb[1], breed.wingRgb[2], flash, 0f, 1f, 0.26f, rimAmt, rimR, rimG, rimB)
            pop()
            // Lower layered flight feather tips
            for (f in 0..2) {
                push()
                Matrix.translateM(top(), 0, side * (0.09f + f * 0.01f), -0.10f - f * 0.03f, -0.22f - f * 0.16f)
                Matrix.rotateM(top(), 0, side * (-8f - f * 4f), 0f, 1f, 0f)
                Matrix.rotateM(top(), 0, -14f - f * 8f, 1f, 0f, 0f)
                Matrix.scaleM(top(), 0, 0.62f, 0.56f, 0.46f)
                val tipCol = if (f == 1) breed.accentRgb else breed.secondaryRgb
                drawMesh(meshes.wingBlade, tipCol[0], tipCol[1], tipCol[2], flash, 0f, 1f, 0.28f, rimAmt * 0.7f, rimR, rimG, rimB)
                pop()
            }
            // Boxing Gloves Accessory on front of wings
            if (breed.accessory == BreedAccessory.BOXING_GLOVES) {
                push()
                Matrix.translateM(top(), 0, side * 0.18f, -0.04f, 0.34f)
                Matrix.scaleM(top(), 0, 0.34f, 0.31f, 0.36f)
                drawMesh(meshes.sphere, 0.98f, 0.14f, 0.20f, flash, 0.06f, 1f, 0.68f, 0.4f, 1f, 0.7f, 0.6f)
                pop()
                // Thumb bump
                push()
                Matrix.translateM(top(), 0, side * 0.06f, -0.12f, 0.34f)
                Matrix.scaleM(top(), 0, 0.14f, 0.14f, 0.18f)
                drawMesh(meshes.sphere, 0.98f, 0.14f, 0.20f, flash, 0f, 1f, 0.60f, 0.3f, 1f, 0.7f, 0.6f)
                pop()
                // White wrist cuff wrap
                push()
                Matrix.translateM(top(), 0, side * 0.16f, -0.04f, 0.18f)
                Matrix.rotateM(top(), 0, 90f, 1f, 0f, 0f)
                Matrix.scaleM(top(), 0, 0.22f, 0.14f, 0.22f)
                drawMesh(meshes.cylinder, 0.98f, 0.96f, 0.94f, flash, 0f, 1f, 0.2f, 0.2f, 1f, 1f, 1f)
                pop()
            }
            pop()
        }

        // 6. Tapered Hackle Neck + Sculpted Head Group
        push()
        Matrix.translateM(top(), 0, 0f, 0.34f, 0.28f)
        Matrix.rotateM(top(), 0, headYawDeg, 0f, 1f, 0f)
        Matrix.rotateM(top(), 0, headPitchDeg, 1f, 0f, 0f)

        // Ruffled hackle collar neck
        push()
        Matrix.translateM(top(), 0, 0f, 0.12f, 0.04f)
        Matrix.rotateM(top(), 0, 14f, 1f, 0f, 0f)
        Matrix.scaleM(top(), 0, 0.88f, 0.88f, 0.88f)
        drawMesh(meshes.neck, breed.secondaryRgb[0], breed.secondaryRgb[1], breed.secondaryRgb[2], flash, 0f, 1f, 0.24f, rimAmt, rimR, rimG, rimB)
        pop()

        // Ruffled collar mantle tips cascading onto shoulders
        for (i in 0 until 6) {
            val a = (i / 6f) * 360f
            val rad = Math.toRadians(a.toDouble())
            push()
            Matrix.rotateM(top(), 0, a, 0f, 1f, 0f)
            Matrix.translateM(top(), 0, 0f, -0.02f, 0.22f)
            Matrix.rotateM(top(), 0, 32f, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, 0.16f, 0.24f, 0.12f)
            drawMesh(meshes.cone, breed.secondaryRgb[0], breed.secondaryRgb[1], breed.secondaryRgb[2], flash, 0f, 1f, 0.22f, rimAmt * 0.6f, rimR, rimG, rimB)
            pop()
            @Suppress("UNUSED_VARIABLE") val ignored = rad
        }

        // Sculpted Rounded Head
        push()
        Matrix.translateM(top(), 0, 0f, 0.44f, 0.12f)
        drawMesh(meshes.head, breed.primaryRgb[0], breed.primaryRgb[1], breed.primaryRgb[2], flash, 0f, 1f, 0.28f, rimAmt, rimR, rimG, rimB)

        // Scalloped 4-lobe Rooster Comb (rounded organic peaks instead of plain cubes)
        val combHeights = floatArrayOf(0.24f, 0.31f, 0.27f, 0.20f)
        val combZ = floatArrayOf(0.14f, 0.04f, -0.08f, -0.18f)
        val combRot = floatArrayOf(18f, 4f, -12f, -28f)
        for (c in 0..3) {
            push()
            Matrix.translateM(top(), 0, 0f, 0.27f + (if (c == 1) 0.03f else 0f), combZ[c])
            Matrix.rotateM(top(), 0, combRot[c], 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, 0.11f, combHeights[c], 0.14f)
            drawMesh(meshes.sphere, breed.combRgb[0], breed.combRgb[1], breed.combRgb[2], flash, 0.08f, 1f, 0.42f, rimAmt * 0.6f, 1f, 0.5f, 0.4f)
            pop()
        }

        // Hooked Upper Beak + Smaller Lower Beak
        push()
        Matrix.translateM(top(), 0, 0f, 0.01f, 0.26f)
        Matrix.scaleM(top(), 0, 1.05f, 1.05f, 1.08f)
        drawMesh(meshes.hookedBeak, 1.0f, 0.78f, 0.14f, flash, 0f, 1f, 0.72f, 0.25f, 1f, 0.9f, 0.5f)
        pop()
        push()
        Matrix.translateM(top(), 0, 0f, -0.055f, 0.26f)
        Matrix.rotateM(top(), 0, 108f, 1f, 0f, 0f)
        Matrix.scaleM(top(), 0, 0.15f, 0.20f, 0.11f)
        drawMesh(meshes.cone, 0.90f, 0.62f, 0.08f, flash, 0f, 1f, 0.48f, 0.1f, 1f, 0.8f, 0.4f)
        pop()

        // Twin Hanging Red Wattles
        for (side in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, side * 0.055f, -0.15f, 0.25f)
            Matrix.rotateM(top(), 0, side * 10f, 0f, 0f, 1f)
            Matrix.scaleM(top(), 0, 0.09f, 0.19f, 0.11f)
            drawMesh(meshes.sphere, breed.combRgb[0], breed.combRgb[1], breed.combRgb[2], flash, 0.05f, 1f, 0.38f, 0.2f, 1f, 0.5f, 0.4f)
            pop()
        }

        // Cream Cheek/Earlobe Patches + Glossy Expressive Eyes + Catchlights + Fierce Brows
        for (side in -1..1 step 2) {
            // Subtle cheek/earlobe disc
            push()
            Matrix.translateM(top(), 0, side * 0.21f, -0.04f, 0.04f)
            Matrix.scaleM(top(), 0, 0.06f, 0.11f, 0.12f)
            drawMesh(meshes.sphere, 0.98f, 0.92f, 0.82f, flash, 0f, 1f, 0.18f, 0.1f, 1f, 1f, 1f)
            pop()
            // Eye sclera
            push()
            Matrix.translateM(top(), 0, side * 0.20f, 0.07f, 0.14f)
            Matrix.scaleM(top(), 0, 0.095f, 0.12f, 0.12f)
            drawMesh(meshes.sphere, 1.0f, 1.0f, 1.0f, 0f, 0.12f, 1f, 0.5f, 0f, 1f, 1f, 1f)
            pop()
            // Glossy iris pupil
            push()
            Matrix.translateM(top(), 0, side * 0.235f, 0.072f, 0.17f)
            Matrix.scaleM(top(), 0, 0.062f, 0.076f, 0.062f)
            drawMesh(meshes.sphere, 0.07f, 0.07f, 0.12f, 0f, 0f, 1f, 0.9f, 0f, 1f, 1f, 1f)
            pop()
            // Tiny crisp white specular catchlight dot
            push()
            Matrix.translateM(top(), 0, side * 0.256f, 0.095f, 0.19f)
            Matrix.scaleM(top(), 0, 0.025f, 0.025f, 0.025f)
            drawMesh(meshes.sphere, 1f, 1f, 1f, 0f, 0.95f, 1f, 1f, 0f, 1f, 1f, 1f)
            pop()
            // Angled fierce gamecock eyebrow ridge
            push()
            Matrix.translateM(top(), 0, side * 0.21f, 0.145f, 0.17f)
            Matrix.rotateM(top(), 0, -side * 20f, 0f, 0f, 1f)
            Matrix.rotateM(top(), 0, 12f, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, 0.11f, 0.048f, 0.16f)
            drawMesh(meshes.box, breed.tailRgb[0] * 0.5f, breed.tailRgb[1] * 0.4f, breed.tailRgb[2] * 0.4f, flash, 0f, 1f, 0.2f, 0f, 1f, 1f, 1f)
            pop()
        }

        // Breed Accessories
        when (breed.accessory) {
            BreedAccessory.GOLDEN_CROWN -> {
                push()
                Matrix.translateM(top(), 0, 0f, 0.28f, -0.02f)
                Matrix.scaleM(top(), 0, 0.44f, 0.15f, 0.44f)
                drawMesh(meshes.cylinder, 1.0f, 0.85f, 0.12f, 0f, 0.28f, 1f, 0.95f, 0.4f, 1f, 0.95f, 0.5f)
                pop()
                for (p in 0 until 5) {
                    val pa = (p / 5f) * 360f
                    push()
                    Matrix.translateM(top(), 0, 0f, 0.39f, -0.02f)
                    Matrix.rotateM(top(), 0, pa, 0f, 1f, 0f)
                    Matrix.translateM(top(), 0, 0f, 0f, 0.17f)
                    Matrix.scaleM(top(), 0, 0.11f, 0.18f, 0.11f)
                    drawMesh(meshes.cone, 1.0f, 0.92f, 0.28f, 0f, 0.32f, 1f, 0.98f, 0.4f, 1f, 0.95f, 0.5f)
                    pop()
                }
                // Ruby center gem on crown
                push()
                Matrix.translateM(top(), 0, 0f, 0.31f, 0.21f)
                Matrix.scaleM(top(), 0, 0.08f, 0.08f, 0.08f)
                drawMesh(meshes.sphere, 1.0f, 0.12f, 0.36f, 0f, 0.72f, 1f, 1.0f, 0.4f, 1f, 0.4f, 0.6f)
                pop()
            }
            BreedAccessory.CYBER_VISOR -> {
                push()
                Matrix.translateM(top(), 0, 0f, 0.085f, 0.22f)
                Matrix.scaleM(top(), 0, 0.52f, 0.13f, 0.14f)
                drawMesh(meshes.sphere, breed.accentRgb[0], breed.accentRgb[1], breed.accentRgb[2], 0f, 0.94f, 1f, 0.95f, 0.5f, breed.accentRgb[0], breed.accentRgb[1], breed.accentRgb[2])
                pop()
                push()
                Matrix.translateM(top(), 0, 0f, 0.085f, 0.08f)
                Matrix.scaleM(top(), 0, 0.52f, 0.10f, 0.38f)
                drawMesh(meshes.cylinder, 0.10f, 0.12f, 0.24f, 0f, 0f, 1f, 0.65f, 0.2f, 0.2f, 0.9f, 1f)
                pop()
            }
            BreedAccessory.NINJA_HEADBAND -> {
                push()
                Matrix.translateM(top(), 0, 0f, 0.17f, 0f)
                Matrix.scaleM(top(), 0, 0.52f, 0.11f, 0.54f)
                drawMesh(meshes.cylinder, breed.accentRgb[0], breed.accentRgb[1], breed.accentRgb[2], 0f, 0.22f, 1f, 0.25f, 0.2f, 1f, 1f, 1f)
                pop()
                // Metal forehead plate
                push()
                Matrix.translateM(top(), 0, 0f, 0.17f, 0.26f)
                Matrix.scaleM(top(), 0, 0.22f, 0.09f, 0.05f)
                drawMesh(meshes.box, 0.78f, 0.84f, 0.92f, 0f, 0f, 1f, 0.85f, 0.3f, 1f, 1f, 1f)
                pop()
                val waveAmp = 14f + ninjaRun * 22f
                val wave = sin(t * (10f + ninjaRun * 14f)) * waveAmp
                for (side in -1..1 step 2) {
                    push()
                    Matrix.translateM(top(), 0, side * 0.10f, 0.15f + ninjaRun * 0.06f, -0.38f - ninjaRun * 0.12f)
                    Matrix.rotateM(top(), 0, -24f + ninjaRun * 28f + wave * side * 0.6f, 1f, 0f, 0f)
                    Matrix.rotateM(top(), 0, side * (14f - ninjaRun * 6f) + wave * 0.45f, 0f, 1f, 0f)
                    Matrix.scaleM(top(), 0, 0.10f, 0.05f, 0.52f + ninjaRun * 0.34f)
                    drawMesh(meshes.box, breed.accentRgb[0], breed.accentRgb[1], breed.accentRgb[2], 0f, 0.18f + ninjaRun * 0.35f, 1f, 0.2f, 0.2f + ninjaRun * 0.4f, 1f, 1f, 1f)
                    pop()
                }
            }
            BreedAccessory.BOXING_GLOVES -> {
                // Championship belt collar ring
                push()
                Matrix.translateM(top(), 0, 0f, -0.32f, -0.02f)
                Matrix.scaleM(top(), 0, 0.44f, 0.09f, 0.44f)
                drawMesh(meshes.cylinder, 0.98f, 0.80f, 0.12f, 0f, 0.18f, 1f, 0.72f, 0.3f, 1f, 0.9f, 0.4f)
                pop()
            }
        }

        pop() // head
        pop() // neck group

        // 7. Feathered Drumstick Thighs + Tapered Cylindrical Shanks + Clawed 3-Toe Feet
        for (side in -1..1 step 2) {
            push()
            Matrix.translateM(top(), 0, side * 0.21f, -0.26f, -0.02f)
            Matrix.rotateM(top(), 0, strideDeg * side, 1f, 0f, 0f)
            // Plump feathered thigh drumstick
            push()
            Matrix.translateM(top(), 0, 0f, -0.04f, 0f)
            Matrix.scaleM(top(), 0, 0.23f, 0.30f, 0.25f)
            drawMesh(meshes.sphere, breed.primaryRgb[0] * 0.92f, breed.primaryRgb[1] * 0.92f, breed.primaryRgb[2] * 0.92f, flash, 0f, 1f, 0.18f, rimAmt * 0.5f, rimR, rimG, rimB)
            pop()
            // Scaled golden lower leg shank
            push()
            Matrix.translateM(top(), 0, 0f, -0.34f, -0.02f)
            Matrix.scaleM(top(), 0, 0.105f, 0.42f, 0.105f)
            drawMesh(meshes.cylinder, 0.98f, 0.72f, 0.14f, flash, 0f, 1f, 0.36f, 0.15f, 1f, 0.85f, 0.4f)
            pop()
            // Subtle rooster ankle spur
            push()
            Matrix.translateM(top(), 0, 0f, -0.44f, -0.08f)
            Matrix.rotateM(top(), 0, -110f, 1f, 0f, 0f)
            Matrix.scaleM(top(), 0, 0.06f, 0.12f, 0.06f)
            drawMesh(meshes.cone, 0.96f, 0.90f, 0.74f, flash, 0f, 1f, 0.5f, 0.1f, 1f, 1f, 1f)
            pop()
            // Fanned 3-toed chicken foot with rear toe (resting cleanly at y = -0.82 local)
            push()
            Matrix.translateM(top(), 0, 0f, -0.56f, 0.02f)
            Matrix.scaleM(top(), 0, 1.12f, 1.12f, 1.12f)
            drawMesh(meshes.foot, 1.0f, 0.76f, 0.14f, flash, 0f, 1f, 0.42f, 0.18f, 1f, 0.88f, 0.4f)
            pop()
            pop()
        }
    }
}
