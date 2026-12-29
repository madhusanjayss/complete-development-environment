# Windows Restoration Guide

Primary restoration procedure for Windows 10/11 (PowerShell 5.1+).

## Step 1: Install Required Base Software

Run in Windows PowerShell:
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
Install **Antigravity** and (if building Android apps) **Android Studio / Android CLI**. Restart your terminal afterward so `PATH` refreshes.

## Step 2: Authenticate & Clone the Private Repository

```powershell
gh auth login
gh repo clone <YOUR_GITHUB_USERNAME>/complete-development-environment
cd complete-development-environment
```

## Step 3: Dry-Run Then Execute `restore.ps1`

```powershell
# Preview every action safely (no files written):
powershell -NoProfile -ExecutionPolicy Bypass -File .\restoration\windows\restore.ps1 -WhatIf

# Run full restore (automatically backs up any existing target files first):
powershell -NoProfile -ExecutionPolicy Bypass -File .\restoration\windows\restore.ps1
```

Optional flags:
- `-SkipDeps` — Restore files only without running `pip install` / `npm ci`.
- `-EnvDir "D:\Env Antigravity"` — Restore `C:\Env Antigravity` projects to a custom location.

## Step 4: Verify Restored Environment

Follow [`../cross-platform/VERIFICATION_CHECKLIST.md`](../cross-platform/VERIFICATION_CHECKLIST.md) and complete manual auth steps in [`../../documentation/setup/MANUAL_AUTH_AND_SECRETS.md`](../../documentation/setup/MANUAL_AUTH_AND_SECRETS.md).
