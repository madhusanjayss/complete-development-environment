# Successful Methods & Proven Workflows

Verified patterns that consistently produced reliable, accurate results in this environment.

---

## SM-001: Native Windows PowerShell 5.1 Automation Scripts
- **When to use:** File auditing, JSON/JSONL parsing, SHA-256 hashing, backups, frontmatter checks, and report generation on this machine.
- **Why it works:** Zero external runtime dependency (Python/uv/git/pwsh are absent; PS `5.1.19041.6456` is always installed).
- **Invocation pattern:** `powershell -NoProfile -ExecutionPolicy Bypass -File "<script.ps1>" ...`
- **Verified in:** `execution_001.md` (all `self-improving-skill-architect` scripts & test suite).

## SM-002: Progressive-Disclosure Skill Architecture
- **When to use:** Authoring new Antigravity skills or refactoring skills exceeding ~500 lines.
- **Structure:** Keep `SKILL.md` concise (< 250 lines recommended) with `name` + `description` frontmatter; store bulky specs in `references/`, executable helpers in `scripts/`, and reusable boilerplate in `templates/`.
- **Why it works:** Keeps context window lean while keeping full procedures accessible on demand.
- **Source:** `agy-customizations/docs/skills.md`, corroborated by `educational-animation-skill` (136 lines, 12/12 intact refs) and `gemini-video-analysis` (57 lines, 3/3 intact refs).

## SM-003: SHA-256 Snapshot Backups Before Skill Modification
- **When to use:** Before editing any user skill.
- **Procedure:** Snapshot full directory to `backups/skill_versions/<skill>/<version>_<timestamp>/` with `manifest.json` storing relative paths + SHA-256 digests, verify snapshot integrity, then edit, test, and keep rollback one command away.
- **Verified in:** `self-improving-skill-architect_test_report.md` (Backup → Modify → Regression → Restore cycle passed).

## SM-004: Zero-Install Browser Fallback for Audio-Synced Animations
- **When to use:** When running `educational-animation-skill` on machines without Python/`edge-tts`.
- **Procedure:** Deliver complete HTML/CSS/JS + `narration.json` wired to Web Speech API `onboundary` fallback (as done in `scratch/ipc-models-animation/`) and note the optional `edge-tts` command cleanly instead of failing on `python`.
