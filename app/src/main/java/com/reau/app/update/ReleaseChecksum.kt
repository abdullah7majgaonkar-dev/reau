package com.reau.app.update

import java.io.File
import java.io.InputStream
import java.security.MessageDigest

/**
 * Pure parser and verifier for the `SHA256SUMS` file published alongside each REau GitHub release.
 *
 * Uses constant-time byte comparison when validating a downloaded APK against its expected SHA-256
 * digest so update verification never depends on third-party libraries or new permissions.
 */
internal object ReleaseChecksum {
    const val SUMS_FILE = "SHA256SUMS"
    private const val SHA256_HEX_LEN = 64
    private const val STREAM_BUFFER_BYTES = 8192

    private val SUM_LINE = Regex("""^([0-9a-fA-F]{64})\s+\*?([A-Za-z0-9][A-Za-z0-9._-]*)$""")

    /**
     * Parses a standard `sha256sum` text file into a map of plain file name to lowercase SHA-256 hex.
     * Blank lines, comments, and malformed or path-bearing lines are ignored.
     */
    fun parseSums(text: String): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            if (line.isEmpty() || line.startsWith('#')) continue
            val match = SUM_LINE.matchEntire(line) ?: continue
            val hash = match.groupValues[1].lowercase()
            val name = match.groupValues[2]
            out[name] = hash
        }
        return out
    }

    /**
     * Returns the expected lowercase SHA-256 hex for the APK of [tag] inside [sums]: prefers
     * [ReleaseApk.FIXED_APK] (`REau.apk`), then `REau-<version>.apk` (or [ReleaseApk.DEV_FIXED_APK] for dev builds).
     */
    fun expectedHashFor(tag: String, sums: Map<String, String>, dev: Boolean = false): String? {
        val version = tag.trim().removePrefix("v").removePrefix("V")
        val names = if (dev) listOf(ReleaseApk.DEV_FIXED_APK) else listOf(ReleaseApk.FIXED_APK, "REau-$version.apk")
        return names.firstNotNullOfOrNull { name -> sums[name]?.takeIf { isValidSha256(it) } }
    }

    /** True when [hex] is exactly 64 ASCII hexadecimal characters. */
    fun isValidSha256(hex: String): Boolean =
        hex.length == SHA256_HEX_LEN && hex.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }

    /** Computes the lowercase SHA-256 hex digest of [input] without closing it. */
    fun sha256Hex(input: InputStream): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val buffer = ByteArray(STREAM_BUFFER_BYTES)
        while (true) {
            val read = input.read(buffer)
            if (read <= 0) break
            digest.update(buffer, 0, read)
        }
        return toLowerHex(digest.digest())
    }

    /** Verifies [input] matches [expectedHex] using constant-time digest comparison. */
    fun verifyStream(input: InputStream, expectedHex: String): Boolean {
        if (!isValidSha256(expectedHex)) return false
        val actual = sha256Hex(input).toByteArray(Charsets.US_ASCII)
        val expected = expectedHex.lowercase().toByteArray(Charsets.US_ASCII)
        return MessageDigest.isEqual(actual, expected)
    }

    /** Verifies [file] exists, is readable, and matches [expectedHex]. */
    fun verifyFile(file: File, expectedHex: String): Boolean {
        if (!file.isFile || !isValidSha256(expectedHex)) return false
        return runCatching {
            file.inputStream().use { verifyStream(it, expectedHex) }
        }.getOrDefault(false)
    }

    /** Formats a 64-char SHA-256 hex digest into 8-char readable chunks for display. */
    fun formatGrouped(hex: String): String {
        val clean = hex.trim().lowercase()
        if (!isValidSha256(clean)) return clean
        return clean.chunked(8).joinToString(" ")
    }

    private fun toLowerHex(bytes: ByteArray): String {
        val digits = "0123456789abcdef"
        val chars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = digits[v ushr 4]
            chars[i * 2 + 1] = digits[v and 0x0F]
        }
        return String(chars)
    }
}
