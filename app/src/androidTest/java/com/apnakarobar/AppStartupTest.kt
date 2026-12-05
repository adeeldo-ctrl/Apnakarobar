package com.apnakarobar

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AppStartupTest {
    @Test
    fun mainActivityRendersAndRemainsOpenAfterDatabaseStartup() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()
            Thread.sleep(1500)
            InstrumentationRegistry.getInstrumentation().waitForIdleSync()

            scenario.onActivity { activity ->
                assertFalse("MainActivity closed during startup", activity.isFinishing)
                assertTrue(
                    "Compose content view was not attached",
                    activity.window.decorView.findViewById<android.view.ViewGroup>(android.R.id.content)
                        .childCount > 0
                )
            }
        }
    }
}
