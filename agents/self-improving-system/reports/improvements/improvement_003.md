# Improvement Report: IMP-003

**Improvement ID:** IMP-003  
**Date:** 2026-12-29  
**Target Skill:** `educational-animation-skill`  
**Version Change:** `2.0.0` → `2.1.0`  
**Decision Type:** Option A (Update Existing Skill)  
**Triggering Error / Feedback:** `IB-001` (`RE-001`, 18/81 prior conversations hit `Python was not found` Store stub) + Phase 2 user request.  
**Status:** ADOPTED (9/9 automated & Node.js tests PASS; live `edge-tts` MP3 and live browser audio playback marked `UNVERIFIED`)

## 1. Problem Statement
1. Step 7 of `SKILL.md` and Section 7 of `references/voice-timestamp-sync.md` direct running `python scripts/generate_voice_sync.py` and `python -m http.server 8000` with no execution-based Python runtime probe. On Windows, `Get-Command python` returns the Microsoft Store App Execution Alias stub (`AppData\Local\Microsoft\WindowsApps\python.exe`), while `python --version` fails with exit `9009` (`Python was not found`).
2. `references/voice-timestamp-sync.md` reference snippet called `fetch('audio/sync-manifest.json')` unconditionally in `_boot()` even under `file://` (causing CORS console errors) and lacked `speechToken` / `onerror` guards in `_startWebSpeechFallback()` (unlike the improved implementation observed in `scratch/ipc-models-animation/script.js`).

## 2. Existing-Skill Check
No duplicate animation skill exists. Option A preserves all 12 unaffected reference/template/example/script files untouched.

## 3. Backup Snapshot
- **Backup Path:** `backups/skill_versions/educational-animation-skill/2.0.0_20261229_132003_389`
- **File Count:** 15
- **SHA-256 Manifest Verified:** **YES**

## 4. Targeted Change Design
- New `scripts/Test-VoiceRuntime.ps1`: execution-based probe (`python`, `python3`, `py -3`) rejecting Store stubs (`exit 9009` / `"Python was not found"`), checking `edge_tts` import if Python exists, checking Node.js (`PATH` + `C:\Program Files\nodejs\`), and emitting `recommendedMode` (`mp3-edge-tts` | `install-edge-tts` | `webspeech-fallback`). Supports `-SimulateCommand` strictly for deterministic test coverage of real-interpreter and stub paths!
- `SKILL.md`: bump `metadata.version` to `"2.1.0"`, wire `scripts/Test-VoiceRuntime.ps1` into Step 7 and Behavioral Directives.
- `references/voice-timestamp-sync.md`: guard `_boot()` with `window.location.protocol !== 'file:'`, add `speechToken` + `onerror` safety to `_startWebSpeechFallback()`, and add runtime-probe pre-check to Section 7 Runbook.

## 5. Validation & Test Results
See [educational-animation-skill_test_report.md](../tests/skill_test_reports/educational-animation-skill_test_report.md) — **9 / 9 PASS** after fixing 3 real bugs caught in run 1 (`ERR-005`). Real `edge-tts` synthesis and audible browser playback remain `UNVERIFIED` on this host (Python absent).

## 6. Adoption / Rollback Decision
**ADOPT** `educational-animation-skill` v2.1.0. Pre-edit backup `2.0.0_20261229_132003_389` verified and preserved for immediate rollback.
