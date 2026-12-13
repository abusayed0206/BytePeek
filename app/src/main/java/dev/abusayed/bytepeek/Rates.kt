package dev.abusayed.bytepeek

object Rates {
    // Whole number with automatic unit, always 1-3 digits. Rounds to nearest and
    // promotes when rounding reaches 1000 so 999.6 KB/s reads 1M, not 1000K.
    fun icon(rate: Long): String {
        val bytes = rate.coerceAtLeast(0)
        var index = 0
        while (index < scales.lastIndex && rounded(bytes, scales[index]) >= 1000) index++
        return "${rounded(bytes, scales[index]).coerceAtMost(999)}${UNITS[index]}"
    }

    private fun rounded(bytes: Long, scale: Long) = bytes / scale + if (bytes % scale * 2 >= scale) 1 else 0

    private val scales = longArrayOf(1, 1_000, 1_000_000, 1_000_000_000)
    private const val UNITS = "BKMG"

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
