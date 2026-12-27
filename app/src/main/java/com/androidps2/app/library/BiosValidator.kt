package com.androidps2.app.library

import java.io.File
import java.security.MessageDigest

object BiosValidator {
    private val KNOWN: Map<String, String> = mapOf(
        "00000000000000000000000000000000" to "PLACEHOLDER"
    )

    data class Result(
        val ok: Boolean,
        val region: String?,
        val md5: String,
        val reason: String? = null
    )

    fun validate(f: File): Result {
        if (!f.exists()) return Result(false, null, "", "File not found")
        if (f.length() !in 3_500_000L..4_500_000L)
            return Result(false, null, "", "Unexpected size: ${f.length()}")
        val h = md5(f)
        val region = KNOWN[h]
        return if (region != null) {
            Result(true, region, h)
        } else {
            Result(true, "Unknown region (size valid; core verifies)", h, null)
        }
    }

    private fun md5(f: File): String {
        val md = MessageDigest.getInstance("MD5")
        f.inputStream().use { ins ->
            val buf = ByteArray(1 shl 16)
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                md.update(buf, 0, n)
            }
        }
        return md.digest().joinToString("") { "%02x".format(it) }
    }
}
