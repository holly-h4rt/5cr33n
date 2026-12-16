package com.screen.browser.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tab
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.screen.browser.R
import com.screen.browser.browser.TabSnapshot
import com.screen.browser.ui.components.GradeBadge
import com.screen.browser.ui.theme.Flame
import com.screen.browser.ui.theme.Mint

@Composable
fun BrowserScreen(
    tab: TabSnapshot,
    tabIndex: Int,
    tabCount: Int,
    findVisible: Boolean,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onStop: () -> Unit,
    onOmniboxSubmit: (String) -> Unit,
    onOpenDashboard: () -> Unit,
    onTabs: () -> Unit,
    onFire: () -> Unit,
    onBookmark: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleDesktop: () -> Unit,
    onFind: () -> Unit,
    onFindQuery: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCloseFind: () -> Unit,
    onLoadInsecure: () -> Unit,
    onDismissInsecure: () -> Unit,
    webContent: @Composable (Modifier) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var omnibox by remember(tab.id) { mutableStateOf(tab.url) }
    var editing by remember { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    LaunchedEffect(tab.id) {
        editing = false
        omnibox = tab.url
    }
    LaunchedEffect(tab.url, editing) {
        if (!editing) omnibox = tab.url
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        Column(modifier = Modifier.background(colors.surface)) {
            if (tab.progress in 1..99) {
                LinearProgressIndicator(
                    progress = { tab.progress / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = colors.primary,
                    trackColor = Color.Transparent,
                )
            } else {
                Spacer(Modifier.height(2.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(23.dp),
                    color = colors.surfaceVariant,
                    border = BorderStroke(1.dp, colors.outline.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (tab.isHttps) Icons.Rounded.Lock else Icons.Rounded.Public,
                            contentDescription = null,
                            tint = if (tab.isHttps) Mint else colors.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        BasicTextField(
                            value = omnibox,
                            onValueChange = {
                                omnibox = it
                                editing = true
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = colors.onSurface,
                                fontSize = 13.sp,
                            ),
                            cursorBrush = SolidColor(colors.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(
                                onGo = {
                                    onOmniboxSubmit(omnibox)
                                    editing = false
                                    keyboard?.hide()
                                    focusManager.clearFocus()
                                },
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .onFocusChanged { focus -> editing = focus.isFocused }
                                .testTag("omnibox"),
                        )
                    }
                }

                Spacer(Modifier.width(8.dp))

                GradeBadge(grade = tab.grade, onClick = onOpenDashboard)
            }

            if (findVisible) {
                FindBar(
                    onQuery = onFindQuery,
                    onNext = onFindNext,
                    onClose = onCloseFind,
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            webContent(Modifier.fillMaxSize())
        }

        Surface(color = colors.surface, tonalElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .height(56.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ToolbarIcon(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    description = stringResource(R.string.action_back),
                    enabled = tab.canGoBack,
                    onClick = onBack,
                )
                ToolbarIcon(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    description = stringResource(R.string.action_forward),
                    enabled = tab.canGoForward,
                    onClick = onForward,
                )
                ToolbarIcon(
                    icon = if (tab.progress in 1..99) Icons.Rounded.Close else Icons.Rounded.Refresh,
                    description = stringResource(
                        if (tab.progress in 1..99) R.string.action_stop else R.string.action_reload,
                    ),
                    onClick = { if (tab.progress in 1..99) onStop() else onReload() },
                )

                IconButton(onClick = onTabs) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tab,
                            contentDescription = stringResource(R.string.action_tabs),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = colors.primary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .defaultMinSize(minWidth = 15.dp, minHeight = 15.dp),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 3.dp),
                            ) {
                                Text(
                                    text = "$tabIndex/$tabCount",
                                    color = colors.onPrimary,
                                    fontSize = 8.sp,
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }

                ToolbarIcon(
                    icon = Icons.Rounded.LocalFireDepartment,
                    description = stringResource(R.string.action_fire),
                    tint = Flame,
                    onClick = onFire,
                )

                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Menu",
                            tint = colors.onSurfaceVariant,
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        MenuItem(Icons.Rounded.BookmarkAdd, "Bookmark this page") {
                            menuOpen = false
                            onBookmark()
                        }
                        MenuItem(Icons.Rounded.Bookmarks, stringResource(R.string.action_bookmarks)) {
                            menuOpen = false
                            onOpenBookmarks()
                        }
                        MenuItem(Icons.Rounded.History, stringResource(R.string.action_history)) {
                            menuOpen = false
                            onOpenHistory()
                        }
                        MenuItem(Icons.Rounded.FindInPage, "Find in page") {
                            menuOpen = false
                            onFind()
                        }
                        MenuItem(Icons.Rounded.DesktopWindows, "Desktop site") {
                            menuOpen = false
                            onToggleDesktop()
                        }
                        MenuItem(Icons.Rounded.Settings, stringResource(R.string.action_settings)) {
                            menuOpen = false
                            onOpenSettings()
                        }
                    }
                }
            }
        }
    }

    if (tab.insecureFallbackUrl != null) {
        AlertDialog(
            onDismissRequest = onDismissInsecure,
            title = { Text(stringResource(R.string.https_fallback_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.https_fallback_message,
                        tab.insecureFallbackUrl.orEmpty(),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onLoadInsecure) {
                    Text(stringResource(R.string.https_fallback_load))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissInsecure) {
                    Text(stringResource(R.string.https_fallback_cancel))
                }
            },
        )
    }
}

@Composable
private fun ToolbarIcon(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    IconButton(onClick = onClick, enabled = enabled) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else MaterialTheme.colorScheme.outline,
            modifier = Modifier.size(23.dp),
        )
    }
}

@Composable
private fun MenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = { Text(label, style = MaterialTheme.typography.bodyMedium) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(19.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        onClick = onClick,
    )
}

@Composable
private fun FindBar(
    onQuery: (String) -> Unit,
    onNext: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val colors = MaterialTheme.colorScheme

    Surface(color = colors.surfaceVariant) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BasicTextField(
                value = query,
                onValueChange = {
                    query = it
                    onQuery(it)
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.onSurface),
                cursorBrush = SolidColor(colors.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onNext(true) }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("find-field"),
                decorationBox = { inner ->
                    if (query.isEmpty()) {
                        Text(
                            text = "Find in page",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                    }
                    inner()
                },
            )
            IconButton(onClick = { onNext(false) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Previous match",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = { onNext(true) }) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "Next match",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.action_close),
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
