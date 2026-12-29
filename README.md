# Complete Development Environment Backup

A private, organized, secret-free backup of the user's complete Antigravity development environment — custom AI agent skills, hooks, self-improving system memory, prompt libraries, MCP server, browser automation tools, Android/Chrome/web projects, technical documentation, dependency manifests, and automated Windows restoration tooling.

> **Visibility:** This repository MUST remain **PRIVATE**.
> **Security:** Contains zero API keys, zero OAuth tokens, zero cookies, zero keystores, zero DPAPI secret files, and zero browser session profiles.

---

## Repository Structure

```text
complete-development-environment/
├── README.md                              # This guide
├── BACKUP_INVENTORY.md                    # Complete audited inventory of discovered & backed-up resources
├── RESTORATION_STATUS.md                  # Honest verification & GitHub sync status
├── CHANGELOG.md                           # Backup history
├── .gitignore                             # Comprehensive secret/cache/build/media exclusions
├── .env.example                           # Environment variable template (names only)
│
├── skills/
│   ├── SKILLS_INDEX.md                    # Index of all 6 custom skills + versions & dependencies
│   └── custom/                            # Full custom skill directories (SKILL.md + refs + scripts)
│
├── agents/
│   ├── configurations/                    # Installed plugins manifest, builtin skills list, workspace descriptors
│   ├── hooks/                             # Global Antigravity lifecycle hooks.json
│   └── self-improving-system/             # Lessons learned, known limitations, changelog, reports, skill snapshots
│
├── prompts/
│   ├── system-prompts/                    # Reusable architecture & academic system prompts (TXT/PDF)
│   ├── video-analysis/                    # Reference video breakdown prompts
│   └── voice-generation/                  # Narration templates, Sadaltager identity & audition scripts
│
├── projects/
│   ├── chrome-aistudio-mcp/               # Custom MCP server for Chrome AI Studio TTS
│   ├── gemini-autonomous-browser/         # Electron/Playwright AI browser & automation API (src + lockfile)
│   ├── ipc-models-animation/              # Audio-synced HTML/SVG educational animation + edge-tts script
│   ├── tab-vault/                         # Chrome MV3 tab session manager extension
│   ├── life-progress-v1/                  # Android app (Jetpack Compose) - v1 snapshot
│   ├── life-progress-gsp/                 # Android app (Jetpack Compose) - Google Studio export snapshot
│   ├── life-progress-v3/                  # Android app (Jetpack Compose) - v3 snapshot (latest)
│   ├── youtube-audit/                     # Research, scripts, HTML slides, PDFs, datasets, captions (no media)
│   └── standalone-html-apps/              # Deduplicated CPU scheduling exam sheets & HTML animations
│
├── scripts/
│   ├── automation/                        # Standalone Chrome AI Studio launcher
│   └── maintenance/                       # Backup integrity & secret scanner script
│
├── configurations/
│   ├── mcp/                               # Sanitized mcp_config.json.example + setup notes
│   ├── browser/                           # Chrome extensions inventory (IDs/names/versions only)
│   └── development/                       # Sanitized SnapBridge config template + PATH reference
│
├── documentation/
│   ├── setup/                             # New-machine setup & manual auth/secrets checklist
│   ├── technical-notes/                   # Excluded files & large assets rationale
│   └── troubleshooting/                   # Windows PowerShell 5.1 & runtime caveats
│
├── dependencies/                          # pip-freeze.txt, winget package versions, manifest guide
│
└── restoration/
    ├── windows/                           # restore.ps1 (idempotent, pure ASCII) + Windows guide
    ├── linux/                             # Linux restoration notes
    └── cross-platform/                    # Post-restore verification checklist
```

---

## What Is Backed Up

- **6 Custom AI Agent Skills** (84 files, ~503 KB) with verified `SKILL.md` and 74/74 intact relative markdown links.
- **Agent Configuration & Self-Improving System**: `hooks.json`, installed Marketplace plugin manifest (13 plugins), built-in skills manifest (21 skills), workspace project descriptors (6 items), and full `self-improving-system` knowledge base, reports, changelog, and historical skill backup snapshots (84 files).
- **Prompt Library** (9 files): System prompt specs, video analysis prompts, and permanent `Sadaltager` voice/narration templates.
- **9 Project Trees** (excluding regenerable dependencies/build caches/large intermediate media).
- **Sanitized Config Templates** & **Dependency Manifests** (`pip-freeze.txt`, `package-lock.json` inside Node projects, Gradle wrapper/version catalogs inside Android projects, winget software list).

For every discovered item (including excluded large media, caches, and sensitive files), see [BACKUP_INVENTORY.md](BACKUP_INVENTORY.md).

---

## Prerequisites (New Computer)

- **Windows 10/11** (primary) with Windows PowerShell 5.1+
- **Git** (`winget install --id Git.Git -e`)
- **GitHub CLI** (`winget install --id GitHub.cli -e`) for private repo cloning/syncing
- **Antigravity IDE/App**
- **Node.js LTS** (source host used `v26.15.1`), **Python 3.12**, **JDK 21** (for Android builds)
- Optional media tooling: **FFmpeg 9.1+**, **Deno**, **yt-dlp**, **Android Studio / Android CLI**

---

## Quick Start: Restore on a Brand-New Windows Computer

1. Install Git and GitHub CLI, then authenticate:
   ```powershell
   gh auth login
   gh repo clone <YOUR_GITHUB_USERNAME>/complete-development-environment
   cd complete-development-environment
   ```
2. Run the idempotent restoration script (safe to run multiple times; backs up existing files before overwriting):
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\restoration\windows\restore.ps1 -WhatIf
   powershell -NoProfile -ExecutionPolicy Bypass -File .\restoration\windows\restore.ps1
   ```
3. Install project dependencies (Node, Python, Android): see [restoration/windows/RESTORE_WINDOWS.md](restoration/windows/RESTORE_WINDOWS.md).
4. Re-authenticate all external accounts and recreate secret files manually: see [documentation/setup/MANUAL_AUTH_AND_SECRETS.md](documentation/setup/MANUAL_AUTH_AND_SECRETS.md).
5. Run the integrity verifier:
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File .\scripts\maintenance\verify_backup_integrity.ps1
   ```

---

## Security Precautions

- Never commit `.env`, `local.properties`, `*.keystore`, `*.jks`, `*.secret`, `*.dpapi.json`, browser cookies, or login databases.
- Always configure secrets from `.env.example` or OS-encrypted storage (e.g., Windows DPAPI) outside the repository.
- Review `git status` and run `scripts/maintenance/verify_backup_integrity.ps1` before every push.

---

## Updating This Backup

1. Re-sync changed skills, configs, or projects into this repository directory (excluding caches, build outputs, secrets, and large regenerable media).
2. Re-run `scripts/maintenance/verify_backup_integrity.ps1`.
3. Update `BACKUP_INVENTORY.md`, `RESTORATION_STATUS.md`, and `CHANGELOG.md`.
4. Commit with a clear message and push to the **private** `origin` remote.
