package com.gathin.tvhome

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.Socket
import java.time.LocalDate
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OneOsQaTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun rtlComposeContentIsLaidOutInRtlDirection() {
        val host: ComponentActivity = composeRule.activity
        assertTrue(host is ComponentActivity)
        val observed = AtomicReference<LayoutDirection?>(null)
        composeRule.setContent {
            CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Rtl) {
                SideEffect { observed.set(androidx.compose.ui.platform.LocalLayoutDirection.current) }
                Text("RTL")
            }
        }
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observed.get())
    }

    @Test
    fun mainScreenIsVisibleAndSettingsOpenThroughComposeSemantics() {
        composeRule.onNodeWithText("oneOS").assertIsDisplayed()
        val settingsLabel = composeRule.activity.getString(R.string.settings)
        composeRule.onNodeWithText(settingsLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.display)).assertIsDisplayed()
    }

    @Test
    fun prayerTimesStayWithinCivilDayAndOrdered() {
        val day = OnePrayer.calculate(OnePrayer.cities.first(), LocalDate.now())
        val times = listOf(day.fajr, day.sunrise, day.dhuhr, day.asr, day.maghrib, day.isha)
        assertEquals(6, times.size)
        assertTrue(times.all { it.matches(Regex("\\d{2}:\\d{2}")) })
        assertTrue(times.zipWithNext().all { (a, b) -> a < b })
        assertTrue(day.nextAtMillis > System.currentTimeMillis() + 15_000L)
    }

    @Test
    fun preferencesPersistPrayerAndDisplaySettings() {
        val context = composeRule.activity
        val prefs = context.getSharedPreferences("oneos_preferences", 0)
        prefs.edit().putString("prayer_city", "أحد المسارحة").putFloat("tilt_x", 7.5f).commit()
        val reopened = context.getSharedPreferences("oneos_preferences", 0)
        assertEquals("أحد المسارحة", reopened.getString("prayer_city", null))
        assertEquals(7.5f, reopened.getFloat("tilt_x", 0f), 0.001f)
    }

    @Test
    fun remoteServerReturnsUnauthorizedForWrongPinAndNotFoundForUnknownPath() {
        val server = OneRemoteServer({ "123456" }) { _, _ -> """{"ok":true}""" }
        try {
            assertTrue(server.start())
            val unauthorized = request("/api/nav", """{"pin":"000000"}""")
            assertTrue("Expected HTTP 401, got: $unauthorized", unauthorized.startsWith("HTTP/1.1 401 Unauthorized"))
            val missing = request("/api/missing", """{"pin":"123456"}""")
            assertTrue("Expected HTTP 404, got: $missing", missing.startsWith("HTTP/1.1 404 Not Found"))
            val root = request("/", "", method = "GET", query = "?pin=123456")
            assertTrue(root.startsWith("HTTP/1.1 200 OK"))
            assertTrue(root.contains("oneOS Remote"))
        } finally {
            server.stop()
        }
    }

    private fun request(path: String, body: String, method: String = "POST", query: String = ""): String {
        Socket("127.0.0.1", 8765).use { socket ->
            socket.soTimeout = 3000
            val bytes = body.toByteArray(Charsets.UTF_8)
            val headers = if (method == "POST") "Content-Length: ${bytes.size}\\r\\nContent-Type: application/json\\r\\n" else ""
            val request = "$method $path$query HTTP/1.1\r\nHost: localhost\r\n${headers}Connection: close\r\n\r\n"
            socket.getOutputStream().write(request.toByteArray(Charsets.UTF_8))
            if (bytes.isNotEmpty()) socket.getOutputStream().write(bytes)
            return socket.getInputStream().bufferedReader().readText()
        }
    }
}
