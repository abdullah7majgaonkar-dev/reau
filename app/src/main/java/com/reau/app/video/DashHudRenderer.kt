@file:Suppress("TooManyFunctions", "LongMethod", "CyclomaticComplexMethod")

package com.reau.app.video

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.core.graphics.createBitmap
import com.reau.app.video.DashVisualStyle.ClockLook
import com.reau.app.video.DashVisualStyle.ClockSpot
import com.reau.app.video.DashVisualStyle.DashHudState
import com.reau.app.video.DashVisualStyle.DashOpeningStyle
import com.reau.app.video.DashVisualStyle.SpeedLook
import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * Clean-room Android [Canvas] renderer for the unified Tripper Dash overlay layer (semicircle
 * corner mask + optional cyan safe-area calibration outline + ClockSpot + SpeedLook), custom
 * vector motorcycle startup welcome cards, and the live in-app mini dome preview.
 */
object DashHudRenderer {
    private const val CARD_MAX_W = 360
    private const val CARD_H = 128

    /** Renders the full-frame ARGB_8888 overlay layer composited inside the existing mask texture slot. */
    fun renderLayer(width: Int, height: Int, state: DashHudState): Bitmap {
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        if (state.semicircleMask) {
            drawCornerMask(canvas, width, height)
        }
        if (state.calibrationFrame) {
            drawCalibrationOutline(canvas, width, height)
        }
        if (state.clockEnabled && state.clockSpot != ClockSpot.HIDDEN && state.timeText.isNotBlank()) {
            drawClockSpot(canvas, state)
        }
        if (state.speedLook != SpeedLook.OFF) {
            drawSpeedOverlay(canvas, state)
        }
        return bitmap
    }

    /** Renders a standalone dark dome preview bitmap for Settings so riders see exact placement before riding. */
    fun renderDomePreview(width: Int, height: Int, state: DashHudState): Bitmap {
        val frameW = DashGlass.FRAME_W
        val frameH = DashGlass.FRAME_H
        val base = createBitmap(frameW, frameH)
        val canvas = Canvas(base)
        // Simulated map backdrop inside the curved glass.
        canvas.drawColor(Color.rgb(22, 26, 32))
        val road = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(48, 56, 68)
            strokeWidth = 10f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val route = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = state.accentLook.argb
            strokeWidth = 5f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }
        val roadPath = Path().apply {
            moveTo(90f, frameH.toFloat())
            cubicTo(150f, 180f, 340f, 180f, 390f, 40f)
        }
        canvas.drawPath(roadPath, road)
        canvas.drawPath(roadPath, route)
        val grid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(38, 255, 255, 255)
            strokeWidth = 1f
        }
        for (gx in 60 until frameW step 60) canvas.drawLine(gx.toFloat(), 0f, gx.toFloat(), frameH.toFloat(), grid)
        for (gy in 60 until frameH step 60) canvas.drawLine(0f, gy.toFloat(), frameW.toFloat(), gy.toFloat(), grid)
        val layer = renderLayer(frameW, frameH, state.copy(semicircleMask = true))
        canvas.drawBitmap(layer, 0f, 0f, null)
        layer.recycle()
        return if (width == frameW && height == frameH) {
            base
        } else {
            val scaled = Bitmap.createScaledBitmap(base, width, height, true)
            base.recycle()
            scaled
        }
    }

    /** Renders a dark startup welcome card with an original vector motorcycle silhouette. */
    fun renderWelcomeCard(text: String, openingStyle: DashOpeningStyle, accentArgb: Int): Bitmap {
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 236, 231, 221)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.14f
        }
        val textW = ceil(textPaint.measureText(text) + 44f).toInt()
        val width = textW.coerceIn(240, CARD_MAX_W)
        val bitmap = createBitmap(width, CARD_H)
        val canvas = Canvas(bitmap)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(232, 16, 16, 18) }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val rect = RectF(2f, 2f, width - 2f, CARD_H - 2f)
        canvas.drawRoundRect(rect, 22f, 22f, bg)
        canvas.drawRoundRect(rect, 22f, 22f, border)
        val bikeLabel = when (openingStyle) {
            DashOpeningStyle.HIMALAYAN_450 -> "HIMALAYAN 450"
            DashOpeningStyle.GUERRILLA_450 -> "GUERRILLA 450"
            DashOpeningStyle.BEAR_650 -> "BEAR 650"
            DashOpeningStyle.TEXT_ONLY -> ""
        }
        if (openingStyle != DashOpeningStyle.TEXT_ONLY) {
            drawBikeSilhouette(canvas, width / 2f, 44f, openingStyle, accentArgb)
            canvas.drawText(bikeLabel, width / 2f, 84f, subPaint)
        }
        val textY = if (openingStyle == DashOpeningStyle.TEXT_ONLY) 72f else 112f
        canvas.drawText(text, width / 2f, textY, textPaint)
        return bitmap
    }

    private fun drawCornerMask(canvas: Canvas, width: Int, height: Int) {
        val mask = SemicircleMask.render(width, height)
        canvas.drawBitmap(mask, 0f, 0f, null)
        mask.recycle()
    }

    private fun drawCalibrationOutline(canvas: Canvas, width: Int, height: Int) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = DashGlass.CENTER_Y.toFloat()
        val r = DashGlass.RADIUS.toFloat() - 2f
        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DashVisualStyle.CALIBRATION_CYAN
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
        }
        val dashed = Paint(outline).apply {
            strokeWidth = 1.5f
            alpha = 180
            pathEffect = DashPathEffect(floatArrayOf(8f, 6f), 0f)
        }
        val path = Path().apply {
            val arcBox = RectF(cx - r, cy - r, cx + r, cy + r)
            moveTo(2f, h - 2f)
            lineTo(2f, cy)
            arcTo(arcBox, 180f, 180f, false)
            lineTo(w - 2f, h - 2f)
            close()
        }
        canvas.drawPath(path, outline)
        // Crosshair tick markers at top apex and side midpoints.
        canvas.drawLine(cx, cy - r, cx, cy - r + 14f, outline)
        canvas.drawLine(cx - 12f, h - 2f, cx + 12f, h - 2f, outline)
        canvas.drawLine(2f, cy, w - 2f, cy, dashed)
    }

    private fun drawClockSpot(canvas: Canvas, state: DashHudState) {
        val accent = state.accentLook.argb
        val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = when (state.clockLook) {
                ClockLook.MINIMAL -> 18f
                ClockLook.LCD -> 17f
                else -> 16f
            }
            typeface = if (state.clockLook == ClockLook.LCD) Typeface.MONOSPACE else Typeface.DEFAULT_BOLD
            color = if (state.clockLook == ClockLook.MINIMAL) Color.WHITE else accent
        }
        val metaParts = buildList {
            if (state.clockShowDate && state.dateText.isNotBlank()) add(state.dateText)
            if (state.clockShowBattery && state.batteryPercent != null) add("${state.batteryPercent} pct")
        }
        val metaText = if (metaParts.isEmpty()) "" else metaParts.joinToString(" · ").replace(" pct", "%")
        val metaPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 11f
            typeface = if (state.clockLook == ClockLook.LCD) Typeface.MONOSPACE else Typeface.DEFAULT_BOLD
            color = DashVisualStyle.batteryColorArgb(
                if (state.clockShowBattery) state.batteryPercent else null,
                Color.argb(225, 236, 231, 221),
            )
        }
        val timeW = timePaint.measureText(state.timeText)
        val metaW = if (metaText.isNotEmpty()) metaPaint.measureText(metaText) + 10f else 0f
        val padX = if (state.clockLook == ClockLook.MINIMAL) 8f else 12f
        val boxW = ceil(timeW + metaW + padX * 2).toInt()
        val boxH = if (state.clockLook == ClockLook.MINIMAL) 24 else 28
        val (x, y) = DashVisualStyle.position(state.clockSpot, boxW, boxH) ?: return
        val rect = RectF(x.toFloat(), y.toFloat(), (x + boxW).toFloat(), (y + boxH).toFloat())
        val radius = if (state.clockLook == ClockLook.LCD) 4f else boxH / 2f

        when (state.clockLook) {
            ClockLook.CLASSIC -> {
                canvas.drawRoundRect(rect, radius, radius, fillPaint(Color.argb(222, 12, 12, 14)))
            }
            ClockLook.MINIMAL -> {
                timePaint.setShadowLayer(4f, 0f, 1f, Color.BLACK)
                metaPaint.setShadowLayer(3f, 0f, 1f, Color.BLACK)
            }
            ClockLook.GLASS -> {
                canvas.drawRoundRect(rect, radius, radius, fillPaint(Color.argb(140, 28, 34, 42)))
                canvas.drawRoundRect(rect, radius, radius, strokePaint(Color.argb(145, 255, 255, 255), 1.2f))
            }
            ClockLook.NEON -> {
                canvas.drawRoundRect(rect, radius, radius, fillPaint(Color.argb(218, 10, 14, 18)))
                canvas.drawRoundRect(rect, radius, radius, strokePaint(accent, 2f))
            }
            ClockLook.LCD -> {
                canvas.drawRoundRect(rect, radius, radius, fillPaint(Color.argb(235, 16, 20, 14)))
                canvas.drawRoundRect(rect, radius, radius, strokePaint(accent, 1.5f))
            }
            ClockLook.CHIPS -> {
                val timeRect = RectF(rect.left, rect.top, rect.left + timeW + padX * 1.4f, rect.bottom)
                canvas.drawRoundRect(timeRect, radius, radius, fillPaint(accent))
                timePaint.color = Color.rgb(18, 18, 18)
                if (metaText.isNotEmpty()) {
                    val metaRect = RectF(timeRect.right + 3f, rect.top, rect.right, rect.bottom)
                    canvas.drawRoundRect(metaRect, radius, radius, fillPaint(Color.argb(220, 20, 20, 22)))
                }
            }
        }
        val baseline = rect.centerY() - (timePaint.ascent() + timePaint.descent()) / 2f
        val textX = if (state.clockLook == ClockLook.CHIPS) rect.left + padX * 0.7f else rect.left + padX
        canvas.drawText(state.timeText, textX, baseline, timePaint)
        if (metaText.isNotEmpty()) {
            val metaX = if (state.clockLook == ClockLook.CHIPS) {
                rect.left + timeW + padX * 1.4f + 7f
            } else {
                textX + timeW + 8f
            }
            val metaBase = rect.centerY() - (metaPaint.ascent() + metaPaint.descent()) / 2f
            canvas.drawText(metaText, metaX, metaBase, metaPaint)
        }
    }

    private fun drawSpeedOverlay(canvas: Canvas, state: DashHudState) {
        val rawKmh = state.speedKmh ?: 0
        val value = if (state.imperial) (rawKmh * 0.621371).roundToInt() else rawKmh
        val unit = if (state.imperial) "mph" else "km/h"
        val overspeed = DashVisualStyle.isOverspeed(state.speedKmh, state.speedLimitKmh)
        val inkColor = if (overspeed) DashVisualStyle.OVERSPEED_RED else state.accentLook.argb

        val boxW = when (state.speedLook) {
            SpeedLook.RALLY_BAR -> 108
            SpeedLook.MINIMAL_ARC -> 76
            SpeedLook.BOLD_CORNER -> 86
            else -> 88
        }
        val boxH = when (state.speedLook) {
            SpeedLook.MINIMAL_ARC -> 52
            SpeedLook.RALLY_BAR -> 44
            else -> 40
        }
        val (x, y) = DashVisualStyle.speedPosition(state.clockSpot, boxW, boxH)
        val rect = RectF(x.toFloat(), y.toFloat(), (x + boxW).toFloat(), (y + boxH).toFloat())

        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = if (state.speedLook == SpeedLook.BOLD_CORNER) 26f else 22f
            typeface = if (state.speedLook == SpeedLook.RETRO_LCD) Typeface.MONOSPACE else Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.RIGHT
        }
        val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(215, 236, 231, 221)
            textSize = 9.5f
            typeface = if (state.speedLook == SpeedLook.RETRO_LCD) Typeface.MONOSPACE else Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.LEFT
        }
        when (state.speedLook) {
            SpeedLook.DIGITAL_PILL -> {
                canvas.drawRoundRect(rect, 18f, 18f, fillPaint(Color.argb(220, 12, 12, 14)))
                if (overspeed) canvas.drawRoundRect(rect, 18f, 18f, strokePaint(inkColor, 2f))
            }
            SpeedLook.BOLD_CORNER -> {
                canvas.drawRoundRect(rect, 10f, 10f, fillPaint(Color.argb(232, 12, 12, 14)))
                canvas.drawRect(rect.left, rect.bottom - 4f, rect.right, rect.bottom, fillPaint(inkColor))
            }
            SpeedLook.RALLY_BAR -> {
                canvas.drawRoundRect(rect, 8f, 8f, fillPaint(Color.argb(225, 16, 16, 18)))
                canvas.drawRoundRect(rect, 8f, 8f, strokePaint(inkColor, 1.5f))
                val frac = (rawKmh / 140f).coerceIn(0f, 1f)
                val barRect = RectF(rect.left + 8f, rect.bottom - 9f, rect.left + 8f + (boxW - 16f) * frac, rect.bottom - 5f)
                canvas.drawRoundRect(barRect, 2f, 2f, fillPaint(inkColor))
            }
            SpeedLook.MINIMAL_ARC -> {
                val arcRect = RectF(rect.left + 8f, rect.top + 4f, rect.right - 8f, rect.bottom + 14f)
                canvas.drawArc(arcRect, 180f, 180f, false, strokePaint(Color.argb(90, 255, 255, 255), 3.5f))
                val sweep = ((rawKmh / 140f).coerceIn(0f, 1f)) * 180f
                canvas.drawArc(arcRect, 180f, sweep, false, strokePaint(inkColor, 3.5f))
                numPaint.setShadowLayer(4f, 0f, 1f, Color.BLACK)
                unitPaint.setShadowLayer(3f, 0f, 1f, Color.BLACK)
            }
            SpeedLook.RETRO_LCD -> {
                canvas.drawRoundRect(rect, 4f, 4f, fillPaint(Color.argb(238, 18, 22, 15)))
                canvas.drawRoundRect(rect, 4f, 4f, strokePaint(inkColor, 1.5f))
            }
            SpeedLook.OFF -> return
        }
        val numText = if (state.speedKmh != null) "$value" else "--"
        val textY = when (state.speedLook) {
            SpeedLook.RALLY_BAR -> rect.top + 25f
            SpeedLook.MINIMAL_ARC -> rect.top + 34f
            else -> rect.centerY() - (numPaint.ascent() + numPaint.descent()) / 2f
        }
        val splitX = rect.centerX() + 14f
        canvas.drawText(numText, splitX, textY, numPaint)
        canvas.drawText(unit, splitX + 4f, textY, unitPaint)
    }

    /** Clean original geometric motorcycle silhouettes (zero external/copied assets). */
    private fun drawBikeSilhouette(canvas: Canvas, cx: Float, baseY: Float, openingStyle: DashOpeningStyle, accentArgb: Int) {
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentArgb
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val wheelR = 11f
        val rearX = cx - 28f
        val frontX = cx + 28f
        canvas.drawCircle(rearX, baseY, wheelR, stroke)
        canvas.drawCircle(frontX, baseY, wheelR, stroke)
        val frame = Path().apply {
            moveTo(rearX, baseY)
            lineTo(cx - 10f, baseY - 18f)
            lineTo(cx + 12f, baseY - 18f)
            lineTo(frontX, baseY)
            when (openingStyle) {
                DashOpeningStyle.HIMALAYAN_450 -> {
                    // Tall adventure windscreen & front beak
                    moveTo(cx + 12f, baseY - 18f)
                    lineTo(cx + 18f, baseY - 30f)
                    lineTo(cx + 26f, baseY - 24f)
                    moveTo(cx + 17f, baseY - 20f)
                    lineTo(cx + 34f, baseY - 16f)
                }
                DashOpeningStyle.GUERRILLA_450 -> {
                    // Compact roadster tank & round headlight
                    moveTo(cx - 12f, baseY - 18f)
                    lineTo(cx + 16f, baseY - 21f)
                    lineTo(cx + 24f, baseY - 16f)
                }
                DashOpeningStyle.BEAR_650 -> {
                    // Flat scrambler bench & upswept exhaust
                    moveTo(cx - 26f, baseY - 18f)
                    lineTo(cx + 16f, baseY - 20f)
                    moveTo(cx - 4f, baseY - 6f)
                    lineTo(cx - 24f, baseY - 11f)
                }
                DashOpeningStyle.TEXT_ONLY -> Unit
            }
        }
        canvas.drawPath(frame, stroke)
    }

    private fun fillPaint(colorArgb: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.FILL
    }

    private fun strokePaint(colorArgb: Int, width: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorArgb
        style = Paint.Style.STROKE
        strokeWidth = width
    }
}
