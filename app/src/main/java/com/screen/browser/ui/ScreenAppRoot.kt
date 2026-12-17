package com.screen.browser.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.screen.browser.AppLog
import com.screen.browser.BrowserViewModel
import com.screen.browser.Screen
import com.screen.browser.data.AppTheme
import com.screen.browser.ui.theme.ScreenTheme

@Composable
fun ScreenAppRoot(viewModel: BrowserViewModel) {
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    ScreenTheme(theme = settings.theme) {
        val screen by viewModel.screen.collectAsStateWithLifecycle()
        val tabs by viewModel.tabs.collectAsStateWithLifecycle()
        val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
        val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
        val history by viewModel.history.collectAsStateWithLifecycle()
        val debugLogs by viewModel.debugLogs.collectAsStateWithLifecycle()
        val hasCapturedLog by viewModel.hasCapturedLog.collectAsStateWithLifecycle()
        val crashReports by viewModel.crashReports.collectAsStateWithLifecycle()
        val burning by viewModel.burning.collectAsStateWithLifecycle()
        val findVisible by viewModel.findVisible.collectAsStateWithLifecycle()

        val context = LocalContext.current
        val view = LocalView.current
        val darkTheme = when (settings.theme) {
            AppTheme.Dark -> true
            AppTheme.Light -> false
            AppTheme.System -> isSystemInDarkTheme()
        }

        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }

        var dashboardTabId by remember { mutableStateOf<String?>(null) }
        val dashboardTab = tabs.firstOrNull { it.id == dashboardTabId }

        BackHandler(enabled = !burning) {
            if (!viewModel.onBack()) (context as? Activity)?.finish()
        }

        LaunchedEffect(screen, activeTab) {
            if (screen == Screen.Browser && activeTab == null) {
                viewModel.navigate(Screen.Home)
            }
        }

        Box(Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = screen,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "screen",
            ) { target ->
                when (target) {
                    Screen.Home -> HomeScreen(
                        favorites = bookmarks,
                        trackerBlocking = settings.trackerBlocking,
                        httpsOnly = settings.httpsOnly,
                        onSearch = viewModel::openSearch,
                        onOpenBookmark = viewModel::openBookmark,
                        onSettings = { viewModel.navigate(Screen.Settings) },
                        onFire = viewModel::fire,
                        onBookmarks = { viewModel.navigate(Screen.Bookmarks) },
                        onHistory = { viewModel.navigate(Screen.History) },
                    )

                    Screen.Browser -> {
                        val tab = activeTab
                        if (tab == null) {
                            HomeScreen(
                                favorites = bookmarks,
                                trackerBlocking = settings.trackerBlocking,
                                httpsOnly = settings.httpsOnly,
                                onSearch = viewModel::openSearch,
                                onOpenBookmark = viewModel::openBookmark,
                                onSettings = { viewModel.navigate(Screen.Settings) },
                                onFire = viewModel::fire,
                                onBookmarks = { viewModel.navigate(Screen.Bookmarks) },
                                onHistory = { viewModel.navigate(Screen.History) },
                            )
                        } else {
                            val tabIndex = (tabs.indexOfFirst { it.id == tab.id } + 1)
                                .coerceAtLeast(1)
                            BrowserScreen(
                                tab = tab,
                                tabIndex = tabIndex,
                                tabCount = tabs.size,
                                findVisible = findVisible,
                                onBack = viewModel::goBack,
                                onForward = viewModel::goForward,
                                onReload = viewModel::reload,
                                onStop = viewModel::stopLoading,
                                onOmniboxSubmit = viewModel::submitOmnibox,
                                onOpenDashboard = { dashboardTabId = tab.id },
                                onTabs = { viewModel.navigate(Screen.Tabs) },
                                onFire = viewModel::fire,
                                onBookmark = viewModel::addBookmark,
                                onOpenBookmarks = { viewModel.navigate(Screen.Bookmarks) },
                                onOpenHistory = { viewModel.navigate(Screen.History) },
                                onOpenSettings = { viewModel.navigate(Screen.Settings) },
                                onToggleDesktop = {
                                    viewModel.setDesktopMode(!settings.desktopMode)
                                },
                                onFind = { viewModel.findInPage("") },
                                onFindQuery = viewModel::findInPage,
                                onFindNext = viewModel::findNext,
                                onCloseFind = viewModel::closeFind,
                                onLoadInsecure = { viewModel.loadInsecureFallback(tab.id) },
                                onDismissInsecure = { viewModel.dismissInsecureFallback(tab.id) },
                                webContent = { modifier ->
                                    key(tab.id) {
                                        AndroidView(
                                            factory = {
                                                val webView = viewModel.webViewFor(tab.id, context)
                                                if (webView == null) {
                                                    AppLog.w(
                                                        "WebView fallback during composition: tab=${tab.id}",
                                                    )
                                                }
                                                webView ?: View(context)
                                            },
                                            modifier = modifier,
                                        )
                                    }
                                },
                            )
                        }
                    }

                    Screen.Tabs -> TabSwitcherScreen(
                        tabs = tabs,
                        activeTabId = activeTab?.id,
                        onSelect = viewModel::selectTab,
                        onClose = viewModel::closeTab,
                        onNewTab = { viewModel.openNewTab() },
                        onDone = {
                            viewModel.navigate(
                                if (tabs.isEmpty()) Screen.Home else Screen.Browser,
                            )
                        },
                        onCloseAll = viewModel::closeAllTabs,
                    )

                    Screen.Settings -> SettingsScreen(
                        settings = settings,
                        onBack = {
                            viewModel.navigate(
                                if (tabs.isEmpty()) Screen.Home else Screen.Browser,
                            )
                        },
                        onTrackerBlocking = viewModel::setTrackerBlocking,
                        onHttpsOnly = viewModel::setHttpsOnly,
                        onSearchEngine = viewModel::setSearchEngine,
                        onClearOnExit = viewModel::setClearOnExit,
                        onTheme = viewModel::setTheme,
                        onClearData = viewModel::fire,
                        onOpenDebugLog = { viewModel.navigate(Screen.DebugLog) },
                        onWebViewDebugging = viewModel::setWebViewDebugging,
                        onLogCapture = viewModel::setLogCapture,
                        hasCapturedLog = hasCapturedLog,
                        onShareCapturedLog = viewModel::shareCapturedLog,
                        onClearCapturedLog = viewModel::clearCapturedLog,
                        crashReportCount = crashReports.size,
                        onOpenCrashReports = { viewModel.navigate(Screen.CrashReports) },
                    )

                    Screen.DebugLog -> DebugLogScreen(
                        entries = debugLogs,
                        onBack = { viewModel.navigate(Screen.Settings) },
                        onClear = viewModel::clearDebugLog,
                    )

                    Screen.CrashReports -> CrashReportsScreen(
                        reports = crashReports,
                        onBack = { viewModel.navigate(Screen.Settings) },
                        onShare = viewModel::shareCrashReport,
                        onClear = viewModel::clearCrashReports,
                    )

                    Screen.Bookmarks -> BookmarksScreen(
                        bookmarks = bookmarks,
                        onBack = {
                            viewModel.navigate(
                                if (tabs.isEmpty()) Screen.Home else Screen.Browser,
                            )
                        },
                        onOpen = viewModel::openBookmark,
                        onDelete = viewModel::removeBookmark,
                        onClearAll = viewModel::clearBookmarks,
                    )

                    Screen.History -> HistoryScreen(
                        history = history,
                        onBack = {
                            viewModel.navigate(
                                if (tabs.isEmpty()) Screen.Home else Screen.Browser,
                            )
                        },
                        onOpen = { entry -> viewModel.openUrl(entry.url) },
                        onDelete = viewModel::removeHistory,
                        onClearAll = viewModel::clearHistory,
                    )
                }
            }

            FireOverlay(
                visible = burning,
                onFinished = viewModel::finishFireAnimation,
            )

            if (dashboardTab != null) {
                PrivacyDashboardSheet(
                    tab = dashboardTab,
                    onDismiss = { dashboardTabId = null },
                    onToggleProtection = { enabled ->
                        viewModel.toggleSiteProtection(enabled)
                        dashboardTabId = null
                    },
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
