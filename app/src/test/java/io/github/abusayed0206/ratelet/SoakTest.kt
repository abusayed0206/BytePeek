package io.github.abusayed0206.ratelet

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SoakTest {
    @Test fun simulatedWeekOfBurstsPausesAndRadioCounterResets() {
        val rng = Random(87)
        val meter = TrafficSampler()
        var rx = 0L
        var tx = 0L
        var time = 0L
        var down = 0L
        var up = 0L
        meter.sample(time, rx, tx)
        repeat(604800) { i ->
            val gap = rng.nextLong(800, 1201)
            time += gap
            val inactive = i % 313 == 0
            val reset = i % 1019 == 0
            val r = if (i % 5 == 0) rng.nextLong(500_000_000) else 0L
            val t = rng.nextLong(8_000_000)
            if (inactive) meter.pause()
            rx = if (reset) 0L else rx + r
            tx += t
            meter.sample(time,rx,tx)
            if (!inactive) {
                if (!reset) down += r
                up += t
            }
            val expected = if (inactive) 0L else t*1000/gap + (if (reset) 0L else r*1000/gap)
            assertEquals(expected, meter.reading.combined)
            assertEquals(down, meter.reading.downloaded)
            assertEquals(up, meter.reading.uploaded)
            if (i % 50 == 0) assertTrue(Rates.compact(expected).length in 1..4)
        }
    }
}
