# Changelog

All notable updates to the `complete-development-environment` backup repository are documented here.

## [1.0.0] - 2026-12-29

### Added
- Full environment audit and inventory (`BACKUP_INVENTORY.md`) covering `~/.gemini`, `C:\Env Antigravity`, `Downloads`, `AppData`, and installed tooling.
- All 6 custom AI agent skills under `skills/custom/` with full directory structure and `skills/SKILLS_INDEX.md` (84 files, 74/74 relative links verified).
- Agent configuration snapshot: global `hooks.json`, installed plugins manifest (13 Marketplace plugins), built-in skills manifest (21 skills), workspace project descriptors (6 items), and `self-improving-system` knowledge/changelog/reports/backup snapshots (84 files).
- Prompt library (`prompts/`): system prompts, video analysis exports, and `Sadaltager` voice/narration templates (9 files).
- 9 projects under `projects/`:
  - `chrome-aistudio-mcp` (5 files)
  - `gemini-autonomous-browser` (43 files; excludes `node_modules` & `dist`)
  - `ipc-models-animation` (5 files)
  - `tab-vault` (14 files)
  - `life-progress-v1` (113 files)
  - `life-progress-gsp` (118 files)
  - `life-progress-v3` (122 files)
  - `youtube-audit` (239 non-media files: code, scripts, HTML slides, PDFs, datasets, captions)
  - `standalone-html-apps` (10 deduplicated HTML applications & exam sheets)
- Sanitized configuration templates (`mcp_config.json.example`, `snapbridge-config.json.example`, `chrome-extensions-inventory.json`).
- Dependency manifests (`dependencies/pip-freeze.txt`, `winget-packages.md`, `project-manifests.md`).
- Comprehensive security `.gitignore` and root `.env.example`.
- Setup, manual authentication, excluded-assets, and PS 5.1 troubleshooting docs (`documentation/`).
- Idempotent pure-ASCII Windows restoration script (`restoration/windows/restore.ps1`), Windows/Linux guides, and verification checklist.
- Automated backup integrity & secret scanner (`scripts/maintenance/verify_backup_integrity.ps1`).

### Security
- Excluded all cookies, browser profiles, `api-token.secret`, `telegram.dpapi.json`, `debug.keystore`, `local.properties`, `antigravity-unified-session`, and `config.json`.
- Redacted machine UUID/hostname in `snapbridge-config.json.example` and username path in `mcp_config.json.example`.
- Verified 0 sensitive filenames and 0 secret pattern matches across 573 text files.
