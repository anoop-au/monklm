package com.example.litertsm8850

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class FocusSoundscape(val id: String, val label: String) {
    BOWL("bowl", "Singing bowl"),
    BROWN("brown", "Warm wind"),
    BINAURAL("alpha", "Alpha 10 Hz"),
    FOREST("forest", "Forest dawn");

    companion object {
        fun fromId(id: String?): FocusSoundscape = entries.firstOrNull { it.id == id } ?: BOWL
    }
}

/**
 * Continuous stereo renderer. Phase is never reset, so a long stream has no loop seam.
 * Output is in -1..1 before the player applies the fade gain.
 *
 * Themes: Tibetan singing bowl (136.1 + fifth + octave, 8 s swell), brown wind
 * under 180 Hz, 10 Hz binaural (200/210) on a pink bed, forest droplets on C pentatonic.
 */
class FocusSynth(
    private val sampleRate: Int = 22_050,
    seed: Int = 7
) {
    private var index = 0L
    private var brown = 0.0
    private var lowpass = 0.0
    private var lowpass2 = 0.0
    private var pink = 0.0
    private var warmth = 0.0
    private var nextDrop = sampleRate.toLong() * 7
    private var dropFreq = 523.25
    private var dropAmp = 0.0
    private var dropAge = 0
    private val rng = Random(seed)

    fun render(out: FloatArray, theme: FocusSoundscape) {
        val frames = out.size / 2
        for (i in 0 until frames) {
            val t = index.toDouble() / sampleRate
            val (l, r) = when (theme) {
                FocusSoundscape.BOWL -> bowl(t)
                FocusSoundscape.BROWN -> brownWind(t)
                FocusSoundscape.BINAURAL -> binaural(t)
                FocusSoundscape.FOREST -> forest(t)
            }
            out[i * 2] = l.toFloat().coerceIn(-1f, 1f)
            out[i * 2 + 1] = r.toFloat().coerceIn(-1f, 1f)
            index++
        }
    }

    private fun bowl(t: Double): Pair<Double, Double> {
        val swell = 0.62 + 0.38 * sin(2.0 * PI * t / 8.0)
        val om = sin(2.0 * PI * 136.1 * t)
        val fifth = 0.34 * sin(2.0 * PI * 204.15 * t)
        val octave = 0.16 * triangle(272.2, t)
        val bellPhase = t % 11.0
        val bell = if (bellPhase < 2.4) {
            exp(-bellPhase * 1.8) * sin(2.0 * PI * 408.3 * t) * 0.18
        } else {
            0.0
        }
        val s = (om * 0.42 + fifth + octave + bell) * swell * 0.34
        return s to s
    }

    private fun brownWind(t: Double): Pair<Double, Double> {
        val white = rng.nextDouble() * 2.0 - 1.0
        brown = (brown + white * 0.02) * 0.996
        val a = lpfAlpha(150.0)
        lowpass += a * (brown - lowpass)
        lowpass2 += a * (lowpass - lowpass2)
        val breeze = 0.55 + 0.45 * sin(2.0 * PI * t / 12.0)
        val s = (lowpass2 * 4.2 * breeze).coerceIn(-0.55, 0.55)
        return s to s * 0.96
    }

    private fun binaural(t: Double): Pair<Double, Double> {
        val white = rng.nextDouble() * 2.0 - 1.0
        pink = 0.985 * pink + 0.015 * white
        warmth += lpfAlpha(180.0) * (pink - warmth)
        val bed = warmth * 0.06
        val left = sin(2.0 * PI * 200.0 * t) * 0.18 + bed
        val right = sin(2.0 * PI * 210.0 * t) * 0.18 + bed
        return left to right
    }

    private fun forest(t: Double): Pair<Double, Double> {
        val white = rng.nextDouble() * 2.0 - 1.0
        brown = (brown + white * 0.01) * 0.998
        lowpass += lpfAlpha(140.0) * (brown - lowpass)
        val floor = lowpass * 0.85
        if (index >= nextDrop && dropAmp < 0.004) {
            dropFreq = PENTATONIC[rng.nextInt(PENTATONIC.size)]
            dropAmp = 0.22
            dropAge = 0
            nextDrop = index + sampleRate.toLong() * (6 + rng.nextInt(9))
        }
        val droplet = if (dropAmp > 0.001) {
            dropAge++
            val attack = (dropAge / (sampleRate * 0.018)).coerceAtMost(1.0)
            val body = sin(2.0 * PI * dropFreq * t)
            val overtone = 0.22 * sin(2.0 * PI * dropFreq * 2.0 * t)
            dropAmp *= exp(-1.0 / (sampleRate * 1.15))
            (body + overtone) * dropAmp * attack
        } else {
            0.0
        }
        val s = (floor + droplet).coerceIn(-0.7, 0.7)
        return s to s * 0.9
    }

    private fun lpfAlpha(cutoffHz: Double): Double {
        val dt = 1.0 / sampleRate
        val rc = 1.0 / (2.0 * PI * cutoffHz)
        return dt / (rc + dt)
    }

    private fun triangle(hz: Double, t: Double): Double {
        val phase = (hz * t) % 1.0
        return if (phase < 0.5) phase * 4.0 - 1.0 else 3.0 - phase * 4.0
    }

    private companion object {
        val PENTATONIC = doubleArrayOf(523.25, 587.33, 659.25, 783.99, 880.0)
    }
}
