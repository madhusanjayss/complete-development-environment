# Gemini Autonomous Browser

A dedicated **Electron + Chromium + Playwright + TypeScript** desktop browser and autonomous multimodal analysis agent that operates your **authenticated Gemini Web account** directly (`https://gemini.google.com/`).

No Gemini Developer API key or separately billed API account is used.

## Architecture

1. **System A — Dedicated Chromium Browser (`src/main/`, `src/browser-engine/`)**
   - Persistent Chromium partition (`persist:gemini-autonomous-browser`) for manual Google login preservation.
   - Playwright attached over localhost-only CDP (`127.0.0.1:9223`).
   - Dynamic locator-first interaction, compact DOM inspector, accessibility tree snapshots, and MutationObserver change tracking.
2. **System B — Gemini Multimodal Controller (`src/gemini/`, `src/multimodal/`)**
   - Auth detection, conversation creation/listing/selection, dynamic file upload & processing wait, generation monitoring, and incremental latest-response extraction.
   - File validation with optional `ffprobe` metadata extraction (duration, resolution, codec).
3. **System C — Autonomous Task Orchestrator & Agent API (`src/orchestrator/`, `src/api/`)**
   - Persistent task state machine (`queued` -> `preparing` -> `validating_file` -> `opening_gemini` -> `uploading` -> `processing` -> `submitting_prompt` -> `generating` -> `extracting` -> `verifying` -> `completed` / `failed` / `cancelled`).
   - Tailored prompts for `comprehensive`, `educational`, `technical`, `timeline`, `tutorial`, `critical`, `qa`, and `transcription` modes.
   - Authenticated localhost-only HTTP API (`http://127.0.0.1:47891`) + WebSocket (`/ws`) + OpenAPI spec (`/api/openapi.json`).

## Getting Started

```powershell
# Install dependencies
npm install

# Typecheck & compile
npm run build

# Run unit tests
npm test

# Launch the desktop browser
npm start
```

### Security Notes
- The API binds exclusively to `127.0.0.1` and requires the bearer token stored in `<userData>/agent-data/api-token.secret`.
- Renderer processes run with `contextIsolation: true`, `nodeIntegration: false`, and `sandbox: true`.
- Google passwords, cookies, and session tokens are never requested, extracted, or exposed to external agents.
