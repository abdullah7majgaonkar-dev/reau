package com.reau.app.ui

/**
 * Pure Settings Search index allowing riders to jump straight to any customization, safety, or
 * touring feature directly from the top of the Settings screen.
 */
object SettingsSearch {
    enum class Target {
        RIDER_NAME,
        APP_COLOR,
        SEMICIRCLE_MODE,
        DASH_STYLE,
        GREETING,
        QUIET_RIDING,
        RIDER_PROFILE,
        FUEL_COST,
        RIDE_HISTORY,
        CRASH_DETECTION,
        RAIN_ALERT,
        SHARED_PLACES,
        TELEMETRY_OVERLAY,
        HEADSET_BATTERY,
    }

    data class Item(val target: Target, val keywords: List<String>)

    val INDEX: List<Item> = listOf(
        Item(Target.RIDER_NAME, listOf("rider", "name", "welcome", "profile")),
        Item(Target.APP_COLOR, listOf("color", "colour", "theme", "accent", "gold", "blue", "emerald")),
        Item(Target.SEMICIRCLE_MODE, listOf("semicircle", "semi", "dome", "round", "screen", "layout", "fit")),
        Item(
            Target.DASH_STYLE,
            listOf(
                "clock", "spot", "gauge", "speed", "speedometer", "dash", "badge", "color",
                "display", "style", "calibration", "bezel", "cyan", "lcd", "neon", "glass",
                "chips", "rally", "overspeed",
            ),
        ),
        Item(
            Target.GREETING,
            listOf(
                "greeting", "startup", "welcome", "message", "duration", "banner",
                "opening", "silhouette", "himalayan", "guerrilla", "bear",
            ),
        ),
        Item(Target.QUIET_RIDING, listOf("quiet", "dnd", "do not disturb", "silence", "notifications")),
        Item(Target.RIDER_PROFILE, listOf("papers", "insurance", "puc", "rc", "license", "medical", "ice", "blood", "digilocker", "mparivahan")),
        Item(Target.FUEL_COST, listOf("fuel", "cost", "mileage", "petrol", "km/l", "csv", "expense")),
        Item(Target.RIDE_HISTORY, listOf("history", "rides", "gpx", "summary", "card", "share")),
        Item(Target.CRASH_DETECTION, listOf("crash", "accident", "alarm", "sos", "emergency", "safety")),
        Item(Target.RAIN_ALERT, listOf("rain", "weather", "storm", "alert", "forecast")),
        Item(Target.SHARED_PLACES, listOf("share", "route", "place", "maps", "destination", "planner")),
        Item(Target.TELEMETRY_OVERLAY, listOf("video", "overlay", "telemetry", "hud", "png", "export")),
        Item(Target.HEADSET_BATTERY, listOf("headset", "helmet", "intercom", "bluetooth", "battery")),
    )

    fun search(query: String): List<Target> {
        val q = query.trim().lowercase()
        return if (q.isEmpty()) {
            emptyList()
        } else {
            INDEX.filter { item -> item.keywords.any { it.contains(q) } }.map { it.target }
        }
    }
}
