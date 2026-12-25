package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundSynthesizer {
    private val sampleRate = 22050
    private val executor: ExecutorService = Executors.newCachedThreadPool()
    @Volatile var muted: Boolean = false

    fun playGong() = play {
        generate(1.15f) { t ->
            val env = exp(-t * 2.4f)
            val s = 0.45 * sin(2 * PI * 145.0 * t) +
                0.28 * sin(2 * PI * 228.0 * t) +
                0.18 * sin(2 * PI * 319.0 * t) +
                0.12 * sin(2 * PI * 476.0 * t) +
                0.08 * (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 14.0)
            (s * env * 0.72).toFloat()
        }
    }

    fun playPeckHit(heavy: Boolean = false) = play {
        val dur = if (heavy) 0.24f else 0.14f
        generate(dur) { t ->
            val env = exp(-t * if (heavy) 16f else 24f)
            val startFreq = if (heavy) 210.0 else 320.0
            val endFreq = if (heavy) 52.0 else 95.0
            val freq = endFreq + (startFreq - endFreq) * exp(-t * 22.0)
            val punch = sin(2 * PI * freq * t)
            val snap = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 48.0) * 0.55
            ((punch * 0.8 + snap) * env * 0.85).toFloat()
        }
    }

    fun playDashWhoosh() = play {
        val dur = 0.22f
        var lp = 0.0
        generate(dur) { t ->
            val norm = t / dur
            val env = sin(PI * norm).toFloat()
            val noise = Random.nextDouble() * 2.0 - 1.0
            lp = lp * 0.82 + noise * 0.18
            val sweep = sin(2 * PI * (280.0 + norm * 420.0) * t) * 0.2
            ((lp * 0.9 + sweep) * env * 0.55).toFloat()
        }
    }

    fun playShieldBlock() = play {
        generate(0.28f) { t ->
            val env = exp(-t * 11f)
            val chime = 0.55 * sin(2 * PI * 620.0 * t) + 0.35 * sin(2 * PI * 930.0 * t)
            (chime * env * 0.65).toFloat()
        }
    }

    fun playShurikenThrow() = play {
        generate(0.18f) { t ->
            val env = exp(-t * 18f)
            val freq = 980.0 - t * 2400.0
            val blade = sin(2 * PI * freq.coerceAtLeast(240.0) * t)
            val hiss = (Random.nextDouble() * 2.0 - 1.0) * 0.32
            ((blade * 0.65 + hiss) * env * 0.6).toFloat()
        }
    }

    fun playMeteorSlam() = play {
        generate(0.45f) { t ->
            val env = exp(-t * 6.5f)
            val freq = 42.0 + 180.0 * exp(-t * 15.0)
            val boom = sin(2 * PI * freq * t)
            val rubble = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 9.0) * 0.5
            ((boom * 0.85 + rubble) * env * 0.92).toFloat()
        }
    }

    fun playKungFuKick() = play {
        generate(0.36f) { t ->
            val env = exp(-t * 8.5f)
            val freq = 90.0 + 460.0 * exp(-t * 18.0)
            val tone = sin(2 * PI * freq * t)
            val harmonic = sin(2 * PI * freq * 2.0 * t) * 0.35
            val swoosh = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 12.0) * 0.4
            ((tone * 0.7 + harmonic + swoosh) * env * 0.75).toFloat()
        }
    }

    fun playRoosterCrowKO() = play {
        generate(0.95f) { t ->
            val (freq, env) = when {
                t < 0.16f -> {
                    val u = t / 0.16f
                    Pair(620.0 + u * 260.0, sin(PI * u).toFloat())
                }
                t < 0.34f -> {
                    val u = (t - 0.16f) / 0.18f
                    Pair(740.0 + u * 240.0, sin(PI * u).toFloat())
                }
                else -> {
                    val u = ((t - 0.34f) / 0.61f).coerceIn(0f, 1f)
                    val vib = 28.0 * sin(2 * PI * 18.0 * t)
                    Pair(1060.0 - u * 260.0 + vib, (1f - u) * (1f - 0.3f * u))
                }
            }
            val sq = sin(2 * PI * freq * t) + 0.35 * sin(2 * PI * freq * 2.0 * t) + 0.15 * sin(2 * PI * freq * 3.0 * t)
            (sq * env * 0.32).toFloat()
        }
    }

    fun playCrowdCheer() = play {
        val dur = 1.05f
        var lp = 0.0
        generate(dur) { t ->
            val norm = t / dur
            val env = if (norm < 0.15f) norm / 0.15f else (1f - (norm - 0.15f) / 0.85f).coerceAtLeast(0f)
            val noise = Random.nextDouble() * 2.0 - 1.0
            lp = lp * 0.75 + noise * 0.25
            val swell = 0.7 + 0.3 * sin(2 * PI * 6.5 * t)
            (lp * env * swell * 0.52).toFloat()
        }
    }

    fun playEggCrack() = play {
        generate(0.24f) { t ->
            val pulse1 = if (t < 0.06f) (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 45.0) else 0.0
            val pulse2 = if (t in 0.09f..0.18f) (Random.nextDouble() * 2.0 - 1.0) * exp(-(t - 0.09) * 38.0) else 0.0
            ((pulse1 + pulse2) * 0.75).toFloat()
        }
    }

    fun playLegendFanfare() = play {
        generate(0.95f) { t ->
            val freq = when {
                t < 0.16f -> 523.25 // C5
                t < 0.32f -> 659.25 // E5
                t < 0.48f -> 783.99 // G5
                else -> 1046.50     // C6
            }
            val localT = when {
                t < 0.16f -> t
                t < 0.32f -> t - 0.16f
                t < 0.48f -> t - 0.32f
                else -> t - 0.48f
            }
            val env = exp(-localT * if (t < 0.48f) 6f else 3f)
            val tone = 0.55 * sin(2 * PI * freq * t) + 0.25 * sin(2 * PI * freq * 1.5 * t) + 0.15 * sin(2 * PI * freq * 2.0 * t)
            (tone * env * 0.52).toFloat()
        }
    }

    fun playCoin() = play {
        generate(0.28f) { t ->
            val freq = if (t < 0.1f) 880.0 else 1318.5
            val env = exp(-(if (t < 0.1f) t else t - 0.1f) * 18f)
            (sin(2 * PI * freq * t) * env * 0.38).toFloat()
        }
    }

    fun playClick() = play {
        generate(0.06f) { t ->
            val env = exp(-t * 50f)
            (sin(2 * PI * 580.0 * t) * env * 0.32).toFloat()
        }
    }

    /** Triumphant rooster victory crow ("Cock-a-doodle-doo!") for champion taunts. */
    fun playVictoryCrow() = play {
        generate(1.28f) { t ->
            val (freq, env) = when {
                t < 0.14f -> {
                    val u = t / 0.14f
                    Pair(660.0 + u * 280.0, sin(PI * u).toFloat())
                }
                t < 0.28f -> {
                    val u = (t - 0.14f) / 0.14f
                    Pair(780.0 + u * 260.0, sin(PI * u).toFloat())
                }
                t < 0.42f -> {
                    val u = (t - 0.28f) / 0.14f
                    Pair(880.0 + u * 310.0, sin(PI * u).toFloat())
                }
                else -> {
                    val u = ((t - 0.42f) / 0.86f).coerceIn(0f, 1f)
                    val vib = 34.0 * sin(2 * PI * 19.0 * t)
                    Pair(1210.0 - u * 290.0 + vib, (1f - u) * (1f - 0.22f * u))
                }
            }
            val voice = 0.52 * sin(2 * PI * freq * t) +
                0.30 * sin(2 * PI * freq * 2.0 * t) +
                0.18 * sin(2 * PI * freq * 3.0 * t)
            (voice * env * 0.36).toFloat()
        }
    }

    /** Dramatic 3D clash intro swell + bass slam when "FIGHT!" erupts. */
    fun playIntroClash() = play {
        generate(0.68f) { t ->
            val env = exp(-t * 4.8f)
            val subFreq = 46.0 + 210.0 * exp(-t * 16.0)
            val sub = sin(2 * PI * subFreq * t) * 0.65
            val brass = (sin(2 * PI * 220.0 * t) + 0.5 * sin(2 * PI * 330.0 * t) + 0.35 * sin(2 * PI * 440.0 * t)) * 0.24
            val spark = (Random.nextDouble() * 2.0 - 1.0) * exp(-t * 14.0) * 0.32
            ((sub + brass + spark) * env * 0.88).toFloat()
        }
    }

    /** Bold announcer callout horn stinger (First Strike, Perfect, Boss Battle, Champion). */
    fun playAnnouncerStinger(big: Boolean = false) = play {
        val dur = if (big) 0.72f else 0.38f
        generate(dur) { t ->
            val env = exp(-t * if (big) 4.2f else 7.5f)
            val f1 = if (big) 329.63 else 440.0
            val f2 = if (big) 493.88 else 554.37
            val f3 = if (big) 659.25 else 659.25
            val chord = 0.45 * sin(2 * PI * f1 * t) +
                0.32 * sin(2 * PI * f2 * t) +
                0.28 * sin(2 * PI * f3 * t)
            val punch = if (t < 0.08f) sin(2 * PI * (180.0 - t * 1200.0) * t) * exp(-t * 32.0) * 0.35 else 0.0
            ((chord + punch) * env * 0.54).toFloat()
        }
    }

    /** Short rhythmic cluck/bawk taunt chirp. */
    fun playTauntBawk() = play {
        generate(0.32f) { t ->
            val f = if (t < 0.14f) 520.0 + (t / 0.14f) * 280.0 else 640.0 + ((t - 0.14f) / 0.18f) * 260.0
            val env = if (t < 0.14f) sin(PI * (t / 0.14f)) else if (t > 0.16f) sin(PI * ((t - 0.16f) / 0.16f)) else 0.0
            ((sin(2 * PI * f * t) + 0.35 * sin(2 * PI * f * 2.0 * t)) * env * 0.34).toFloat()
        }
    }

    /** Elastic springy twang + bounce pop when a fighter ricochets off arena ropes. */
    fun playRopeBounce() = play {
        generate(0.28f) { t ->
            val env = exp(-t * 9.5f)
            val wobble = 1.0 + 0.28 * sin(2 * PI * 32.0 * t)
            val baseFreq = (135.0 + 185.0 * (1.0 - exp(-t * 14.0))) * wobble
            val twang = 0.72 * sin(2 * PI * baseFreq * t) + 0.28 * sin(2 * PI * baseFreq * 1.9 * t)
            val thump = if (t < 0.06f) sin(2 * PI * 90.0 * t) * exp(-t * 38.0) * 0.55 else 0.0
            ((twang * 0.75 + thump) * env * 0.72).toFloat()
        }
    }

    /** Playful quick chime when sending or receiving an Online 1v1 reaction emote. */
    fun playEmoteChime() = play {
        generate(0.20f) { t ->
            val f = if (t < 0.08f) 698.46 else 1046.50
            val localT = if (t < 0.08f) t else t - 0.08f
            val env = exp(-localT * 20f)
            (sin(2 * PI * f * t) * env * 0.32).toFloat()
        }
    }

    private fun play(producer: () -> ShortArray) {
        if (muted) return
        executor.execute {
            try {
                val pcm = producer()
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(pcm.size * 2)
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.play()
                val sleepMs = (pcm.size * 1000L) / sampleRate + 60L
                Thread.sleep(sleepMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Ignore transient emulator audio errors
            }
        }
    }

    private inline fun generate(durationSec: Float, sample: (Float) -> Float): ShortArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / sampleRate.toFloat()
            val v = sample(t).coerceIn(-1f, 1f)
            out[i] = (v * 32767f).toInt().toShort()
        }
        return out
    }

    fun release() {
        executor.shutdownNow()
    }
}
