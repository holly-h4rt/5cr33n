package com.screen.browser

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.screen.browser.ui.HomeScreen
import com.screen.browser.ui.theme.ScreenTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun brandAndSearchFieldAreVisible() {
        composeRule.setContent {
            ScreenTheme {
                HomeScreen(
                    favorites = emptyList(),
                    trackerBlocking = true,
                    httpsOnly = true,
                    onSearch = {},
                    onOpenBookmark = {},
                    onSettings = {},
                    onFire = {},
                    onBookmarks = {},
                    onHistory = {},
                )
            }
        }

        composeRule.onNodeWithTag("home-logo").assertIsDisplayed()
        composeRule.onNodeWithTag("home-search-field").assertIsDisplayed()
    }

    @Test
    fun submittingTheSearchFieldReturnsTheQuery() {
        var searched: String? = null

        composeRule.setContent {
            ScreenTheme {
                HomeScreen(
                    favorites = emptyList(),
                    trackerBlocking = true,
                    httpsOnly = true,
                    onSearch = { searched = it },
                    onOpenBookmark = {},
                    onSettings = {},
                    onFire = {},
                    onBookmarks = {},
                    onHistory = {},
                )
            }
        }

        composeRule.onNodeWithTag("home-search-field").performTextInput("privacy browser")
        composeRule.onNodeWithTag("home-search-field").performImeAction()

        composeRule.runOnIdle {
            assertEquals("privacy browser", searched)
        }
    }
}
