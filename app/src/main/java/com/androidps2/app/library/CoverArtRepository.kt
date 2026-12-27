package com.androidps2.app.library

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URL

object CoverArtRepository {
    private const val BASE =
        "https://raw.githubusercontent.com/xlenore/ps2-covers/main/covers/default"

    suspend fun load(ctx: Context, serial: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (serial.isNullOrBlank()) return@withContext null
        val cache = File(ctx.cacheDir, "covers").apply { mkdirs() }
        val f = File(cache, "$serial.png")
        if (f.exists()) return@withContext BitmapFactory.decodeFile(f.absolutePath)
        runCatching {
            val bytes = URL("$BASE/$serial.png").openStream().use { it.readBytes() }
            f.writeBytes(bytes)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}
