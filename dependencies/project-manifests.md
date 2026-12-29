# Project Dependency Manifests Guide

No `node_modules`, `.venv`, `.gradle`, `build`, or `dist` folders are committed to Git. Rebuild every project's dependencies from the preserved manifests:

| Project | Manifest / Lockfile | Rebuild Command |
|---|---|---|
| `gemini-autonomous-browser` | `projects/gemini-autonomous-browser/package.json` + `package-lock.json` | `npm ci && npm run build` |
| `chrome-aistudio-mcp` | Zero external npm packages (Node built-ins only) | Verify with `node smoke_test.mjs` |
| `ipc-models-animation` | Python packages in `dependencies/pip-freeze.txt` (`edge-tts==7.4.3`) | `pip install -r dependencies/pip-freeze.txt` |
| `youtube-audit` | Python packages in `dependencies/pip-freeze.txt` + Node built-ins + FFmpeg | `pip install -r dependencies/pip-freeze.txt` |
| `life-progress-v1` / `-gsp` / `-v3` | `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `gradle/wrapper/` | Open in Android Studio or run `./gradlew assembleDebug` (after creating `local.properties`) |
| `tab-vault` | `projects/tab-vault/manifest.json` (zero build step) | Chrome -> `chrome://extensions` -> Load unpacked |
| `standalone-html-apps` | Self-contained HTML files (zero build step) | Open directly in browser |

## Python Global Packages

Exact snapshot saved in [`pip-freeze.txt`](pip-freeze.txt) (`edge-tts==7.4.3`, `aiohttp==3.14.5`, etc.).
