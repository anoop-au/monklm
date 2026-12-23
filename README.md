# MonkLM (LiteRT-LM SM8850)

Jetpack Compose on-device LLM app for Samsung Galaxy Z Fold 8 (Snapdragon SM8850), powered by Google **LiteRT-LM** (`litertlm-android:0.20.0`).

## Process isolation
`LiteRtInferenceService` runs in `android:process=":ai"`. All LiteRT native work stays there. `[Stop & Purge RAM]` kills `:ai` so Adreno/Hexagon mappings drop.

## Benchmarks
- Prefill tok/s = `prompt_tokens / ttft_s`; decode tok/s separate
- Battery temp before/after, thermal status, `throttled` (≥ MODERATE)
- CSV export + JSONL under `filesDir/benchmarks/bench-YYYYMMDD.jsonl`
- `ModelRepository.installedModels()` surfaces `.litertlm`, `.gguf`, `.bin`, `.ctx`, `.raw`

## Qualcomm QAIRT (LiteRT NPU)
Place under `app/src/main/jniLibs/arm64-v8a/` for `Backend.NPU`:
- `libLiteRtDispatch_Qualcomm.so`
- `libQnnHtp.so`
- `libQnnHtpV81Stub.so`
- `libQnnHtpV81Skel.so`
- `libQnnSystem.so`

Without these files LiteRT falls back to GPU then CPU.

## Daily-driver shell
Cover (21:9) shows Focus Glance only — no chat, no bottom nav. Timer, the procedural focus bed, and the frame clock live on the ViewModel and keep running across hinge changes (`androidx.window` `WindowInfoTracker`). Reading mode is serif 14sp / 26sp line height, max width 380dp. Models search filters `modelQuery`. Chat composer includes a mic (`RECORD_AUDIO`, requested on tap).

Load is a sealed phase (`Unloaded` / `Initializing` / `Ready` / `Error`). The pill switches to `loading` before IPC returns. NPU init is bounded at 20s and falls back to GPU then CPU. Models defaults to a RAM-compatible filter; downloads are blocked when storage or RAM fails the preflight.

Default canvas is Luminous Day (`#F7F5F0`, lotus mark, plum `#5B4B8A`). Settings → Aura switches to Twilight Calm. Focus ambient is a procedural bed (Tibetan bowl default, warm wind, alpha clarity, forest dawn), not a water-rush loop.

## Building
```bash
./gradlew test
./gradlew assembleDebug
# drop: /root/apk-drops/cford-app-latest.apk  (served at :8765)
```
