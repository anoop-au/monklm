package com.example.litertsm8850

import java.util.Locale

/**
 * Pure RAM / storage gates for the Models catalog and download preflight.
 * Peak resident estimate is fileSize * 1.35 plus a KV overhead, then 1.5 GB OS headroom.
 */
object DeviceCapability {
    const val OS_HEADROOM_BYTES = 1_610_612_736L // 1.5 GiB
    const val OPTIMAL_HEADROOM_BYTES = 2_684_354_560L // 2.5 GiB
    const val MIN_KV_BYTES = 536_870_912L // 512 MiB
    private const val BYTES_PER_TOKEN = 128L * 1024L

    fun kvCacheOverheadBytes(maxTokens: Int): Long {
        val tokens = maxTokens.coerceIn(512, 32_768)
        return (tokens * BYTES_PER_TOKEN).coerceAtLeast(MIN_KV_BYTES)
    }

    fun estimatedPeakRamBytes(fileSizeBytes: Long, maxTokens: Int): Long {
        val weights = (fileSizeBytes.coerceAtLeast(0L) * 135L) / 100L
        return weights + kvCacheOverheadBytes(maxTokens)
    }

    fun minRequiredRamBytes(fileSizeBytes: Long, maxTokens: Int): Long =
        estimatedPeakRamBytes(fileSizeBytes, maxTokens) + OS_HEADROOM_BYTES

    fun storageNeedBytes(fileSizeBytes: Long): Long =
        (fileSizeBytes.coerceAtLeast(0L) * 115L) / 100L

    fun fit(profile: DeviceProfile, fileSizeBytes: Long, maxTokens: Int): ModelFit {
        if (profile.totalRamBytes <= 0L) return ModelFit.Tight
        val peak = estimatedPeakRamBytes(fileSizeBytes, maxTokens)
        if (profile.totalRamBytes < peak + OS_HEADROOM_BYTES) return ModelFit.ExceedsRam
        val headroom = profile.availRamBytes - peak
        return if (headroom > OPTIMAL_HEADROOM_BYTES) ModelFit.Optimal else ModelFit.Tight
    }

    /** True only when total RAM is below the bar but within 20% of it. */
    fun downloadAnywayAllowed(totalRamBytes: Long, requiredRamBytes: Long): Boolean {
        if (requiredRamBytes <= 0L || totalRamBytes <= 0L) return false
        if (totalRamBytes >= requiredRamBytes) return false
        return totalRamBytes >= (requiredRamBytes * 80L) / 100L
    }

    fun gateDownload(profile: DeviceProfile, fileSizeBytes: Long, maxTokens: Int): DownloadGate {
        val need = storageNeedBytes(fileSizeBytes)
        if (profile.availStorageBytes in 1 until need) {
            return DownloadGate.BlockStorage(storageMessage(need, profile.availStorageBytes))
        }
        val required = minRequiredRamBytes(fileSizeBytes, maxTokens)
        if (profile.totalRamBytes > 0L && profile.totalRamBytes < required) {
            return DownloadGate.BlockRam(
                message = ramMessage(required, profile.totalRamBytes),
                overrideAllowed = downloadAnywayAllowed(profile.totalRamBytes, required)
            )
        }
        return DownloadGate.Allow
    }

    fun gateLoad(profile: DeviceProfile, fileSizeBytes: Long, maxTokens: Int): LoadGate {
        if (profile.totalRamBytes <= 0L || fileSizeBytes <= 0L) return LoadGate.Allow
        if (fit(profile, fileSizeBytes, maxTokens) == ModelFit.ExceedsRam) {
            val required = minRequiredRamBytes(fileSizeBytes, maxTokens)
            return LoadGate.Block(ramMessage(required, profile.totalRamBytes))
        }
        return LoadGate.Allow
    }

    fun storageMessage(needBytes: Long, availBytes: Long): String =
        "Need ${gb(needBytes)} GB free (${gb(availBytes)} GB available)"

    fun ramMessage(requiredBytes: Long, totalBytes: Long): String =
        "Requires ~${gb(requiredBytes)} GB RAM; device has ${gb(totalBytes)} GB — high crash risk"

    fun gb(bytes: Long): String = String.format(Locale.US, "%.1f", bytes / 1_000_000_000.0)
}

data class DeviceProfile(
    val totalRamBytes: Long,
    val availRamBytes: Long,
    val availStorageBytes: Long
)

enum class ModelFit(val label: String) {
    Optimal("Optimal Fit"),
    Tight("Tight Fit"),
    ExceedsRam("Exceeds RAM")
}

sealed class DownloadGate {
    data object Allow : DownloadGate()
    data class BlockStorage(val message: String) : DownloadGate()
    data class BlockRam(val message: String, val overrideAllowed: Boolean) : DownloadGate()
}

sealed class LoadGate {
    data object Allow : LoadGate()
    data class Block(val message: String) : LoadGate()
}
