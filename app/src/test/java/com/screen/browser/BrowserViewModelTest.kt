package com.screen.browser

import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class BrowserViewModelTest {

    @Test
    fun `closing the last tab returns to Home`() {
        val application = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = BrowserViewModel(application)

        viewModel.openNewTab("https://example.com")
        assertEquals(Screen.Browser, viewModel.screen.value)

        val tabId = viewModel.tabs.value.single().id
        viewModel.closeTab(tabId)

        assertEquals(Screen.Home, viewModel.screen.value)
        assertNull(viewModel.activeTab.value)
    }
}
