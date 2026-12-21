package com.gathin.tvhome

import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class OneOsComposeUiTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mainScreenIsVisibleAndSettingsOpenThroughComposeSemantics() {
        val host: ComponentActivity = composeRule.activity
        assertTrue(host is ComponentActivity)
        composeRule.onNodeWithText("oneOS").assertIsDisplayed()
        val settingsLabel = composeRule.activity.getString(R.string.settings)
        composeRule.onNodeWithText(settingsLabel).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText(composeRule.activity.getString(R.string.display)).assertIsDisplayed()
    }

    @Test
    fun composeSupportsRtlLayoutDirection() {
        val host: ComponentActivity = composeRule.activity
        assertTrue(host is ComponentActivity)
        val observed = AtomicReference<LayoutDirection?>(null)
        composeRule.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val direction = LocalLayoutDirection.current
                SideEffect { observed.set(direction) }
                Text("RTL")
            }
        }
        composeRule.waitForIdle()
        assertEquals(LayoutDirection.Rtl, observed.get())
    }
}
