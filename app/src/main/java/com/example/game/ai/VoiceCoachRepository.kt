package com.example.game.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.util.Log
import com.example.game.data.VoiceLanguage
import com.example.game.engine.VoiceCueId
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.tanh

private const val TAG = "VoiceCoachRepo"
private const val TTS_MODEL_NAME = "gemini-3.1-flash-tts-preview"
private const val TTS_TIMEOUT_MS = 25_000L

sealed interface VoiceCoachStatus {
    data class Ready(val cachedClips: Int, val totalClips: Int) : VoiceCoachStatus
    data class Synthesizing(val cueLabel: String) : VoiceCoachStatus
    data class Speaking(val cueLabel: String) : VoiceCoachStatus
    data class Error(val message: String) : VoiceCoachStatus
}

/**
 * Natural bilingual Nepali + English Voice Coach powered by Gemini 3.1 Flash TTS
 * via Firebase AI Logic (no API key required; secured via Firebase App Check).
 *
 * Uses per-cue synthesis deduplication (so live combat/test callouts NEVER wait behind
 * background prefetch) and plays cached WAV clips via direct boosted AudioTrack PCM
 * streaming (+5dB soft-limited clarity) with MediaPlayer fallback for non-WAV codecs.
 */
class VoiceCoachRepository(context: Context) {

    private val appContext = context.applicationContext
    private val cacheDir = File(appContext.cacheDir, "voice_coach_clips").apply { mkdirs() }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val inFlightCues = ConcurrentHashMap<VoiceCueId, Job>()
    private val playerLock = Any()

    // Lazy Firebase.ai initialization so App Check is guaranteed configured before first call
    private val ttsModel by lazy {
        Firebase.ai.generativeModel(
            modelName = TTS_MODEL_NAME,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
            }
        )
    }

    private var activeAudioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null
    private var activeSpeakJob: Job? = null
    private var prefetchJob: Job? = null
    private var currentPriority: Int = -1
    private val lastCueSpokenAtMs = ConcurrentHashMap<VoiceCueId, Long>()

    @Volatile
    var enabled: Boolean = true

    @Volatile
    var voiceLanguage: VoiceLanguage = VoiceLanguage.BILINGUAL
        set(value) {
            if (field != value) {
                field = value
                lastCueSpokenAtMs.clear()
                _status.value = VoiceCoachStatus.Ready(cachedCount(), VoiceCueId.entries.size)
            }
        }

    @Volatile
    var volume: Float = 0.96f
        set(value) {
            field = value.coerceIn(0f, 1f)
            synchronized(playerLock) {
                runCatching { mediaPlayer?.setVolume(field, field) }
                runCatching { activeAudioTrack?.setVolume(field) }
            }
        }

    var onSpeakingChanged: ((Boolean) -> Unit)? = null

    private val _status = MutableStateFlow<VoiceCoachStatus>(
        VoiceCoachStatus.Ready(cachedCount(), VoiceCueId.entries.size)
    )
    val status: StateFlow<VoiceCoachStatus> = _status.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    fun cachedCount(): Int =
        VoiceCueId.entries.count { clipFile(it).let { f -> f.exists() && f.length() > 64L } }

    private fun clipFile(cue: VoiceCueId): File =
        File(cacheDir, "${voiceLanguage.name.lowercase()}_${cue.cacheKey}.wav")

    /**
     * Prefetches core combat & onboarding voice lines silently in background so
     * in-game coaching triggers instantaneously with zero network delay.
     */
    fun prefetchCoreCues() {
        if (!enabled) return
        prefetchJob?.cancel()
        val priorityCues = listOf(
            VoiceCueId.TUTORIAL_MOVE,
            VoiceCueId.LEVEL_UP_READY,
            VoiceCueId.BOSS_INCOMING,
            VoiceCueId.CHEST_SPAWNED,
            VoiceCueId.SWARM_RIGHT
        )
        prefetchJob = scope.launch {
            for (cue in priorityCues) {
                if (!enabled) break
                val target = clipFile(cue)
                if (target.exists() && target.length() > 64L) continue
                try {
                    synthesizeToCache(cue)
                    if (!_isSpeaking.value) {
                        _status.value = VoiceCoachStatus.Ready(cachedCount(), VoiceCueId.entries.size)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Prefetch skipped for ${cue.name}: ${e.localizedMessage}")
                    if (!_isSpeaking.value) {
                        _status.value = VoiceCoachStatus.Error(
                            e.localizedMessage ?: "Voice coach network unavailable."
                        )
                    }
                    break
                }
            }
        }
    }

    /**
     * Plays a tactical voice cue with priority arbitration & smart anti-spam cooldowns.
     * Never blocked by background prefetch!
     */
    fun speakCue(cue: VoiceCueId, force: Boolean = false) {
        if (!enabled && !force) return
        val now = System.currentTimeMillis()
        val lastAt = lastCueSpokenAtMs[cue] ?: 0L
        if (!force && now - lastAt < 7_000L) return

        // Avoid cutting off a higher-priority callout
        if (!force && _isSpeaking.value && cue.priority < currentPriority) return

        lastCueSpokenAtMs[cue] = now
        currentPriority = cue.priority

        activeSpeakJob?.cancel()
        activeSpeakJob = scope.launch {
            try {
                val file = clipFile(cue)
                val readyFile = if (file.exists() && file.length() > 64L) {
                    file
                } else {
                    _status.value = VoiceCoachStatus.Synthesizing(cue.name)
                    synthesizeToCache(cue)
                }
                playAudioFile(readyFile, cue)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Voice synthesis timed out for ${cue.name}", e)
                _status.value = VoiceCoachStatus.Error("Voice synthesis timed out. Check connection.")
                setSpeaking(false)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice coach failed for ${cue.name}", e)
                _status.value = VoiceCoachStatus.Error(
                    e.localizedMessage ?: "Natural voice synthesis failed."
                )
                setSpeaking(false)
            }
        }
    }

    fun stopPlayback() {
        activeSpeakJob?.cancel()
        stopPlayersOnly()
        currentPriority = -1
        setSpeaking(false)
    }

    private fun stopPlayersOnly() {
        synchronized(playerLock) {
            runCatching {
                activeAudioTrack?.pause()
                activeAudioTrack?.flush()
                activeAudioTrack?.stop()
                activeAudioTrack?.release()
            }
            activeAudioTrack = null
            runCatching {
                mediaPlayer?.stop()
                mediaPlayer?.release()
            }
            mediaPlayer = null
        }
    }

    private suspend fun synthesizeToCache(cue: VoiceCueId): File {
        val lang = voiceLanguage
        val target = clipFile(cue)
        if (target.exists() && target.length() > 64L) return target

        val prompt = buildString {
            append("Say the following energetic gaming coach callout in a ")
            append(lang.ttsStyleInstruction)
            append(" with strong volume and crisp pacing. Speak only this exact line with no extra words: ")
            append(cue.scriptForLanguage(lang))
        }

        val response = withTimeout(TTS_TIMEOUT_MS) {
            ttsModel.generateContent(prompt)
        }

        val audioPart = response.candidates
            .firstOrNull()
            ?.content
            ?.parts
            ?.filterIsInstance<InlineDataPart>()
            ?.firstOrNull { it.mimeType.startsWith("audio/") }
            ?: throw IllegalStateException("Gemini TTS returned no audio payload.")

        val rawBytes = audioPart.inlineData
        if (rawBytes.isEmpty()) {
            throw IllegalStateException("Gemini TTS returned empty audio bytes.")
        }

        val wavBytes = ensurePlayableAudioBytes(rawBytes, audioPart.mimeType)
        val tmp = File(cacheDir, "${lang.name.lowercase()}_${cue.cacheKey}_${System.nanoTime()}.tmp")
        tmp.writeBytes(wavBytes)
        if (!tmp.renameTo(target)) {
            target.writeBytes(wavBytes)
            tmp.delete()
        }
        return target
    }

    /**
     * Plays WAV PCM directly through AudioTrack with soft-limited loudness boost so the
     * voice coach is crystal clear and loud even over intense combat action.
     * Falls back to MediaPlayer for non-RIFF compressed formats (e.g. MP3/OGG).
     */
    private suspend fun playAudioFile(file: File, cue: VoiceCueId) {
        val bytes = file.readBytes()
        val isRiffWav = bytes.size > 44 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()

        if (isRiffWav) {
            playWavViaAudioTrack(bytes, cue)
        } else {
            playViaMediaPlayer(file, cue)
        }
    }

    private suspend fun playWavViaAudioTrack(wavBytes: ByteArray, cue: VoiceCueId) = withContext(Dispatchers.IO) {
        stopPlayersOnly()
        val hdr = ByteBuffer.wrap(wavBytes, 0, 44).order(ByteOrder.LITTLE_ENDIAN)
        val channels = hdr.getShort(22).toInt().coerceIn(1, 2)
        val sampleRate = hdr.getInt(24).coerceIn(8000, 48000)

        // Find "data" chunk offset safely
        var dataOffset = 44
        var dataLen = wavBytes.size - 44
        var pos = 12
        while (pos + 8 <= wavBytes.size) {
            val id = String(wavBytes, pos, 4, Charsets.US_ASCII)
            val chunkLen = ByteBuffer.wrap(wavBytes, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).int
            if (id == "data") {
                dataOffset = pos + 8
                dataLen = chunkLen.coerceAtMost(wavBytes.size - dataOffset)
                break
            }
            pos += 8 + chunkLen.coerceAtLeast(0)
        }

        if (dataLen <= 2) throw IllegalStateException("Empty WAV audio stream.")

        // Convert PCM16LE bytes to boosted ShortArray (+5dB soft-limited voice clarity!)
        val sampleCount = dataLen / 2
        val pcmShorts = ShortArray(sampleCount)
        val bb = ByteBuffer.wrap(wavBytes, dataOffset, dataLen).order(ByteOrder.LITTLE_ENDIAN)
        val gain = (volume * 1.85f).coerceIn(0.1f, 2.0f)
        for (i in 0 until sampleCount) {
            val norm = bb.short / 32768.0
            val boosted = tanh(norm * gain)
            pcmShorts[i] = (boosted * 32400.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }

        val channelMask = if (channels == 2) AudioFormat.CHANNEL_OUT_STEREO else AudioFormat.CHANNEL_OUT_MONO
        val minBuf = AudioTrack.getMinBufferSize(sampleRate, channelMask, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)

        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(sampleRate)
                    .setChannelMask(channelMask)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(minBuf, 8192))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        synchronized(playerLock) {
            activeAudioTrack = track
        }

        try {
            if (track.state != AudioTrack.STATE_INITIALIZED) {
                throw IllegalStateException("Voice AudioTrack failed to initialize.")
            }
            setSpeaking(true)
            _status.value = VoiceCoachStatus.Speaking(cue.name)
            track.play()

            var offset = 0
            val chunk = 2048
            while (offset < pcmShorts.size) {
                val toWrite = minOf(chunk, pcmShorts.size - offset)
                val written = track.write(pcmShorts, offset, toWrite)
                if (written < 0) break
                offset += written
            }
            // Brief tail drain so last syllable never cuts off
            val tailMs = ((minBuf * 500L) / (sampleRate * channels)).coerceIn(80L, 280L)
            kotlinx.coroutines.delay(tailMs)
        } finally {
            synchronized(playerLock) {
                if (activeAudioTrack === track) {
                    activeAudioTrack = null
                }
            }
            runCatching {
                track.stop()
                track.release()
            }
            currentPriority = -1
            setSpeaking(false)
            _status.value = VoiceCoachStatus.Ready(cachedCount(), VoiceCueId.entries.size)
        }
    }

    private suspend fun playViaMediaPlayer(file: File, cue: VoiceCueId) = withContext(Dispatchers.Main) {
        stopPlayersOnly()
        synchronized(playerLock) {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                setDataSource(file.absolutePath)
                setVolume(volume, volume)
                setOnCompletionListener { finished ->
                    synchronized(playerLock) {
                        if (mediaPlayer === finished) {
                            runCatching { finished.release() }
                            mediaPlayer = null
                        }
                    }
                    currentPriority = -1
                    setSpeaking(false)
                    _status.value = VoiceCoachStatus.Ready(cachedCount(), VoiceCueId.entries.size)
                }
                setOnErrorListener { failed, what, extra ->
                    Log.e(TAG, "MediaPlayer error ($what/$extra) on ${cue.name}")
                    synchronized(playerLock) {
                        if (mediaPlayer === failed) {
                            runCatching { failed.release() }
                            mediaPlayer = null
                        }
                    }
                    currentPriority = -1
                    setSpeaking(false)
                    runCatching { file.delete() }
                    _status.value = VoiceCoachStatus.Error("Audio playback error ($what). Retrying next cue.")
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        }
        setSpeaking(true)
        _status.value = VoiceCoachStatus.Speaking(cue.name)
    }

    private fun setSpeaking(speaking: Boolean) {
        _isSpeaking.value = speaking
        onSpeakingChanged?.invoke(speaking)
    }

    private fun ensurePlayableAudioBytes(bytes: ByteArray, mimeType: String): ByteArray {
        val hasRiffHeader = bytes.size >= 4 &&
            bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte()

        val lower = mimeType.lowercase()
        val isRawPcm = !hasRiffHeader && (lower.contains("pcm") || lower.contains("l16") || !lower.contains("mp3") && !lower.contains("ogg"))
        if (!isRawPcm) return bytes

        val sampleRate = Regex("rate=(\\d+)").find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 24000
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * (bitsPerSample / 8)
        val blockAlign = (channels * (bitsPerSample / 8)).toShort()
        val dataSize = bytes.size
        val chunkSize = 36 + dataSize

        val out = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1)
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        out.write(header.array())
        out.write(bytes)
        return out.toByteArray()
    }
}
