# Verified Runtime Paths (Source Host)

Documented from the source Windows 10/11 machine on 2026-12-29:

| Tool | Version | Location on Source Host | Notes |
|---|---|---|---|
| Windows PowerShell | `5.1.19041.6456` | `C:\Windows\System32\WindowsPowerShell\v1.0\powershell.exe` | ExecutionPolicy `Undefined` (use `-ExecutionPolicy Bypass`) |
| Node.js | `v26.15.1` | `C:\Program Files\nodejs\node.exe` | In Machine `PATH`, not always in Antigravity shell `PATH` |
| npm | `11.21.3` | `C:\Program Files\nodejs\npm.cmd` | Same PATH note as Node.js |
| Python | `3.12.10` | `%LOCALAPPDATA%\Programs\Python\Python312\python.exe` | In User `PATH`; Store alias also exists in `WindowsApps` |
| Eclipse Temurin JDK | `21.0.13.10002` | `C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot\bin` | Also `ms-jdk-21` in `%USERPROFILE%\.jdks\` |
| Android CLI | `1.1.17205650` | `%LOCALAPPDATA%\AndroidCLI\android.exe` | Android SDK expected at `%LOCALAPPDATA%\Android\Sdk` |
| FFmpeg | `9.1` (full build) | `%LOCALAPPDATA%\Microsoft\WinGet\Packages\Gyan.FFmpeg_Microsoft.Winget.Source_8wekyb3d8bbwe\ffmpeg-9.1-full_build\bin` | Also `yt-dlp.FFmpeg` build under WinGet Packages |
| Deno | `2.9.10` | `%LOCALAPPDATA%\Microsoft\WinGet\Packages\DenoLand.Deno_Microsoft.Winget.Source_8wekyb3d8bbwe` | Installed via WinGet |
| yt-dlp | installed | `%LOCALAPPDATA%\Microsoft\WinGet\Packages\yt-dlp.yt-dlp_Microsoft.Winget.Source_8wekyb3d8bbwe` | Installed via WinGet |
| WinGet | `v1.30.320` | `%LOCALAPPDATA%\Microsoft\WindowsApps\winget.exe` | Package manager |
| Git | `2.56.1.windows.2` | `C:\Program Files\Git\cmd\git.exe` | Installed via WinGet on 2026-12-29 |
| GitHub CLI (`gh`) | `2.108.0` | `%LOCALAPPDATA%\Microsoft\WinGet\Packages\GitHub.cli_Microsoft.Winget.Source_8wekyb3d8bbwe\bin\gh.exe` | Installed via WinGet on 2026-12-29 (needs `gh auth login`) |
