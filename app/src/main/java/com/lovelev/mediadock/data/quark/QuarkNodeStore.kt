package com.lovelev.mediadock.data.quark

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * 夸克源的「相对路径 → fid」映射。
 *
 * 扫描时边列目录边记，播放时据此直接把路径翻成 fid，不必每次重新走目录。
 * 存成每个源一个 JSON 文件（不做数据库迁移）：丢了也能按路径重新解析，只是慢一点。
 */
class QuarkNodeStore(context: Context) {

    private val dir = File(context.filesDir, "quark").apply { mkdirs() }
    private val maps = mutableMapOf<String, MutableMap<String, String>>()

    @Synchronized
    fun get(sourceId: String, key: String): String? = load(sourceId)[key]

    @Synchronized
    fun putAll(sourceId: String, entries: Map<String, String>) {
        if (entries.isEmpty()) return
        load(sourceId).putAll(entries)
    }

    @Synchronized
    fun save(sourceId: String) {
        val map = maps[sourceId] ?: return
        val json = JSONObject(map as Map<*, *>)
        val target = File(dir, "$sourceId.json")
        val tmp = File(dir, "$sourceId.json.tmp")
        runCatching {
            tmp.writeText(json.toString())
            if (!tmp.renameTo(target)) {
                target.delete()
                tmp.renameTo(target)
            }
        }
    }

    @Synchronized
    fun clear(sourceId: String) {
        maps.remove(sourceId)
        File(dir, "$sourceId.json").delete()
    }

    private fun load(sourceId: String): MutableMap<String, String> {
        maps[sourceId]?.let { return it }
        val map = mutableMapOf<String, String>()
        val file = File(dir, "$sourceId.json")
        if (file.exists()) {
            runCatching {
                val json = JSONObject(file.readText())
                json.keys().forEach { key -> map[key] = json.optString(key) }
            }
        }
        maps[sourceId] = map
        return map
    }
}
