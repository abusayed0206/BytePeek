package io.github.abusayed0206.ratelet

import java.math.BigInteger

private fun addClamped(a: Long, b: Long): Long =
    if (b > Long.MAX_VALUE - a) Long.MAX_VALUE else a + b

internal data class Reading(
    val down: Long = 0,
    val up: Long = 0,
    val downloaded: Long = 0,
    val uploaded: Long = 0
) {
    val combined: Long get() = addClamped(down, up)
}

internal class TrafficSampler {
    var reading = Reading()
        private set

    private var lastTime = -1L
    private var lastRx = -1L
    private var lastTx = -1L

    // The first sample after a pause establishes a new baseline.
    fun pause() {
        lastTime = -1L
        reading = reading.copy(down = 0, up = 0)
    }

    fun sample(nowMillis: Long, rx: Long, tx: Long) {
        if (lastTime < 0 || nowMillis < lastTime) {
            pause()
        } else {
            val received = delta(rx, lastRx)
            val sent = delta(tx, lastTx)
            val elapsed = nowMillis - lastTime
            reading = Reading(
                rate(received, elapsed), rate(sent, elapsed),
                addClamped(reading.downloaded, received),
                addClamped(reading.uploaded, sent)
            )
        }
        lastTime = nowMillis
        lastRx = rx
        lastTx = tx
    }

    private fun delta(current: Long, previous: Long): Long =
        if (previous >= 0 && current >= previous) current - previous else 0L

    private fun rate(bytes: Long, millis: Long): Long {
        if (millis == 0L) return 0L
        if (bytes <= Long.MAX_VALUE / 1000) return bytes * 1000 / millis
        return (BigInteger.valueOf(bytes) * BigInteger.valueOf(1000) / BigInteger.valueOf(millis))
            .min(BigInteger.valueOf(Long.MAX_VALUE)).toLong()
    }
}
