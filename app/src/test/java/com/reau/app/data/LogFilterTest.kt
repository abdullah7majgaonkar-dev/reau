package com.reau.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class LogFilterTest {
    private val sample = """
        10:00:01.000 ui: Turn on
        10:00:02.100 wifi: W: Wi-Fi drop detected
        10:00:03.200 pod: E: GATT write failed
        10:00:04.300 video: encoder fps=4 idr=1
        10:00:05.400 aa: handshake ok
    """.trimIndent()

    @Test
    fun `filters by severity, subsystem, and search query`() {
        val warnsAndErrors = LogFilter.filterLines(sample, LogFilter.Criteria(severity = LogFilter.Severity.WARN_OR_ERROR))
        assertEquals(2, warnsAndErrors.size)

        val errorsOnly = LogFilter.filterLines(sample, LogFilter.Criteria(severity = LogFilter.Severity.ERROR_ONLY))
        assertEquals(1, errorsOnly.size)
        assertEquals(true, errorsOnly[0].contains("GATT"))

        val videoLines = LogFilter.filterLines(sample, LogFilter.Criteria(subsystem = LogFilter.Subsystem.VIDEO))
        assertEquals(1, videoLines.size)

        val searchLines = LogFilter.filterLines(sample, LogFilter.Criteria(query = "handshake"))
        assertEquals(1, searchLines.size)
    }

    @Test
    fun `countIssues totals warnings and errors separately`() {
        assertEquals(1 to 1, LogFilter.countIssues(sample))
    }
}
