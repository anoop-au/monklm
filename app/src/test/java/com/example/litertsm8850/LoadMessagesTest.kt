package com.example.litertsm8850

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class LoadMessagesTest {
    @Test
    fun fallbackNoteMatchesProductCopy() {
        assertThat(LoadMessages.fallbackNote("NPU", "GPU"))
            .isEqualTo("NPU unsupported for this bundle — loaded on GPU")
    }

    @Test
    fun mappingAndWarmupNameTheBackend() {
        assertThat(LoadMessages.mapping(3_300_000_000L, "NPU")).isEqualTo("Mapping 3.3 GB weights to NPU...")
        assertThat(LoadMessages.warming("GPU")).isEqualTo("Warming up prefill signature on GPU...")
    }

    @Test
    fun watchdogCoversEveryCascadeAttempt() {
        assertThat(LoadTiming.uiWatchdogMs("CPU")).isEqualTo(25_000L)
        assertThat(LoadTiming.uiWatchdogMs("GPU")).isEqualTo(45_000L)
        assertThat(LoadTiming.uiWatchdogMs("NPU")).isEqualTo(65_000L)
        assertThat(LoadTiming.uiWatchdogMs("AUTO")).isEqualTo(65_000L)
    }
}
