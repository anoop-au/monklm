package com.example.litertsm8850.litert

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class EngineKindTest {
    @Test
    fun parse_defaultsToLitert() {
        assertThat(EngineKind.parse(null)).isEqualTo(EngineKind.LITERT)
        assertThat(EngineKind.parse("")).isEqualTo(EngineKind.LITERT)
        assertThat(EngineKind.parse("litert")).isEqualTo(EngineKind.LITERT)
    }

    @Test
    fun parse_anyWireResolvesToLitert() {
    assertThat(EngineKind.parse("JACKFRUIT_C")).isEqualTo(EngineKind.LITERT)
    assertThat(EngineKind.parse("jackfruit")).isEqualTo(EngineKind.LITERT)
    assertThat(EngineKind.parse("NATIVE")).isEqualTo(EngineKind.LITERT)
    assertThat(EngineKind.parse("c")).isEqualTo(EngineKind.LITERT)
    }
}
