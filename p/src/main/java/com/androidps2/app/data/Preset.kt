package com.androidps2.app.data

enum class Preset(val label: String) {
    SAFE("Safe"),
    BALANCED("Balanced"),
    PERFORMANCE("Performance")
}

fun Preset.apply(base: EmulatorSettings): EmulatorSettings = when (this) {
    Preset.SAFE -> base.copy(
        internalResolution = 1,
        blendingAccuracy = EmulatorSettings.BlendingAccuracy.HIGH,
        hwDownloadMode = EmulatorSettings.HwDownloadMode.ACCURATE,
        eeCycleRate = 0,
        eeCycleSkip = 0,
        mtvu = false
    )
    Preset.BALANCED -> base.copy(
        internalResolution = 1,
        blendingAccuracy = EmulatorSettings.BlendingAccuracy.BASIC,
        hwDownloadMode = EmulatorSettings.HwDownloadMode.UNSYNCHRONIZED,
        eeCycleRate = 0,
        eeCycleSkip = 0,
        mtvu = true
    )
    Preset.PERFORMANCE -> base.copy(
        internalResolution = 1,
        blendingAccuracy = EmulatorSettings.BlendingAccuracy.MINIMUM,
        hwDownloadMode = EmulatorSettings.HwDownloadMode.DISABLED,
        eeCycleRate = -2,
        eeCycleSkip = 1,
        mtvu = true
    )
}
