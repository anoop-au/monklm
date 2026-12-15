package com.example.litertsm8850.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Persistent app settings. HF token lives in EncryptedSharedPreferences (Android Keystore
 * MasterKey); other prefs fall back to the same store so one file backs Settings.
 */
class AppSettings(context: Context) {
    private val prefsResult: Pair<SharedPreferences, Boolean> =
 createPrefs(context.applicationContext)
 private val prefs: SharedPreferences get() = prefsResult.first

 /**
 * True when the Android Keystore-backed EncryptedSharedPreferences could not be opened and
 * the app fell back to plain (app-sandboxed, unencrypted) SharedPreferences. The UI must
 * surface this rather than silently storing the HF token unencrypted.
 */
 val usingPlainFallback: Boolean
 get() = prefsResult.second

    var hfToken: String
        get() = prefs.getString(KEY_HF_TOKEN, "") ?: ""
        set(value) = prefs.edit { putString(KEY_HF_TOKEN, value.trim()) }

    var maxTokens: Int
        get() = prefs.getInt(KEY_MAX_TOKENS, 2048)
        set(value) = prefs.edit { putInt(KEY_MAX_TOKENS, value) }

    var backendWire: String
        get() = prefs.getString(KEY_BACKEND, "AUTO") ?: "AUTO"
        set(value) = prefs.edit { putString(KEY_BACKEND, value) }

    var engineWire: String
        get() = prefs.getString(KEY_ENGINE, "LITERT") ?: "LITERT"
        set(value) = prefs.edit { putString(KEY_ENGINE, value) }

    var thinkingEnabled: Boolean
        get() = prefs.getBoolean(KEY_THINKING, false)
        set(value) = prefs.edit { putBoolean(KEY_THINKING, value) }

    var thinkingBudget: Int
        get() = prefs.getInt(KEY_THINKING_BUDGET, 512)
        set(value) = prefs.edit { putInt(KEY_THINKING_BUDGET, value) }

    var chatModeId: String
        get() = prefs.getString(KEY_CHAT_MODE, "general") ?: "general"
        set(value) = prefs.edit { putString(KEY_CHAT_MODE, value) }

    var customSystemPrompt: String
        get() = prefs.getString(KEY_CUSTOM_SYSTEM, "") ?: ""
        set(value) = prefs.edit { putString(KEY_CUSTOM_SYSTEM, value) }

    var temperature: Float
 get() = prefs.getFloat(KEY_TEMPERATURE, 1.0f)
 set(value) = prefs.edit { putFloat(KEY_TEMPERATURE, value.coerceIn(0f, 2f)) }

 var topP: Float
 get() = prefs.getFloat(KEY_TOP_P, 0.95f)
 set(value) = prefs.edit { putFloat(KEY_TOP_P, value.coerceIn(0.05f, 1f)) }

 var topK: Int
 get() = prefs.getInt(KEY_TOP_K, 40)
 set(value) = prefs.edit { putInt(KEY_TOP_K, value.coerceIn(1, 200)) }

 var readingMode: Boolean
 get() = prefs.getBoolean(KEY_READING_MODE, false)
 set(value) = prefs.edit { putBoolean(KEY_READING_MODE, value) }

 var focusWaterSounds: Boolean
 get() = prefs.getBoolean(KEY_FOCUS_WATER, true)
 set(value) = prefs.edit { putBoolean(KEY_FOCUS_WATER, value) }

 var auraTheme: String
 get() = prefs.getString(KEY_AURA, "luminous") ?: "luminous"
 set(value) = prefs.edit { putString(KEY_AURA, value) }

 var focusSoundscape: String
 get() = prefs.getString(KEY_SOUNDSCAPE, "bowl") ?: "bowl"
 set(value) = prefs.edit { putString(KEY_SOUNDSCAPE, value) }

 var stressKeepKv: Boolean
        get() = prefs.getBoolean(KEY_STRESS_KEEP_KV, true)
        set(value) = prefs.edit { putBoolean(KEY_STRESS_KEEP_KV, value) }

    companion object {
        private const val PREFS_NAME = "cford_secure_settings"
        private const val KEY_HF_TOKEN = "hf_token"
        private const val KEY_MAX_TOKENS = "max_tokens"
        private const val KEY_BACKEND = "backend"
        private const val KEY_ENGINE = "engine"
        private const val KEY_THINKING = "thinking"
        private const val KEY_THINKING_BUDGET = "thinking_budget"
        private const val KEY_CHAT_MODE = "chat_mode"
        private const val KEY_CUSTOM_SYSTEM = "custom_system"
        private const val KEY_STRESS_KEEP_KV = "stress_keep_kv"
 private const val KEY_TEMPERATURE = "temperature"
 private const val KEY_TOP_P = "top_p"
 private const val KEY_TOP_K = "top_k"
 private const val KEY_READING_MODE = "reading_mode"
 private const val KEY_FOCUS_WATER = "focus_water"
 private const val KEY_AURA = "aura_theme"
 private const val KEY_SOUNDSCAPE = "focus_soundscape"

        private fun createPrefs(context: Context): Pair<SharedPreferences, Boolean> {
        return try {
        val masterKey = MasterKey.Builder(context)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()
        EncryptedSharedPreferences.create(
        context,
        PREFS_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        ) to false
        } catch (_: Throwable) {
        // Emulator / missing Keystore → plain private prefs (still app-sandboxed).
        // Second = true so the UI can warn the user that the token is stored in plain.
        context.getSharedPreferences(PREFS_NAME + "_fallback", Context.MODE_PRIVATE) to true
        }
        }
        }
}
