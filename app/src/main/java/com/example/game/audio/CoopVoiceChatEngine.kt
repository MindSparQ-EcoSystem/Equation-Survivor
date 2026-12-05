package com.example.game.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Base64
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import kotlin.math.tanh

private const val TAG = "CoopVoiceChat"

/**
 * Real-time Push-to-Talk (Walkie-Talkie) Voice Chat engine for 2-Player Co-op:
 * - Captures microphone audio at 8kHz mono and packs into compact 8-bit PCM Base64 (~8KB/sec,
 *   max 4.2s = ~34KB raw -> ~45KB Base64) for instant low-latency Firestore delivery.
 * - Plays incoming partner voice clips loudly and clearly via AudioTrack with soft-limited boost.
 */
class CoopVoiceChatEngine(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isRecording: Boolean = false
        private set

    private var recordJob: Job? = null
    private var playJob: Job? = null
    private val rawPcmBuffer = ByteArrayOutputStream()
    private val bufferLock = Any()

    fun hasRecordPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Starts capturing voice from device microphone (call while user holds PTT MIC button).
     * Automatically stops at MAX_CLIP_MS to guarantee crisp low-latency packet size.
     */
    fun startRecording(onAutoStopped: (String) -> Unit): Boolean {
        if (!hasRecordPermission() || isRecording) return false

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBuf * 2
            )
        } catch (e: SecurityException) {
            Log.e(TAG, "RECORD_AUDIO permission missing", e)
            return false
        } catch (e: Exception) {
            Log.e(TAG, "AudioRecord creation failed", e)
            return false
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            runCatching { recorder.release() }
            return false
        }

        synchronized(bufferLock) { rawPcmBuffer.reset() }
        isRecording = true

        recordJob = scope.launch {
            val chunk = ShortArray(640) // 80ms at 8kHz
            val maxSamples = (SAMPLE_RATE * MAX_CLIP_SEC).toInt()
            var totalSamples = 0
            var autoHitLimit = false
            try {
                recorder.startRecording()
                while (isActive && isRecording && totalSamples < maxSamples) {
                    val read = recorder.read(chunk, 0, chunk.size)
                    if (read > 0) {
                        synchronized(bufferLock) {
                            for (i in 0 until read) {
                                // Pack 16-bit signed PCM -> 8-bit unsigned PCM with mild vocal presence gain
                                val boosted = (chunk[i] * 1.35f).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                                val u8 = ((boosted shr 8) + 128).coerceIn(0, 255)
                                rawPcmBuffer.write(u8)
                            }
                        }
                        totalSamples += read
                    }
                }
                if (totalSamples >= maxSamples && isRecording) {
                    autoHitLimit = true
                    isRecording = false
                }
            } catch (e: Exception) {
                Log.w(TAG, "Recording stopped with error: ${e.localizedMessage}")
            } finally {
                runCatching { recorder.stop() }
                runCatching { recorder.release() }
                if (autoHitLimit) {
                    val encoded = extractEncodedClip()
                    if (encoded.isNotBlank()) {
                        onAutoStopped(encoded)
                    }
                }
            }
        }
        return true
    }

    /**
     * Stops active recording and returns Base64-encoded 8-bit PCM clip (or empty string if too short).
     */
    fun stopRecordingAndEncode(): String {
        if (!isRecording) return ""
        isRecording = false
        recordJob?.cancel()
        recordJob = null
        return extractEncodedClip()
    }

    private fun extractEncodedClip(): String {
        val bytes = synchronized(bufferLock) {
            val data = rawPcmBuffer.toByteArray()
            rawPcmBuffer.reset()
            data
        }
        // Ignore accidental taps shorter than ~0.22s (1760 bytes at 8kHz)
        if (bytes.size < 1760) return ""
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    /**
     * Plays a partner's received Base64 8-bit PCM voice clip via AudioTrack!
     */
    fun playPartnerClip(audioBase64: String, sampleRate: Int = SAMPLE_RATE, onFinished: () -> Unit = {}) {
        if (audioBase64.isBlank()) return
        playJob?.cancel()
        playJob = scope.launch {
            var track: AudioTrack? = null
            try {
                val u8Bytes = Base64.decode(audioBase64, Base64.DEFAULT)
                if (u8Bytes.size < 320) return@launch
                val pcm16 = ShortArray(u8Bytes.size)
                for (i in u8Bytes.indices) {
                    val centered = ((u8Bytes[i].toInt() and 0xFF) - 128) / 128.0
                    val loud = tanh(centered * 1.95) // Crisp walkie-talkie boost
                    pcm16[i] = (loud * 32200.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                val rate = sampleRate.coerceIn(4000, 24000)
                val minBuf = AudioTrack.getMinBufferSize(
                    rate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(4096)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(rate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(maxOf(minBuf, 8192))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.play()
                    var off = 0
                    while (off < pcm16.size && isActive) {
                        val toWrite = minOf(1024, pcm16.size - off)
                        val written = track.write(pcm16, off, toWrite)
                        if (written < 0) break
                        off += written
                    }
                    kotlinx.coroutines.delay(140L)
                }
            } catch (e: Exception) {
                Log.w(TAG, "Partner clip playback failed: ${e.localizedMessage}")
            } finally {
                runCatching {
                    track?.stop()
                    track?.release()
                }
                onFinished()
            }
        }
    }

    fun release() {
        isRecording = false
        recordJob?.cancel()
        playJob?.cancel()
    }

    companion object {
        const val SAMPLE_RATE = 8000
        const val MAX_CLIP_SEC = 4.0f
    }
}
