# Skill Version Changelog

Audit trail of every controlled skill creation, modification, or rollback. Use semantic versioning (`MAJOR.MINOR.PATCH`).

## `self-improving-skill-architect`

- **v1.0.0** (2026-12-29) — **INITIAL CREATION**
  - **Previous behavior:** None (no structured self-improvement, RCA, backup, testing, or memory-reuse skill existed).
  - **New behavior:** Global reusable skill with full 18-stage autonomous operating loop, 11-category error taxonomy, Five Whys RCA, Option A/B/C decision engine, 7-step controlled modification protocol, 8-category testing framework, 6 native Windows PowerShell 5.1 helper scripts, templates, and Antigravity `hooks.json` integration (`SessionStart` + `PostToolUse`).
  - **Reason for change:** User request to implement the Self-Improving Skill Architect system across the actual skill environment.
  - **Related execution report:** `reports/executions/execution_001.md`
  - **Test report:** `reports/tests/skill_test_reports/self-improving-skill-architect_test_report.md`
  - **Backup location:** `backups/skill_versions/self-improving-skill-architect/1.0.0_20261229_131610_076` (14 files, SHA-256 verified)
  - **Adoption date:** 2026-12-29 (automated tests 22/22 PASS; live next-session confirmation pending for `hooks.json` firing — see `KL-003`).

## `gemini-video-analysis`

- **v1.1.0** (2026-12-29) — **MINOR UPDATE (`IB-002` / `IMP-002`)**
  - **Previous behavior:** Unversioned; omitted `/api/sessions` routes, `?state`/`?limit` task filters, `sessionId`/`conversationId` params, 17 of 21 `ErrorCodes`, session recovery, `verifier.ts` / `controller.ts` caveats, `C:\Program Files\nodejs` `PATH` caveat for `npm.cmd start`, and had no preflight script.
  - **New behavior:** Added `metadata.version: "1.1.0"`, synced all 22 unique paths (23 method+path endpoints) in `api-integration.md`, documented full 21-`ErrorCodes` recovery matrix + session recovery + semantic verification rules + `PATH`-safe `npm.cmd start`, and added native PS 5.1 `scripts/Check-GeminiBrowser.ps1`.
  - **Reason for change:** Resolved `IB-002` and `RE-003` against live `gemini-autonomous-browser` source and `/api/openapi.json`.
  - **Related execution report:** `reports/executions/execution_002.md`
  - **Test report:** `reports/tests/skill_test_reports/gemini-video-analysis_test_report.md` (`13/13 PASS`; full video upload E2E `UNVERIFIED`)
  - **Pre-edit backup:** `backups/skill_versions/gemini-video-analysis/0.0.0-unversioned_20261229_131839_375` (4 files, SHA-256 verified)
  - **Adoption date:** 2026-12-29

## `educational-animation-skill`

- **v2.1.0** (2026-12-29) — **MINOR UPDATE (`IB-001` / `IMP-003`)**
  - **Previous behavior:** `v2.0.0` directed running `python scripts/generate_voice_sync.py` and `python -m http.server 8000` with no execution-based runtime probe; reference `_boot()` called `fetch()` on `file://`, `_startWebSpeechFallback()` lacked `speechToken`/`onerror` guards, and `pause()` paused empty `speechSynthesis` queues.
  - **New behavior:** Added pure-ASCII PS 5.1 `scripts/Test-VoiceRuntime.ps1` (rejects Windows Store stubs even at exit `0`, checks `edge_tts` + Node.js, outputs `recommendedMode`), updated `SKILL.md` Step 7 & Behavioral Directives to probe first, and hardened `AudioSyncTimelineEngine` in `references/voice-timestamp-sync.md` (`file://` guard, `speechToken`, `onerror`, `.speaking` pause/resume guard). Preserved all 13 other files SHA-256 identical.
  - **Reason for change:** Resolved `IB-001` (`RE-001`: 18/81 prior conversations hit `Python was not found`) and fixed `ERR-005` caught in Node.js/PS 5.1 testing.
  - **Related execution report:** `reports/executions/execution_002.md`
  - **Test report:** `reports/tests/skill_test_reports/educational-animation-skill_test_report.md` (`9/9 PASS`; live `edge-tts` MP3 & audible browser playback `UNVERIFIED`)
  - **Pre-edit backup:** `backups/skill_versions/educational-animation-skill/2.0.0_20261229_132003_389` (15 files, SHA-256 verified)
  - **Adoption date:** 2026-12-29

- **v2.2.0** (2026-12-29) — **MINOR UPDATE (`LL-011`: User Voice Selection `Sadaltager` + Expressive TTS Standard)**
  - **Previous behavior:** Defaulted missing voice settings to `en-US-AndrewMultilingualNeural` with no Gemini 3.8 Flash TTS split-scope expression/prosody specification.
  - **New behavior:** Added permanent **`Sadaltager`** (`gemini-3.8-flash-tts`, `Speaker 1 - Sadaltager`, style `Narration`) standard + split-scope expressive human-voice rules (`speech_metadata.style` / `< > + Expression` for sustained emotion, pitch highs/lows, warmth & pace; inline `<breath>`, `<short pause>`, `<sigh>`, `<gasp>`, `<laugh>` tags only inside verbatim transcript), updated `SKILL.md`, `references/voice-timestamp-sync.md` (Section 8), and `references/verbal-explanation-script.md` (Section 4), while retaining `edge-tts` (`en-US-AndrewNeural`) with beat-by-beat rate/pitch modulation as honest zero-key fallback.
  - **Reason for change:** Explicit user directive + Google AI Studio Playground screenshot (`Sadaltager` + `Narration` + `< > + Expression`).
  - **Pre-edit backup:** `backups/skill_versions/educational-animation-skill/2.1.0_20261229_164507_041` (16 files, SHA-256 verified)
  - **Adoption date:** 2026-12-29

## `gemini-watermark-handling`

- **v1.0.0** (2026-12-29) — **INITIAL CREATION**
  - **Previous behavior:** None (no structured Gemini watermark inspection, authorized visual editing, temporal consistency, and QC workflow skill existed).
  - **New behavior:** Global reusable skill (`SKILL.md`, 2 reference guides, 6-section report template, and 4 pure-ASCII Windows PowerShell 5.1 scripts) using auto-resolved `ffmpeg`/`ffprobe` (`PATH` + WinGet fallback) for non-destructive media inspection, aspect-ratio-preserving crop/reframe, localized presentation blur (`gblur`/`boxblur`, optional `geq` feathering and time windows), metadata preservation (`-map_metadata 0`), audio copy (`-c:a copy`), SHA-256 original integrity verification, PSNR/SSIM QC, and multi-timestamp video comparison strips. Explicitly forbids removing or concealing invisible SynthID/C2PA provenance markers or overwriting originals.
  - **Reason for change:** User request to create a professional Google Gemini AI watermark-handling workflow skill.
  - **Test report:** `reports/tests/skill_test_reports/gemini-watermark-handling_test_report.md` (`12/12 PASS` automated; E2E synthetic image crop/blur + video gblur/boxblur/audio/metadata/QC visually verified; live real Gemini SynthID detection remains `UNVERIFIED` locally without Google's official detector).
  - **Adoption date:** 2026-12-29
