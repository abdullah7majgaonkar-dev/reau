package com.reau.app.video

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.core.graphics.createBitmap

/**
 * Renders an anti-aliased solid-black corner mask for the Royal Enfield Himalayan 450 Tripper Dash
 * so the Android Auto video appears as a clean semicircle matching the curved upper bezel instead
 * of a rectangular frame.
 */
object SemicircleMask {
    /** True when ([x], [y]) lies inside the semicircle dome (or the full-width bottom band). */
    fun isInside(x: Double, y: Double, width: Int, height: Int): Boolean {
        if (x !in 0.0..width.toDouble() || y !in 0.0..height.toDouble()) return false
        val cx = width / 2.0
        val cy = DashGlass.CENTER_Y.toDouble()
        val r = DashGlass.RADIUS.toDouble()
        val dx = x - cx
        val dy = y - cy
        return y >= cy || dx * dx + dy * dy <= r * r
    }

    /**
     * Builds an ARGB_8888 mask of [width]×[height]: transparent inside the semicircle glass and
     * opaque black strictly in the two upper corners outside the curved arc.
     */
    fun render(width: Int, height: Int): Bitmap {
        val bitmap = createBitmap(width, height)
        val canvas = Canvas(bitmap)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = DashGlass.CENTER_Y.toFloat()
        val r = DashGlass.RADIUS.toFloat()

        val path = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            // Outer rectangle covering the whole frame.
            addRect(0f, 0f, w, h, Path.Direction.CW)
            // Inner cutout: upper semicircle arc + full-width bottom band below cy.
            val arcBox = RectF(cx - r, cy - r, cx + r, cy + r)
            moveTo(0f, h)
            lineTo(0f, cy)
            arcTo(arcBox, 180f, 180f, false)
            lineTo(w, h)
            close()
        }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }
        canvas.drawPath(path, paint)
        return bitmap
    }
}
