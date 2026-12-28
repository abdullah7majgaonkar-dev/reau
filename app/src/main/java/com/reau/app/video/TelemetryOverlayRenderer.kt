package com.reau.app.video

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import androidx.core.graphics.toColorInt
import com.reau.app.data.RideHistory
import java.util.Locale

/**
 * Renders shareable PNG ride summary cards and transparent PNG video telemetry HUD overlays using
 * pure Android [Canvas] (no heavy native video-encoding binary bloat).
 */
object TelemetryOverlayRenderer {
    enum class Style { MINIMAL, RALLY, TOURING }

    data class HudSample(
        val speedKmh: Int = 0,
        val altitudeM: Int = 0,
        val headingDeg: Int = 0,
        val distanceKm: Double = 0.0,
        val bikeLabel: String = "Himalayan 450",
        val riderName: String = "",
        val timestampText: String = "",
    )

    private const val CARD_W = 1080
    private const val CARD_H = 620
    private const val HUD_W = 1280
    private const val HUD_H = 720

    /** Renders a dark-theme shareable summary card PNG for a saved [ride]. */
    fun renderRideCard(ride: RideHistory.Ride, riderName: String, bikeLabel: String): Bitmap {
        val bitmap = createBitmap(CARD_W, CARD_H)
        val canvas = Canvas(bitmap)
        canvas.drawColor("#121212".toColorInt())
        val card = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#211D16".toColorInt() }
        canvas.drawRoundRect(RectF(40f, 40f, CARD_W - 40f, CARD_H - 40f), 32f, 32f, card)
        val accent = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = "#E1AD01".toColorInt() }
        val title = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#ECE7DD".toColorInt()
            textSize = 54f
            typeface = Typeface.DEFAULT_BOLD
        }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#C5A059".toColorInt()
            textSize = 28f
        }
        val stat = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#ECE7DD".toColorInt()
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
        }
        canvas.drawRect(80f, 88f, 160f, 96f, accent)
        canvas.drawText(ride.title.ifBlank { "Ride Summary" }, 80f, 160f, title)
        val riderLine = listOf(bikeLabel, riderName, ride.dateIso).filter { it.isNotBlank() }.joinToString("  •  ")
        canvas.drawText(riderLine, 80f, 212f, sub)
        val distText = String.format(Locale.US, "%.1f km", ride.distanceKm)
        val avgText = String.format(Locale.US, "%.0f km/h", ride.avgSpeedKmh)
        val maxText = String.format(Locale.US, "%.0f km/h", ride.maxSpeedKmh)
        canvas.drawText("DISTANCE", 80f, 320f, sub)
        canvas.drawText(distText, 80f, 375f, stat)
        canvas.drawText("DURATION", 400f, 320f, sub)
        canvas.drawText("${ride.durationMin} min", 400f, 375f, stat)
        canvas.drawText("CLIMB", 740f, 320f, sub)
        canvas.drawText("${ride.elevationGainM} m", 740f, 375f, stat)
        canvas.drawText("AVG SPEED", 80f, 470f, sub)
        canvas.drawText(avgText, 80f, 525f, stat)
        canvas.drawText("MAX SPEED", 400f, 470f, sub)
        canvas.drawText(maxText, 400f, 525f, stat)
        canvas.drawText("REau", 880f, 525f, sub)
        return bitmap
    }

    /** Renders a transparent 1280×720 HUD overlay PNG for compositing onto ride footage. */
    fun renderHudOverlay(sample: HudSample, style: Style): Bitmap {
        val bitmap = createBitmap(HUD_W, HUD_H)
        val canvas = Canvas(bitmap)
        val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (style == Style.RALLY) Color.argb(215, 18, 18, 18) else Color.argb(175, 0, 0, 0)
        }
        val accentColor = when (style) {
            Style.MINIMAL -> "#ECE7DD".toColorInt()
            Style.RALLY -> "#E1AD01".toColorInt()
            Style.TOURING -> "#2DD4BF".toColorInt()
        }
        val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 68f
            typeface = Typeface.DEFAULT_BOLD
        }
        val small = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = "#ECE7DD".toColorInt()
            textSize = 26f
        }
        canvas.drawRoundRect(RectF(40f, HUD_H - 160f, 360f, HUD_H - 40f), 22f, 22f, pill)
        canvas.drawText("${sample.speedKmh}", 68f, HUD_H - 80f, big)
        canvas.drawText("km/h", 195f, HUD_H - 80f, small)
        if (style != Style.MINIMAL) {
            canvas.drawRoundRect(RectF(HUD_W - 420f, HUD_H - 140f, HUD_W - 40f, HUD_H - 40f), 22f, 22f, pill)
            val dist = String.format(Locale.US, "%.1f km", sample.distanceKm)
            canvas.drawText("${sample.altitudeM} m  •  ${sample.headingDeg}°  •  $dist", HUD_W - 392f, HUD_H - 82f, small)
        }
        if (sample.bikeLabel.isNotBlank() || sample.riderName.isNotBlank()) {
            val tag = listOf(sample.bikeLabel, sample.riderName).filter { it.isNotBlank() }.joinToString(" • ")
            canvas.drawText(tag, 48f, 64f, small)
        }
        return bitmap
    }

    /** Formats a deterministic telemetry summary line (pure Kotlin, testable on JVM). */
    fun hudSummaryLine(sample: HudSample, style: Style): String =
        "${style.name} | ${sample.speedKmh} km/h | ${sample.altitudeM} m | ${sample.headingDeg}°"
}
