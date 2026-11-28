package com.lovelev.mediadock.data.quark

import androidx.annotation.Keep
import com.lovelev.mediadock.data.log.AppLog
import com.lovelev.mediadock.data.webdav.WebDavException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

/**
 * 夸克 TV 端客户端：列目录、取播放直链、续期 token。
 *
 * 与网页端的差别：网页端播放会跳转夸克客户端，拿不到媒体地址；TV 端返回的直链可直接播放。
 */
class QuarkTvClient(
    private val http: OkHttpClient,
    tokens: QuarkTvTokens,
    private val onTokens: suspend (QuarkTvTokens) -> Unit = {},
) {

    data class Node(
        val fid: String,
        val name: String,
        val isDirectory: Boolean,
        val sizeBytes: Long?,
        val modifiedMs: Long?,
    )

    @Volatile
    private var current: QuarkTvTokens = tokens

    /** 校验登录：返回昵称（可能为空）。 */
    suspend fun nickname(): String? {
        val data = request("GET", "/user", mapOf("method" to "user_info"))
        return data.optJSONObject("data")
            ?.optString("nickname")
            ?.takeIf { it.isNotBlank() }
    }

    suspend fun listDir(fid: String): List<Node> {
        val out = mutableListOf<Node>()
        var page = 0
        while (true) {
            val data = request(
                "GET",
                "/file",
                mapOf(
                    "method" to "list",
                    "parent_fid" to fid,
                    "order_by" to "3",
                    "desc" to "1",
                    "category" to "",
                    "source" to "",
                    "ex_source" to "",
                    "list_all" to "0",
                    "page_size" to PAGE_SIZE.toString(),
                    "page_index" to page.toString(),
                ),
            )
            val payload = data.optJSONObject("data") ?: break
            val files = payload.optJSONArray("files") ?: break
            for (index in 0 until files.length()) {
                val item = files.optJSONObject(index) ?: continue
                val name = item.optString("filename")
                if (name.isBlank()) continue
                out += Node(
                    fid = item.optString("fid"),
                    name = name,
                    isDirectory = item.optInt("isdir", 0) == 1,
                    sizeBytes = item.optLong("size", 0L).takeIf { it > 0L },
                    modifiedMs = item.optLong("updated_at", 0L).takeIf { it > 0L },
                )
            }
            val total = payload.optLong("total_count", 0L)
            if (files.length() < PAGE_SIZE || (page + 1L) * PAGE_SIZE >= total) break
            page++
        }
        return out
    }

    /** 文件 fid → 可播放直链（TV 端会给 CDN 地址，播放器跟随跳转即可）。 */
    suspend fun playUrl(fid: String, resolution: String? = null): String? {
        val data = request(
            "GET",
            "/file",
            mapOf(
                "method" to "download",
                "group_by" to "source",
                "fid" to fid,
                "resolution" to (resolution ?: "low,normal,high,super,2k,4k"),
                "support" to "dolby_vision",
            ),
        )
        return data.optJSONObject("data")
            ?.optString("download_url")
            ?.takeIf { it.startsWith("http") }
    }

    /** 一条转码分档。 */
    data class Variant(
        val resolution: String,
        val url: String,
        val width: Int,
        val height: Int,
        val bitrate: Long,
    )

    /**
     * 网页端的转码接口：`/file/v2/play/project`。
     *
     * TV 的 download 只返回原画，要真正分档只能走这里。这里用 TV 的 access_token 当 Bearer 试一次；
     * 接口不接受时返回空列表，由调用方回退原画。没有任何重试。
     */
    suspend fun transcodeVariants(fid: String): List<Variant> = withContext(Dispatchers.IO) {
        val body = JSONObject()
            .put("fid", fid)
            .put("resolutions", "low,normal,high,super,2k,4k")
            .put("supports", "fmp4_av,m3u8,dolby_vision")
        val request = Request.Builder()
            .url("$WEB_BASE/file/v2/play/project?pr=ucpro&fr=pc")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("Authorization", "Bearer ${current.accessToken}")
            .header("Accept", "application/json, text/plain, */*")
            .header("Referer", "https://pan.quark.cn/")
            .header("User-Agent", QuarkTvProtocol.USER_AGENT)
            .build()
        val variants = runCatching {
            http.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@use emptyList()
                val root = JSONObject(response.body?.string().orEmpty())
                if (root.optInt("status", -1) != 0) return@use emptyList()
                val list = root.optJSONObject("data")
                    ?.optJSONArray("video_list")
                    ?: return@use emptyList()
                buildList {
                    for (i in 0 until list.length()) {
                        val item = list.optJSONObject(i) ?: continue
                        val info = item.optJSONObject("video_info") ?: continue
                        val url = info.optString("url")
                        if (!url.startsWith("http")) continue
                        add(
                            Variant(
                                resolution = item.optString("resolution"),
                                url = url,
                                width = info.optInt("width"),
                                height = info.optInt("height"),
                                bitrate = info.optLong("bitrate"),
                            ),
                        )
                    }
                }
            }
        }.getOrElse { e ->
            AppLog.d("quark", "transcode variants unavailable: ${e.javaClass.simpleName}")
            emptyList()
        }
        AppLog.d("quark", "transcode variants=${variants.size}")
        variants
    }

    /** 从 [rootFid] 起按路径（`a/b/c`）走，返回目标 fid。 */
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
        params: Map<String, String>,
    ): JSONObject {
        return try {
            exec(method, path, params, current.accessToken)
        } catch (e: TokenExpired) {
            refresh()
            exec(method, path, params, current.accessToken)
        }
    }

    private suspend fun exec(
        method: String,
        path: String,
        params: Map<String, String>,
        accessToken: String,
    ): JSONObject {
        val ts = QuarkTvProtocol.timestamp()
        val url = (QuarkTvProtocol.API + path).toHttpUrlOrNull()
            ?: throw WebDavException.Config("夸克接口地址无效")
        val builder = url.newBuilder()
        builder.addQueryParameter("req_id", QuarkTvProtocol.requestId(current.deviceId, ts))
        builder.addQueryParameter("access_token", accessToken)
        QuarkTvProtocol.deviceFields(current.deviceId).forEach { (k, v) ->
            builder.addQueryParameter(k, v)
        }
        params.forEach { (k, v) -> builder.addQueryParameter(k, v) }

        val body = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(builder.build())
                .header("Accept", "application/json, text/plain, */*")
                .header("User-Agent", QuarkTvProtocol.USER_AGENT)
                .header("x-pan-tm", ts)
                .header("x-pan-token", QuarkTvProtocol.signature(method, path, ts))
                .header("x-pan-client-id", QuarkTvProtocol.CLIENT_ID)
                .get()
                .build()
            http.newCall(request).execute().use { resp ->
                val text = resp.body?.string().orEmpty()
                if (resp.code == 401 || resp.code == 403) throw WebDavException.Unauthorized()
                if (resp.code >= 500) throw WebDavException.Network(IOException("HTTP ${resp.code}"))
                if (resp.code >= 400) throw WebDavException.Http(resp.code, text.take(200))
                runCatching { JSONObject(text) }.getOrNull()
                    ?: throw WebDavException.Malformed(text.take(200))
            }
        }

        val status = body.optInt("status", 0)
        val errno = body.optInt("errno", 0)
        if (status == -1 && errno == ERRNO_TOKEN_EXPIRED) throw TokenExpired()
        if (status >= 400 || (errno != 0 && errno != ERRNO_OK)) {
            val message = body.optString("error_info")
                .ifBlank { "errno=$errno status=$status" }
            if (errno == ERRNO_TOKEN_INVALID || status == 401) {
                throw WebDavException.Unauthorized()
            }
            throw WebDavException.Http(status.takeIf { it >= 400 } ?: 500, message)
        }
        return body
    }

    private suspend fun refresh() {
        AppLog.d("quark", "refresh token")
        current = QuarkTvAuth.refresh(http, current.deviceId, current.refreshToken)
        onTokens(current)
    }

    private class TokenExpired : Exception()

    private companion object {
        const val PAGE_SIZE = 100
        const val ERRNO_OK = 0
        const val ERRNO_TOKEN_EXPIRED = 10001
        const val ERRNO_TOKEN_INVALID = 11001
    }
}

/**
 * 扫码登录流程：获取二维码 → 轮询授权码 → 换取 token。
 *
 * 二维码接口返回的是 **base64 编码的 PNG**（不带 data: 前缀），界面直接解码显示。
 */
object QuarkTvAuth {

    data class Qr(val pngBase64: String, val queryToken: String)

    suspend fun start(http: OkHttpClient, deviceId: String): Qr {
        val json = get(
            http = http,
            deviceId = deviceId,
            path = "/oauth/authorize",
            params = mapOf(
                "auth_type" to "code",
                "client_id" to QuarkTvProtocol.CLIENT_ID,
                "scope" to "netdisk",
                "qrcode" to "1",
                "qr_width" to "460",
                "qr_height" to "460",
            ),
        )
        val png = json.optString("qr_data")
        val token = json.optString("query_token")
        if (png.isBlank() || token.isBlank()) throw WebDavException.Malformed("登录二维码为空")
        return Qr(png, token)
    }

    /** 返回授权码；尚未扫码/确认时返回 null。 */
    suspend fun poll(http: OkHttpClient, deviceId: String, queryToken: String): String? {
        val json = runCatching {
            get(
                http = http,
                deviceId = deviceId,
                path = "/oauth/code",
                params = mapOf(
                    "client_id" to QuarkTvProtocol.CLIENT_ID,
                    "scope" to "netdisk",
                    "query_token" to queryToken,
                ),
            )
        }.getOrNull() ?: return null
        return json.optString("code").takeIf { it.isNotBlank() }
    }

    suspend fun exchange(http: OkHttpClient, deviceId: String, code: String): QuarkTvTokens =
        tokenRequest(http, deviceId, mapOf("code" to code))

    suspend fun refresh(http: OkHttpClient, deviceId: String, refreshToken: String): QuarkTvTokens =
        tokenRequest(http, deviceId, mapOf("refresh_token" to refreshToken))

    private suspend fun tokenRequest(
        http: OkHttpClient,
        deviceId: String,
        extra: Map<String, String>,
    ): QuarkTvTokens {
        val ts = QuarkTvProtocol.timestamp()
        val body = JSONObject()
        QuarkTvProtocol.deviceFields(deviceId).forEach { (k, v) -> body.put(k, v) }
        body.put("req_id", QuarkTvProtocol.requestId(deviceId, ts))
        extra.forEach { (k, v) -> body.put(k, v) }

        val text = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(QuarkTvProtocol.TOKEN_URL)
                .header("Content-Type", "application/json")
                .header("User-Agent", QuarkTvProtocol.USER_AGENT)
                .post(body.toString().toRequestBody("application/json".toMediaType()))
                .build()
            http.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code >= 400) {
                    throw WebDavException.Http(resp.code, raw.take(120))
                }
                raw
            }
        }

        val json = runCatching { JSONObject(text) }.getOrNull()
            ?: throw WebDavException.Malformed(text.take(120))
        if (json.optInt("code", 0) != 200) {
            throw WebDavException.Http(500, json.optString("message").ifBlank { "token 交换失败" })
        }
        val data = json.optJSONObject("data") ?: throw WebDavException.Malformed("缺少 token")
        if (data.optInt("status", 0) == -1 || data.optInt("errno", 0) != 0) {
            val info = data.optString("error_info").ifBlank { "errno=${data.optInt("errno")}" }
            throw WebDavException.Http(401, info)
        }
        val access = data.optString("access_token")
        val refresh = data.optString("refresh_token")
        if (access.isBlank() || refresh.isBlank()) {
            throw WebDavException.Malformed("token 为空")
        }
        return QuarkTvTokens(access, refresh, deviceId)
    }

    private suspend fun get(
        http: OkHttpClient,
        deviceId: String,
        path: String,
        params: Map<String, String>,
    ): JSONObject {
        val ts = QuarkTvProtocol.timestamp()
        val url = (QuarkTvProtocol.API + path).toHttpUrlOrNull()
            ?: throw WebDavException.Config("夸克接口地址无效")
        val builder = url.newBuilder()
        builder.addQueryParameter("req_id", QuarkTvProtocol.requestId(deviceId, ts))
        builder.addQueryParameter("access_token", "")
        QuarkTvProtocol.deviceFields(deviceId).forEach { (k, v) ->
            builder.addQueryParameter(k, v)
        }
        params.forEach { (k, v) -> builder.addQueryParameter(k, v) }

        val text = withContext(Dispatchers.IO) {
            val request = Request.Builder()
                .url(builder.build())
                .header("Accept", "application/json, text/plain, */*")
                .header("User-Agent", QuarkTvProtocol.USER_AGENT)
                .header("x-pan-tm", ts)
                .header("x-pan-token", QuarkTvProtocol.signature("GET", path, ts))
                .header("x-pan-client-id", QuarkTvProtocol.CLIENT_ID)
                .get()
                .build()
            http.newCall(request).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (resp.code >= 400) throw WebDavException.Http(resp.code, raw.take(120))
                raw
            }
        }
        val json = runCatching { JSONObject(text) }.getOrNull()
            ?: throw WebDavException.Malformed(text.take(120))
        val status = json.optInt("status", 0)
        val errno = json.optInt("errno", 0)
        if (status >= 400 || errno != 0) {
            val info = json.optString("error_info").ifBlank { "errno=$errno status=$status" }
            throw WebDavException.Http(status.takeIf { it >= 400 } ?: 500, info)
        }
        return json
    }
}

/** 供预览/调试使用的最小说明。 */
@Keep
internal val QUARK_TV_NOTE = "TV API: open-api-drive.quark.cn"

/** 网页端（PC）接口基址：转码接口在它下面，TV 接口没有分档。 */
private const val WEB_BASE = "https://drive-pc.quark.cn/1/clouddrive"
