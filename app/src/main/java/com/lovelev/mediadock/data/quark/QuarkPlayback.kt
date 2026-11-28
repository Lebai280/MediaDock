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
        val url = if (resolution != null) {
            // TV 的 download 只有原画；先试网页端的分档转码，拿不到再回退原画
            pickVariant(client.transcodeVariants(fid), resolution) ?: client.playUrl(fid, resolution)
        } else {
            client.playUrl(fid, null)
        } ?: return null
        headers.register(url, QuarkTvProtocol.mediaHeaders())
        return url
    }

    /** 在转码分档里取「不超过目标档」的最高一档；没有合适档位就返回 null。 */
    private fun pickVariant(
        variants: List<QuarkTvClient.Variant>,
        target: String,
    ): String? {
        val rank = mapOf("low" to 1, "normal" to 2, "high" to 3, "super" to 4, "2k" to 5, "4k" to 6)
        val targetRank = rank[target] ?: return null
        return variants
            .filter { (rank[it.resolution] ?: 0) in 1..targetRank }
            .maxByOrNull { rank[it.resolution] ?: 0 }
            ?.url
    }
}
