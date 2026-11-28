package com.lovelev.mediadock.data.quark

import android.net.Uri
import androidx.annotation.Keep
import com.lovelev.mediadock.data.log.AppLog
import com.lovelev.mediadock.data.webdav.WebDavException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * 夸克网盘网页接口的最小客户端（非官方接口，接口变更时只影响夸克源）。
 *
 * 只做三件事：列目录、取下载直链、校验 cookie。鉴权靠浏览器登录后的 Cookie；
 * 服务端会轮换 `__puus` / `__pus`，每次响应后写回，否则一段时间后登录失效。
 *
 * 错误统一映射成 [WebDavException]，让扫描引擎沿用既有的 401/429 不重试语义。
 */
class QuarkClient(
    private val http: OkHttpClient,
    cookie: String,
    private val onCookieRotated: suspend (String) -> Unit = {},
) {

    data class Node(
        val fid: String,
        val name: String,
        val isDirectory: Boolean,
        val sizeBytes: Long?,
        val modifiedMs: Long?,
    )

    private val jar: MutableMap<String, String> = parseCookie(cookie).toMutableMap()
    private var lastRequestAtMs: Long = 0L

    init {
        if (jar.isEmpty()) throw WebDavException.Config("Cookie 为空")
    }

    /** 校验 cookie：返回昵称；失败抛 [WebDavException.Unauthorized]。 */
    suspend fun memberNickname(): String? {
        val data = request(
            method = "GET",
            path = "/member",
            params = mapOf(
                "fetch_subscribe" to "false",
                "_ch" to "home",
                "fetch_identity" to "false",
            ),
        )
        return data.optJSONObject("data")
            ?.optString("nickname")
            ?.takeIf { it.isNotBlank() }
    }

    /** 列一个目录；自动翻页。 */
    suspend fun listDir(fid: String): List<Node> {
        val out = mutableListOf<Node>()
        var page = 1
        while (true) {
            val data = request(
                method = "GET",
                path = "/file/sort",
                params = mapOf(
                    "pdir_fid" to fid,
                    "_page" to page.toString(),
                    "_size" to PAGE_SIZE.toString(),
                    "_fetch_total" to "1",
                    "fetch_all_file" to "1",
                    "fetch_risk_file_name" to "1",
                    "_sort" to "file_type:asc,file_name:asc",
                ),
            )
            val list = data.optJSONObject("data")?.optJSONArray("list") ?: break
            for (index in 0 until list.length()) {
                val item = list.optJSONObject(index) ?: continue
                val name = unescapeHtml(item.optString("file_name"))
                if (name.isBlank()) continue
                // 夸克：file=1 是文件，file=0 是目录
                val isFile = item.optInt("file", 1) == 1
                out += Node(
                    fid = item.optString("fid"),
                    name = name,
                    isDirectory = !isFile,
                    sizeBytes = item.optLong("size", 0L).takeIf { it > 0L },
                    modifiedMs = item.optLong("updated_at", 0L).takeIf { it > 0L },
                )
            }
            val total = data.optJSONObject("metadata")?.optLong("_total", 0L) ?: 0L
            if (list.length() < PAGE_SIZE || page * PAGE_SIZE >= total) break
            page += 1
        }
        return out
    }

    /**
     * 视频 fid → 可播放地址。
     *
     * 优先走网页播放器的转码接口（`/file/v2/play/project`）：`/file/download` 返回的
     * 直链在 CDN 上会对非浏览器请求返回 412，转码地址没有这个问题（OpenList 同样做法）。
     */
    suspend fun playUrl(fid: String): String? = transcodeUrl(fid) ?: downloadUrl(fid)

    private suspend fun transcodeUrl(fid: String): String? {
        val body = JSONObject()
            .put("fid", fid)
            .put("resolutions", "low,normal,high,super,2k,4k")
            .put("supports", "fmp4_av,m3u8,dolby_vision")
            .toString()
        val data = runCatching { request("POST", "/file/v2/play/project", body = body) }.getOrNull()
            ?: return null
        val list = data.optJSONObject("data")?.optJSONArray("video_list") ?: return null
        for (index in 0 until list.length()) {
            val url = list.optJSONObject(index)
                ?.optJSONObject("video_info")
                ?.optString("url")
                ?.takeIf { it.startsWith("http") }
            if (url != null) return url
        }
        return null
    }

    /** 文件 fid → 带时效的直链。 */
    suspend fun downloadUrl(fid: String): String? {
        val data = request(
            method = "POST",
            path = "/file/download",
            body = JSONObject().put("fids", JSONArray().put(fid)).toString(),
        )
        val payload = data.opt("data")
        val array = when (payload) {
            is JSONArray -> payload
            is JSONObject -> payload.optJSONArray("list") ?: payload.optJSONArray("fids")
            else -> null
        }
        return array?.optJSONObject(0)
            ?.optString("download_url")
            ?.takeIf { it.startsWith("http") }
    }

    /** 从 [rootFid] 起按路径（`a/b/c`）走，返回目标目录或文件的 fid。 */
    suspend fun resolveFid(rootFid: String, path: String): String? {
        var current = rootFid
        for (part in path.replace('\\', '/').split('/').filter { it.isNotBlank() }) {
            val match = listDir(current).firstOrNull { it.name == part } ?: return null
            current = match.fid
        }
        return current
    }

    // ---------- 底层 ----------

    private suspend fun request(
        method: String,
        path: String,
        params: Map<String, String> = emptyMap(),
        body: String? = null,
    ): JSONObject {
        val base = (BASE + path).toHttpUrlOrNull()
            ?: throw WebDavException.Config("夸克接口地址无效")
        val url = base.newBuilder()
            .addQueryParameter("pr", "ucpro")
            .addQueryParameter("fr", "pc")
            .apply { params.forEach { (k, v) -> addQueryParameter(k, v) } }
            .build()

        val result = withContext(Dispatchers.IO) {
            throttle()
            val request = Request.Builder()
                .url(url)
                .header("Cookie", cookieString())
                .header("Accept", "application/json, text/plain, */*")
                .header("Referer", REFERER + "/")
                .header("Origin", REFERER)
                .header("User-Agent", USER_AGENT)
                .apply {
                    if (method == "POST") {
                        post(
                            (body ?: "{}").toRequestBody(
                                "application/json;charset=UTF-8".toMediaType(),
                            ),
                        )
                    }
                }
                .build()

            http.newCall(request).execute().use { resp ->
                val rotated = absorbCookies(resp.headers("Set-Cookie"))
                val text = resp.body?.string().orEmpty()
                if (resp.code == 401 || resp.code == 403) {
                    throw WebDavException.Unauthorized()
                }
                if (resp.code >= 500) {
                    throw WebDavException.Network(IOException("HTTP ${resp.code}"))
                }
                if (resp.code >= 400) {
                    throw WebDavException.Http(resp.code, text.take(200))
                }
                val json = runCatching { JSONObject(text) }.getOrNull()
                    ?: throw WebDavException.Malformed(text.take(200))
                val status = json.optInt("status", 0)
                val code = json.optInt("code", 0)
                if (status >= 400 || code != 0) {
                    val message = json.optString("message")
                        .ifBlank { json.optString("error") }
                        .ifBlank { "code=$code status=$status" }
                    if (status == 401 || status == 403 || code == AUTH_CODE) {
                        throw WebDavException.Unauthorized()
                    }
                    throw WebDavException.Http(status.takeIf { it >= 400 } ?: 500, message)
                }
                json to rotated
            }
        }

        result.second?.let { changed ->
            jar.putAll(changed)
            runCatching { onCookieRotated(cookieString()) }
                .onFailure { AppLog.d("quark", "cookie 回写失败: ${it.message}") }
        }
        return result.first
    }

    private fun throttle() {
        val wait = MIN_INTERVAL_MS - (System.currentTimeMillis() - lastRequestAtMs)
        if (wait > 0) {
            // 夸克对高频请求敏感，列目录时保持一点间隔
            Thread.sleep(wait)
        }
        lastRequestAtMs = System.currentTimeMillis()
    }

    private fun absorbCookies(setCookies: List<String>): Map<String, String>? {
        val changed = mutableMapOf<String, String>()
        setCookies.forEach { line ->
            val pair = line.substringBefore(';').trim()
            val eq = pair.indexOf('=')
            if (eq <= 0) return@forEach
            val key = pair.substring(0, eq).trim()
            val value = pair.substring(eq + 1).trim()
            if ((key == "__puus" || key == "__pus") && jar[key] != value) {
                changed[key] = value
            }
        }
        return changed.ifEmpty { null }
    }

    private fun cookieString(): String = jar.entries.joinToString("; ") { "${it.key}=${it.value}" }

    companion object {
        private const val BASE = "https://drive.quark.cn/1/clouddrive"
        private const val REFERER = "https://pan.quark.cn"
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) quark-cloud-drive/2.5.20 Chrome/100.0.4896.160 " +
                "Electron/18.3.5.4-b478491100 Safari/537.36 Channel/pckk_other_ch"
        private const val PAGE_SIZE = 100
        private const val MIN_INTERVAL_MS = 250L
        private const val AUTH_CODE = 31001

        /** 播放直链需要的请求头（CDN 会校验来源，必要时也校验 Cookie）。 */
        fun mediaHeaders(cookie: String): Map<String, String> = buildMap {
            put("User-Agent", USER_AGENT)
            put("Referer", "$REFERER/")
            put("Origin", REFERER)
            if (cookie.isNotBlank()) put("Cookie", cookie)
        }

        fun parseCookie(text: String): Map<String, String> {
            val jar = LinkedHashMap<String, String>()
            text.split(';').forEach { part ->
                val trimmed = part.trim()
                val eq = trimmed.indexOf('=')
                if (eq <= 0) return@forEach
                val key = trimmed.substring(0, eq).trim()
                if (key.isNotEmpty()) jar[key] = trimmed.substring(eq + 1).trim()
            }
            return jar
        }

        /** 夸克接口会把片名做 HTML 转义，恢复成普通文本。 */
        fun unescapeHtml(value: String): String {
            if (!value.contains('&')) return value
            return runCatching {
                android.text.Html.fromHtml(
                    value,
                    android.text.Html.FROM_HTML_MODE_LEGACY,
                ).toString()
            }.getOrDefault(value)
        }

        /** 只用于单元测试拼装请求的辅助。 */
        @Keep
        internal fun headerPreview(): String = Uri.encode(USER_AGENT)
    }
}
