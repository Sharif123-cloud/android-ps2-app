package com.androidps2.app.core

import android.content.Context
import android.net.Uri
import android.util.Log
import com.androidps2.app.CoreBridge
import com.androidps2.app.NativeBridge
import java.io.File

object CoreImporter {
    private const val TAG = "CoreImporter"
    private const val FILE_NAME = "libemucore.so"

    sealed class ImportResult {
        data class Success(val file: File) : ImportResult()
        data class Failure(val message: String) : ImportResult()
    }

    sealed class LoadResult {
        object LoadedBundled : LoadResult()
        object LoadedExternal : LoadResult()
        data class Failed(val message: String) : LoadResult()
        object NotImported : LoadResult()
    }

    private fun targetFile(ctx: Context): File {
        val dir = File(ctx.filesDir, "core").apply { mkdirs() }
        return File(dir, FILE_NAME)
    }

    fun isImported(ctx: Context): Boolean =
        NativeBridge.bundledCoreLoaded || targetFile(ctx).exists()

    fun importedPath(ctx: Context): String =
        if (NativeBridge.bundledCoreLoaded) "Bundled inside APK (jniLibs/arm64-v8a/libemucore.so)"
        else targetFile(ctx).absolutePath

    fun importFromUri(ctx: Context, uri: Uri): ImportResult {
        return try {
            val dst = targetFile(ctx)
            ctx.contentResolver.openInputStream(uri)?.use { ins ->
                dst.outputStream().use { ins.copyTo(it) }
            } ?: return ImportResult.Failure("Could not open input stream")

            dst.setReadable(true, false)
            dst.setExecutable(true, false)

            val magic = ByteArray(4)
            dst.inputStream().use { it.read(magic) }
            if (!(magic[0] == 0x7f.toByte() &&
                        magic[1] == 'E'.code.toByte() &&
                        magic[2] == 'L'.code.toByte() &&
                        magic[3] == 'F'.code.toByte())) {
                dst.delete()
                return ImportResult.Failure("File is not an ELF shared library (.so)")
            }
            ImportResult.Success(dst)
        } catch (t: Throwable) {
            Log.e(TAG, "Import failed", t)
            ImportResult.Failure(t.message ?: "Unknown error")
        }
    }

    fun load(ctx: Context): LoadResult {
        if (NativeBridge.bundledCoreLoaded) {
            CoreBridge.init()
            return LoadResult.LoadedBundled
        }

        val f = targetFile(ctx)
        if (!f.exists()) return LoadResult.NotImported

        val dlRc = NativeBridge.nativeDlopenCore(f.absolutePath)
        if (dlRc == 0) {
            CoreBridge.init()
            return LoadResult.LoadedExternal
        }

        return try {
            System.load(f.absolutePath)
            CoreBridge.init()
            LoadResult.LoadedExternal
        } catch (e: UnsatisfiedLinkError) {
            Log.e(TAG, "System.load failed", e)
            LoadResult.Failed(humanReadableError(e.message ?: ""))
        }
    }

    private fun humanReadableError(msg: String): String {
        return when {
            msg.contains("not executable") || msg.contains("execmod") || msg.contains("namespace") ->
                "Android blocked loading .so from app-private storage (W^X restriction). " +
                    "Use the bundled core built into the APK via GitHub Actions or jniLibs."
            msg.contains("not found") ->
                "Core file not found. Re-import libemucore.so from ARMSX2-3.1-sdk26.apk."
            msg.contains("LSE") || msg.contains("illegal instruction") ->
                "This .so uses ARMv8.1 LSE atomics. Your CPU is ARMv8.0. " +
                    "Use libemucore.so from ARMSX2-3.1-sdk26.apk instead of armv8.2/sdk30."
            else -> "Load failed: $msg"
        }
    }
}
