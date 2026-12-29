# System Regression Report: REG-002 (Phase 3 Verification)

**Date:** 2026-12-29  
**Scope:** All 3 user skills, all 3 SHA-256 backup snapshots, all 8 user `.ps1` scripts, full 135-skill audit, memory retrieval, and empirical lifecycle-hook activation check.

| Check | Target | Result | Evidence |
| :--- | :--- | :---: | :--- |
| Backup integrity | `self-improving-skill-architect / 1.0.0_20261229_131610_076` | **PASS** | `ok=True files=14 errors=0` |
| Backup integrity | `gemini-video-analysis / 0.0.0-unversioned_20261229_131839_375` | **PASS** | `ok=True files=4 errors=0` |
| Backup integrity | `educational-animation-skill / 2.0.0_20261229_132003_389` | **PASS** | `ok=True files=15 errors=0` |
| Skill validation | `self-improving-skill-architect` (`v1.0.0`) | **PASS** | `overall=PASS fails=0 warns=0` |
| Skill validation | `gemini-video-analysis` (`v1.1.0`) | **PASS** | `overall=PASS fails=0 warns=0` |
| Skill validation | `educational-animation-skill` (`v2.1.0`) | **PASS** | `overall=PASS fails=0 warns=0` |
| Full environment audit | `latest_skill_audit.md` | **PASS** | `total=135, unique=125, dupes=6` |
| PS 5.1 pure-ASCII & no-BOM | All 8 user `.ps1` scripts | **PASS** | `nonAscii=0 hasBom=False` for all 8/8 |
| Memory retrieval | `Search-SkillMemory.ps1` (`RE-003`, `RE-001`) | **PASS** | `RE-003`: 6 matches; `RE-001`: 5 matches (12 files scanned) |
| Live hook activation check | `reports/auto_captured_failures.jsonl` | **NOT ACTIVE IN SESSION (`UNVERIFIED`)** | File absent despite real Phase 2 `run_command` exit-`1` failures |
