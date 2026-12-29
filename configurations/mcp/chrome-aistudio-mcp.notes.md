# Chrome AI Studio MCP Server Setup Notes

- **Source project backed up at:** `projects/chrome-aistudio-mcp/`
- **Target restore path:** `%USERPROFILE%\.gemini\antigravity\scratch\chrome-aistudio-mcp\`
- **Antigravity MCP config:** `%USERPROFILE%\.gemini\config\mcp_config.json`
- **Sanitized template:** `configurations/mcp/mcp_config.json.example`

## Restoring

1. Copy `projects/chrome-aistudio-mcp/` to `%USERPROFILE%\.gemini\antigravity\scratch\chrome-aistudio-mcp\`.
2. Copy `mcp_config.json.example` to `%USERPROFILE%\.gemini\config\mcp_config.json` (merge if other servers exist; do NOT overwrite existing servers).
3. Replace `<YOUR_USERNAME>` with your Windows username (and verify `node.exe` path).
4. Launch real Google Chrome with remote debugging enabled on port `9222`:
   ```powershell
   powershell -NoProfile -ExecutionPolicy Bypass -File scripts\automation\launch_chrome_aistudio.ps1
   ```
5. Sign in manually to `https://aistudio.google.com/generate-speech` inside that Chrome profile.
