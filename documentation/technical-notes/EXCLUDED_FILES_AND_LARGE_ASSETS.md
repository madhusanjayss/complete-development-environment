# Excluded Files & Large Assets Rationale

Every excluded item was classified intentionally — never silently skipped.

## A. Large Media & Generated Assets (Optional Separate Backup, e.g. Google Drive)

| Path | Count / Size | Reason |
|---|---|---|
| `%USERPROFILE%\.gemini\antigravity\scratch\YouTube_Audit\**` (`.mp4`, `.png`, `.webp`, `.wav`, `.mp3`) | 587 files / 1,839.49 MB | Generated episode videos, Flow images, blurred frames, intermediate video segments, TTS audio chunks, audition WAVs. **All generator scripts, HTML slides, prompts, captions, manifests, and PDF reports ARE backed up.** |
| `C:\Env Antigravity\SnapBridge\deliverables\SnapBridge.exe` | 1 file / 64.96 MB | Compiled desktop executable (> 50 MB GitHub warning threshold). Store in Google Drive or GitHub Releases if needed. |
| `%USERPROFILE%\Downloads\*.mp4`, `*.wav`, `*.mp3` | 7 files | Loose reference videos and generated audio clips. |

## B. Reproducible / Regenerable Files

| Path | Reason |
|---|---|
| `gemini-autonomous-browser/node_modules/` (325.8 MB) & `dist/` (0.4 MB) | Rebuild via `npm ci && npm run build` |
| `life-progress*/.gradle/`, `.kotlin/`, `build/` | Rebuild via Gradle / Android Studio |
| `life-progress-3-debug.apk`, `Life-Progress-debug.apk` | Rebuild from `life-progress-v3` / `life-progress-gsp` source |
| `life-progress*.zip` (5 export archives) | Already extracted into `life-progress-v1`, `-gsp`, `-v3` |
| `Downloads\*.exe` installers (`7z`, `Antigravity`, `Chrome`, `pw-free-online`) | Reinstall via WinGet |
| `cpu_scheduling_bt_level_4_exam_sheet (1).html`, `(2).html` | Byte-for-byte MD5 duplicates (`28091B6B`) |
| `%USERPROFILE%\.gradle`, `.m2`, `.jdks`, `.android\cache` | Re-downloaded automatically |

## C. Sensitive Files (STRICTLY EXCLUDED)

- `%LOCALAPPDATA%\Google\Chrome\User Data` (cookies, sessions, history, logins)
- `%APPDATA%\gemini-autonomous-browser\` (`Cookies`, `api-token.secret`, `Trust Tokens`, storage)
- `%APPDATA%\Antigravity\` (active session caches & storage)
- `%LOCALAPPDATA%\YouTube_Audit\telegram.dpapi.json`
- `%USERPROFILE%\.gemini\antigravity-unified-session`
- `%USERPROFILE%\.gemini\config\config.json` (contains sibling settings/permission grants; untouched per LL-004)
- `life-progress*/debug.keystore` and `local.properties`
- `%APPDATA%\SnapBridge\snapbridge.db` / `.log` / `.lock`

## D. Personal Non-Development Data

- `C:\Things\` (university semester PDFs, GATE prep, photos, DailyFlow) — out of scope for development environment Git repo.
