# Skill Test Report: `educational-animation-skill`

**Skill Name:** `educational-animation-skill`  
**Skill Version:** `2.1.0`  
**Date:** 2026-12-29  
**Reason for Modification:** `IB-001` / `IMP-003` — add execution-based Python runtime probe (`scripts/Test-VoiceRuntime.ps1`) to prevent `RE-001` (`Python was not found` Store stub), plus fix `file://` CORS fetch, stale `speechToken` handling, `onerror` downgrade, and empty-queue `speechSynthesis.pause()` bug (`ERR-005`) in `references/voice-timestamp-sync.md`.  
**Pre-Edit Backup:** `backups/skill_versions/educational-animation-skill/2.0.0_20261229_132003_389` (15 files, SHA-256 verified)  
**Overall Automated Status:** **PASS (9 / 9 executed checks passed; 0 failed)**  
**Browser Live Audio / `edge-tts` MP3 Status:** **UNVERIFIED (real Chromium/Edge speech audio & Python `edge-tts` synthesis could not run locally — Python absent)**

## 8-Category Test Results

| # | Category | Test Scenario | Expected | Actual | Status |
| :---: | :--- | :--- | :--- | :--- | :---: |
| 1 | Original failure reproduction | Live `Test-VoiceRuntime.ps1` rejects Windows Store `python` stub (`exit 9009`) | `isStoreStub=True, recommendedMode=webspeech-fallback` | `mode=webspeech-fallback isStub=True` | **PASS** |
| 2 | Correct execution | `Test-Skill.ps1` validates `educational-animation-skill` v2.1.0 | `overall=PASS, ver=2.1.0, warns=0` | `overall=PASS ver=2.1.0 warns=0` | **PASS** |
| 2 | Correct execution | Simulated usable Python 3 (path with spaces) without `edge_tts` | `pythonAvailable=True, mode=install-edge-tts` | `py=Python 3.12.9 mode=install-edge-tts` | **PASS** |
| 3 | Edge case | Store-stub text rejected even if exit code is `0` (path with spaces) | `isStoreStub=True, pythonAvailable=False` | `isStub=True` | **PASS** |
| 4 | Invalid input | Nonexistent Python candidate `no-such-python-999` | Clean `webspeech-fallback` | `mode=webspeech-fallback` | **PASS** |
| 5 | Tool failure | Extracted `AudioSyncTimelineEngine` JS in Node.js v26.15.1 (`file://`, empty-queue `pause()` guard, `onboundary` cue snap, stale `speechToken` ignore, `onerror` -> `silent`) | `ENGINE_FALLBACK_TEST_OK` | `ENGINE_FALLBACK_TEST_OK` | **PASS** |
| 6 | Regression | SHA-256 check of 13 untouched files vs pre-edit backup | `matched=13, changed=2` (`SKILL.md`, `voice-timestamp-sync.md`) | `matched=13 changed=references\voice-timestamp-sync.md, SKILL.md` | **PASS** |
| 6 | Regression | `node --check` syntax validation on existing `ipc-models-animation/script.js` | `exit=0` | `exit=0` | **PASS** |
| 7 | Compatibility | `Test-VoiceRuntime.ps1` is pure ASCII & BOM-free for PS 5.1 | `nonAscii=0, hasBom=False` | `nonAscii=0 hasBom=False` | **PASS** |
| — | Live `edge-tts` MP3 generation | Run `generate_voice_sync.py` with real Python + `edge-tts` | MP3 + `sync-manifest.json` | Python not installed on host | **UNVERIFIED** |
| — | Live browser voice playback | Open animation in Chromium/Edge and listen to Web Speech API audio | Audible narration + visual sync | Mocked in Node.js only (no headless browser audio check) | **UNVERIFIED** |

## Identified Regressions
None in final run (`9/9 PASS`). Initial Phase 2 test run caught 3 real defects (`ERR-005`), all fixed and re-verified.

## Final Adoption Decision
**ADOPT** `educational-animation-skill` v2.1.0 (pre-edit backup `2.0.0_20261229_132003_389` preserved).
