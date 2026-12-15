package com.example.litertsm8850

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.app.ActivityManager
import android.content.ClipData
import android.content.ClipboardManager
import com.example.litertsm8850.data.AppSettings
import com.example.litertsm8850.data.ChatHistoryStore
import com.example.litertsm8850.data.ChatModes
import com.example.litertsm8850.data.DocumentTextExtractor
import com.example.litertsm8850.data.HfRepoFile
import com.example.litertsm8850.data.MODEL_PRESETS
import com.example.litertsm8850.data.ModelCategory
import com.example.litertsm8850.data.ModelPreset
import com.example.litertsm8850.data.ModelRepository
import com.example.litertsm8850.data.NotesStore
import com.example.litertsm8850.data.StoredChatMessage
import com.example.litertsm8850.data.StoredConversation
import com.example.litertsm8850.ipc.IpcKeys
import com.example.litertsm8850.service.LiteRtInferenceService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicLong

class LiteRtViewModel(app: Application) : AndroidViewModel(app) {
    private val appCtx = LiteRtApp.from(app)
    private val repo: ModelRepository = appCtx.modelRepository
    val settings: AppSettings = appCtx.appSettings
    private val chatStore: ChatHistoryStore = appCtx.chatHistoryStore
    private val idGen = AtomicLong(1)
    private val mainHandler = Handler(Looper.getMainLooper())

    var tab by mutableStateOf(AppTab.Chat)
    var notice by mutableStateOf("")
    var boundState by mutableStateOf(false)
    var modelLoaded by mutableStateOf(false)
    var enginePhase by mutableStateOf<EnginePhase>(EnginePhase.Unloaded)
    var backendNote by mutableStateOf<String?>(null)
    var deviceProfile by mutableStateOf(DeviceProfile(0L, 0L, 0L))
    var compatibleOnly by mutableStateOf(true)
    /** File name whose last download was blocked but may be overridden. */
    var ramOverrideFile by mutableStateOf<String?>(null)
    private var loadWatchdog: Job? = null
    var activeModelName by mutableStateOf("No model")
    var activeModelPath by mutableStateOf("")
    var selectedBackend by mutableStateOf(
        UiBackend.entries.firstOrNull { it.wire == settings.backendWire } ?: UiBackend.AUTO
    )
    var selectedEngine by mutableStateOf(
        UiEngine.entries.firstOrNull { it.wire == settings.engineWire } ?: UiEngine.LITERT
    )
    var resolvedBackend by mutableStateOf("-")
    var resolvedEngine by mutableStateOf(UiEngine.LITERT.wire)
    var kvTokens by mutableIntStateOf(0)
    var maxTokens by mutableIntStateOf(settings.maxTokens)
    var coldLoadMs by mutableLongStateOf(-1L)
    var ttftMs by mutableLongStateOf(-1L)
    var tokPerSec by mutableFloatStateOf(0f)
    var prefillTokPerSec by mutableFloatStateOf(0f)
    var promptTokens by mutableIntStateOf(0)
    var generatedTokens by mutableIntStateOf(0)
    var decodeMs by mutableLongStateOf(-1L)
    var rssMb by mutableLongStateOf(0L)
    var nativeHeapMb by mutableLongStateOf(0L)
    var peakRssMb by mutableLongStateOf(0L)
    var peakNativeMb by mutableLongStateOf(0L)
    var thermalStatus by mutableIntStateOf(0)
    var batteryTempC by mutableFloatStateOf(-1f)
    var batteryTempBeforeC by mutableFloatStateOf(-1f)
    var batteryTempAfterC by mutableFloatStateOf(-1f)
    var throttled by mutableStateOf(false)
    var lastProbeJson by mutableStateOf("")
    val probeLog = mutableStateListOf<String>()
    var sending by mutableStateOf(false)
    var stressActive by mutableStateOf(false)
    var stressTurn by mutableIntStateOf(0)
    var stressTotal by mutableIntStateOf(0)
    var draft by mutableStateOf("")
    var benchRepeat by mutableIntStateOf(1)
    var stressKeepKv by mutableStateOf(settings.stressKeepKv)
    var longPrefillTokens by mutableIntStateOf(0) // 0=off, 512/1024/1536
    var settingsMaxTokens by mutableIntStateOf(settings.maxTokens)
 var temperature by mutableFloatStateOf(settings.temperature)
 var topP by mutableFloatStateOf(settings.topP)
 var topK by mutableIntStateOf(settings.topK)
 var readingMode by mutableStateOf(settings.readingMode)
    var chatOpen by mutableStateOf(false)
    var readingText by mutableStateOf<String?>(null)
    var modelQuery by mutableStateOf("")
    var portrait by mutableStateOf(true)
    /** Shared frame clock (ms) so Focus animation phase survives fold/unfold recomposition. */
    var frameClockMs by mutableLongStateOf(0L)
    /** FoldingFeature state reported by androidx.window: "flat", "half", or "folded" (21:9 cover). */
    var foldState by mutableStateOf("flat")
    /** True when the current window is the 21:9 cover. UI and auto-trigger both read this. */
    var coverScreen by mutableStateOf(false)
    /** Shared motion gate: false on ON_PAUSE, battery saver, animator scale 0, or idle chat occlusion. */
    var ambientMotion by mutableStateOf(true)
    /** End-of-session chime on the cover glance bell control. */
    var focusBell by mutableStateOf(true)
    var showSettings by mutableStateOf(false)
    var showAddHf by mutableStateOf(false)
    var hfRepoInput by mutableStateOf("")
    var hfListing by mutableStateOf<List<HfRepoFile>>(emptyList())
    var hfListingBusy by mutableStateOf(false)
    var hfTokenDraft by mutableStateOf(settings.hfToken)
    var hfTokenStatus by mutableStateOf("")
    var thinkingEnabled by mutableStateOf(settings.thinkingEnabled)
    var thinkingBudget by mutableIntStateOf(settings.thinkingBudget)
    var chatModeId by mutableStateOf(settings.chatModeId)
    var customSystemPrompt by mutableStateOf(settings.customSystemPrompt)
    var modelCategoryFilter by mutableStateOf<ModelCategory?>(null)
    var dismissibleError by mutableStateOf<String?>(null)
    var conversationId by mutableStateOf(UUID.randomUUID().toString())

    /** Pending multimodal / document attachments for the next send. */
    var pendingAttachments by mutableStateOf<List<PendingAttachment>>(emptyList())

    // Focus session
    var focusDurationSec by mutableIntStateOf(25 * 60)
    var focusRemainingSec by mutableIntStateOf(25 * 60)
    var focusRunning by mutableStateOf(false)
    var focusWaterSounds by mutableStateOf(settings.focusWaterSounds)
    var focusSoundscape by mutableStateOf(FocusSoundscape.fromId(settings.focusSoundscape))
    var auraTheme by mutableStateOf(AuraTheme.fromId(settings.auraTheme))
    var focusMotion by mutableStateOf(true)
 /** Fraction of the Focus screen covered by chat content when the conversation is open in the Chat tab. */
 var chatCoverFraction by mutableFloatStateOf(0f)

 /** Fraction of the Focus screen currently covered by a modal sheet, the reading overlay, or open chat (1f = fully covered). */
 val focusCovered: Float
  get() = when {
   showSettings || showAddHf || readingText != null -> 1f
   tab == AppTab.Chat && chatOpen -> chatCoverFraction
   else -> 0f
  }

 /** Turn reading mode on/off from the conversation; turning it on opens the latest long answer in the reader. */
 fun toggleReadingModeInChat() {
  val next = !readingMode
  readingMode = next
  readingText = if (next) messages.lastOrNull { it.role == MsgRole.Assistant && it.text.isNotBlank() }?.text else null
 }
    private var focusJob: Job? = null

    // Notes (plain notepad)
    var notes by mutableStateOf<List<NoteItem>>(emptyList())
    var activeNoteId by mutableStateOf<String?>(null)
    var noteTitleDraft by mutableStateOf("")
    var noteBodyDraft by mutableStateOf("")
    /** Wall-clock of the last explicit Save tap. 0 hides the editor confirmation. */
    var noteSavedAtMs by mutableLongStateOf(0L)
    var captureDraft by mutableStateOf("")
    var noteShelf by mutableStateOf("Today")
    private val notesStore: NotesStore = appCtx.notesStore

    val messages = mutableStateListOf<ChatMsg>()
    val history = mutableStateListOf<BenchHistory>()
    val tpsSamples = mutableStateListOf<Float>()
    val modelCards = mutableStateListOf<ModelCardState>()
    val matrixResults = mutableStateListOf<MatrixRow>()
    val purgeLoopLog = mutableStateListOf<String>()
    @Volatile private var matrixActive = false
    @Volatile private var purgeLoopActive = false

    private val downloadJobs = mutableMapOf<String, Job>()
    /** Per-file HTTP Range support; defaults true until headers arrive. */
    private val resumeByFile = mutableMapOf<String, Boolean>()
    private var outbound: Messenger? = null
    private var bound = false

    // Stream coalescing
    private var streamingAssistantId: Long? = null
    private var streamBuf = StringBuilder()
    private var streamFlushJob: Job? = null
    private var streamStartedAtNs = 0L
    private var streamChunkCount = 0
    private var pendingMediaCachePaths: List<String> = emptyList()

    private val incoming = Messenger(object : Handler(Looper.getMainLooper()) {
        override fun handleMessage(msg: Message) {
            val d = msg.data ?: return
            d.classLoader = getApplication<Application>().classLoader
            when (msg.what) {
                IpcKeys.MSG_STATUS -> onStatus(d)
                IpcKeys.MSG_TELEMETRY -> onTelemetry(d)
                IpcKeys.MSG_ERROR -> {
                    val reason = d.getString(IpcKeys.KEY_ERROR) ?: "Engine error"
                    notice = "Error: $reason"
                    dismissibleError = reason
                    if (enginePhase is EnginePhase.Initializing) {
                        val id = (enginePhase as EnginePhase.Initializing).modelId
                        failLoad(id, reason)
                    }
                    sending = false
                    stressActive = false
                    streamingAssistantId = null
                    streamBuf.clear()
                }
            }
        }
    })

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            outbound = Messenger(service)
            bound = true
            boundState = true
            sendIpc(IpcKeys.MSG_REGISTER_CLIENT, Bundle.EMPTY)
            notice = "Engine connected"
            refreshModels()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            outbound = null
            bound = false
            boundState = false
            modelLoaded = false
            enginePhase = EnginePhase.Unloaded
            loadWatchdog?.cancel()
            resolvedBackend = "none"
            kvTokens = 0
            sending = false
            stressActive = false
            notice = "Engine purged"
            refreshModels()
        }
    }

    init {
        repo.setHfToken(settings.hfToken)
        Lr.theme = auraTheme
        FocusSoundEngine.theme = focusSoundscape
        refreshDeviceProfile()
        refreshModels()
        bindEngine()
        viewModelScope.launch { restoreChatHistory() }
        refreshNotes()
    }

    override fun onCleared() {
        loadWatchdog?.cancel()
        focusJob?.cancel()
        focusJob = null
        runCatching {
            outbound?.send(Message.obtain(null, IpcKeys.MSG_UNREGISTER_CLIENT).apply { replyTo = incoming })
        }
        if (bound) runCatching {
            getApplication<Application>().unbindService(connection)
        }
        bound = false
        outbound = null
        // Downloads survive Activity death via ViewModel; cancel only when process dies.
        downloadJobs.values.forEach { it.cancel() }
        super.onCleared()
    }

    fun cycleBackend() {
        selectedBackend = when (selectedBackend) {
            UiBackend.AUTO -> UiBackend.GPU
            UiBackend.GPU -> UiBackend.CPU
            UiBackend.CPU -> UiBackend.NPU
            UiBackend.NPU -> UiBackend.AUTO
        }
        notice = "Backend preference: ${selectedBackend.wire}"
    }

    fun selectTab(t: AppTab) {
        tab = t
        notice = ""
        if (t == AppTab.Models) refreshModels()
        if (t == AppTab.Note) refreshNotes()
    }

    fun goToModels() {
        tab = AppTab.Models
        notice = ""
        refreshModels()
    }

    // —— Focus ——
    fun setFocusDuration(minutes: Int) {
        val sec = (minutes * 60).coerceIn(60, 45 * 60)
        focusDurationSec = sec
        if (!focusRunning) focusRemainingSec = sec
    }

    fun toggleFocus() {
        if (focusRunning) {
            focusJob?.cancel()
            focusJob = null
            focusRunning = false
        } else {
            if (focusRemainingSec <= 0) focusRemainingSec = focusDurationSec
            focusRunning = true
            focusJob = viewModelScope.launch {
                while (isActive && focusRemainingSec > 0) {
                    delay(1000)
                    focusRemainingSec -= 1
                }
                focusRunning = false
                focusJob = null
                if (focusRemainingSec <= 0) chimeFocusBell()
            }
        }
    }

    fun resetFocus() {
        focusJob?.cancel()
        focusJob = null
        focusRunning = false
        focusRemainingSec = focusDurationSec
    }

    fun focusClockLabel(): String {
        val s = focusRemainingSec.coerceAtLeast(0)
        return "%d:%02d".format(s / 60, s % 60)
    }

    private fun chimeFocusBell() {
        if (!focusBell) return
        runCatching {
            val tg = android.media.ToneGenerator(android.media.AudioManager.STREAM_NOTIFICATION, 50)
            tg.startTone(android.media.ToneGenerator.TONE_PROP_ACK, 180)
            mainHandler.postDelayed({ runCatching { tg.release() } }, 500)
        }
    }

    // —— Notes ——
    // All NotesStore I/O is suspend (Dispatchers.IO); these launch and publish state on Main.
    fun refreshNotes() {
    viewModelScope.launch {
    val list = notesStore.list()
    notes = list
    val id = activeNoteId ?: return@launch
    val n = notesStore.get(id) ?: return@launch
    noteTitleDraft = n.title
    noteBodyDraft = n.body
    }
    }

    fun selectAura(theme: AuraTheme) {
        auraTheme = theme
        Lr.theme = theme
        settings.auraTheme = theme.id
    }

    fun selectSoundscape(scape: FocusSoundscape) {
        focusSoundscape = scape
        settings.focusSoundscape = scape.id
        FocusSoundEngine.theme = scape
    }

    fun captureThought() {
        val text = captureDraft.trim()
        if (text.isEmpty()) return
        val shelf = noteShelf
        captureDraft = ""
        viewModelScope.launch {
            val title = text.lineSequence().firstOrNull()?.take(48)?.ifBlank { null } ?: "Untitled"
            val n = notesStore.create(title, text, shelf)
            noteSavedAtMs = n.updatedAtMs
            notes = notesStore.list()
        }
    }

    fun askNote(action: String) {
        val source = noteBodyDraft.ifBlank {
            notes.firstOrNull { it.category == noteShelf }?.body ?: notes.firstOrNull()?.body
        }.orEmpty()
        if (source.isBlank()) {
            dismissibleError = "Write a note first."
            return
        }
        if (!modelLoaded) {
            dismissibleError = "Load a model on this device first."
            tab = AppTab.Models
            return
        }
        val prompt = when (action) {
            "Clarify" -> "Clarify this note. Keep my meaning. Stay concise:\n\n$source"
            "Steps" -> "Turn this note into a short ordered list of steps:\n\n$source"
            else -> "Summarise this note in a few calm sentences:\n\n$source"
        }
        draft = prompt
        tab = AppTab.Chat
        chatOpen = true
        sendPrompt()
    }

    fun newNote() {
    viewModelScope.launch {
    val n = notesStore.create(title = "Untitled", body = "", category = noteShelf)
    activeNoteId = n.id
    noteTitleDraft = n.title
    noteBodyDraft = n.body
    noteSavedAtMs = 0L
    notes = notesStore.list()
    }
    }

    fun openNote(id: String) {
    noteSavedAtMs = 0L
    viewModelScope.launch {
    val n = notesStore.get(id) ?: return@launch
    activeNoteId = n.id
    noteTitleDraft = n.title
    noteBodyDraft = n.body
    }
    }

    fun saveActiveNote(confirm: Boolean = false) {
    val id = activeNoteId ?: return
    val body = noteBodyDraft
    val title = noteTitleDraft.ifBlank {
    body.lineSequence().firstOrNull()?.take(48)?.ifBlank { null } ?: "Untitled"
    }
    noteTitleDraft = title
    if (confirm) noteSavedAtMs = System.currentTimeMillis()
    viewModelScope.launch {
    try {
    val saved = notesStore.save(NoteItem(id, title, body, System.currentTimeMillis()))
    notes = notesStore.list()
    if (confirm) noteSavedAtMs = saved.updatedAtMs
    } catch (ce: kotlinx.coroutines.CancellationException) {
    throw ce
    } catch (t: Exception) {
    if (confirm) {
    noteSavedAtMs = 0L
    dismissibleError = "Note save failed: ${t.message ?: "unknown error"}"
    }
    }
    }
    }

    fun deleteActiveNote() {
    val id = activeNoteId ?: return
    activeNoteId = null
    noteTitleDraft = ""
    noteBodyDraft = ""
    noteSavedAtMs = 0L
    viewModelScope.launch {
    notesStore.delete(id)
    notes = notesStore.list()
    }
    }

    fun closeNote() {
    if (activeNoteId != null) saveActiveNote()
    activeNoteId = null
    noteTitleDraft = ""
    noteBodyDraft = ""
    noteSavedAtMs = 0L
    }

    fun loadModel(path: String = activeModelPath) {
        if (enginePhase is EnginePhase.Initializing) return
        if (path.isBlank()) {
            notice = "Pick or download a model first."
            dismissibleError = notice
            return
        }
        refreshDeviceProfile()
        val file = File(path)
        val preset = MODEL_PRESETS.firstOrNull {
            absoluteModelPath(it.fileName) == path || it.fileName == file.name
        }
        val bytes = if (file.isFile) file.length() else preset?.approximateBytes ?: 0L
        val tokens = preset?.recommendedMaxTokens ?: settingsMaxTokens
        when (val gate = DeviceCapability.gateLoad(deviceProfile, bytes, tokens)) {
            is LoadGate.Block -> {
                dismissibleError = gate.message
                notice = gate.message
                enginePhase = EnginePhase.Error(file.name, gate.message)
                return
            }
            LoadGate.Allow -> Unit
        }
        activeModelPath = path
        activeModelName = preset?.name ?: file.nameWithoutExtension.ifBlank { file.name }
        persistSettings()
        val modelId = file.name.ifBlank { activeModelName }
        val backend = selectedBackend.wire
        backendNote = null
        enginePhase = EnginePhase.Initializing(
            modelId = modelId,
            backend = backend,
            progressMessage = LoadMessages.mapping(bytes, backend)
        )
        notice = enginePhase.let { (it as EnginePhase.Initializing).progressMessage }
        armLoadWatchdog(modelId, backend)
        val system = ChatModes.resolveSystemInstruction(chatModeId, customSystemPrompt)
        val sent = sendIpc(
            IpcKeys.MSG_LOAD_MODEL,
            Bundle().apply {
                putString(IpcKeys.KEY_MODEL_PATH, path)
                putString(IpcKeys.KEY_BACKEND, backend)
                putString(IpcKeys.KEY_ENGINE, selectedEngine.wire)
                putInt(IpcKeys.KEY_MAX_TOKENS, settingsMaxTokens)
                putString(IpcKeys.KEY_SYSTEM_INSTRUCTION, system)
                putBoolean(IpcKeys.KEY_ENABLE_THINKING, thinkingEnabled)
                putInt(IpcKeys.KEY_THINKING_BUDGET, thinkingBudget)
                putFloat(IpcKeys.KEY_TEMPERATURE, temperature)
                putFloat(IpcKeys.KEY_TOP_P, topP)
                putInt(IpcKeys.KEY_TOP_K, topK)
            }
        )
        if (!sent) {
            failLoad(modelId, notice.ifBlank { "Engine process not bound" })
        }
    }

    fun retryLoad(backend: UiBackend) {
        selectedBackend = backend
        settings.backendWire = backend.wire
        val path = activeModelPath.ifBlank {
            val id = (enginePhase as? EnginePhase.Error)?.modelId ?: return
            absoluteModelPath(id)
        }
        enginePhase = EnginePhase.Unloaded
        loadModel(path)
    }

    private fun armLoadWatchdog(modelId: String, backend: String) {
        loadWatchdog?.cancel()
        val wait = LoadTiming.uiWatchdogMs(backend)
        loadWatchdog = viewModelScope.launch {
            delay(wait)
            if (enginePhase is EnginePhase.Initializing) {
                failLoad(modelId, "Load timed out after ${wait / 1000}s on $backend. No ready signal from the engine.")
            }
        }
    }

    private fun failLoad(modelId: String, reason: String) {
        loadWatchdog?.cancel()
        loadWatchdog = null
        modelLoaded = false
        enginePhase = EnginePhase.Error(modelId, reason)
        dismissibleError = reason
        notice = reason
        refreshModels()
    }

    private fun refreshDeviceProfile() {
        deviceProfile = DeviceCapabilityChecker(getApplication()).profile()
    }

    fun runHwProbe() {
        notice = "M1 hardware probe…"
        sendIpc(IpcKeys.MSG_RUN_HW_PROBE, Bundle.EMPTY)
    }

    fun runKernelBench(rows: Int = 128, cols: Int = 1024, reps: Int = 100, warmup: Int = 10) {
        notice = "M2 kernel bench…"
        sendIpc(
            IpcKeys.MSG_RUN_KERNEL_BENCH,
            Bundle().apply {
                putInt(IpcKeys.KEY_KERNEL_ROWS, rows)
                putInt(IpcKeys.KEY_KERNEL_COLS, cols)
                putInt(IpcKeys.KEY_KERNEL_REPS, reps)
                putInt(IpcKeys.KEY_KERNEL_WARMUP, warmup)
            }
        )
    }

    fun resetKv() {
        sendIpc(IpcKeys.MSG_RESET_KV, Bundle.EMPTY)
        kvTokens = 0
        notice = "KV cache cleared — 0 / $maxTokens tokens."
    }

    fun stopAndPurge() {
        viewModelScope.launch { persistChatHistory() }
        kvTokens = 0
        modelLoaded = false
        enginePhase = EnginePhase.Unloaded
        loadWatchdog?.cancel()
        sending = false
        stressActive = false
        notice = "Model purged from :ai. Chat history kept on device."
        sendIpc(IpcKeys.MSG_STOP_AND_PURGE, Bundle.EMPTY)
        unbindAndRebindLater()
    }

    fun clearChat() {
        messages.clear()
        chatOpen = false
        readingText = null
        conversationId = UUID.randomUUID().toString()
        viewModelScope.launch { chatStore.clearActive() }
        notice = "Chat cleared."
    }

    fun cancelGeneration() {
        sendIpc(IpcKeys.MSG_CANCEL, Bundle.EMPTY)
        notice = "Cancel requested…"
    }

    fun setPendingImage(uri: Uri?) {
        if (uri == null) return
        val label = uri.lastPathSegment ?: "image"
        pendingAttachments = pendingAttachments + PendingAttachment(AttachmentKind.Image, uri, label)
        notice = "Image attached: $label"
    }

    fun setPendingAudio(uri: Uri?) {
        if (uri == null) return
        val label = uri.lastPathSegment ?: "audio"
        pendingAttachments = pendingAttachments + PendingAttachment(AttachmentKind.Audio, uri, label)
        notice = "Audio attached: $label"
    }

    fun setPendingDocument(uri: Uri?) {
        if (uri == null) return
        viewModelScope.launch {
            runCatching {
                val budgetChars = (settingsMaxTokens * 3).coerceIn(2000, 48_000)
                DocumentTextExtractor.extract(
                    getApplication<Application>().contentResolver,
                    uri,
                    maxChars = budgetChars
                )
            }.onSuccess { doc ->
                pendingAttachments = pendingAttachments + PendingAttachment(
                    kind = AttachmentKind.Document,
                    uri = uri,
                    label = doc.fileName,
                    estimatedTokens = doc.estimatedTokens,
                    extractedText = doc.text
                )
                notice = "Document ${doc.fileName} · ~${doc.estimatedTokens} tok"
            }.onFailure {
                dismissibleError = "Document extract failed: ${it.message}"
                notice = dismissibleError!!
            }
        }
    }

    fun clearPendingAttachments() {
        pendingMediaCachePaths.forEach { runCatching { File(it).delete() } }
        pendingMediaCachePaths = emptyList()
        pendingAttachments = emptyList()
    }

    fun removePendingAttachment(index: Int) {
        if (index !in pendingAttachments.indices) return
        pendingAttachments = pendingAttachments.toMutableList().also { it.removeAt(index) }
    }

    fun sendPrompt() {
        val text = draft.trim()
        val atts = pendingAttachments
        if ((text.isEmpty() && atts.isEmpty()) || sending) return
        if (!modelLoaded) {
            notice = "Load a model first."
            return
        }
        notice = ""
        draft = ""
        pendingAttachments = emptyList()

        val docTexts = atts.filter { it.kind == AttachmentKind.Document }.mapNotNull { it.extractedText }
        val baseUser = when {
            text.isNotBlank() -> text
            atts.any { it.kind == AttachmentKind.Image } -> "Describe the image."
            atts.any { it.kind == AttachmentKind.Audio } -> "Transcribe or describe the audio."
            docTexts.isNotEmpty() -> "Summarize the attached document(s)."
            else -> text
        }
        val promptCore = buildString {
            if (docTexts.isNotEmpty()) {
                append("Attached document context:\n")
                docTexts.forEachIndexed { i, t ->
                    append("--- doc "); append(i + 1); append(" ---\n")
                    append(t); append("\n")
                }
                append("\n")
            }
            append(baseUser)
        }
        val prompt = if (longPrefillTokens > 0) {
            buildString {
                append(promptCore)
                append("\n\n")
                val pad = "lorem ".repeat((longPrefillTokens * 4) / 6)
                append(pad.take(longPrefillTokens * 4))
            }
        } else promptCore

        val attLabels = atts.joinToString { a ->
            when (a.kind) {
                AttachmentKind.Image -> "image:${a.label}"
                AttachmentKind.Audio -> "audio:${a.label}"
                AttachmentKind.Document -> "doc:${a.label}(~${a.estimatedTokens}tok)"
            }
        }
        val userShown = buildString {
            append(baseUser)
            if (attLabels.isNotEmpty()) append("\n[$attLabels]")
        }
        messages.add(
            ChatMsg(
                id = idGen.getAndIncrement(),
                role = MsgRole.User,
                text = userShown,
                attachmentLabel = attLabels.ifBlank { null }
            )
        )
        viewModelScope.launch { persistChatHistory() }
        sending = true
        chatOpen = true
        streamingAssistantId = null
        streamBuf.clear()
        streamChunkCount = 0
        streamStartedAtNs = System.nanoTime()
        val turns = benchRepeat
        if (turns > 1) {
            stressActive = true
            stressTurn = 0
            stressTotal = turns
            sendIpc(
                IpcKeys.MSG_RUN_STRESS_TEST,
                Bundle().apply {
                    putInt(IpcKeys.KEY_STRESS_TURNS, turns)
                    putString(IpcKeys.KEY_PROMPT, prompt)
                    putBoolean(IpcKeys.KEY_STRESS_KEEP_KV, stressKeepKv)
                }
            )
        } else {
            stressActive = false
            viewModelScope.launch {
                val imagePath = atts.firstOrNull { it.kind == AttachmentKind.Image }?.let { cacheMediaForIpc(it.uri, "img") }
                val audioPath = atts.firstOrNull { it.kind == AttachmentKind.Audio }?.let { cacheMediaForIpc(it.uri, "aud") }
                pendingMediaCachePaths = listOfNotNull(imagePath, audioPath)
                sendIpc(
                    IpcKeys.MSG_PROMPT,
                    Bundle().apply {
                        putString(IpcKeys.KEY_PROMPT, prompt)
                        if (imagePath != null) putString(IpcKeys.KEY_IMAGE_PATH, imagePath)
                        if (audioPath != null) putString(IpcKeys.KEY_AUDIO_PATH, audioPath)
                    }
                )
            }
        }
    }

    /** Copy content URI into app cache so :ai can open it as ImageFile/AudioFile. */
    private suspend fun cacheMediaForIpc(uri: Uri, prefix: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(getApplication<Application>().cacheDir, "prompt_media").apply { mkdirs() }
            val out = File(dir, "${prefix}_${System.currentTimeMillis()}.bin")
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                out.outputStream().use { output -> input.copyTo(output) }
            } ?: return@runCatching null
            out.absolutePath
        }.getOrNull()
    }

    fun startDownload(preset: ModelPreset, forceRam: Boolean = false) {
        if (downloadJobs[preset.fileName]?.isActive == true) {
            downloadJobs[preset.fileName]?.cancel()
            downloadJobs.remove(preset.fileName)
            val supports = resumeByFile[preset.fileName] ?: true
            if (!supports) {
                repo.deletePartial(preset.fileName)
                notice = "${preset.name} download cancelled."
            } else {
                notice = "${preset.name} download paused."
            }
            refreshModels()
            return
        }
        refreshDeviceProfile()
        when (val gate = DeviceCapability.gateDownload(deviceProfile, preset.approximateBytes, preset.recommendedMaxTokens)) {
            is DownloadGate.BlockStorage -> {
                ramOverrideFile = null
                dismissibleError = gate.message
                notice = gate.message
                return
            }
            is DownloadGate.BlockRam -> {
                if (!forceRam || !gate.overrideAllowed) {
                    ramOverrideFile = if (gate.overrideAllowed) preset.fileName else null
                    dismissibleError = gate.message
                    notice = gate.message
                    return
                }
            }
            DownloadGate.Allow -> ramOverrideFile = null
        }
        ramOverrideFile = null
        notice = "${preset.name} download started."
        // Optimistic default until headers arrive
        resumeByFile[preset.fileName] = true
        val job = viewModelScope.launch {
            runCatching {
                val result = repo.download(
                    preset = preset,
                    onProgress = { p ->
                        viewModelScope.launch(Dispatchers.Main.immediate) {
                            updateModelProgress(preset.fileName, p)
                        }
                    },
                    onSupportsResume = { supports ->
                        viewModelScope.launch(Dispatchers.Main.immediate) {
                            resumeByFile[preset.fileName] = supports
                            updateModelSupportsResume(preset.fileName, supports)
                        }
                    }
                )
                resumeByFile[preset.fileName] = result.supportsResume
                activeModelPath = result.file.absolutePath
                notice = "Downloaded ${preset.fileName}"
                refreshModels()
            }.onFailure {
                notice = if (it is kotlinx.coroutines.CancellationException) {
                    val supports = resumeByFile[preset.fileName] ?: true
                    if (!supports) {
                        repo.deletePartial(preset.fileName)
                        "${preset.name} download cancelled."
                    } else {
                        "${preset.name} download paused."
                    }
                } else {
                    val msg = "Download failed: ${it.message}"
                    dismissibleError = msg
                    msg
                }
                refreshModels()
            }
            downloadJobs.remove(preset.fileName)
        }
        downloadJobs[preset.fileName] = job
        refreshModels()
    }

    fun downloadCustom(url: String, fileName: String, approxBytes: Long = 0L) {
        val preset = ModelPreset(
            name = fileName,
            description = "Custom HF download",
            url = url,
            fileName = fileName,
            approximateBytes = approxBytes.coerceAtLeast(1L)
        )
        startDownload(preset)
        showAddHf = false
    }

    fun listHfRepo(repoOrUrl: String) {
        hfListingBusy = true
        hfListing = emptyList()
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) { repo.listHfLitertlmFiles(repoOrUrl) }
            }.onSuccess {
                hfListing = it
                if (it.isEmpty()) notice = "No .litertlm files in repo."
            }.onFailure {
                dismissibleError = it.message
                notice = it.message ?: "HF list failed"
            }
            hfListingBusy = false
        }
    }

    fun saveHfToken(token: String) {
        hfTokenDraft = token.trim()
        settings.hfToken = hfTokenDraft
        repo.setHfToken(hfTokenDraft)
        notice = if (hfTokenDraft.isBlank()) "HF token cleared" else "HF token saved (encrypted)"
    }

    fun testHfToken() {
        val tok = hfTokenDraft.trim()
        if (tok.isBlank()) {
            hfTokenStatus = "Enter a token first"
            return
        }
        hfTokenStatus = "Testing…"
        viewModelScope.launch {
            runCatching { withContext(Dispatchers.IO) { repo.testHfToken(tok) } }
                .onSuccess {
                    hfTokenStatus = "OK · ${it.name} (${it.type})"
                    saveHfToken(tok)
                }
                .onFailure { hfTokenStatus = it.message ?: "failed" }
        }
    }

    fun persistSettings() {
        settings.maxTokens = settingsMaxTokens
        settings.backendWire = selectedBackend.wire
        settings.engineWire = selectedEngine.wire
        settings.thinkingEnabled = thinkingEnabled
        settings.thinkingBudget = thinkingBudget
        settings.chatModeId = chatModeId
        settings.customSystemPrompt = customSystemPrompt
        settings.stressKeepKv = stressKeepKv
        settings.temperature = temperature
        settings.topP = topP
        settings.topK = topK
        settings.readingMode = readingMode
        settings.focusWaterSounds = focusWaterSounds
        settings.auraTheme = auraTheme.id
        settings.focusSoundscape = focusSoundscape.id
        settings.hfToken = hfTokenDraft
        repo.setHfToken(hfTokenDraft)
    }

    fun setChatMode(id: String) {
        chatModeId = id
        settings.chatModeId = id
        notice = "Chat mode: ${ChatModes.byId(id).label} (applies on next Load)"
    }

    fun availableRamMb(): Long {
        val am = getApplication<Application>().getSystemService(ActivityManager::class.java) ?: return -1L
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        return info.availMem / (1024L * 1024L)
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = getApplication<Application>().getSystemService(ClipboardManager::class.java)
        cm?.setPrimaryClip(ClipData.newPlainText(label, text))
        notice = "Copied $label"
    }

    fun exportActiveChatMarkdown() {
        viewModelScope.launch {
            val conv = currentStoredConversation()
            val md = chatStore.exportMarkdown(conv)
            copyToClipboard("chat.md", md)
        }
    }

    private suspend fun persistChatHistory() {
        chatStore.saveActive(currentStoredConversation())
    }

    private fun currentStoredConversation(): StoredConversation {
        val title = messages.firstOrNull { it.role == MsgRole.User }?.text?.take(48) ?: "Chat"
        return StoredConversation(
            id = conversationId,
            title = title,
            updatedAtMs = System.currentTimeMillis(),
            modeId = chatModeId,
            messages = messages.map {
                StoredChatMessage(
                    id = it.id,
                    role = if (it.role == MsgRole.User) "user" else "assistant",
                    text = it.text,
                    meta = it.meta,
                    attachmentLabel = it.attachmentLabel
                )
            }
        )
    }

    private suspend fun restoreChatHistory() {
        val conv = chatStore.loadActive() ?: return
        conversationId = conv.id
        chatModeId = conv.modeId
        messages.clear()
        conv.messages.forEach { m ->
            messages.add(
                ChatMsg(
                    id = m.id.takeIf { it > 0 } ?: idGen.getAndIncrement(),
                    role = if (m.role.equals("user", true)) MsgRole.User else MsgRole.Assistant,
                    text = m.text,
                    meta = m.meta,
                    attachmentLabel = m.attachmentLabel
                )
            )
            if (m.id >= idGen.get()) idGen.set(m.id + 1)
        }
    }

    fun importModel(uri: Uri) {
        viewModelScope.launch {
            val display = withContext(Dispatchers.IO) {
                repo.queryDisplayName(uri) ?: "imported-${System.currentTimeMillis()}.litertlm"
            }
            val name = ModelRepository.sanitizeFileName(display)
            runCatching { withContext(Dispatchers.IO) { repo.importFromUri(uri, name) } }
                .onSuccess { file ->
                    activeModelPath = file.absolutePath
                    activeModelName = file.nameWithoutExtension
                    notice = "Imported ${file.name}"
                    refreshModels()
                    loadModel(file.absolutePath)
                }
                .onFailure {
                    dismissibleError = "Import failed: ${it.message}"
                    notice = dismissibleError!!
                }
        }
    }

    fun deleteModel(fileName: String) {
        val f = repo.resolveModelPath(fileName)
        if (repo.delete(f)) {
            if (activeModelPath == f.absolutePath) {
                activeModelPath = ""
                activeModelName = "No model"
                modelLoaded = false
            }
            notice = "Deleted $fileName"
            refreshModels()
        }
    }

    fun loadPreset(preset: ModelPreset) {
        val path = repo.resolveModelPath(preset.fileName).absolutePath
        activeModelPath = path
        activeModelName = preset.name
        loadModel(path)
    }

    fun exportBenchCsv(): String {
        val sb = StringBuilder()
        sb.appendLine(
            "run,when,engine,backend,speed,prefill_tps,decode_tps,prompt_tokens,generated_tokens," +
                "ttft,battery_before,battery_after,throttled,note"
        )
        history.forEach { h ->
            sb.appendLine(
                listOf(
                    h.run,
                    h.whenLabel,
                    h.engine.ifBlank { "—" },
                    h.backend.ifBlank { "—" },
                    h.speed,
                    String.format(java.util.Locale.US, "%.2f", h.prefillTps),
                    String.format(java.util.Locale.US, "%.2f", h.decodeTps),
                    h.promptTokens.toString(),
                    h.generatedTokens.toString(),
                    h.ttft,
                    if (h.batteryBeforeC >= 0f) {
                        String.format(java.util.Locale.US, "%.1f", h.batteryBeforeC)
                    } else {
                        "—"
                    },
                    if (h.batteryAfterC >= 0f) {
                        String.format(java.util.Locale.US, "%.1f", h.batteryAfterC)
                    } else {
                        "—"
                    },
                    h.throttled.toString(),
                    h.note
                ).joinToString(",") { "\"${it.replace("\"", "\"\"")}\"" }
            )
        }
        if (matrixResults.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("backend,cold_ms,ttft_ms,decode_tps,peak_rss_mb,peak_native_mb,note")
            matrixResults.forEach { r ->
                sb.appendLine("${r.backend},${r.coldMs},${r.ttftMs},${r.decodeTps},${r.peakRss},${r.peakNative},${r.note}")
            }
        }
        if (probeLog.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("probe_log")
            probeLog.forEach { line ->
                sb.appendLine("\"${line.replace("\"", "\"\"")}\"")
            }
        }
        return sb.toString()
    }

    /** One-tap NPU→GPU→CPU matrix on the active model (LiteRT only). */
    fun runBackendMatrix() {
        if (activeModelPath.isBlank()) {
            notice = "Load or select a model first."
            return
        }
        if (sending || stressActive) {
            notice = "Wait for current generation to finish."
            return
        }
        if (selectedEngine != UiEngine.LITERT) {
            notice = "Backend matrix requires LiteRT-LM — switch engine in Settings."
            return
        }
        viewModelScope.launch {
            matrixResults.clear()
            matrixActive = true
            notice = "Backend matrix starting…"
            val path = activeModelPath
            val savedEngine = selectedEngine
            selectedEngine = UiEngine.LITERT
            val order = listOf(UiBackend.NPU, UiBackend.GPU, UiBackend.CPU)
            try {
            for (be in order) {
                if (!isActive) break
                selectedBackend = be
                // Clear stale metrics so a failed run cannot inherit prior tok/s.
                ttftMs = -1L
                tokPerSec = 0f
                prefillTokPerSec = 0f
                promptTokens = 0
                generatedTokens = 0
                decodeMs = -1L
                val rebound = purgeAndAwaitRebind(timeoutMs = 12_000)
                if (!rebound) {
                    matrixResults.add(MatrixRow(be.wire, -1, -1, 0f, 0, 0, "rebind failed"))
                    continue
                }
                val loadDone = waitForStatus({ modelLoaded }, timeoutMs = 120_000) {
                    loadModel(path)
                }
                if (!loadDone) {
                    matrixResults.add(MatrixRow(be.wire, -1, -1, 0f, 0, 0, "load failed"))
                    continue
                }
                val cold = coldLoadMs
                sending = true
                streamStartedAtNs = System.nanoTime()
                streamingAssistantId = null
                streamBuf.clear()
                sendIpc(
                    IpcKeys.MSG_PROMPT,
                    Bundle().apply { putString(IpcKeys.KEY_PROMPT, "Matrix probe: reply with one short sentence.") }
                )
                val finished = waitForStatus({ !sending }, timeoutMs = 120_000) {}
                val rowTps = tokPerSec
                val rowTtft = ttftMs
                matrixResults.add(
                    MatrixRow(
                        backend = be.wire,
                        coldMs = cold,
                        ttftMs = rowTtft,
                        decodeTps = rowTps,
                        peakRss = peakRssMb,
                        peakNative = peakNativeMb,
                        note = when {
                            !finished -> "timeout"
                            rowTps <= 0f && rowTtft < 0 -> "no metrics"
                            else -> "ok"
                        }
                    )
                )
                // History row is written once by finishStream while matrixActive.
            }
            } finally {
                matrixActive = false
                selectedEngine = savedEngine
            }
            notice = "Backend matrix complete (${matrixResults.size} runs)."
            tab = AppTab.Bench
        }
    }

    /** N-cycle Load → Infer → Purge → Rebind leak probe. */
    fun runPurgeLoop(cycles: Int = 3) {
        if (activeModelPath.isBlank()) {
            notice = "Select a model path first."
            return
        }
        if (sending || stressActive) {
            notice = "Wait for current generation to finish."
            return
        }
        viewModelScope.launch {
            purgeLoopLog.clear()
            purgeLoopActive = true
            val path = activeModelPath
            try {
            repeat(cycles) { i ->
                notice = "Purge loop ${i + 1}/$cycles — load"
                if (!boundState) {
                    val ok = waitForStatus({ boundState }, 10_000) { bindEngine() }
                    if (!ok) {
                        purgeLoopLog.add(0, "cycle ${i + 1}: bind failed")
                        return@repeat
                    }
                }
                modelLoaded = false
                val loaded = waitForStatus({ modelLoaded }, 90_000) { loadModel(path) }
                if (!loaded) {
                    purgeLoopLog.add(0, "cycle ${i + 1}: load failed")
                    return@repeat
                }
                val beforeRss = rssMb
                sending = true
                sendIpc(IpcKeys.MSG_PROMPT, Bundle().apply {
                    putString(IpcKeys.KEY_PROMPT, "Purge-loop probe turn ${i + 1}. One short sentence.")
                })
                val finished = waitForStatus({ !sending }, 90_000) {}
                val midRss = rssMb
                notice = "Purge loop ${i + 1}/$cycles — purge"
                val rebound = purgeAndAwaitRebind(timeoutMs = 12_000)
                val line =
                    "cycle ${i + 1}: beforeRss=$beforeRss midRss=$midRss peakRss=$peakRssMb " +
                        "peakNat=$peakNativeMb finished=$finished rebound=$rebound"
                purgeLoopLog.add(0, line)
                history.add(
                    0,
                    BenchHistory(
                        run = "Purge loop ${i + 1}",
                        whenLabel = nowLabel(),
                        speed = "—",
                        ttft = "—",
                        note = line,
                        engine = resolvedEngine.ifBlank { selectedEngine.wire },
                        backend = resolvedBackend
                    )
                )
            }
            } finally {
                purgeLoopActive = false
            }
            notice = "Purge loop done — see Bench history."
            tab = AppTab.Bench
        }
    }

    /**
     * Stop & purge with explicit unbind + delayed rebind (same as [stopAndPurge]),
     * clearing [modelLoaded] first so waiters never succeed on a stale true.
     */
    private suspend fun purgeAndAwaitRebind(timeoutMs: Long): Boolean {
        modelLoaded = false
        sending = false
        stressActive = false
        sendIpc(IpcKeys.MSG_STOP_AND_PURGE, Bundle.EMPTY)
        unbindAndRebindLater()
        return waitForStatus({ boundState }, timeoutMs) {}
    }

    private suspend fun waitForStatus(
        predicate: () -> Boolean,
        timeoutMs: Long,
        kick: () -> Unit
    ): Boolean {
        kick()
        val start = System.currentTimeMillis()
        while (System.currentTimeMillis() - start < timeoutMs) {
            if (predicate()) return true
            delay(200)
        }
        return predicate()
    }

    private fun onStatus(d: Bundle) {
        val phase = d.getString(IpcKeys.KEY_LOAD_PHASE)
        val statusText = d.getString(IpcKeys.KEY_STATUS)
        d.getString(IpcKeys.KEY_BACKEND_RESOLVED)?.let { resolved ->
            if (resolved.isNotBlank() && resolved != "none") resolvedBackend = resolved
        }
        if (statusText != null) {
            when {
                statusText.contains("Model loaded", ignoreCase = true) || phase == "ready" -> {
                    loadWatchdog?.cancel()
                    modelLoaded = true
                    val backend = resolvedBackend.ifBlank { selectedBackend.wire }
                    val id = (enginePhase as? EnginePhase.Initializing)?.modelId
                        ?: File(activeModelPath).name
                    val ms = if (d.containsKey(IpcKeys.KEY_COLD_LOAD_MS)) d.getLong(IpcKeys.KEY_COLD_LOAD_MS) else coldLoadMs
                    enginePhase = EnginePhase.Ready(id, backend, ms)
                    d.getString(IpcKeys.KEY_FALLBACK_NOTE)?.takeIf { it.isNotBlank() }?.let {
                        backendNote = it
                        notice = it
                    } ?: run { notice = statusText }
                    refreshModels()
                }
                phase == "error" || statusText.startsWith("Model load failed") -> {
                    val reason = d.getString(IpcKeys.KEY_ERROR)
                        ?: statusText.removePrefix("Model load failed: ").ifBlank { statusText }
                    val id = (enginePhase as? EnginePhase.Initializing)?.modelId ?: File(activeModelPath).name
                    failLoad(id, reason)
                }
                phase == "initializing" || statusText.startsWith("Mapping") ||
                    statusText.startsWith("Warming") || statusText.contains("trying") -> {
                    val current = enginePhase as? EnginePhase.Initializing
                    if (current != null) {
                        enginePhase = current.copy(progressMessage = statusText)
                    }
                    notice = statusText
                }
                statusText.equals("Unloaded", ignoreCase = true) -> {
                    modelLoaded = false
                    enginePhase = EnginePhase.Unloaded
                    notice = statusText
                }
                else -> notice = statusText
            }
        }
        d.getString(IpcKeys.KEY_ENGINE)?.let { resolvedEngine = it }
        if (d.containsKey(IpcKeys.KEY_KV_TOKENS)) kvTokens = d.getInt(IpcKeys.KEY_KV_TOKENS)
        if (d.containsKey(IpcKeys.KEY_MAX_TOKENS)) maxTokens = d.getInt(IpcKeys.KEY_MAX_TOKENS)
        if (d.containsKey(IpcKeys.KEY_COLD_LOAD_MS) && !d.containsKey(IpcKeys.KEY_TTFT_MS)) {
            coldLoadMs = d.getLong(IpcKeys.KEY_COLD_LOAD_MS)
        }
        if (d.containsKey(IpcKeys.KEY_TTFT_MS)) ttftMs = d.getLong(IpcKeys.KEY_TTFT_MS)
        if (d.containsKey(IpcKeys.KEY_DECODE_MS)) decodeMs = d.getLong(IpcKeys.KEY_DECODE_MS)
        if (d.containsKey(IpcKeys.KEY_PREFILL_TOKS_PER_SEC)) {
            prefillTokPerSec = d.getFloat(IpcKeys.KEY_PREFILL_TOKS_PER_SEC)
        }
        if (d.containsKey(IpcKeys.KEY_PROMPT_TOKENS)) promptTokens = d.getInt(IpcKeys.KEY_PROMPT_TOKENS)
        if (d.containsKey(IpcKeys.KEY_GENERATED_TOKENS)) generatedTokens = d.getInt(IpcKeys.KEY_GENERATED_TOKENS)
        if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)) {
            batteryTempBeforeC = d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)
        }
        if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)) {
            batteryTempAfterC = d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)
        }
        if (d.containsKey(IpcKeys.KEY_THROTTLED)) throttled = d.getBoolean(IpcKeys.KEY_THROTTLED)
        d.getString(IpcKeys.KEY_PROBE_JSON)?.let { json ->
            lastProbeJson = json
            val short = if (json.length > 180) json.take(180) + "…" else json
            probeLog.add(0, "${nowLabel()} · $short")
            while (probeLog.size > 20) probeLog.removeAt(probeLog.lastIndex)
            val isM1 = json.contains("\"m1_hw\"") || json.contains("m1_hw")
            val eng = d.getString(IpcKeys.KEY_ENGINE)
                ?: resolvedEngine.ifBlank { UiEngine.JACKFRUIT_C.wire }
            history.add(
                0,
                BenchHistory(
                    run = if (isM1) "M1 HW probe" else "M2 kernel bench",
                    whenLabel = nowLabel(),
                    speed = "—",
                    ttft = "—",
                    note = short,
                    engine = eng,
                    backend = if (isM1) "hw_probe" else "int8_gemv",
                    batteryBeforeC = if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)) {
                        d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)
                    } else {
                        -1f
                    },
                    batteryAfterC = if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)) {
                        d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)
                    } else {
                        -1f
                    },
                    throttled = d.getBoolean(IpcKeys.KEY_THROTTLED, false)
                )
            )
        }
        if (d.containsKey(IpcKeys.KEY_STRESS_TURN)) stressTurn = d.getInt(IpcKeys.KEY_STRESS_TURN)
        if (d.containsKey(IpcKeys.KEY_STRESS_TOTAL)) {
            stressTotal = d.getInt(IpcKeys.KEY_STRESS_TOTAL)
            if (stressTotal > 0) stressActive = true
        }
        d.getString(IpcKeys.KEY_STREAM_TEXT)?.takeIf { it.isNotEmpty() }?.let { enqueueStreamChunk(it) }
        if (d.containsKey(IpcKeys.KEY_STREAM_FINAL)) finishStream(d)
        if (d.getBoolean(IpcKeys.KEY_STRESS_FINAL, false)) {
            stressActive = false
            sending = false
        }
        d.getString(IpcKeys.KEY_ERROR)?.let {
            notice = "Error: $it"
            sending = false
            stressActive = false
            streamingAssistantId = null
            streamBuf.clear()
        }
    }

    private fun onTelemetry(d: Bundle) {
        d.getString(IpcKeys.KEY_BACKEND_RESOLVED)?.let { resolvedBackend = it }
        d.getString(IpcKeys.KEY_ENGINE)?.let { resolvedEngine = it }
        if (d.containsKey(IpcKeys.KEY_KV_TOKENS)) kvTokens = d.getInt(IpcKeys.KEY_KV_TOKENS)
        if (d.containsKey(IpcKeys.KEY_MAX_TOKENS)) maxTokens = d.getInt(IpcKeys.KEY_MAX_TOKENS)
        if (d.containsKey(IpcKeys.KEY_COLD_LOAD_MS) && d.getLong(IpcKeys.KEY_COLD_LOAD_MS) >= 0) {
            coldLoadMs = d.getLong(IpcKeys.KEY_COLD_LOAD_MS)
        }
        if (d.containsKey(IpcKeys.KEY_TTFT_MS) && d.getLong(IpcKeys.KEY_TTFT_MS) >= 0) {
            ttftMs = d.getLong(IpcKeys.KEY_TTFT_MS)
        }
        if (d.containsKey(IpcKeys.KEY_DECODE_TOKS_PER_SEC)) {
            val tps = d.getFloat(IpcKeys.KEY_DECODE_TOKS_PER_SEC)
            if (tps > 0f) tokPerSec = tps
        }
        if (d.containsKey(IpcKeys.KEY_PREFILL_TOKS_PER_SEC)) {
            val p = d.getFloat(IpcKeys.KEY_PREFILL_TOKS_PER_SEC)
            if (p > 0f) prefillTokPerSec = p
        }
        if (d.containsKey(IpcKeys.KEY_PROMPT_TOKENS)) promptTokens = d.getInt(IpcKeys.KEY_PROMPT_TOKENS)
        if (d.containsKey(IpcKeys.KEY_GENERATED_TOKENS)) generatedTokens = d.getInt(IpcKeys.KEY_GENERATED_TOKENS)
        if (d.containsKey(IpcKeys.KEY_VM_RSS_MB)) rssMb = d.getLong(IpcKeys.KEY_VM_RSS_MB)
        if (d.containsKey(IpcKeys.KEY_NATIVE_HEAP_MB)) nativeHeapMb = d.getLong(IpcKeys.KEY_NATIVE_HEAP_MB)
        if (d.containsKey(IpcKeys.KEY_PEAK_VM_RSS_MB)) peakRssMb = d.getLong(IpcKeys.KEY_PEAK_VM_RSS_MB)
        if (d.containsKey(IpcKeys.KEY_PEAK_NATIVE_HEAP_MB)) peakNativeMb = d.getLong(IpcKeys.KEY_PEAK_NATIVE_HEAP_MB)
        if (d.containsKey(IpcKeys.KEY_THERMAL_STATUS)) thermalStatus = d.getInt(IpcKeys.KEY_THERMAL_STATUS)
        if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C)) batteryTempC = d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C)
        if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)) {
            batteryTempBeforeC = d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)
        }
        if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)) {
            batteryTempAfterC = d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)
        }
        if (d.containsKey(IpcKeys.KEY_THROTTLED)) throttled = d.getBoolean(IpcKeys.KEY_THROTTLED)
        // Controller reports some failures (e.g. model load) only via the telemetry callback.
        d.getString(IpcKeys.KEY_ERROR)?.takeIf { it.isNotBlank() }?.let { reason ->
            dismissibleError = reason
            notice = "Error: $reason"
            if (enginePhase is EnginePhase.Initializing || d.getString(IpcKeys.KEY_LOAD_PHASE) == "error") {
                val id = (enginePhase as? EnginePhase.Initializing)?.modelId ?: File(activeModelPath).name
                failLoad(id, reason)
            }
            sending = false
            stressActive = false
            streamingAssistantId = null
            streamBuf.clear()
        }
        }

    private fun enqueueStreamChunk(chunk: String) {
        if (streamingAssistantId == null) {
            val newId = idGen.getAndIncrement()
            streamingAssistantId = newId
            streamStartedAtNs = System.nanoTime()
            streamChunkCount = 0
            streamBuf.clear()
            messages.add(ChatMsg(newId, MsgRole.Assistant, ""))
        }
        streamChunkCount++
        streamBuf.append(chunk)
        if (streamFlushJob?.isActive != true) {
            streamFlushJob = viewModelScope.launch {
                delay(24)
                flushStreamBuf()
            }
        }
    }

    private fun flushStreamBuf() {
        val id = streamingAssistantId ?: return
        if (streamBuf.isEmpty()) return
        val add = streamBuf.toString()
        streamBuf.clear()
        val idx = messages.indexOfLast { it.id == id }
        if (idx >= 0) {
            val cur = messages[idx]
            messages[idx] = cur.copy(text = cur.text + add)
        }
    }

    private fun finishStream(d: Bundle) {
        streamFlushJob?.cancel()
        flushStreamBuf()
        val isStressFinal = d.getBoolean(IpcKeys.KEY_STRESS_FINAL, !stressActive)
        val turn = d.getInt(IpcKeys.KEY_STRESS_TURN, -1)
        val total = d.getInt(IpcKeys.KEY_STRESS_TOTAL, -1)
        val finalKind = d.getString(IpcKeys.KEY_STREAM_FINAL).orEmpty()
        val ok = finalKind == "done"
        // Keep sending=true across intermediate stress turns
        if (stressActive && total > 0 && turn in 1 until total && !isStressFinal) {
            // intermediate turn finished — stay in sending state
        } else if (isStressFinal || !stressActive) {
            sending = false
            stressActive = false
        }

        val id = streamingAssistantId
        streamingAssistantId = null
        val eng = d.getString(IpcKeys.KEY_ENGINE)
            ?: resolvedEngine.ifBlank { selectedEngine.wire }
        val be = d.getString(IpcKeys.KEY_BACKEND_RESOLVED)
            ?: resolvedBackend.ifBlank { selectedBackend.wire }

        if (!ok) {
            // Failed / cancelled Jackfruit or LiteRT run — never inherit prior TTFT/tok/s.
            val err = d.getString(IpcKeys.KEY_ERROR)?.takeIf { it.isNotBlank() } ?: finalKind
            if (id != null) {
                val idx = messages.indexOfLast { it.id == id }
                if (idx >= 0) {
                    messages[idx] = messages[idx].copy(meta = "failed · $eng · $err")
                }
            }
            // Purge loop writes its own summary row; skip the failed prompt duplicate.
            if (!purgeLoopActive) {
                val runLabel = when {
                    matrixActive -> "Matrix · ${selectedBackend.wire}"
                    turn > 0 -> "$activeModelName · stress $turn/$total"
                    else -> "$activeModelName · prompt"
                }
                history.add(
                    0,
                    BenchHistory(
                        run = runLabel,
                        whenLabel = nowLabel(),
                        speed = "0.0 tok/s",
                        ttft = "—",
                        note = "$eng · $be · $finalKind · $err",
                        engine = eng,
                        backend = be
                    )
                )
                while (history.size > 40) history.removeAt(history.lastIndex)
            }
            return
        }

        val chunks = if (d.containsKey(IpcKeys.KEY_DECODE_CHUNKS)) {
            d.getInt(IpcKeys.KEY_DECODE_CHUNKS)
        } else streamChunkCount
        val ttft = if (d.containsKey(IpcKeys.KEY_TTFT_MS)) d.getLong(IpcKeys.KEY_TTFT_MS) else -1L
        val rowPrefill = if (d.containsKey(IpcKeys.KEY_PREFILL_TOKS_PER_SEC)) {
            d.getFloat(IpcKeys.KEY_PREFILL_TOKS_PER_SEC)
        } else {
            0f
        }
        val rowPromptTok = if (d.containsKey(IpcKeys.KEY_PROMPT_TOKENS)) {
            d.getInt(IpcKeys.KEY_PROMPT_TOKENS)
        } else {
            0
        }
        val rowGenTok = if (d.containsKey(IpcKeys.KEY_GENERATED_TOKENS)) {
            d.getInt(IpcKeys.KEY_GENERATED_TOKENS)
        } else {
            0
        }
        val rowBattB = if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)) {
            d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_BEFORE)
        } else {
            -1f
        }
        val rowBattA = if (d.containsKey(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)) {
            d.getFloat(IpcKeys.KEY_BATTERY_TEMP_C_AFTER)
        } else {
            -1f
        }
        val rowThrot = d.getBoolean(IpcKeys.KEY_THROTTLED, false)
        prefillTokPerSec = rowPrefill
        promptTokens = rowPromptTok
        generatedTokens = rowGenTok
        batteryTempBeforeC = rowBattB
        batteryTempAfterC = rowBattA
        throttled = rowThrot
        if (ttft >= 0) ttftMs = ttft
        val tps = if (d.containsKey(IpcKeys.KEY_DECODE_TOKS_PER_SEC)) {
            d.getFloat(IpcKeys.KEY_DECODE_TOKS_PER_SEC)
        } else {
            val decode = if (d.containsKey(IpcKeys.KEY_DECODE_MS)) d.getLong(IpcKeys.KEY_DECODE_MS) else 0L
            if (decode > 0) (chunks - 1).coerceAtLeast(1) * 1000f / decode else 0f
        }
        if (tps > 0f) {
            tokPerSec = tps
            tpsSamples.add(tps)
            while (tpsSamples.size > 24) tpsSamples.removeAt(0)
        }
        if (d.containsKey(IpcKeys.KEY_DECODE_MS)) decodeMs = d.getLong(IpcKeys.KEY_DECODE_MS)
        val meta = buildString {
            append(String.format(Locale.US, "%.1f tok/s", tps))
            if (rowPrefill > 0f) {
                append(String.format(Locale.US, " • prefill %.1f", rowPrefill))
            }
            if (ttft >= 0) append(" • TTFT ${ttft}ms")
            append(" • $chunks chunks")
            if (rowPromptTok > 0 || rowGenTok > 0) {
                append(" • p$rowPromptTok/g$rowGenTok")
            }
            if (turn > 0 && total > 0) append(" • stress $turn/$total")
            if (rowThrot) append(" • THROTTLED")
        }
        if (id != null) {
            val idx = messages.indexOfLast { it.id == id }
            if (idx >= 0) messages[idx] = messages[idx].copy(meta = meta)
            if (idx >= 0 && portrait && !coverScreen && foldState != "folded" && turn <= 0) {
                val words = messages[idx].text.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
                if (words > 120) readingText = messages[idx].text
            }
            }
            viewModelScope.launch { persistChatHistory() }
            history.add(
            0,
            BenchHistory(
                run = when {
                    matrixActive -> "Matrix · ${selectedBackend.wire}"
                    turn > 0 -> "$activeModelName · stress $turn/$total"
                    else -> "$activeModelName · prompt"
                },
                whenLabel = nowLabel(),
                speed = String.format(Locale.US, "%.1f tok/s", tps),
                ttft = if (ttft >= 0) "$ttft ms" else "—",
                note = "$eng · $be · ${selectedBackend.wire}",
                engine = eng,
                backend = be,
                prefillTps = rowPrefill,
                decodeTps = tps,
                promptTokens = rowPromptTok,
                generatedTokens = rowGenTok,
                batteryBeforeC = rowBattB,
                batteryAfterC = rowBattA,
                throttled = rowThrot
            )
        )
        // Purge loop adds its own summary; drop the intermediate prompt row.
        if (purgeLoopActive && history.isNotEmpty() && history[0].run.endsWith("· prompt")) {
            history.removeAt(0)
        }
        while (history.size > 40) history.removeAt(history.lastIndex)
    }

    private fun updateModelProgress(fileName: String, progress: Float) {
        val idx = modelCards.indexOfFirst { it.fileName == fileName }
        if (idx < 0) return
        val m = modelCards[idx]
        val bytes = (progress * m.approximateBytes).toLong()
        val total = m.approximateBytes
        val detail = if (total >= 1_000_000_000L) {
            String.format(Locale.US, "%.0f%% · %.2f GB of %.2f GB", progress * 100, bytes / 1e9, total / 1e9)
        } else {
            String.format(Locale.US, "%.0f%% · %d MB of %d MB", progress * 100, bytes / 1_000_000, total / 1_000_000)
        }
        modelCards[idx] = m.copy(
            mode = ModelMode.Downloading,
            status = "Downloading",
            detail = detail,
            progress = progress.coerceIn(0f, 1f),
            supportsResume = resumeByFile[fileName] ?: m.supportsResume
        )
    }

    private fun updateModelSupportsResume(fileName: String, supports: Boolean) {
        val idx = modelCards.indexOfFirst { it.fileName == fileName }
        if (idx < 0) return
        modelCards[idx] = modelCards[idx].copy(supportsResume = supports)
    }

    fun refreshModels() {
    // Directory scan + File.length()/lastModified() are disk I/O: do them on IO, publish on Main.
    viewModelScope.launch {
    val installed = withContext(Dispatchers.IO) {
    repo.installedModels().associateBy { it.name }
    }
    applyInstalledModels(installed)
    }
    }

    private fun applyInstalledModels(installed: Map<String, File>) {
    if (activeModelPath.isBlank()) {
            installed.values.firstOrNull()?.let {
                activeModelPath = it.absolutePath
                activeModelName = it.nameWithoutExtension
            }
        }
        val cards = mutableListOf<ModelCardState>()
        val presetNames = MODEL_PRESETS.map { it.fileName }.toSet()
        MODEL_PRESETS.forEach { preset ->
            val file = installed[preset.fileName]
            val downloading = downloadJobs[preset.fileName]?.isActive == true
            fun base(
                mode: ModelMode,
                status: String,
                detail: String,
                progress: Float,
                supportsResume: Boolean = true
            ) = ModelCardState(
                key = preset.fileName,
                name = preset.name,
                fileName = preset.fileName,
                description = preset.description,
                approximateBytes = preset.approximateBytes,
                preset = preset,
                mode = mode,
                status = status,
                detail = detail,
                progress = progress,
                custom = false,
                supportsResume = supportsResume,
                category = preset.category,
                gated = preset.gated,
                moe = preset.moe,
                singleTurnWarning = preset.singleTurnWarning
            )
            cards += when {
                downloading -> {
                    val existing = modelCards.find { it.fileName == preset.fileName }
                    base(
                        mode = ModelMode.Downloading,
                        status = "Downloading",
                        detail = existing?.detail ?: "Starting…",
                        progress = existing?.progress ?: 0f,
                        supportsResume = resumeByFile[preset.fileName]
                            ?: existing?.supportsResume
                            ?: true
                    )
                }
                file != null && activeModelPath == file.absolutePath && modelLoaded ->
                    base(
                        mode = ModelMode.Loaded,
                        status = "Loaded",
                        detail = "Ready on $resolvedBackend",
                        progress = 1f
                    )
                file != null ->
                    base(
                        mode = ModelMode.Ready,
                        status = "Ready to load",
                        detail = "On device · ${file.length() / 1_000_000} MB",
                        progress = 1f
                    )
                else ->
                    base(
                        mode = ModelMode.Needs,
                        status = if (preset.gated) "Needs download · gated" else "Needs download",
                        detail = formatSize(preset.approximateBytes) + " · Not on device" +
                            if (preset.moe) " · MoE OOM risk" else "",
                        progress = 0f
                    )
            }
        }
        // Imported / non-preset .litertlm files
        installed.values.filter { it.name !in presetNames }.forEach { file ->
            val loaded = activeModelPath == file.absolutePath && modelLoaded
            cards += ModelCardState(
                key = file.name,
                name = file.nameWithoutExtension,
                fileName = file.name,
                description = "Imported model",
                approximateBytes = file.length(),
                preset = null,
                mode = if (loaded) ModelMode.Loaded else ModelMode.Ready,
                status = if (loaded) "Loaded" else "Ready to load",
                detail = "Imported · ${file.length() / 1_000_000} MB",
                progress = 1f,
                custom = true
            )
        }
        modelCards.clear()
        modelCards.addAll(cards)
    }

    fun formatSize(bytes: Long): String =
        if (bytes >= 1_000_000_000L) String.format(Locale.US, "%.2f GB", bytes / 1e9)
        else "${bytes / 1_000_000} MB"

    fun displayBackend(): String {
        val phase = enginePhase
        if (phase is EnginePhase.Ready && phase.backend.isNotBlank() && phase.backend != "none") return phase.backend
        val resolved = resolvedBackend
        return if (resolved.isNotBlank() && resolved != "none" && resolved != "-") resolved else selectedBackend.wire
    }

    fun absoluteModelPath(fileName: String): String = repo.resolveModelPath(fileName).absolutePath

    private fun sendIpc(what: Int, data: Bundle): Boolean {
        val m = outbound ?: run {
            notice = "Engine process not bound"
            return false
        }
        return try {
            m.send(Message.obtain(null, what).apply {
                this.data = data
                replyTo = incoming
            })
            true
        } catch (e: RemoteException) {
            notice = "IPC failed: ${e.message}"
            bound = false
            boundState = false
            false
        }
    }

    private fun bindEngine() {
        val ctx = getApplication<Application>()
        val intent = Intent(ctx, LiteRtInferenceService::class.java)
        ctx.startService(intent)
        ctx.bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    private fun unbindAndRebindLater() {
        val ctx = getApplication<Application>()
        if (bound) runCatching { ctx.unbindService(connection) }
        bound = false
        boundState = false
        outbound = null
        resolvedBackend = "none"
        mainHandler.postDelayed({
            bindEngine()
            refreshModels()
        }, 1500)
    }

    private fun nowLabel(): String {
        val t = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
        return "Today, $t"
    }
}

data class ModelCardState(
    val key: String,
    val name: String,
    val fileName: String,
    val description: String,
    val approximateBytes: Long,
    val preset: ModelPreset?,
    val mode: ModelMode,
    val status: String,
    val detail: String,
    val progress: Float,
    val custom: Boolean,
    /** Per-download: false when server returned HTTP 200 (no Range) — show Cancel not Pause. */
    val supportsResume: Boolean = true,
    val category: ModelCategory = ModelCategory.Fast,
    val gated: Boolean = false,
    val moe: Boolean = false,
    val singleTurnWarning: Boolean = false
)

data class MatrixRow(
    val backend: String,
    val coldMs: Long,
    val ttftMs: Long,
    val decodeTps: Float,
    val peakRss: Long,
    val peakNative: Long,
    val note: String
)
