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

    fun render(label: String, clock: Boolean): Icon {
        // Supersample the 39 px layout to preserve fractional edges.
        val bitmap = Bitmap.createBitmap(156, 156, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(4f, 4f)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = face
            textSize = 128f
            fontFeatureSettings = if (clock) "pnum" else "tnum"
        }
        val suffix = label.last().isLetter()
        val number = if (suffix) label.dropLast(1) else label
        val bounds = Rect()
        paint.getTextBounds(number, 0, number.length, bounds)
        // Fit a complete run so the font controls kerning, decimal and digit shapes.
        // Reserve stable space for changing digits even when the current rate is 111.
        val template = number.map { if (it.isDigit()) '8' else it }.joinToString("")
        val reference = Rect()
        paint.getTextBounds(template, 0, template.length, reference)
        val layout = if (clock) IconLayout.clock(bounds.width(), bounds.height(), suffix) else IconLayout.fit(
            maxOf(reference.width(), bounds.width()),
            maxOf(reference.height(), bounds.height()), suffix
        )
        canvas.save()
        val centerY = if (clock) 18.1f else 18.5f
        canvas.translate(layout.centerX, centerY)
        canvas.scale(layout.scale, if (clock) layout.height / bounds.height() else layout.scale)
        canvas.drawText(number, -bounds.exactCenterX(), -bounds.exactCenterY(), paint)
        canvas.restore()
        if (suffix) {
            val unit = label.takeLast(1)
            paint.getTextBounds(unit, 0, 1, bounds)
            val scale = minOf(8.5f / bounds.width(), 12f / bounds.height())
            canvas.translate(34f, centerY + layout.height / 2f)
            canvas.scale(scale, scale)
            canvas.drawText(unit, -bounds.exactCenterX(), -bounds.bottom.toFloat(), paint)
        }
        return Icon.createWithBitmap(bitmap)
    }
}

