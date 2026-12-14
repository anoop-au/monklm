package com.example.litertsm8850

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * MonkLM · Fold 8 Ultra calm OLED tokens
 * (from MonkLM-Fold-8-Ultra-Calm-OLED-Design).
 */
object Lr {
    val Bg = Color(0xFF000000)
    val BgDeep = Color(0xFF050408)
    /** Soft raised surface on pure black. */
    val Surface = Color(0xFF0C0B10)
    val Surface2 = Color(0xFF12111A)
    val SurfaceStrong = Color(0xFF16141F)
    val Line = Color(0xFF1C1A26)
    val Hairline = Color(0x17FFFFFF) // ~9% white
    val Text = Color(0xFFD9D6E3)
    val Muted = Color(0xFF7E7A92)
    val Faint = Color(0xFF4C495C)
    /** Lavender accent (was teal in older shell). */
    val Accent = Color(0xFF8A6BD1)
    val AccentSoft = Color(0x218A6BD1)
    val AccentOn = Color(0xFF0B0812)
    val Water = Color(0xFF2E7D8C)
    val WaterSoft = Color(0x1F2E7D8C)
    val Green = Color(0xFF4A9E6E)
    val GreenBg = Color(0x1A4A9E6E)
    val Amber = Color(0xFFC9A227)
    val AmberBg = Color(0x1AC9A227)
    val Danger = Color(0xFFC97A7A)
    val CardRadius = 18.dp
    val RailWidth = 58.dp

    // Back-compat aliases used across the app (accent fills old Teal slots).
    val Teal get() = Accent
    val TealDark get() = AccentOn
}

enum class AppTab(val label: String) {
    Chat("Chat"),
    Focus("Focus"),
    Note("Note"),
    Bench("Bench"),
    Models("Models")
}

enum class UiBackend(val wire: String) {
    AUTO("AUTO"),
    NPU("NPU"),
    GPU("GPU"),
    CPU("CPU")
}

/** Dual-engine selector — wire values match EngineKind / KEY_ENGINE. */
enum class UiEngine(val wire: String, val label: String) {
    LITERT("LITERT", "LiteRT-LM"),
    JACKFRUIT_C("JACKFRUIT_C", "Jackfruit C")
}

enum class MsgRole { User, Assistant }

data class ChatMsg(
    val id: Long,
    val role: MsgRole,
    val text: String,
    val meta: String? = null,
    val attachmentLabel: String? = null
)

data class BenchHistory(
    val run: String,
    val whenLabel: String,
    val speed: String,
    val ttft: String,
    val note: String,
    val engine: String = "",
    val backend: String = "",
    val prefillTps: Float = 0f,
    val decodeTps: Float = 0f,
    val promptTokens: Int = 0,
    val generatedTokens: Int = 0,
    val batteryBeforeC: Float = -1f,
    val batteryAfterC: Float = -1f,
    val throttled: Boolean = false
)

enum class ModelMode { Loaded, Downloading, Ready, Needs }

enum class AttachmentKind { Image, Audio, Document }

data class PendingAttachment(
    val kind: AttachmentKind,
    val uri: android.net.Uri,
    val label: String,
    val estimatedTokens: Int = 0,
    val extractedText: String? = null
)

data class NoteItem(
    val id: String,
    val title: String,
    val body: String,
    val updatedAtMs: Long
)
