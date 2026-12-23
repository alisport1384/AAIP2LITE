# Optional trusted Termux bridge / free images

Use a compatible official Termux distribution. Do not assume app-private Android files are visible from Termux.

```sh
pkg update
pkg install python git bash clang cmake tesseract
# Packages for Persian OCR, Pillow, SymPy vary by Termux repository/version.
# Confirm `tesseract --list-langs` contains fas and eng before OCR.
python bridge/agent.py
```
Pair by reading `~/.aaip2lite/bridge-token` in Termux and pasting it into app Settings → bridge token. Never put it into chat. Listener is only 127.0.0.1:8765 and rejects unauthenticated calls. Other local apps may reach the port but still need the token. This is not remote hosting and not a shell sandbox. Start manually in this alpha; automatic RUN_COMMAND integration remains pending.

`file.write` transfer from app sends the selected text file only; generated bridge outputs are explicitly copied back under `bridge/`. Bridge and app workspaces have different roots. The `approved` field comes from the app's human confirmation, not from an untrusted model request. This does not constrain a malicious authenticated local client. Shell timeout kills its process group but cannot undo external side effects. Only enable trusted shell on a device whose Termux data you are comfortable exposing to approved commands.

## Genuinely free image generation

1. Built-in `image.svg`: zero API cost, creates a real SVG locally; simple diagram/decorative output only.
2. Optional `image.diffusion`: local CPU `sd-cli` from MIT [stable-diffusion.cpp](https://github.com/leejet/stable-diffusion.cpp). No paid API, trial credits, billing account or remote GPU.

Build upstream separately following its Android/Termux build instructions. Select locally downloaded compatible model weights; check their separate model license. For example, SD1.5 is CreativeML OpenRAIL-M, not MIT. Mobile weight format/version compatibility and RAM must be tested before expecting success. Neither weights nor executable are automatically downloaded/executed by AAIP2LITE.

Create `~/.aaip2lite/config.json`:
```json
{"sd_cli":"/absolute/path/to/sd-cli","sd_model":"/absolute/path/to/model.safetensors"}
```
Restart bridge. It advertises `image.diffusion` only if both files exist. Request arguments: `{"prompt":"a quiet cabin in snow","output":"outputs/generated.png"}`. App asks permission. Conservative initial command uses CPU-compatible CLI arguments, 256x256, eight steps, two threads, 180-second timeout. This is a trial configuration, not a benchmark; it may time out or run out of RAM. CLI options may change upstream. Heavy diffusion and resident LLM compete for RAM; unloading/reloading LLM around diffusion is still pending. Do not use diffusion on a 2GB phone without first testing a standalone minimal case.

Python/SymPy is optional. Restricted `math.symbolic` does not evaluate arbitrary Python; approved `bash.run` can deliberately execute Python and is powerful. It is not a restricted computation sandbox.
