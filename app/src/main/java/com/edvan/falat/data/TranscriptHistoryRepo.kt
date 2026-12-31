package com.edvan.falat.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Offline local transcript history persisted atomically to app private storage. */
class TranscriptHistoryRepo(private val storageFile: File) {

    private val lock = Any()
    private val _entries = MutableStateFlow(loadFromDisk())
    val entries: StateFlow<List<TranscriptEntry>> = _entries.asStateFlow()

    fun add(
        text: String,
        languageCode: String,
        source: DictationSource,
        maxEntries: Int = MAX_ENTRIES,
        timestampMs: Long = System.currentTimeMillis()
    ): TranscriptEntry? {
        if (maxEntries <= 0) return null
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return null
        val entry = TranscriptEntry(
            id = UUID.randomUUID().toString(),
            text = cleaned,
            timestampMs = timestampMs,
            languageCode = languageCode,
            source = source
        )
        synchronized(lock) {
            val updated = (listOf(entry) + _entries.value).take(maxEntries)
            saveToDisk(updated)
            _entries.value = updated
        }
        return entry
    }

    /** Trims saved records to [maxEntries] immediately (deleting all when limit is 0). */
    fun enforceLimit(maxEntries: Int) {
        if (maxEntries <= 0) {
            clearAll()
            return
        }
        synchronized(lock) {
            val cur = _entries.value
            if (cur.size > maxEntries) {
                val trimmed = cur.take(maxEntries)
                saveToDisk(trimmed)
                _entries.value = trimmed
            }
        }
    }

    fun delete(id: String) {
        synchronized(lock) {
            val updated = _entries.value.filterNot { it.id == id }
            saveToDisk(updated)
            _entries.value = updated
        }
    }

    fun clearAll() {
        synchronized(lock) {
            if (storageFile.exists()) {
                storageFile.delete()
            }
            _entries.value = emptyList()
        }
    }

    private fun loadFromDisk(): List<TranscriptEntry> {
        if (!storageFile.exists()) return emptyList()
        return runCatching {
            val array = JSONArray(storageFile.readText(Charsets.UTF_8))
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").takeIf { it.isNotBlank() } ?: continue
                    val text = obj.optString("text").takeIf { it.isNotBlank() } ?: continue
                    val ts = obj.optLong("timestampMs", 0L)
                    val lang = obj.optString("languageCode", SupportedLanguage.PORTUGUESE.code)
                    val sourceName = obj.optString("source", DictationSource.MICROPHONE.name)
                    val source = DictationSource.entries.firstOrNull { it.name == sourceName }
                        ?: DictationSource.MICROPHONE
                    add(TranscriptEntry(id, text, ts, lang, source))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun saveToDisk(list: List<TranscriptEntry>) {
        val parent = storageFile.parentFile ?: return
        if (!parent.exists()) parent.mkdirs()

        val array = JSONArray()
        list.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("text", entry.text)
                    put("timestampMs", entry.timestampMs)
                    put("languageCode", entry.languageCode)
                    put("source", entry.source.name)
                }
            )
        }

        val tmp = File(parent, "${storageFile.name}.tmp")
        tmp.writeText(array.toString(), Charsets.UTF_8)
        if (!tmp.renameTo(storageFile)) {
            storageFile.writeText(array.toString(), Charsets.UTF_8)
            tmp.delete()
        }
    }

    companion object {
        private const val MAX_ENTRIES = 200
    }
}
