package com.lovelev.mediadock.data.subtitle

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.URLEncoder
import java.util.zip.ZipInputStream

/**
 * SubHD 字幕源（网页抓取，无需客户端配置）。
 *
 * 只做两件事：搜索页里捞 `/a/<id>` 条目；详情页里找下载直链。
 * 站点改版或要求登录时抛 [SubtitleAuthException]，不重试。
 * 下载包若是 zip，取其中第一个字幕文件。
 */
class SubHdProvider(private val client: OkHttpClient) : SubtitleProvider {

    override val name: String = "SubHD"

    /** 无需客户端凭据；真正能不能下在服务端风控，失败时用错误信息提示。 */
    override suspend fun isConfigured(): Boolean = true

    override suspend fun search(
        query: String,
        year: Int?,
        season: Int?,
        episode: Int?,
        languages: String,
    ): List<SubtitleHit> = withContext(Dispatchers.IO) {
        val keyword = URLEncoder.encode(query, "UTF-8")
        val html = get("$BASE/search/$keyword")
        if (html.contains("登录") && !html.contains("/a/")) {
            throw SubtitleAuthException("SubHD 需要先在网页登录后再试")
        }
        Regex("""href="/a/(\d+)"[^>]*>(.*?)</a>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(html)
            .map { match ->
                SubtitleHit(
                    id = match.groupValues[1],
                    label = clean(match.groupValues[2]),
                    language = "zh-cn",
                    downloads = null,
                    release = null,
                )
            }
            .filter { it.label.isNotBlank() }
            .distinctBy { it.id }
            .take(30)
            .toList()
    }

    override suspend fun download(hit: SubtitleHit): SubtitleFile = withContext(Dispatchers.IO) {
        val detail = get("$BASE/a/${hit.id}")
        val href = DOWNLOAD_HREF.find(detail)?.groupValues?.get(1)
            ?: throw SubtitleException("这条字幕没有可用的下载地址")
        val url = if (href.startsWith("http")) href else BASE + href
        val (bytes, contentType) = getBytes(url)
        val isZip = contentType.contains("zip", ignoreCase = true) ||
            (bytes.size > 4 && bytes[0] == 'P'.code.toByte() && bytes[1] == 'K'.code.toByte())
        if (!isZip) {
            if (bytes.toString(Charsets.UTF_8).trimStart().startsWith("<")) {
                throw SubtitleAuthException("SubHD 下载需要登录，请先在网页登录后再试")
            }
            val name = "${safeName(hit.label)}.srt"
            return@withContext SubtitleFile(name, bytes)
        }
        val (entryName, entryBytes) = unzipFirstSubtitle(bytes)
            ?: throw SubtitleException("压缩包里没有字幕文件")
        SubtitleFile(safeName(entryName), entryBytes)
    }

    // ---------- 底层 ----------

    private fun get(url: String): String = try {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "$BASE/")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) {
                throw SubtitleAuthException("SubHD 拒绝了请求，可能需要在网页登录")
            }
            if (!response.isSuccessful) throw SubtitleException("SubHD 返回 ${response.code}")
            response.body?.string().orEmpty()
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SubtitleException) {
        throw e
    } catch (e: IOException) {
        throw SubtitleException("SubHD 连接失败：${e.message ?: "网络异常"}", e)
    }

    private fun getBytes(url: String): Pair<ByteArray, String> = try {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "$BASE/")
            .build()
        client.newCall(request).execute().use { response ->
            if (response.code == 401 || response.code == 403) {
                throw SubtitleAuthException("SubHD 下载需要登录")
            }
            if (!response.isSuccessful) throw SubtitleException("SubHD 下载返回 ${response.code}")
            val type = response.header("Content-Type").orEmpty()
            (response.body?.bytes() ?: ByteArray(0)) to type
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: SubtitleException) {
        throw e
    } catch (e: IOException) {
        throw SubtitleException("SubHD 连接失败：${e.message ?: "网络异常"}", e)
    }

    private fun unzipFirstSubtitle(bytes: ByteArray): Pair<String, ByteArray>? {
        ZipInputStream(bytes.inputStream()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                val lower = entry.name.lowercase()
                if (SUBTITLE_EXTENSIONS.any { lower.endsWith(".$it") }) {
                    val out = ByteArrayOutputStream()
                    zip.copyTo(out)
                    return entry.name.substringAfterLast('/') to out.toByteArray()
                }
                entry = zip.nextEntry
            }
        }
        return null
    }

    private fun clean(raw: String): String = raw
        .replace(Regex("<[^>]*>"), "")
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#39;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .trim()

    private fun safeName(label: String): String = label
        .substringBeforeLast('.')
        .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
        .take(60)
        .ifBlank { "subhd" }

    private companion object {
        const val BASE = "https://subhd.tv"
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/126.0 Mobile Safari/537.36"
        val DOWNLOAD_HREF = Regex(
            """href="([^"]*(?:/down/|d\.subhd\.tv|download)[^"]*)"""",
            RegexOption.IGNORE_CASE,
        )
        val SUBTITLE_EXTENSIONS = setOf("srt", "ass", "ssa", "vtt", "sub")
    }
}
