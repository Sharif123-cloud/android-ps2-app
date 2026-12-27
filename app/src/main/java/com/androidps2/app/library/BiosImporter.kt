package com.androidps2.app.library

import android.content.Context
import android.net.Uri
import java.io.File

object BiosImporter {
    private const val FILE_NAME = "bios.bin"

    fun targetFile(ctx: Context): File {
        val dir = File(ctx.filesDir, "bios").apply { mkdirs() }
        return File(dir, FILE_NAME)
    }

    fun isImported(ctx: Context): Boolean = targetFile(ctx).exists()

    fun importedPath(ctx: Context): String = targetFile(ctx).absolutePath

    suspend fun importFromUri(ctx: Context, uri: Uri): BiosValidator.Result {
        return try {
            val dst = targetFile(ctx)
            ctx.contentResolver.openInputStream(uri)?.use { ins ->
                dst.outputStream().use { ins.copyTo(it) }
            } ?: return BiosValidator.Result(false, null, "", "Could not open input stream")
            BiosValidator.validate(dst)
        } catch (t: Throwable) {
            BiosValidator.Result(false, null, "", t.message ?: "Import error")
        }
    }

    fun remove(ctx: Context) {
        targetFile(ctx).delete()
    }
}
