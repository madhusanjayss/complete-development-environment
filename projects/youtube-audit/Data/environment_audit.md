# Environment & Tool Dependency Audit

**Audit Date:** 2026-12-29  
**Host OS:** Microsoft Windows 10 (`10.0.19045.0`)  
**Shell:** Windows PowerShell `5.1.19041.6456`  
**Storage:** Drive `C:` — `56.31 GB` used / **`418.76 GB` free**  
**Project Root:** `C:\Users\Madhu Sanjay\.gemini\antigravity\scratch\YouTube_Audit\`

---

## 1. Installed Capabilities & Verified Status

| Category | Tool / Capability | Status | Evidence / Notes |
|---|---|---|---|
| **Runtime** | Node.js `v26.15.1` + npm `11.21.3` | Available (outside `PATH`) | Located at `C:\Program Files\nodejs\node.exe` & `npm.cmd`. Prepend to `PATH` or invoke full path. |
| **Runtime** | Python / `python3` / `py` / `uv` | **NOT Installed** | `WindowsApps\python.exe` is Microsoft Store stub (`exit 9009`). Verified via `Test-VoiceRuntime.ps1`. |
| **Version Control** | `git` | **NOT Installed** | Not found in `PATH` or standard directories. |
| **Package Manager** | `winget` | Available | `C:\Users\Madhu Sanjay\AppData\Local\Microsoft\WindowsApps\winget.exe` |
| **Browsers** | Google Chrome, Microsoft Edge | Available | `C:\Program Files\Google\Chrome\Application\chrome.exe`, `msedge.exe` |
| **Browser Automation** | Antigravity Built-in `browser` subagent | Available | Active webview browser for live YouTube verification. |
| **Browser Automation** | Gemini Autonomous Browser (`127.0.0.1:47891`) | **RUNNING & LIVE** | `/health` OK, `cdpConnected: true`, `tabCount: 2`, `maxParallelTabs: 4`, token secret present (never printed). |
| **Google Flow** | `https://flow.google.com/?pli=1` via GAB | **Authenticated & Ready** | `/api/flow/status`: `authenticated: true, ready: true, creditLimitReached: false`. |
| **Google NotebookLM** | `notebook.google.com` via GAB | **Authenticated (5 existing notebooks)** | `/api/notebooklm/notebooks` returned `ok: true` with 5 notebook records. Active tab currently on Flow, so NotebookLM tab switches automatically or via API. |
| **Google AI Studio** | `aistudio.google.com` via GAB | Reachable (not active tab yet) | Check/navigate tab during synthesis or Phase 2 voice/video analysis. |
| **Gemini Web** | `gemini.google.com` via GAB | Reachable (not active tab yet) | Used for Stage-2 independent comparative analysis. |
| **Gemini API CLI / Env** | `GEMINI_API_KEY`, `gemini-api` CLI | **NOT Configured / NOT Installed** | No `GEMINI_API_KEY` env var set; `gemini-api` binary not installed. Authenticated browser via GAB is the active zero-cost path. |
| **Telegram Integration** | Bot API (`https://api.telegram.org`) | **VERIFIED & LIVE** | Bot `@YTAIAnalyzerbot` ("YouTube channel Analyzer") verified via `getMe`; initial message delivered (`message_id: 2`). Token stored DPAPI-encrypted at `%LOCALAPPDATA%\YouTube_Audit\telegram.dpapi.json` (excluded from reports). |
| **Video Editing Apps** | DaVinci Resolve / CapCut / Premiere / Kdenlive / Shotcut / Blender | **NONE Detected** | Checked `Program Files`, `Program Files (x86)`, `Local\Programs`. |
| **Media CLI Tools** | `ffmpeg`, `ffprobe`, `yt-dlp`, `whisper`, `pandoc`, `wkhtmltopdf` | **NONE Detected** | Programmatic video assembly & PDF conversion currently rely on Node.js / Edge/Chrome headless PDF printing until FFmpeg/Python are installed. |
| **Plugins (Connected)** | `gdrive`, `ncbi`, `openalex`, `openfda` | Installed (not signed in) | Optional; not required for Phase 1. |

---

## 2. Installed Skills Audit (Instructions Read & Verified)

| Skill | Version | Actually Functional Now? | Requirements / Caveats |
|---|---|---|---|
| `gemini-video-analysis` | `1.1.0` | **Yes (via GAB live API)** | Uses `http://127.0.0.1:47891` + `%APPDATA%\gemini-autonomous-browser\agent-data\api-token.secret`. `Check-GeminiBrowser.ps1` exists and works. Caveat: `ffmpeg`/`ffprobe` missing locally for pre-checks/chunking. |
| `gemini-api-dev` | Plugin | Reference only (no API key) | Documents `gemini-helium`, `gemini-4-neon`, `gemini-3.8-flash-tts`, `gemini-nano-banana-3`, `lyria-4`, `gemini-omni-1.2-flash`. Needs `GEMINI_API_KEY` + Python/Node SDK to run programmatically. |
| `gemini-api-cli` | Plugin | **NOT Installed** | CLI binary `gemini-api` not installed. Use GAB browser routes instead for zero-cost authenticated access. |
| `educational-animation-skill` | `2.1.0` | **Yes (Web Speech fallback)** | Full HTML5/CSS3/JS/SVG `#000000` diagram engine works with zero install. `scripts/generate_voice_sync.py` (`edge-tts`) requires Python 3 + `edge-tts`, which are **NOT installed**. |
| `self-improving-skill-architect` | `1.0.0` | **Yes** | PowerShell 5.1 native. Memory store searched before Phase 1 execution. |
| `modern-web-guidance` | Plugin | **Yes** (with full `npx` path) | Requires `C:\Program Files\nodejs\npx.cmd` because Node is outside `PATH`. |
| `chrome-devtools` | Plugin | Available via MCP config | Uses `npx chrome-devtools-mcp@latest`; Node works via full path if configured. |

---

## 3. Additional Open-Source Tooling Recommendations (Dependency Report)

Prioritizing free, open-source, actively maintained tools for Phase 2+ (**none installed blindly during Phase 1**):

| Workflow Stage | Recommended Tool | License / Cost | Current Status | Install Method (Phase 2) |
|---|---|---|---|---|
| **YouTube Metadata / Authorized Downloads** | `yt-dlp` | Unlicense / Free | Missing | `winget install yt-dlp.yt-dlp` (inspect before running) |
| **Media Assembly & Audio Normalization** | `FFmpeg` + `ffprobe` | LGPL/GPL / Free | Missing | `winget install Gyan.FFmpeg` |
| **Local Runtime for Audio/ML Tools** | Python `3.12+` | PSF / Free | Missing (Store stub only) | `winget install Python.Python.3.12` |
| **Free Neural TTS + Word Timestamps** | `edge-tts` (cloud) / `Kokoro-82M` (offline) | LGPL / Apache 2.0 | Missing | `pip install edge-tts` or `kokoro` (after Python) |
| **Local Transcription / Subtitles** | `faster-whisper` / `WhisperX` | MIT / BSD / Free | Missing | `pip install faster-whisper` |
| **Competitor Scene/Pacing Analysis** | `PySceneDetect` | BSD / Free | Missing | `pip install scenedetect[opencv]` |
| **Programmatic Motion Graphics** | `HTML/SVG` (`educational-animation-skill`) / `Motion Canvas` / `Remotion` | MIT / Free (Remotion free for individuals/small teams) | **HTML/SVG Ready Now**; Node v26 ready for Motion Canvas/Remotion | `npm` project setup |
| **Math / Engineering Diagrams** | `Manim Community` | MIT / Free | Missing | `pip install manim` (after Python + FFmpeg) |
| **Desktop NLE (optional)** | `Kdenlive` or `DaVinci Resolve` (free tier) | GPL / Free | Missing | Optional manual review editor |
| **PDF Report Generation** | Headless Chrome / Edge (`--print-to-pdf`) | Free | **Available Now** | Zero install! Works directly from styled HTML reports. |
| **Thumbnail Generation** | Google Flow (authenticated) / SVG+Canvas | Included | **Available Now** | Automated via GAB `/api/flow/generate-image`. |
| **Quality Assurance** | `ffprobe` + HTML/JS automated checks | Free | `ffprobe` missing | Install with FFmpeg. |

### Key Environment Conclusions
1. **Phase 1 can execute 100% cleanly** using existing tools: live web research, built-in `browser` subagent, GAB (`NotebookLM` + `Gemini Web` + `Flow`), Node.js v26, Edge/Chrome headless PDF rendering, and live Telegram Bot API delivery.
2. **Phase 2 video production readiness** requires **3 trustworthy installs** (`FFmpeg`, `Python 3.12`, and `yt-dlp`) plus optional `edge-tts` / `faster-whisper` / `PySceneDetect`. Zero paid subscriptions are required to reach MVP production!
