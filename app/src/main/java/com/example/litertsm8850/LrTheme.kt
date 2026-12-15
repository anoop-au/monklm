package com.example.litertsm8850

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class AuraTheme(val id: String, val label: String) {
    LUMINOUS("luminous", "Luminous Day"),
    TWILIGHT("twilight", "Twilight Calm");

    companion object {
        fun fromId(id: String?): AuraTheme = entries.firstOrNull { it.id == id } ?: LUMINOUS
    }
}

private data class AuraPalette(
    val bg: Color,
    val bgDeep: Color,
    val surface: Color,
    val surface2: Color,
    val surfaceStrong: Color,
    val line: Color,
    val hairline: Color,
    val text: Color,
    val muted: Color,
    val faint: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentOn: Color,
    val water: Color,
    val waterSoft: Color,
    val green: Color,
    val greenBg: Color,
    val amber: Color,
    val amberBg: Color,
    val danger: Color,
    val gold: Color,
    val aura: Color,
    val auraWarm: Color
)

/**
 * Luminous Day is the default canvas. Twilight Calm keeps the old OLED shell.
 * Getters read [theme], so Compose recomposes when Settings flips the aura.
 */
object Lr {
    var theme by mutableStateOf(AuraTheme.LUMINOUS)

    private val day = AuraPalette(
        bg = Color(0xFFF7F5F0),
        bgDeep = Color(0xFFF2EFE9),
        surface = Color(0xD9FFFFFF),
        surface2 = Color(0xFFF8F6F2),
        surfaceStrong = Color(0xFFFFFFFF),
        line = Color(0xFFE4DFD5),
        hairline = Color(0x66E4DFD5),
        text = Color(0xFF1E1C24),
        muted = Color(0xFF686375),
        faint = Color(0xFF8E8998),
        accent = Color(0xFF5B4B8A),
        accentSoft = Color(0x225B4B8A),
        accentOn = Color(0xFFF7F5F0),
        water = Color(0xFF5B4B8A),
        waterSoft = Color(0x1F5B4B8A),
        green = Color(0xFF3E8A62),
        greenBg = Color(0x1A3E8A62),
        amber = Color(0xFFC59B5F),
        amberBg = Color(0x26C59B5F),
        danger = Color(0xFFA85A5A),
        gold = Color(0xFFC59B5F),
        aura = Color(0xFFEDE6F5),
        auraWarm = Color(0xFFF5EFE2)
    )

    private val night = AuraPalette(
        bg = Color(0xFF000000),
        bgDeep = Color(0xFF050408),
        surface = Color(0xFF0C0B10),
        surface2 = Color(0xFF12111A),
        surfaceStrong = Color(0xFF16141F),
        line = Color(0xFF1C1A26),
        hairline = Color(0x17FFFFFF),
        text = Color(0xFFD9D6E3),
        muted = Color(0xFF7E7A92),
        faint = Color(0xFF4C495C),
        accent = Color(0xFF8A6BD1),
        accentSoft = Color(0x218A6BD1),
        accentOn = Color(0xFF0B0812),
        water = Color(0xFF2E7D8C),
        waterSoft = Color(0x1F2E7D8C),
        green = Color(0xFF4A9E6E),
        greenBg = Color(0x1A4A9E6E),
        amber = Color(0xFFC9A227),
        amberBg = Color(0x1AC9A227),
        danger = Color(0xFFC97A7A),
        gold = Color(0xFFC59B5F),
        aura = Color(0xFF161222),
        auraWarm = Color(0xFF1A1610)
    )

    private val p: AuraPalette get() = if (theme == AuraTheme.LUMINOUS) day else night

    val Bg: Color get() = p.bg
    val BgDeep: Color get() = p.bgDeep
    val Surface: Color get() = p.surface
    val Surface2: Color get() = p.surface2
    val SurfaceStrong: Color get() = p.surfaceStrong
    val Line: Color get() = p.line
    val Hairline: Color get() = p.hairline
    val Text: Color get() = p.text
    val Muted: Color get() = p.muted
    val Faint: Color get() = p.faint
    val Accent: Color get() = p.accent
    val AccentSoft: Color get() = p.accentSoft
    val AccentOn: Color get() = p.accentOn
    val Water: Color get() = p.water
    val WaterSoft: Color get() = p.waterSoft
    val Green: Color get() = p.green
    val GreenBg: Color get() = p.greenBg
    val Amber: Color get() = p.amber
    val AmberBg: Color get() = p.amberBg
    val Danger: Color get() = p.danger
    val Gold: Color get() = p.gold
    val Aura: Color get() = p.aura
    val AuraWarm: Color get() = p.auraWarm
    val CardRadius = 18.dp
    val RailWidth = 58.dp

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
    val updatedAtMs: Long,
    /** Ideas, Today, or Later. Old notes without the field read as Today. */
    val category: String = "Today"
)
