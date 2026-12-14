package com.example.litertsm8850.data

import android.content.ContentResolver
import android.net.Uri
import android.os.StatFs
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okio.Buffer
import okio.buffer
import okio.sink
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.coroutineContext

enum class ModelCategory(val label: String) {
    Fast("Fast"),
    Multimodal("Multimodal"),
    Medical("Medical"),
    Audio("Audio"),
    Embeddings("Embeddings"),
    Experimental("Experimental / MoE")
}

data class ModelPreset(
    val name: String,
    val description: String,
    val url: String,
    val fileName: String,
    val approximateBytes: Long,
    val category: ModelCategory = ModelCategory.Fast,
    val gated: Boolean = false,
    val moe: Boolean = false,
    val vision: Boolean = false,
    val audio: Boolean = false,
    /** Prefer ≥ this maxNumTokens when loading (hint only). */
    val recommendedMaxTokens: Int = 2048,
    /** Single-turn / no multi-turn KV badge. */
    val singleTurnWarning: Boolean = false
)

data class HfRepoFile(
    val path: String,
    val size: Long,
    val url: String
)

/**
 * Curated catalog. FastVLM SM8850 uses the real HF path
 * `FastVLM-0.5B.qualcomm.sm8850.litertlm` (the bare `.sm8850.litertlm` name 404s).
 */
val MODEL_PRESETS = listOf(
    // —— Fast / Text ——
    ModelPreset(
        name = "Qwen3.5-0.8B",
        description = "Fast text · mixed48 · GPU/CPU (~464 MB)",
        url = "https://huggingface.co/litert-community/Qwen3.5-0.8B/resolve/main/Qwen3.5-0.8B_mixed48_h1024.litertlm",
        fileName = "Qwen3.5-0.8B_mixed48_h1024.litertlm",
        approximateBytes = 486_539_264L,
        category = ModelCategory.Fast
    ),
    ModelPreset(
        name = "Qwen3.5-2B",
        description = "Stronger text · int8 · GPU/CPU (~2.0 GB)",
        url = "https://huggingface.co/litert-community/Qwen3.5-2B/resolve/main/Qwen3.5-2B_int8.litertlm",
        fileName = "Qwen3.5-2B_int8.litertlm",
        approximateBytes = 2_119_843_840L,
        category = ModelCategory.Fast
    ),
    ModelPreset(
        name = "LFM3-1.7B",
        description = "Liquid LFM3 · mixed int4 ekv4096 (~1.4 GB)",
        url = "https://huggingface.co/litert-community/LFM3-1.7B-LiteRT/resolve/main/LFM3-1.7B_mixed_int4_ekv4096.litertlm",
        fileName = "LFM3-1.7B_mixed_int4_ekv4096.litertlm",
        approximateBytes = 1_441_693_696L,
        category = ModelCategory.Fast,
        recommendedMaxTokens = 4096
    ),
    // —— Multimodal ——
    ModelPreset(
        name = "FastVLM-0.5B SM8850",
        description = "Vision NPU · Qualcomm SM8850 (~899 MB)",
        url = "https://huggingface.co/litert-community/FastVLM-0.5B/resolve/main/FastVLM-0.5B.qualcomm.sm8850.litertlm",
        fileName = "FastVLM-0.5B.qualcomm.sm8850.litertlm",
        approximateBytes = 942_374_912L,
        category = ModelCategory.Multimodal,
        vision = true
    ),
    ModelPreset(
        name = "FastVLM-0.5B",
        description = "Vision CPU/GPU generic (~1.08 GB)",
        url = "https://huggingface.co/litert-community/FastVLM-0.5B/resolve/main/FastVLM-0.5B.litertlm",
        fileName = "FastVLM-0.5B.litertlm",
        approximateBytes = 1_156_342_768L,
        category = ModelCategory.Multimodal,
        vision = true
    ),
    ModelPreset(
        name = "Gemma-4-E2B-IT",
        description = "Gemma 4 E2B · GPU multimodal (~2.18 GB)",
        url = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it-gpu.litertlm",
        fileName = "gemma-4-E2B-it-gpu.litertlm",
        approximateBytes = 2_340_870_772L,
        category = ModelCategory.Multimodal,
        vision = true,
        audio = true,
        recommendedMaxTokens = 4096
    ),
    ModelPreset(
        name = "Gemma-4-E2B SM8850",
        description = "Flagship NPU preset (~2.31 GB)",
        url = "https://huggingface.co/Fertroll10/gemma-4-E2B-it-litert-lm-npu/resolve/main/gemma-4-E2B-it-v3_Qualcomm_SM8850.litertlm",
        fileName = "gemma-4-E2B-it-v3_Qualcomm_SM8850.litertlm",
        approximateBytes = 2_480_000_000L,
        category = ModelCategory.Multimodal,
        vision = true
    ),
    ModelPreset(
        name = "Gemma-4-E4B-IT",
        description = "Gemma 4 E4B · GPU (~3.1 GB)",
        url = "https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm/resolve/main/gemma-4-E4B-it-gpu.litertlm",
        fileName = "gemma-4-E4B-it-gpu.litertlm",
        approximateBytes = 3_310_938_740L,
        category = ModelCategory.Multimodal,
        vision = true,
        audio = true,
        recommendedMaxTokens = 4096
    ),
    // —— Medical (gated) ——
    ModelPreset(
        name = "MedGemma-2-E4B-IT",
        description = "Medical multimodal · gated · HAI-DEF (~4.4 GB)",
        url = "https://huggingface.co/litert-community/medgemma-2-e4b-it-litert-lm/resolve/main/medgemma-2-e4b-it.litertlm",
        fileName = "medgemma-2-e4b-it.litertlm",
        approximateBytes = 4_692_606_976L,
        category = ModelCategory.Medical,
        gated = true,
        vision = true,
        recommendedMaxTokens = 8192
    ),
    ModelPreset(
        name = "MedGemma-1.5-4B-IT",
        description = "Medical vision · gated · single-turn (~2.9 GB)",
        url = "https://huggingface.co/litert-community/MedGemma-1.5-4B-IT/resolve/main/medgemma-1.5-4b-it_q4_block32_vision_ekv2048.litertlm",
        fileName = "medgemma-1.5-4b-it_q4_block32_vision_ekv2048.litertlm",
        approximateBytes = 3_023_069_488L,
        category = ModelCategory.Medical,
        gated = true,
        vision = true,
        singleTurnWarning = true
    ),
    // —— Audio / embeddings ——
    ModelPreset(
        name = "LFM2.5-Audio-1.5B SM8850",
        description = "Audio · Qualcomm SM8850 (~1.5 GB)",
        url = "https://huggingface.co/litert-community/LFM2.5-Audio-1.5B/resolve/main/LFM2.5-Audio-1.5B_Qualcomm_SM8850.litertlm",
        fileName = "LFM2.5-Audio-1.5B_Qualcomm_SM8850.litertlm",
        approximateBytes = 1_607_206_144L,
        category = ModelCategory.Audio,
        audio = true
    ),
    ModelPreset(
        name = "EmbeddingGemma-2-740M SM8850",
        description = "Local embeddings · SM8850 (~534 MB)",
        url = "https://huggingface.co/litert-community/embeddinggemma-2-740m-litert-lm/resolve/main/embeddinggemma-2-740m_Qualcomm_SM8850.litertlm",
        fileName = "embeddinggemma-2-740m_Qualcomm_SM8850.litertlm",
        approximateBytes = 559_448_064L,
        category = ModelCategory.Embeddings
    ),
    // —— Experimental MoE (will OOM on 12 GB if fully resident) ——
    ModelPreset(
        name = "Gemma-4-26B-A4B (MoE)",
        description = "⚠ MoE · needs ~24–36 GB resident — Fold 8 OOM risk",
        url = "https://huggingface.co/litert-community/gemma-4-26B-A4B-it-litert-lm/resolve/main/gemma-4-26B-A4B-it.litertlm",
        fileName = "gemma-4-26B-A4B-it.litertlm",
        approximateBytes = 18_000_000_000L,
        category = ModelCategory.Experimental,
        moe = true,
        gated = true
    )
)

/**
 * Result of a download attempt. [supportsResume] is false when the server ignored Range
 * and returned 200 — UI should label the control "Cancel" instead of "Pause".
 */
data class DownloadResult(
    val file: File,
    val supportsResume: Boolean
)

data class HfWhoAmI(
    val name: String,
    val type: String
)

class ModelRepository(private val contentResolver: ContentResolver, filesDir: File) {
    private val client = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val modelsDir = File(filesDir, "models").apply { mkdirs() }
    private val hfTokenRef = AtomicReference<String?>(null)

    fun setHfToken(token: String?) {
        hfTokenRef.set(token?.trim()?.takeIf { it.isNotEmpty() })
    }

    fun hfToken(): String? = hfTokenRef.get()

    fun resolveModelPath(fileName: String) = File(modelsDir, fileName)

    /**
     * Installed weight/context files for dual-engine bench:
     * LiteRT-LM (`.litertlm`), GGUF/bin for Jackfruit C, optional QNN context bins.
     */
    fun installedModels(): List<File> =
        modelsDir.listFiles { f ->
            f.isFile && !f.name.endsWith(".part") && isModelFileName(f.name)
        }?.sortedBy { it.name } ?: emptyList()

    companion object {
        private val MODEL_SUFFIXES = listOf(
            ".litertlm",
            ".gguf",
            ".bin",
            ".ctx",
            ".serialized.bin",
            ".raw"
        )

        fun isModelFileName(name: String): Boolean {
            val lower = name.lowercase()
            if (lower.endsWith(".part")) return false
            return MODEL_SUFFIXES.any { lower.endsWith(it) }
        }

        fun sanitizeFileName(raw: String): String {
            val base = raw.substringAfterLast('/').substringAfterLast('\\')
                .ifBlank { "imported-${System.currentTimeMillis()}.litertlm" }
            val cleaned = base.replace(Regex("[^A-Za-z0-9._+-]"), "_")
            return if (isModelFileName(cleaned)) cleaned
            else if (cleaned.contains('.')) cleaned
            else "$cleaned.litertlm"
        }

        /** Parse HF repo id or direct URL into a downloadable resolve URL + file name. */
        fun parseHfInput(input: String): Pair<String, String>? {
            val t = input.trim()
            if (t.isEmpty()) return null
            if (t.startsWith("http://") || t.startsWith("https://")) {
                val name = t.substringAfterLast('/').substringBefore('?')
                if (name.isBlank()) return null
                return t to name
            }
            // org/repo or org/repo/file.litertlm
            val parts = t.trim('/').split('/')
            if (parts.size < 2) return null
            val org = parts[0]
            val repo = parts[1]
            return if (parts.size >= 3) {
                val file = parts.drop(2).joinToString("/")
                "https://huggingface.co/$org/$repo/resolve/main/$file" to file.substringAfterLast('/')
            } else {
                // caller should list tree; return repo root marker
                "https://huggingface.co/api/models/$org/$repo/tree/main" to "$org/$repo"
            }
        }
    }

    fun availableBytes(): Long = StatFs(modelsDir.absolutePath).availableBytes

    fun partialFile(fileName: String) = File(modelsDir, "$fileName.part")

    fun delete(file: File): Boolean {
        val part = File(file.parentFile, file.name + ".part")
        part.delete()
        return file.delete()
    }

    fun deletePartial(fileName: String): Boolean = partialFile(fileName).delete()

    fun queryDisplayName(uri: Uri): String? {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && !c.isNull(idx)) {
                    return c.getString(idx)?.takeIf { it.isNotBlank() }
                }
            }
        }
        return uri.lastPathSegment?.substringAfterLast('/')
    }

    suspend fun testHfToken(token: String): HfWhoAmI = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("https://huggingface.co/api/whoami-v2")
            .header("Authorization", "Bearer ${token.trim()}")
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            if (resp.code == 401 || resp.code == 403) {
                throw IllegalStateException("HF token rejected (HTTP ${resp.code})")
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("HF whoami failed: HTTP ${resp.code}")
            }
            val body = resp.body?.string().orEmpty()
            val json = JSONObject(body)
            HfWhoAmI(
                name = json.optString("name").ifBlank { json.optString("fullname", "user") },
                type = json.optString("type", "user")
            )
        }
    }

    suspend fun listHfLitertlmFiles(repoId: String): List<HfRepoFile> = withContext(Dispatchers.IO) {
        val id = repoId.trim().trim('/')
            .removePrefix("https://huggingface.co/")
            .substringBefore("/tree")
            .substringBefore("/resolve")
        val url = "https://huggingface.co/api/models/$id/tree/main"
        val req = authorizedRequest(url)
        client.newCall(req).execute().use { resp ->
            if (resp.code == 401 || resp.code == 403) {
                throw IllegalStateException(
                    "Gated or private repo (HTTP ${resp.code}). Add HF token in Settings and accept the model license on Hugging Face."
                )
            }
            if (!resp.isSuccessful) {
                throw IllegalStateException("HF tree failed: HTTP ${resp.code}")
            }
            val arr = JSONArray(resp.body?.string().orEmpty())
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val path = o.optString("path")
                    if (!path.lowercase().endsWith(".litertlm")) continue
                    val size = o.optLong("size", -1L)
                    add(
                        HfRepoFile(
                            path = path,
                            size = size,
                            url = "https://huggingface.co/$id/resolve/main/$path"
                        )
                    )
                }
            }.sortedBy { it.path }
        }
    }

    /**
     * Download with throttled progress, HTTP Range resume when a `.part` exists, and
     * free-space check. Progress fires at most every 200 ms or 0.5% delta, plus 1.0f at end.
     *
     * [onSupportsResume] is invoked as soon as response headers arrive (before the body
     * read loop) so the UI can switch Pause ↔ Cancel without waiting for completion.
     */
    suspend fun download(
        preset: ModelPreset,
        onProgress: (Float) -> Unit,
        onSupportsResume: (Boolean) -> Unit = {}
    ): DownloadResult = downloadUrl(
        url = preset.url,
        fileName = preset.fileName,
        approximateBytes = preset.approximateBytes,
        onProgress = onProgress,
        onSupportsResume = onSupportsResume
    )

    suspend fun downloadUrl(
        url: String,
        fileName: String,
        approximateBytes: Long,
        onProgress: (Float) -> Unit,
        onSupportsResume: (Boolean) -> Unit = {}
    ): DownloadResult = withContext(Dispatchers.IO) {
        val target = resolveModelPath(fileName)
        val temp = partialFile(fileName)
        val existing = if (temp.exists()) temp.length() else 0L

        val requestBuilder = Request.Builder().url(url)
        applyAuth(requestBuilder)
        if (existing > 0L) {
            requestBuilder.header("Range", "bytes=$existing-")
        }
        val response = client.newCall(requestBuilder.build()).execute()
        response.use { resp ->
            if (resp.code == 401 || resp.code == 403) {
                throw IllegalStateException(
                    "HTTP ${resp.code} — gated model. Save an HF token in Settings and accept the license on Hugging Face."
                )
            }
            if (!resp.isSuccessful && resp.code != 206) {
                throw IllegalStateException("HTTP ${resp.code} for $url")
            }
            val body = resp.body ?: throw IllegalStateException("Empty response body")
            // 206 = Range honored; 200 with existing part means server ignored Range.
            val supportsResume = when {
                resp.code == 206 -> true
                existing > 0L && resp.code == 200 -> false
                else -> true // fresh download; Pause still meaningful if we keep .part
            }
            onSupportsResume(supportsResume)

            val contentLen = body.contentLength()
            val linked = resp.header("X-Linked-Size")?.toLongOrNull()
            val total = when {
                resp.code == 206 && contentLen > 0 -> existing + contentLen
                contentLen > 0 -> contentLen
                linked != null && linked > 0 -> linked
                else -> approximateBytes.coerceAtLeast(1L)
            }

            // Full restart if server ignored Range
            if (existing > 0L && resp.code != 206) {
                temp.delete()
            }
            val startAt = if (resp.code == 206) existing else 0L
            if (availableBytes() < (total - startAt) * 1.15) {
                throw IllegalStateException(
                    "Not enough free space: need ${(total - startAt) / 1_000_000} MB, have ${availableBytes() / 1_000_000} MB"
                )
            }

            var written = startAt
            var lastEmitMs = 0L
            var lastEmitPct = -1f
            fun emit(force: Boolean = false) {
                val pct = (written.toFloat() / total.coerceAtLeast(1L)).coerceIn(0f, 1f)
                val now = System.currentTimeMillis()
                if (force ||
                    now - lastEmitMs >= 200L ||
                    pct - lastEmitPct >= 0.005f
                ) {
                    lastEmitMs = now
                    lastEmitPct = pct
                    onProgress(pct)
                }
            }

            val sink = if (resp.code == 206 && startAt > 0L) {
                temp.sink(append = true).buffer()
            } else {
                temp.sink(append = false).buffer()
            }
            sink.use { buffered ->
                val source = body.source()
                val buffer = Buffer()
                while (true) {
                    coroutineContext.ensureActive()
                    val read = source.read(buffer, 64 * 1024)
                    if (read == -1L) break
                    buffered.write(buffer, read)
                    written += read
                    emit()
                }
                buffered.flush()
            }
            onProgress(1.0f)

            if (!temp.renameTo(target)) {
                temp.copyTo(target, overwrite = true)
                temp.delete()
            }
            DownloadResult(target, supportsResume)
        }
    }

    /**
     * Import via `.part` temp then atomic rename so a failed/mid-stream copy never
     * leaves a truncated `.litertlm` that [installedModels] would treat as ready.
     */
    suspend fun importFromUri(uri: Uri, fileName: String): File = withContext(Dispatchers.IO) {
        val size = queryUriSize(uri)
        if (size > 0L && availableBytes() < size * 1.15) {
            throw IllegalStateException(
                "Not enough free space: need ${size / 1_000_000} MB, have ${availableBytes() / 1_000_000} MB"
            )
        }
        val safeName = sanitizeFileName(fileName)
        val target = resolveModelPath(safeName)
        val part = partialFile(safeName)
        part.delete()
        try {
            val input = contentResolver.openInputStream(uri)
                ?: throw IllegalStateException("Cannot open $uri")
            input.use { source ->
                part.outputStream().use { sink -> source.copyTo(sink) }
            }
            if (!part.renameTo(target)) {
                part.copyTo(target, overwrite = true)
                part.delete()
            }
            target
        } catch (t: Throwable) {
            part.delete()
            target.takeIf { it.exists() && it.length() == 0L }?.delete()
            throw t
        }
    }

    private fun authorizedRequest(url: String): Request {
        val b = Request.Builder().url(url).get()
        applyAuth(b)
        return b.build()
    }

    private fun applyAuth(builder: Request.Builder) {
        hfTokenRef.get()?.let { tok ->
            builder.header("Authorization", "Bearer $tok")
        }
    }

    private fun queryUriSize(uri: Uri): Long {
        contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.SIZE)
                if (idx >= 0 && !c.isNull(idx)) return c.getLong(idx)
            }
        }
        return runCatching {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
        }.getOrDefault(-1L)
    }
}
