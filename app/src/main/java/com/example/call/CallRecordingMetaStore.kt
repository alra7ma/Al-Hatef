package com.example.call

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.util.concurrent.ConcurrentHashMap

data class CallRecordingMeta(
    val starred: Boolean = false,
    val customTitle: String = "",
    val note: String = "",
    val direction: String = "", // INCOMING, OUTGOING, MANUAL
    val qualityKey: String = "",
    val sourceLabel: String = "",
    val phoneNumber: String = "",
)

/**
 * Lightweight JSON sidecar metadata store for recordings (starred protection,
 * custom display titles, notes, direction, quality, and source).
 * Avoids any Room schema migration while keeping metadata atomic and crash-safe.
 */
internal object CallRecordingMetaStore {
    private const val META_FILE_NAME = "call_recordings_meta.json"
    private val lock = Any()
    private val cache = ConcurrentHashMap<String, CallRecordingMeta>()
    @Volatile private var loaded = false

    private fun metaFile(context: Context): File =
        File(context.applicationContext.filesDir, META_FILE_NAME)

    private fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(lock) {
            if (loaded) return
            runCatching {
                val f = metaFile(context)
                if (f.exists()) {
                    val root = JSONObject(f.readText(Charsets.UTF_8))
                    val keys = root.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        val o = root.optJSONObject(key) ?: continue
                        cache[key] = CallRecordingMeta(
                            starred = o.optBoolean("starred", false),
                            customTitle = o.optString("customTitle", ""),
                            note = o.optString("note", ""),
                            direction = o.optString("direction", ""),
                            qualityKey = o.optString("qualityKey", ""),
                            sourceLabel = o.optString("sourceLabel", ""),
                            phoneNumber = o.optString("phoneNumber", ""),
                        )
                    }
                }
            }
            loaded = true
        }
    }

    private fun persist(context: Context) {
        synchronized(lock) {
            runCatching {
                val root = JSONObject()
                cache.forEach { (id, m) ->
                    if (m != CallRecordingMeta()) {
                        root.put(id, JSONObject().apply {
                            put("starred", m.starred)
                            put("customTitle", m.customTitle)
                            put("note", m.note)
                            put("direction", m.direction)
                            put("qualityKey", m.qualityKey)
                            put("sourceLabel", m.sourceLabel)
                            put("phoneNumber", m.phoneNumber)
                        })
                    }
                }
                val target = metaFile(context)
                val tmp = File(target.parentFile, "$META_FILE_NAME.tmp")
                tmp.writeText(root.toString(), Charsets.UTF_8)
                if (!tmp.renameTo(target)) {
                    target.writeText(root.toString(), Charsets.UTF_8)
                    tmp.delete()
                }
            }
        }
    }

    fun get(context: Context, id: String): CallRecordingMeta {
        ensureLoaded(context)
        return cache[id] ?: CallRecordingMeta()
    }

    fun update(context: Context, id: String, transform: (CallRecordingMeta) -> CallRecordingMeta): CallRecordingMeta {
        ensureLoaded(context)
        val updated = transform(cache[id] ?: CallRecordingMeta())
        if (updated == CallRecordingMeta()) cache.remove(id) else cache[id] = updated
        persist(context)
        return updated
    }

    fun moveId(context: Context, oldId: String, newId: String) {
        if (oldId == newId) return
        ensureLoaded(context)
        val existing = cache.remove(oldId) ?: return
        cache[newId] = existing
        persist(context)
    }

    fun remove(context: Context, id: String) {
        ensureLoaded(context)
        if (cache.remove(id) != null) persist(context)
    }

    fun isStarred(context: Context, id: String): Boolean {
        ensureLoaded(context)
        return cache[id]?.starred == true
    }

    fun pruneMissingInternalIds(context: Context, validInternalIds: Set<String>) {
        ensureLoaded(context)
        val staleKeys = cache.keys.filter { it.startsWith("file:") && it !in validInternalIds }
        if (staleKeys.isNotEmpty()) {
            staleKeys.forEach { cache.remove(it) }
            persist(context)
        }
    }

    fun clearForTests() {
        synchronized(lock) {
            cache.clear()
            loaded = false
        }
    }
}
