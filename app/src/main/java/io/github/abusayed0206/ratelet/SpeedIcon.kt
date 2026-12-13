package io.github.abusayed0206.ratelet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Icon

object SpeedIcon {
    fun render(label: String): Icon {
        // Supersample the 39 px layout to preserve fractional edges.
        val bitmap = Bitmap.createBitmap(156, 156, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(4f, 4f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textSize = 128f
        }
        val glyphs = List(label.length) { i ->
            Rect().also { paint.getTextBounds(label, i, i + 1, it) }
        }
        // Reserve a visible gap even when squeezing three digits and a plus.
        val gaps = 1.5f * (glyphs.size - 1)
        val width = glyphs.sumOf { it.width() }
        val top = glyphs.minOf { it.top }
        val bottom = glyphs.maxOf { it.bottom }
        // Pixel 10a SystemUI downsamples the ink by about one pixel.
        // Keep the baseline while extending the top to match the clock.
        val sy = 29f / (bottom - top)
        val sx = minOf(sy, (37f - gaps) / width)
        var left = (39f - width * sx - gaps) / 2
        val baseline = 18.5f - (top + bottom) * sy / 2
        glyphs.forEachIndexed { i, bounds ->
            canvas.save()
            canvas.translate(left - bounds.left * sx, baseline)
            canvas.scale(sx, sy)
            canvas.drawText(label, i, i + 1, 0f, 0f, paint)
            canvas.restore()
            left += bounds.width() * sx + 1.5f
        }
        return Icon.createWithBitmap(bitmap)
    }
}
