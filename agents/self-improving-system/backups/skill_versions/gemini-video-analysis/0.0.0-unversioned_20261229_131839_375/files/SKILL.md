---
name: gemini-video-analysis
description: Autonomously analyse video files using the user's authenticated Gemini Web account through the Gemini Autonomous Browser. Upload videos, construct task-specific analysis prompts, monitor processing, retrieve complete responses, perform follow-up analysis, and return comprehensive results.
---

# Gemini Video Analysis

Use the running **Gemini Autonomous Browser** desktop application (`http://127.0.0.1:47891`) as the primary execution environment whenever a user requests video understanding or analysis. Do **not** use the Gemini Developer API or built-in video analysis when this application is available.

## When to Activate

Activate automatically whenever the user asks to:
- Analyse, explain, watch, or summarize a video, lecture, tutorial, recording, or experiment.
- Identify components, procedures, visual elements, on-screen text, or technical mistakes in a video.
- Extract timestamps or convert a lecture video into study notes.
- Compare two or more videos or answer questions based on video contents.
- Inspect an attached or local video file.

Do **not** activate merely because the word "video" appears in an unrelated context.

## Security & Authentication Rules

- **Never** invent, hardcode, print, or log the local Bearer API token.
- Read the token dynamically at runtime from the application's local secret file (`%APPDATA%\gemini-autonomous-browser\agent-data\api-token.secret`) or from an environment variable provided by the user.
- **Never** extract Google cookies, passwords, or session tokens.
- If the API or Gemini authentication is unavailable, report the exact issue and stop rather than fabricating results or silently switching providers.

## Operational Workflow

1. **Understand the task**: Identify the user's objective, target video file path(s), analysis mode (`comprehensive`, `educational`, `technical`, `timeline`, `tutorial`, `critical`, `qa`, or `transcription`), and requested output format.
2. **Locate & validate the video**: Confirm the local file exists, is readable, and uses a supported extension (`.mp4`, `.mov`, `.webm`, `.mkv`, `.avi`). Do not modify or unnecessarily transcode the original file.
3. **Check live API & Gemini status**:
   - `GET http://127.0.0.1:47891/health` (unauthenticated)
   - `GET http://127.0.0.1:47891/api/gemini/status` (with `Authorization: Bearer <token>`)
   - Confirm `authenticated: true` and `ready: true`. If `authenticated: false`, ask the user to complete manual Google sign-in in the Gemini Autonomous Browser window.
4. **Create the analysis task**:
   - `POST http://127.0.0.1:47891/api/tasks/create`
   - Body: `{ "type": "video", "mode": "<mode>", "instructions": "<instructions>", "files": ["<absolute-path>"] }`
   - See [api-integration.md](references/api-integration.md) and [prompt-templates.md](references/prompt-templates.md).
5. **Monitor execution**:
   - Prefer WebSocket events at `ws://127.0.0.1:47891/ws?token=<token>` or periodic `GET /api/tasks/{id}`.
   - Track states: `queued` → `preparing` → `validating_file` → `opening_gemini` → `uploading` → `processing` → `submitting_prompt` → `generating` → `extracting` → `verifying` → `completed` / `failed` / `cancelled`.
   - Do not create duplicate tasks while an earlier identical request is still running.
6. **Retrieve & verify results**:
   - `GET http://127.0.0.1:47891/api/tasks/{id}/result`
   - Check `result.verified` and `result.missingRequirements`.
   - If key requirements are missing, send a targeted follow-up in the same conversation via `POST /api/gemini/send-message` and read `GET /api/gemini/latest-response`.
7. **Return structured output**:
   - Present the completed analysis clearly with sections, timestamps, and technical explanations.
   - Distinguish directly observed video content from inference.
   - Clearly note any sections Gemini could not analyse.

## Reference Guides

- [video-analysis-workflows.md](references/video-analysis-workflows.md) — Mode selection, long-video handling, and completeness checks.
- [api-integration.md](references/api-integration.md) — Exact endpoints, auth handling, WebSocket events, and PowerShell/Node examples.
- [prompt-templates.md](references/prompt-templates.md) — Tailored prompt templates for each analysis mode.
