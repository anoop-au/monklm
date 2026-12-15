package com.example.litertsm8850

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs

/** Reads RAM and app-private storage. Decisions stay in [DeviceCapability]. */
class DeviceCapabilityChecker(private val context: Context) {
    fun profile(): DeviceProfile {
        val am = context.getSystemService(ActivityManager::class.java)
        val info = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(info)
        val storage = runCatching { StatFs(context.filesDir.absolutePath).availableBytes }.getOrDefault(0L)
        return DeviceProfile(
            totalRamBytes = info.totalMem,
            availRamBytes = info.availMem,
            availStorageBytes = storage
        )
    }
}
