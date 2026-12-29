# System Regression Report: REG-001

**Date:** 2026-12-29  
**Scope:** Existing user skills, built-in/plugin protection, and rollback loop after installing `self-improving-skill-architect` v1.0.0.

| Check | Target | Result | Evidence |
| :--- | :--- | :---: | :--- |
| Existing skill integrity & timestamps | `educational-animation-skill` | **PASS (Unmodified)** | `LastWriteTime`: `28-12-2026 07:08:03`; `Test-Skill`: `PASS`, `ver=2.0.0`, `warns=0` |
| Existing skill integrity & timestamps | `gemini-video-analysis` | **PASS (Unmodified)** | `LastWriteTime`: `29-12-2026 13:01:35`; `Test-Skill`: `PASS`, `ver=unversioned`, `warns=1` |
| Global skill count delta | All discovery roots | **PASS (+1 only)** | Before: `134` (`124` unique); After: `135` (`125` unique) |
| Controlled modification + rollback | Disposable sandbox `demo-skill` | **PASS** | Backup → broken edit (`fails=2`) → Restore (`integrityVerified=true`) → `PASS` |
| Read-only root guards | `builtin/skills`, `config/plugins` | **PASS** | Both refused with exit code `1` |
