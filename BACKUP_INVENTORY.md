# Backup Inventory

Complete audit of discovered resources on the source Windows machine (`USERPROFILE = C:\Users\Madhu Sanjay`), classified by ownership, restoration priority, sensitivity, and backup status.

> **Audit Date:** 2026-12-29
> **Staging Repository:** `C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\complete-development-environment`
> **Remote GitHub Sync Status:** Pending (`git`/`gh` not installed and GitHub auth not configured on source host — see [RESTORATION_STATUS.md](RESTORATION_STATUS.md)).

Status legend:
- `STAGED_VERIFIED` — Copied into local staging repository and verified (integrity + secret scan). Not yet pushed to GitHub.
- `MANIFEST_ONLY` — Upstream/third-party package; metadata recorded so it can be reinstalled cleanly.
- `EXCLUDED_SENSITIVE` — Intentionally excluded due to secrets, cookies, credentials, or device keys.
- `EXCLUDED_REPRODUCIBLE` — Build cache, `node_modules`, installer, or regenerable output.
- `EXCLUDED_LARGE_MEDIA` — Large binary/media asset (> 1–135 MB) excluded from Git; documented for optional separate backup.
- `EXCLUDED_DUPLICATE` — Byte-for-byte duplicate of another backed-up file.
- `EXCLUDED_PERSONAL` — Non-dev personal files outside backup scope.

---

## 1. Custom AI Agent Skills (`skills/custom/`)

| Resource Name | Type | Original Absolute Path | Purpose | Dependencies | Ownership | Required | Sensitive | Files / Size | Status |
|---|---|---|---|---|---|---|---|---|---|
| `documentary-storytelling` | Skill (v1.0.0) | `C:\Users\Madhu Sanjay\.gemini\config\skills\documentary-storytelling` | YouTube documentary scriptwriting, storytelling & emotional TTS annotations | None (optional TTS engine) | User-created | Yes | No | 12 files / 99.4 KB | `STAGED_VERIFIED` |
| `educational-animation-skill` | Skill (v2.2.0) | `C:\Users\Madhu Sanjay\.gemini\config\skills\educational-animation-skill` | Dark-mode HTML/SVG educational animations + audio-locked timeline sync | Browser; optional Python `edge-tts` | User-created | Yes | No | 16 files / 103.1 KB | `STAGED_VERIFIED` |
| `gemini-video-analysis` | Skill | `C:\Users\Madhu Sanjay\.gemini\config\skills\gemini-video-analysis` | Autonomous video analysis via AI Studio / Gemini Web browser | `gemini-autonomous-browser` | User-created | Yes | No | 5 files / 22.9 KB | `STAGED_VERIFIED` |
| `gemini-watermark-handling` | Skill (v1.0.0) | `C:\Users\Madhu Sanjay\.gemini\config\skills\gemini-watermark-handling` | Non-destructive inspection, reframing & blur QC for Gemini media | Windows PS 5.1, FFmpeg/FFprobe | User-created | Yes | No | 8 files / 57.7 KB | `STAGED_VERIFIED` |
| `psychological-video-retention` | Skill (v1.0.2) | `C:\Users\Madhu Sanjay\.gemini\config\skills\psychological-video-retention` | Viewer psychology, retention engineering, editing rhythm & sound design | None | User-created | Yes | No | 29 files / 157.1 KB | `STAGED_VERIFIED` |
| `self-improving-skill-architect` | Skill (v1.0.0) | `C:\Users\Madhu Sanjay\.gemini\config\skills\self-improving-skill-architect` | Continuous learning, RCA, skill backup, testing & reporting | Windows PS 5.1 | User-created | Yes | No | 14 files / 63.3 KB | `STAGED_VERIFIED` |

All 6 skills verified: `SKILL.md` present, 74/74 relative markdown links intact, 0 broken links.

---

## 2. Agent Configuration, Hooks & Memory (`agents/`)

| Resource Name | Type | Original Absolute Path | Purpose | Dependencies | Ownership | Required | Sensitive | Status |
|---|---|---|---|---|---|---|---|---|
| `hooks.json` | Agent Hooks | `C:\Users\Madhu Sanjay\.gemini\config\hooks.json` | Global `SessionStart` & `PostToolUse` hooks for `self-improving-skill-architect` | PowerShell 5.1 | User-configured | Yes | No | `STAGED_VERIFIED` |
| `self-improving-system/` | Knowledge Base & Snapshots | `C:\Users\Madhu Sanjay\.gemini\config\self-improving-system` | Lessons learned, known limitations, reports, changelog, historical skill backups (84 files / 412.1 KB) | None | User-created | Yes | No | `STAGED_VERIFIED` |
| Installed Plugins (13) | Manifest | `C:\Users\Madhu Sanjay\.gemini\config\plugins` | Records exact plugin directory names & versions (`android-cli-plugin`, `chemistry`, `chrome-devtools-plugin`, `firebase`, `flutter`, `gdrive`, `gemini-api`, `genomics`, `google-antigravity-sdk`, `google_maps_platform`, `modern-web-guidance-plugin`, `science-overview`, `scientific-literature`) | Antigravity Marketplace | Third-party | Reinstall | No | `MANIFEST_ONLY` |
| Built-in Skills (21) | Manifest | `C:\Users\Madhu Sanjay\.gemini\antigravity\builtin\skills` | List of bundled Antigravity built-in skills | Antigravity | Third-party | Bundled | No | `MANIFEST_ONLY` |
| Workspace Project Descriptors (6) | Metadata JSON | `C:\Users\Madhu Sanjay\.gemini\config\projects\*.json` | Workspace & sidecar registration metadata (sanitized summary) | Antigravity | User/App | Optional | No | `STAGED_VERIFIED` |
| `config.json` | App State | `C:\Users\Madhu Sanjay\.gemini\config\config.json` | Internal Antigravity userSettings, permission grants & sibling state (untouched per LL-004) | Antigravity | App-managed | No | Yes (Potential) | `EXCLUDED_SENSITIVE` |
| `remote_plugin_sync_state.json` | Sync Cache | `C:\Users\Madhu Sanjay\.gemini\config\remote_plugin_sync_state.json` | Auto-generated plugin sync cache | Antigravity | App-generated | No | No | `EXCLUDED_REPRODUCIBLE` |

---

## 3. Configurations & Environment Metadata (`configurations/`)

| Resource Name | Type | Original Absolute Path | Purpose | Ownership | Required | Sensitive | Status |
|---|---|---|---|---|---|---|---|
| `mcp_config.json.example` | MCP Config (Sanitized) | `C:\Users\Madhu Sanjay\.gemini\config\mcp_config.json` | Declares `chrome-aistudio` MCP server (username generalized to `<YOUR_USERNAME>`) | User-configured | Yes | No (sanitized) | `STAGED_VERIFIED` |
| `chrome-extensions-inventory.json` | Inventory | `%LOCALAPPDATA%\Google\Chrome\User Data\Default\Extensions` | IDs, names & versions of 7 installed Chrome extensions (no cookies/data) | Third-party | Reference | No | `STAGED_VERIFIED` |
| `snapbridge-config.json.example` | App Config (Sanitized) | `%APPDATA%\SnapBridge\config.json` | SnapBridge receiver config template (`pc_id` UUID & `pc_name` redacted) | User-configured | Optional | No (sanitized) | `STAGED_VERIFIED` |
| `snapbridge.db` / `.log` / `.lock` | App DB/State | `%APPDATA%\SnapBridge\` | Runtime pairing database & logs | App-generated | No | Yes | `EXCLUDED_SENSITIVE` |
| Chrome User Data / Profile | Browser Profile | `%LOCALAPPDATA%\Google\Chrome\User Data` | Cookies, logins, history, active sessions | User/Browser | No | **CRITICAL** | `EXCLUDED_SENSITIVE` |
| `gemini-autonomous-browser` AppData | Browser Profile & Token | `%APPDATA%\gemini-autonomous-browser\` | `Cookies`, `api-token.secret`, `Trust Tokens`, `Local Storage`, `Session Storage`, caches | App-generated | No | **CRITICAL** | `EXCLUDED_SENSITIVE` |
| `telegram.dpapi.json` | DPAPI Secret | `%LOCALAPPDATA%\YouTube_Audit\telegram.dpapi.json` | Encrypted Telegram bot token & chat ID | User secret | Manual re-create | **CRITICAL** | `EXCLUDED_SENSITIVE` |
| `antigravity-unified-session` | Auth/Session | `C:\Users\Madhu Sanjay\.gemini\antigravity-unified-session` | Antigravity signed-in session file | App-managed | No | **CRITICAL** | `EXCLUDED_SENSITIVE` |
| `Antigravity` Roaming Data | App Cache/Session | `%APPDATA%\Antigravity\` | GPU/Web caches, session storage, local storage, network cookies | App-managed | No | **CRITICAL** | `EXCLUDED_SENSITIVE` |

---

## 4. Prompts & Reference Exports (`prompts/`)

| Resource Name | Type | Original Absolute Path | Purpose | Ownership | Status |
|---|---|---|---|---|---|
| `Gemini_ROLESeniorAIAgentSk_20261228-0651.txt` | Prompt/Spec (126.9 KB) | `C:\Users\Madhu Sanjay\Downloads\` | Skill architect & educational animation system design prompt/export | User-created | `STAGED_VERIFIED` |
| `Gemini_ROLESeniorAIAgentSk_20261228-0649.pdf` | Prompt/Spec (589.2 KB) | `C:\Users\Madhu Sanjay\Downloads\` | PDF export of educational animation skill architecture session | User-created | `STAGED_VERIFIED` |
| `Gemini_#ROLEADVANCEDACADEM_20261229-0558.pdf` | Prompt/Spec (268.8 KB) | `C:\Users\Madhu Sanjay\Downloads\` | Academic prompt/specification PDF | User-created | `STAGED_VERIFIED` |
| `Gemini_Analysethevideoforho_20261228-0703.txt` | Prompt/Spec (40.0 KB) | `C:\Users\Madhu Sanjay\Downloads\` | Video explanation-style analysis prompt & breakdown | User-created | `STAGED_VERIFIED` |
| Voice Selection Templates (5 files) | Voice Prompts | `...\scratch\YouTube_Audit\channel-voice-selection\` | `CHANNEL_NARRATION_TEMPLATE.md`, `CHANNEL_VOICE_IDENTITY.md`, `CHANNEL_VOICE_REQUIREMENTS.md`, `VOICE_AUDITION_MASTER_SCRIPT.md`, `sadaltager_aistudio_sample_prompt.md` | User-created | `STAGED_VERIFIED` |

---

## 5. Development Projects (`projects/`)

No existing `.git` repositories were found inside any discovered project directory.

| Project Name | Type | Original Absolute Path | Dependencies | Ownership | Files / Size (Staged) | Exclusions | Status |
|---|---|---|---|---|---|---|---|
| `chrome-aistudio-mcp` | Node.js MCP Server | `...\scratch\chrome-aistudio-mcp` | Node.js (`v26.15.1`), Chrome CDP `:9222` | User-created | 5 files / 23.1 KB | None | `STAGED_VERIFIED` |
| `gemini-autonomous-browser` | TypeScript / Electron / Playwright App | `...\scratch\gemini-autonomous-browser` | `package.json` + `package-lock.json` (`electron`, `playwright-core`, `ws`, `typescript`) | User-created | 43 files / 240.6 KB | `node_modules/` (325.8 MB), `dist/` (0.4 MB) | `STAGED_VERIFIED` |
| `ipc-models-animation` | HTML/SVG/JS Animation + Python TTS | `...\scratch\ipc-models-animation` | Browser; optional Python `edge-tts` | User-created | 5 files / 132.9 KB | None | `STAGED_VERIFIED` |
| `tab-vault` | Chrome Extension (MV3) | `C:\Env Antigravity\tab-vault` | Chrome/Chromium | User-created | 14 files / 135.8 KB | None | `STAGED_VERIFIED` |
| `life-progress-v1` | Android App (Kotlin / Compose) | `C:\Env Antigravity\life-progress` | Gradle Wrapper, JDK 21, Android SDK | User-created | 113 files / 5.33 MB | `.gradle`, `.kotlin`, `build`, `debug.keystore`, `local.properties` | `STAGED_VERIFIED` |
| `life-progress-gsp` | Android App (Kotlin / Compose) | `C:\Env Antigravity\Google Studio projects\life-progress (1)` | Gradle Wrapper, JDK 21, Android SDK | User-created | 118 files / 5.35 MB | `.gradle`, `.kotlin`, `build`, `debug.keystore`, `local.properties` | `STAGED_VERIFIED` |
| `life-progress-v3` | Android App (Kotlin / Compose) | `C:\Env Antigravity\life-progress-3` | Gradle Wrapper, JDK 21, Android SDK | User-created | 122 files / 5.42 MB | `.gradle`, `.kotlin`, `build`, `debug.keystore`, `local.properties` | `STAGED_VERIFIED` |
| `youtube-audit` | Research, Scripts, Slides, PDFs, Datasets | `...\scratch\YouTube_Audit` | Node.js, Python 3.12 (`edge-tts`), FFmpeg 9.1, Chrome | User-created | 239 files / 4.79 MB | 587 media files (1,839.5 MB: `.mp4`, `.png`, `.webp`, `.wav`, `.mp3`) | `STAGED_VERIFIED` (code/docs); media excluded |
| `standalone-html-apps` | 10 Single-file HTML Apps & Exam Sheets | `C:\Env Antigravity\` & `Downloads\` | Any modern browser | User-created | 10 files / 760.8 KB | 2 duplicate HTML copies | `STAGED_VERIFIED` |

---

## 6. Excluded Files Summary (Non-Staged)

| Resource | Original Path | Category | Reason |
|---|---|---|---|
| `YouTube_Audit` media (197 `.mp4`, 214 `.png`, 110 `.webp`, 42 `.mp3`, 24 `.wav`) | `...\scratch\YouTube_Audit\` | `EXCLUDED_LARGE_MEDIA` | 1,839.49 MB of generated/intermediate video, image, and audio assets; scripts, manifests, prompts, captions, HTML slides & PDFs are all backed up |
| `SnapBridge.exe` (64.96 MB) | `C:\Env Antigravity\SnapBridge\deliverables\SnapBridge.exe` | `EXCLUDED_LARGE_MEDIA` | Compiled Windows binary (> 50 MB GitHub warning); back up separately (e.g. Google Drive / Releases) |
| `life-progress-3-debug.apk` (23.86 MB) & `Life-Progress-debug.apk` (23.80 MB) | `C:\Env Antigravity\` | `EXCLUDED_REPRODUCIBLE` | Rebuildable from `life-progress-v3` / `life-progress-gsp` source via Gradle |
| `life-progress*.zip` archives (5 zips in `Env Antigravity` & `Downloads`) | `C:\Env Antigravity\`, `Downloads\` | `EXCLUDED_REPRODUCIBLE` | Export zips already extracted into `life-progress-v1`, `life-progress-gsp`, `life-progress-v3` |
| `cpu_scheduling_bt_level_4_exam_sheet (1).html` & `(2).html` | `Downloads\` | `EXCLUDED_DUPLICATE` | Exact MD5 duplicates (`28091B6B`) of `cpu_scheduling_bt_level_4_exam_sheet.html` |
| Installers (`7z2606-x64.exe`, `Antigravity-x64.exe`, `ChromeSetup.exe`, `pw-free-online.exe`) | `Downloads\` | `EXCLUDED_REPRODUCIBLE` | Standard installers reproducible via `winget` |
| Downloaded/generated media in `Downloads\` (`.wav`, `.mp3`, `.mp4`) | `Downloads\` | `EXCLUDED_LARGE_MEDIA` | Loose reference videos and audio clips (store in Google Drive if needed) |
| `C:\Things\` (Semester PDFs, GATE, Photos, DailyFlow) | `C:\Things\` | `EXCLUDED_PERSONAL` | Personal/academic archive outside software development environment scope |
| `.gradle/`, `.m2/`, `.jdks/`, `.android/cache/` | `%USERPROFILE%\` | `EXCLUDED_REPRODUCIBLE` | Re-downloadable SDK/build caches |
| `debug.keystore` & `local.properties` (all 3 `life-progress*` dirs) | `C:\Env Antigravity\life-progress*\` | `EXCLUDED_SENSITIVE` | Local machine SDK paths & signing keystores |
