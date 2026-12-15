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
        assertThat(FocusSoundscape.fromId("alpha").label).isEqualTo("Alpha clarity")
    }
}
