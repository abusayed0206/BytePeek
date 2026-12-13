package dev.abusayed.bytepeek

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Icon

object SpeedIcon {
    // Units are status-bar pixels of the 39 px icon slot. Measured on a Pixel 10a: the clock
    // is Google Sans Flex at about 37.5 px, weight 550, flat digits 27 px tall, baseline 31.85.
    private const val CLOCK_SIZE = 37.5f
    private const val CLOCK_WEIGHT = 550
    private const val BASELINE = 31.85f
    private const val UNIT_SIZE = 16.5f
    private const val SLOT = 38f
    private const val GAP = 1f
    private const val SUPERSAMPLE = 4

    private val flex by lazy { Typeface.create("google-sans-flex", Typeface.NORMAL) }
    // Each fontVariationSettings call builds a new native Typeface; create one Paint per width
    // step once (16 at most, usually 2-3) instead of up to 16 per render.
    private val paints = arrayOfNulls<Paint>(16)
    private fun paintFor(wdth: Int): Paint = paints[(wdth - 25) / 5] ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = flex
        fontVariationSettings = "'wght' $CLOCK_WEIGHT, 'wdth' $wdth"
        paints[(wdth - 25) / 5] = this
    }
    private val ink = Rect()
    private val unitInk = Rect()

    fun render(label: String): Icon {
        // Status-bar icons are alpha stencils, so ALPHA_8 is a quarter of ARGB_8888.
        val bitmap = Bitmap.createBitmap(39 * SUPERSAMPLE, 39 * SUPERSAMPLE, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bitmap)
        canvas.scale(SUPERSAMPLE.toFloat(), SUPERSAMPLE.toFloat())
        val number = label.dropLast(1)
        val unit = label.takeLast(1)
        // Keep the clock's height and glyphs; narrow the design only as far as needed to fit.
        var wdth = 100
        var width: Float
        var paint: Paint
        while (true) {
            paint = paintFor(wdth)
            paint.textSize = UNIT_SIZE
            paint.getTextBounds(unit, 0, 1, unitInk)
            paint.textSize = CLOCK_SIZE
            paint.getTextBounds(number, 0, number.length, ink)
            width = ink.width() + GAP + unitInk.width()
            if (width <= SLOT || wdth == 25) break
            wdth -= 5
        }
        // Three digits plus a unit can exceed the slot even at the narrowest design: compress digits only.
        val squeeze = if (width <= SLOT) 1f else (SLOT - GAP - unitInk.width()) / ink.width()
        val left = 0.5f + (SLOT - minOf(width, SLOT)) / 2f
        canvas.save()
        canvas.translate(left, BASELINE)
        canvas.scale(squeeze, 1f)
        canvas.drawText(number, -ink.left.toFloat(), 0f, paint)
        canvas.restore()
        paint.textSize = UNIT_SIZE
        canvas.drawText(unit, left + ink.width() * squeeze + GAP - unitInk.left, BASELINE, paint)
        return Icon.createWithBitmap(bitmap)
    }
}
