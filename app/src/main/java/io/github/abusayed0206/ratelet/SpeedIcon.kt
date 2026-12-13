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
    // Variable font with a width axis; lets three digits stay at clock height in real condensed shapes.
    private val flex by lazy { Typeface.create("google-sans-flex", Typeface.NORMAL) }

    fun render(label: String, clock: Boolean): Icon {
        // Supersample the 39 px layout to preserve fractional edges.
        val bitmap = Bitmap.createBitmap(156, 156, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(4f, 4f)
        if (clock) drawClock(canvas, label) else drawFit(canvas, label)
        return Icon.createWithBitmap(bitmap)
    }

    private fun paint(typeface: Typeface) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        this.typeface = typeface
        textSize = 128f
    }

    private fun drawClock(canvas: Canvas, label: String) {
        val paint = paint(flex).apply { fontFeatureSettings = "pnum" }
        val unit = label.last().takeIf { it.isLetter() }?.toString()
        val number = if (unit != null) label.dropLast(1) else label
        val ref = Rect().also { paint.getTextBounds("8", 0, 1, it) }
        // Clock digits on the Pixel 10a measure 27-28 px tall; the centre matches the clock row.
        val s = CLOCK_INK / ref.height()
        val baseline = 18.1f - ref.exactCenterY() * s
        val ink = Rect()
        val unitInk = Rect()
        // Widest design that fits wins: 1-2 digits look like the clock, 3 digits narrow.
        // The unit is dropped before the number is ever compressed.
        for (withUnit in if (unit != null) listOf(true, false) else listOf(false)) {
            for (wdth in 100 downTo 25 step 5) {
                paint.fontVariationSettings = "'wdth' $wdth, 'wght' 600"
                paint.getTextBounds(number, 0, number.length, ink)
                var unitScale = 0f
                var width = ink.width() * s
                if (withUnit) {
                    paint.getTextBounds(unit!!, 0, 1, unitInk)
                    unitScale = minOf(8.5f / unitInk.width(), 12f / unitInk.height())
                    width += 1f + unitInk.width() * unitScale
                }
                if (width <= SLOT || wdth == 25 && !withUnit) {
                    val squeeze = minOf(1f, SLOT / width) // only past wdth 25 on the widest runs
                    val left = 0.5f + (SLOT - width * squeeze) / 2f
                    canvas.save()
                    canvas.translate(left, baseline)
                    canvas.scale(s * squeeze, s)
                    canvas.drawText(number, -ink.left.toFloat(), 0f, paint)
                    canvas.restore()
                    if (withUnit) {
                        canvas.translate(left + ink.width() * s + 1f, baseline)
                        canvas.scale(unitScale, unitScale)
                        canvas.drawText(unit!!, -unitInk.left.toFloat(), -unitInk.bottom.toFloat(), paint)
                    }
                    return
                }
            }
        }
    }

    private fun drawFit(canvas: Canvas, label: String) {
        val paint = paint(face).apply { fontFeatureSettings = "tnum" }
        val suffix = label.last().isLetter()
        val number = if (suffix) label.dropLast(1) else label
        val bounds = Rect()
        paint.getTextBounds(number, 0, number.length, bounds)
        // Reserve stable space for changing digits even when the current rate is 111.
        val template = number.map { if (it.isDigit()) '8' else it }.joinToString("")
        val reference = Rect()
        paint.getTextBounds(template, 0, template.length, reference)
        val layout = IconLayout.fit(
            maxOf(reference.width(), bounds.width()),
            maxOf(reference.height(), bounds.height()), suffix
        )
        val centerY = 18.5f
        canvas.save()
        canvas.translate(layout.centerX, centerY)
        canvas.scale(layout.scale, layout.scale)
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
    }

    private const val CLOCK_INK = 27.5f
    private const val SLOT = 38f
}
