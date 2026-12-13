package io.github.abusayed0206.ratelet

import android.net.TrafficStats

// Service and activity callbacks run on the main thread. Share one sample loop.
internal object TrafficDisplay {
    var observer: ((Reading?, Long, Long) -> Unit)? = null
    var last: Reading? = null
        private set
    fun update(value: Reading, rx: Long, tx: Long) {
        if (last == value) return
        last = value
        observer?.invoke(value, rx, tx)
    }
    fun clear() {
        last = null
        observer?.invoke(null, TrafficStats.getTotalRxBytes(), TrafficStats.getTotalTxBytes())
    }
}
