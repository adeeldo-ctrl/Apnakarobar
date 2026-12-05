package com.apnakarobar

import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapRenderingTest {
    @Test
    fun mapScreenRequestsAndRendersOpenFreeMapTiles() {
        ActivityScenario.launch(MainActivity::class.java).use {
            onView(withText("Map")).perform(click())

            val deadline = System.currentTimeMillis() + 60_000
            var rendered = false
            while (System.currentTimeMillis() < deadline && !rendered) {
                try {
                    onView(withText("Map tiles render ho gaye")).check(matches(isDisplayed()))
                    rendered = true
                } catch (_: Throwable) {
                    Thread.sleep(500)
                }
            }
            if (!rendered) {
                try {
                    onView(withText("MapLibre ne 10 seconds mein map loading request start nahi ki. Is liye internet usage 0 hai."))
                        .check(matches(isDisplayed()))
                    fail("MapLibre did not start the map loading request within 10 seconds")
                } catch (e: AssertionError) {
                    throw AssertionError("OpenFreeMap did not finish loading/rendering tiles within 60 seconds", e)
                }
            }
        }
    }
}
