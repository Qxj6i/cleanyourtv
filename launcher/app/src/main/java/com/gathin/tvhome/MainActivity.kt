package com.gathin.tvhome

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.tv.TvInputManager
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

    private val packageReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshApps()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        syncVolume()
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
                    volumeEventId = volumeEventId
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

    override fun onDestroy() {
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
        if (!volumeKey) return super.dispatchKeyEvent(event)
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
