---
name: gemini-video-analysis
description: Autonomously analyse video files using the user's authenticated Google AI Studio (primary, with System Instructions, Structured Outputs, and 4-tab parallel batching) and Gemini Web (automatic fallback on token/quota limits and optional Stage-2 story/guidance synthesis) through the Gemini Autonomous Browser.
---

# Gemini Video Analysis (AI Studio Primary + Gemini Web Fallback)

Use the running **Gemini Autonomous Browser** desktop application (`http://127.0.0.1:47891`) as the primary execution environment whenever a user requests video understanding or analysis.

## Provider Strategy (Default)

1. **Primary — Google AI Studio (`aistudio.google.com/prompts/new_chat`)**:
   - Uses concise **System Instructions** and **Structured Outputs** JSON schemas (`propertyOrdering`) to minimize tokens and speed up downstream parsing.
   - Caches results locally by `(filePath, size, mtime, mode, instructions, schema)` so unchanged repeat runs cost **0 tokens**.
   - Supports **up to 4 videos in parallel across 4 dedicated browser tabs** via `/api/tasks/batch`.
2. **Automatic Fallback — Gemini Web (`gemini.google.com/app`)**:
   - Automatically kicks in when Google AI Studio reports a token, quota, rate limit (`429`), or reaches `tokenLimitThreshold` (default `900,000` tokens).
3. **Optional Stage 2 — Feed AI Studio Output → Gemini Web Synthesis**:
   - When the user wants a cohesive story, study guide, or actionable guidance to drive downstream work, call `/api/pipeline/analyze-and-synthesize` (or pass `synthesizeWithGeminiWeb: true`). Only the compact structured output from AI Studio is sent to Gemini Web (saving massive tokens and time).

## When to Activate

Activate automatically whenever the user asks to:
- Analyse, explain, watch, or summarize a video, lecture, tutorial, recording, or experiment.
- Batch-analyse multiple videos in parallel (automatically uses up to 4 tabs).
- Identify components, procedures, visual elements, on-screen text, or technical mistakes in a video.
- Extract timestamps, convert lectures into study notes, or turn AI Studio output into a story/action guide via Gemini Web.

Do **not** activate merely because the word "video" appears in an unrelated context.

## Security & Authentication Rules

- **Never** invent, hardcode, print, or log the local Bearer API token.
- Read the token dynamically from `%APPDATA%\gemini-autonomous-browser\agent-data\api-token.secret`.
- **Never** extract Google cookies, passwords, or session tokens.
- Never auto-click policy/rights consent modals (e.g., Gemini's "A reminder about creating videos" dialog) without user approval.

## Operational Workflow

1. **Check live API health**: `GET http://127.0.0.1:47891/health`
2. **Check provider status**:
   - `GET http://127.0.0.1:47891/api/aistudio/status` (checks auth, live token count, limit status)
   - `GET http://127.0.0.1:47891/api/gemini/status` (fallback & synthesis status)
   - `GET http://127.0.0.1:47891/api/pool/status` (checks active/max parallel tabs, default `4`)
3. **Execute analysis**:
   - **Single video (auto AI Studio → Gemini fallback)**: `POST /api/aistudio/analyze`
   - **Single video + Gemini Web story/guidance synthesis**: `POST /api/pipeline/analyze-and-synthesize`
   - **Multiple videos (up to 4 parallel tabs)**: `POST /api/tasks/batch`
   - **Direct Gemini Web only**: `POST /api/tasks/create`
4. **Verify & return**:
   - Return structured JSON/findings (preserving `MM:SS` timestamps), note `providerUsed` (`ai_studio`, `gemini_web`, or `cache`), `tokensUsed`, any `fallbackReason`, and the `synthesis` narrative if requested.
   - Distinguish directly observed video content from inference.

## Reference Guides

- [api-integration.md](references/api-integration.md) — Exact endpoints, payloads, PowerShell examples, and WebSocket events.
- [video-analysis-workflows.md](references/video-analysis-workflows.md) — Mode selection, long-video handling, and failure handling.
- [prompt-templates.md](references/prompt-templates.md) — Prompt templates for each analysis mode.
