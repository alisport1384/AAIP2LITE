# AAIP2LITE — Android CPU alpha

**New independent project. No old project was modified or trained.**

Native Java Android application with a pinned llama.cpp JNI CPU backend. Experimental alpha, **not a certified reliable autonomous agent**. The core/critic files are user-selected compatible GGUF files; no old model artifacts or credentials are bundled.

## Included
- Workspace-first Persian UI; persistent imported core + critic GGUF; automatic load on subsequent launches. CPU-only, bounded context, separate core/LoRA critic passes using one shared model allocation.
- Mandatory web evidence before each chat, EdgeSearch primary (user-configured HTTPS endpoint), Tavily fallback (optional user key), explicit failure when neither works. Exact EdgeSearch deployment/response compatibility remains to be verified.
- Bounded validated local tools: file list/read/write with backups, calculator, SVG image output, memory proposals/search. Up to four tool turns; mutation/shell/network-heavy tools need user confirmation. JSON request parsing is NOT proof of correct tool selection.
- Durable workspace chat; short recent-history inclusion; local memory in SQLite; separate HF read source and private writable app-memory dataset. Android Keystore protects saved tokens; none are packaged in APK or given to the model.
- Optional authenticated loopback Python/Termux bridge: Git clone/status/diff, approved bash/Python commands, OCR via Tesseract, Pillow image operations, SymPy, and **free local stable-diffusion.cpp image generation** when configured. Capabilities report only installed tools.
- Explicit bridge file transfer. Android private workspace is NOT assumed to be shared with Termux. Bridge output copies live under `bridge/` in the app workspace. Private workspace ZIP export uses the Android document picker; excludes model weights and token vault.

## Honest gaps / acceptance gates
- No phone model/RAM/Android version was supplied. Native load, compatible critic, Persian quality, on-device diffusion RAM/speed and keyboard behavior require real-device testing.
- Initial retrieval is SQL LIKE, **not yet the approved FTS5/BM25/Persian-normalized RAG**. Bundled FTS5 still needs implementation/testing; no silent claim of FTS5 support on platform SQLite.
- Memory provenance/category/proposed state and per-card append uploads exist. Verified/obsolete revision UI, robust conflict resolution, pagination, richer summarization and reusable retrieval indexing are incomplete.
- File backup exists; full visual diff/rollback UI and binary file import are pending. ZIP export is implemented; ZIP restore is pending.
- Optional OCR is via Termux, not an embedded OCR AAR. OpenCV and multimodal projector integration remain pending. SVG output is real but NOT a photorealistic diffusion substitute. Optional diffusion is implemented as a CLI route but not device-tested.
- Bridge script is started manually in Termux in this alpha. RUN_COMMAND bootstrap/callback automation is not implemented. Trusted bash is **not a sandbox** and can access whatever Termux can access.
- No APK-building agent tool. No training. No hidden remote inference.

## Build
JDK17, Android SDK35, NDK27.0.12077973, CMake3.22.1, Gradle8.9, Python3.12+.

```sh
python scripts/bootstrap_native.py
python -m unittest discover -s tests -v
gradle :app:assembleDebug :app:lintDebug
```
CI builds ARM64 and ARMv7; artifacts contain APK + lint evidence. A successful build is not evidence of model quality. Native source revision and archive checksum are in `native-lock.json`; downloaded dependency is excluded from Git. Offline build requires prefetching dependencies. Upstream llama.cpp MIT license applies; app source license has not been selected by owner.

## Phone setup
1. Install APK (Android8+), choose/create English-ID workspace.
2. Settings → import matching core GGUF and critic LoRA GGUF once; tap launch. Files remain until app removal. Wrong/unsupported files fail visibly.
3. Set EdgeSearch HTTPS search endpoint; optional Tavily fallback key. Before every message internet evidence is required; this is not an offline-chat mode.
4. External read-only HF dataset is separate: enter owner/name, JSONL path and read token if needed. Supported fields: title, body/text/content, category. Source dataset is never written by this app.
5. App-owned private memory target: `AliErfun/AAIP2LITE`. Enter write-capable token on device. Sync is explicit and limited to current workspace; sends pending cards, not model weights, raw history or token vault. Private repo ownership is not exclusive app identity enforcement.
6. Optional bridge setup: [docs/TERMUX.md](docs/TERMUX.md). Free-image route details there.

Progress, decisions, rejected assumptions, research and failed steps: [Activity and Checkpoint](docs/ACTIVITY-AND-CHECKPOINT-fa.md). Private repository privacy evidence: `reports/hf-private-repository.json`. Never confuse that repository with an inference Space.
