package io.github.abusayed0206.ratelet

import org.junit.Assert.assertEquals
import org.junit.Test

class TrafficSamplerTest {
    private val sampler = TrafficSampler()

    @Test fun startsAtZeroAndUsesActualElapsedTime() {
        sampler.sample(0, 100, 200)
        assertEquals(Reading(), sampler.reading)
        sampler.sample(1500, 1100, 203)
        assertEquals(Reading(666, 2, 1000, 3), sampler.reading)
        assertEquals(668L, sampler.reading.combined)
        sampler.sample(1750, 1101, 205)
        assertEquals(Reading(4, 8, 1001, 5), sampler.reading)
    }

    @Test fun idleReadingsStabilizeButSubByteRatesStillChangeTotals() {
        sampler.sample(0, 0, 0)
        sampler.sample(1000, 3, 5)
        sampler.sample(2000, 3, 5)
        val idle = Reading(0, 0, 3, 5)
        assertEquals(idle, sampler.reading)
        sampler.sample(3000, 3, 5)
        assertEquals(idle, sampler.reading)
        sampler.sample(5000, 4, 5)
        assertEquals(idle.copy(downloaded = 4), sampler.reading)
    }

    @Test fun pausePreservesPartialIntervalAndExcludesSleepTraffic() {
        sampler.sample(100, 10, 20)
        sampler.sample(600, 20, 40)
        sampler.pause()
        assertEquals(Reading(0, 0, 10, 20), sampler.reading)
        sampler.sample(9000, 900, 800)
        assertEquals(Reading(0, 0, 10, 20), sampler.reading)
        sampler.sample(10000, 905, 803)
        assertEquals(Reading(5, 3, 15, 23), sampler.reading)
    }

    @Test fun unsupportedAndResetCountersRecoverIndependently() {
        sampler.sample(0, -1, 40)
        sampler.sample(1000, 90, 50)
        assertEquals(Reading(0, 10, 0, 10), sampler.reading)
        sampler.sample(2000, 100, 2)
        assertEquals(Reading(10, 0, 10, 10), sampler.reading)
        sampler.sample(3000, Long.MIN_VALUE, 6)
        assertEquals(Reading(0, 4, 10, 14), sampler.reading)
        sampler.sample(4000, 900, 7)
        sampler.sample(5000, 902, 8)
        assertEquals(Reading(2, 1, 12, 16), sampler.reading)
    }

    @Test fun equalTimestampsCountBytesWithoutInventingSpeedAndRollbackRebases() {
        sampler.sample(100, 5, 5)
        sampler.sample(100, 9, 7)
        assertEquals(Reading(0, 0, 4, 2), sampler.reading)
        sampler.sample(10, 50, 50)
        assertEquals(Reading(0, 0, 4, 2), sampler.reading)
        sampler.sample(1010, 51, 52)
        assertEquals(Reading(1, 2, 5, 4), sampler.reading)
    }

    @Test fun largeDeltasScaleExactlyBeforeClamping() {
        sampler.sample(0, 0, 0)
        sampler.sample(2000, Long.MAX_VALUE, Long.MAX_VALUE)
        assertEquals(Long.MAX_VALUE / 2, sampler.reading.down)
        assertEquals(Long.MAX_VALUE - 1, sampler.reading.combined)
    }

    @Test fun ratesCombinedSpeedAndSessionTotalsSaturate() {
        val max = Long.MAX_VALUE
        sampler.sample(0, 0, 0)
        sampler.sample(1, max, max)
        assertEquals(Reading(max, max, max, max), sampler.reading)
        assertEquals(max, sampler.reading.combined)
        sampler.sample(2, 0, 0)
        sampler.sample(1002, 1, 2)
        assertEquals(Reading(1, 2, max, max), sampler.reading)
    }
}
