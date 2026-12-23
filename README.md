# AAIP2LITE — Android CPU alpha

**New independent project. No old project was modified or trained.**

Native Java Android application with a pinned llama.cpp JNI CPU backend. Experimental alpha, **not a certified reliable autonomous agent**. The core/critic files are user-selected compatible GGUF files; no old model artifacts or credentials are bundled.

## Included
- Workspace-first Persian UI; persistent imported core + critic GGUF; automatic load on subsequent launches. CPU-only, bounded context, separate core/LoRA critic passes using one shared model allocation.
- Optional web tool: automatic mode starts with the model, not search. Greetings never search. Always-web and offline-web modes are selectable. EdgeSearch has a tested default HTTPS API and editable address; root URLs are normalized to /api/v1/search; Tavily remains optional fallback. Search failure no longer blocks conversation.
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
3. EdgeSearch API is configured by default; settings allow changing it and running a real connectivity test. Web mode defaults to automatic (model requests web.search when needed), with always-web and web-off options. Greetings do not search. Critic reviews after the core answer, capped at 20 seconds/32 tokens, can be disabled and never withholds an answer. Core generation has a 120-second deadline. Status displays real prompt/output token counters; CPU callback checks deadlines during decoding.
4. External read-only HF dataset is separate: enter owner/name, JSONL path and read token if needed. Supported fields: title, body/text/content, category. Source dataset is never written by this app.
5. App-owned private memory target: `AliErfun/AAIP2LITE`. Enter write-capable token on device. Sync is explicit and limited to current workspace; sends pending cards, not model weights, raw history or token vault. Private repo ownership is not exclusive app identity enforcement.
6. Optional bridge setup: [docs/TERMUX.md](docs/TERMUX.md). Free-image route details there.

Progress, decisions, rejected assumptions, research and failed steps: [Activity and Checkpoint](docs/ACTIVITY-AND-CHECKPOINT-fa.md). Private repository privacy evidence: `reports/hf-private-repository.json`. Never confuse that repository with an inference Space.

## 0.1.1 hotfix
See `reports/edgesearch-live-response.json` and JVM tests for endpoint/schema/routing checks. Native timeout and core/critic behavior still need device testing with the user-selected weights; no model-derived answers are fabricated as a fallback.

### Installing this hotfix without deleting the old app
The first 0.1.0 APK used a temporary CI debug signing key. A newly generated debug key cannot update that installed package. **Do not uninstall the old app or clear its storage to fix a signature error**: that would delete its private workspaces and imported models.

Use `AAIP2LITE-0.1.1-preview.apk` (`dev.aaip2lite.preview`) to install alongside the original safely. It has separate storage: choose a workspace and select the model files again. The original app/data remain untouched. `AAIP2LITE-0.1.1-alpha-debug.apk` has the original package ID and is included for clean installations only unless the signing key matches. A development-key cache now reduces future debug-key churn, but it is not a permanent production signing solution. Proper stable production signing/migration remains a separate acceptance gate.

## 0.1.2: real inference repair and acceptance test
The 0.1.1 user screenshot demonstrates that passing build/network tests did **not** establish usable model inference. Previous CPU kernels were compiled in CMake Debug; 0.1.2 forces optimized Release kernels even inside a debuggable APK and checks the generated compile commands for optimization. Basic identity/greeting questions bypass tool catalogs, web, memory and long history. GGUF's chat template is used instead of forcing ChatML on every family; Qwen3 receives its model-specific non-thinking prefix. Explicit batch positions use the current llama.cpp API.

Generated UTF-8 output is visible while generation runs and is retained, explicitly marked partial, on timeout. Errors name core/critic, processing stage, return code, input/output tokens and elapsed time. `Core test` runs the loaded weights on-device with no web, tools, history or critic and saves `diagnostics/core-test.txt`. It does not return a canned greeting.

CI also runs the **exact NativeEngine Java class + JNI** on Linux CPU with a newly downloaded, checksum-pinned public Qwen3 reference model (`scripts/reference-model-lock.json`). Persian identity output, arithmetic output and a forced core timeout are tested. This is not the user's trained weights, not an Android hardware benchmark, and not critic certification. Do not label an APK repaired solely because it compiles. Existing Preview installation uses the same package and cached debug signing key; verify the signing-certificate report before recommending an in-place update. Never uninstall the existing app just to bypass a signature conflict.

### 0.1.2 installation/signing correction
A certificate comparison **rejected** an in-place update of Preview 0.1.1: the old cache path did not exist, so no previous signing key was actually retained. Do not uninstall Preview to bypass the mismatch. The delivered 0.1.2 **Preview 2** uses `dev.aaip2lite.preview2`, installs alongside both older apps and needs its own model selection/workspace. A new stable development key is now stored in repository Actions secrets, required by CI and checked against `reports/signing-identity.json` before artifact delivery. No private signing material is in Git. Future builds of Preview2 must preserve that package and key; this is not a claim that old Preview1 signatures were recovered.

### 0.1.4 arithmetic acceptance boundary
Recognized four-operation arithmetic is executed **before model loading or web access**, using exact rational BigInteger intermediates. No model rephrases verified tool answers. Persian/Arabic digits, ×/÷, decimals, parentheses and explicit “20 percent of 250” are supported. Recurring decimals retain the exact reduced fraction and mark the DECIMAL128 display as approximate; `(1/3)*3` is exactly 1. Division by zero, invalid syntax, excessive inputs, ambiguous percentage additions and recognized unsupported mathematical requests fail explicitly instead of falling back to a guessed numeric answer. General word problems, powers and functions are not certified. Heuristic intent recognition and arbitrary model prose are not a universal mathematical correctness guarantee. The raw reference-model constrained-arithmetic failure remains recorded, not erased.

`python scripts/check_arithmetic.py` compares the production Java calculator **and request planner** with independent Python Fraction/Decimal expectations on seeded generated expressions and invalid cases. CI additionally runs actual Android Activity input/send/display tests offline without GGUF weights, with web set to always and critic enabled, so a planner-only pass cannot hide a UI dependency on inference. These emulator tests are not a phone-native throughput benchmark. Preview2 package and persistent signing identity remain unchanged.
