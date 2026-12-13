package dev.abusayed.bytepeek

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.text.format.Formatter
import java.io.File

class MeterService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val notifications by lazy { getSystemService(NotificationManager::class.java)!! }
    private val power by lazy { getSystemService(PowerManager::class.java)!! }
    private val openApp by lazy {
        PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private var running = false
    private var sampling = false
    private val sampler = TrafficSampler()
    private var iconText: String? = null
    private var posted = 0L
    private lateinit var icon: Icon

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            syncScreen()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!meterEnabled()) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        if (!running) {
            val channel = NotificationChannel(
                CHANNEL, "Network speed", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }
            notifications.createNotificationChannel(channel)
            val initial = notification()
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(ID, initial, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(ID, initial)
            }
            // Both screen broadcasts are protected system actions.
            registerReceiver(screenReceiver, IntentFilter(Intent.ACTION_SCREEN_ON).apply {
                addAction(Intent.ACTION_SCREEN_OFF)
            })
            running = true
        }
        syncScreen()
        return START_STICKY
    }

    private fun syncScreen(interactive: Boolean = power.isInteractive) {
        if (sampling == interactive) return
        sampling = interactive
        if (sampling) {
            sample()
            handler.postDelayed(tick, 1000L)
        } else {
            handler.removeCallbacks(tick)
            val previous = sampler.reading
            // Include the partial screen-on interval in the totals.
            sample()
            sampler.pause()
            redrawIfChanged(previous)
        }
    }

    private fun sample() {
        val rx = TrafficStats.getTotalRxBytes()
        val tx = TrafficStats.getTotalTxBytes()
        sampler.sample(SystemClock.elapsedRealtime(), rx, tx)
        TrafficDisplay.update(sampler.reading, rx, tx)
    }

    // Post when the icon text changes; refresh the shade's rates and totals at most every 5 s.
    private fun redrawIfChanged(previous: Reading) {
        tune()
        val label = Rates.icon(fakeRate() ?: sampler.reading.combined)
        val due = SystemClock.elapsedRealtime() - posted >= 5000L && previous != sampler.reading
        if (label != iconText || due) notifications.notify(ID, notification())
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!power.isInteractive) {
                syncScreen(false)
                return
            }
            val previous = sampler.reading
            sample()
            redrawIfChanged(previous)
            handler.postDelayed(this, 1000L)
        }
    }

    private fun notification(): Notification {
        val reading = fakeRate()?.let { Reading(down = it) } ?: sampler.reading
        tune()
        val label = Rates.icon(reading.combined)
        if (label != iconText) {
            icon = SpeedIcon.render(label, resources.displayMetrics)
            iconText = label
        }
        posted = SystemClock.elapsedRealtime()
        val received = Formatter.formatFileSize(this, reading.downloaded)
        val sent = Formatter.formatFileSize(this, reading.uploaded)
        val details = "Screen-on session\nDownloaded $received · Uploaded $sent"
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(icon)
            .setContentTitle("↓ ${Rates.detail(reading.down)}   ↑ ${Rates.detail(reading.up)}")
            .setContentText("Screen-on session")
            .setStyle(Notification.BigTextStyle().bigText(details))
            .setContentIntent(openApp)
            .setCategory(Notification.CATEGORY_SERVICE)
            .setShowWhen(false)
            .setOnlyAlertOnce(true)
            .setOngoing(true)
        if (Build.VERSION.SDK_INT >= 31) {
            builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
        }
        return builder.build()
    }

    // Debuggable builds only: `run-as <pkg> sh -c 'echo 999 > files/fake_rate'` pins the
    // displayed rate so exact readings can be screenshot-tested over ADB.
    // TEMP calibration: files/tune = "<weight> <nudge>".
    private fun tune() {
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) return
        val parts = File(filesDir, "tune").takeIf { it.exists() }?.readText()?.trim()?.split(" ") ?: return
        val w = parts.getOrNull(0)?.toIntOrNull() ?: return
        val n = parts.getOrNull(1)?.toFloatOrNull() ?: 0f
        if (w != SpeedIcon.weight || n != SpeedIcon.nudge) {
            SpeedIcon.weight = w; SpeedIcon.nudge = n; SpeedIcon.reset(); iconText = null
        }
    }

    private fun fakeRate(): Long? =
        if (applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE == 0) null
        else File(filesDir, "fake_rate").takeIf { it.exists() }?.readText()?.trim()?.toLongOrNull()

    override fun onDestroy() {
        TrafficDisplay.clear()
        handler.removeCallbacks(tick)
        if (running) {
            running = false
            unregisterReceiver(screenReceiver)
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "network_speed"
        const val ID = 1
    }
}
