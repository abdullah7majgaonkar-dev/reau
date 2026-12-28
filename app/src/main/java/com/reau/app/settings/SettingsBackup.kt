@file:Suppress("LongMethod", "CyclomaticComplexMethod", "TooManyFunctions", "ReturnCount")

package com.reau.app.settings

import com.reau.app.aa.JoystickProfile
import com.reau.app.dash.video.VideoEncoder
import com.reau.app.video.FrameFit

/**
 * Pure JSON backup and restore for non-sensitive [REauSettings] values.
 *
 * Wi-Fi SSIDs, passwords, pairing tokens, and precise coordinates are never included in backups
 * so riders can safely save, restore, or share their crop, joystick, and display tuning between
 * phones or between REau and REau Dev without exposing bike credentials.
 */
object SettingsBackup {
    const val SCHEMA_VERSION = 1
    const val MAX_BACKUP_BYTES = 64 * 1024

    /** Keys explicitly forbidden from appearing in exported or accepted settings backups. */
    private val FORBIDDEN_KEYS = setOf("wifi_ssid", "wifi_password", "ssid", "password", "bssid", "pairing_key", "pin")

    /** Serializes the non-sensitive user preferences in [settings] to a deterministic JSON object. */
    fun exportJson(settings: REauSettings): String {
        val entries = linkedMapOf<String, Any?>(
            "schema" to SCHEMA_VERSION,
            "density" to settings.density,
            "podDensity" to settings.podDensity,
            "podResolution" to settings.podResolution,
            "podDistanceUnit" to settings.podDistanceUnit.name,
            "marginW" to settings.marginW,
            "marginH" to settings.marginH,
            "fit" to settings.fit.name,
            "cropPercent" to settings.cropPercent,
            "cropX" to settings.cropX,
            "cropY" to settings.cropY,
            "moveX" to settings.moveX,
            "moveY" to settings.moveY,
            "zoom" to settings.zoom,
            "autoCrop" to settings.autoCrop,
            "barMap" to settings.barMap,
            "fixedCrop" to settings.fixedCrop.name,
            "videoPace" to settings.videoPace.name,
            "fpsCeiling" to settings.fpsCeiling,
            "streamBitrateBps" to settings.streamBitrateBps,
            "keyframeSec" to settings.keyframeSec,
            "mapTheme" to settings.mapTheme.name,
            "drivingSideMode" to settings.drivingSideMode.name,
            "maneuverData" to settings.maneuverData,
            "maneuverFpsProfile" to settings.maneuverFpsProfile,
            "speedFpsProfile" to settings.speedFpsProfile,
            "autoJoinWifi" to settings.autoJoinWifi,
            "useLocation" to settings.useLocation,
            "logKeepDays" to settings.logKeepDays,
            "noDashStopMinutes" to settings.noDashStopMinutes,
            "tripperPod" to settings.tripperPod,
            "videoEncoder" to settings.videoEncoder.name,
            "answerCalls" to settings.answerCalls,
            "dashMusic" to settings.dashMusic,
            "dashCaller" to settings.dashCaller,
            "gemini" to settings.gemini,
            "joystick" to settings.joystick,
            "joystickProfile" to settings.joystickProfile.name,
            "actionEcho" to settings.actionEcho,
            "joystickLegend" to settings.joystickLegend,
            "volumeCard" to settings.volumeCard,
            "callCard" to settings.callCard,
            "dashMask" to settings.dashMask,
            "spokenAlerts" to settings.spokenAlerts,
            "dashPhoneStatus" to settings.dashPhoneStatus,
            "dashAlbumArt" to settings.dashAlbumArt,
            "maneuverRing" to settings.maneuverRing,
            "dashWeather" to settings.dashWeather,
            "infoRing" to settings.infoRing,
            "infoRingData" to settings.infoRingData,
            "infoRingCarousel" to settings.infoRingCarousel,
            "infoRingSeconds" to settings.infoRingSeconds,
            "infoRingInPlace" to settings.infoRingInPlace,
            "infoTitle" to settings.infoTitle,
            "lockMode" to settings.lockMode,
            "updateNotice" to settings.updateNotice,
            "strongerVideo" to settings.strongerVideo,
            "containBigFrames" to settings.containBigFrames,
            "accentColor" to settings.accentColor.name,
            "semicircleMode" to settings.semicircleMode.name,
            "navFit" to encodeFit(settings.navFit),
            "menuFit" to settings.menuFit?.let(::encodeFit),
        )
        return buildString {
            append('{')
            entries.entries.forEachIndexed { idx, (key, value) ->
                if (idx > 0) append(',')
                append('"').append(escapeJson(key)).append("\":")
                append(encodeValue(value))
            }
            append('}')
        }
    }

    /** Result of attempting to parse and merge a backup JSON string over [base]. */
    sealed interface ImportResult {
        data class Ok(val settings: REauSettings, val ignoredKeys: List<String>) : ImportResult
        data class Failed(val reason: String) : ImportResult
    }

    /**
     * Parses [json] and applies valid keys over [base], then sanitizes the resulting settings.
     * Unknown keys are collected in [ImportResult.Ok.ignoredKeys]; forbidden credential keys cause rejection.
     */
    fun importJson(json: String, base: REauSettings = REauSettings(), debugBuild: Boolean = false): ImportResult {
        if (json.toByteArray(Charsets.UTF_8).size > MAX_BACKUP_BYTES) return ImportResult.Failed("backup_too_large")
        val parsed = parseFlatObject(json.trim()) ?: return ImportResult.Failed("invalid_json")
        val forbidden = parsed.keys.firstOrNull { it.lowercase() in FORBIDDEN_KEYS }
        if (forbidden != null) return ImportResult.Failed("forbidden_key:$forbidden")
        val schema = parsed["schema"]?.toIntOrNull()
        if (schema == null || schema < 1 || schema > SCHEMA_VERSION) return ImportResult.Failed("unsupported_schema")

        var current = base
        val ignored = mutableListOf<String>()
        for ((key, raw) in parsed) {
            if (key == "schema") continue
            val next = applyField(current, key, raw)
            if (next == null) ignored += key else current = next
        }
        return ImportResult.Ok(current.sanitized(debugBuild), ignored)
    }

    private fun applyField(s: REauSettings, key: String, raw: String?): REauSettings? = when (key) {
        "density" -> raw?.toIntOrNull()?.let { s.copy(density = it) }
        "podDensity" -> raw?.toIntOrNull()?.let { s.copy(podDensity = it) }
        "podResolution" -> raw?.toIntOrNull()?.let { s.copy(podResolution = it) }
        "podDistanceUnit" -> enumOrNull<PodDistanceUnit>(raw)?.let { s.copy(podDistanceUnit = it) }
        "marginW" -> raw?.toIntOrNull()?.let { s.copy(marginW = it) }
        "marginH" -> raw?.toIntOrNull()?.let { s.copy(marginH = it) }
        "fit" -> enumOrNull<Fit>(raw)?.let { s.copy(fit = it) }
        "cropPercent" -> raw?.toIntOrNull()?.let { s.copy(cropPercent = it) }
        "cropX" -> s.copy(cropX = raw?.toIntOrNull())
        "cropY" -> s.copy(cropY = raw?.toIntOrNull())
        "moveX" -> raw?.toIntOrNull()?.let { s.copy(moveX = it) }
        "moveY" -> raw?.toIntOrNull()?.let { s.copy(moveY = it) }
        "zoom" -> raw?.toIntOrNull()?.let { s.copy(zoom = it) }
        "autoCrop" -> raw?.toBooleanStrictOrNull()?.let { s.copy(autoCrop = it) }
        "barMap" -> raw?.toBooleanStrictOrNull()?.let { s.copy(barMap = it) }
        "fixedCrop" -> enumOrNull<FixedCrop>(raw)?.let { s.copy(fixedCrop = it) }
        "videoPace" -> enumOrNull<VideoPace>(raw)?.let { s.copy(videoPace = it) }
        "fpsCeiling" -> raw?.toIntOrNull()?.let { s.copy(fpsCeiling = it) }
        "streamBitrateBps" -> raw?.toIntOrNull()?.let { s.copy(streamBitrateBps = it) }
        "keyframeSec" -> raw?.toIntOrNull()?.let { s.copy(keyframeSec = it) }
        "mapTheme" -> enumOrNull<MapTheme>(raw)?.let { s.copy(mapTheme = it) }
        "drivingSideMode" -> enumOrNull<DrivingSideMode>(raw)?.let { s.copy(drivingSideMode = it) }
        "maneuverData" -> raw?.toBooleanStrictOrNull()?.let { s.copy(maneuverData = it) }
        "maneuverFpsProfile" -> raw?.toBooleanStrictOrNull()?.let { s.copy(maneuverFpsProfile = it) }
        "speedFpsProfile" -> raw?.toBooleanStrictOrNull()?.let { s.copy(speedFpsProfile = it) }
        "autoJoinWifi" -> raw?.toBooleanStrictOrNull()?.let { s.copy(autoJoinWifi = it) }
        "useLocation" -> raw?.toBooleanStrictOrNull()?.let { s.copy(useLocation = it) }
        "logKeepDays" -> raw?.toIntOrNull()?.let { s.copy(logKeepDays = it) }
        "noDashStopMinutes" -> raw?.toIntOrNull()?.let { s.copy(noDashStopMinutes = it) }
        "tripperPod" -> raw?.toBooleanStrictOrNull()?.let { s.copy(tripperPod = it) }
        "videoEncoder" -> enumOrNull<VideoEncoder>(raw)?.let { s.copy(videoEncoder = it, videoEncoderMediaTekDefault = false) }
        "answerCalls" -> raw?.toBooleanStrictOrNull()?.let { s.copy(answerCalls = it) }
        "dashMusic" -> raw?.toBooleanStrictOrNull()?.let { s.copy(dashMusic = it) }
        "dashCaller" -> raw?.toBooleanStrictOrNull()?.let { s.copy(dashCaller = it) }
        "gemini" -> raw?.toBooleanStrictOrNull()?.let { s.copy(gemini = it) }
        "joystick" -> raw?.let { s.copy(joystick = it) }
        "joystickProfile" -> enumOrNull<JoystickProfile>(raw)?.let { s.copy(joystickProfile = it) }
        "actionEcho" -> raw?.toBooleanStrictOrNull()?.let { s.copy(actionEcho = it) }
        "joystickLegend" -> raw?.toBooleanStrictOrNull()?.let { s.copy(joystickLegend = it) }
        "volumeCard" -> raw?.toBooleanStrictOrNull()?.let { s.copy(volumeCard = it) }
        "callCard" -> raw?.toBooleanStrictOrNull()?.let { s.copy(callCard = it) }
        "dashMask" -> raw?.toBooleanStrictOrNull()?.let { s.copy(dashMask = it) }
        "spokenAlerts" -> raw?.toBooleanStrictOrNull()?.let { s.copy(spokenAlerts = it) }
        "dashPhoneStatus" -> raw?.toBooleanStrictOrNull()?.let { s.copy(dashPhoneStatus = it) }
        "dashAlbumArt" -> raw?.toBooleanStrictOrNull()?.let { s.copy(dashAlbumArt = it) }
        "maneuverRing" -> raw?.toBooleanStrictOrNull()?.let { s.copy(maneuverRing = it) }
        "dashWeather" -> raw?.toBooleanStrictOrNull()?.let { s.copy(dashWeather = it) }
        "infoRing" -> raw?.toBooleanStrictOrNull()?.let { s.copy(infoRing = it) }
        "infoRingData" -> raw?.toIntOrNull()?.let { s.copy(infoRingData = it) }
        "infoRingCarousel" -> raw?.toBooleanStrictOrNull()?.let { s.copy(infoRingCarousel = it) }
        "infoRingSeconds" -> raw?.toIntOrNull()?.let { s.copy(infoRingSeconds = it) }
        "infoRingInPlace" -> raw?.toBooleanStrictOrNull()?.let { s.copy(infoRingInPlace = it) }
        "infoTitle" -> raw?.toBooleanStrictOrNull()?.let { s.copy(infoTitle = it) }
        "lockMode" -> raw?.toBooleanStrictOrNull()?.let { s.copy(lockMode = it) }
        "updateNotice" -> raw?.toBooleanStrictOrNull()?.let { s.copy(updateNotice = it) }
        "strongerVideo" -> raw?.toBooleanStrictOrNull()?.let { s.copy(strongerVideo = it) }
        "containBigFrames" -> raw?.toBooleanStrictOrNull()?.let { s.copy(containBigFrames = it) }
        "accentColor" -> enumOrNull<AppAccentColor>(raw)?.let { s.copy(accentColor = it) }
        "semicircleMode" -> enumOrNull<SemicircleMode>(raw)?.let { s.copy(semicircleMode = it) }
        "semicircleDisplay" -> raw?.toBooleanStrictOrNull()?.let {
            s.copy(semicircleMode = if (it) SemicircleMode.OPTIMIZED else SemicircleMode.OFF)
        }
        "navFit" -> raw?.let(::decodeFit)?.let { s.copy(navFit = it) }
        "menuFit" -> s.copy(menuFit = raw?.let(::decodeFit))
        else -> null
    }

    private inline fun <reified T : Enum<T>> enumOrNull(raw: String?): T? =
        raw?.let { name -> enumValues<T>().firstOrNull { it.name == name } }

    internal fun encodeFit(p: FitParams): String =
        listOf(p.fit.name, p.cropPercent, p.cropX ?: "", p.cropY ?: "", p.moveX, p.moveY, p.zoom, p.cover.top, p.cover.bottom, p.cover.left, p.cover.right)
            .joinToString(",")

    internal fun decodeFit(raw: String): FitParams? {
        val parts = raw.split(',')
        if (parts.size != 11) return null
        val fit = enumOrNull<Fit>(parts[0]) ?: return null
        val cropPercent = parts[1].toIntOrNull() ?: return null
        val moveX = parts[4].toIntOrNull() ?: return null
        val moveY = parts[5].toIntOrNull() ?: return null
        val zoom = parts[6].toIntOrNull() ?: return null
        val top = parts[7].toIntOrNull() ?: return null
        val bottom = parts[8].toIntOrNull() ?: return null
        val left = parts[9].toIntOrNull() ?: return null
        val right = parts[10].toIntOrNull() ?: return null
        return FitParams(
            fit = fit,
            cropPercent = cropPercent,
            cropX = parts[2].toIntOrNull(),
            cropY = parts[3].toIntOrNull(),
            moveX = moveX,
            moveY = moveY,
            zoom = zoom,
            cover = FrameFit.Cover(top, bottom, left, right),
        )
    }

    private fun encodeValue(value: Any?): String = when (value) {
        null -> "null"
        is Boolean, is Number -> value.toString()
        else -> "\"${escapeJson(value.toString())}\""
    }

    private fun escapeJson(text: String): String = buildString(text.length) {
        for (ch in text) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> append(ch)
            }
        }
    }

    /** Minimal strict parser for a flat JSON object whose values are strings, numbers, booleans, or null. */
    private fun parseFlatObject(input: String): Map<String, String?>? {
        if (!input.startsWith('{') || !input.endsWith('}')) return null
        val body = input.substring(1, input.length - 1).trim()
        if (body.isEmpty()) return emptyMap()
        val out = LinkedHashMap<String, String?>()
        var idx = 0
        while (idx < body.length) {
            idx = skipWhitespace(body, idx)
            val keyRes = readJsonString(body, idx) ?: return null
            val key = keyRes.first
            idx = skipWhitespace(body, keyRes.second)
            if (idx >= body.length || body[idx] != ':') return null
            idx = skipWhitespace(body, idx + 1)
            val valRes = readJsonScalar(body, idx) ?: return null
            out[key] = valRes.first
            idx = skipWhitespace(body, valRes.second)
            if (idx == body.length) break
            if (body[idx] != ',') return null
            idx++
        }
        return out
    }

    private fun skipWhitespace(s: String, start: Int): Int {
        var i = start
        while (i < s.length && s[i].isWhitespace()) i++
        return i
    }

    private fun readJsonString(s: String, start: Int): Pair<String, Int>? {
        if (start >= s.length || s[start] != '"') return null
        val sb = StringBuilder()
        var i = start + 1
        while (i < s.length) {
            val ch = s[i++]
            if (ch == '"') return sb.toString() to i
            if (ch == '\\') {
                if (i >= s.length) return null
                val esc = s[i++]
                sb.append(
                    when (esc) {
                        '\\' -> '\\'
                        '"' -> '"'
                        'n' -> '\n'
                        'r' -> '\r'
                        't' -> '\t'
                        else -> return null
                    },
                )
            } else {
                sb.append(ch)
            }
        }
        return null
    }

    private fun readJsonScalar(s: String, start: Int): Pair<String?, Int>? {
        if (start >= s.length) return null
        if (s[start] == '"') return readJsonString(s, start)
        var end = start
        while (end < s.length && s[end] != ',' && !s[end].isWhitespace()) end++
        val token = s.substring(start, end)
        return when {
            token == "null" -> null to end
            token == "true" || token == "false" -> token to end
            token.toIntOrNull() != null || token.toLongOrNull() != null -> token to end
            else -> null
        }
    }
}
