package io.github.abusayed0206.ratelet

import org.junit.Assert.assertEquals
import org.junit.Test
import java.math.RoundingMode
import kotlin.random.Random

class RatesTest {
    @Test fun clockSizePromotesAndRoundsWithoutAThirdDigit() {
        assertEquals("0B", Rates.clockIcon(0, "auto", true))
        assertEquals("99", Rates.clockIcon(99, "auto", true))
        assertEquals(".1K", Rates.clockIcon(100, "auto", true))
        assertEquals(".4K", Rates.clockIcon(362, "auto", true))
        assertEquals("1K", Rates.clockIcon(999, "auto", true))
        assertEquals("7K", Rates.clockIcon(6800, "auto", true))
        assertEquals("10", Rates.clockIcon(9500, "auto", true))
        assertEquals(".4M", Rates.clockIcon(362000, "auto", true))
        assertEquals(".4", Rates.clockIcon(362000, "auto", false))
        assertEquals("99", Rates.clockIcon(Long.MAX_VALUE, "b", true))
    }
    @Test fun shortUnitsFollowTheSelectedScale() {
        assertEquals("999B", Rates.icon(999, "auto", true))
        assertEquals("1K", Rates.icon(1000, "auto", true))
        assertEquals("1.2M", Rates.icon(1_200_000, "auto", true))
        assertEquals("1G", Rates.icon(1_000_000_000, "auto", true))
        assertEquals("1.2", Rates.icon(1_200_000, "auto", false))
        assertEquals("999+", Rates.icon(1_200_000, "k", true))
        assertEquals("0.5M", Rates.icon(500_000, "m", true))
    }
    private fun checkRate(rate: Long, compact: String, detail: String) {
        assertEquals("compact at $rate", compact, Rates.compact(rate))
        assertEquals("detail at $rate", detail, Rates.detail(rate))
    }

    @Test fun clampsNegativeSamplesAndPreservesBytes() {
        checkRate(Long.MIN_VALUE, "0", "0 B/s")
        checkRate(0, "0", "0 B/s")
        checkRate(1, "1", "1 B/s")
        checkRate(999, "999", "999 B/s")
    }

    @Test fun usesDecimalThresholds() {
        checkRate(1_000, "1", "1.00 KB/s")
        checkRate(1_000_000, "1", "1.00 MB/s")
        checkRate(1_000_000_000, "1", "1.00 GB/s")
    }

    @Test fun truncatesCompactAndRoundsDetail() {
        checkRate(1_094, "1", "1.09 KB/s")
        checkRate(1_495, "1.4", "1.50 KB/s")
        checkRate(9_999, "9.9", "10.00 KB/s")
        checkRate(10_900, "10", "10.90 KB/s")
        checkRate(123_456_789, "123", "123.46 MB/s")
        checkRate(2_500_000_000, "2.5", "2.50 GB/s")
    }

    @Test fun promotesRoundedDetailAtUnitBoundaries() {
        checkRate(999_994, "999", "999.99 KB/s")
        checkRate(999_995, "999", "1.00 MB/s")
        checkRate(999_999_999, "999", "1.00 GB/s")
    }

    @Test fun boundsIconWidthWithoutOverflowingDetail() {
        checkRate(999_999_999_999, "999", "1000.00 GB/s")
        checkRate(1_000_000_000_000, "999+", "1000.00 GB/s")
        checkRate(Long.MAX_VALUE, "999+", "9223372036.85 GB/s")
    }

    @Test fun fixedUnitsStaySelectedAcrossThresholds() {
        assertEquals("999+", Rates.compact(1_234_567, "b"))
        assertEquals("999+", Rates.compact(1_234_567, "k"))
        assertEquals("1.2", Rates.compact(1_234_567, "m"))
        assertEquals("0", Rates.compact(1_234_567, "g"))
        assertEquals("0", Rates.compact(99, "k"))
        assertEquals("0.1", Rates.compact(100, "k"))
        assertEquals("0.9", Rates.compact(999, "k"))
        assertEquals("1.2", Rates.compact(1_234_567, "unknown"))
    }

    private val scales = longArrayOf(1, 1_000, 1_000_000, 1_000_000_000)
    private val units = listOf("b", "k", "m", "g")

    @Test fun saturatesAtOneThousandInEachFixedUnit() {
        units.forEachIndexed { index, unit ->
            val limit = 1_000L * scales[index]
            assertEquals("0", Rates.compact(Long.MIN_VALUE, unit))
            assertEquals("999", Rates.compact(limit - 1, unit))
            assertEquals("999+", Rates.compact(limit, unit))
            assertEquals("999+", Rates.compact(Long.MAX_VALUE, unit))
        }
    }

    @Test fun randomizedSamplesNearDecimalBoundaries() {
        val random = Random(42)
        for (scale in scales) {
            repeat(100) {
                val boundary = when (it % 4) {
                    0 -> random.nextLong(101) * scale / 10
                    1 -> random.nextLong(1_001) * scale
                    2 -> 1_000 * scale
                    else -> random.nextLong(1_001 * scale)
                }
                for (rate in boundary - 1..boundary + 1) {
                    val bytes = rate.coerceAtLeast(0)
                    val autoIndex = ((bytes.toString().length - 1) / 3).coerceAtMost(3)
                    for ((index, unit) in (units + "auto").withIndex()) {
                        val exponent = if (unit == "auto") autoIndex else index
                        val value = bytes.toBigDecimal().movePointLeft(3 * exponent)
                        val expected = when {
                            value >= 1000.toBigDecimal() -> "999+"
                            value >= 10.toBigDecimal() -> value.toLong().toString()
                            else -> value.setScale(1, RoundingMode.DOWN)
                                .stripTrailingZeros().toPlainString()
                        }
                        assertEquals("$rate in $unit", expected, Rates.compact(rate, unit))
                    }
                }
            }
        }
    }
}
