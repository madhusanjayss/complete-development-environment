# Known Issues & Troubleshooting (Windows PowerShell 5.1)

Lessons carried over from `agents/self-improving-system/knowledge/lessons_learned.md`:

1. **PowerShell 5.1 Encoding (`LL-007`):** Windows PowerShell 5.1 reads BOM-less `.ps1` files as Windows-1252. Keep all `.ps1` scripts pure ASCII (no em-dashes, smart quotes, or emoji).
2. **Execution Policy (`LL-002`):** Default Windows client policy may block scripts. Invoke with:
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File <script.ps1>
   ```
3. **Python Store Alias (`LL-001`):** `Get-Command python` may return the Windows Store stub even when Python is missing. Always verify with `python --version`.
4. **Node.js / FFmpeg Outside Default Shell `PATH` (`LL-002`, `LL-010`):** Antigravity subprocess shells sometimes omit `C:\Program Files\nodejs\` and WinGet FFmpeg paths. See `configurations/development/environment-paths.md` for full executable paths.
5. **Global `hooks.json` Load Timing (`KL-003`):** Verify hooks in a fresh Antigravity session after restoring `~/.gemini/config/hooks.json`; they do not retroactively activate mid-session.
6. **FFmpeg `stderr` in PowerShell 5.1 (`LL-010`):** Wrap native `ffmpeg`/`ffprobe` invocations using `2>&1` with `$ErrorActionPreference = 'Continue'` inside `try/finally` so normal progress output does not throw `NativeCommandError`.
7. **TTS `<short_pause/>` Literal Speech (`LL-013`):** In Google AI Studio `Sadaltager`, use blank lines + `...` instead of `<short_pause/>`, which can be read aloud.
