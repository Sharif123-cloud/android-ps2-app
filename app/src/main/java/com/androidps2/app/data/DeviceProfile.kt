package com.androidps2.app.data

import android.app.ActivityManager
import android.content.Context
import android.os.StatFs

data class DeviceProfile(
    val totalRamMb: Int,
    val availRamMb: Int,
    val totalStorageMb: Int,
    val availStorageMb: Int,
    val isLowRam: Boolean,
    val isTightStorage: Boolean,
    val supportsVulkan: Boolean
) {
    fun apply(base: EmulatorSettings): EmulatorSettings {
        var s = base
        if (isLowRam) {
            s = s.copy(
                internalResolution = 1,
                blendingAccuracy = EmulatorSettings.BlendingAccuracy.MINIMUM,
                hwDownloadMode = EmulatorSettings.HwDownloadMode.DISABLED,
                eeCycleRate = -2,
                eeCycleSkip = 1,
                mtvu = true,
                vsync = false,
                textureFiltering = true,
                mipmapping = true
            )
        }
        if (!supportsVulkan) {
            s = s.copy(renderer = EmulatorSettings.Renderer.OPENGL)
        }
        return s
    }

    companion object {
        fun detect(ctx: Context): DeviceProfile {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val mi = ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            val totalRamMb = (mi.totalMem / (1024 * 1024)).toInt()
            val availRamMb = (mi.availMem / (1024 * 1024)).toInt()

            val stat = StatFs(ctx.filesDir.absolutePath)
            val totalStorageMb = (stat.blockCountLong * stat.blockSizeLong / (1024 * 1024)).toInt()
            val availStorageMb = (stat.availableBlocksLong * stat.blockSizeLong / (1024 * 1024)).toInt()

            val isLowRam = totalRamMb <= 3072
            val isTightStorage = availStorageMb < 3000
            val supportsVulkan =
                ctx.packageManager.hasSystemFeature("android.hardware.vulkan.version")

            return DeviceProfile(
                totalRamMb, availRamMb, totalStorageMb, availStorageMb,
                isLowRam, isTightStorage, supportsVulkan
            )
        }
    }
}
