package com.example.litertsm8850.data

data class ChatMode(
    val id: String,
    val label: String,
    val systemInstruction: String
)

object ChatModes {
    val ALL = listOf(
        ChatMode(
            id = "general",
            label = "General",
            systemInstruction = "You are a helpful on-device assistant running locally on the user's phone. Be concise, accurate, and practical."
        ),
        ChatMode(
            id = "coder",
            label = "Coder",
            systemInstruction = "You are a senior software engineer. Prefer clear code, minimal prose, call out edge cases, and never invent APIs."
        ),
        ChatMode(
            id = "summarizer",
            label = "Summarizer",
            systemInstruction = "Summarize the user's material tightly: key points first, bullets, then optional short detail. Preserve numbers and names."
        ),
        ChatMode(
            id = "medical",
            label = "Medical Q&A",
            systemInstruction = "You are a careful medical information assistant. Cite uncertainty, avoid definitive diagnosis, and remind the user to consult a clinician for decisions."
        ),
        ChatMode(
            id = "translator",
            label = "Translator",
            systemInstruction = "Translate faithfully between languages the user requests. Preserve meaning, tone, and formatting. If language is ambiguous, ask once."
        ),
        ChatMode(
            id = "custom",
            label = "Custom",
            systemInstruction = "" // filled from AppSettings.customSystemPrompt
        )
    )

    fun byId(id: String): ChatMode = ALL.firstOrNull { it.id == id } ?: ALL.first()

    fun resolveSystemInstruction(modeId: String, custom: String): String {
        val mode = byId(modeId)
        return if (mode.id == "custom") {
            custom.trim().ifBlank { ALL.first().systemInstruction }
        } else {
            mode.systemInstruction
        }
    }
}
