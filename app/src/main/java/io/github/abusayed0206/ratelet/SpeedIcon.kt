package io.github.abusayed0206.ratelet

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Icon

object SpeedIcon {
    fun render(combinedBytesPerSecond: Long): Icon {
        val label = Rates.compact(combinedBytesPerSecond)
        // Supersample the 39 px layout so fractional glyph edges survive downscaling.
        val bitmap = Bitmap.createBitmap(156, 156, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.DEFAULT_BOLD
            textSize = 128f
        }
        val bounds = Rect()

        fun drawRow(text: String, top: Float, height: Float, maxWidth: Float) {
            // Fit visible ink, independent of font bearings and baseline metrics.
            paint.getTextBounds(text, 0, text.length, bounds)
            val sy = height / bounds.height()
            val sx = minOf(sy, maxWidth / bounds.width())
            canvas.save()
            canvas.translate(78f - bounds.exactCenterX() * sx, top - bounds.top * sy)
            canvas.scale(sx, sy)
            canvas.drawText(text, 0f, 0f, paint)
            canvas.restore()
        }

        drawRow(label.dropLast(1), 4f, 92f, 148f)
        drawRow("${label.last()}/s", 104f, 48f, 140f)
        return Icon.createWithBitmap(bitmap)
    }
}
