# Error Report: ERR-004

**Error ID:** ERR-004  
**Date Recorded:** 2026-12-29  
**Related Execution:** `EXEC-001`  
**Category:** Technical Error / Execution Error  
**Severity:** Medium  
**Recurrence Count:** 1 (caught immediately during first test run and fixed before adoption)  
**Origin Stage:** Execution / Verification  
**Status:** FIXED & VERIFIED

## 1. What Happened
1. During the first execution of `run_sis_tests.ps1`, `Test-Skill.ps1` failed with:
   `System.ArgumentException: Argument types do not match at System.Linq.Expressions.Expression.Condition(...)` at line 229 (`checks = @($checks)`).
2. Additionally, static review prior to test pass noted that `Test-Skill.ps1`'s safety-directive regex would flag negated rules (`Never fabricate test results`) unless negated lines were skipped, and `Backup-Skill.ps1` did not guard `Copy-Item` on empty skill directories.
3. Also, invoking a `.ps1` script without `-ExecutionPolicy Bypass` threw `PSSecurityException` (confirming `KL-002`).

## 2. Expected vs. Actual
- **Expected:** `Test-Skill.ps1` returns valid JSON and passes all checks on `self-improving-skill-architect`.
- **Actual:** Windows PowerShell 5.1 DLR `PSToObjectArrayBinder` threw `ArgumentException` when wrapping a `System.Collections.Generic.List[object]` directly with `@($list)`.

## 3. Root Cause Analysis
- **Root Cause:** PowerShell 5.1 DLR array-expression bug with typed generic `List<T>` inside `@(...)` expressions under `ConvertTo-Json` / PSCustomObject construction.
- **Contributing Factors:** Testing exclusively on mental review instead of executing under PS 5.1; `run_sis_tests.ps1` initially used `$ErrorActionPreference = 'Stop'` which promoted native stderr into terminating exceptions before `$LASTEXITCODE` checks.
- **Symptom:** `Argument types do not match`.
- **Consequence:** Test run #1 exited with code 1.

## 4. Prevention & Test
- **Fix Applied:** Replaced `@($list)` with `$list.ToArray()` across `Test-Skill.ps1`, `Backup-Skill.ps1`, `New-SkillAudit.ps1`, and `Search-SkillMemory.ps1`; added negation check to `Test-Skill.ps1` safety scanner; added empty-directory guard in `Backup-Skill.ps1`; updated `run_sis_tests.ps1` to use `$ErrorActionPreference = 'Continue'` for intentional failure assertions.
- **Verification:** Re-ran `run_sis_tests.ps1` -> **22 / 22 PASS, 0 FAIL**.
- **Reusable Lesson:** Logged as `LL-006` in `knowledge/lessons_learned.md`.
