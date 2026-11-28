package com.lovelev.mediadock.data.quark

import java.security.MessageDigest
import java.util.concurrent.ThreadLocalRandom

/**
 * 夸克 **TV 端** 协议的常量与签名。
 *
 * 走的是 `open-api-drive.quark.cn`（TV 客户端接口），不是网页端：
 * 网页端播放会跳转到夸克客户端，拿不到可播放地址；TV 端接口返回的直链才是可播的。
 * 请求需要三件套：`x-pan-tm`（毫秒时间戳）、`x-pan-token`（sha256 签名）、`x-pan-client-id`。
 */
internal object QuarkTvProtocol {

    const val API = "https://open-api-drive.quark.cn"

    /** 用授权码换 token 的网关（http/https 都通，这里用 https）。 */
    const val TOKEN_URL = "https://api.extscreen.com/quarkdrive/token"

    const val CLIENT_ID = "d3194e61504e493eb6222857bccfed94"
    const val SIGN_KEY = "kw2dvtd7p4t3pjl2d9ed9yc8yej8kw2d"
    const val APP_VER = "1.5.6"
    const val CHANNEL = "CP"

    /** TV 客户端 UA；接口对 UA 敏感，不要换成浏览器 UA。 */
    const val USER_AGENT =
        "Mozilla/5.0 (Linux; U; Android 13; zh-cn; M2004J7AC Build/UKQ1.231108.001) " +
            "AppleWebKit/533.1 (KHTML, like Gecko) Mobile Safari/533.1"

    fun timestamp(): String = System.currentTimeMillis().toString()

    fun requestId(deviceId: String, ts: String): String = md5Hex(deviceId + ts)

    fun signature(method: String, path: String, ts: String): String =
        sha256Hex("$method&$path&$ts&$SIGN_KEY")

    /** 每个请求都要带的设备字段。 */
    fun deviceFields(deviceId: String): Map<String, String> = linkedMapOf(
        "app_ver" to APP_VER,
        "device_id" to deviceId,
        "device_brand" to "Xiaomi",
        "platform" to "tv",
        "device_name" to "M2004J7AC",
        "device_model" to "M2004J7AC",
        "build_device" to "M2004J7AC",
        "build_product" to "M2004J7AC",
        "device_gpu" to "Adreno (TM) 550",
        "activity_rect" to "{}",
        "channel" to CHANNEL,
    )

    /** 播放直链需要的请求头。 */
    fun mediaHeaders(): Map<String, String> = mapOf("User-Agent" to USER_AGENT)

    fun randomDeviceId(): String {
        val chars = "0123456789abcdef"
        val random = ThreadLocalRandom.current()
        return buildString(32) {
            repeat(32) { append(chars[random.nextInt(chars.length)]) }
        }
    }

    fun md5Hex(value: String): String = digest("MD5", value)

    fun sha256Hex(value: String): String = digest("SHA-256", value)

    private fun digest(algorithm: String, value: String): String {
        val bytes = MessageDigest.getInstance(algorithm).digest(value.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

/** TV 端登录凭据；整体序列化后存进加密字段。 */
data class QuarkTvTokens(
    val accessToken: String,
    val refreshToken: String,
    val deviceId: String,
) {
    fun encode(): String = org.json.JSONObject()
        .put("access", accessToken)
        .put("refresh", refreshToken)
        .put("device", deviceId)
        .toString()

    companion object {
        fun decode(raw: String?): QuarkTvTokens? {
            if (raw.isNullOrBlank()) return null
            val json = runCatching { org.json.JSONObject(raw) }.getOrNull() ?: return null
            val access = json.optString("access")
            val refresh = json.optString("refresh")
            val device = json.optString("device")
            if (access.isBlank() || refresh.isBlank() || device.isBlank()) return null
            return QuarkTvTokens(access, refresh, device)
        }
    }
}
