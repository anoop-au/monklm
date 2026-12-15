package com.example.litertsm8850

import android.content.Context

/** Focus bed. The old rushing-water WAV is gone; playback is [FocusSoundEngine]. */
object FocusAmbience {
    fun start(context: Context) {
        FocusSoundEngine.start(context)
    }

    fun stop() {
        FocusSoundEngine.stop()
    }

    fun release() {
        FocusSoundEngine.release()
    }
}
