package com.example.game.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

private const val AUDIO_TAG = "SoundEngine"

enum class SoundEffect {
    BUTTON_CLICK,
    WEAPON_FIRE,
    HIT_TICK,
    CRIT_HIT,
    XP_PICKUP,
    LEVEL_UP,
    POWER_UP_SURGE,
    EVOLUTION,
    BOSS_WARNING,
    PLAYER_HURT,
    SPECIAL_DASH,
    VICTORY,
    GAME_OVER
}

/**
 * High-impact, zero-drop 44.1 kHz continuous real-time polyphonic AudioTrack (MODE_STREAM) mixer.
 * Plays up to 16 simultaneous punchy SFX voices + subtle upbeat action pulse so audio NEVER
 * drops, blocks, or fails minBufferSize on emulators or physical Android devices.
 */
class SoundEngine {

    private val sampleRate = 44100
    private val clipCache = HashMap<SoundEffect, FloatArray>()

    private class ActiveVoice {
        @Volatile var samples: FloatArray? = null
        @Volatile var pos: Int = 0
        @Volatile var gain: Float = 1f
        @Volatile var active: Boolean = false
    }

    private val voices = Array(16) { ActiveVoice() }
    private val voiceLock = Any()

    @Volatile
    var sfxVolume: Float = 0.92f

    @Volatile
    var musicVolume: Float = 0.55f

    @Volatile
    var inCombat: Boolean = false

    private var lastHitTimeMs = 0L
    private var lastXpTimeMs = 0L
    private var lastFireTimeMs = 0L

    private val running = AtomicBoolean(false)
    private var audioThread: Thread? = null

    init {
        prebakeClips()
        startMixerLoop()
    }

    private fun startMixerLoop() {
        if (!running.compareAndSet(false, true)) return
        audioThread = Thread({
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                val chunkFrames = 512 // ~11.6ms ultra-low-latency mixing chunks
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                val format = AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()

                track = AudioTrack.Builder()
                    .setAudioAttributes(attrs)
                    .setAudioFormat(format)
                    .setBufferSizeInBytes(maxOf(minBuf, chunkFrames * 4))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (track.state != AudioTrack.STATE_INITIALIZED) {
                    Log.e(AUDIO_TAG, "AudioTrack failed to initialize (state=${track.state})")
                    return@Thread
                }

                track.play()
                val outBuf = ShortArray(chunkFrames)
                var musicSampleIdx = 0L

                // Upbeat dark-fantasy heroic bassline notes (Hz)
                val bassNotes = floatArrayOf(110f, 110f, 130.81f, 146.83f, 110f, 110f, 164.81f, 146.83f)
                val arpNotes = floatArrayOf(440f, 523.25f, 659.25f, 523.25f, 440f, 587.33f, 659.25f, 783.99f)
                val samplesPerBeat = (sampleRate * 0.235f).toInt() // ~127 BPM energetic action groove

                while (running.get()) {
                    val mVol = if (inCombat) musicVolume else musicVolume * 0.28f
                    var anySound = mVol > 0.01f

                    for (i in 0 until chunkFrames) {
                        var mix = 0f

                        // 1. Subtle rhythmic heroic synth bed when ambient/music volume > 0
                        if (mVol > 0.01f) {
                            val beatIndex = ((musicSampleIdx / samplesPerBeat) % bassNotes.size).toInt()
                            val beatPos = (musicSampleIdx % samplesPerBeat).toFloat() / samplesPerBeat
                            val bassFreq = bassNotes[beatIndex]
                            val bassEnv = exp((-3.6f * beatPos).toDouble()).toFloat()
                            val bassWave = sin(2.0 * PI * bassFreq * musicSampleIdx / sampleRate).toFloat()
                            val subWave = sin(2.0 * PI * (bassFreq * 0.5f) * musicSampleIdx / sampleRate).toFloat()

                            var bed = (bassWave * 0.55f + subWave * 0.45f) * bassEnv * 0.14f
                            if (inCombat) {
                                // Crisp melodic heroic pulse on offbeats during battle
                                val arpFreq = arpNotes[beatIndex]
                                val arpEnv = exp((-6.5f * beatPos).toDouble()).toFloat()
                                val arpWave = sin(2.0 * PI * arpFreq * musicSampleIdx / sampleRate).toFloat()
                                // Punchy soft kick on even beats
                                val kick = if (beatIndex % 2 == 0 && beatPos < 0.22f) {
                                    val kt = beatPos / 0.22f
                                    sin(2.0 * PI * (120f - 85f * kt) * (beatPos * 0.235f)).toFloat() * (1f - kt) * 0.22f
                                } else 0f
                                bed += arpWave * arpEnv * 0.055f + kick
                            }
                            mix += bed * mVol
                        }
                        musicSampleIdx++

                        // 2. Mix all active SFX voices cleanly
                        for (v in voices) {
                            if (!v.active) continue
                            val data = v.samples ?: continue
                            val p = v.pos
                            if (p < data.size) {
                                mix += data[p] * v.gain
                                v.pos = p + 1
                                anySound = true
                            } else {
                                v.active = false
                                v.samples = null
                            }
                        }

                        // Soft-clipping limiter so loud combat sounds stay punchy without harsh distortion
                        val limited = tanh(mix.toDouble() * 1.15).toFloat()
                        outBuf[i] = (limited * 32000f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    }

                    if (!anySound) {
                        // Still write quiet zeros to keep stream alive & instant-response
                        outBuf.fill(0)
                    }
                    track.write(outBuf, 0, chunkFrames)
                }
            } catch (t: Throwable) {
                Log.e(AUDIO_TAG, "Audio mixer error: ${t.message}", t)
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
            }
        }, "EquationAudioMixer").apply {
            priority = Thread.MAX_PRIORITY
            isDaemon = true
            start()
        }
    }

    fun play(effect: SoundEffect) {
        val vol = sfxVolume
        if (vol <= 0.01f) return
        val now = System.currentTimeMillis()
        when (effect) {
            SoundEffect.HIT_TICK -> {
                if (now - lastHitTimeMs < 48L) return
                lastHitTimeMs = now
            }
            SoundEffect.XP_PICKUP -> {
                if (now - lastXpTimeMs < 38L) return
                lastXpTimeMs = now
            }
            SoundEffect.WEAPON_FIRE -> {
                if (now - lastFireTimeMs < 72L) return
                lastFireTimeMs = now
            }
            else -> Unit
        }

        val clip = clipCache[effect] ?: return
        synchronized(voiceLock) {
            // Find inactive slot or steal oldest playing voice
            val slot = voices.firstOrNull { !it.active } ?: voices.maxByOrNull { it.pos } ?: voices[0]
            slot.samples = clip
            slot.pos = 0
            slot.gain = (vol * 1.15f).coerceIn(0f, 1.35f)
            slot.active = true
        }
    }

    fun release() {
        running.set(false)
        audioThread?.interrupt()
    }

    private fun prebakeClips() {
        // Bold, high-energy AAA arcade waveforms (0.72 - 0.96 amplitude!)
        clipCache[SoundEffect.BUTTON_CLICK] = synthPunchSweep(0.065f, 580f, 940f, 0.72f, harmonic = 0.35f)
        clipCache[SoundEffect.WEAPON_FIRE] = synthLaserFire(0.095f, 680f, 190f, 0.74f)
        clipCache[SoundEffect.HIT_TICK] = synthImpactTick(0.055f, 260f, 95f, 0.68f)
        clipCache[SoundEffect.CRIT_HIT] = synthPunchSweep(0.115f, 880f, 1620f, 0.88f, harmonic = 0.45f)
        clipCache[SoundEffect.XP_PICKUP] = synthCrystalChime(0.09f, 920f, 1480f, 0.76f)
        clipCache[SoundEffect.SPECIAL_DASH] = synthPunchSweep(0.22f, 260f, 1180f, 0.90f, harmonic = 0.40f)
        clipCache[SoundEffect.PLAYER_HURT] = synthImpactTick(0.22f, 190f, 58f, 0.95f)
        clipCache[SoundEffect.BOSS_WARNING] = synthHornChord(0.65f, floatArrayOf(110f, 164.8f, 220f, 277.2f), 0.95f)
        clipCache[SoundEffect.LEVEL_UP] = synthFanfare(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f), 0.095f, 0.92f)
        clipCache[SoundEffect.POWER_UP_SURGE] = synthFanfare(floatArrayOf(587.33f, 739.99f, 880f, 1174.66f, 1479.98f), 0.08f, 0.96f)
        clipCache[SoundEffect.EVOLUTION] = synthFanfare(floatArrayOf(440f, 554.37f, 659.25f, 880f, 1108.7f, 1318.5f), 0.095f, 0.96f)
        clipCache[SoundEffect.VICTORY] = synthFanfare(floatArrayOf(523.25f, 659.25f, 783.99f, 1046.5f, 1318.5f, 1567.98f), 0.11f, 0.96f)
        clipCache[SoundEffect.GAME_OVER] = synthFanfare(floatArrayOf(392f, 349.2f, 311.1f, 261.6f, 196f), 0.14f, 0.90f)
    }

    private fun synthPunchSweep(durationSec: Float, startHz: Float, endHz: Float, amp: Float, harmonic: Float): FloatArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = FloatArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp((-3.8f * t).toDouble()).toFloat() * (1f - t)
            val raw = (sin(phase) + harmonic * sin(phase * 2.0)).toFloat() / (1f + harmonic)
            out[i] = raw * amp * env
        }
        return out
    }

    private fun synthLaserFire(durationSec: Float, startHz: Float, endHz: Float, amp: Float): FloatArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = FloatArray(count)
        var phase = 0.0
        val rng = Random(42)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz * exp((-1.6 * t)).toFloat().coerceAtLeast(endHz)
            phase += 2.0 * PI * freq / sampleRate
            val env = exp((-4.2 * t)).toFloat()
            val transient = if (t < 0.12f) (rng.nextFloat() * 2f - 1f) * 0.35f * (1f - t / 0.12f) else 0f
            val tone = (sin(phase) * 0.7f + sin(phase * 2.0) * 0.3f).toFloat()
            out[i] = (tone + transient) * amp * env
        }
        return out
    }

    private fun synthImpactTick(durationSec: Float, startHz: Float, endHz: Float, amp: Float): FloatArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = FloatArray(count)
        var phase = 0.0
        val rng = Random(99)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp((-5.0 * t)).toFloat()
            val noise = (rng.nextFloat() * 2f - 1f) * 0.42f * exp((-8.0 * t)).toFloat()
            out[i] = (sin(phase).toFloat() * 0.78f + noise) * amp * env
        }
        return out
    }

    private fun synthCrystalChime(durationSec: Float, f1: Float, f2: Float, amp: Float): FloatArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = if (t < 0.42f) f1 else f2
            val env = exp((-3.2 * t)).toFloat() * (1f - t * 0.4f)
            val s = (sin(2.0 * PI * freq * i / sampleRate) * 0.72 +
                sin(2.0 * PI * freq * 2.0 * i / sampleRate) * 0.28).toFloat()
            out[i] = s * amp * env
        }
        return out
    }

    private fun synthHornChord(durationSec: Float, freqs: FloatArray, amp: Float): FloatArray {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(1)
        val out = FloatArray(count)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val env = sin(PI * t).toFloat()
            var acc = 0.0
            for (f in freqs) {
                acc += sin(2.0 * PI * f * i / sampleRate) + 0.4 * sin(4.0 * PI * f * i / sampleRate)
            }
            out[i] = ((acc / (freqs.size * 1.4)) * amp * env).toFloat()
        }
        return out
    }

    private fun synthFanfare(notes: FloatArray, noteSec: Float, amp: Float): FloatArray {
        val perNote = (sampleRate * noteSec).toInt().coerceAtLeast(1)
        val out = FloatArray(perNote * notes.size)
        for (n in notes.indices) {
            val f = notes[n]
            val offset = n * perNote
            for (i in 0 until perNote) {
                val t = i.toFloat() / perNote
                val env = exp((-2.1 * t)).toFloat()
                val raw = sin(2.0 * PI * f * i / sampleRate) +
                    0.40 * sin(4.0 * PI * f * i / sampleRate) +
                    0.18 * sin(6.0 * PI * f * i / sampleRate)
                out[offset + i] = (raw * 0.66 * amp * env).toFloat()
            }
        }
        return out
    }
}
