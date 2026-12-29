# Post-Restore Verification Checklist

Check off every item after restoring onto a new computer:

- [ ] **Custom Skills:** All 6 folders present in `~/.gemini/config/skills/` with `SKILL.md`.
- [ ] **Self-Improving System:** `knowledge/lessons_learned.md` and `known_limitations.md` present in `~/.gemini/config/self-improving-system/`.
- [ ] **Hooks:** `~/.gemini/config/hooks.json` present and verified in a fresh Antigravity session.
- [ ] **MCP Server:** `chrome-aistudio` listed in `~/.gemini/config/mcp_config.json` with valid `node` and `server.mjs` paths; `node smoke_test.mjs` runs cleanly.
- [ ] **Gemini Autonomous Browser:** `npm ci && npm run build` succeeded in `~/.gemini/antigravity/scratch/gemini-autonomous-browser/`.
- [ ] **Python TTS Runtime:** `python -m pip show edge-tts` shows `7.4.3`.
- [ ] **TabVault Extension:** Loaded unpacked in `chrome://extensions` with no manifest errors.
- [ ] **Android Projects:** `local.properties` created with valid `sdk.dir`; `life-progress-3` opens and syncs in Android Studio.
- [ ] **Antigravity Plugins:** Reinstalled from `agents/configurations/installed-plugins.json`.
- [ ] **Manual Auth:** Signed in to Antigravity, Google Drive plugin, Chrome AI Studio (`:9222`), and Telegram DPAPI file recreated if needed.
- [ ] **Integrity Scan:** `verify_backup_integrity.ps1` exits `0` with `RESULT: PASSED`.
