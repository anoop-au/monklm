package com.example.litertsm8850.data

import android.content.Context
import com.example.litertsm8850.NoteItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Plain local notepad — no AI, no sync, no judgement.
 * One JSON file under filesDir/notes/notepad.json (Windows Notepad vibe).
 */
class NotesStore(context: Context) {
    private val root = File(context.filesDir, "notes").also { it.mkdirs() }
    private val file = File(root, "notepad.json")

    fun list(): List<NoteItem> {
        if (!file.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(file.readText())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        NoteItem(
                            id = o.optString("id"),
                            title = o.optString("title"),
                            body = o.optString("body"),
                            updatedAtMs = o.optLong("updatedAtMs", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.updatedAtMs }
        }.getOrDefault(emptyList())
    }

    fun get(id: String): NoteItem? = list().firstOrNull { it.id == id }

    fun save(item: NoteItem): NoteItem {
        val all = list().toMutableList()
        val idx = all.indexOfFirst { it.id == item.id }
        val stamped = item.copy(updatedAtMs = System.currentTimeMillis())
        if (idx >= 0) all[idx] = stamped else all.add(0, stamped)
        writeAll(all)
        return stamped
    }

    fun create(title: String = "Untitled", body: String = ""): NoteItem {
        val n = NoteItem(
            id = UUID.randomUUID().toString(),
            title = title.ifBlank { "Untitled" },
            body = body,
            updatedAtMs = System.currentTimeMillis()
        )
        return save(n)
    }

    fun delete(id: String) {
        writeAll(list().filterNot { it.id == id })
    }

    private fun writeAll(items: List<NoteItem>) {
        val arr = JSONArray()
        items.forEach { n ->
            arr.put(
                JSONObject()
                    .put("id", n.id)
                    .put("title", n.title)
                    .put("body", n.body)
                    .put("updatedAtMs", n.updatedAtMs)
            )
        }
        file.writeText(arr.toString())
    }
}
