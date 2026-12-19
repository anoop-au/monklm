package com.example.litertsm8850

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class DeviceCapabilityTest {
    private val phone12 = DeviceProfile(
        totalRamBytes = 12_000_000_000L,
        availRamBytes = 6_000_000_000L,
        availStorageBytes = 40_000_000_000L
    )

    @Test
    fun peakIsFileTimes135PlusKv() {
        val file = 3_310_938_740L
        val peak = DeviceCapability.estimatedPeakRamBytes(file, 4096)
        val weights = file * 135L / 100L
        assertThat(peak).isEqualTo(weights + DeviceCapability.kvCacheOverheadBytes(4096))
        assertThat(DeviceCapability.minRequiredRamBytes(file, 4096))
            .isEqualTo(peak + DeviceCapability.OS_HEADROOM_BYTES)
    }

    @Test
    fun hugeMoeExceedsTwelveGigPhoneAndBlocksOverride() {
        val file = 18_000_000_000L
        assertThat(DeviceCapability.fit(phone12, file, 2048)).isEqualTo(ModelFit.ExceedsRam)
        val gate = DeviceCapability.gateDownload(phone12, file, 2048)
        assertThat(gate).isInstanceOf(DownloadGate.BlockRam::class.java)
        val block = gate as DownloadGate.BlockRam
        assertThat(block.overrideAllowed).isFalse()
        assertThat(block.message).contains("high crash risk")
        assertThat(block.message).contains("12.0 GB")
    }

    @Test
    fun overrideOnlyWithinTwentyPercent() {
        val required = 10_000_000_000L
        assertThat(DeviceCapability.downloadAnywayAllowed(8_000_000_000L, required)).isTrue()
        assertThat(DeviceCapability.downloadAnywayAllowed(7_900_000_000L, required)).isFalse()
        assertThat(DeviceCapability.downloadAnywayAllowed(10_000_000_000L, required)).isFalse()
    }

    @Test
    fun storageBlockNamesDeficit() {
        val tight = phone12.copy(availStorageBytes = 1_800_000_000L)
        val gate = DeviceCapability.gateDownload(tight, 3_000_000_000L, 2048)
        assertThat(gate).isInstanceOf(DownloadGate.BlockStorage::class.java)
        assertThat((gate as DownloadGate.BlockStorage).message).isEqualTo("Need 3.5 GB free (1.8 GB available)")
    }

    @Test
    fun optimalWhenHeadroomExceedsOneGig() {
    val roomy = DeviceProfile(16_000_000_000L, 12_000_000_000L, 40_000_000_000L)
    assertThat(DeviceCapability.fit(roomy, 1_000_000_000L, 2048)).isEqualTo(ModelFit.Optimal)
    assertThat(DeviceCapability.recommended(roomy, 1_000_000_000L, 2048)).isTrue()
    }

    @Test
    fun freeRamNotTotalRamDecidesTheRecommendation() {
    // 12 GB phone, only ~2.1 GB free — the state in the screenshot. A ~750 MB
    // model still has spare room; a 2 GB+ model does not, even though both fit
    // the device. The old 128 KB/token KV floor marked both Tight.
    val phone = DeviceProfile(12_000_000_000L, 2_175L * 1024L * 1024L, 40_000_000_000L)
    assertThat(DeviceCapability.fit(phone, 750_000_000L, 2048)).isEqualTo(ModelFit.Optimal)
    assertThat(DeviceCapability.fit(phone, 2_340_870_772L, 4096)).isEqualTo(ModelFit.Tight)
    assertThat(DeviceCapability.recommended(phone, 2_340_870_772L, 4096)).isFalse()
    }

    @Test
    fun unknownProfileDoesNotHideModels() {
        val unknown = DeviceProfile(0L, 0L, 0L)
        assertThat(DeviceCapability.fit(unknown, 18_000_000_000L, 2048)).isEqualTo(ModelFit.Tight)
        assertThat(DeviceCapability.gateLoad(unknown, 18_000_000_000L, 2048)).isEqualTo(LoadGate.Allow)
    }
}
