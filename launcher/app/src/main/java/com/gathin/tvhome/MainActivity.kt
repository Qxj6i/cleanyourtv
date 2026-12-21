package com.gathin.tvhome

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.tv.TvInputManager
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.ComponentName
import android.net.Uri
import android.provider.Settings as SystemSettings
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.lifecycleScope
import com.gathin.tvhome.ui.HaierOneApp
import com.gathin.tvhome.ui.theme.HaierOneTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class TvApp(
    val title: String,
    val packageName: String,
    val icon: androidx.compose.ui.graphics.ImageBitmap,
    val accent: Color,
    val launch: Intent,
    val banner: androidx.compose.ui.graphics.ImageBitmap? = null
)

class MainActivity : ComponentActivity() {
    private lateinit var audioManager: AudioManager
    private var volumeLevel by mutableIntStateOf(0)
    private var volumeMax by mutableIntStateOf(1)
    private var volumeVisible by mutableStateOf(false)
    private var volumeEventId by mutableIntStateOf(0)
    private var apps by mutableStateOf<List<TvApp>>(emptyList())
    private var packageReceiverRegistered = false
    private lateinit var remoteServer: OneRemoteServer
    private var remoteRunning by mutableStateOf(false)
    private var remotePin = "482619"

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        remotePin = getSharedPreferences("oneos_preferences", MODE_PRIVATE).getString("remote_pin", null) ?: (100000..999999).random().toString()
        getSharedPreferences("oneos_preferences", MODE_PRIVATE).edit().putString("remote_pin", remotePin).apply()
        remoteServer = OneRemoteServer({ remotePin }) { action, payload -> handleRemoteCommand(action, payload) }
        syncVolume()
        PrayerAlarmReceiver.scheduleNext(this)
        val inputs = runCatching {
            (getSystemService(TV_INPUT_SERVICE) as TvInputManager).tvInputList
                .map { it.loadLabel(this).toString().ifBlank { it.id } }.distinct().sorted()
        }.getOrDefault(emptyList())
        setContent {
            HaierOneTheme {
                HaierOneApp(
                    apps = apps,
                    inputNames = inputs,
                    onLaunch = { app -> runCatching { startActivity(app.launch) } },
                    onOpenTvInputs = { runCatching { startActivity(Intent("android.settings.TV_INPUT_SETTINGS")) } },
                    volumeLevel = volumeLevel,
                    volumeMax = volumeMax,
                    volumeVisible = volumeVisible,
                    volumeEventId = volumeEventId,
                    onHardwareAction = { key -> handleHardwareAction(key) },
                    remoteServerRunning = remoteRunning,
                    remoteIp = OneRemoteServer.localIpv4(),
                    remotePin = remotePin,
                    onRemoteToggle = { enabled -> remoteRunning = if (enabled) remoteServer.start() else { remoteServer.stop(); false } }
                )
            }
        }
        refreshApps()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addDataScheme("package")
        }
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(packageReceiver, filter, Context.RECEIVER_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(packageReceiver, filter)
        }
        packageReceiverRegistered = true
    }

    override fun onResume() {
        super.onResume()
        PrayerAlarmReceiver.scheduleNext(this)
    }

    override fun onDestroy() {
        if (::remoteServer.isInitialized) remoteServer.stop()
        if (packageReceiverRegistered) runCatching { unregisterReceiver(packageReceiver) }
        super.onDestroy()
    }

    private fun refreshApps() {
        lifecycleScope.launch {
            val loaded = withContext(Dispatchers.IO) { loadTvApps() }
            apps = loaded
        }
    }

    private fun syncVolume() {
        volumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        volumeMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val volumeKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
        if (!volumeKey) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0 && event.keyCode != KeyEvent.KEYCODE_POWER) {
                when (event.keyCode) { KeyEvent.KEYCODE_SETTINGS, KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_BOOKMARK, KeyEvent.KEYCODE_PROG_RED, KeyEvent.KEYCODE_PROG_GREEN, KeyEvent.KEYCODE_PROG_YELLOW, KeyEvent.KEYCODE_PROG_BLUE, KeyEvent.KEYCODE_INFO -> { handleHardwareAction(event.keyCode); return true } }
            }
            return super.dispatchKeyEvent(event)
        }
        if (audioManager.isVolumeFixed) return true
        if (event.action == KeyEvent.ACTION_DOWN) {
            val direction = when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> AudioManager.ADJUST_RAISE
                KeyEvent.KEYCODE_VOLUME_DOWN -> AudioManager.ADJUST_LOWER
                else -> AudioManager.ADJUST_TOGGLE_MUTE
            }
            // Repeated ACTION_DOWN events are intentionally forwarded for long-press repeat.
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
            syncVolume()
            volumeVisible = true
            volumeEventId++
        }
        return true
    }


    private fun handleHardwareAction(key: Int) {
        when (key) {
            KeyEvent.KEYCODE_SETTINGS -> sendBroadcast(Intent("com.gathin.tvhome.OPEN_SETTINGS"))
            KeyEvent.KEYCODE_MENU -> sendBroadcast(Intent("com.gathin.tvhome.OPEN_CONTROL_CENTER"))
            KeyEvent.KEYCODE_BOOKMARK -> sendBroadcast(Intent("com.gathin.tvhome.TOGGLE_DISPLAY_SIZE"))
            KeyEvent.KEYCODE_PROG_RED, KeyEvent.KEYCODE_PROG_GREEN, KeyEvent.KEYCODE_PROG_YELLOW,
            KeyEvent.KEYCODE_PROG_BLUE, KeyEvent.KEYCODE_INFO -> sendBroadcast(Intent("com.gathin.tvhome.CUSTOM_REMOTE").putExtra("key", key))
        }
    }

    private fun handleRemoteCommand(action: String, payload: String): String {
        val value = Regex("\"value\"\\s*:\\s*\"?([A-Za-z0-9_ -]+)\"?").find(payload)?.groupValues?.get(1).orEmpty()
        when (action) {
            "nav" -> {
                val key = when (value.lowercase()) {
                    "up" -> KeyEvent.KEYCODE_DPAD_UP; "down" -> KeyEvent.KEYCODE_DPAD_DOWN
                    "left" -> KeyEvent.KEYCODE_DPAD_LEFT; "right" -> KeyEvent.KEYCODE_DPAD_RIGHT
                    "ok" -> KeyEvent.KEYCODE_DPAD_CENTER; "back" -> KeyEvent.KEYCODE_BACK
                    "home" -> KeyEvent.KEYCODE_HOME; else -> -1
                }
                if (key >= 0) runOnUiThread { dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN,key)); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP,key)) }
            }
            "volume" -> runOnUiThread {
                val direction = if (value.equals("up",true)) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC,direction,0); syncVolume(); volumeVisible=true; volumeEventId++
            }
            "display" -> {
                fun number(name: String): Float = Regex("\\\""+name+"\\\"\\\\s*:\\\\s*(-?[0-9]+(?:\\\\.[0-9]+)?)").find(payload)?.groupValues?.get(1)?.toFloatOrNull() ?: 0f
                sendBroadcast(Intent("com.gathin.tvhome.REMOTE_DISPLAY").putExtra("value",value)
                    .putExtra("tilt_x", number("tiltX")).putExtra("tilt_y", number("tiltY"))
                    .putExtra("offset_x", number("x")).putExtra("offset_y", number("y")))
            }
            "inputs" -> runOnUiThread { runCatching { startActivity(Intent("android.settings.TV_INPUT_SETTINGS")) } }
        }
        return "{\"ok\":true}"
    }

    private fun loadTvApps(): List<TvApp> {
        val pm = packageManager
        val queries = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        val found = linkedMapOf<String, TvApp>()
        queries.forEach { query ->
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(query, 0).forEach itemLoop@{ resolved ->
                val activity = resolved.activityInfo ?: return@itemLoop
                val key = "${activity.packageName}/${activity.name}"
                if (key in found) return@itemLoop
                val iconDrawable = runCatching {
                    val resources = pm.getResourcesForApplication(activity.applicationInfo)
                    val id = if (activity.icon != 0) activity.icon else activity.applicationInfo.icon
                    if (id != 0) resources.getDrawableForDensity(id, 640, null) else resolved.loadIcon(pm)
                }.getOrElse { resolved.loadIcon(pm) }
                val iconBitmap = (iconDrawable ?: resolved.loadIcon(pm)).toBitmap(256, 256)
                val bannerBitmap = runCatching {
                    val bannerId = activity.banner.takeIf { it != 0 }
                        ?: activity.applicationInfo.banner
                    if (bannerId != 0) {
                        pm.getDrawable(activity.packageName, bannerId, activity.applicationInfo)
                            ?.toBitmap(640, 360)?.asImageBitmap()
                    } else null
                }.getOrNull()
                found[key] = TvApp(
                    resolved.loadLabel(pm).toString(),
                    activity.packageName,
                    iconBitmap.asImageBitmap(),
                    sampledAccent(iconBitmap),
                    Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(activity.packageName, activity.name)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    bannerBitmap
                )
            }
        }
        return found.values.sortedBy { it.title.lowercase() }
    }

    private fun sampledAccent(bitmap: android.graphics.Bitmap): Color {
        var r = 0L; var g = 0L; var b = 0L; var n = 0L
        for (y in 0 until bitmap.height step 12) for (x in 0 until bitmap.width step 12) {
            val p = bitmap.getPixel(x, y)
            if (android.graphics.Color.alpha(p) > 180) {
                r += android.graphics.Color.red(p); g += android.graphics.Color.green(p)
                b += android.graphics.Color.blue(p); n++
            }
        }
        return if (n == 0L) Color(0xFF78869B) else
            Color(android.graphics.Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt()))
    }
}
