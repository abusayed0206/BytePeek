package dev.abusayed.bytepeek

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.util.DisplayMetrics
import android.util.TypedValue
import kotlin.math.roundToInt

object SpeedIcon {
    // SystemUI's status-bar clock (Android 16, Pixel): TextAppearance.StatusBar.Default uses the
    // "variable-label-large-emphasized" family (Google Sans Flex wght 600, wdth 100, ROND 100,
    // opsz 14) at status_bar_clock_size 14sp. Notification icons are status_bar_icon_drawing_size 15dp.
    private const val CLOCK_FAMILY = "variable-label-large-emphasized"
    private const val CLOCK_AXES = "'GRAD' 0, 'ROND' 100, 'opsz' 14"
    // The clock asks for wght 600, but our 4x bitmap downscale renders strokes heavier than the
    // clock's direct text. 515 and a 1 px drop match the clock's ink and rows (Pixel 10a sweep).
    private const val WEIGHT = 515
    private const val NUDGE = 1f
    private const val CLOCK_SP = 14f
    private const val SLOT_DP = 15f
    private const val UNIT_RATIO = 0.44f
    // Vertical centre of the clock's flat digits within the slot, measured on a Pixel 10a.
    private const val CENTER = 18.1f / 39f

    private val clock by lazy { Typeface.create(CLOCK_FAMILY, Typeface.NORMAL) }
    // Each fontVariationSettings call builds a native Typeface, so create one Paint per width step
    // (16 at most, usually 1-3). wdth 100 is the clock's family untouched.
    private val paints = arrayOfNulls<Paint>(16)
    private fun paintFor(wdth: Int): Paint = paints[(wdth - 25) / 5] ?: Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        typeface = clock
        fontVariationSettings = "$CLOCK_AXES, 'wght' $WEIGHT, 'wdth' $wdth"
        paints[(wdth - 25) / 5] = this
    }
    private val ink = Rect()
    private val unitInk = Rect()
    private val flat = Rect()

    fun render(label: String, metrics: DisplayMetrics): Icon {
        // Canvas units are real status-bar pixels. SystemUI shows a slot-sized bitmap at about 70%,
        // but a 4x bitmap at full slot size (measured), so supersample. ALPHA_8: icons are alpha stencils.
        val side = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, SLOT_DP, metrics).roundToInt()
        val size = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, CLOCK_SP, metrics)
        val bitmap = Bitmap.createBitmap(side * 4, side * 4, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bitmap)
        canvas.scale(4f, 4f)
        val number = label.dropLast(1)
        val unit = label.takeLast(1)
        val room = side - 1f
        val gap = side / 39f
        // Keep the clock's height and glyphs; narrow the design only as far as needed to fit.
        var wdth = 100
        var width: Float
        var paint: Paint
        while (true) {
            paint = paintFor(wdth)
            paint.textSize = size * UNIT_RATIO
            paint.getTextBounds(unit, 0, 1, unitInk)
            paint.textSize = size
            paint.getTextBounds(number, 0, number.length, ink)
            width = ink.width() + gap + unitInk.width()
            if (width <= room || wdth == 25) break
            wdth -= 5
        }
        paint.getTextBounds("1", 0, 1, flat)
        val baseline = side * CENTER - flat.top / 2f - flat.bottom / 2f + NUDGE
        // Three digits plus a unit can exceed the slot even at the narrowest design: compress digits only.
        val squeeze = if (width <= room) 1f else (room - gap - unitInk.width()) / ink.width()
        val left = 0.5f + (room - minOf(width, room)) / 2f
        canvas.save()
        canvas.translate(left, baseline)
        canvas.scale(squeeze, 1f)
        canvas.drawText(number, -ink.left.toFloat(), 0f, paint)
        canvas.restore()
        paint.textSize = size * UNIT_RATIO
        canvas.drawText(unit, left + ink.width() * squeeze + gap - unitInk.left, baseline, paint)
        return Icon.createWithBitmap(bitmap)
    }
}
