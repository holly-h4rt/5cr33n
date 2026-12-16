package com.screen.browser.privacy

import android.content.Context

/**
 * Blocks known third-party tracker hosts. The blocklist is a set of registrable
 * domains; a request matches when its host equals a listed domain or is a
 * subdomain of one.
 */
class TrackerBlocker(private val domains: Set<String> = emptySet()) {

    constructor(context: Context) : this(loadDomains(context))

    fun shouldBlock(pageHost: String?, requestHost: String?): Boolean {
        if (pageHost.isNullOrBlank() || requestHost.isNullOrBlank()) return false

        val request = normalize(requestHost)
        if (!isListed(request)) return false

        val pageDomain = registrableDomain(pageHost)
        val requestDomain = registrableDomain(request)
        return pageDomain != requestDomain
    }

    fun isListed(host: String): Boolean {
        var candidate = normalize(host)
        while (candidate.isNotEmpty()) {
            if (candidate in domains) return true
            val dot = candidate.indexOf('.')
            if (dot < 0) return false
            candidate = candidate.substring(dot + 1)
        }
        return false
    }

    fun domainCount(): Int = domains.size

    companion object {
        private val MULTI_PART_SUFFIXES = setOf(
            "co.uk", "org.uk", "ac.uk", "gov.uk", "me.uk", "ltd.uk", "plc.uk",
            "co.jp", "ne.jp", "or.jp", "co.kr", "co.in", "co.nz", "net.nz", "org.nz",
            "com.au", "net.au", "org.au", "com.br", "com.mx", "com.ar", "com.co",
            "com.tr", "com.cn", "com.tw", "com.hk", "com.sg", "com.pl", "com.ua",
            "co.za", "co.il", "co.id", "co.th", "com.my", "com.ph", "com.vn",
            "com.pk", "com.bd", "com.sa", "com.eg", "com.ng", "com.ke",
        )

        fun normalize(host: String): String =
            host.trim().lowercase().substringBefore(':').removeSuffix(".")

        fun registrableDomain(host: String): String {
            val normalized = normalize(host)
            val labels = normalized.split('.').filter { it.isNotEmpty() }
            if (labels.size <= 2) return labels.joinToString(".")
            if (labels.all { it.toIntOrNull() != null }) return normalized

            val lastTwo = labels.takeLast(2).joinToString(".")
            return if (lastTwo in MULTI_PART_SUFFIXES && labels.size >= 3) {
                labels.takeLast(3).joinToString(".")
            } else {
                lastTwo
            }
        }

        fun loadDomains(context: Context): Set<String> {
            val domains = HashSet<String>(2048)
            runCatching {
                context.assets.open("blocklist.txt").bufferedReader().useLines { lines ->
                    lines.forEach { raw ->
                        val entry = raw.substringBefore('#').trim().lowercase()
                            .removePrefix("||")
                            .substringBefore('^')
                            .substringBefore('/')
                            .removePrefix(".")
                        if (entry.isNotEmpty() && entry.contains('.') && entry.none { it.isWhitespace() }) {
                            domains += entry
                        }
                    }
                }
            }
            return domains
        }
    }
}
