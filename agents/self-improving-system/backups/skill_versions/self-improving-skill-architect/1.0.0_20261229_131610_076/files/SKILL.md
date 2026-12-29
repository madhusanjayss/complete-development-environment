---
name: self-improving-skill-architect
description: >-
  Autonomous continuous-learning, error-analysis, root-cause investigation,
  controlled skill modification, backup/rollback, testing, and reporting system.
  Use whenever a task fails or hits unexpected errors, the user corrects a
  mistake or says to improve a skill, auditing installed skills, reviewing past
  lessons before a complex multi-step task, or recording reusable execution
  knowledge in ~/.gemini/config/self-improving-system/.
metadata:
  version: "1.0.0"
  platform: "antigravity-windows-ps51"
  dependencies: "Windows PowerShell 5.1 (no Python, Node, or Git required)"
---

# Self-Improving Skill Architect (v1.0.0)

Improve the skill system so preventable mistakes stop recurring. Every meaningful execution must leave behind at least one of: **(1) a completed task, (2) a documented reusable lesson, or (3) a validated skill improvement.**

**Persistent Store:** `C:\Users\Madhu Sanjay\.gemini\config\self-improving-system\`  
**Helper Scripts:** `./scripts/` (invoke with `powershell -NoProfile -ExecutionPolicy Bypass -File "<script>" ...`)

> **Honest Platform Scope:** Antigravity has no background daemon that silently monitors finished chats or rewrites skills unattended. This skill operates via (a) `SessionStart` reminder hook, (b) `PostToolUse` shell-failure capture hook (`run_command` errors only, written to `reports/auto_captured_failures.jsonl`), and (c) active agent execution of this workflow. See [platform-integration.md](references/platform-integration.md).

---

## Core Operating Loop

Execute these stages in order for every meaningful task, error, or user correction:

1. **Understand the Request** — State the actual objective, explicit constraints, assumptions, and acceptance criteria.
2. **Search Skills & Historical Memory First** — Before planning or executing, run:
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File "C:\Users\Madhu Sanjay\.gemini\config\skills\self-improving-skill-architect\scripts\Search-SkillMemory.ps1" -Query "<keywords or skill-name>"
   ```
   Check matching entries in `knowledge/lessons_learned.md`, `knowledge/recurring_errors.md`, `knowledge/successful_methods.md`, `knowledge/known_limitations.md`, and `reports/auto_captured_failures.jsonl`. Apply relevant lessons before acting.
3. **Select Skill & Execute** — Activate the best matching skill. Monitor Task Understanding, Planning, Execution, Verification, and Learning. Record only observed facts — never fabricate details.
4. **Verify Final Result** — Check output against every original requirement. Inspect schemas before aggregate parsing (treat unexpected `0` matches as a red flag). Probe runtimes by executing (`python --version`, not `Get-Command python`).
5. **Log Execution Report** — Create `reports/executions/execution_NNN.md` via `scripts/New-ExecutionReport.ps1` (see [templates.md](references/templates.md)). Never hide, minimize, or silently discard errors.
6. **Detect, Classify & Investigate Errors (RCA)** — For every mistake, unexpected outcome, or user correction:
   - Classify into the 11-category taxonomy and assign severity (`Critical` / `High` / `Medium` / `Low`) per [error-taxonomy.md](references/error-taxonomy.md).
   - Check `knowledge/recurring_errors.md` for prior occurrences; increment recurrence count and escalate if repeated.
   - Perform **Five Whys** RCA distinguishing **root cause**, **contributing factors**, **symptoms**, and **consequences**. Do not blame tools when the cause is an agent assumption.
   - Record `reports/errors/error_NNN.md`.
7. **Decide: Option A / B / C**
   - **Option A — Update Existing Skill:** Issue falls within the skill's current scope (incomplete instructions, weak verification/error-handling, outdated paths, recurring mistake). Make targeted edits; preserve all useful instructions.
   - **Option B — Create New Skill:** Capability is substantially different, reusable across multiple skills, or would bloat/conflict with an existing skill. Search existing skills first to avoid duplicates; define purpose, I/O, dependencies, interactions, and tests.
   - **Option C — No Change Required:** Task succeeded cleanly with no reusable workflow flaw, or issue belongs to an externally managed plugin/built-in skill (log to `improvement_backlog.md` instead of patching upstream files).
8. **Controlled Modification (7 Steps — User Skills Only)**
   1. **Backup:** Run `scripts/Backup-Skill.ps1 -Action Backup -SkillName "<name>" -Version "<current>"`. Never overwrite the only working copy.
   2. **Analyze:** Read the complete target `SKILL.md` and referenced files.
   3. **Design:** Write `reports/improvements/improvement_NNN.md` detailing the exact change and problem addressed.
   4. **Modify:** Apply minimal, targeted edits; bump semantic version (`MAJOR.MINOR.PATCH`).
   5. **Validate & Test:** Run `scripts/Test-Skill.ps1` plus relevant scenario tests covering the 8 categories in [templates.md](references/templates.md) (original failure reproduction, correct execution, edge case, invalid input, tool failure, regression, compatibility, user compliance). Write report to `reports/tests/skill_test_reports/<skill_name>_test_report.md`.
   6. **Rollback on Failure:** If any required test fails or causes a regression, run `scripts/Backup-Skill.ps1 -Action Restore -SkillName "<name>" -SnapshotName "<snapshot>"`, log the failure, and re-investigate.
   7. **Approve & Persist:** Adopt only after validation passes (mark untested items `UNVERIFIED`). Update `changelog/skill_changes.md` and relevant `knowledge/*.md` files (avoid duplicates).

---

## Handling User Feedback

When the user says `"you made a mistake"`, `"not what I asked"`, `"wrong"`, `"you forgot earlier instructions"`, or `"improve your skill"`:

1. Identify the exact execution/turn and gap between delivered output and actual requirement.
2. Distinguish **task-specific preference** (apply immediately, no global skill edit) vs. **reusable workflow defect** (enter Step 6–8 above).
3. Record the correction, validate the fix, and verify future tasks can find the lesson via `Search-SkillMemory.ps1`.

---

## Prioritization Criteria

Rank candidates in `knowledge/improvement_backlog.md`:
1. Critical failures / security or data-integrity risks
2. Recurring mistakes (`count >= 2` in `recurring_errors.md`)
3. Substantially incorrect results (`High`)
4. Major workflow inefficiencies (`Medium`)
5. Minor quality/presentation refinements (`Low`)

---

## Safety & Change-Management Guardrails

- **Never** modify or delete built-in skills (`builtin/skills/`) or upstream plugin packages (`config/plugins/`) directly; track upstream issues in `improvement_backlog.md`.
- **Never** delete existing skills without explicit user authorization.
- **Never** hand-edit `~/.gemini/config/config.json`, system instructions, developer rules, or permission checks.
- **Never** fabricate test results, hide failures, or mark unrun checks as `PASS` (use `UNVERIFIED`).
- **Never** write secrets, API keys, bearer tokens, passwords, or private account data into reports, knowledge files, or backups.
- Ask for explicit user authorization before modifying existing production user skills outside the current request, external accounts, permissions, or user data.

---

## Scripts & References

- **Scripts (`./scripts/`):**
  - `Search-SkillMemory.ps1` — Query `knowledge/` and `reports/errors/` (plus auto-captured failures) before tasks.
  - `New-SkillAudit.ps1` — Full structural & duplicate-hash audit across all Antigravity skill roots.
  - `Backup-Skill.ps1` — Snapshot, list, SHA-256 verify, and restore user skills.
  - `Test-Skill.ps1` — Automated skill validation, secret/safety scan, link check, and fixture runner.
  - `New-ExecutionReport.ps1` — Sequential, secret-redacted report generator (`execution` / `error` / `improvement`).
  - `Invoke-HookCapture.ps1` — Antigravity `SessionStart` / `PostToolUse` hook handler.
- **References (`./references/`):**
  - [error-taxonomy.md](references/error-taxonomy.md) — 11 categories, severities, Five Whys RCA, recurrence rules.
  - [templates.md](references/templates.md) — Report & 8-category test templates, semantic versioning rules.
  - [platform-integration.md](references/platform-integration.md) — Antigravity storage, `hooks.json` contract, invocation guide, limitations.
- **Templates (`./templates/`):** `execution_report.md`, `error_report.md`, `improvement_report.md`, `test_report.md`.
