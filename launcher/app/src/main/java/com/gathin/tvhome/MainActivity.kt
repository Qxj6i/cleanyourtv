package com.gathin.tvhome

import android.content.Intent
import android.media.AudioManager
import android.media.tv.TvInputManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.gathin.tvhome.ui.HaierOneApp
import com.gathin.tvhome.ui.theme.HaierOneTheme

data class TvApp(val title: String, val packageName: String, val icon: androidx.compose.ui.graphics.ImageBitmap, val accent: Color, val launch: Intent)

class MainActivity : ComponentActivity() {
    private lateinit var audioManager: AudioManager
    private var volumeLevel by androidx.compose.runtime.mutableIntStateOf(0)
    private var volumeMax by androidx.compose.runtime.mutableIntStateOf(1)
    private var volumeVisible by androidx.compose.runtime.mutableStateOf(false)
    private var volumeEventId by androidx.compose.runtime.mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioManager = getSystemService(AUDIO_SERVICE) as AudioManager
        volumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        volumeMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val apps = loadTvApps()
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
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val volumeKey = event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
        if (!volumeKey) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val direction = when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> AudioManager.ADJUST_RAISE
                KeyEvent.KEYCODE_VOLUME_DOWN -> AudioManager.ADJUST_LOWER
                else -> AudioManager.ADJUST_TOGGLE_MUTE
            }
            audioManager.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, 0)
            volumeLevel = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            volumeMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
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
            pm.queryIntentActivities(query, 0).forEach { resolved ->
                val activity = resolved.activityInfo ?: return@forEach
                val key = "${activity.packageName}/${activity.name}"
                if (key !in found) {
                    val drawable = runCatching {
                        val resources = pm.getResourcesForApplication(activity.applicationInfo)
                        val id = if (activity.icon != 0) activity.icon else activity.applicationInfo.icon
                        if (id != 0) resources.getDrawableForDensity(id, 640, null) else resolved.loadIcon(pm)
                    }.getOrElse { resolved.loadIcon(pm) }
                    val bitmap = (drawable ?: resolved.loadIcon(pm)).toBitmap(256, 144)
                    found[key] = TvApp(
                        resolved.loadLabel(pm).toString(), activity.packageName, bitmap.asImageBitmap(),
                        sampledAccent(bitmap),
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                            .setClassName(activity.packageName, activity.name).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            }
        }
        return found.values.sortedBy { it.title.lowercase() }
    }

    private fun sampledAccent(bitmap: android.graphics.Bitmap): Color {
        var r = 0L; var g = 0L; var b = 0L; var n = 0L
        for (y in 0 until bitmap.height step 12) for (x in 0 until bitmap.width step 12) {
            val p = bitmap.getPixel(x, y)
            if (android.graphics.Color.alpha(p) > 180) {
                r += android.graphics.Color.red(p); g += android.graphics.Color.green(p); b += android.graphics.Color.blue(p); n++
            }
        }
        return if (n == 0L) Color(0xFF78869B) else Color(android.graphics.Color.rgb((r/n).toInt(), (g/n).toInt(), (b/n).toInt()))
    }
}
