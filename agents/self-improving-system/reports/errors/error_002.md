# Error Report: ERR-002

**Error ID:** ERR-002 (Recurring IDs: `RE-002`, `RE-003`)  
**Date Recorded:** 2026-12-29  
**Category:** Execution Error / Knowledge Error / Tool Error  
**Severity:** Medium  
**Recurrence Count:** 4 `ps_syntax_or_param` lines in 1 prior conversation + 1 live session occurrence (`-maxdepth`); 2 prior conversations hit `node`/`npm` not on `PATH`  
**Origin Stage:** Execution  
**Status:** MITIGATED IN ARCHITECT SYSTEM; BACKLOGGED FOR `gemini-video-analysis` (`IB-002`)

## 1. What Happened
1. During this audit, `Get-ChildItem -Path 'C:\' -maxdepth 2 ...` failed with `NamedParameterNotFound` because `-maxdepth` is not a Windows PowerShell 5.1 parameter (`-Depth` is).
2. Prior conversations hit `node`/`npm` not recognized on `PATH`, even though `C:\Program Files\nodejs\node.exe` (`v26.15.1`) and `C:\Program Files\nodejs\npm.cmd` are installed.

## 2. Expected vs. Actual
- **Expected:** PowerShell commands execute cleanly in Windows PowerShell 5.1 and locate installed Node/npm tooling.
- **Actual:** `-maxdepth` threw a parameter error; bare `node` and `npm` failed because `C:\Program Files\nodejs` is omitted from `PATH`.

## 3. Root Cause Analysis
- **Root Cause:** Assuming POSIX/PowerShell 7 flags and assuming installed binaries reside on default `PATH`.
- **Contributing Factors:** ExecutionPolicy is `Undefined` (requiring `-ExecutionPolicy Bypass` for `.ps1` invocation); `PATH` lacks `C:\Program Files\nodejs`.
- **Symptoms:** `NamedParameterNotFound`, `CommandNotFoundException`.
- **Consequence:** Extra retry tool calls and misleading "missing tool" conclusions.

## 4. Prevention & Test
- **Implemented:** Recorded `LL-002`, `RE-002`, `RE-003`, `KL-002`; all Architect scripts target PS 5.1 syntax strictly and are tested under `powershell -NoProfile -ExecutionPolicy Bypass -File ...`.
- **Proposed:** `IB-002` documents `C:\Program Files\nodejs\npm.cmd` fallback inside `gemini-video-analysis`.
