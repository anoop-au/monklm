package com.example.litertsm8850

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DailyDriverRulesTest {
    @Test
    fun coverIs21By9OrNarrowNotTheInnerDisplay() {
        // Fold 8 Ultra cover portrait, ~409dp x 955dp (2520x1080 at ~422dpi).
        assertThat(CoverPosture.isCover(409f, 955f)).isTrue()
        // Same display rotated.
        assertThat(CoverPosture.isCover(955f, 409f)).isTrue()
        // Older covers under 360dp short side.
        assertThat(CoverPosture.isCover(344f, 780f)).isTrue()
        // Inner main ~10:9.
        assertThat(CoverPosture.isCover(840f, 756f)).isFalse()
        assertThat(CoverPosture.isCover(0f, 955f)).isFalse()
    }

    @Test
    fun readingMinutesRoundsUpAt200Words() {
        assertThat(ReadingEstimate.minutes("")).isEqualTo(1)
        assertThat(ReadingEstimate.minutes(words(120))).isEqualTo(1)
        assertThat(ReadingEstimate.minutes(words(200))).isEqualTo(1)
        assertThat(ReadingEstimate.minutes(words(201))).isEqualTo(2)
    }

    @Test
    fun chatOcclusionUsesScrollNotAConstant() {
        assertThat(ChatOcclusion.fraction(0, 0, 1000)).isEqualTo(0f)
        assertThat(ChatOcclusion.fraction(0, 800, 1000)).isEqualTo(0.8f)
        assertThat(ChatOcclusion.fraction(0, 810, 1000)).isWithin(0.001f).of(0.81f)
        assertThat(ChatOcclusion.fraction(1, 0, 1000)).isEqualTo(1f)
        assertThat(ChatOcclusion.fraction(0, 10, 0)).isEqualTo(0f)
    }

    @Test
    fun modelQueryMatchesNameFileDetailOrCategory() {
        assertThat(ModelQuery.matches("", "Qwen", "qwen.litertlm", "fast", "Fast")).isTrue()
        assertThat(ModelQuery.matches("qwen", "Qwen3.5", "qwen.litertlm", "x", "Fast")).isTrue()
        assertThat(ModelQuery.matches("gemma", "Qwen", "qwen.litertlm", "x", "Fast")).isFalse()
        assertThat(ModelQuery.matches("medical", "Bio", "bio.litertlm", "clinical", "Medical")).isTrue()
    }

    private fun words(n: Int): String = List(n) { "word" }.joinToString(" ")
}
