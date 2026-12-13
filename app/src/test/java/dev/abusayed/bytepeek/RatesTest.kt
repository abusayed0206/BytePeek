package dev.abusayed.bytepeek

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class RatesTest {
    @Test fun iconIsAWholeNumberWithAnAutomaticUnit() {
        for ((rate, text) in listOf(Long.MIN_VALUE to "0B", 0L to "0B", 1L to "1B", 10L to "10B",
                999L to "999B", 1_000L to "1K", 1_499L to "1K", 1_500L to "2K", 15_000L to "15K",
                999_499L to "999K", 999_500L to "1M", 362_000_000L to "362M", 999_500_000L to "1G",
                2_500_000_000L to "3G", Long.MAX_VALUE to "999G")) {
            assertEquals("icon at $rate", text, Rates.icon(rate))
        }
    }

    @Test fun iconNeverExceedsThreeDigits() {
        val random = Random(42)
        repeat(100_000) {
            val text = Rates.icon(random.nextLong(0, 5_000_000_000_000))
            assertTrue(text, Regex("[0-9]{1,3}[BKMG]").matches(text))
        }
    }

    private fun checkRate(rate: Long, detail: String) {
        assertEquals("detail at $rate", detail, Rates.detail(rate))
    }

    @Test fun clampsNegativeSamplesAndPreservesBytes() {
        checkRate(Long.MIN_VALUE, "0 B/s")
        checkRate(0, "0 B/s")
        checkRate(1, "1 B/s")
        checkRate(999, "999 B/s")
    }

    @Test fun usesDecimalThresholds() {
        checkRate(1_000, "1.00 KB/s")
        checkRate(1_000_000, "1.00 MB/s")
        checkRate(1_000_000_000, "1.00 GB/s")
    }

    @Test fun truncatesCompactAndRoundsDetail() {
        checkRate(1_094, "1.09 KB/s")
        checkRate(1_495, "1.50 KB/s")
        checkRate(9_999, "10.00 KB/s")
        checkRate(10_900, "10.90 KB/s")
        checkRate(123_456_789, "123.46 MB/s")
        checkRate(2_500_000_000, "2.50 GB/s")
    }

    @Test fun promotesRoundedDetailAtUnitBoundaries() {
        checkRate(999_994, "999.99 KB/s")
        checkRate(999_995, "1.00 MB/s")
        checkRate(999_999_999, "1.00 GB/s")
    }

    @Test fun boundsIconWidthWithoutOverflowingDetail() {
        checkRate(999_999_999_999, "1000.00 GB/s")
        checkRate(1_000_000_000_000, "1000.00 GB/s")
        checkRate(Long.MAX_VALUE, "9223372036.85 GB/s")
    }
}
