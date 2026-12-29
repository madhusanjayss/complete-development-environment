# `chrome-aistudio-mcp` (Local Real-Chrome MCP Server for Google AI Studio TTS)

Connects Antigravity directly to a **real Google Chrome window** with a dedicated persistent profile (`%LOCALAPPDATA%\chrome-aistudio-mcp\profile\`) on CDP port `127.0.0.1:9222` — so you log into Google AI Studio once normally and keep your session forever (zero cookie scraping, zero bot bypass).

## Mandatory Rule Enforced
- **`1.5 to 3.0 minutes` per audio call (`~220–445` spoken words @ ~148 WPM).**
- `generate_tts_chunk` rejects scripts `< 200` words unless `allowShortOverride: true` is explicitly passed.

## Tools Exposed
1. `chrome_launch` — Starts real Google Chrome with persistent profile straight to `https://aistudio.google.com/generate-speech`.
2. `chrome_status` — Checks CDP health, open tabs, login status, and `key_off` badge.
3. `open_aistudio_tts` — Opens Speech Playground.
4. `inspect_aistudio_ui` — Reads active speaker, style, alerts, `<audio>` players, and key state.
5. `generate_tts_chunk` — Sets `Sadaltager` + `Narration` + `Expression` + inline tags (`<breath>`, `<short pause>`, `<sigh>`, `<laugh>`), clicks `Run`, enforces `1.5–3.0 min` rule, and saves the generated audio to disk.
6. `save_current_audio` — Exports any currently playable `<audio>` waveform from Chrome to disk.
7. `screenshot_tab` — Saves a PNG screenshot of the active tab.

## Quick Launch
```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File "C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\chrome-aistudio-mcp\launch_chrome.ps1"
```

Registered globally in `~/.gemini/config/mcp_config.json` under `mcpServers.chrome-aistudio`.
Restart Antigravity (or reload MCP Servers under `... > MCP Servers`) to inject all 7 tools into future conversations.
