package com.lovelev.mediadock.data.douban

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException

/** 豆瓣的一条候选（来自 suggest 接口：id / 片名 / 年份 / 海报）。 */
data class DoubanSubject(
    val id: String,
    val title: String,
    val year: Int?,
    val posterUrl: String?,
)

class DoubanException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * 豆瓣搜索（只读公开接口）。
 *
 * 用 `movie.douban.com/j/subject_suggest` —— 返回 JSON，不需要登录；
 * 详情页有反爬，这里**不抓详情**，只用片名/年份/海报。
 * 站点随时可能收紧，失败时抛 [DoubanException]，不重试。
 */
class DoubanClient(private val client: OkHttpClient) {

    suspend fun suggest(query: String): List<DoubanSubject> = withContext(Dispatchers.IO) {
        val keyword = query.trim()
        if (keyword.isEmpty()) return@withContext emptyList()
        val url = "https://movie.douban.com/j/subject_suggest".toHttpUrl().newBuilder()
            .addQueryParameter("q", keyword)
            .build()
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "https://movie.douban.com/")
            .build()
        val body = try {
            client.newCall(request).execute().use { response ->
                if (response.code == 403) {
                    throw DoubanException("豆瓣拒绝了请求（可能被风控），稍后再试")
                }
                if (!response.isSuccessful) throw DoubanException("豆瓣返回 ${response.code}")
                response.body?.string().orEmpty()
            }
        } catch (e: DoubanException) {
            throw e
        } catch (e: IOException) {
            throw DoubanException("连不上豆瓣：${e.message ?: "网络异常"}", e)
        }

        val array = runCatching { JSONArray(body) }.getOrNull()
            ?: throw DoubanException("豆瓣返回的内容无法解析")
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                val title = item.optString("title").takeIf { it.isNotBlank() } ?: continue
                add(
                    DoubanSubject(
                        id = id,
                        title = title,
                        year = item.optString("year").toIntOrNull()
                            ?: item.optInt("year", 0).takeIf { it > 0 },
                        posterUrl = item.optString("img").takeIf { it.startsWith("http") },
                    ),
                )
            }
        }
    }

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0 Mobile Safari/537.36"
    }
}
