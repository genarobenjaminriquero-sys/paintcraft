package com.example.engine

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lightweight zero-asset procedural PCM synthesizer for tactile PaintCraft SFX.
 * Generates crisp retro-painterly tones once into memory and plays them via pooled
 * AudioTrack calls on a dedicated daemon thread (completely safe on Robolectric/JVM).
 */
object PaintSoundEngine {
    enum class SoundFx {
        BLOCK_PLACE,
        BLOCK_BREAK,
        MINE_TAP,
        JUMP,
        HIT_MOB,
        CRIT_HIT,
        PLAYER_HURT,
        EAT,
        SHOOT,
        EXPLOSION,
        TAME_HEART,
        CIRCUIT_CLICK,
        DEATH,
        RESPAWN
    }

    private const val SAMPLE_RATE = 22050
    private val cache = ConcurrentHashMap<SoundFx, ShortArray>()
    private val audioExec = Executors.newSingleThreadExecutor { r ->
        Thread(r, "PaintSoundEngine").apply { isDaemon = true }
    }

    @Volatile
    var enabled: Boolean = true

    fun play(fx: SoundFx) {
        if (!enabled) return
        audioExec.execute {
            try {
                val pcm = cache.getOrPut(fx) { synthesize(fx) }
                playPcm(pcm)
            } catch (_: Throwable) {
                // Safe no-op in headless JVM / Robolectric tests
            }
        }
    }

    private fun playPcm(pcm: ShortArray) {
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuf <= 0) return
        val bufBytes = maxOf(minBuf, pcm.size * 2)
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
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(bufBytes)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(pcm, 0, pcm.size)
        track.play()
        val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 35L
        Thread.sleep(durationMs)
        track.stop()
        track.release()
    }

    private fun synthesize(fx: SoundFx): ShortArray = when (fx) {
        SoundFx.BLOCK_PLACE -> tone(durationMs = 75, fStart = 310f, fEnd = 460f, amp = 0.28f, noiseMix = 0.20f)
        SoundFx.BLOCK_BREAK -> tone(durationMs = 135, fStart = 220f, fEnd = 90f, amp = 0.34f, noiseMix = 0.55f)
        SoundFx.MINE_TAP -> tone(durationMs = 42, fStart = 280f, fEnd = 190f, amp = 0.16f, noiseMix = 0.35f)
        SoundFx.JUMP -> tone(durationMs = 110, fStart = 240f, fEnd = 520f, amp = 0.24f, noiseMix = 0.04f)
        SoundFx.HIT_MOB -> tone(durationMs = 95, fStart = 360f, fEnd = 140f, amp = 0.34f, noiseMix = 0.32f)
        SoundFx.CRIT_HIT -> chordTone(durationMs = 160, freqs = floatArrayOf(540f, 760f, 1080f), amp = 0.36f)
        SoundFx.PLAYER_HURT -> tone(durationMs = 150, fStart = 180f, fEnd = 85f, amp = 0.40f, noiseMix = 0.40f)
        SoundFx.EAT -> pulseTone(durationMs = 170, freq = 390f, pulses = 3, amp = 0.25f)
        SoundFx.SHOOT -> tone(durationMs = 120, fStart = 680f, fEnd = 240f, amp = 0.28f, noiseMix = 0.22f)
        SoundFx.EXPLOSION -> tone(durationMs = 340, fStart = 130f, fEnd = 38f, amp = 0.45f, noiseMix = 0.85f)
        SoundFx.TAME_HEART -> chordTone(durationMs = 240, freqs = floatArrayOf(523f, 659f, 784f), amp = 0.30f)
        SoundFx.CIRCUIT_CLICK -> tone(durationMs = 48, fStart = 880f, fEnd = 660f, amp = 0.22f, noiseMix = 0.08f)
        SoundFx.DEATH -> tone(durationMs = 460, fStart = 330f, fEnd = 75f, amp = 0.42f, noiseMix = 0.15f)
        SoundFx.RESPAWN -> chordTone(durationMs = 320, freqs = floatArrayOf(392f, 523f, 659f, 784f), amp = 0.32f)
    }

    private fun tone(durationMs: Int, fStart: Float, fEnd: Float, amp: Float, noiseMix: Float): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = (1f - t) * (1f - t * 0.3f)
            val freq = fStart + (fEnd - fStart) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val wave = sin(phase).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f)
            val sample = (wave * (1f - noiseMix) + noise * noiseMix) * env * amp
            out[i] = (sample.coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun chordTone(durationMs: Int, freqs: FloatArray, amp: Float): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val stepSize = count / freqs.size.coerceAtLeast(1)
        for (i in 0 until count) {
            val idx = (i / stepSize.coerceAtLeast(1)).coerceIn(0, freqs.lastIndex)
            val localT = (i % stepSize.coerceAtLeast(1)).toFloat() / stepSize.coerceAtLeast(1)
            val env = (1f - localT * 0.7f) * (1f - i.toFloat() / count)
            val wave = sin(2.0 * PI * freqs[idx] * i / SAMPLE_RATE).toFloat()
            out[i] = ((wave * env * amp).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun pulseTone(durationMs: Int, freq: Float, pulses: Int, amp: Float): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val pulseEnv = kotlin.math.abs(sin(t * PI * pulses)).toFloat() * (1f - t * 0.4f)
            val wave = sin(2.0 * PI * (freq + 80f * pulseEnv) * i / SAMPLE_RATE).toFloat()
            val crunch = (Random.nextFloat() * 2f - 1f) * 0.35f
            out[i] = (((wave * 0.65f + crunch) * pulseEnv * amp).coerceIn(-1f, 1f) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }
}
