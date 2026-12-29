# Recurring Errors Database

Central tracker of repeated mistakes across conversations and skill executions. High-recurrence entries receive elevated priority in `improvement_backlog.md`.

| Error ID | Short Title | Category | Severity | Recurrence Count | Affected Scope | Status | Prevention Mechanism | Linked Reports |
| :--- | :--- | :--- | :--- | ---: | :--- | :--- | :--- | :--- |
| RE-001 | Missing Python runtime (`Python was not found` Store alias) | Tool Error / Technical Error | High | 18 conversations | `educational-animation-skill`, Python-based plugin skills, ad-hoc scripting | MITIGATED in `educational-animation-skill` v2.1.0 & Architect skill (ACTIVE for Python-only plugins) | Run `scripts/Test-VoiceRuntime.ps1` / `python --version` check (rejecting Store stub text even at exit `0`); prefer PS 5.1 or Web Speech fallback | `reports/errors/error_001.md`, `reports/improvements/improvement_003.md` |
| RE-002 | Windows PowerShell 5.1 syntax/parameter mismatches (`-maxdepth`, bashisms) | Execution Error / Knowledge Error | Medium | 2+ conversations (incl. current session) | All shell automation via `run_command` | ACTIVE (mitigated in Architect scripts & LL-002) | Author scripts strictly for PS 5.1 (`-Depth`, `;`, `-ExecutionPolicy Bypass`); check `$PSVersionTable` | `reports/errors/error_002.md` |
| RE-003 | `node`/`npm` invoked without full path when omitted from `PATH` | Tool Error | Medium | 2 prior conversations | `gemini-video-analysis` (`npm.cmd start`), Node/TS projects | MITIGATED (`gemini-video-analysis` v1.1.0 + `Check-GeminiBrowser.ps1`) | Prepend `C:\Program Files\nodejs` to `$env:Path` before `npm.cmd start` (covers nested `npm run build`); probe full paths | `reports/errors/error_002.md`, `reports/improvements/improvement_002.md` |

## Escalation Rule

- **Count >= 2:** Promote to `improvement_backlog.md` at `P1` or `P2`; add automated validation check if feasible.
- **Count >= 5:** Mandatory root-cause review of whether the previous fix failed to load, was incomplete, or conflicted with another instruction.
- **Recurrence after a recorded fix:** Reopen the linked `error_NNN.md`, log why the prior mitigation failed, and strengthen the verification gate.
