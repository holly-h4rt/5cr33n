package com.screen.browser.privacy

import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebStorage
import android.webkit.WebViewDatabase
import com.screen.browser.AppLog
import com.screen.browser.browser.TabManager
import com.screen.browser.data.db.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * The fire button: closes every tab and wipes WebView storage, cookies, cache,
 * form data and the local history database.
 */
class FireController(
    private val context: Context,
    private val tabManager: TabManager,
    private val database: AppDatabase,
) {
    suspend fun burn() {
        withContext(Dispatchers.Main.immediate) {
            tabManager.clearCaches()
            tabManager.closeAll()
            tabManager.resetHttpsFallbacks()

            clearCookies()
            WebStorage.getInstance().deleteAllData()

            val webDatabase = WebViewDatabase.getInstance(context)
            webDatabase.clearFormData()
            webDatabase.clearHttpAuthUsernamePassword()
        }

        withContext(Dispatchers.IO) {
            context.cacheDir?.deleteRecursively()
            context.deleteDatabase("webview.db")
            context.deleteDatabase("webviewCookiesChromium.db")
            context.deleteDatabase("webviewCookiesChromiumPrivate.db")
            database.historyDao().clear()
        }
    }

    private suspend fun clearCookies() = clearAllCookies(CookieManager.getInstance())
}

internal suspend fun clearAllCookies(
    manager: CookieManager,
    timeoutMs: Long = 5_000L,
) {
    val completed = withTimeoutOrNull(timeoutMs) {
        suspendCancellableCoroutine<Unit> { continuation ->
            manager.removeAllCookies {
                if (continuation.isActive) continuation.resume(Unit)
            }
        }
    }
    if (completed == null) AppLog.w("Cookie removal timed out")
    manager.flush()
}
