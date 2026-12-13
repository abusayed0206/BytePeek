package io.github.abusayed0206.ratelet

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.NotificationManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.net.TrafficStats
import android.text.format.Formatter
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("ratelet", MODE_PRIVATE) }
    private lateinit var meter: Switch
    private lateinit var status: TextView
    private lateinit var down: TextView
    private lateinit var up: TextView
    private lateinit var totals: TextView
    private val display: (Reading?, Long, Long) -> Unit = { reading, rx, tx ->
        fun size(bytes: Long) = if (bytes < 0) "—" else Formatter.formatShortFileSize(this, bytes)
        down.text = reading?.let { Rates.detail(it.down) } ?: "—"
        up.text = reading?.let { Rates.detail(it.up) } ?: "—"
        totals.text = "Since reboot   ↓ ${size(rx)}    ↑ ${size(tx)}"
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).roundToInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        val dark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        if (dark) setTheme(android.R.style.Theme_Material_NoActionBar)
        super.onCreate(savedInstanceState)
        fun tone(light: String, night: String) = Color.parseColor(if (dark) night else light)
        val paper = tone("#F7FAF9", "#101817")
        val ink = tone("#132B28", "#EFFAF6")
        val muted = tone("#49635E", "#A9C3BD")
        val accent = tone("#006854", "#79F5C9")

        val page = object : LinearLayout(this@MainActivity) {
            override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
                val width = minOf(View.MeasureSpec.getSize(widthMeasureSpec), dp(560))
                super.onMeasure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY), heightMeasureSpec)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(22), dp(24), dp(32))
        }
        fun label(copy: String, size: Int, top: Int, bold: Boolean = false) =
            TextView(this).apply {
                text = copy
                textSize = size.toFloat()
                setTextColor(if (bold) ink else muted)
                if (bold) setTypeface(typeface, Typeface.BOLD)
                setLineSpacing(0f, 1.15f)
                setPadding(0, dp(top), 0, 0)
                page.addView(this)
            }

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        page.addView(header)
        header.addView(ImageView(this).apply {
            setImageResource(R.drawable.ic_launcher)
        }, dp(40), dp(40))
        header.addView(TextView(this).apply {
            text = "BytePeek"
            setPadding(dp(12),0,0,0)
            textSize = 29f
            setTextColor(ink)
            setTypeface(typeface, Typeface.BOLD)
        })
        val speeds = LinearLayout(this)
        page.addView(speeds, LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(26) })
        fun column(title: String): TextView {
            val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            speeds.addView(box, LinearLayout.LayoutParams(0,-2,1f))
            box.addView(TextView(this).apply {
                text = title
                setTextColor(muted)
                textSize = 15f
            })
            return TextView(this).apply {
                setTextColor(accent)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0,dp(4),0,0)
                maxLines = 1
                setAutoSizeTextTypeUniformWithConfiguration(12,23,1,android.util.TypedValue.COMPLEX_UNIT_SP)
                box.addView(this, LinearLayout.LayoutParams(-1, dp(40)))
            }
        }
        down = column("↓ Download")
        up = column("↑ Upload")
        totals = label("", 15, 8)

        meter = Switch(this).apply {
            text = "Speed meter"
            textSize = 19f
            setTextColor(ink)
            setTypeface(typeface, Typeface.BOLD)
            switchPadding = dp(12)
            setPadding(dp(20), dp(18), dp(20), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(20).toFloat()
                setColor(tone("#DCF3EB", "#193B34"))
            }
            setOnClickListener {
                when {
                    !isChecked -> setMeter(false)
                    Build.VERSION.SDK_INT >= 33 &&
                        checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED -> {
                        isChecked = false
                        requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
                    }
                    canNotify() -> setMeter(true)
                    else -> {
                        isChecked = false
                        openSettings()
                    }
                }
            }
        }
        page.addView(meter, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(30) })
        status = label("", 15, 12)
        val units = linkedMapOf(
            "auto" to "Automatic",
            "b" to "Bytes/s",
            "k" to "Kilobytes/s",
            "m" to "Megabytes/s",
            "g" to "Gigabytes/s"
        )
        val choices = units.values.toTypedArray()
        var selected = units.keys.indexOf(prefs.getString("unit", "auto") ?: "auto").coerceAtLeast(0)
        page.addView(Button(this).apply {
            text = "Icon unit · ${choices[selected]}"
            isAllCaps = false
            textSize = 17f
            setTextColor(accent)
            minimumHeight = dp(52)
            background = GradientDrawable().apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), accent)
            }
            setOnClickListener {
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Icon unit")
                    .setSingleChoiceItems(choices, selected) { dialog, index ->
                        selected = index
                        prefs.edit().putString("unit", units.keys.elementAt(index)).apply()
                        text = "Icon unit · ${choices[index]}"
                        dialog.dismiss()
                    }
                    .setNegativeButton(android.R.string.cancel, null)
                    .show()
            }
        }, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(24) })
        page.addView(Switch(this).apply {
            text = "Show short unit"
            textSize = 17f
            setTextColor(ink)
            minimumHeight = dp(52)
            isChecked = prefs.getBoolean("suffix", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("suffix", checked).apply() }
        }, LinearLayout.LayoutParams(-1,-2).apply { topMargin = dp(12) })
        page.addView(Switch(this).apply {
            text = "Clock size"
            textSize = 17f
            setTextColor(ink)
            minimumHeight = dp(52)
            isChecked = prefs.getBoolean("clock", true)
            setOnCheckedChangeListener { _, checked -> prefs.edit().putBoolean("clock", checked).apply() }
        }, LinearLayout.LayoutParams(-1,-2))
        label("Clock size rounds the combined rate. Automatic shows 400 B/s as .4K. Two digits hide the unit. Fixed units stop at 99. Turn off Clock size for more precision.", 15, 4)
        page.addView(Button(this, null, android.R.attr.borderlessButtonStyle).apply {
            text = "Notification settings"
            isAllCaps = false
            setTextColor(accent)
            setOnClickListener { openSettings() }
        }, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(24) })

        setContentView(ScrollView(this).apply {
            setBackgroundColor(paper)
            fitsSystemWindows = true
            addView(page, android.widget.FrameLayout.LayoutParams(
                -1, -2, Gravity.CENTER_HORIZONTAL
            ))
        })
        if (Build.VERSION.SDK_INT >= 30) {
            val lightBars = android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            window.insetsController?.setSystemBarsAppearance(if (dark) 0 else lightBars, lightBars)
        }
    }

    private fun canNotify() = getSystemService(NotificationManager::class.java)?.areNotificationsEnabled() == true

    private fun setMeter(enabled: Boolean) {
        prefs.edit().putBoolean("enabled", enabled).apply()
        val service = Intent(this, MeterService::class.java)
        if (enabled) startForegroundService(service) else stopService(service)
        refresh()
    }

    private fun refresh() {
        meter.isChecked = prefs.getBoolean("enabled", false)
        status.text = when {
            !canNotify() -> "Allow notifications to show the speed icon."
            meter.isChecked -> "On · Check the notification for more detail."
            else -> "Off · Turn on the meter to show the speed icon."
        }
    }

    override fun onResume() {
        super.onResume()
        TrafficDisplay.observer = display
        display(TrafficDisplay.last, TrafficStats.getTotalRxBytes(), TrafficStats.getTotalTxBytes())
        refresh()
    }

    override fun onPause() {
        if (TrafficDisplay.observer === display) TrafficDisplay.observer = null
        super.onPause()
    }

    override fun onRequestPermissionsResult(code: Int, permissions: Array<out String>, results: IntArray) {
        super.onRequestPermissionsResult(code, permissions, results)
        if (code != 1) return
        if (results.firstOrNull() == PackageManager.PERMISSION_GRANTED) setMeter(true)
        else refresh()
    }

    private fun openSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
        if (intent.resolveActivity(packageManager) != null) startActivity(intent)
        else startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
    }
}
