package com.screen.browser.browser

import com.screen.browser.data.SearchEngine
import java.net.URLEncoder

object UrlUtils {

    private val COMMON_TLDS = setOf(
        "com", "org", "net", "io", "dev", "app", "ai", "co", "me", "info", "biz",
        "edu", "gov", "mil", "int", "xyz", "site", "online", "store", "tech", "cloud",
        "page", "blog", "news", "shop", "design", "art", "live", "tv", "fm", "gg",
        "to", "cc", "ws", "name", "pro", "mobi", "asia", "cat", "jobs", "travel",
        "tel", "museum", "aero", "coop", "health", "world", "space", "website",
        "digital", "studio", "agency", "media", "network", "systems", "solutions",
        "software", "codes", "run", "sh", "ly", "be", "it", "fr", "de", "es", "nl",
        "se", "no", "dk", "fi", "pl", "cz", "at", "ch", "ie", "pt", "gr", "ru", "ua",
        "tr", "il", "in", "jp", "kr", "cn", "tw", "hk", "sg", "au", "nz", "ca", "us",
        "uk", "br", "mx", "ar", "cl", "za", "ng", "ke", "eg", "ma", "sa", "ae", "pk",
        "bd", "lk", "np", "th", "vn", "id", "my", "ph",
    )

    private val IPV4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}(?::\\d{1,5})?(/.*)?$")
    private val HOST_LABEL = Regex("^[a-zA-Z0-9](?:[a-zA-Z0-9-]*[a-zA-Z0-9])?$")

    fun looksLikeUrl(input: String): Boolean {
        val value = input.trim()
        if (value.isEmpty() || value.any { it.isWhitespace() }) return false

        val lower = value.lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://") ||
            lower.startsWith("about:")
        ) {
            return true
        }
        if (IPV4.matches(value)) return true

        val hostPart = value
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .substringBefore(':')

        val labels = hostPart.split('.')
        if (labels.size < 2 || labels.any { !HOST_LABEL.matches(it) }) return false

        val tld = labels.last().lowercase()
        if (tld.length < 2) return false
        return tld in COMMON_TLDS || tld.length == 2
    }

    fun isWebUrl(input: String): Boolean = runCatching {
        java.net.URI(input).scheme?.lowercase()
    }.getOrNull() in setOf("http", "https")

    fun toUrlOrSearch(input: String, engine: SearchEngine): String {
        val value = input.trim()
        if (value.isEmpty()) return engine.homeUrl

        if (looksLikeUrl(value)) {
            val lower = value.lowercase()
            return if (lower.startsWith("http://") || lower.startsWith("https://") ||
                lower.startsWith("about:")
            ) {
                value
            } else {
                "https://$value"
            }
        }

        return engine.queryUrl + URLEncoder.encode(value, "UTF-8")
    }

    fun displayUrl(url: String): String = url
        .removePrefix("https://")
        .removePrefix("http://")
        .removePrefix("www.")
        .trimEnd('/')

    fun hostOf(url: String): String? = runCatching {
        java.net.URI(url).host
    }.getOrNull()?.removePrefix("www.")
}
