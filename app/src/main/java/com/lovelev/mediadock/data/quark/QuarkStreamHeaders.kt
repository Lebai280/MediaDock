package com.lovelev.mediadock.data.quark

import android.os.SystemClock

/**
 * 播放直链对应的请求头（UA / Referer），按 URL 内存登记、定时过期。
 *
 * 为什么要登记而不是靠源匹配：夸克给的是 CDN 直链，主机名和 API 完全不同，
 * 无法用「落在某个源的根下」来判断该加哪组头。解析直链时顺手登记，
 * 数据源打开该 URL 时取用。
 */
class QuarkStreamHeaders {

    private data class Entry(val headers: Map<String, String>, val expiresAtMs: Long)

    private val entries = object : LinkedHashMap<String, Entry>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > MAX_ENTRIES
    }

    @Synchronized
    fun register(url: String, headers: Map<String, String>, ttlMs: Long = DEFAULT_TTL_MS) {
        if (url.isBlank() || headers.isEmpty()) return
        entries[url] = Entry(headers, SystemClock.elapsedRealtime() + ttlMs)
    }

    @Synchronized
    fun forUrl(url: String): Map<String, String>? {
        val entry = entries[url] ?: return null
        if (entry.expiresAtMs < SystemClock.elapsedRealtime()) {
            entries.remove(url)
            return null
        }
        return entry.headers
    }

    private companion object {
        const val MAX_ENTRIES = 32
        const val DEFAULT_TTL_MS = 15 * 60_000L
    }
}
