package com.apnakarobar

import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.Assert.assertFalse

@RunWith(AndroidJUnit4::class)
class AppStartupTest {
    @Test
    fun mainActivityLaunchesAndRemainsOpen() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                assertFalse("MainActivity closed during startup", activity.isFinishing)
            }
        }
    }
}
