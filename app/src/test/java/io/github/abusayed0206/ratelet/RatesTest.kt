package io.github.abusayed0206.ratelet

import org.junit.Assert.assertEquals
import org.junit.Test

class RatesTest {
    private fun checkRate(rate: Long, compact: String, detail: String) {
        assertEquals("compact at $rate", compact, Rates.compact(rate))
        assertEquals("detail at $rate", detail, Rates.detail(rate))
    }

    @Test fun clampsNegativeSamplesAndPreservesBytes() {
        checkRate(Long.MIN_VALUE, "0B", "0 B/s")
        checkRate(0, "0B", "0 B/s")
        checkRate(1, "1B", "1 B/s")
        checkRate(999, "999B", "999 B/s")
    }

    @Test fun usesDecimalThresholds() {
        checkRate(1_000, "1K", "1.00 KB/s")
        checkRate(1_000_000, "1M", "1.00 MB/s")
        checkRate(1_000_000_000, "1G", "1.00 GB/s")
    }

    @Test fun truncatesCompactAndRoundsDetail() {
        checkRate(1_094, "1K", "1.09 KB/s")
        checkRate(1_495, "1.4K", "1.50 KB/s")
        checkRate(9_999, "9.9K", "10.00 KB/s")
        checkRate(10_900, "10K", "10.90 KB/s")
        checkRate(123_456_789, "123M", "123.46 MB/s")
        checkRate(2_500_000_000, "2.5G", "2.50 GB/s")
    }

    @Test fun promotesRoundedDetailAtUnitBoundaries() {
        checkRate(999_994, "999K", "999.99 KB/s")
        checkRate(999_995, "999K", "1.00 MB/s")
        checkRate(999_999_999, "999M", "1.00 GB/s")
    }

    @Test fun boundsIconWidthWithoutOverflowingDetail() {
        checkRate(999_999_999_999, "999G", "1000.00 GB/s")
        checkRate(1_000_000_000_000, "999+G", "1000.00 GB/s")
        checkRate(Long.MAX_VALUE, "999+G", "9223372036.85 GB/s")
    }
}
