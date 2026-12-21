package com.gathin.tvhome

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.tv.TvInputManager
import android.media.tv.TvInputInfo
import android.media.tv.TvContract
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
    val icon: androidx.compose.ui.graphics.ImageBitmap?,
    val accent: Color,
    val launch: Intent,
    val banner: androidx.compose.ui.graphics.ImageBitmap? = null
)

data class LauncherUiAction(val action: String, val value: String = "", val key: Int = -1, val extras: Map<String, Float> = emptyMap(), val eventId: Int)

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
    private var uiActionCounter = 0
    private var uiAction by mutableStateOf<LauncherUiAction?>(null)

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
            (getSystemService(TV_INPUT_SERVICE) as TvInputManager).tvInputList.toList()
        }.getOrDefault(emptyList())
        setContent {
            HaierOneTheme {
                HaierOneApp(
                    apps = apps,
                    inputInfos = inputs,
                    onLaunch = { app -> runCatching { startActivity(app.launch) } },
                    onOpenTvInputs = { runCatching { startActivity(Intent("android.settings.TV_INPUT_SETTINGS")) } },
                    onSelectInput = { info -> runCatching { startActivity(Intent(Intent.ACTION_VIEW, TvContract.buildChannelUriForPassthroughInput(info.id))) } },
                    uiAction = uiAction,
                    onUiActionConsumed = { uiAction = null },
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
        com.gathin.tvhome.ui.TactileAudio.release()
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


    private fun postUiAction(action: String, value: String = "", key: Int = -1, extras: Map<String, Float> = emptyMap()) {
        uiActionCounter++
        uiAction = LauncherUiAction(action, value, key, extras, uiActionCounter)
    }

    private fun handleHardwareAction(key: Int) {
        when (key) {
            KeyEvent.KEYCODE_SETTINGS -> postUiAction("settings")
            KeyEvent.KEYCODE_MENU -> postUiAction("control_center")
            KeyEvent.KEYCODE_BOOKMARK -> postUiAction("display")
            KeyEvent.KEYCODE_PROG_RED, KeyEvent.KEYCODE_PROG_GREEN, KeyEvent.KEYCODE_PROG_YELLOW,
            KeyEvent.KEYCODE_PROG_BLUE, KeyEvent.KEYCODE_INFO -> postUiAction("custom_key", key = key)
        }
    }

    private fun handleRemoteCommand(action: String, payload: String): String {
        val json = runCatching { org.json.JSONObject(payload) }.getOrElse { return """{"error":"invalid_json"}""" }
        val value = json.optString("value")
        when (action) {
            "nav" -> when (value.lowercase()) {
                "up" -> runOnUiThread { dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_UP)); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_UP)) }
                "down" -> runOnUiThread { dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_DOWN)); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_DOWN)) }
                "left" -> runOnUiThread { dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_LEFT)); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_LEFT)) }
                "right" -> runOnUiThread { dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_RIGHT)); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_RIGHT)) }
                "ok" -> runOnUiThread { dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DPAD_CENTER)); dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DPAD_CENTER)) }
                "back" -> runOnUiThread { postUiAction("back") }
                "home" -> runOnUiThread { postUiAction("home") }
                else -> return """{"error":"unknown_navigation"}"""
            }
            "volume" -> runOnUiThread {
                val direction = if (value.equals("up", true)) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
                audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
                syncVolume(); volumeVisible = true; volumeEventId++
            }
            "display" -> runOnUiThread {
                val extras = mapOf(
                    "tilt_x" to json.optDouble("tiltX", 0.0).toFloat(),
                    "tilt_y" to json.optDouble("tiltY", 0.0).toFloat(),
                    "offset_x" to json.optDouble("x", 0.0).toFloat(),
                    "offset_y" to json.optDouble("y", 0.0).toFloat()
                )
                postUiAction("display", value, extras = extras)
            }
            "inputs" -> runOnUiThread { postUiAction("inputs") }
            else -> return """{"error":"unknown_action"}"""
        }
        return """{"ok":true}"""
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
                val bannerBitmap = runCatching {
                    val bannerId = activity.banner.takeIf { it != 0 } ?: activity.applicationInfo.banner
                    if (bannerId == 0) null else pm.getDrawable(activity.packageName, bannerId, activity.applicationInfo)?.toBitmap(400, 225)
                }.getOrNull()
                val iconBitmap = if (bannerBitmap == null) runCatching {
                    val iconId = activity.icon.takeIf { it != 0 } ?: activity.applicationInfo.icon
                    if (iconId != 0) pm.getDrawable(activity.packageName, iconId, activity.applicationInfo)?.toBitmap(128, 128)
                    else resolved.loadIcon(pm).toBitmap(128, 128)
                }.getOrNull() else null
                val launchIntent = pm.getLeanbackLaunchIntentForPackage(activity.packageName)
                    ?: pm.getLaunchIntentForPackage(activity.packageName)
                    ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                        .setClassName(activity.packageName, activity.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val accentSource = bannerBitmap ?: iconBitmap
                found[key] = TvApp(
                    resolved.loadLabel(pm).toString(),
                    activity.packageName,
                    iconBitmap?.asImageBitmap(),
                    accentSource?.let { sampledAccent(it) } ?: Color(0xFF78869B),
                    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    bannerBitmap?.asImageBitmap()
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
