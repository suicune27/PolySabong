package com.example.game.render

import android.opengl.GLES20

class FlatShader {
    val programId: Int

    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uNormalMatrix: Int
    val uColor: Int
    val uLightDir: Int
    val uCameraPos: Int
    val uFlash: Int
    val uEmissive: Int
    val uSpecular: Int
    val uRimStrength: Int
    val uRimColor: Int
    val uAlpha: Int
    val uFogColor: Int

    val aPosition: Int
    val aNormal: Int

    init {
        val vertexSrc = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat3 uNormalMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldNormal;
            varying vec3 vWorldPos;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(uNormalMatrix * aNormal);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fragmentSrc = """
            precision mediump float;
            uniform vec3 uColor;
            uniform vec3 uLightDir;
            uniform vec3 uCameraPos;
            uniform float uFlash;
            uniform float uEmissive;
            uniform float uSpecular;
            uniform float uRimStrength;
            uniform vec3 uRimColor;
            uniform float uAlpha;
            uniform vec3 uFogColor;
            varying vec3 vWorldNormal;
            varying vec3 vWorldPos;
            void main() {
                vec3 n = normalize(vWorldNormal);
                vec3 l = normalize(uLightDir);
                vec3 v = normalize(uCameraPos - vWorldPos);

                // Warm golden sunset key light + subtle back fill light
                float diff = max(dot(n, l), 0.0);
                float wrapDiff = max((dot(n, l) + 0.35) / 1.35, 0.0);
                vec3 fillDir = normalize(vec3(-0.65, 0.35, -0.55));
                float fill = max(dot(n, fillDir), 0.0);

                // Rich hemisphere ambient (cool twilight violet sky vs warm sand bounce)
                float hemi = n.y * 0.5 + 0.5;
                vec3 skyAmb = vec3(0.46, 0.38, 0.68);
                vec3 groundAmb = vec3(0.40, 0.25, 0.16);
                vec3 ambient = mix(groundAmb, skyAmb, hemi);

                vec3 sunColor = vec3(1.0, 0.90, 0.72);
                vec3 fillColor = vec3(0.55, 0.42, 0.92);

                // Stylized crisp Blinn-Phong specular highlight
                vec3 h = normalize(l + v);
                float spec = pow(max(dot(n, h), 0.0), 22.0) * uSpecular;

                // Crisp Fresnel rim light so fighters pop against the twilight arena
                float fresnel = pow(1.0 - max(dot(n, v), 0.0), 2.6);
                vec3 rim = uRimColor * fresnel * uRimStrength;

                vec3 lit = uColor * (ambient * 0.85 + sunColor * mix(diff, wrapDiff, 0.32) * 0.98 + fillColor * fill * 0.34)
                    + sunColor * spec
                    + rim;

                // Emissive boost for neon visors, lanterns, banners, stars, slash arcs
                lit = mix(lit, uColor * 1.32, uEmissive);

                // Impact hit flash
                lit = mix(lit, vec3(1.0, 0.98, 0.88), uFlash);

                // Warm twilight distance fog
                float dist = length(vWorldPos.xz);
                float fogFactor = clamp((dist - 30.0) / 38.0, 0.0, 0.65);
                vec3 finalColor = mix(lit, uFogColor, fogFactor);

                gl_FragColor = vec4(finalColor, uAlpha);
            }
        """.trimIndent()

        val vShader = compile(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fShader = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)

        programId = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vShader)
            GLES20.glAttachShader(it, fShader)
            GLES20.glLinkProgram(it)
            val status = IntArray(1)
            GLES20.glGetProgramiv(it, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) {
                val log = GLES20.glGetProgramInfoLog(it)
                GLES20.glDeleteProgram(it)
                throw RuntimeException("Shader link failed: $log")
            }
        }

        uMvpMatrix = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uNormalMatrix = GLES20.glGetUniformLocation(programId, "uNormalMatrix")
        uColor = GLES20.glGetUniformLocation(programId, "uColor")
        uLightDir = GLES20.glGetUniformLocation(programId, "uLightDir")
        uCameraPos = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uFlash = GLES20.glGetUniformLocation(programId, "uFlash")
        uEmissive = GLES20.glGetUniformLocation(programId, "uEmissive")
        uSpecular = GLES20.glGetUniformLocation(programId, "uSpecular")
        uRimStrength = GLES20.glGetUniformLocation(programId, "uRimStrength")
        uRimColor = GLES20.glGetUniformLocation(programId, "uRimColor")
        uAlpha = GLES20.glGetUniformLocation(programId, "uAlpha")
        uFogColor = GLES20.glGetUniformLocation(programId, "uFogColor")

        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormal = GLES20.glGetAttribLocation(programId, "aNormal")
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile failed: $log")
        }
        return shader
    }

    fun use() {
        GLES20.glUseProgram(programId)
    }
}

/**
 * Smooth vertical sunset-twilight gradient sky shader rendered behind all 3D geometry.
 */
class SkyShader {
    val programId: Int
    val aPosition: Int
    val uTopColor: Int
    val uMidColor: Int
    val uHorizonColor: Int

    init {
        val vertexSrc = """
            attribute vec2 aPosition;
            varying float vY;
            void main() {
                vY = aPosition.y * 0.5 + 0.5;
                gl_Position = vec4(aPosition, 0.999, 1.0);
            }
        """.trimIndent()

        val fragmentSrc = """
            precision mediump float;
            uniform vec3 uTopColor;
            uniform vec3 uMidColor;
            uniform vec3 uHorizonColor;
            varying float vY;
            void main() {
                vec3 col;
                if (vY > 0.52) {
                    col = mix(uMidColor, uTopColor, smoothstep(0.52, 0.98, vY));
                } else {
                    col = mix(uHorizonColor, uMidColor, smoothstep(0.18, 0.52, vY));
                }
                gl_FragColor = vec4(col, 1.0);
            }
        """.trimIndent()

        val vShader = compile(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fShader = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)

        programId = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vShader)
            GLES20.glAttachShader(it, fShader)
            GLES20.glLinkProgram(it)
        }
        aPosition = GLES20.glGetAttribLocation(programId, "aPosition")
        uTopColor = GLES20.glGetUniformLocation(programId, "uTopColor")
        uMidColor = GLES20.glGetUniformLocation(programId, "uMidColor")
        uHorizonColor = GLES20.glGetUniformLocation(programId, "uHorizonColor")
    }

    private fun compile(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }

    fun use() = GLES20.glUseProgram(programId)
}
