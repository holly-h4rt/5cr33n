package com.screen.browser

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.screen.browser.browser.ActivityHolder
import com.screen.browser.browser.UrlUtils
import com.screen.browser.ui.ScreenAppRoot

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        ActivityHolder.attach(this)

        openWebIntent(intent)

        setContent {
            ScreenAppRoot(viewModel)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        openWebIntent(intent)
    }

    private fun openWebIntent(intent: Intent?) {
        val data = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.data ?: return
        val url = data.toString()
        AppLog.d("Intent URL: ${AppLog.urlForLog(url)}")
        if (UrlUtils.isWebUrl(url)) viewModel.openUrl(url)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (!ActivityHolder.handleActivityResult(requestCode, resultCode, data)) {
            super.onActivityResult(requestCode, resultCode, data)
        }
    }

    override fun onStop() {
        if (isFinishing) viewModel.clearOnExitIfNeeded()
        super.onStop()
    }

    override fun onDestroy() {
        ActivityHolder.detach(this)
        super.onDestroy()
    }
}
