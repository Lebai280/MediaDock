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
    private val clientFor: (SourceConfig) -> QuarkTvClient?,
) {

    suspend fun resolve(
        source: SourceConfig,
        key: String,
        resolution: String? = null,
    ): String? {
        val client = clientFor(source) ?: return null
        val rootFid = nodes.get(source.id, "")
            ?: client.resolveFid("0", source.rootPath)
            ?: return null
        val fid = nodes.get(source.id, key) ?: client.resolveFid(rootFid, key) ?: return null
        val url = client.playUrl(fid, resolution) ?: return null
        headers.register(url, QuarkTvProtocol.mediaHeaders())
        return url
    }
}
