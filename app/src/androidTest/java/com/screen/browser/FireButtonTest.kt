package com.screen.browser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FireButtonTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun fireButtonRunsTheBurnOverlayAndReturnsHome() {
        composeRule.onNodeWithContentDescription("Clear browsing data").performClick()

        composeRule.onNodeWithText("BURNING DATA").assertIsDisplayed()

        composeRule.waitUntil(timeoutMillis = 6_000) {
            composeRule.onAllNodesWithText("BURNING DATA").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag("home-logo").assertIsDisplayed()
    }
}
