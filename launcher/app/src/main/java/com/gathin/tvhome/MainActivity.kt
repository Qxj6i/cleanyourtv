package com.gathin.tvhome

import android.content.Intent
import android.media.tv.TvInputManager
import android.provider.Settings
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.gathin.tvhome.ui.HaierOneApp
import com.gathin.tvhome.ui.theme.HaierOneTheme

data class TvApp(val title: String, val packageName: String, val icon: androidx.compose.ui.graphics.ImageBitmap, val accent: Color, val launch: Intent)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
                    onOpenTvInputs = { runCatching { startActivity(Intent("android.settings.TV_INPUT_SETTINGS")) } }
                )
            }
        }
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
