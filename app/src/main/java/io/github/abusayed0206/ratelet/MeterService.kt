package io.github.abusayed0206.ratelet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.net.TrafficStats
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import android.text.format.DateUtils
import android.text.format.Formatter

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
    private var lastTime = 0L
    private var lastRx = 0L
    private var lastTx = 0L
    private var activeMillis = 0L
    private var downloaded = 0L
    private var uploaded = 0L
    private var iconText: String? = null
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
            val initial = notification(0, 0)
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
            // Start a fresh interval so sleep traffic never inflates the first rate.
            lastRx = TrafficStats.getTotalRxBytes()
            lastTx = TrafficStats.getTotalTxBytes()
            lastTime = SystemClock.elapsedRealtime()
            handler.postDelayed(tick, 1000L)
        } else {
            handler.removeCallbacks(tick)
            notifications.notify(ID, notification(0, 0))
        }
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!power.isInteractive) {
                syncScreen(false)
                return
            }
            val rx = TrafficStats.getTotalRxBytes()
            val tx = TrafficStats.getTotalTxBytes()
            val now = SystemClock.elapsedRealtime()
            val elapsed = (now - lastTime).coerceAtLeast(1L)
            val received = delta(rx, lastRx)
            val sent = delta(tx, lastTx)
            lastRx = rx
            lastTx = tx
            lastTime = now
            activeMillis += elapsed
            downloaded += received
            uploaded += sent
            notifications.notify(ID, notification(received * 1000 / elapsed, sent * 1000 / elapsed))
            handler.postDelayed(this, 1000L)
        }
    }

    private fun delta(current: Long, previous: Long): Long =
        if (previous >= 0 && current >= previous) current - previous else 0L

    private fun notification(down: Long, up: Long): Notification {
        val combined = down + up
        val compact = Rates.compact(combined)
        if (compact != iconText) {
            icon = SpeedIcon.render(combined)
            iconText = compact
        }
        val duration = DateUtils.formatElapsedTime(activeMillis / 1000)
        val received = Formatter.formatFileSize(this, downloaded)
        val sent = Formatter.formatFileSize(this, uploaded)
        val details = "Screen-on session · $duration\nDownloaded $received · Uploaded $sent"
        val builder = Notification.Builder(this, CHANNEL)
            .setSmallIcon(icon)
            .setContentTitle("↓ ${Rates.detail(down)}   ↑ ${Rates.detail(up)}")
            .setContentText("Screen-on session · $duration")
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

    override fun onDestroy() {
        handler.removeCallbacks(tick)
        if (running) unregisterReceiver(screenReceiver)
        stopForeground(STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    private companion object {
        const val CHANNEL = "network_speed"
        const val ID = 1
    }
}
