package com.reau.app.data

/**
 * Pure line filtering for the in-app log viewer ([com.reau.app.ui.LogViewerScreen]): filters
 * ride diagnostics text by severity (`W:` / `E:`), subsystem tag, and free-text query.
 */
object LogFilter {
    enum class Severity { ALL, WARN_OR_ERROR, ERROR_ONLY }

    enum class Subsystem(val keywords: List<String>) {
        ALL(emptyList()),
        WIFI(listOf("wifi", "ssid", "network", "reconnect", "dhcp")),
        AA(listOf("aa:", "aareceiver", "aap", "android auto", "head unit", "handshake")),
        VIDEO(listOf("video", "encoder", "decoder", "fps", "idr", "keyframe", "compositor")),
        POD(listOf("pod", "gatt", "bluetooth", "ble", "pin")),
        DASH(listOf("dash", "tripper", "panel", "socket", "timeout")),
    }

    data class Criteria(
        val severity: Severity = Severity.ALL,
        val subsystem: Subsystem = Subsystem.ALL,
        val query: String = "",
    )

    /** Filters [text] line by line according to [criteria]. */
    fun filterLines(text: String, criteria: Criteria): List<String> {
        val q = criteria.query.trim().lowercase()
        return text.lineSequence().filter { line -> matches(line, criteria, q) }.toList()
    }

    /** Counts warning and error lines inside [text] for quick summary badges. */
    fun countIssues(text: String): Pair<Int, Int> {
        var warnings = 0
        var errors = 0
        for (line in text.lineSequence()) {
            when {
                isError(line) -> errors++
                isWarning(line) -> warnings++
            }
        }
        return warnings to errors
    }

    fun isWarning(line: String): Boolean = RideDiagnostics.WARN in line || " WARN " in line
    fun isError(line: String): Boolean = RideDiagnostics.ERROR in line || " ERROR " in line

    private fun matches(line: String, criteria: Criteria, lowerQuery: String): Boolean {
        val sevOk = when (criteria.severity) {
            Severity.ALL -> true
            Severity.WARN_OR_ERROR -> isWarning(line) || isError(line)
            Severity.ERROR_ONLY -> isError(line)
        }
        if (!sevOk) return false
        val lower = line.lowercase()
        val subOk = criteria.subsystem == Subsystem.ALL || criteria.subsystem.keywords.any { it in lower }
        if (!subOk) return false
        return lowerQuery.isEmpty() || lowerQuery in lower
    }
}
