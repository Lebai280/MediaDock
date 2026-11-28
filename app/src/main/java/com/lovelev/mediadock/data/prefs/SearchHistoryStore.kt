package com.lovelev.mediadock.data.prefs

import android.content.Context

/**
 * 最近搜索词。只存文本，不做账号隔离——这是单用户本机应用。
 * 用不可见分隔符拼接，避免用户输入里出现分隔符时切错。
 */
class SearchHistoryStore(context: Context) {

    private val prefs = context.getSharedPreferences("search_history", Context.MODE_PRIVATE)

    fun load(): List<String> =
        prefs.getString(KEY_QUERIES, null)
            ?.split(SEPARATOR)
            ?.filter { it.isNotBlank() }
            ?: emptyList()

    fun save(queries: List<String>) {
        prefs.edit().putString(KEY_QUERIES, queries.joinToString(SEPARATOR)).apply()
    }

    private companion object {
        const val KEY_QUERIES = "recent_queries"
        const val SEPARATOR = "\u001f"
    }
}
