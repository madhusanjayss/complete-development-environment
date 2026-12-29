# Reusable Lessons Learned

Verified, reusable lessons extracted from real executions on this machine. Consult via `Search-SkillMemory.ps1` before multi-step tasks. Keep entries concise and non-duplicate.

---

## LL-001: Probe Runtime Availability by Execution, Not `Get-Command`
- **Date:** 2026-12-29
- **Source:** `reports/system/initial_skill_audit.md`, `reports/errors/error_001.md`
- **Category:** Tool Error / Technical Error
- **Context:** Windows 10/11 systems with Microsoft Store App Execution Aliases.
- **Lesson:** `Get-Command python` returns truthy (`AppData\Local\Microsoft\WindowsApps\python.exe`) even when Python is NOT installed. Always verify by running `python --version 2>&1` and checking both `$LASTEXITCODE -eq 0` and absence of `"Python was not found"`.
- **Fallback:** Use native Windows PowerShell 5.1 for system/file/JSON automation, or check `C:\Program Files\nodejs\node.exe` (v26.15.1 confirmed present outside `PATH`).
- **Status:** ACTIVE

## LL-002: Target Windows PowerShell 5.1 Explicitly
- **Date:** 2026-12-29
- **Source:** `reports/errors/error_002.md`
- **Category:** Execution Error / Knowledge Error
- **Context:** Default shell tool on this Windows machine (`5.1.19041.6456`).
- **Lesson:** Do not use bash/POSIX syntax (`&&`, `||`, `grep`, `head`, `rm -rf`) or PowerShell 7+ parameters (`-maxdepth` fails in PS 5.1; use `-Depth`!). Use `;` with `$LASTEXITCODE`/`$?`, PowerShell cmdlets, and `-NoProfile -ExecutionPolicy Bypass -File ...` because ExecutionPolicy is `Undefined` (Restricted default on Windows client).
- **Also:** `node` and `npm` are NOT on default `PATH`; invoke via `C:\Program Files\nodejs\node.exe` or `C:\Program Files\nodejs\npm.cmd` when needed.
- **Status:** ACTIVE

## LL-003: Inspect Actual Data/Log Schemas Before Aggregate Parsing
- **Date:** 2026-12-29
- **Source:** `reports/errors/error_003.md`
- **Category:** Verification Error
- **Context:** Auditing Antigravity `transcript.jsonl` logs.
- **Lesson:** Never assume JSON field names (`"USER_REQUEST"`, `"role":"user"`) before inspecting 1–5 sample records. In Antigravity `transcript.jsonl`, user messages use `"type": "USER_INPUT"`. Treat an unexpected `0` count from any parser as a trigger to verify the schema immediately.
- **Status:** ACTIVE

## LL-004: Protect User Config & Never Hand-Edit `config.json`
- **Date:** 2026-12-29
- **Source:** `C:\Users\Madhu Sanjay\.gemini\antigravity\builtin\skills\plugin\SKILL.md` (read during initial audit)
- **Category:** Safety Error Prevention
- **Context:** Antigravity plugin/configuration management.
- **Lesson:** Never read or hand-edit `~/.gemini/config/config.json` (contains sibling state like `userSettings`, permission grants, and saved MCP config; manual rewrites risk clobbering state). Use `customization://<dir>` links (keyed on install directory name, never `plugin.json`'s `name`) or Marketplace cards for plugin lifecycle actions.
- **Status:** ACTIVE

## LL-005: Verify Skill Reference Docs Against Live Implementation
- **Date:** 2026-12-29
- **Source:** `reports/system/initial_skill_audit.md` (`gemini-video-analysis` vs `gemini-autonomous-browser/src/api/http-server.ts`)
- **Category:** Knowledge Error Prevention
- **Context:** Skills wrapping local services or APIs.
- **Lesson:** Compare skill API docs against the actual server implementation during audits. In `gemini-video-analysis`, `api-integration.md` omitted `/api/sessions` routes, `?state`/`?limit` query params on `GET /api/tasks`, optional `sessionId`/`conversationId` on `POST /api/tasks/create`, and the `C:\Program Files\nodejs\` PATH caveat.
- **Status:** ACTIVE

## LL-006: Use `.ToArray()` Instead of `@($list)` on Generic `List<T>` in PS 5.1
- **Date:** 2026-12-29
- **Source:** `reports/errors/error_004.md`
- **Category:** Technical Error
- **Context:** Windows PowerShell 5.1 scripts serializing `System.Collections.Generic.List[object]` to `PSCustomObject` / JSON.
- **Lesson:** In PS 5.1, `@($list)` can trigger `System.ArgumentException: Argument types do not match` inside `PSToObjectArrayBinder` / `Expression.Condition`. Always call `$list.ToArray()` instead. Also guard `Copy-Item` when source directories may be empty, and set `$ErrorActionPreference = 'Continue'` in test harnesses that capture stderr with `2>&1` before checking `$LASTEXITCODE`.
- **Status:** ACTIVE

## LL-007: Keep Windows PowerShell 5.1 `.ps1` Scripts Pure ASCII (No Em-Dashes or Smart Quotes)
- **Date:** 2026-12-29
- **Source:** `reports/errors/error_005.md`
- **Category:** Technical Error
- **Context:** BOM-less `.ps1` scripts parsed by Windows PowerShell 5.1.
- **Lesson:** PS 5.1 reads BOM-less `.ps1` files as Windows-1252, NOT UTF-8. An em-dash (`E2 80 94`) decodes byte `0x94` as a right double quote, terminating string literals early (`ParserError`). Keep all `.ps1` files pure ASCII (`nonAscii=0`) and BOM-free.
- **Status:** ACTIVE

## LL-008: Guard `window.speechSynthesis.pause()` / `resume()` With `.speaking`
- **Date:** 2026-12-29
- **Source:** `reports/errors/error_005.md`, `educational-animation-skill/references/voice-timestamp-sync.md`
- **Category:** Execution Error
- **Context:** Web Speech API fallback inside single-clock animation engines.
- **Lesson:** Calling `speechSynthesis.pause()` during scene initialization (when nothing is speaking) can leave `paused === true`, causing the first `play()` to call `resume()` on an empty queue and emit zero audio. Guard `pause()` and `resume()` with `window.speechSynthesis.speaking` (and `this.elapsed >= 50` on resume), and use a monotonic `speechToken` + `onerror` downgrade.
- **Status:** ACTIVE

## LL-009: Verify Function/Field Semantics in Source — Do Not Trust Field Names Alone
- **Date:** 2026-12-29
- **Source:** `reports/improvements/improvement_002.md` (`gemini-autonomous-browser/src/`)
- **Category:** Verification Error Prevention
- **Context:** Auditing wrapper skills against backing services.
- **Lesson:** Field names can overstate behavior: `result.verified` in `verifier.ts` only checks length >= 40 (plus `"summary"` for `comprehensive` and `MM:SS` for `timeline`); `uploading`/`processingAttachment` in `controller.ts` are hardcoded `false`; `/api/openapi.json` omits live `/api/sessions`; and `npm.cmd start` fails when nested `npm run build` lacks `C:\Program Files\nodejs` on `PATH`.
- **Status:** ACTIVE


## LL-010: FFmpeg & FFprobe 9.1 Are Installed Under WinGet Packages Outside Default `PATH`
- **Date:** 2026-12-29
- **Source:** `gemini-watermark-handling` creation & E2E testing
- **Category:** Tool Discovery
- **Context:** Windows media inspection/editing tasks on this host.
- **Lesson:** `ffmpeg` and `ffprobe` return absent from `Get-Command`, **but** `ffmpeg 9.1-full_build` and `ffprobe 9.1-full_build` are installed at `%LOCALAPPDATA%\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin\` (plus a `yt-dlp.FFmpeg` copy), with `gblur`, `boxblur`, `crop`, `overlay`, `geq`, `psnr`, `ssim`, `libx264`, `libx265`, and `libvpx-vp9`. Always wrap `2>&1` native FFmpeg/FFprobe calls inside `try { $ErrorActionPreference = 'Continue'; ... } finally { $ErrorActionPreference = $prevEap }` in PS 5.1 so normal stderr stats do not throw `NativeCommandError`.
- **Status:** ACTIVE

## LL-011: Permanent Channel Voice (`Sadaltager`) & Expressive Split-Scope TTS Prompt Standard
- **Date:** 2026-12-29
- **Source:** Explicit user instruction + Google AI Studio Playground screenshot (`Speaker 1 - Sadaltager`, `Narration`, `< > + Expression`)
- **Category:** User Preference / Narration Quality Standard
- **Context:** All future YouTube narration scripts, voiceovers, and `educational-animation-skill` / `gemini-3.8-flash-tts` prompts.
- **Lesson:**
  1. **Always use `Sadaltager`** (`Speaker 1 - Sadaltager`, verified `Gender = Masculine`) on **`gemini-3.8-flash-tts`** for primary AI Studio voiceovers.
  2. **Always include expressive human-voice direction — highs, lows, emotion, pacing, warmth, pauses, and breath:** Put sustained acting rules (emotion, pitch highs/lows, rhythm, intensity) in `speech_metadata.style` / `< > + Expression` (**outside** the verbatim transcript), and place momentary vocal events/pauses **inline with `< >` tags** (`<breath>`, `<short pause>`, `<sigh>`, `<gasp>`, `<laugh>`). Never put `"Say happily:"` inside spoken text.
  3. **Fallback Honesty:** `gemini-3.8-flash-tts` requires a paid API key (`403` without one in headless automation). When falling back locally to free `edge-tts` (`en-US-AndrewNeural`), apply per-beat `rate` + `pitch` + pause dynamics to mimic the high/low arc — and **never** mislabel fallback audio as `Sadaltager`.
- **Status:** ACTIVE

## LL-012: Always Generate 1.5 to 3.0 Minutes of Audio Per Call (No 1–2 Line Micro-Clips)
- **Date:** 2026-12-29
- **Source:** Explicit user directive during Google AI Studio Chrome MCP setup
- **Category:** User Preference / Production Workflow Rule
- **Context:** All voiceover generation calls (`chrome-aistudio-mcp`, Google AI Studio Playground, `gemini-3.8-flash-tts`, and `edge-tts` fallback).
- **Lesson:** **Always batch narration into `1.5 to 3.0 minute` chunks (`~220–445` spoken words @ ~148 WPM)** per generation call — NEVER waste calls generating single 1-line or 2-line snippets (including canary checks, unless explicitly overridden by the user). Group shorter scenes together so every audio file delivers consistent emotional arc, breathing rhythm, and fewer stitches.
- **Status:** ACTIVE

## LL-013: Real Chrome AI Studio (`Sadaltager` + `Narration`) Performs Rich XML Emotion Tags Live — Avoid Literal `<short_pause/>`
- **Date:** 2026-12-29
- **Source:** Live verified `162.76s` (`7.45 MB`, `24kHz PCM WAV`) download from real Chrome (`127.0.0.1:9222`) + full audio listening
- **Category:** Verified Tool Behavior / Prompt Standard
- **Context:** Google AI Studio Playground (`aistudio.google.com/generate-speech`) in real Google Chrome with `Speaker 1 - Sadaltager` and `Narration` style dropdown.
- **Lesson:**
  1. **Zero `403` in Real Chrome:** Signed-in real Chrome generates full `1.5–3.0 min` `24kHz PCM WAV` audio cleanly (`HTTP 200`); download via `button[aria-label="Download"]` ONLY after `Stop` button disappears and `download` button is visible (do NOT capture the tiny `0.04s` streaming preview `<audio>` element!).
  2. **Rich XML Emotion Tags WORK Expressively:** `Sadaltager` performs `<curious>`, `<excited>`, `<surprised>`, `<slight_emphasis>`, `<lower_voice>`, `<playful_chuckle>`, `<serious>`, `<emphatic>`, `<conversational>`, `<strained>`, `<frustrated>`, `<explaining>`, `<astonished>`, `<amused>`, `<chuckle>`, `<confident_emphasis>`, `<energetic>`, `<reflective>`, `<low_intense>`, and `<softly>` with remarkable human highs, lows, laughs, whispers, and rhythm.
  3. **Pitfall Caught (`02:32`):** `<short_pause/>` was literally read aloud as *"Short pause."* Use **blank lines + `...` (ellipsis)** instead of `<short_pause/>` / `<dramatic_pause/>` so zero pause tags are ever spoken aloud!
- **Status:** ACTIVE
