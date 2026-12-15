package com.example.litertsm8850.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader
import java.nio.charset.Charset

data class ExtractedDocument(
    val fileName: String,
    val mimeHint: String,
    val text: String,
    /** Rough token estimate (~4 chars/token). */
    val estimatedTokens: Int
)

object DocumentTextExtractor {
    private val TEXT_EXT = setOf("txt", "md", "markdown", "csv", "json", "log", "xml", "html", "htm")

    suspend fun extract(
        contentResolver: ContentResolver,
        uri: Uri,
        maxChars: Int = 48_000
    ): ExtractedDocument = withContext(Dispatchers.IO) {
        val name = queryName(contentResolver, uri) ?: uri.lastPathSegment ?: "document"
        val lower = name.lowercase()
        val ext = lower.substringAfterLast('.', "")
        val mime = contentResolver.getType(uri).orEmpty().lowercase()
        val text = when {
            ext == "pdf" || mime.contains("pdf") -> extractPdf(contentResolver, uri, maxChars)
            ext in TEXT_EXT || mime.startsWith("text/") || mime.contains("json") || mime.contains("csv") ->
                extractPlain(contentResolver, uri, maxChars)
            else -> extractPlain(contentResolver, uri, maxChars)
        }
        val trimmed = text.trim().take(maxChars)
        ExtractedDocument(
            fileName = name,
            mimeHint = mime.ifBlank { ext.ifBlank { "unknown" } },
            text = trimmed,
            estimatedTokens = (trimmed.length / 4).coerceAtLeast(if (trimmed.isEmpty()) 0 else 1)
        )
    }

    private fun extractPlain(cr: ContentResolver, uri: Uri, maxChars: Int): String {
        val input = cr.openInputStream(uri) ?: return ""
        return input.use { stream ->
            BufferedReader(InputStreamReader(stream, Charset.forName("UTF-8"))).use { reader ->
                buildString {
                    val buf = CharArray(8 * 1024)
                    while (length < maxChars) {
                        val n = reader.read(buf)
                        if (n < 0) break
                        append(buf, 0, minOf(n, maxChars - length))
                    }
                }
            }
        }
    }

    private fun extractPdf(cr: ContentResolver, uri: Uri, maxChars: Int): String {
        // PdfRenderer does not OCR — we only pull any embedded text via page bitmaps is useless.
        // Best-effort: open as bytes and scan for readable ASCII runs (works for simple PDFs).
        // Prefer ParcelFileDescriptor + PdfRenderer to count pages, then stream text-ish content.
        val pfd = cr.openFileDescriptor(uri, "r") ?: return extractPlain(cr, uri, maxChars)
        return pfd.use { fd ->
            try {
                PdfRenderer(fd).use { renderer ->
                    // Page count only; real text needs a PDF text layer. Fall back to byte scan.
                    val pages = renderer.pageCount
                    val scanned = scanPdfBytes(cr, uri, maxChars)
                    if (scanned.isNotBlank()) scanned
                    else "[PDF: $pages page(s) — no extractable text layer. OCR not available on-device.]"
                }
            } catch (_: Throwable) {
                scanPdfBytes(cr, uri, maxChars).ifBlank {
                    extractPlain(cr, uri, maxChars)
                }
            }
        }
    }

    /**
    * Pull long printable runs from PDF bytes (simple text-layer PDFs).
    * Streams in 8 KB chunks and stops as soon as [maxChars] is reached, so a large PDF never
    * gets read into heap in one go (the old readBytes() could OOM on a 100 MB scan).
    */
    private fun scanPdfBytes(cr: ContentResolver, uri: Uri, maxChars: Int): String {
    val sb = StringBuilder()
    val run = StringBuilder()
    fun flush() {
    if (run.length >= 4) {
    if (sb.isNotEmpty()) sb.append(' ')
    sb.append(run)
    }
    run.clear()
    }
    val buf = ByteArray(8192)
    cr.openInputStream(uri)?.use { input ->
    while (sb.length < maxChars) {
    val n = input.read(buf)
    if (n <= 0) break
    var i = 0
    while (i < n) {
    val c = buf[i].toInt() and 0xFF
    if (c in 0x20..0x7E || c == 0x0A || c == 0x0D || c == 0x09) {
    if (run.length < 4096) run.append(c.toChar())
    } else {
    flush()
    }
    i++
    if (sb.length >= maxChars) break
    }
    }
    }
    flush()
    return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    private fun queryName(cr: ContentResolver, uri: Uri): String? {
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && !c.isNull(i)) return c.getString(i)
            }
        }
        return null
    }
}
