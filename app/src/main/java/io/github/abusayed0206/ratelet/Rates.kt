package io.github.abusayed0206.ratelet

object Rates {
    // At clock height the Pixel slot holds two digits, or a digit with a
    // leading decimal point and a small unit. Promote before reaching 100.
    fun clockIcon(rate: Long, unit: String, suffix: Boolean): String {
        val bytes = rate.coerceAtLeast(0)
        val fixed = "bkmg".indexOf(unit).takeIf { unit.length == 1 && it >= 0 }
        var index = fixed ?: scales.indexOfLast { bytes >= it }.coerceAtLeast(0)
        if (fixed == null && index < scales.lastIndex && bytes >= scales[index] * 100) index++
        val scale = scales[index]
        val number = when {
            bytes == 0L -> "0"
            bytes >= scale * 99 -> "99"
            bytes < scale -> {
                val tenths = (bytes * 10 + scale / 2) / scale
                when (tenths) {
                    0L -> "0"
                    10L -> "1"
                    else -> ".$tenths"
                }
            }
            else -> ((bytes + scale / 2) / scale).toString()
        }
        return if (suffix && (number.length == 1 || number.startsWith('.'))) number + UNITS[index] else number
    }

    fun icon(rate: Long, unit: String, suffix: Boolean): String {
        val number = compact(rate, unit)
        if (!suffix || number.endsWith("+")) return number
        val index = "bkmg".indexOf(unit).takeIf { unit.length == 1 && it >= 0 }
            ?: scales.indexOfLast { rate >= it }.coerceAtLeast(0)
        return number + UNITS[index]
    }

    private val scales = longArrayOf(1, 1_000, 1_000_000, 1_000_000_000)
    private const val UNITS = "BKMG"

    fun compact(rate: Long, unit: String = "auto"): String {
        val bytes = rate.coerceAtLeast(0)
        val index = when (unit) {
            "b" -> 0
            "k" -> 1
            "m" -> 2
            "g" -> 3
            else -> scales.indexOfLast { bytes >= it }.coerceAtLeast(0)
        }
        val scale = scales[index]
        val whole = bytes / scale
        if (whole > 999) return "999+"
        if (whole >= 10) return whole.toString()
        val tenth = bytes % scale * 10 / scale
        return if (tenth == 0L) whole.toString() else "$whole.$tenth"
    }

    fun detail(bytesPerSecond: Long): String {
        val rate = bytesPerSecond.coerceAtLeast(0)
        if (rate < 1_000) return "$rate B/s"
        var index = scales.indexOfLast { rate >= it }
        val scale = scales[index]
        // Round the remainder separately to avoid overflow on large counters.
        var hundredths = rate / scale * 100 + (rate % scale * 100 + scale / 2) / scale
        if (hundredths == 100_000L && index < scales.lastIndex) {
            index++
            hundredths = 100
        }
        val fraction = (hundredths % 100).toString().padStart(2, '0')
        return "${hundredths / 100}.$fraction ${UNITS[index]}B/s"
    }
}
