package com.androidps2.app.library

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class GameEntry(
    val uri: Uri,
    val name: String,
    val serial: String?,
    val format: String,
    val sizeBytes: Long
)

object GameScanner {
    private val EXT = setOf("iso", "bin", "cue", "chd", "cso")

    suspend fun scan(ctx: Context, treeUri: Uri): List<GameEntry> =
        withContext(Dispatchers.IO) {
            val root = DocumentFile.fromTreeUri(ctx, treeUri) ?: return@withContext emptyList()
            val out = mutableListOf<GameEntry>()
            walk(root, out)
            out.sortedBy { it.name.lowercase() }
        }

    private fun walk(dir: DocumentFile, out: MutableList<GameEntry>) {
        for (f in dir.listFiles()) {
            if (f.isDirectory) {
                walk(f, out)
                continue
            }
            val ext = f.name?.substringAfterLast('.', "")?.lowercase() ?: continue
            if (ext !in EXT) continue
            val serial = Regex("([A-Z]{4})[-_](\\d{3})\\.?(\\d{2})")
                .find(f.name ?: "")?.let {
                    "${it.groupValues[1]}-${it.groupValues[2]}${it.groupValues[3]}"
                }
            out += GameEntry(
                f.uri,
                f.name ?: "Unknown",
                serial,
                ext.uppercase(),
                f.length()
            )
        }
    }
}
