package com.screen.browser.privacy

import java.net.URI

/**
 * Rewrites http:// navigations to https:// for the current session. A host is only
 * allowed to load over HTTP after the user explicitly confirms the insecure fallback.
 */
class HttpsUpgrader {

    private val failedHosts = mutableSetOf<String>()

    fun upgrade(url: String): String? {
        if (!url.startsWith("http://", ignoreCase = true)) return null
        val host = hostOf(url) ?: return null
        if (host in failedHosts) return url
        return "https://" + url.substring("http://".length)
    }

    fun allowFallback(urlOrHost: String) {
        val host = hostOf(urlOrHost) ?: TrackerBlocker.normalize(urlOrHost)
        if (host.isNotEmpty()) failedHosts += host
    }

    fun hasFailed(urlOrHost: String): Boolean {
        val host = hostOf(urlOrHost) ?: TrackerBlocker.normalize(urlOrHost)
        return host in failedHosts
    }

    fun reset() = failedHosts.clear()

    private fun hostOf(url: String): String? =
        runCatching { URI(url).host?.lowercase() }.getOrNull()
            ?: runCatching { URI("http://$url").host?.lowercase() }.getOrNull()
}
