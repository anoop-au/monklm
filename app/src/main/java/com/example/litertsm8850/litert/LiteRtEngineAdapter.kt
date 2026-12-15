package com.example.litertsm8850.litert

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Message
import com.google.ai.edge.litertlm.SamplerConfig
import com.google.ai.edge.litertlm.ThinkingConfig
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.TimeoutException
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.measureTimeMillis

/**
 * LiteRT-LM path — all com.google.ai.edge.litertlm.* usage lives here.
 * Baseline / fallback engine for the Bigger Jackfruit dual-engine testbed.
 */
class LiteRtEngineAdapter(
    private val context: Context
) : InferenceEngine {

    override val id: String = InferenceEngine.ID_LITERT
    override val displayName: String = "LiteRT-LM"

    private var engine: Engine? = null
    private var conversation: Conversation? = null
    private var resolvedLabel: String = "none"
    private var maxTokens: Int = EngineLifecycleController.DEFAULT_MAX_TOKENS
    private var systemInstruction: String? = null
    private var enableThinking: Boolean = false
    private var thinkingBudget: Int = 512
 private var temperature: Float = 1.0f
 private var topP: Float = 0.95f
 private var topK: Int = 40
 private var progressListener: ((String) -> Unit)? = null
 private var fallbackFrom: String? = null

 override fun setLoadProgress(listener: ((String) -> Unit)?) {
     progressListener = listener
 }

 override fun fallbackNote(): String? {
     val failed = fallbackFrom ?: return null
     val resolved = resolvedLabel
     if (resolved == "none" || failed.equals(resolved, ignoreCase = true)) return null
     return com.example.litertsm8850.LoadMessages.fallbackNote(failed, resolved)
 }

    // Wider upper bound so Settings can pass 8192 / 32768 for long-context experiments.
    override fun contextTokenBounds(): IntRange = 512..32768

    override fun capabilities(): EngineCapabilities = EngineCapabilities(
        supportsStreaming = true,
        supportsMultimodal = true,
        supportsNpu = true,
        supportsGpu = true,
        notes = "litertlm-android 0.20.0 baseline"
    )

    override suspend fun load(
        modelPath: String,
        backendLabel: String?,
        maxNumTokens: Int,
        systemInstruction: String?,
        enableThinking: Boolean,
        thinkingTokenBudget: Int,
        temperature: Float,
        topP: Float,
        topK: Int
        ) {
        teardown()
        this.systemInstruction = systemInstruction?.trim()?.takeIf { it.isNotEmpty() }
        this.enableThinking = enableThinking
        this.thinkingBudget = thinkingTokenBudget.coerceIn(64, 4096)
 this.temperature = temperature.coerceIn(0f, 2f)
 this.topP = topP.coerceIn(0.05f, 1f)
 this.topK = topK.coerceIn(1, 200)
        maxTokens = maxNumTokens.coerceIn(contextTokenBounds())
        val file = File(modelPath)
        if (!file.isFile) throw IllegalArgumentException("Model not found: $modelPath")

        val option = BackendOrder.parse(backendLabel)
        val backends = resolveBackends(option, modelPath)
        fallbackFrom = null
        var lastError: Throwable? = null
        var skippedFirst = false
        measureTimeMillis {
            for ((index, backend) in backends.withIndex()) {
                val label = backend.name
                if (label == "NPU") {
                    val dir = context.applicationInfo.nativeLibraryDir
                    if (dir.isNullOrBlank()) {
                        lastError = IllegalStateException("NPU nativeLibraryDir is missing")
                        Timber.w("Skipping NPU: nativeLibraryDir is empty")
                        progressListener?.invoke("NPU nativeLibraryDir missing — trying next backend")
                        if (index == 0) skippedFirst = true
                        continue
                    }
                    Timber.i("Backend.NPU nativeLibraryDir=%s", dir)
                }
                var abandoned = false
                var attempt: Engine? = null
                try {
                    progressListener?.invoke(
                        com.example.litertsm8850.LoadMessages.mapping(file.length(), label)
                    )
                    val vision = if (looksMultimodal(modelPath)) backend else null
                    val audio = if (looksAudio(modelPath)) backend else null
                    val config = EngineConfig(
                        modelPath = file.absolutePath,
                        backend = backend,
                        visionBackend = vision,
                        audioBackend = audio,
                        maxNumTokens = maxTokens,
                        cacheDir = context.cacheDir.absolutePath
                    )
                    val newEngine = Engine(config)
                    attempt = newEngine
                    initializeBounded(newEngine, label)
                    progressListener?.invoke(com.example.litertsm8850.LoadMessages.warming(label))
                    engine = newEngine
                    resolvedLabel = label
                    conversation = newEngine.createConversation(buildConversationConfig())
                    if (skippedFirst || index > 0) {
                        val failed = fallbackFrom ?: backends.first().name
                        fallbackFrom = failed
                    }
                    lastError = null
                    break
                } catch (t: Throwable) {
                    if (t is CancellationException) throw t
                    lastError = t
                    abandoned = t.message?.contains("timed out", ignoreCase = true) == true
                    if (index == 0 || fallbackFrom == null) fallbackFrom = label
                    skippedFirst = true
                    Timber.w(t, "LiteRT init failed for backend %s", label)
                    if (!abandoned) {
                        runCatching { (attempt ?: engine)?.close() }
                    } else {
                        Timber.w("Leaving timed-out %s init running; will not close it from this thread", label)
                    }
                    engine = null
                    conversation = null
                    resolvedLabel = "none"
                    val next = backends.getOrNull(index + 1)?.name
                    if (next != null) {
                        progressListener?.invoke(
                            com.example.litertsm8850.LoadMessages.tryingNext(label, next)
                        )
                    }
                }
            }
        }
        if (engine == null) {
            throw lastError ?: IllegalStateException("LiteRT engine init failed")
        }
    }

    override fun resolvedBackendLabel(): String = resolvedLabel

    override suspend fun stream(
        prompt: String,
        imagePath: String?,
        audioPath: String?,
        cancelFlag: AtomicBoolean,
        onChunk: (String) -> Unit
    ): StreamResult {
        val conv = conversation
            ?: return StreamResult(ok = false, error = "No model loaded")

        val startedAt = System.nanoTime()
        var firstTokenNs = -1L
        var chunks = 0
        return try {
            val message = buildUserMessage(prompt, imagePath, audioPath)
            conv.sendMessageAsync(message).collect { chunk ->
                if (cancelFlag.get()) {
                    runCatching { conv.cancelProcess() }
                    throw CancellationException("stream cancelled")
                }
                if (firstTokenNs < 0) firstTokenNs = System.nanoTime()
                chunks++
                val text = runCatching { chunk.toString() }.getOrDefault("")
                if (text.isNotEmpty()) onChunk(text)
            }
            val endNs = System.nanoTime()
            val elapsedMs = (endNs - startedAt) / 1_000_000
            val ttftMs = if (firstTokenNs > 0) (firstTokenNs - startedAt) / 1_000_000 else -1L
            val decodeMs = if (firstTokenNs > 0) (endNs - firstTokenNs) / 1_000_000 else 0L
            val generated = chunks.coerceAtLeast(if (chunks > 0) 1 else 0)
            val decodeToks = (chunks - 1).coerceAtLeast(if (chunks > 0) 1 else 0)
            StreamResult(
                ok = true,
                chunks = chunks,
                ttftMs = ttftMs,
                decodeMs = decodeMs,
                elapsedMs = elapsedMs,
                promptTokens = estimateTokens(prompt),
                generatedTokens = decodeToks.coerceAtLeast(generated)
            )
        } catch (ce: CancellationException) {
            if (!cancelFlag.get()) throw ce
            StreamResult(ok = false, cancelled = true, chunks = chunks)
        } catch (t: Throwable) {
            Timber.e(t, "LiteRT stream failed")
            StreamResult(ok = false, error = t.message ?: t.toString(), chunks = chunks)
        }
    }

    override suspend fun resetConversation() {
        runCatching { conversation?.close() }
        conversation = engine?.createConversation(buildConversationConfig())
    }

    override fun cancelProcess() {
        runCatching { conversation?.cancelProcess() }
    }

    override fun close() {
        teardown()
    }

    private fun buildConversationConfig(): ConversationConfig {
        val sys = systemInstruction
        val thinking = if (enableThinking) {
            ThinkingConfig(enableThinking = true, thinkingTokenBudget = thinkingBudget)
        } else {
            ThinkingConfig(enableThinking = false)
        }
        val sampler = SamplerConfig(
        topK = topK,
        topP = topP.toDouble(),
        temperature = temperature.toDouble(),
        seed = 0
        )
        return if (sys != null) {
        ConversationConfig(
        systemInstruction = Contents.of(sys),
        samplerConfig = sampler,
        thinkingConfig = thinking
        )
        } else {
        ConversationConfig(samplerConfig = sampler, thinkingConfig = thinking)
        }
    }

    private fun teardown() {
        runCatching {
            conversation?.close()
            engine?.close()
        }
        conversation = null
        engine = null
        resolvedLabel = "none"
    }

    private fun buildUserMessage(prompt: String, imagePath: String?, audioPath: String?): Message {
        val parts = mutableListOf<Content>()
        if (prompt.isNotBlank()) parts += Content.Text(prompt)
        val img = imagePath?.takeIf { it.isNotBlank() && File(it).isFile }
        if (img != null) parts += Content.ImageFile(img)
        val aud = audioPath?.takeIf { it.isNotBlank() && File(it).isFile }
        if (aud != null) parts += Content.AudioFile(aud)
        return when {
            parts.isEmpty() -> Message.user(prompt.ifBlank { " " })
            parts.size == 1 && parts[0] is Content.Text -> Message.user(prompt)
            else -> Message.user(Contents.of(*parts.toTypedArray()))
        }
    }

    private fun initializeBounded(engine: Engine, backendName: String) {
        val executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "LiteRtInit-$backendName").apply { isDaemon = true }
        }
        val future = executor.submit<Unit> { engine.initialize() }
        try {
            future.get(com.example.litertsm8850.LoadTiming.INIT_TIMEOUT_MS, TimeUnit.MILLISECONDS)
        } catch (timeout: TimeoutException) {
            future.cancel(true)
            throw IllegalStateException(
                "initialize() timed out after ${com.example.litertsm8850.LoadTiming.INIT_TIMEOUT_MS / 1000}s on $backendName",
                timeout
            )
        } catch (wrapped: java.util.concurrent.ExecutionException) {
            throw wrapped.cause ?: wrapped
        } finally {
            executor.shutdown()
        }
    }

    private fun resolveBackends(option: BackendOrder.Option, modelPath: String): List<Backend> {
        val nativeLibraryDir = context.applicationInfo.nativeLibraryDir
        val npu = Backend.NPU(nativeLibraryDir = nativeLibraryDir)
        val gpu = Backend.GPU()
        val cpu = Backend.CPU(numOfThreads = 4)
        return BackendOrder.labels(option, modelPath).map { label ->
            when (label) {
                "NPU" -> npu
                "GPU" -> gpu
                else -> cpu
            }
        }
    }

    private fun looksMultimodal(path: String): Boolean {
        val n = path.lowercase()
        return listOf("fastvlm", "vision", "vl_", "-vl", "gemma-4", "medgemma", "e2b", "e4b")
            .any { it in n }
    }

    private fun looksAudio(path: String): Boolean {
        val n = path.lowercase()
        return listOf("audio", "lfm2.5-audio", "gemma-4").any { it in n }
    }

    private fun estimateTokens(text: String): Int = (text.length / 4).coerceAtLeast(1)
}
