package com.apnakarobar

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapRenderingTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun mapScreenRequestsAndRendersOpenFreeMapTiles() {
        composeRule.onNodeWithText("Map").performClick()

        composeRule.waitUntil(timeoutMillis = 60_000) {
            composeRule.onAllNodesWithText("Map tiles render ho gaye")
                .fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Map tiles render ho gaye").assertIsDisplayed()
    }
}
