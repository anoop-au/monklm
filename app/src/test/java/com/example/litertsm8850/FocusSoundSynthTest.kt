package com.example.litertsm8850

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import kotlin.math.abs

class FocusSoundSynthTest {
    @Test
    fun bowlStaysInRangeAndIsNotSilence() {
        val synth = FocusSynth()
        val out = FloatArray(22_050 * 2)
        synth.render(out, FocusSoundscape.BOWL)
        assertThat(out.maxOf { abs(it) }).isLessThan(1.01f)
        assertThat(out.maxOf { abs(it) }).isGreaterThan(0.05f)
    }

    @Test
    fun binauralChannelsDiffer() {
        val synth = FocusSynth()
        val out = FloatArray(4_096)
        synth.render(out, FocusSoundscape.BINAURAL)
        var diff = 0f
        var i = 0
        while (i < out.size) {
            diff += abs(out[i] - out[i + 1])
            i += 2
        }
        assertThat(diff).isGreaterThan(1f)
    }

    @Test
    fun soundscapeDefaultsToBowl() {
        assertThat(FocusSoundscape.fromId(null)).isEqualTo(FocusSoundscape.BOWL)
        assertThat(FocusSoundscape.fromId("nope")).isEqualTo(FocusSoundscape.BOWL)
        assertThat(FocusSoundscape.fromId("alpha").label).isEqualTo("Alpha 10 Hz")
    }

    @Test
    fun forestDropletRingsInsteadOfClicking() {
        val sr = 22_050
        val synth = FocusSynth(sr, seed = 3)
        val seconds = 8
        val out = FloatArray(sr * seconds * 2)
        synth.render(out, FocusSoundscape.FOREST)
        val start = sr * 7
        val end = sr * seconds
        var peak = start
        var peakAbs = 0f
        for (i in start until end) {
            val a = abs(out[i * 2])
            if (a > peakAbs) {
                peakAbs = a
                peak = i
            }
        }
        val later = peak + (sr * 0.40f).toInt()
        assertThat(later + 400).isLessThan(end)
        var ring = 0f
        for (i in later until later + 400) {
            ring = maxOf(ring, abs(out[i * 2]))
        }
        assertThat(peakAbs).isGreaterThan(0.05f)
        assertThat(ring).isGreaterThan(peakAbs * 0.25f)
    }

    @Test
    fun brownWindIsNotHiss() {
        val synth = FocusSynth()
        val out = FloatArray(22_050 * 2)
        synth.render(out, FocusSoundscape.BROWN)
        var sig = 0.0
        var hp = 0.0
        var prev = 0f
        var i = 0
        while (i < out.size) {
            val s = out[i]
            sig += s * s
            val d = s - prev
            hp += d * d
            prev = s
            i += 2
        }
        assertThat(sig).isGreaterThan(1.0)
        assertThat(hp / sig).isLessThan(0.35)
    }

    @Test
    fun everyThemeStaysInRange() {
        FocusSoundscape.entries.forEach { theme ->
            val synth = FocusSynth(seed = 11)
            val out = FloatArray(8_192)
            synth.render(out, theme)
            assertThat(out.maxOf { abs(it) }).isAtMost(1f)
        }
    }
}
