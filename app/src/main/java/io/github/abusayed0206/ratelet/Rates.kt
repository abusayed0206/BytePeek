package io.github.abusayed0206.ratelet

object Rates {
    private val scales = longArrayOf(1, 1_000, 1_000_000, 1_000_000_000)
    private const val UNITS = "BKMG"

    // Use three characters for the number, plus an overflow marker if needed.
    fun compact(bytesPerSecond: Long): String {
        val rate = bytesPerSecond.coerceAtLeast(0)
        val index = scales.indexOfLast { rate >= it }.coerceAtLeast(0)
        val scale = scales[index]
        val whole = rate / scale
        val number = when {
            whole > 999 -> "999+"
            index > 0 && whole < 10 -> {
                val tenth = rate % scale * 10 / scale
                if (tenth == 0L) whole.toString() else "$whole.$tenth"
            }
            else -> whole.toString()
        }
        return number + UNITS[index]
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
