package com.lovelev.mediadock.data.quark

import com.lovelev.mediadock.core.data.scan.DirectoryLister
import com.lovelev.mediadock.core.data.scan.DirectoryListing
import com.lovelev.mediadock.core.data.scan.RemoteEntry
import com.lovelev.mediadock.data.webdav.WebDavException
import java.io.Closeable

/**
 * 夸克目录列举：把 [QuarkTvClient.listDir] 适配成扫描引擎的 [DirectoryLister]。
 *
 * 相对键与 SMB/WebDAV 一致：根为 `""`，子项为 `父/名字`。
 * fid 在列举时顺手记进 [QuarkNodeStore]，供播放阶段直接解析。
 */
class QuarkDirectoryLister(
    private val sourceId: String,
    private val client: QuarkTvClient,
    private val nodes: QuarkNodeStore,
    private val rootPath: String,
) : DirectoryLister, Closeable {

    private var rootFid: String? = null
    private val pending = mutableMapOf<String, String>()

    override suspend fun list(
        remoteKey: String,
        etag: String?,
        lastModified: String?,
    ): DirectoryListing {
        val root = rootFid ?: client.resolveFid("0", rootPath)
            ?.also { rootFid = it }
            ?: throw WebDavException.Config("夸克根目录不存在，请检查根路径")

        val fid = if (remoteKey.isEmpty()) {
            pending[""] = root
            root
        } else {
            nodes.get(sourceId, remoteKey)
                ?: client.resolveFid(root, remoteKey)
                ?: throw WebDavException.NotFound()
        }

        val items = client.listDir(fid)
        val entries = items.map { item ->
            val key = if (remoteKey.isEmpty()) item.name else "$remoteKey/${item.name}"
            pending[key] = item.fid
            RemoteEntry(
                path = key,
                name = item.name,
                isDirectory = item.isDirectory,
                sizeBytes = item.sizeBytes,
                lastModified = item.modifiedMs?.toString(),
                etag = null,
            )
        }
        if (pending.size >= FLUSH_EVERY) flush()
        return DirectoryListing(entries = entries)
    }

    override fun close() = flush()

    private fun flush() {
        if (pending.isEmpty()) return
        nodes.putAll(sourceId, pending)
        nodes.save(sourceId)
        pending.clear()
    }

    private companion object {
        const val FLUSH_EVERY = 64
    }
}
