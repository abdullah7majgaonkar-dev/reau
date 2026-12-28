package com.reau.app.data

import com.reau.app.settings.REauSettings

/**
 * Builds a privacy-safe Markdown bug report body pre-filled for GitHub issues without including
 * Wi-Fi SSIDs, passwords, MAC addresses, phone numbers, or precise coordinates.
 */
object BugReportFormatter {
    private const val MAX_ERROR_LINES = 15

    data class DeviceFacts(
        val appVersion: String,
        val gitCommit: String,
        val phoneModel: String,
        val androidRelease: String,
        val apiLevel: Int,
        val androidAutoVersion: String?,
        val isMediaTek: Boolean,
        val dashFirmware: String?,
        val panelMode: String,
    )

    /** Formats a ready-to-paste Markdown report from [facts], [settings], and masked [recentLog]. */
    fun formatMarkdown(facts: DeviceFacts, settings: REauSettings, recentLog: String, mask: (String) -> String = { it }): String {
        val issues = LogFilter.filterLines(recentLog, LogFilter.Criteria(severity = LogFilter.Severity.WARN_OR_ERROR))
            .takeLast(MAX_ERROR_LINES)
            .map(mask)
        val aa = facts.androidAutoVersion?.takeIf { it.isNotBlank() } ?: "unknown"
        val fw = facts.dashFirmware?.takeIf { it.isNotBlank() } ?: "unknown"
        return buildString {
            appendLine("## Environment")
            appendLine("- **REau:** ${facts.appVersion} (`${facts.gitCommit}`)")
            appendLine("- **Phone:** ${facts.phoneModel} (Android ${facts.androidRelease}, API ${facts.apiLevel})")
            appendLine("- **SoC MediaTek:** ${if (facts.isMediaTek) "yes" else "no"}")
            appendLine("- **Android Auto:** $aa")
            appendLine("- **Panel:** ${facts.panelMode} (firmware: $fw)")
            appendLine()
            appendLine("## Key Settings")
            appendLine("- Video pace: `${settings.videoPace.name}` (${settings.fpsCeiling} fps ceiling, ${settings.streamBitrateBps / 1000} kbps)")
            appendLine(
                "- Encoder: `${settings.videoEncoder.name}` | Stronger video: `${settings.strongerVideo}` | " +
                    "Contain big frames: `${settings.containBigFrames}`",
            )
            appendLine("- Auto crop: `${settings.autoCrop}` | AA 18.3+ bar map: `${settings.barMap}` | Lock mode: `${settings.lockMode}`")
            appendLine("- Joystick profile: `${settings.joystickProfile.name}` | Spoken alerts: `${settings.spokenAlerts}`")
            appendLine()
            appendLine("## Recent Warnings / Errors")
            if (issues.isEmpty()) {
                appendLine("_No warning or error lines in the supplied log snippet._")
            } else {
                appendLine("```text")
                issues.forEach { appendLine(it) }
                appendLine("```")
            }
            appendLine()
            appendLine("## Steps to Reproduce")
            appendLine("1. ")
            appendLine("2. ")
        }.trimEnd()
    }
}
