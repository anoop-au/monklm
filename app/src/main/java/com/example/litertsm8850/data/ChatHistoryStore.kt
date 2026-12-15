package com.example.litertsm8850.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class StoredChatMessage(
    val id: Long,
    val role: String,
    val text: String,
    val meta: String? = null,
    val attachmentLabel: String? = null
)

data class StoredConversation(
    val id: String,
    val title: String,
    val updatedAtMs: Long,
    val modeId: String,
    val messages: List<StoredChatMessage>
)

/**
 * Lightweight JSON persistence under filesDir/chats/ — no Room dependency.
 * Survives process kill / Stop & Purge of the :ai process (UI process store).
 */
class ChatHistoryStore(context: Context) {
    private val root = File(context.filesDir, "chats").apply { mkdirs() }
    private val activeFile = File(root, "active.json")
    /** Serialises saveActive/clearActive so concurrent writers cannot truncate JSON. */
    private val writeMutex = Mutex()

    suspend fun loadActive(): StoredConversation? = withContext(Dispatchers.IO) {
    writeMutex.withLock {
    if (!activeFile.isFile) return@withLock null
    runCatching { parse(activeFile.readText()) }.getOrNull()
    }
    }

    suspend fun saveActive(conv: StoredConversation) = withContext(Dispatchers.IO) {
    writeMutex.withLock {
    val json = toJson(conv).toString()
    writeAtomic(activeFile, json)
    // Also mirror into history list keyed by id
    writeAtomic(File(root, "${conv.id}.json"), json)
    pruneOld(keep = 30)
    }
    }

    suspend fun clearActive() = withContext(Dispatchers.IO) {
    writeMutex.withLock { activeFile.delete() }
    }

    /** Write to a sibling temp file then rename, so a kill mid-write never leaves a truncated file. */
    private fun writeAtomic(target: File, text: String) {
    val tmp = File(target.parentFile, "${target.name}.tmp")
    tmp.writeText(text)
    if (!tmp.renameTo(target)) {
    // Rename can fail if target exists on some filesystems; fall back to direct write.
    tmp.copyTo(target, overwrite = true)
    tmp.delete()
    }
    }

    suspend fun listConversations(): List<StoredConversation> = withContext(Dispatchers.IO) {
        root.listFiles { f -> f.isFile && f.name.endsWith(".json") && f.name != "active.json" }
            ?.mapNotNull { f -> runCatching { parse(f.readText()) }.getOrNull() }
            ?.sortedByDescending { it.updatedAtMs }
            ?: emptyList()
    }

    suspend fun exportMarkdown(conv: StoredConversation): String = withContext(Dispatchers.Default) {
        buildString {
            appendLine("# ${conv.title}")
            appendLine()
            appendLine("_mode: ${conv.modeId}_")
            appendLine()
            conv.messages.forEach { m ->
                val who = if (m.role.equals("user", true)) "User" else "Assistant"
                appendLine("## $who")
                appendLine()
                appendLine(m.text)
                if (!m.meta.isNullOrBlank()) appendLine()
                if (!m.meta.isNullOrBlank()) appendLine("*${m.meta}*")
                appendLine()
            }
        }
    }

    suspend fun exportJson(conv: StoredConversation): String = withContext(Dispatchers.Default) {
        toJson(conv).toString(2)
    }

    private fun pruneOld(keep: Int) {
        val files = root.listFiles { f -> f.isFile && f.name != "active.json" }
            ?.sortedByDescending { it.lastModified() }
            ?: return
        files.drop(keep).forEach { it.delete() }
    }

    private fun toJson(c: StoredConversation): JSONObject = JSONObject().apply {
        put("id", c.id)
        put("title", c.title)
        put("updatedAtMs", c.updatedAtMs)
        put("modeId", c.modeId)
        put("messages", JSONArray().apply {
            c.messages.forEach { m ->
                put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("role", m.role)
                        put("text", m.text)
                        put("meta", m.meta)
                        put("attachmentLabel", m.attachmentLabel)
                    }
                )
            }
        })
    }

    private fun parse(raw: String): StoredConversation {
        val o = JSONObject(raw)
        val arr = o.optJSONArray("messages") ?: JSONArray()
        val msgs = buildList {
            for (i in 0 until arr.length()) {
                val m = arr.getJSONObject(i)
                add(
                    StoredChatMessage(
                        id = m.optLong("id"),
                        role = m.optString("role"),
                        text = m.optString("text"),
                        meta = m.optString("meta").takeIf { it.isNotEmpty() && it != "null" },
                        attachmentLabel = m.optString("attachmentLabel")
                            .takeIf { it.isNotEmpty() && it != "null" }
                    )
                )
            }
        }
        return StoredConversation(
            id = o.optString("id").ifBlank { "conv-${System.currentTimeMillis()}" },
            title = o.optString("title").ifBlank { "Chat" },
            updatedAtMs = o.optLong("updatedAtMs", System.currentTimeMillis()),
            modeId = o.optString("modeId", "general"),
            messages = msgs
        )
    }
}
