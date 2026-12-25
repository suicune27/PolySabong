package com.example.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.sin

/**
 * Lightweight synthesized pentatonic kung-fu fiesta arcade chiptune loop.
 * Zero external MP3 assets required; runs cleanly on a daemon thread.
 */
class BattleMusicPlayer {
    @Volatile var sfxMuted: Boolean = false
    @Volatile var bgmMuted: Boolean = false
    @Volatile var fighting: Boolean = false
    @Volatile private var running: Boolean = false
    private var audioTrack: AudioTrack? = null
    private var threadRef: Thread? = null

    private val sampleRate = 22050

    // East-Asian / fiesta arcade pentatonic melody in D minor pentatonic (Hz)
    private val fightLead = floatArrayOf(
        587.3f, 0f, 698.5f, 784.0f, 880.0f, 0f, 784.0f, 698.5f,
        587.3f, 523.3f, 587.3f, 0f, 440.0f, 0f, 523.3f, 0f,
        698.5f, 0f, 880.0f, 1046.5f, 880.0f, 784.0f, 698.5f, 587.3f,
        523.3f, 587.3f, 698.5f, 0f, 587.3f, 0f, 0f, 0f
    )
    private val fightBass = floatArrayOf(
        146.8f, 146.8f, 220.0f, 146.8f, 174.6f, 174.6f, 220.0f, 174.6f,
        130.8f, 130.8f, 196.0f, 130.8f, 146.8f, 146.8f, 220.0f, 164.8f
    )
    private val menuNotes = floatArrayOf(
        293.7f, 0f, 349.2f, 0f, 440.0f, 0f, 392.0f, 0f,
        261.6f, 0f, 349.2f, 0f, 392.0f, 0f, 329.6f, 0f
    )

    fun start() {
        if (running) return
        running = true
        threadRef = thread(isDaemon = true, name = "PolySabongBGM") {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(2048)

            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Exception) {
                running = false
                return@thread
            }

            audioTrack = track
            try {
                track.play()
            } catch (_: Exception) {
                running = false
                return@thread
            }

            var step = 0
            var phaseLead = 0.0
            var phaseBass = 0.0

            while (running) {
                val isFight = fighting
                val stepDurationSec = if (isFight) 0.135 else 0.24
                val samplesPerStep = (sampleRate * stepDurationSec).toInt()
                val buf = ShortArray(samplesPerStep)

                if (sfxMuted || bgmMuted) {
                    // Output tiny silence chunk so thread stays responsive
                    try {
                        track.write(buf, 0, buf.size)
                    } catch (_: Exception) {
                        break
                    }
                    step++
                    continue
                }

                val leadFreq = if (isFight) fightLead[step % fightLead.size] else menuNotes[step % menuNotes.size]
                val bassFreq = if (isFight) fightBass[(step / 2) % fightBass.size] else 146.8f
                val drumHit = isFight && (step % 4 == 0 || step % 8 == 6)

                for (i in 0 until samplesPerStep) {
                    val tNorm = i.toFloat() / samplesPerStep.toFloat()
                    var mix = 0.0

                    // Soft square-triangle lead melody
                    if (leadFreq > 0f) {
                        phaseLead += 2.0 * PI * leadFreq / sampleRate
                        val s = sin(phaseLead)
                        val env = (1f - tNorm * 0.72f).coerceIn(0f, 1f) * (tNorm * 14f).coerceAtMost(1f)
                        mix += (s * 0.65 + (if (s >= 0) 0.35 else -0.35)) * env * (if (isFight) 0.14 else 0.08)
                    }

                    // Punchy octave bass pulse
                    phaseBass += 2.0 * PI * bassFreq / sampleRate
                    val bassEnv = (1f - tNorm * 0.55f).coerceIn(0f, 1f)
                    mix += sin(phaseBass) * bassEnv * (if (isFight) 0.16 else 0.07)

                    // Light taiko/arcade kick pulse on combat beats
                    if (drumHit && tNorm < 0.45f) {
                        val kickFreq = 125f - tNorm * 185f
                        val kickEnv = (1f - tNorm / 0.45f)
                        mix += sin(2.0 * PI * kickFreq * (i.toDouble() / sampleRate)) * kickEnv * 0.18
                    }

                    buf[i] = (mix.coerceIn(-0.85, 0.85) * 32767.0).toInt().toShort()
                }

                try {
                    track.write(buf, 0, buf.size)
                } catch (_: Exception) {
                    break
                }
                step++
            }

            try {
                track.stop()
                track.release()
            } catch (_: Exception) {
            }
            audioTrack = null
        }
    }

    fun release() {
        running = false
        try {
            threadRef?.join(300L)
        } catch (_: Exception) {
        }
        threadRef = null
    }
}
