# Self-Improving Skill Architect System

Persistent learning, error-analysis, version-control, backup, testing, and reporting store for Antigravity on this machine.

- **System Root:** `C:\Users\Madhu Sanjay\.gemini\config\self-improving-system\`
- **Architect Skill:** `C:\Users\Madhu Sanjay\.gemini\config\skills\self-improving-skill-architect\`
- **Lifecycle Hook Config:** `C:\Users\Madhu Sanjay\.gemini\config\hooks.json`
- **Primary Runtime:** Windows PowerShell 5.1 (no Python dependency; Node.js v26.15.1 exists at `C:\Program Files\nodejs\node.exe` outside default `PATH`)

## Directory Layout

```text
self-improving-system/
├── README.md
├── reports/
│   ├── system/
│   │   └── initial_skill_audit.md       # Baseline environment & skill audit
│   ├── executions/
│   │   └── execution_NNN.md             # Per-task execution reports
│   ├── errors/
│   │   └── error_NNN.md                 # Formal error & Five Whys RCA records
│   ├── improvements/
│   │   └── improvement_NNN.md           # Skill modification/creation proposals & outcomes
│   ├── tests/
│   │   ├── skill_test_reports/          # <skill_name>_test_report.md
│   │   └── regression_reports/          # Cross-skill / system regression suites
│   ├── summaries/
│   │   ├── weekly_summary.md
│   │   └── overall_learning_summary.md
│   └── auto_captured_failures.jsonl     # Appended automatically by PostToolUse hook on run_command errors
├── knowledge/
│   ├── lessons_learned.md               # Reusable lessons extracted from real executions
│   ├── recurring_errors.md              # Central recurring-error database with recurrence counts
│   ├── successful_methods.md            # Proven workflows worth reusing
│   ├── known_limitations.md             # Platform/tool constraints & unresolved limits
│   └── improvement_backlog.md           # Prioritized candidate improvements
├── backups/
│   └── skill_versions/                  # Timestamped snapshots + SHA-256 manifests
└── changelog/
    └── skill_changes.md                 # Semantic-version history of skill modifications
```

## Quick Commands (Windows PowerShell 5.1)

Replace `$scripts` with `C:\Users\Madhu Sanjay\.gemini\config\skills\self-improving-skill-architect\scripts`:

```powershell
# 1. Search prior lessons, recurring errors, and limitations BEFORE a task
powershell -NoProfile -ExecutionPolicy Bypass -File "$scripts\Search-SkillMemory.ps1" -Query "python video"

# 2. Run a full audit of all installed skills
powershell -NoProfile -ExecutionPolicy Bypass -File "$scripts\New-SkillAudit.ps1" -OutputPath "$env:USERPROFILE\.gemini\config\self-improving-system\reports\system\latest_skill_audit.md"

# 3. Backup a user skill before editing it
powershell -NoProfile -ExecutionPolicy Bypass -File "$scripts\Backup-Skill.ps1" -Action Backup -SkillName "my-skill" -Version "1.0.0"

# 4. Validate and test a skill (frontmatter, refs, secrets, safety, optional fixtures)
powershell -NoProfile -ExecutionPolicy Bypass -File "$scripts\Test-Skill.ps1" -SkillPath "$env:USERPROFILE\.gemini\config\skills\my-skill" -ReportPath "$env:USERPROFILE\.gemini\config\self-improving-system\reports\tests\skill_test_reports\my-skill_test_report.md"

# 5. Roll back a skill if tests regress
powershell -NoProfile -ExecutionPolicy Bypass -File "$scripts\Backup-Skill.ps1" -Action Restore -SkillName "my-skill" -SnapshotName "<snapshot_dir>"

# 6. Scaffold the next sequential execution/error/improvement report
powershell -NoProfile -ExecutionPolicy Bypass -File "$scripts\New-ExecutionReport.ps1" -Kind execution -Task "Short task title" -Skill "skill-name" -Status SUCCESS
```

## How Future Conversations Use This System

1. **Automatic Startup Reminder (`SessionStart` hook):** Injects a compact pointer to this store and `Search-SkillMemory.ps1` once at the start of every new session (when `hooks.json` is active in the host runtime).
2. **Automatic Shell-Failure Capture (`PostToolUse` hook on `run_command`):** When a shell command reports a tool `error`, appends a secret-redacted JSON line to `reports/auto_captured_failures.jsonl`.
3. **On-Demand Skill Activation:** Antigravity injects the `self-improving-skill-architect` skill name and description into every session via progressive disclosure. Invoke it explicitly ("run self-improving-skill-architect", "learn from that mistake", "audit my skills", "improve skill X") or activate it automatically whenever a task fails, receives a user correction, or finishes a meaningful workflow with reusable lessons.

## Honest Automation Boundaries

See [known_limitations.md](knowledge/known_limitations.md) for what IS automated vs. what requires an active agent turn or user approval.
