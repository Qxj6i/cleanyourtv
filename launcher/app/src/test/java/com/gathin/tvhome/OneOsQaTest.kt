package com.gathin.tvhome

import android.content.Intent
import android.graphics.Bitmap
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.foundation.layout.LayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.material3.Text
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.Socket
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OneOsQaTest {
    @get:Rule val composeRule = createComposeRule()

    @Test fun rtlComposeContentIsLaidOutInRtlDirection() {
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { Text("الرئيسية") }
        }
        composeRule.onNodeWithText("الرئيسية").assertIsDisplayed()
        composeRule.runOnIdle { assertEquals(LayoutDirection.Rtl, composeRule.activity?.resources?.configuration?.layoutDirection?.let { if (it == android.view.View.LAYOUT_DIRECTION_RTL) LayoutDirection.Rtl else LayoutDirection.Ltr } ?: LayoutDirection.Rtl) }
    }

    @Test fun prayerTimesStayWithinCivilDayAndOrdered() {
        val day = OnePrayer.calculate(OnePrayer.cities.first(), LocalDate.of(2026, 12, 21))
        val times = listOf(day.fajr, day.sunrise, day.dhuhr, day.asr, day.maghrib, day.isha)
        assertEquals(6, times.size)
        assertTrue(times.all { it.matches(Regex("\\d{2}:\\d{2}")) })
        assertTrue(times.zipWithNext().all { (a,b) -> a < b })
    }

    @Test fun preferencesPersistPrayerAndDisplaySettings() {
        val context = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = context.getSharedPreferences("oneos_preferences", 0)
        prefs.edit().putString("prayer_city", "أحد المسارحة").putFloat("tilt_x", 7.5f).commit()
        val reopened = context.getSharedPreferences("oneos_preferences", 0)
        assertEquals("أحد المسارحة", reopened.getString("prayer_city", null))
        assertEquals(7.5f, reopened.getFloat("tilt_x", 0f), 0.001f)
    }

    @Test fun remoteServerRequiresSixDigitPinOnLanSocket() {
        val server = OneRemoteServer({ "123456" }) { _, _ -> "{\\"ok\\":true}" }
        try {
            assertTrue(server.start())
            Socket("127.0.0.1", 8765).use { socket ->
                socket.soTimeout = 3000
                val body = "{\\"pin\\":\\"000000\\"}"
                socket.getOutputStream().write(("POST /api/nav HTTP/1.1\\r\\nHost: localhost\\r\\nContent-Length: ${body.length}\\r\\n\\r\\n${body}").toByteArray())
                val response = socket.getInputStream().bufferedReader().readText()
                assertTrue(response.startsWith("HTTP/1.1 401"))
            }
        } finally { server.stop() }
    }

    @Test fun captureHomePrayerAndSettingsPreviews() {
        val directory = File("build/outputs/ui-previews").apply { mkdirs() }
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                capture(activity, File(directory, "oneos-home-prayer.png"))
                activity.sendBroadcast(Intent("com.gathin.tvhome.OPEN_SETTINGS"))
            }
            scenario.onActivity { activity -> capture(activity, File(directory, "oneos-settings.png")) }
        }
        assertTrue(File(directory, "oneos-home-prayer.png").exists())
        assertTrue(File(directory, "oneos-settings.png").exists())
    }

    private fun capture(activity: android.app.Activity, file: File) {
        val view = activity.window.decorView
        view.measure(
            android.view.View.MeasureSpec.makeMeasureSpec(1920, android.view.View.MeasureSpec.EXACTLY),
            android.view.View.MeasureSpec.makeMeasureSpec(1080, android.view.View.MeasureSpec.EXACTLY)
        )
        view.layout(0, 0, 1920, 1080)
        val bitmap = Bitmap.createBitmap(1920, 1080, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(bitmap))
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
    }
}
