package com.reau.app.settings

/**
 * Per-navigation-app crop/fit overrides (e.g., Waze vs. Google Maps vs. Organic Maps vs. OsmAnd),
 * falling back cleanly to the global navigation fit when an app has no override.
 */
class PerAppFit(initial: Map<String, FitParams> = emptyMap()) {
    private val overrides = LinkedHashMap<String, FitParams>()

    init {
        initial.entries.take(MAX_APPS).forEach { (pkg, fit) ->
            normalizePackage(pkg)?.let { overrides[it] = fit }
        }
    }

    /** Returns the override for [packageName], or [fallback] when none is stored. */
    fun resolve(packageName: String?, fallback: FitParams): FitParams {
        val pkg = normalizePackage(packageName) ?: return fallback
        return overrides[pkg] ?: fallback
    }

    /** Stores an override for [packageName]; returns false for invalid packages or past [MAX_APPS]. */
    fun put(packageName: String, fit: FitParams): Boolean {
        val pkg = normalizePackage(packageName) ?: return false
        if (pkg !in overrides && overrides.size >= MAX_APPS) return false
        overrides[pkg] = fit
        return true
    }

    fun remove(packageName: String): Boolean {
        val pkg = normalizePackage(packageName) ?: return false
        return overrides.remove(pkg) != null
    }

    fun all(): Map<String, FitParams> = overrides.toMap()

    /** Encodes overrides to a compact semicolon-separated string using [SettingsBackup.encodeFit]. */
    fun encode(): String = overrides.entries.joinToString(";") { (pkg, fit) -> "$pkg=${SettingsBackup.encodeFit(fit)}" }

    private fun normalizePackage(pkg: String?): String? {
        val clean = pkg?.trim()?.lowercase()?.takeIf { PACKAGE_NAME.matches(it) }
        return clean
    }

    companion object {
        const val MAX_APPS = 16
        private val PACKAGE_NAME = Regex("""^[a-z][a-z0-9_]*(\.[a-z0-9_]+)+$""")

        fun decode(raw: String?): PerAppFit {
            if (raw.isNullOrBlank()) return PerAppFit()
            val map = LinkedHashMap<String, FitParams>()
            for (entry in raw.split(';')) {
                val idx = entry.indexOf('=')
                if (idx <= 0) continue
                val pkg = entry.substring(0, idx)
                val fit = SettingsBackup.decodeFit(entry.substring(idx + 1)) ?: continue
                map[pkg] = fit
            }
            return PerAppFit(map)
        }
    }
}
