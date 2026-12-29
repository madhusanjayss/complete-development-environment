# Known Platform & Environment Limitations

Honest inventory of verified constraints, unsupported behaviors, and unresolved environment gaps. Never claim capabilities contradicted here.

---

## KL-001: No Automatic Background Execution Monitoring or Autonomous Self-Editing
- **Area:** Antigravity Platform Architecture
- **Verified Fact:** Antigravity hooks (`hooks.json`) execute synchronously as shell commands on lifecycle events (`SessionStart`, `PreToolUse`, `PostToolUse`, `PreInvocation`, `PostInvocation`, `Stop`). There is NO built-in background daemon that analyzes finished conversations or rewrites skills autonomously without an active agent turn.
- **Strongest Supported Mechanism Implemented:**
  1. `SessionStart` hook (`hooks.json`) reminds each new conversation to consult `knowledge/` and activate `self-improving-skill-architect`.
  2. `PostToolUse` hook (`matcher: "run_command"`) captures shell tool errors into `reports/auto_captured_failures.jsonl` (only when the harness populates the `error` field).
  3. On-demand skill invocation runs full RCA, backup, update, testing, and changelog workflows during active agent turns.
- **Caveat:** `PostToolUse` does NOT receive stdout/stderr of the command (per `agy-customizations/docs/hooks.md`), so commands that exit `0` while printing error text (or non-`run_command` failures) are NOT auto-captured by the hook.

## KL-002: Missing Runtimes on Default `PATH`
- **Verified Fact (2026-12-29):**
  - `python` / `python3`: NOT installed (Microsoft Store stub only at `AppData\Local\Microsoft\WindowsApps\python.exe`).
  - `py`, `uv`, `git`, `pwsh`: NOT found in `PATH` or standard install locations checked.
  - `node` / `npm`: NOT on default `PATH`, **but installed** at `C:\Program Files\nodejs\node.exe` (`v26.15.1`) and `C:\Program Files\nodejs\npm.cmd`.
  - `Windows PowerShell`: `5.1.19041.6456`, ExecutionPolicy `Undefined` (effectively Restricted unless invoked with `-ExecutionPolicy Bypass`).
- **Impact:** Plugin skills requiring Python/`uv` (e.g., chemistry, genomics, scientific-literature) and `educational-animation-skill/scripts/generate_voice_sync.py` (`edge-tts`) cannot run locally until Python is installed. Git-based skill versioning is unavailable; timestamped folder backups + SHA-256 manifests are used instead.

## KL-003: Hooks Load Timing & Empirical Non-Activation Mid-Session
- **Verified Fact (2026-12-29):** `~/.gemini/config/hooks.json` syntax and exact `cmd /c` script execution pass contract tests matching `hooks.md` protojson schemas. However, during Phase 2 of `EXEC-002`, real `run_command` calls exited with code `1` and `reports/auto_captured_failures.jsonl` was **NOT created**, proving hooks did **not** activate mid-session in the conversation that created `hooks.json`.
- **Possible Causes (to disambiguate in a fresh session):** (a) Antigravity loads global `hooks.json` only on new session start / app restart, OR (b) standalone `~/.gemini/config/hooks.json` is not picked up unless packaged inside a plugin (`~/.gemini/config/plugins/<name>/hooks.json`) or workspace `.agents/hooks.json`.
- **Status:** `NOT ACTIVE IN CURRENT SESSION / UNVERIFIED` — test in a fresh session (`IB-003`).

## KL-004: Built-in & Installed Plugin Skills Are Read-Only / Managed Externally
- **Area:** Change Management
- **Fact:** Built-in skills (`~/.gemini/antigravity/builtin/skills/`) and marketplace-managed plugins (`~/.gemini/config/plugins/`) should NOT be directly edited (updates overwrite changes, and duplicate plugin skills across `chemistry`, `genomics`, and `scientific-literature` originate from upstream packages). Improvements targeting plugin workflows should be documented as user overrides, backlog items, or wrapper skills—never silently patched inside plugin packages.

## KL-005: Prior Conversation Transcript User-Correction Ambiguity
- **Area:** Historical Audit (`81` prior conversations)
- **Fact:** Keyword scanning of `USER_INPUT` steps found `10` steps across `5` conversations containing words like `error`, `fix`, `mistake`, `wrong`, or `failed`. Because task prompts themselves frequently contain those words, exact confirmed user-correction counts require manual inspection of those conversations (not done automatically to avoid misclassifying prompts as corrections or exposing private conversation text).
