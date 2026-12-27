package com.androidps2.app.saves

import android.content.Context
import java.io.File

class MemoryCardManager(private val ctx: Context) {
    private fun card(serial: String) =
        File(ctx.filesDir, "memcards/$serial/Mcd001.ps2")

    fun ensureCard(serial: String): File {
        val f = card(serial)
        if (!f.exists()) {
            f.parentFile?.mkdirs()
            java.io.RandomAccessFile(f, "rw").use {
                it.setLength(8L * 1024 * 1024)
            }
        }
        return f
    }

    fun importCard(serial: String, source: File): Boolean = runCatching {
        ensureCard(serial)
        source.copyTo(card(serial), overwrite = true)
        true
    }.getOrDefault(false)

    fun exportCard(serial: String, dest: File): Boolean = runCatching {
        card(serial).copyTo(dest, overwrite = true)
        true
    }.getOrDefault(false)

    fun deleteCard(serial: String) = card(serial).delete()
}
