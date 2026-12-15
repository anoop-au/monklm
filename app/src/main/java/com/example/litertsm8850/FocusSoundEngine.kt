package com.example.litertsm8850

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.io.File

/**
 * Streaming procedural focus bed. Replaces the looping water WAV.
 * Fade-in and fade-out are sample-accurate so start/stop do not click.
 */
object FocusSoundEngine {
    const val SAMPLE_RATE = 22_050
    private const val FRAMES = 1024
    private const val FADE_SAMPLES = (SAMPLE_RATE * 0.45).toInt()

    @Volatile var theme: FocusSoundscape = FocusSoundscape.BOWL

    @Volatile private var running = false
    private var writer: Thread? = null
    private val gate = Any()

    fun start(context: android.content.Context) {
        synchronized(gate) {
            runCatching {
                File(context.filesDir, "focus_water.wav").delete()
                File(context.filesDir, "focus_water.wav.tmp").delete()
            }
            if (running && writer?.isAlive == true) return
            running = true
            val min = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(FRAMES * 4)
            val track = AudioTrack.Builder()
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
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(min)
                .build()
            writer = Thread({
                runCatching { play(track) }
                runCatching {
                    track.stop()
                    track.release()
                }
            }, "FocusSound").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun stop() {
        running = false
    }

    fun release() {
        stop()
    }

    private fun play(track: AudioTrack) {
        val synth = FocusSynth(SAMPLE_RATE)
        val floats = FloatArray(FRAMES * 2)
        val pcm = ShortArray(FRAMES * 2)
        var played = 0
        track.play()
        while (running) {
            val gain = (played.toFloat() / FADE_SAMPLES).coerceIn(0f, 1f)
            writeChunk(track, synth, floats, pcm, gain)
            played += FRAMES
        }
        var left = FADE_SAMPLES
        var gain = 1f
        while (left > 0) {
            gain = (left.toFloat() / FADE_SAMPLES).coerceIn(0f, 1f)
            writeChunk(track, synth, floats, pcm, gain)
            left -= FRAMES
        }
    }

    private fun writeChunk(
        track: AudioTrack,
        synth: FocusSynth,
        floats: FloatArray,
        pcm: ShortArray,
        gain: Float
    ) {
        synth.render(floats, theme)
        for (i in pcm.indices) {
            pcm[i] = (floats[i] * gain * 28000f).toInt().coerceIn(-32767, 32767).toShort()
        }
        var offset = 0
        while (offset < pcm.size) {
            val wrote = track.write(pcm, offset, pcm.size - offset)
            if (wrote <= 0) break
            offset += wrote
        }
    }
}
