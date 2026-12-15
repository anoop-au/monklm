package com.example.litertsm8850

/**
 * Active engine lifecycle. UI must switch to [Initializing] in the same call
 * that accepts Load, before any IPC round-trip.
 */
sealed class EnginePhase {
    data object Unloaded : EnginePhase()

    data class Initializing(
        val modelId: String,
        val backend: String,
        val progressMessage: String
    ) : EnginePhase()

    data class Ready(
        val modelId: String,
        val backend: String,
        val loadTimeMs: Long
    ) : EnginePhase()

    data class Error(
        val modelId: String,
        val reason: String
    ) : EnginePhase()
}

object LoadTiming {
    const val INIT_TIMEOUT_MS = 20_000L

    /** Worst case is NPU then GPU then CPU, each allowed to hit the init timeout. */
    fun uiWatchdogMs(requestedBackend: String): Long {
        val attempts = when (requestedBackend.trim().uppercase()) {
            "CPU" -> 1
            "GPU" -> 2
            else -> 3
        }
        return attempts * INIT_TIMEOUT_MS + 5_000L
    }
}

object LoadMessages {
    fun mapping(bytes: Long, backend: String): String {
        val size = if (bytes >= 1_000_000_000L) {
            String.format(java.util.Locale.US, "%.1f GB", bytes / 1_000_000_000.0)
        } else {
            "${bytes / 1_000_000} MB"
        }
        return "Mapping $size weights to $backend..."
    }

    fun warming(backend: String): String = "Warming up prefill signature on $backend..."

    fun tryingNext(failed: String, next: String): String =
        "$failed unsupported — trying $next..."

    fun fallbackNote(failed: String, resolved: String): String =
        "$failed unsupported for this bundle — loaded on $resolved"
}

/** Chat-home telemetry line. Engineering pills (idle/loading/loaded/error) stay elsewhere. */
object HomeStatus {
    fun caption(phase: EnginePhase, backend: String, modelLoaded: Boolean): String {
        val wire = backend.ifBlank { "GPU" }
        return when (phase) {
            is EnginePhase.Initializing -> "• Loading"
            is EnginePhase.Ready -> "• Ready on device · ${phase.backend.ifBlank { wire }}"
            is EnginePhase.Error -> "• Error"
            EnginePhase.Unloaded -> if (modelLoaded) "• Ready on device · $wire" else "• $wire"
        }
    }
}
