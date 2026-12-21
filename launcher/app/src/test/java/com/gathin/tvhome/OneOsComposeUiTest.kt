package com.gathin.tvhome

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], instrumentedPackages = ["androidx.loader.content"])
class OneOsComposeUiTest {
    @Test
    fun mainActivityLaunchesAndInstallsComposeContent() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            val activity = controller.get()
            assertTrue(activity is ComponentActivity)
            val contentRoot = activity.findViewById<ViewGroup>(android.R.id.content)
            assertNotNull("Activity content root must exist", contentRoot)
            assertTrue("Compose content must be attached to the activity", contentRoot.childCount > 0)
        } finally {
            controller.pause().stop().destroy()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OneOsComposeRtlTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun composeSupportsRtlLayoutDirection() {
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
        composeRule.onNodeWithText("RTL").assertIsDisplayed()
    }
}
