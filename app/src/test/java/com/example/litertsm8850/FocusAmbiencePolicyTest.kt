package com.example.litertsm8850

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FocusAmbiencePolicyTest {
    @Test
    fun playsOnlyWhileRunningWithSound() {
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = true, lifeActive = true, powerSave = false, animatorOff = false, overlayFraction = 0f, onFocusTab = true)).isTrue()
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = false, waterSounds = true, lifeActive = true, powerSave = false, animatorOff = false, overlayFraction = 0f, onFocusTab = true)).isFalse()
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = false, lifeActive = true, powerSave = false, animatorOff = false, overlayFraction = 0f, onFocusTab = true)).isFalse()
    }

    @Test
    fun pausesOnBackgroundPowerSaveAndAnimatorOff() {
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = true, lifeActive = false, powerSave = false, animatorOff = false, overlayFraction = 0f, onFocusTab = true)).isFalse()
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = true, lifeActive = true, powerSave = true, animatorOff = false, overlayFraction = 0f, onFocusTab = true)).isFalse()
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = true, lifeActive = true, powerSave = false, animatorOff = true, overlayFraction = 0f, onFocusTab = true)).isFalse()
    }

    @Test
    fun pausesWhenChatCoversMoreThan80Percent() {
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = true, lifeActive = true, powerSave = false, animatorOff = false, overlayFraction = 0.81f, onFocusTab = false)).isFalse()
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = true, lifeActive = true, powerSave = false, animatorOff = false, overlayFraction = 0.8f, onFocusTab = false)).isTrue()
        assertThat(FocusAmbiencePolicy.shouldPlayAudio(focusRunning = true, waterSounds = true, lifeActive = true, powerSave = false, animatorOff = false, overlayFraction = 0.95f, onFocusTab = true)).isTrue()
    }

    @Test
    fun animationHonoursMotionPreferenceAndSystemState() {
        assertThat(FocusAmbiencePolicy.shouldAnimate(motionPref = true, lifeActive = true, powerSave = false, animatorOff = false)).isTrue()
        assertThat(FocusAmbiencePolicy.shouldAnimate(motionPref = false, lifeActive = true, powerSave = false, animatorOff = false)).isFalse()
        assertThat(FocusAmbiencePolicy.shouldAnimate(motionPref = true, lifeActive = false, powerSave = false, animatorOff = false)).isFalse()
        assertThat(FocusAmbiencePolicy.shouldAnimate(motionPref = true, lifeActive = true, powerSave = true, animatorOff = false)).isFalse()
        assertThat(FocusAmbiencePolicy.shouldAnimate(motionPref = true, lifeActive = true, powerSave = false, animatorOff = true)).isFalse()
    }

    @Test
    fun animationPausesWhenChatOccludesAndFocusIsIdle() {
        assertThat(
            FocusAmbiencePolicy.shouldAnimate(
                motionPref = true, lifeActive = true, powerSave = false, animatorOff = false,
                focusRunning = false, overlayFraction = 0.81f
            )
        ).isFalse()
        assertThat(
            FocusAmbiencePolicy.shouldAnimate(
                motionPref = true, lifeActive = true, powerSave = false, animatorOff = false,
                focusRunning = false, overlayFraction = 0.8f
            )
        ).isTrue()
        assertThat(
            FocusAmbiencePolicy.shouldAnimate(
                motionPref = true, lifeActive = true, powerSave = false, animatorOff = false,
                focusRunning = true, overlayFraction = 0.95f
            )
        ).isTrue()
    }
}
