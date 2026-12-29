# Linux Restoration Notes

While the primary source environment is Windows, most skills, prompts, web apps, and Node/Python projects restore cleanly on Linux:

1. Install prerequisites: `git`, `gh`, `node` (LTS), `python3` + `pip`, `ffmpeg`, `openjdk-21-jdk`, and Chrome/Chromium.
2. Clone the private repo:
   ```bash
   gh auth login
   gh repo clone <YOUR_GITHUB_USERNAME>/complete-development-environment
   cd complete-development-environment
   ```
3. Copy skills and agent memory:
   ```bash
   mkdir -p ~/.gemini/config/skills ~/.gemini/config/self-improving-system
   cp -r skills/custom/* ~/.gemini/config/skills/
   cp -r agents/self-improving-system/* ~/.gemini/config/self-improving-system/
   ```
   *(Note: `hooks.json` and `.ps1` scripts inside `self-improving-skill-architect` / `gemini-watermark-handling` target Windows PowerShell 5.1; install `pwsh` or port those scripts before enabling hooks on Linux.)*
4. Install Python dependencies:
   ```bash
   python3 -m venv ~/.venv-dev
   source ~/.venv-dev/bin/activate
   pip install -r dependencies/pip-freeze.txt
   ```
5. Rebuild `gemini-autonomous-browser`:
   ```bash
   cp -r projects/gemini-autonomous-browser ~/.gemini/antigravity/scratch/
   cd ~/.gemini/antigravity/scratch/gemini-autonomous-browser
   npm ci && npm run build
   ```
6. Update `mcp_config.json` paths (`node` binary and `server.mjs` path) for Linux paths (`/` instead of `\`).
7. Complete manual logins and secret setup per [`../../documentation/setup/MANUAL_AUTH_AND_SECRETS.md`](../../documentation/setup/MANUAL_AUTH_AND_SECRETS.md).
