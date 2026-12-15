package com.example.litertsm8850

/**
 * Pure gating rules for Focus ambient audio + motion.
 * Audio runs only while a session is active and nothing says "be quiet":
 * backgrounded, battery saver, system animator scale at 0, or chat content
 * covering >80% of the Focus screen (sheets/dialogs).
 */
object FocusAmbiencePolicy {
 private const val OCCLUSION_LIMIT = 0.8f

 fun shouldPlayAudio(
  focusRunning: Boolean,
 waterSounds: Boolean,
 lifeActive: Boolean,
 powerSave: Boolean,
 animatorOff: Boolean,
 overlayFraction: Float,
 onFocusTab: Boolean
 ): Boolean =
  focusRunning && waterSounds && lifeActive && !powerSave && !animatorOff &&
   (onFocusTab || overlayFraction <= OCCLUSION_LIMIT)

 fun shouldAnimate(
 motionPref: Boolean,
 lifeActive: Boolean,
 powerSave: Boolean,
 animatorOff: Boolean,
 focusRunning: Boolean = true,
 overlayFraction: Float = 0f
 ): Boolean {
  // Spec §5: chat covering >80% pauses motion only when no Focus session is running.
  val chatOccludes = !focusRunning && overlayFraction > OCCLUSION_LIMIT
  return motionPref && lifeActive && !powerSave && !animatorOff && !chatOccludes
 }
}
