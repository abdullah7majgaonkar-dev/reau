package com.reau.app.update

import java.io.ByteArrayInputStream
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReleaseChecksumTest {
    private val sampleHash = "af8e3a28e9503595cd83fc2e5cface29b6dc7ad978d3e71d0bc21f6986618276"
    private val otherHash = "0000000000000000000000000000000000000000000000000000000000000000"

    @Test
    fun `parseSums reads standard and binary lines and skips malformed or path entries`() {
        val text = """
            # release checksums
            $sampleHash  REau-0.5.0.apk
            ${sampleHash.uppercase()} *REau.apk
            not-a-hash  REau.apk
            $otherHash  ../evil.apk
            $otherHash  folder/REau.apk
        """.trimIndent()
        val parsed = ReleaseChecksum.parseSums(text)
        assertEquals(2, parsed.size)
        assertEquals(sampleHash, parsed["REau-0.5.0.apk"])
        assertEquals(sampleHash, parsed["REau.apk"])
    }

    @Test
    fun `expectedHashFor picks fixed APK first, versioned fallback second, and dev APK for dev`() {
        assertEquals(sampleHash, ReleaseChecksum.expectedHashFor("v0.5.0", mapOf("REau.apk" to sampleHash, "REau-0.5.0.apk" to otherHash)))
        assertEquals(otherHash, ReleaseChecksum.expectedHashFor("v0.5.0", mapOf("REau-0.5.0.apk" to otherHash)))
        assertEquals(sampleHash, ReleaseChecksum.expectedHashFor("dev-build", mapOf("REau-Dev.apk" to sampleHash), dev = true))
        assertNull(ReleaseChecksum.expectedHashFor("v0.5.0", mapOf("REau-0.4.1.apk" to sampleHash)))
    }

    @Test
    fun `verifyStream and verifyFile match actual SHA-256 digest`() {
        val payload = "hello-reau".toByteArray(Charsets.UTF_8)
        val expected = ReleaseChecksum.sha256Hex(ByteArrayInputStream(payload))
        assertTrue(ReleaseChecksum.verifyStream(ByteArrayInputStream(payload), expected))
        assertTrue(ReleaseChecksum.verifyStream(ByteArrayInputStream(payload), expected.uppercase()))
        assertFalse(ReleaseChecksum.verifyStream(ByteArrayInputStream(payload), otherHash))
        assertFalse(ReleaseChecksum.verifyStream(ByteArrayInputStream(payload), "short"))

        val temp = File.createTempFile("reau-sum-", ".apk")
        try {
            temp.writeBytes(payload)
            assertTrue(ReleaseChecksum.verifyFile(temp, expected))
            assertFalse(ReleaseChecksum.verifyFile(temp, otherHash))
        } finally {
            temp.delete()
        }
    }

    @Test
    fun `formatGrouped splits a valid SHA-256 into 8-character blocks`() {
        assertEquals(
            "af8e3a28 e9503595 cd83fc2e 5cface29 b6dc7ad9 78d3e71d 0bc21f69 86618276",
            ReleaseChecksum.formatGrouped(sampleHash.uppercase()),
        )
        assertEquals("bad", ReleaseChecksum.formatGrouped("bad"))
    }
}
