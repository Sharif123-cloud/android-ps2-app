package com.androidps2.app.engine

import com.androidps2.app.data.EmulatorSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AutoTuneEngine(
    private val getFrameTimeUs: () -> Long,
    private val apply: (EmulatorSettings) -> Unit,
    private val persist: (EmulatorSettings) -> Unit,
    private val targetFps: Int = 60
) {
    private val targetUs = 1_000_000L / targetFps
    private var running = false
    private var job: Job? = null
    private var current: EmulatorSettings? = null
    private var stepIndex = 0
    private val history = ArrayDeque<Long>()

    private val actions: List<(EmulatorSettings) -> EmulatorSettings?> = listOf(
        { s -> if (s.eeCycleRate > -3) s.copy(eeCycleRate = s.eeCycleRate - 1) else null },
        { s -> if (s.blendingAccuracy != EmulatorSettings.BlendingAccuracy.MINIMUM)
                s.copy(blendingAccuracy = EmulatorSettings.BlendingAccuracy.MINIMUM) else null },
        { s -> if (s.hwDownloadMode != EmulatorSettings.HwDownloadMode.DISABLED)
                s.copy(hwDownloadMode = EmulatorSettings.HwDownloadMode.DISABLED) else null },
        { s -> if (!s.mtvu) s.copy(mtvu = true) else null },
        { s -> if (s.eeCycleSkip < 2) s.copy(eeCycleSkip = s.eeCycleSkip + 1) else null }
    )

    fun start(initial: EmulatorSettings) {
        current = initial
        running = true
        stepIndex = 0
        history.clear()
        job = CoroutineScope(Dispatchers.Default).launch {
            while (running) {
                delay(5_000)
                pollAndAdjust()
            }
        }
    }

    fun stop() {
        running = false
        job?.cancel()
    }

    private fun pollAndAdjust() {
        val s = current ?: return
        val us = getFrameTimeUs()
        if (us <= 0) return
        history.addLast(us)
        if (history.size > 10) history.removeFirst()
        val avg = history.average().toLong()

        if (avg > targetUs * 1.15) {
            if (stepIndex >= actions.size) return
            val next = actions[stepIndex](s)
            if (next == null) {
                stepIndex++
                return
            }
            current = next
            apply(next)
            persist(next)
            stepIndex++
        } else if (avg < targetUs * 0.85 && stepIndex > 0) {
            stepIndex--
            val relax = when (stepIndex) {
                0 -> if (s.eeCycleRate < 0) s.copy(eeCycleRate = s.eeCycleRate + 1) else null
                4 -> if (s.eeCycleSkip > 0) s.copy(eeCycleSkip = s.eeCycleSkip - 1) else null
                else -> null
            }
            if (relax != null) {
                current = relax
                apply(relax)
                persist(relax)
            }
        }
    }
}
