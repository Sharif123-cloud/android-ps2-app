package com.androidps2.app.saves

import android.content.Context
import com.androidps2.app.NativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class SaveStateManager(private val ctx: Context) {
    private fun dir(serial: String) =
        File(ctx.filesDir, "states/$serial").apply { mkdirs() }

    suspend fun save(serial: String, slot: Int, serializedState: ByteArray) =
        withContext(Dispatchers.IO) {
            val path = File(dir(serial), "slot$slot.p2s").absolutePath
            NativeBridge.nativeSaveStateWrite(path, serializedState)
        }

    suspend fun load(serial: String, slot: Int): ByteArray? =
        withContext(Dispatchers.IO) {
            val path = File(dir(serial), "slot$slot.p2s").absolutePath
            if (!File(path).exists()) null
            else NativeBridge.nativeSaveStateRead(path)
        }

    fun listSlots(serial: String): List<Int> =
        dir(serial).listFiles()
            ?.mapNotNull {
                it.name.removePrefix("slot").removeSuffix(".p2s").toIntOrNull()
            }
            ?.sorted() ?: emptyList()
}
