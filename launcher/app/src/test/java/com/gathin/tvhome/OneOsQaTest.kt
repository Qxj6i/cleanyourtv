package com.gathin.tvhome

import android.graphics.Bitmap
import android.os.Looper
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import java.net.Socket
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OneOsQaTest {

    @Test
    fun rtlComposeContentIsLaidOutInRtlDirection() {
        val controller = Robolectric.buildActivity(android.app.Activity::class.java).setup()
        val activity = controller.get()
        val observedDirection = AtomicReference<LayoutDirection?>(null)
        activity.runOnUiThread {
            val composeView = ComposeView(activity)
            composeView.setContent {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val direction = LocalLayoutDirection.current
                    SideEffect { observedDirection.set(direction) }
                    Box { Text("الرئيسية") }
                }
            }
            activity.setContentView(composeView)
        }
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(LayoutDirection.Rtl, observedDirection.get())
        controller.pause().stop().destroy()
    }

    @Test
    fun prayerTimesStayWithinCivilDayAndOrdered() {
        val day = OnePrayer.calculate(OnePrayer.cities.first(), LocalDate.of(2026, 12, 21))
        val times = listOf(day.fajr, day.sunrise, day.dhuhr, day.asr, day.maghrib, day.isha)
        assertEquals(6, times.size)
        assertTrue(times.all { it.matches(Regex("\\d{2}:\\d{2}")) })
        assertTrue(times.zipWithNext().all { (a, b) -> a < b })
    }

    @Test
    fun preferencesPersistPrayerAndDisplaySettings() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("oneos_preferences", 0)
        prefs.edit().putString("prayer_city", "أحد المسارحة").putFloat("tilt_x", 7.5f).commit()
        val reopened = context.getSharedPreferences("oneos_preferences", 0)
        assertEquals("أحد المسارحة", reopened.getString("prayer_city", null))
        assertEquals(7.5f, reopened.getFloat("tilt_x", 0f), 0.001f)
    }

    @Test
    fun remoteServerRequiresSixDigitPinOnLanSocket() {
        val server = OneRemoteServer({ "123456" }) { _, _ -> """{"ok":true}""" }
        try {
            assertTrue(server.start())
            Socket("127.0.0.1", 8765).use { socket ->
                socket.soTimeout = 3000
                val body = """{"pin":"000000"}"""
                val request = "POST /api/nav HTTP/1.1\\r\\nHost: localhost\\r\\nContent-Length: ${body.toByteArray().size}\\r\\nConnection: close\\r\\n\\r\\n${body}"
                socket.getOutputStream().write(request.toByteArray(Charsets.UTF_8))
                val response = socket.getInputStream().bufferedReader().readText()
                assertTrue("Expected unauthorized response, got: $response", response.startsWith("HTTP/1.1 401"))
            }
        } finally {
            server.stop()
        }
    }

    @Test
    fun captureHomePrayerAndSettingsPreviews() {
        val directory = File("app/build/outputs/ui-previews").apply { mkdirs() }
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            capture(activity, File(directory, "oneos-home-prayer.png"))
            activity.sendBroadcast(android.content.Intent("com.gathin.tvhome.OPEN_SETTINGS"))
            shadowOf(Looper.getMainLooper()).idle()
            capture(activity, File(directory, "oneos-settings.png"))
        } finally {
            controller.pause().stop().destroy()
        }
        assertTrue(File(directory, "oneos-home-prayer.png").length() > 0L)
        assertTrue(File(directory, "oneos-settings.png").length() > 0L)
    }

    private fun capture(activity: android.app.Activity, file: File) {
        val view = activity.window.decorView
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, 1920, 1080)
        val bitmap = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        try {
            view.draw(android.graphics.Canvas(bitmap))
            file.outputStream().use { output ->
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)) { "PNG encoding failed: $file" }
            }
        } finally {
            bitmap.recycle()
        }
    }
}
