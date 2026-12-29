# Error Report: ERR-005

**Error ID:** ERR-005  
**Date Recorded:** 2026-12-29  
**Related Execution:** `EXEC-002`  
**Category:** Execution Error / Technical Error  
**Severity:** Medium  
**Recurrence Count:** 1 (3 defects caught during Phase 2 test suite and fixed prior to adoption)  
**Origin Stage:** Execution / Verification  
**Status:** FIXED & VERIFIED

## 1. What Happened
During Phase 2 testing of `educational-animation-skill` v2.1.0:
1. `Test-VoiceRuntime.ps1` failed to parse quoted `.cmd` paths containing spaces inside `cmd /c "$Candidate --version 2>&1"`.
2. Executing the reference `AudioSyncTimelineEngine` JavaScript snippet in Node.js v26.15.1 revealed that `loadScene(0, false)` called `pause()`, which called `window.speechSynthesis.pause()` unconditionally on an empty speech queue; the next `play()` call saw `speechSynthesis.paused === true` and called `resume()` instead of speaking!
3. Stripping the UTF-8 BOM from `Test-VoiceRuntime.ps1` exposed a Windows PowerShell 5.1 `ParserError`: PS 5.1 reads BOM-less `.ps1` files as Windows-1252, decoding an em-dash (`E2 80 94`) with byte `0x94` (right double quote), terminating the string literal early.

## 2. Expected vs. Actual
- **Expected:** `Test-VoiceRuntime.ps1` probes quoted paths cleanly and parses in PS 5.1 without BOM; `AudioSyncTimelineEngine.play()` speaks on first play after `loadScene(0, false)`.
- **Actual:** Quoting failed for paths with spaces; `speechSynthesis.speak()` was skipped when `paused` stayed `true`; em-dash caused PS 5.1 `ParserError`.

## 3. Root Cause Analysis
- **Root Cause:** (1) Unescaped nested quotes in `cmd /c`; (2) Missing `speechSynthesis.speaking` guard before `pause()`/`resume()` in the reference snippet; (3) Non-ASCII punctuation inside a BOM-less `.ps1` file under PS 5.1.
- **Contributing Factors:** Paths with spaces (`C:\Users\Madhu Sanjay\...`); PS 5.1 legacy ANSI-default script parsing.
- **Consequence:** Caught before adoption by real execution tests (no broken skill shipped).

## 4. Prevention & Test
- **Fixes Applied:** Added `Resolve-CmdToken` + `cmd /c "call ..."` in `Test-VoiceRuntime.ps1`; replaced em-dash with ASCII `-` (confirmed `nonAscii=0, hasBom=False` across all 8 user `.ps1` scripts); guarded `speechSynthesis.pause()`/`resume()` with `window.speechSynthesis.speaking` and `this.elapsed >= 50` in `references/voice-timestamp-sync.md`.
- **Verification:** Re-ran all 9 Phase 2 checks -> **9 / 9 PASS**.
- **Lessons Logged:** `LL-007` (keep `.ps1` scripts pure ASCII) and `LL-008` (guard `speechSynthesis.pause()`/`resume()` with `.speaking`).
