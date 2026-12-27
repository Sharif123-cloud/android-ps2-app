package com.androidps2.app.input

import android.os.SharedMemory
import com.androidps2.app.NativeBridge
import java.nio.ByteBuffer

object InputWriter {
    private const val SIZE = 128
    private var shm: SharedMemory? = null
    private var buf: ByteBuffer? = null

    const val BTN_UP = 0
    const val BTN_DOWN = 1
    const val BTN_LEFT = 2
    const val BTN_RIGHT = 3
    const val BTN_CROSS = 4
    const val BTN_CIRCLE = 5
    const val BTN_SQUARE = 6
    const val BTN_TRIANGLE = 7
    const val BTN_L1 = 8
    const val BTN_L2 = 9
    const val BTN_R1 = 10
    const val BTN_R2 = 11
    const val BTN_L3 = 12
    const val BTN_R3 = 13
    const val BTN_START = 14
    const val BTN_SELECT = 15

    fun attach(): Boolean = try {
        val s = SharedMemory.create("ps2_input", SIZE)
        val b = s.mapReadWrite()
        shm = s
        buf = b
        NativeBridge.nativeAttachInput(s) == 0
    } catch (t: Throwable) {
        false
    }

    fun detach() {
        NativeBridge.nativeDetachInput()
        buf = null
        shm?.close()
        shm = null
    }

    fun setButton(index: Int, pressed: Boolean) {
        buf?.putInt(index * 4, if (pressed) 1 else 0)
    }

    fun setStick(lx: Float, ly: Float, rx: Float, ry: Float) {
        buf?.putFloat(64 + 0, lx)
        buf?.putFloat(64 + 4, ly)
        buf?.putFloat(64 + 8, rx)
        buf?.putFloat(64 + 12, ry)
    }
}
