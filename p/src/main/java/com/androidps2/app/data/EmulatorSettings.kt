package com.androidps2.app.data

import kotlinx.serialization.Serializable

@Serializable
data class EmulatorSettings(
    val renderer: Renderer = Renderer.OPENGL,
    val internalResolution: Int = 1,
    val vsync: Boolean = false,
    val aspectRatio: AspectRatio = AspectRatio.AUTO,
    val textureFiltering: Boolean = true,
    val mipmapping: Boolean = true,
    val noInterlacing: Boolean = true,
    val eeCycleRate: Int = 0,
    val eeCycleSkip: Int = 0,
    val mtvu: Boolean = true,
    val fastBoot: Boolean = false,
    val hwDownloadMode: HwDownloadMode = HwDownloadMode.ACCURATE,
    val blendingAccuracy: BlendingAccuracy = BlendingAccuracy.BASIC,
    val widescreenPatches: Boolean = true,
    val cheatsEnabled: Boolean = false,
    val showFps: Boolean = true,
    val turboEnabled: Boolean = false
) {
    enum class Renderer { OPENGL, VULKAN, SOFTWARE }
    enum class AspectRatio { AUTO, RATIO_4_3, RATIO_16_9, STRETCH, INTEGER }
    enum class HwDownloadMode { ACCURATE, UNSYNCHRONIZED, DISABLED }
    enum class BlendingAccuracy { MINIMUM, BASIC, MEDIUM, HIGH, FULL }

    fun mergeInto(base: EmulatorSettings): EmulatorSettings = copy(
        renderer = base.renderer,
        internalResolution = base.internalResolution
    )
}
