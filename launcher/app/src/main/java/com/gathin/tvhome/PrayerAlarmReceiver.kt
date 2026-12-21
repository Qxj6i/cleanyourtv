package com.gathin.tvhome

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import android.widget.TextView
import java.time.LocalDate
import java.time.ZoneId

class PrayerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val prefs = context.getSharedPreferences("oneos_preferences", Context.MODE_PRIVATE)
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED ||
            intent?.action == "com.gathin.tvhome.PRAYER_ALARM"
        ) {
            if (intent.action == "com.gathin.tvhome.PRAYER_ALARM" &&
                prefs.getBoolean("prayer_enabled", true)
            ) {
                showPill(context, intent.getStringExtra("prayer_name") ?: "الصلاة")
            }
            scheduleNext(context)
        }
    }

    private fun showPill(context: Context, prayerName: String) {
        if (!Settings.canDrawOverlays(context)) return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val pill = TextView(context).apply {
            text = "  ONE Prayer  ·  حان وقت $prayerName  "
            alpha = 0f
            translationY = -14f
            textSize = 16f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(30, 18, 30, 18)
            background = GradientDrawable().apply {
                setColor(0xDD171D28.toInt())
                cornerRadius = 48f
                setStroke(1, 0x55FFFFFF)
            }
        }
        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= 26) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 32
            y = 36
        }
        try {
            wm.addView(pill, params)
            pill.animate().alpha(1f).translationY(0f).setDuration(260).start()
            Handler(Looper.getMainLooper()).postDelayed({
                pill.animate().alpha(0f).translationY(-14f).setDuration(260)
                    .withEndAction {
                        try {
                            wm.removeView(pill)
                        } catch (_: Exception) {
                        }
                    }.start()
            }, 14_700)
        } catch (_: Exception) {
        }
    }

    companion object {
        fun scheduleNext(context: Context) {
            val prefs = context.getSharedPreferences("oneos_preferences", Context.MODE_PRIVATE)
            val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            if (!prefs.getBoolean("prayer_enabled", true)) {
                val pending = PendingIntent.getBroadcast(
                    context, 731,
                    Intent(context, PrayerAlarmReceiver::class.java)
                        .setAction("com.gathin.tvhome.PRAYER_ALARM"),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarm.cancel(pending)
                return
            }

            val cityName = prefs.getString("prayer_city", "أحد المسارحة") ?: "أحد المسارحة"
            val city = OnePrayer.cities.firstOrNull { it.name == cityName } ?: OnePrayer.cities.first()
            val latitude = prefs.getString("prayer_latitude", "")?.toDoubleOrNull()
            val longitude = prefs.getString("prayer_longitude", "")?.toDoubleOrNull()
            val location = if (
                latitude != null && longitude != null &&
                latitude in -90.0..90.0 && longitude in -180.0..180.0
            ) {
                PrayerLocation("موقع مخصص", latitude, longitude, city.zone)
            } else {
                city
            }
            val useUmmAlQura = prefs.getBoolean("prayer_ummalqura", true)
            val zone = ZoneId.of(location.zone)
            val today = LocalDate.now(zone)
            val todayPrayer = OnePrayer.calculate(location, today, useUmmAlQura)
            val nextPrayer = if (todayPrayer.nextAtMillis > System.currentTimeMillis() + 15_000L) {
                todayPrayer
            } else {
                OnePrayer.calculate(location, today.plusDays(1), useUmmAlQura)
            }
            val intent = Intent(context, PrayerAlarmReceiver::class.java)
                .setAction("com.gathin.tvhome.PRAYER_ALARM")
                .putExtra("prayer_name", nextPrayer.nextName)
            val scheduled = PendingIntent.getBroadcast(
                context, 731, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                alarm.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, nextPrayer.nextAtMillis, scheduled
                )
            } catch (_: SecurityException) {
                alarm.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, nextPrayer.nextAtMillis, scheduled
                )
            }
        }
    }
}
