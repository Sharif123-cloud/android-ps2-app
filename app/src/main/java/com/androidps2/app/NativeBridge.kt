package com.androidps2.app

import android.os.SharedMemory

object NativeBridge {
    @Volatile
    var bundledCoreLoaded: Boolean = false
        private set

    init {
        runCatching { System.loadLibrary("c++_shared") }
        System.loadLibrary("ps2app")
        bundledCoreLoaded = runCatching {
            System.loadLibrary("emucore")
            true
        }.getOrDefault(false)
    }

    external fun nativeDlopenCore(path: String): Int
    external fun nativeCoreHasSymbol(name: String): Boolean
    external fun nativeCallVoid(name: String): Int

    external fun nativeAudioStart(sampleRate: Int): Int
    external fun nativeAudioStop()

    external fun nativeAttachInput(shm: SharedMemory): Int
    external fun nativeDetachInput()

    external fun nativeOpenDisc(path: String): Long
    external fun nativeCloseDisc(handle: Long)
    external fun nativeReadSerial(handle: Long): String?
    external fun nativeReadSector(handle: Long, lba: Int, out: ByteArray): Int

    external fun nativeSaveStateWrite(path: String, data: ByteArray): Int
    external fun nativeSaveStateRead(path: String): ByteArray?
}
