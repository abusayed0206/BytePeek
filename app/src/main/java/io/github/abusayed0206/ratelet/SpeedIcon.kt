package io.github.abusayed0206.ratelet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Icon

object SpeedIcon {
    private val face by lazy {
        val base = Typeface.create("google-sans", Typeface.NORMAL)
        if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(base, 600, false)
        else Typeface.create(base, Typeface.BOLD)
    }

    fun render(label: String): Icon {
        // Supersample the 39 px layout to preserve fractional edges.
        val bitmap = Bitmap.createBitmap(156, 156, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(4f, 4f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = face
            textSize = 128f
        }
        val glyphs = List(label.length) { i ->
            Rect().also { paint.getTextBounds(label, i, i + 1, it) }
        }
        // Reserve a visible gap even when squeezing three digits and a plus.
        val suffix = label.last().isLetter()
        val digits = if (suffix) glyphs.dropLast(1) else glyphs
        val gaps = 1.3f * (digits.size - 1)
        val width = digits.sumOf { it.width() }
        val top = glyphs.minOf { it.top }
        val bottom = glyphs.maxOf { it.bottom }
        // Pixel 10a SystemUI downsamples the ink by about one pixel.
        // Keep the baseline while extending the top to match the clock.
        val sy = 29f / (bottom - top)
        val right = if (suffix) 28f else 38f
        val sx = minOf(sy, (right - 5f - gaps) / width)
        var left = right - width * sx - gaps
        val baseline = 18.5f - (top + bottom) * sy / 2
        digits.forEachIndexed { i, bounds ->
            canvas.save()
            canvas.translate(left - bounds.left * sx, baseline)
            canvas.scale(sx, sy)
            canvas.drawText(label, i, i + 1, 0f, 0f, paint)
            canvas.restore()
            left += bounds.width() * sx + 1.3f
        }
        if (suffix) {
            val b = glyphs.last()
            val ux = 9f / b.width()
            val uy = 14f / b.height()
            canvas.translate(29.5f - b.left * ux, 33f - b.bottom * uy)
            canvas.scale(ux, uy)
            canvas.drawText(label.takeLast(1), 0f, 0f, paint)
        }
        return Icon.createWithBitmap(bitmap)
    }
}
