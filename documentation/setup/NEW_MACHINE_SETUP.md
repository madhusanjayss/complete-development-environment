# New Machine Setup Guide

Follow these steps on a brand-new Windows computer to recover the complete development environment.

1. **Install Base Tools** using WinGet (see [../../dependencies/winget-packages.md](../../dependencies/winget-packages.md)):
   - Git, GitHub CLI (`gh`), Antigravity, Node.js LTS, Python 3.12, Temurin JDK 21, FFmpeg, Deno, yt-dlp, 7-Zip, Google Chrome.
2. **Sign in to GitHub & Clone This Private Repo**:
   ```powershell
   gh auth login
   gh repo clone <YOUR_GITHUB_USERNAME>/complete-development-environment
   ```
3. **Run the Automated Restoration Script**:
   ```powershell
   cd complete-development-environment
   powershell -NoProfile -ExecutionPolicy Bypass -File .\restoration\windows\restore.ps1 -WhatIf
   powershell -NoProfile -ExecutionPolicy Bypass -File .\restoration\windows\restore.ps1
   ```
4. **Install Python Dependencies**:
   ```powershell
   python -m pip install -r .\dependencies\pip-freeze.txt
   ```
5. **Rebuild Node/TypeScript Projects**:
   ```powershell
   cd "$env:USERPROFILE\.gemini\antigravity\scratch\gemini-autonomous-browser"
   npm ci
   npm run build
   ```
6. **Reinstall Antigravity Plugins** listed in `agents/configurations/installed-plugins.json` using the Antigravity Plugins Manager.
7. **Complete Manual Authentication & Secret Recreation**: follow [MANUAL_AUTH_AND_SECRETS.md](MANUAL_AUTH_AND_SECRETS.md).
8. **Verify Chrome Extensions**: reinstall any desired extensions from `configurations/browser/chrome-extensions-inventory.json`, and load `tab-vault` unpacked in `chrome://extensions`.
9. **Android Projects**: install Android Studio or Android SDK, set `sdk.dir=...` in a fresh `local.properties` inside `life-progress-v3`, and run Gradle sync/build.
