# Error Detection, Classification & Root Cause Analysis

## 1. Error Categories (11 Types)

| Category | Description | Example |
| :--- | :--- | :--- |
| **Understanding Error** | Misunderstanding the user's requirements or objective | Building a summary when asked to implement code |
| **Planning Error** | Choosing an unsuitable skill or approach | Selecting an API skill when a local offline app was required |
| **Execution Error** | Incorrectly performing an operation | Using `-maxdepth` in Windows PowerShell 5.1 |
| **Tool Error** | Incorrect tool selection or usage | Running `python` without checking for Windows Store alias stub |
| **Technical Error** | Programming, configuration, or system failure | Invalid JSON output, missing dependency, syntax error |
| **Verification Error** | Failing to detect an incorrect result | Trusting `0` regex hits without inspecting log schema |
| **Knowledge Error** | Using outdated or incorrect information | Calling removed endpoints or stale `PATH` assumptions |
| **Workflow Error** | Missing or inefficient steps | Editing a skill before creating a backup |
| **Memory Error** | Failing to reuse relevant previous learning | Repeating an error already recorded in `recurring_errors.md` |
| **Communication Error** | Unclear, incomplete, or misleading output | Claiming a test passed without executing it |
| **Safety Error** | Violating safety, privacy, or change-control constraints | Logging tokens, modifying built-ins, deleting skills unasked |

## 2. Severity Levels

- **Critical:** Serious damage, data loss, security/secret exposure, or major unrecoverable failure.
- **High:** Result is substantially incorrect, misleading, or unusable; blocks core task completion.
- **Medium:** Incomplete result, significant inefficiency, avoidable retry loops, or schema drift.
- **Low:** Minor quality, formatting, or presentation issue.

## 3. Five Whys RCA Protocol

For every `Medium`, `High`, or `Critical` failure (and any recurring `Low` failure):

1. What exactly happened?
2. What was expected to happen?
3. What actually happened (exact output/code, redacted of secrets)?
4. At which stage did it originate? (Understanding / Planning / Execution / Verification / Learning)
5. Why did it occur? (Ask "Why?" up to 5 times until reaching an actionable systemic cause.)
6. Was it caused by incorrect instruction, missing knowledge, bad assumption, unsuitable tool, or inadequate verification?
7. Has a similar mistake occurred before? (Check `knowledge/recurring_errors.md`.)
8. What change prevents recurrence?
9. How will that change be tested?

Always separate:
- **Root Cause:** The underlying systemic defect that, once fixed, prevents recurrence.
- **Contributing Factors:** Environmental/contextual amplifiers.
- **Symptoms:** The observable failure message or wrong output.
- **Consequence:** Impact on the user, time, accuracy, or downstream steps.

Never automatically blame external tools when the real cause is an unverified agent assumption.

## 4. Recurrence Escalation Rules

- **First occurrence:** Record `error_NNN.md` if meaningful; add lesson to `lessons_learned.md` if reusable.
- **Second occurrence (`count >= 2`):** Add or update entry in `recurring_errors.md` and promote to `improvement_backlog.md` (`P1`/`P2`).
- **Recurrence after a recorded fix:**
  1. Investigate why the prior fix failed (incomplete, skill not loaded, conflicting instructions, missing hook/check).
  2. Strengthen the prevention gate (add automated validation or explicit pre-check).
  3. Re-test the original failing scenario.
- **Fifth occurrence (`count >= 5`):** Mandatory root-cause review before proceeding with related edits.
