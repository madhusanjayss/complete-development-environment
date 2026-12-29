# Standard Templates & Testing Specification

## 1. Execution Report Fields (`reports/executions/execution_NNN.md`)

Required sections: Header metadata (`Execution ID`, `Date`, `Task`, `Selected Skill`, `Skill Version`, `Execution Status`: `SUCCESS` / `PARTIAL` / `FAILED`), `1. Objective`, `2. Execution Summary`, `3. Results`, `4. Problems Identified`, `5. Root Cause Analysis`, `6. Lessons Learned`, `7. Skill Improvement Decision` (Option A / B / C + rationale), `8. Testing and Verification`, `9. Future Prevention`, `10. Final Status`.

Use `scripts/New-ExecutionReport.ps1 -Kind execution ...` to scaffold from `../templates/execution_report.md`.

## 2. Mandatory 8 Test Categories

Every meaningful skill modification must evaluate all 8 categories in `reports/tests/skill_test_reports/<skill_name>_test_report.md`:

| # | Category | What to Verify |
| :---: | :--- | :--- |
| 1 | Original failure reproduction test | Re-runs the exact condition that failed previously; confirms it now passes or fails gracefully |
| 2 | Correct execution test | Standard happy-path invocation completes accurately |
| 3 | Edge-case test | Empty inputs, spaces in paths, large files, missing optional sections, boundary values |
| 4 | Invalid-input test | Malformed JSON/args, nonexistent paths, invalid action names rejected cleanly |
| 5 | Tool-failure test | Missing runtime/command, unavailable service, permission failure handled without fabricating success |
| 6 | Regression test | Existing capabilities unaffected (e.g., all links intact, prior features still pass) |
| 7 | Compatibility test | Works in target shell (`Windows PowerShell 5.1`), Antigravity discovery format, UTF-8 without BOM |
| 8 | User-requirement compliance test | Satisfies every constraint and safety rule requested by the user |

Rules:
- Never mark a test `PASS` unless it was actually executed and its output inspected.
- Mark unexecutable tests `UNVERIFIED` with exact reason and follow-up trigger.

## 3. Semantic Versioning (`MAJOR.MINOR.PATCH`)

- **MAJOR (`X.0.0`):** Breaking workflow redesign, changed contract/IO, or architectural overhaul.
- **MINOR (`x.Y.0`):** New capability, helper script, test harness, or workflow stage.
- **PATCH (`x.y.Z`):** Clarification, bug fix, path correction, runtime pre-check, or doc sync.

Every modification must update `metadata.version` in `SKILL.md` and append an entry in `changelog/skill_changes.md` with: previous behavior, new behavior, reason, linked execution report, test report path, backup snapshot, and adoption date.

## 4. Lesson Is Learned Only When Applied

Writing an error report is NOT completion. A mistake counts as learned only when:
1. The corrective rule/script is integrated into the relevant skill or `knowledge/` file.
2. `Search-SkillMemory.ps1` retrieves it on matching keywords.
3. The updated workflow passes verification/testing.
