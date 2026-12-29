# Antigravity Platform Integration Guide

## 1. How Antigravity Stores & Loads Skills

Per `builtin/skills/agy-customizations/`:
- **Workspace Customizations (highest priority):** `<repo>/.agents/skills/<name>/SKILL.md` (and `GEMINI.md`, `AGENTS.md`, `hooks.json`).
- **Global Customizations:** `C:\Users\Madhu Sanjay\.gemini\config\`
  - `skills/<name>/SKILL.md` — user skills (`educational-animation-skill`, `gemini-video-analysis`, `self-improving-skill-architect`).
  - `plugins/<plugin>/` — installed Marketplace plugins (13 currently installed; treat as read-only upstream packages).
  - `hooks.json` — lifecycle hooks (`SessionStart`, `PreToolUse`, `PostToolUse`, `PreInvocation`, `PostInvocation`, `Stop`).
- **Built-in Customizations:** `C:\Users\Madhu Sanjay\.gemini\antigravity\builtin\skills\` (21 built-in skills; read-only).
- **Progressive Disclosure:** Antigravity injects only each skill's `name` and `description` by default. Full `SKILL.md` contents load only when activated by the model or user.

## 2. How This System Integrates

1. **Global Reusable Skill:** `~/.gemini/config/skills/self-improving-skill-architect/SKILL.md` is discovered automatically in every workspace and conversation.
2. **Global Persistent Store:** `~/.gemini/config/self-improving-system/` persists reports, knowledge, SHA-256 backups, and changelog across all projects.
3. **Global Lifecycle Hooks (`~/.gemini/config/hooks.json`):**
   - `SessionStart`: Runs `scripts/Invoke-HookCapture.ps1` once per new conversation session; emits a compact `systemMessage` reminding the agent to query `Search-SkillMemory.ps1` and log errors/lessons.
   - `PostToolUse` (`matcher: "run_command"`): Runs `scripts/Invoke-HookCapture.ps1`; if `error` is non-empty, appends a secret-redacted JSON line to `self-improving-system/reports/auto_captured_failures.jsonl`. Always returns `{}` and exits `0` (fail-open).
   - **Why not `PreInvocation` or `matcher: "*"`?** Running PowerShell on every single model call or file read adds latency (~150–400ms/call) on the critical path; `SessionStart` + `run_command` `PostToolUse` gives high signal with minimal overhead.

## 3. How to Invoke This Skill

Users can trigger it directly with prompts such as:
- *"Use `self-improving-skill-architect` to analyze why that failed and prevent recurrence."*
- *"Audit all my installed skills and update `improvement_backlog.md`."*
- *"Improve `<skill-name>` using the controlled backup/test workflow."*
- *"Search my skill memory for lessons about `<topic>`."*
- *"Review my auto-captured failures and log RCA reports."*

## 4. Direct PowerShell CLI Usage (Windows PS 5.1)

```powershell
$S = "$env:USERPROFILE\.gemini\config\skills\self-improving-skill-architect\scripts"

# Search prior lessons, recurring errors, limitations, and auto-captured failures
powershell -NoProfile -ExecutionPolicy Bypass -File "$S\Search-SkillMemory.ps1" -Query "python"

# Full audit of all installed skills
powershell -NoProfile -ExecutionPolicy Bypass -File "$S\New-SkillAudit.ps1"

# Backup / List / Verify / Restore a user skill
powershell -NoProfile -ExecutionPolicy Bypass -File "$S\Backup-Skill.ps1" -Action Backup -SkillName "my-skill" -Version "1.0.0"
powershell -NoProfile -ExecutionPolicy Bypass -File "$S\Backup-Skill.ps1" -Action Verify -SkillName "my-skill" -SnapshotName "<folder>"
powershell -NoProfile -ExecutionPolicy Bypass -File "$S\Backup-Skill.ps1" -Action Restore -SkillName "my-skill" -SnapshotName "<folder>"

# Validate & test a skill
powershell -NoProfile -ExecutionPolicy Bypass -File "$S\Test-Skill.ps1" -SkillPath "$env:USERPROFILE\.gemini\config\skills\my-skill"

# Generate next sequential report
powershell -NoProfile -ExecutionPolicy Bypass -File "$S\New-ExecutionReport.ps1" -Kind execution -Task "Task name" -Skill "my-skill" -Status SUCCESS
```

## 5. Verified Platform Limitations

- **No background daemon:** Antigravity cannot silently summarize finished chats or auto-rewrite skills outside an active agent turn.
- **No stdout/stderr in `PostToolUse`:** Hook input includes `error` only when the harness flags a tool error; commands returning exit code `0` with warning text are not auto-captured.
- **Host hook reload timing:** Newly created/edited `hooks.json` files take effect when the host loads/reloads hooks (verify live firing on the next new session).
- **No Git / Python / `uv` / `pwsh` on this host:** All scripts use native Windows PowerShell 5.1 and SHA-256 folder snapshots instead of Git. Node.js v26.15.1 exists at `C:\Program Files\nodejs\node.exe` outside default `PATH`.
- **ExecutionPolicy `Undefined`:** Scripts must be invoked with `-ExecutionPolicy Bypass`.
