package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class StudioSoundCue {
    WHEEL_TICK,
    WHEEL_WIN,
    TIMER_FINISH,
    CARD_SWIPE,
    PAGE_FLIP
}

object StudioSoundEngine {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var isMuted: Boolean = false

    private val tickChannel = Channel<Unit>(
        capacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )

    private val tickPcm: ShortArray by lazy { synthesizeWheelTick() }
    private val winPcm: ShortArray by lazy { synthesizeWheelWin() }
    private val timerPcm: ShortArray by lazy { synthesizeTimerFinish() }
    private val swipePcm: ShortArray by lazy { synthesizeCardSwipe() }
    private val pageFlipPcm: ShortArray by lazy { synthesizePageFlip() }

    init {
        scope.launch {
            for (ignored in tickChannel) {
                playPcmBlocking(tickPcm, volume = 0.45f)
            }
        }
    }

    fun play(cue: StudioSoundCue) {
        if (isMuted) return
        when (cue) {
            StudioSoundCue.WHEEL_TICK -> tickChannel.trySend(Unit)
            StudioSoundCue.WHEEL_WIN -> scope.launch { playPcmBlocking(winPcm, volume = 0.7f) }
            StudioSoundCue.TIMER_FINISH -> scope.launch { playPcmBlocking(timerPcm, volume = 0.8f) }
            StudioSoundCue.CARD_SWIPE -> scope.launch { playPcmBlocking(swipePcm, volume = 0.55f) }
            StudioSoundCue.PAGE_FLIP -> scope.launch { playPcmBlocking(pageFlipPcm, volume = 0.6f) }
        }
    }

    private suspend fun playPcmBlocking(samples: ShortArray, volume: Float) {
        if (isMuted || samples.isEmpty()) return
        var track: AudioTrack? = null
        try {
            val byteCount = samples.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSize = maxOf(byteCount, minBuf)

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferSize)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(samples, 0, samples.size)
            track.setVolume(volume.coerceIn(0f, 1f))
            track.play()

            val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 35L
            delay(durationMs)
        } catch (_: Throwable) {
            // Silently ignore on environments without an audio sink
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }

    private fun synthesizeWheelTick(): ShortArray {
        val count = (SAMPLE_RATE * 0.018).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 210.0)
            val freq = 980.0 - t * 18000.0
            val wave = sin(2.0 * PI * freq.coerceAtLeast(320.0) * t)
            (wave * env * 0.55 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeWheelWin(): ShortArray {
        val count = (SAMPLE_RATE * 0.42).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val n1 = sin(2.0 * PI * 523.25 * t) * exp(-t * 9.0) // C5
            val t2 = (t - 0.09).coerceAtLeast(0.0)
            val n2 = if (t >= 0.09) sin(2.0 * PI * 783.99 * t2) * exp(-t2 * 7.5) else 0.0 // G5
            val mix = (n1 * 0.45 + n2 * 0.55)
            (mix * 0.65 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeTimerFinish(): ShortArray {
        val count = (SAMPLE_RATE * 0.65).toInt()
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val bell1 = (sin(2.0 * PI * 880.0 * t) + 0.35 * sin(2.0 * PI * 1760.0 * t)) * exp(-t * 7.0)
            val t2 = (t - 0.18).coerceAtLeast(0.0)
            val bell2 = if (t >= 0.18) {
                (sin(2.0 * PI * 1174.66 * t2) + 0.3 * sin(2.0 * PI * 2349.32 * t2)) * exp(-t2 * 6.0)
            } else 0.0
            val mix = (bell1 * 0.45 + bell2 * 0.55)
            (mix * 0.6 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizeCardSwipe(): ShortArray {
        val count = (SAMPLE_RATE * 0.095).toInt()
        var prev = 0.0
        val rng = Random(42)
        return ShortArray(count) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val norm = i.toDouble() / count
            val env = sin(PI * norm) * exp(-t * 14.0)
            val white = rng.nextDouble() * 2.0 - 1.0
            // Soft low-passed paper brush sound
            prev = prev * 0.65 + white * 0.35
            val sample = (prev + 0.25 * sin(2.0 * PI * (360.0 - 160.0 * norm) * t)) * env
            (sample * 0.55 * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    private fun synthesizePageFlip(): ShortArray {
        val count = (SAMPLE_RATE * 0.145).toInt()
        var lp1 = 0.0
        var lp2 = 0.0
        var lastWhite = 0.0
        val rng = Random(137)
        return ShortArray(count) { i ->
            val norm = i.toDouble() / count
            val t = i.toDouble() / SAMPLE_RATE
            val white = rng.nextDouble() * 2.0 - 1.0
            // Band-shaped crisp paper rustle + gentle air swoosh
            val hp = white - lastWhite * 0.72
            lastWhite = white
            lp1 = lp1 * 0.42 + hp * 0.58
            lp2 = lp2 * 0.78 + white * 0.22
            val sweepEnv = sin(PI * norm) * exp(-t * 8.5)
            val snap = if (norm in 0.42..0.68) {
                val p = (norm - 0.42) / 0.26
                sin(PI * p) * 0.35 * sin(2.0 * PI * 420.0 * t)
            } else 0.0
            val sample = (lp1 * 0.78 + lp2 * 0.32) * sweepEnv + snap
            (sample * 0.72 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
    }
}
