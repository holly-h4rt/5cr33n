package com.screen.browser.browser

import android.graphics.Bitmap
import com.screen.browser.privacy.PrivacyGrade
import com.screen.browser.privacy.PrivacyGradeCalculator

data class TabSnapshot(
    val id: String,
    val url: String,
    val title: String,
    val progress: Int,
    val canGoBack: Boolean,
    val canGoForward: Boolean,
    val isHttps: Boolean,
    val blockedDomains: List<String>,
    val protectionEnabled: Boolean,
    val insecureFallbackUrl: String?,
    val thumbnail: Bitmap?,
) {
    val blockedCount: Int get() = blockedDomains.size

    val grade: PrivacyGrade get() = PrivacyGradeCalculator.of(blockedCount)

    val displayTitle: String get() = title.ifBlank { UrlUtils.displayUrl(url) }

    val host: String get() = UrlUtils.hostOf(url) ?: UrlUtils.displayUrl(url)
}
