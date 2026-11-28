package com.lovelev.mediadock.data.quark

import com.lovelev.mediadock.data.source.SourceConfig

/**
 * 播放阶段把库路径翻成夸克直链，并登记 CDN 需要的请求头。
 *
 * 直链有时效，**每次播放都要重新取**；不能存进库，也不能复用上一次的 URL。
 */
class QuarkPlayback(
    private val nodes: QuarkNodeStore,
    private val headers: QuarkStreamHeaders,
    private val clientFor: (SourceConfig) -> QuarkClient,
) {

    suspend fun resolve(source: SourceConfig, key: String): String? {
        val client = runCatching { clientFor(source) }.getOrNull() ?: return null
        val rootFid = nodes.get(source.id, "")
            ?: client.resolveFid("0", source.rootPath)
            ?: return null
        val fid = nodes.get(source.id, key) ?: client.resolveFid(rootFid, key) ?: return null
        val url = client.playUrl(fid) ?: return null
        headers.register(url, QuarkClient.mediaHeaders(source.password))
        return url
    }
}
