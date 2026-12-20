package com.gathin.tvhome

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.gathin.tvhome.ui.HaierOneApp
import com.gathin.tvhome.ui.theme.HaierOneTheme

data class TvApp(val title: String, val packageName: String, val icon: ImageBitmap, val launch: Intent)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val apps = loadTvApps()
        setContent {
            HaierOneTheme {
                HaierOneApp(
                    apps = apps,
                    onLaunch = { app -> runCatching { startActivity(app.launch) } }
                )
            }
        }
    }

    private fun loadTvApps(): List<TvApp> {
        val pm = packageManager
        val categories = listOf(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER),
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        )
        val found = linkedMapOf<String, TvApp>()
        categories.forEach { query ->
            @Suppress("DEPRECATION")
            val resolved = pm.queryIntentActivities(query, PackageManager.MATCH_DEFAULT_ONLY)
            resolved.forEach { info ->
                val activity = info.activityInfo ?: return@forEach
                val key = activity.packageName + "/" + activity.name
                if (key !in found) {
                    val icon = runCatching {
                        val appResources = pm.getResourcesForApplication(activity.applicationInfo)
                        val iconId = if (activity.icon != 0) activity.icon else activity.applicationInfo.icon
                        if (iconId != 0) appResources.getDrawableForDensity(iconId, 640, null)
                        else info.loadIcon(pm)
                    }.getOrElse { info.loadIcon(pm) }
                    val bitmap = icon.toBitmap(width = 256, height = 144).asImageBitmap()
                    val launch = Intent(Intent.ACTION_MAIN).apply {
                        addCategory(Intent.CATEGORY_LAUNCHER)
                        setClassName(activity.packageName, activity.name)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    found[key] = TvApp(info.loadLabel(pm).toString(), activity.packageName, bitmap, launch)
                }
            }
        }
        return found.values.sortedBy { it.title.lowercase() }
    }
}
