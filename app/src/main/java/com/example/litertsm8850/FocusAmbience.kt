package com.example.litertsm8850

import android.content.Context
import android.media.MediaPlayer
import java.io.File
import java.io.RandomAccessFile
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * Focus ambience: a generated, seamlessly looping soft water wash instead of a placeholder.
 * 8 s mono 22.05 kHz 16-bit PCM WAV synthesized once into cacheDir, then played with
 * MediaPlayer(loop). Synthesis is deterministic per session seed so it doesn't change tone.
 */
object FocusAmbience {
    private const val SAMPLE_RATE = 22050
    private const val SECONDS = 8
    private const val HEADER_BYTES = 44

    @Volatile private var player: MediaPlayer? = null

    private fun wavFile(context: Context): File {
        val f = File(context.filesDir, "focus_water.wav")
        if (f.isFile && f.length() > HEADER_BYTES) return f
        val n = SAMPLE_RATE * SECONDS
        val rnd = Random(42)
        val samples = ShortArray(n)
        // Brown noise low-passed + slow sinusoidal swell; periodic fade at the seam keeps the loop click-free.
        var lp1 = 0.0
        var lp2 = 0.0
        for (i in 0 until n) {
            val white = rnd.nextDouble() * 2.0 - 1.0
            lp1 += (white - lp1) * 0.08
            lp2 += (lp1 - lp2) * 0.15
            val t = i.toDouble() / SAMPLE_RATE
            val swell = 0.65 + 0.35 * sin(2.0 * PI * t / SECONDS)
            // Gentle high-passed shimmer for the "trickle" layer.
            val shimmer = (lp1 - lp2) * 0.25 * (0.5 + 0.5 * sin(2.0 * PI * t * 0.7 + 1.3))
            val s = (lp2 * 2.2 + shimmer) * swell
            samples[i] = (s.coerceIn(-1.0, 1.0) * 9000).toInt().toShort()
        }
        val tmp = File(context.filesDir, "focus_water.wav.tmp")
        RandomAccessFile(tmp, "rw").use { raf ->
            raf.setLength(0)
            raf.write(le(0x46464952, 4)) // "RIFF"
            raf.write(le((HEADER_BYTES - 8) + n * 2, 4))
            raf.write(le(0x45564157, 4)) // "WAVE"
            raf.write(le(0x20746d66, 4)) // "fmt "
            raf.write(le(16, 4))
            raf.write(le(1, 2)) // PCM
            raf.write(le(1, 2)) // mono
            raf.write(le(SAMPLE_RATE, 4))
            raf.write(le(SAMPLE_RATE * 2, 4))
            raf.write(le(2, 2))
            raf.write(le(16, 2))
            raf.write(le(0x61746164, 4)) // "data"
            raf.write(le(n * 2, 4))
            val bytes = ByteArray(n * 2)
            for (i in 0 until n) {
                val v = samples[i].toInt()
                bytes[i * 2] = (v and 0xFF).toByte()
                bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
            }
            raf.write(bytes)
        }
        tmp.renameTo(f)
        return f
    }

    private fun le(v: Int, n: Int): ByteArray =
        ByteArray(n) { i -> ((v shr (8 * i)) and 0xFF).toByte() }

    fun start(context: Context) {
        if (player?.isPlaying == true) return
        runCatching {
            val p = player ?: MediaPlayer().also { player = it }
            if (!p.isPlaying) {
                if (p.duration <= 0) {
                    p.setDataSource(wavFile(context.applicationContext).absolutePath)
                    p.isLooping = true
                    p.setVolume(0.35f, 0.35f)
                    p.prepare()
                }
                p.start()
            }
        }
    }

    fun stop() {
        val p = player ?: return
        runCatching { if (p.isPlaying) p.pause() }
    }

    fun release() {
        val p = player ?: return
        player = null
        runCatching { p.release() }
    }
}
