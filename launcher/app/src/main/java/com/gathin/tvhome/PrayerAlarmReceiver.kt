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
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED || intent?.action == "com.gathin.tvhome.PRAYER_ALARM") {
            if (intent.action == "com.gathin.tvhome.PRAYER_ALARM" && prefs.getBoolean("prayer_enabled", true)) showPill(context)
            scheduleNext(context)
        }
    }
    private fun showPill(context: Context, prayerName: String) {
        if (!Settings.canDrawOverlays(context)) return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val pill = TextView(context).apply {
            text = "  ONE Prayer  ·  حان وقت $prayerName  "
            alpha = 0f\n            translationY = -14f\n            textSize = 16f
            setTextColor(android.graphics.Color.WHITE)
            setPadding(30,18,30,18)
            background = GradientDrawable().apply {
                setColor(0xDD171D28.toInt())
                cornerRadius = 48f
                setStroke(1,0x55FFFFFF)
            }
        }
        @Suppress("DEPRECATION")
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else WindowManager.LayoutParams.TYPE_PHONE
        val params = WindowManager.LayoutParams(WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.WRAP_CONTENT,type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT).apply { gravity = Gravity.TOP or Gravity.END; x=32; y=36 }
        try {
            wm.addView(pill,params)
            pill.animate().alpha(1f).translationY(0f).setDuration(260).start()\n            Handler(Looper.getMainLooper()).postDelayed({\n                pill.animate().alpha(0f).translationY(-14f).setDuration(260).withEndAction { try { wm.removeView(pill) } catch (_: Exception) {} }.start()\n            },14_700)
        } catch (_: Exception) {}
    }
    companion object {
        fun scheduleNext(context: Context) {
            val prefs=context.getSharedPreferences("oneos_preferences",Context.MODE_PRIVATE)
            if (!prefs.getBoolean("prayer_enabled",true)) {
                val old = PendingIntent.getBroadcast(context,731,Intent(context,PrayerAlarmReceiver::class.java).setAction("com.gathin.tvhome.PRAYER_ALARM"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(old)
                return
            }
            val name=prefs.getString("prayer_city","أحد المسارحة") ?: "أحد المسارحة"
            val city=OnePrayer.cities.firstOrNull { it.name==name } ?: OnePrayer.cities.first()
            val lat=prefs.getString("prayer_latitude","")?.toDoubleOrNull()
            val lon=prefs.getString("prayer_longitude","")?.toDoubleOrNull()
            val location=if(lat!=null && lon!=null && lat in -90.0..90.0 && lon in -180.0..180.0) PrayerLocation("موقع مخصص",lat,lon,city.zone) else city
            val method=prefs.getBoolean("prayer_ummalqura",true)
            val day=OnePrayer.calculate(location,ummAlQura=method)
            val nowMillis = System.currentTimeMillis()\n            val trigger = if (day.nextAtMillis > nowMillis + 15_000L) day.nextAtMillis else {\n                val tomorrow = OnePrayer.calculate(location, LocalDate.now(ZoneId.of(location.zone)).plusDays(1), method)\n                tomorrow.nextAtMillis\n            }
            val intent=Intent(context,PrayerAlarmReceiver::class.java).setAction("com.gathin.tvhome.PRAYER_ALARM").putExtra("prayer_name", nextDay.nextName)
            val pi=PendingIntent.getBroadcast(context,731,intent,PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val alarm=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            try { alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,trigger,pi) }
            catch (_: SecurityException) { alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,trigger,pi) }
        }
    }
}
