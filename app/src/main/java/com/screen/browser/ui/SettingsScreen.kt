package com.screen.browser.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.screen.browser.BuildConfig
import com.screen.browser.data.AppSettings
import com.screen.browser.data.AppTheme
import com.screen.browser.data.SearchEngine

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onTrackerBlocking: (Boolean) -> Unit,
    onHttpsOnly: (Boolean) -> Unit,
    onSearchEngine: (SearchEngine) -> Unit,
    onClearOnExit: (Boolean) -> Unit,
    onTheme: (AppTheme) -> Unit,
    onClearData: () -> Unit,
    onOpenDebugLog: () -> Unit,
    onWebViewDebugging: (Boolean) -> Unit,
    onLogCapture: (Boolean) -> Unit,
    hasCapturedLog: Boolean,
    onShareCapturedLog: () -> Unit,
    onClearCapturedLog: () -> Unit,
    crashReportCount: Int,
    onOpenCrashReports: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme

    Scaffold(
        containerColor = colors.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Settings",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.onSurface,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onSurface,
                ),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 4.dp,
                bottom = 32.dp,
            ),
        ) {
            item { SectionHeader("PRIVACY") }
            item {
                SettingSwitchRow(
                    icon = Icons.Rounded.Shield,
                    title = "Block trackers",
                    subtitle = "Stop known third-party trackers from loading",
                    checked = settings.trackerBlocking,
                    onCheckedChange = onTrackerBlocking,
                )
            }
            item {
                SettingSwitchRow(
                    icon = Icons.Rounded.Lock,
                    title = "HTTPS only",
                    subtitle = "Upgrade insecure links and refuse plain HTTP",
                    checked = settings.httpsOnly,
                    onCheckedChange = onHttpsOnly,
                )
            }

            item { SectionHeader("SEARCH ENGINE") }
            items(SearchEngine.entries.size) { index ->
                val engine = SearchEngine.entries[index]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSearchEngine(engine) }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = engine.label,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    RadioButton(
                        selected = settings.searchEngine == engine,
                        onClick = { onSearchEngine(engine) },
                    )
                }
            }

            item { SectionHeader("DATA") }
            item {
                SettingSwitchRow(
                    icon = Icons.Rounded.LocalFireDepartment,
                    title = "Clear data on exit",
                    subtitle = "Burn tabs, cookies and history when you leave",
                    checked = settings.clearOnExit,
                    onCheckedChange = onClearOnExit,
                )
            }
            item {
                OutlinedButton(
                    onClick = onClearData,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, colors.primary.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFireDepartment,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = "Clear browsing data now",
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                }
            }

            item { SectionHeader("APPEARANCE") }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppTheme.entries.forEach { theme ->
                            FilterChip(
                                selected = settings.theme == theme,
                                onClick = { onTheme(theme) },
                                label = {
                                    Text(
                                        text = theme.label,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = colors.primary.copy(alpha = 0.18f),
                                    selectedLabelColor = colors.primary,
                                ),
                            )
                        }
                    }
                }
            }

            if (BuildConfig.DEBUG) {
                item { SectionHeader("DEBUG") }
                item {
                    SettingSwitchRow(
                        icon = Icons.Rounded.BugReport,
                        title = "WebView debugger",
                        subtitle = "Enable Chrome DevTools remote debugging",
                        checked = settings.webViewDebugging,
                        onCheckedChange = onWebViewDebugging,
                    )
                }
                item {
                    SettingSwitchRow(
                        icon = Icons.Rounded.Description,
                        title = "Capture logs",
                        subtitle = "Write debug events to a local file",
                        checked = settings.logCapture,
                        onCheckedChange = onLogCapture,
                    )
                }
                item {
                    SettingActionRow(
                        icon = Icons.Rounded.Share,
                        title = "Share captured log",
                        subtitle = if (hasCapturedLog) {
                            "Send the local log file"
                        } else {
                            "No captured log yet"
                        },
                        enabled = hasCapturedLog,
                        onClick = onShareCapturedLog,
                    )
                }
                item {
                    SettingActionRow(
                        icon = Icons.Rounded.Delete,
                        title = "Clear captured log",
                        subtitle = "Delete the local log file",
                        enabled = hasCapturedLog,
                        onClick = onClearCapturedLog,
                    )
                }
                item {
                    SettingActionRow(
                        icon = Icons.Rounded.BugReport,
                        title = "Debug log",
                        subtitle = "Recent in-app events, kept in memory",
                        onClick = onOpenDebugLog,
                    )
                }
            }

            item { SectionHeader("SUPPORT") }
            item {
                SettingActionRow(
                    icon = Icons.Rounded.BugReport,
                    title = "Crash reports",
                    subtitle = when (crashReportCount) {
                        0 -> "No local crash reports"
                        1 -> "1 local crash report"
                        else -> "$crashReportCount local crash reports"
                    },
                    onClick = onOpenCrashReports,
                )
            }

            item { SectionHeader("ABOUT") }
            item {
                Column(Modifier.padding(vertical = 6.dp)) {
                    AboutRow("Version", BuildConfig.VERSION_NAME)
                    AboutRow("Engine", "Android WebView")
                    AboutRow("Blocklist", "Bundled tracker domains")
                    AboutRow("License", "MIT · fonts SIL OFL")
                }
            }

            item {
                HorizontalDivider(
                    modifier = Modifier.padding(top = 14.dp),
                    color = colors.outline.copy(alpha = 0.5f),
                )
                Text(
                    text = "5cr33n never creates an account and does not sync browsing data. Everything stays on this device until you burn it.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.padding(top = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 24.dp, bottom = 8.dp),
    )
}

@Composable
private fun SettingSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val primary = if (enabled) colors.onSurface else colors.onSurface.copy(alpha = 0.38f)
    val secondary = if (enabled) {
        colors.onSurfaceVariant
    } else {
        colors.onSurfaceVariant.copy(alpha = 0.38f)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = secondary,
            modifier = Modifier.size(19.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = primary,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = secondary,
            )
        }
    }
}

@Composable
private fun AboutRow(label: String, value: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 7.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            color = colors.onSurface,
        )
    }
}
