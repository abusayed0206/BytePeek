package io.github.abusayed0206.ratelet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

internal fun Context.meterEnabled(): Boolean =
    getSharedPreferences("ratelet", Context.MODE_PRIVATE).getBoolean("enabled", false)

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED || !context.meterEnabled()) return
        try {
            context.startForegroundService(Intent(context, MeterService::class.java))
        } catch (error: IllegalStateException) {
            Log.w("BytePeek", "System restricted startup at boot", error)
        } catch (error: SecurityException) {
            Log.w("BytePeek", "Permission denied at boot", error)
        }
    }
}
