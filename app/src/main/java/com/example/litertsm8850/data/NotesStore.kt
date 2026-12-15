package com.example.litertsm8850.data

import android.content.Context
import com.example.litertsm8850.NoteItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * Plain local notepad — no AI, no sync, no judgement.
 * One JSON file under filesDir/notes/notepad.json (Windows Notepad vibe).
 *
 * All reads/writes run on Dispatchers.IO and are serialised by [mutex]; writes go through a
 * temp file + rename so a process kill mid-write never leaves a truncated notepad.json.
 */
class NotesStore(context: Context) {
 private val root = File(context.filesDir, "notes").also { it.mkdirs() }
 private val file = File(root, "notepad.json")
 private val mutex = Mutex()

 suspend fun list(): List<NoteItem> = withContext(Dispatchers.IO) {
 mutex.withLock { readAll() }
 }

 suspend fun get(id: String): NoteItem? = withContext(Dispatchers.IO) {
 mutex.withLock { readAll().firstOrNull { it.id == id } }
 }

 suspend fun save(item: NoteItem): NoteItem = withContext(Dispatchers.IO) {
 mutex.withLock {
 val all = readAll().toMutableList()
 val idx = all.indexOfFirst { it.id == item.id }
 val stamped = item.copy(updatedAtMs = System.currentTimeMillis())
 if (idx >= 0) all[idx] = stamped else all.add(0, stamped)
 writeAll(all)
 stamped
 }
 }

 suspend fun create(title: String = "Untitled", body: String = "", category: String = "Today"): NoteItem {
 val n = NoteItem(
 id = UUID.randomUUID().toString(),
 title = title.ifBlank { "Untitled" },
 body = body,
 updatedAtMs = System.currentTimeMillis(),
 category = category
 )
 return save(n)
 }

 suspend fun delete(id: String) {
 withContext(Dispatchers.IO) {
 mutex.withLock { writeAll(readAll().filterNot { it.id == id }) }
 }
 }

 private fun readAll(): List<NoteItem> {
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
 updatedAtMs = o.optLong("updatedAtMs", 0L),
 category = o.optString("category", "Today").ifBlank { "Today" }
 )
 )
 }
 }.sortedByDescending { it.updatedAtMs }
 }.getOrDefault(emptyList())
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
 .put("category", n.category)
 )
 }
 val tmp = File(root, "notepad.json.tmp")
 tmp.writeText(arr.toString())
 if (!tmp.renameTo(file)) {
 tmp.copyTo(file, overwrite = true)
 tmp.delete()
 }
 }
}
