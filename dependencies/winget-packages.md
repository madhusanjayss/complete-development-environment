# Installed Development Software (WinGet Reference)

Captured from `winget list` on 2026-12-29 (user-relevant development packages only; OS/Store bloat omitted).

| Software | WinGet ID | Source Host Version |
|---|---|---|
| 7-Zip (x64) | `7zip.7zip` | `26.06` |
| Antigravity | `Google.Antigravity` | `2.43.1` |
| Deno | `DenoLand.Deno` | `2.9.10` |
| Eclipse Temurin JDK 21 | `EclipseAdoptium.Temurin.21.JDK` | `21.0.13.10002` |
| FFmpeg | `Gyan.FFmpeg` | `9.1` |
| FFmpeg for yt-dlp | `yt-dlp.FFmpeg` | `N-129398-gbfce5ca571-20261129` |
| Google Chrome | `Google.Chrome.EXE` | `159.0.8154.113` |
| Node.js LTS | `OpenJS.NodeJS.LTS` | `26.15.1` |
| Python 3.12 (64-bit) | `Python.Python.3.12` | `3.12.10` |
| yt-dlp | `yt-dlp.yt-dlp` | installed |

## Additional Tools Recommended on New Machine

```powershell
winget install --id Git.Git -e --source winget
winget install --id GitHub.cli -e --source winget
winget install --id OpenJS.NodeJS.LTS -e --source winget
winget install --id Python.Python.3.12 -e --source winget
winget install --id EclipseAdoptium.Temurin.21.JDK -e --source winget
winget install --id Gyan.FFmpeg -e --source winget
winget install --id DenoLand.Deno -e --source winget
winget install --id yt-dlp.yt-dlp -e --source winget
winget install --id 7zip.7zip -e --source winget
winget install --id Google.Chrome -e --source winget
```
