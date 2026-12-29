# Initial Skill Environment Audit Report

**Audit Date:** 2026-12-29  
**Host OS / Shell:** Windows (`Windows PowerShell 5.1.19041.6456`, ExecutionPolicy: `Undefined`)  
**Existing Skills Modified During Audit:** **0** (read-only audit per safety policy)  
**Discovery Roots Inspected:**
- Global user skills: `C:\Users\Madhu Sanjay\.gemini\config\skills\`
- Installed plugin skills: `C:\Users\Madhu Sanjay\.gemini\config\plugins\` (13 plugins)
- Built-in skills: `C:\Users\Madhu Sanjay\.gemini\antigravity\builtin\skills\`
- Built-in plugins: `C:\Users\Madhu Sanjay\.gemini\antigravity\builtin\plugins\` (`0` `SKILL.md` files)
- Global rules/hooks checked: `~/.gemini/config/rules/` (absent), `~/.gemini/config/hooks.json` (absent), `~/.gemini/config/GEMINI.md` / `AGENTS.md` (absent)
- Prior execution history: `C:\Users\Madhu Sanjay\.gemini\antigravity\brain\` (82 conversation folders; 81 prior transcripts scanned)

---

## 1. Executive Summary

| Metric | Value |
| :--- | ---: |
| **Total `SKILL.md` files discovered** | **134** |
| **Unique skill `name` values** | **124** |
| **Skills inspected (automated structural + metadata scan)** | **134 / 134** |
| **Skills deep-read in full (user + core platform docs)** | `educational-animation-skill`, `gemini-video-analysis`, `agy-customizations` (+ docs), `memory`, `plugin`, `workflow-skill-creator` (excerpt) |
| **User skills (`~/.gemini/config/skills/`)** | **2** |
| **Plugin skills (13 installed plugins)** | **111** |
| **Built-in skills (`builtin/skills/`)** | **21** |
| **Missing YAML frontmatter / `name` / `description`** | **0 / 0 / 0** |
| **Duplicate skill names** | **6 names (16 files, 10 extra copies)** |
| **Skills lacking error-handling/fallback keywords** | **46** (0 user, 39 plugin, 7 built-in) |
| **Skills lacking verification/test/check keywords** | **10** (0 user, 5 plugin, 5 built-in) |
| **Skills lacking reporting/changelog keywords** | **100** |
| **Skills declaring version metadata/keywords** | **33** (101 without) |
| **Oversized `SKILL.md` files (> 500 lines)** | **5** |
| **Broken relative refs in custom user skills** | **0** (`12/12` valid in `educational-animation-skill`; `3/3` valid in `gemini-video-analysis`) |
| **Prior conversations scanned** | **81** |
| **Prior conversations with >= 1 error marker** | **24 (29.6%)**, **61 total error-marker lines** |

*(Keyword checks are static heuristics to triage review candidates, not proofs of missing runtime behavior. Line counts reflect raw line splits in PowerShell.)*

---

## 2. Environment & Tooling Baseline

| Tool / Runtime | Status | Verified Path / Version |
| :--- | :--- | :--- |
| Windows PowerShell | AVAILABLE | `5.1.19041.6456` (ExecutionPolicy `Undefined`) |
| Node.js | INSTALLED, **NOT ON `PATH`** | `C:\Program Files\nodejs\node.exe` (`v26.15.1`) |
| npm | INSTALLED, **NOT ON `PATH`** | `C:\Program Files\nodejs\npm.cmd` |
| Python (`python`, `python3`, `py`) | **MISSING** | Windows Store App Execution Alias stub only (`AppData\Local\Microsoft\WindowsApps\python.exe`) |
| `uv`, `git`, `pwsh` | **MISSING** | Not found in `PATH` or checked standard directories |

**Plugin distribution (111 plugin skills across 13 installed plugins):**  
`android-cli-plugin: 3`, `chemistry: 14`, `chrome-devtools-plugin: 7`, `firebase: 13`, `flutter: 25`, `gdrive: 1`, `gemini-api: 6`, `genomics: 18`, `google-antigravity-sdk: 1`, `google_maps_platform: 1`, `modern-web-guidance-plugin: 2`, `science-overview: 1`, `scientific-literature: 19`.

**Note on plugin state:** All 13 installed plugins appear enabled/present in the current session, and zero plugin `hooks.json` or `AGENTS.md`/`GEMINI.md` files were found via the recursive scan (note: `firebase` supplies `rules/remote-env-auth.md`, which is loaded into `<user_rules>`).

---

## 3. Existing User Skills — Deep Audit

### 3.1 `educational-animation-skill` (`v2.0.0`)
- **Path:** `C:\Users\Madhu Sanjay\.gemini\config\skills\educational-animation-skill\SKILL.md` (17,262 bytes)
- **Structure:** `SKILL.md`, `references/` (7 files), `templates/` (4 files), `examples/` (2 files), `scripts/generate_voice_sync.py`.
- **Integrity:** All 12 internal path references valid; 0 broken Markdown links.
- **Strengths:** Explicit semantic version (`2.0.0`), strong progressive disclosure, enforceable design rules, 14-point QA gate, built-in Web Speech API fallback.
- **Weakness identified (IB-001, P1):** Step 7 instructs running `scripts/generate_voice_sync.py` (Python + `edge-tts`), with no explicit runtime pre-check command to detect Windows Store Python alias stubs before invoking `python`. Actual prior project `scratch/ipc-models-animation/` contains `index.html`, `style.css`, `script.js`, `narration.json`, and `scripts/generate_voice_sync.py` with no `audio/` directory, consistent with fallback usage.
- **Status:** Unmodified during audit; improvement queued in `knowledge/improvement_backlog.md` (`IB-001`).

### 3.2 `gemini-video-analysis` (unversioned)
- **Path:** `C:\Users\Madhu Sanjay\.gemini\config\skills\gemini-video-analysis\SKILL.md` (4,319 bytes)
- **Structure:** `SKILL.md`, `references/` (3 files). No `scripts/`, `templates/`, or `examples/`.
- **Integrity:** All 3 internal path references valid; 0 broken Markdown links.
- **Strengths:** Clear activation/non-activation scope, strong secret/token handling rules, explicit task lifecycle states, grounding rules.
- **Weaknesses identified vs. live app source (`scratch/gemini-autonomous-browser/src/api/http-server.ts` & `src/shared/errors.ts`) (IB-002, P1):**
  1. Missing `metadata.version` (no semantic version tracking).
  2. `references/api-integration.md` omits existing routes `GET /api/sessions` and `POST /api/sessions`.
  3. Omits supported query params `?state=` and `?limit=` on `GET /api/tasks`, and optional `sessionId` / `conversationId` fields on `POST /api/tasks/create`.
  4. `references/video-analysis-workflows.md` instructs launching with `npm.cmd start` without noting that `npm.cmd` is absent from default `PATH` (`C:\Program Files\nodejs\npm.cmd`).
  5. Covers only 4 failure cases (`UPLOAD_FAILED`, `PROCESSING_TIMEOUT`, `GENERATION_TIMEOUT`, health/401/auth) out of the 21 `ErrorCodes` defined in `src/shared/errors.ts` (missing e.g. `FORBIDDEN_ACTION`, `CDP_CONNECTION_FAILED`, `ELEMENT_NOT_FOUND`, `EMPTY_RESPONSE`, `INCOMPLETE_RESPONSE`, `FILE_TOO_LARGE`, `UNSUPPORTED_FILE_FORMAT`).
  6. No bundled health-check helper script (`scripts/`).
- **Status:** Unmodified during audit; improvement queued in `knowledge/improvement_backlog.md` (`IB-002`).

---

## 4. Duplicate & Overlapping Skills

| Skill Name | Count | Locations & SHA-256 Prefix (first 12 hex) | Assessment |
| :--- | ---: | :--- | :--- |
| `credentials` | 3 | `chemistry` `[60859C972AC5]`, `genomics` `[60859C972AC5]`, `scientific-literature` `[60859C972AC5]` | Byte-identical upstream shared helper |
| `uv` | 3 | `chemistry` `[27A793AEC96E]`, `genomics` `[27A793AEC96E]`, `scientific-literature` `[27A793AEC96E]` | Byte-identical upstream shared helper |
| `workflow-skill-creator` | 3 | `chemistry` `[2FD34C7F0FC8]`, `genomics` `[2FD34C7F0FC8]`, `scientific-literature` `[2FD34C7F0FC8]` | Byte-identical upstream shared skill |
| `literature-search-openalex` | 2 | `chemistry` `[A5F14431DA02]`, `scientific-literature` `[A5F14431DA02]` | Byte-identical upstream shared skill |
| `pubmed-database` | 2 | `chemistry` `[099F971D7F28]`, `scientific-literature` `[099F971D7F28]` | Byte-identical upstream shared skill |
| `swarm` | 3 | `builtin/native_swarm` `[7D958EC8AEA2]`, `builtin/native_swarm_coordination` `[6F9391FD6FBB]`, `builtin/native_swarm_sizing` `[EE665E3EEB4A]` | Distinct built-in variants sharing `name: swarm` |

**Action:** Do NOT delete or edit upstream plugin or built-in duplicates locally (updates overwrite local edits, and built-ins are platform-managed). Track under `IB-004`.

---

## 5. Historical Execution Record Findings (81 Prior Conversations)

Aggregate, privacy-preserving scan of `C:\Users\Madhu Sanjay\.gemini\antigravity\brain\*\ .system_generated\logs\transcript.jsonl` (excluding current conversation `dff1418c-b85b-4315-9d3a-da0879cb48d4`):

- **Conversations scanned:** 81 (100% readable)
- **Conversations with >= 1 error marker:** 24 (29.6%), **61 total error-marker lines**
  - `python_not_found` (`Python was not found`): **18 unique conversations (22.2%)** — #1 recurring failure!
  - `ps_syntax_or_param`: **4 lines (1 prior conversation)** + 1 live occurrence during this audit (`Get-ChildItem -maxdepth`)
  - `timeout`: **3 lines**
  - `cmd_not_found` (`node`/`npm` missing from `PATH`): **2 unique conversations**
  - `permission_or_auth`: **1 line**
  - `other_exec_error`: **33 lines** (includes `Error:: 9`, `not found: 2`, `Syntax: 2`, `EXITCODE: 1`, `uncategorized: 23`)
- **`USER_INPUT` steps scanned:** 43 total; **10 steps across 5 conversations** matched error/correction keywords (`error: 8`, `fix: 6`, `mistake: 4`, `wrong: 2`, `failed: 1`). *(Caveat: keyword scan includes normal requests mentioning bugs/errors; confirmed user-correction counts require manual review — see KL-005.)*
- **Most frequently referenced skills (`SKILL.md` path hits in transcripts):** `modern-web-guidance` (9), `educational-animation-skill` (4), `gemini-video-analysis` (3), `chrome-extensions` (1), `agy-customizations` (1).

---

## 6. Missing Capabilities & System Gaps

1. **No structured execution reporting system:** Prior to this task, no `reports/`, `knowledge/`, `backups/`, or `changelog/` store existed.
2. **No historical-lesson lookup mechanism:** No tool searched past errors/lessons before executing tasks.
3. **No skill backup, semantic-version, or rollback harness:** User skills had no pre-edit snapshot or SHA-256 integrity manifest (and `git` is unavailable).
4. **No automated skill validator/test runner:** No local script checked frontmatter, broken references, secret leakage, line budgets, or regression fixtures.
5. **No lifecycle hook capture:** `~/.gemini/config/hooks.json` did not exist to remind new sessions or capture failed `run_command` tool calls.
6. **Oversized `SKILL.md` files (> 500 lines, upstream):** `gemini-api-dev` (799L / 47.5 KB), `automation` (590L / 32.8 KB), `firestore-rules-creation` (589L / 28.0 KB), `chrome-extensions` (531L / 26.5 KB), `dart-migrate-to-checks-package` (529L / 19.3 KB).

---

## 7. Prioritized Recommendations & Implementation Strategy

1. **Build `self-improving-skill-architect` as a global reusable skill** at `~/.gemini/config/skills/self-improving-skill-architect/` (zero Python dependency; native Windows PowerShell 5.1 scripts).
2. **Establish persistent global store** at `~/.gemini/config/self-improving-system/` covering reports, knowledge, SHA-256 backups, and changelog.
3. **Wire lightweight Antigravity lifecycle hooks** in `~/.gemini/config/hooks.json`:
   - `SessionStart`: inject one compact pointer to consult `knowledge/` and `Search-SkillMemory.ps1`.
   - `PostToolUse` (`matcher: "run_command"`): log shell failures (secret-redacted) to `reports/auto_captured_failures.jsonl`.
4. **Test the full controlled modification + rollback loop** inside an isolated scratch sandbox without touching existing user or plugin skills.
5. **Keep `IB-001` (`educational-animation-skill`) and `IB-002` (`gemini-video-analysis`) queued in `knowledge/improvement_backlog.md`** for explicit user approval before modifying existing production skills.

---

## 8. Appendix: Complete Discovered Skill Matrix (134 `SKILL.md` Files)

*(Columns: `Err` = error-handling/fallback keyword, `Ver` = verification/test/check keyword, `Rep` = reporting/changelog keyword, `SemVer` = version metadata/keyword.)*

| Kind | Plugin | Dir | Name | Lines | Bytes | Err | Ver | Rep | SemVer | Deps |
| :--- | :--- | :--- | :--- | ---: | ---: | :---: | :---: | :---: | :---: | :--- |
| builtin_skill | - | `agy-customizations` | `agy-customizations` | 110 | 5598 | N | N | N | Y | mcp |
| builtin_skill | - | `antigravity_guide` | `antigravity-guide` | 161 | 8863 | Y | Y | Y | Y | python, android, mcp, browser |
| builtin_skill | - | `automation` | `automation` | 590 | 32835 | Y | Y | Y | N | node, curl, mcp, powershell, bash, jq |
| builtin_skill | - | `conversations` | `conversations` | 195 | 7559 | Y | Y | N | Y | curl, bash |
| builtin_skill | - | `document_deliverables` | `document_deliverables` | 14 | 575 | N | Y | N | N | - |
| builtin_skill | - | `generative_ui` | `generative_ui` | 156 | 7999 | Y | N | N | N | python, chrome |
| builtin_skill | - | `mcp-app-development` | `mcp-app-development` | 296 | 15120 | Y | Y | N | Y | python, curl, mcp, browser, bash |
| builtin_skill | - | `memory` | `memory` | 13 | 427 | N | N | N | N | - |
| builtin_skill | - | `migrate-agent-settings` | `migrate-agent-settings` | 198 | 10447 | N | Y | Y | Y | mcp, browser, bash |
| builtin_skill | - | `migrate-workflows` | `migrate-workflows` | 133 | 6039 | N | Y | N | N | - |
| builtin_skill | - | `permissioned-github` | `permissioned-github` | 188 | 8293 | Y | N | Y | N | curl |
| builtin_skill | - | `plugin` | `plugin` | 392 | 22372 | Y | Y | N | Y | curl, mcp, powershell, bash, jq |
| builtin_skill | - | `run-workflow` | `run-workflow` | 259 | 14140 | Y | Y | N | N | python |
| builtin_skill | - | `native_swarm_coordination` | `swarm` | 381 | 21145 | Y | Y | Y | N | - |
| builtin_skill | - | `native_swarm` | `swarm` | 378 | 20946 | Y | Y | Y | N | - |
| builtin_skill | - | `native_swarm_sizing` | `swarm` | 382 | 21405 | Y | Y | Y | N | mcp |
| builtin_skill | - | `swarm_monitor` | `swarm_monitor` | 118 | 5897 | Y | Y | N | N | - |
| builtin_skill | - | `swarm_narrator` | `swarm_narrator` | 230 | 11674 | Y | Y | Y | Y | - |
| builtin_skill | - | `swarm_pane` | `swarm_pane` | 53 | 2066 | N | Y | N | N | - |
| builtin_skill | - | `theme` | `theme` | 152 | 7489 | Y | Y | N | N | browser |
| builtin_skill | - | `ui-plugin-navigation` | `ui-plugin-navigation` | 86 | 3753 | N | N | N | N | - |
| plugin_skill | android-cli-plugin | `skills` | `android-cli` | 496 | 24922 | Y | Y | N | Y | curl, android, adb, bash |
| plugin_skill | android-cli-plugin | `device-hub` | `android-device-hub` | 130 | 7818 | Y | Y | N | N | curl, android, adb, browser, bash |
| plugin_skill | android-cli-plugin | `compose-preview` | `compose-preview` | 167 | 12970 | Y | Y | Y | N | curl, android, browser, bash |
| plugin_skill | chemistry | `chembl_database` | `chembl-database` | 181 | 8748 | N | Y | N | Y | python, uv, rdkit, curl, bash, jq |
| plugin_skill | chemistry | `cheminformatics_cofolding` | `cheminformatics-cofolding` | 146 | 8187 | N | Y | Y | N | python, uv, rdkit |
| plugin_skill | chemistry | `cheminformatics_core` | `cheminformatics-core` | 236 | 13723 | Y | Y | Y | N | uv, rdkit |
| plugin_skill | chemistry | `cheminformatics_doc2mol` | `cheminformatics-doc2mol` | 187 | 10622 | N | Y | N | N | uv, rdkit |
| plugin_skill | chemistry | `cheminformatics_ml` | `cheminformatics-ml` | 239 | 16790 | N | Y | N | N | python, uv, rdkit |
| plugin_skill | chemistry | `cheminformatics_physics` | `cheminformatics-physics` | 147 | 8406 | N | Y | N | N | uv, rdkit |
| plugin_skill | chemistry | `cheminformatics_reactions` | `cheminformatics-reactions` | 237 | 12870 | Y | Y | Y | N | python, uv, rdkit, bash |
| plugin_skill | chemistry | `credentials` | `credentials` | 117 | 5112 | Y | Y | N | N | powershell, bash |
| plugin_skill | chemistry | `literature_search_openalex` | `literature-search-openalex` | 184 | 8544 | Y | Y | Y | N | uv, curl, bash, jq |
| plugin_skill | chemistry | `pubchem_database` | `pubchem-database` | 114 | 6028 | Y | Y | N | N | python, uv, curl, bash, jq |
| plugin_skill | chemistry | `pubmed_database` | `pubmed-database` | 131 | 6989 | Y | Y | Y | N | python, uv, curl, bash, jq |
| plugin_skill | chemistry | `rdkit_general` | `rdkit-general` | 233 | 13475 | Y | Y | Y | Y | python, uv, rdkit, bash |
| plugin_skill | chemistry | `uv` | `uv` | 52 | 1712 | N | Y | N | Y | python, uv, curl, powershell |
| plugin_skill | chemistry | `workflow_skill_creator` | `workflow-skill-creator` | 291 | 12420 | Y | Y | N | N | python, uv |
| plugin_skill | chrome-devtools-plugin | `a11y-debugging` | `a11y-debugging` | 87 | 6042 | Y | Y | Y | Y | node, chrome, mcp, browser, bash, jq |
| plugin_skill | chrome-devtools-plugin | `chrome-devtools` | `chrome-devtools` | 77 | 4709 | Y | Y | N | N | chrome, mcp, browser |
| plugin_skill | chrome-devtools-plugin | `cookie-debugging` | `cookie-debugging` | 153 | 10426 | Y | Y | Y | N | node, chrome, mcp, browser, bash |
| plugin_skill | chrome-devtools-plugin | `debug-optimize-lcp` | `debug-optimize-lcp` | 122 | 6608 | N | Y | N | N | chrome, mcp, browser |
| plugin_skill | chrome-devtools-plugin | `inspect-in-devtools` | `inspect-in-devtools` | 188 | 9736 | Y | Y | Y | Y | node, chrome, mcp, browser |
| plugin_skill | chrome-devtools-plugin | `memory-leak-debugging` | `memory-leak-debugging` | 59 | 4348 | N | Y | N | N | node, chrome, mcp, browser |
| plugin_skill | chrome-devtools-plugin | `troubleshooting` | `troubleshooting` | 99 | 6876 | Y | Y | N | Y | node, chrome, mcp, browser |
| plugin_skill | firebase | `extension_to_functions_codebase` | `extension-to-functions-codebase` | 130 | 4531 | N | Y | N | N | node, npm, firebase |
| plugin_skill | firebase | `firebase_ai_logic_basics` | `firebase-ai-logic-basics` | 205 | 8405 | N | Y | N | Y | node, npm, firebase, dart, flutter, android, chrome, browser |
| plugin_skill | firebase | `firebase_app_hosting_basics` | `firebase-app-hosting-basics` | 78 | 2679 | N | Y | N | N | firebase |
| plugin_skill | firebase | `firebase_auth_basics` | `firebase-auth-basics` | 126 | 4334 | N | Y | N | N | firebase, flutter, android, bash |
| plugin_skill | firebase | `firebase_basics` | `firebase-basics` | 149 | 7249 | Y | Y | N | Y | firebase, android, mcp, browser, bash |
| plugin_skill | firebase | `firebase_crashlytics` | `firebase-crashlytics` | 45 | 1733 | N | N | Y | N | firebase, android, mcp |
| plugin_skill | firebase | `firebase_data_connect_basics` | `firebase-data-connect` | 195 | 9504 | N | Y | N | N | node, firebase, dart, flutter, android, bash |
| plugin_skill | firebase | `firebase_firestore` | `firebase-firestore` | 99 | 4745 | N | N | N | N | python, firebase, flutter, android, bash |
| plugin_skill | firebase | `firebase_hosting_basics` | `firebase-hosting-basics` | 68 | 2396 | N | Y | N | N | firebase, bash |
| plugin_skill | firebase | `firebase_remote_config_basics` | `firebase-remote-config-basics` | 124 | 4872 | Y | Y | N | Y | npm, firebase, android, bash |
| plugin_skill | firebase | `firebase_security_rules_auditor` | `firebase-security-rules-auditor` | 85 | 3890 | N | Y | N | N | firebase |
| plugin_skill | firebase | `firestore_rules_creation` | `firestore-rules-creation` | 589 | 28039 | Y | Y | N | N | firebase |
| plugin_skill | firebase | `xcode_project_setup` | `xcode-project-setup` | 143 | 6114 | Y | Y | N | Y | node, firebase, bash |
| plugin_skill | flutter | `dart-add-unit-test` | `dart-add-unit-test` | 123 | 4709 | Y | Y | N | N | dart, flutter |
| plugin_skill | flutter | `dart-build-cli-app` | `dart-build-cli-app` | 250 | 13828 | Y | Y | N | Y | dart, flutter |
| plugin_skill | flutter | `dart-collect-coverage` | `dart-collect-coverage` | 142 | 4893 | N | Y | Y | N | dart, flutter, bash |
| plugin_skill | flutter | `dart-fix-runtime-errors` | `dart-fix-runtime-errors` | 167 | 6257 | Y | Y | N | N | dart, bash |
| plugin_skill | flutter | `dart-generate-test-mocks` | `dart-generate-test-mocks` | 156 | 6339 | Y | Y | N | N | dart |
| plugin_skill | flutter | `dart-migrate-to-checks-package` | `dart-migrate-to-checks-package` | 529 | 19324 | Y | Y | N | N | dart, bash |
| plugin_skill | flutter | `dart-resolve-package-conflicts` | `dart-resolve-package-conflicts` | 117 | 5267 | Y | Y | N | Y | dart, bash |
| plugin_skill | flutter | `dart-run-static-analysis` | `dart-run-static-analysis` | 105 | 5033 | Y | Y | N | N | node, dart, flutter, mcp |
| plugin_skill | flutter | `dart-setup-ffi-assets` | `dart-setup-ffi-assets` | 420 | 18899 | Y | Y | N | Y | dart, flutter, bash |
| plugin_skill | flutter | `dart-use-doc-examples` | `dart-use-doc-examples` | 97 | 5344 | Y | Y | N | N | dart |
| plugin_skill | flutter | `dart-use-ffigen` | `dart-use-ffigen` | 219 | 11636 | N | Y | Y | Y | dart, mcp, bash |
| plugin_skill | flutter | `dart-use-path-package` | `dart-use-path-package` | 208 | 11279 | Y | Y | N | N | dart |
| plugin_skill | flutter | `dart-use-pattern-matching` | `dart-use-pattern-matching` | 273 | 13732 | Y | Y | N | N | node, dart |
| plugin_skill | flutter | `dart-use-primary-constructors` | `dart-use-primary-constructors` | 263 | 11362 | Y | N | N | Y | dart |
| plugin_skill | flutter | `dart-write-documentation` | `dart-write-documentation` | 137 | 6727 | N | Y | N | N | dart |
| plugin_skill | flutter | `flutter-add-integration-test` | `flutter-add-integration-test` | 164 | 7341 | Y | Y | N | N | firebase, dart, flutter, android, chrome, mcp, bash |
| plugin_skill | flutter | `flutter-add-widget-preview` | `flutter-add-widget-preview` | 193 | 8008 | N | N | N | N | dart, flutter, android, chrome |
| plugin_skill | flutter | `flutter-add-widget-test` | `flutter-add-widget-test` | 155 | 6395 | Y | Y | N | N | dart, flutter |
| plugin_skill | flutter | `flutter-apply-architecture-best-practices` | `flutter-apply-architecture-best-practices` | 163 | 6351 | Y | Y | N | N | dart, flutter |
| plugin_skill | flutter | `flutter-build-responsive-layout` | `flutter-build-responsive-layout` | 140 | 6819 | Y | Y | N | N | dart, flutter, android |
| plugin_skill | flutter | `flutter-fix-layout-issues` | `flutter-fix-layout-issues` | 131 | 5326 | Y | Y | N | N | dart, flutter, mcp |
| plugin_skill | flutter | `flutter-implement-json-serialization` | `flutter-implement-json-serialization` | 154 | 5650 | Y | Y | N | N | dart, flutter |
| plugin_skill | flutter | `flutter-setup-declarative-routing` | `flutter-setup-declarative-routing` | 256 | 8243 | N | Y | N | N | dart, flutter, android, adb, browser, bash |
| plugin_skill | flutter | `flutter-setup-localization` | `flutter-setup-localization` | 211 | 6724 | N | Y | N | N | dart, flutter, bash |
| plugin_skill | flutter | `flutter-use-http-package` | `flutter-use-http-package` | 175 | 6463 | Y | Y | N | N | dart, flutter, android, bash |
| plugin_skill | gdrive | `gdrive` | `gdrive` | 252 | 12062 | Y | Y | Y | Y | curl, browser, powershell, bash |
| plugin_skill | gemini-api | `gemini-api-cli` | `gemini-api-cli` | 176 | 19329 | Y | Y | Y | Y | python, node, curl, mcp, bash, jq |
| plugin_skill | gemini-api | `gemini-api-dev` | `gemini-api-dev` | 799 | 47533 | Y | Y | N | N | python, node, npm, mcp, bash |
| plugin_skill | gemini-api | `gemini-embeddings-rag` | `gemini-embeddings-rag` | 108 | 7159 | Y | Y | N | N | python, mcp |
| plugin_skill | gemini-api | `gemini-live-api-dev` | `gemini-live-api-dev` | 486 | 42893 | Y | Y | N | N | python, node, npm, firebase, mcp, browser |
| plugin_skill | gemini-api | `gemini-omni-flash-api` | `gemini-omni-flash-api` | 413 | 25854 | Y | Y | Y | N | python, ffmpeg, bash |
| plugin_skill | gemini-api | `genie-4-live-world` | `genie-4-live-world` | 441 | 21868 | Y | Y | N | N | python, node, npm, mcp, browser |
| plugin_skill | genomics | `alphagenome_atlas_website_links` | `alphagenome-atlas-website-links` | 285 | 13282 | Y | Y | N | N | uv, bash |
| plugin_skill | genomics | `alphagenome_model` | `alphagenome-model` | 214 | 11955 | N | Y | Y | N | python, uv, bash |
| plugin_skill | genomics | `alphagenome_variant_impact_score` | `alphagenome-variant-impact-score` | 379 | 17827 | N | Y | N | N | python, uv, bash |
| plugin_skill | genomics | `clinvar_database` | `clinvar-database` | 374 | 15773 | Y | Y | N | N | python, uv, bash, jq |
| plugin_skill | genomics | `credentials` | `credentials` | 117 | 5112 | Y | Y | N | N | powershell, bash |
| plugin_skill | genomics | `dbsnp_database` | `dbsnp-database` | 353 | 13651 | Y | Y | N | N | uv, curl, bash |
| plugin_skill | genomics | `embl_ebi_ols` | `embl-ebi-ols` | 285 | 11493 | N | Y | N | N | python, uv, curl, bash |
| plugin_skill | genomics | `encode_ccres_database` | `encode-ccres-database` | 202 | 6877 | Y | Y | N | N | python, uv, bash, jq |
| plugin_skill | genomics | `ensembl_database` | `ensembl-database` | 210 | 9280 | Y | Y | N | N | python, uv, bash, jq |
| plugin_skill | genomics | `gnomad_database` | `gnomad-database` | 76 | 3128 | N | Y | N | N | uv, bash |
| plugin_skill | genomics | `gtex_database` | `gtex-database` | 206 | 7933 | Y | Y | Y | Y | uv, bash |
| plugin_skill | genomics | `jaspar_database` | `jaspar-database` | 128 | 4495 | N | Y | N | N | python, uv, bash |
| plugin_skill | genomics | `opentargets_database` | `opentargets-database` | 205 | 9563 | Y | Y | N | N | python, uv, curl, bash, jq |
| plugin_skill | genomics | `quickgo_database` | `quickgo-database` | 127 | 5689 | N | Y | N | N | python, uv, browser, bash, jq |
| plugin_skill | genomics | `ucsc_conservation_and_tfbs` | `ucsc-conservation-and-tfbs` | 187 | 7744 | Y | Y | N | N | uv, browser, bash, jq |
| plugin_skill | genomics | `unibind_database` | `unibind-database` | 143 | 5341 | N | Y | N | N | uv, bash, jq |
| plugin_skill | genomics | `uv` | `uv` | 52 | 1712 | N | Y | N | Y | python, uv, curl, powershell |
| plugin_skill | genomics | `workflow_skill_creator` | `workflow-skill-creator` | 291 | 12420 | Y | Y | N | N | python, uv |
| plugin_skill | google_maps_platform | `skills` | `google-maps-platform` | 455 | 25743 | Y | Y | N | Y | python, curl, android, mcp, bash |
| plugin_skill | google-antigravity-sdk | `google-antigravity-sdk` | `google-antigravity-sdk` | 144 | 8288 | Y | Y | N | N | python, mcp |
| plugin_skill | modern-web-guidance-plugin | `chrome-extensions` | `chrome-extensions` | 531 | 26456 | Y | Y | N | Y | chrome, browser |
| plugin_skill | modern-web-guidance-plugin | `modern-web-guidance` | `modern-web-guidance` | 84 | 8920 | Y | Y | Y | N | python, npm, browser |
| plugin_skill | science-overview | `science_overview` | `science-overview` | 49 | 2047 | N | Y | N | N | rdkit |
| plugin_skill | scientific-literature | `citation_checker` | `citation-checker` | 307 | 16932 | Y | Y | Y | Y | python, uv, curl, powershell, bash |
| plugin_skill | scientific-literature | `citation_check_viewer` | `citation-check-viewer` | 209 | 9217 | N | Y | N | N | node, uv, mcp, bash |
| plugin_skill | scientific-literature | `clinical_trials_database` | `clinical-trials-database` | 381 | 12738 | N | Y | N | N | uv, bash |
| plugin_skill | scientific-literature | `credentials` | `credentials` | 117 | 5112 | Y | Y | N | N | powershell, bash |
| plugin_skill | scientific-literature | `curated_dataset_viewer` | `curated-dataset-viewer` | 266 | 15700 | Y | Y | N | N | mcp, browser |
| plugin_skill | scientific-literature | `dataset_curator` | `dataset-curator` | 455 | 27057 | Y | Y | Y | N | python, uv, bash |
| plugin_skill | scientific-literature | `literature_search_arxiv` | `literature-search-arxiv` | 124 | 4709 | N | Y | N | N | python, uv, curl, bash |
| plugin_skill | scientific-literature | `literature_search_biorxiv` | `literature-search-biorxiv` | 172 | 7766 | Y | Y | N | N | python, uv, curl, bash |
| plugin_skill | scientific-literature | `literature_search_europepmc` | `literature-search-europepmc` | 232 | 8387 | Y | Y | N | N | python, uv, bash, jq |
| plugin_skill | scientific-literature | `literature_search_openalex` | `literature-search-openalex` | 184 | 8544 | Y | Y | Y | N | uv, curl, bash, jq |
| plugin_skill | scientific-literature | `map_ncbi_taxonomy` | `map-ncbi-taxonomy` | 45 | 1896 | N | Y | N | N | uv, curl |
| plugin_skill | scientific-literature | `map_uberon` | `map-uberon` | 49 | 2137 | N | Y | N | N | uv, curl |
| plugin_skill | scientific-literature | `openfda_database` | `openfda-database` | 249 | 9947 | Y | Y | N | N | uv, bash, jq |
| plugin_skill | scientific-literature | `paper_finder` | `paper-finder` | 152 | 8461 | Y | Y | Y | N | uv, bash |
| plugin_skill | scientific-literature | `paper_processing` | `paper-processing` | 145 | 6471 | N | N | N | N | python, uv, bash, jq |
| plugin_skill | scientific-literature | `predictingthepast` | `predictingthepast` | 346 | 14713 | Y | Y | Y | Y | python, uv, browser, powershell, bash |
| plugin_skill | scientific-literature | `pubmed_database` | `pubmed-database` | 131 | 6989 | Y | Y | Y | N | python, uv, curl, bash, jq |
| plugin_skill | scientific-literature | `uv` | `uv` | 52 | 1712 | N | Y | N | Y | python, uv, curl, powershell |
| plugin_skill | scientific-literature | `workflow_skill_creator` | `workflow-skill-creator` | 291 | 12420 | Y | Y | N | N | python, uv |
| user_skill | - | `educational-animation-skill` | `educational-animation-skill` | 137 | 17262 | Y | Y | N | Y | python, node, edge-tts, kokoro, browser |
| user_skill | - | `gemini-video-analysis` | `gemini-video-analysis` | 58 | 4319 | Y | Y | Y | N | node, browser, powershell |
