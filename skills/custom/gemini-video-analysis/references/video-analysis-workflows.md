# Video Analysis Workflows, Session Recovery & Error Handling

## 1. Supported Analysis Modes

| Mode | When to Use | Required Focus | Server `verifier.ts` Check |
| :--- | :--- | :--- | :--- |
| `comprehensive` | General "analyse this video completely" | Subject, concepts, sequence, demos, visuals, text, timestamps, summary | `length >= 40` + `"summary"` substring |
| `educational` | Lectures, courses, revision | Concepts, definitions, formulas, worked examples, study notes | `length >= 40` **ONLY** |
| `technical` | Electronics, engineering, coding, labs | Components, tools, diagrams, procedures, mistakes, safety | `length >= 40` **ONLY** |
| `timeline` | Chronological breakdown | `MM:SS` timestamps, events, transitions, demos | `length >= 40` + `\b\d{1,2}:\d{2}\b` |
| `tutorial` | How-to guides | Prerequisites, step-by-step order, warnings, common mistakes | `length >= 40` **ONLY** |
| `critical` | Fact-checking / claim review | Claims vs visible evidence, contradictions, facts vs opinions | `length >= 40` **ONLY** |
| `qa` | Specific questions | Direct evidence-grounded answers | `length >= 40` **ONLY** |
| `transcription` | Spoken content extraction | Speech with timestamps (only claim complete if full speech observed) | `length >= 40` **ONLY** |

## 2. Video-Processing Verification Checklist (Agent-Side)

Do **not** treat `result.verified: true` alone as proof of completeness:
1. Confirm `task.state === "completed"` and `task.error` is null/absent.
2. Check `task.fileMetadata[0].ffprobeAvailable`: when `false` (`ffprobe` is currently missing on this host), duration/width/height/codec will be absent — do not invent them.
3. Inspect `result.missingRequirements` and `result.followUps`.
4. Verify content coverage against **every** requirement of the selected mode (e.g., opening through ending covered, worked examples explained for `educational`, components & faults for `technical`, exact timestamps for `timeline`, explicit caveat if audio could not be transcribed).
5. If incomplete or cut short, issue a follow-up in the same conversation via `POST /api/gemini/send-message` (`{ "text": "..." }`), wait for generation to settle (poll `GET /api/gemini/status` until `generating: false`), and extract `GET /api/gemini/latest-response`.

## 3. Session Recovery Workflow

1. Before launching a retry or follow-up, list active local sessions (`GET /api/sessions`) and recent tasks (`GET /api/tasks?limit=10`).
2. If a task already reached `uploading`, `processing`, or `generating` for the same file, **monitor that task instead of creating a duplicate**.
3. If the task completed (`task.result.sourceUrl` / `task.conversationId` populated) and only follow-up analysis is needed:
   - Call `POST /api/gemini/select-conversation` with `{ "id": "<conversationId>" }` (if not already open).
   - Send the targeted follow-up via `POST /api/gemini/send-message` with `{ "text": "..." }`.
4. If the app restarted or the conversation link is stale:
   - Check `GET /api/gemini/status` (`onGemini`, `authenticated`, `ready`).
   - Run `GET /api/gemini/conversations` to find the existing conversation by title, or inspect `GET /api/sessions` for persisted `geminiConversationId` values (`select-conversation` automatically falls back to direct `/app/{id}` navigation).
   - Only re-upload the video if the conversation cannot be recovered (`CONVERSATION_NOT_FOUND`) or Gemini confirms no attachment is present.

## 4. Long-Video Handling

1. Validate file size and readability first via `scripts/Check-GeminiBrowser.ps1 -VideoPath "<path>"` (`maxDirectUploadMb: 2048`).
2. Avoid unnecessary transcoding or splitting when the original file fits within limits.
3. If the file exceeds `2048 MB` (or Gemini Web rejects it):
   - Inform the user of the exact size/duration limitation.
   - Check whether `ffmpeg` is installed before proposing segmentation (currently **missing** on this host).
   - Split into logically ordered segments with `ffmpeg` only when authorized, preserving original timestamp offsets.
   - Analyse each segment sequentially and combine results into one coherent report; never silently discard portions.

## 5. Complete Error Recovery Matrix (All 21 `ErrorCodes` in `src/shared/errors.ts`)

| Code | Recoverable | Trigger / Meaning | Exact Action |
| :--- | :---: | :--- | :--- |
| `INVALID_INPUT` | No | Missing/invalid JSON field (`instructions`, `url`, `id`, `text`, `filePath`) or body > 10 MB | Fix request payload/field name and resubmit. |
| `UNAUTHORIZED` | No | Missing/invalid Bearer or `?token=` (`HTTP 401`, WS `1008`) | Verify token file exists at `%APPDATA%\gemini-autonomous-browser\agent-data\api-token.secret`; never guess or print token. |
| `FORBIDDEN_ACTION` | No/Yes | Sensitive prompt blocked server-side OR Gemini displaying manual confirmation/consent dialog | Stop immediately; ask user to review/confirm dialog manually in browser window. Never bypass. |
| `FILE_NOT_FOUND` | No | Local path does not exist | Confirm absolute path with user. |
| `FILE_NOT_ACCESSIBLE` | No | File lacks read permission (`R_OK`) | Report permission block; ask user to fix access. |
| `UNSUPPORTED_FILE_FORMAT` | No | Extension outside allowlist | Check `.mp4/.mov/.webm/.mkv/.avi`; request authorization before any conversion. |
| `FILE_TOO_LARGE` | No | Video exceeds `2048 MB` | Inform user; check `ffmpeg` availability before authorized splitting. |
| `BROWSER_NOT_READY` | Yes | Electron/Playwright page not initialized | Wait briefly and recheck `GET /api/browser/status`; restart app if persistent. |
| `CDP_CONNECTION_FAILED` | Yes | Playwright cannot attach to `127.0.0.1:9223` | Ask user to restart Gemini Autonomous Browser cleanly. |
| `AUTH_REQUIRED` | Yes | Not signed into Google/Gemini Web | Ask user to sign in manually in the browser window; recheck `/api/gemini/status`. |
| `GEMINI_UNAVAILABLE` | Yes | Gemini Web unreachable/erroring | Report error; wait/retry only with user confirmation. |
| `ELEMENT_NOT_FOUND` | Yes | Gemini UI selector changed (composer/button missing) | Inspect via `GET /api/browser/dom` or `POST /api/browser/screenshot` and report DOM change. |
| `UPLOAD_FAILED` | Yes | Upload control not located or upload rejected | Verify signed-in composer is visible; check DOM before retrying once (do not loop). |
| `PROCESSING_TIMEOUT` | Yes | Attachment stayed busy beyond `uploadTimeoutMs` (`300s`) | Check browser tab via screenshot/status first — video may have just finished processing! |
| `GENERATION_TIMEOUT` | Yes | Generation exceeded `generationTimeoutMs` (`600s`) | Check `GET /api/gemini/status` and `GET /api/gemini/latest-response` — partial/full output may already exist. |
| `EMPTY_RESPONSE` | Yes | No model response text found after waiting | Capture screenshot (`POST /api/browser/screenshot`) / DOM check to see if Gemini errored or showed a dialog. |
| `INCOMPLETE_RESPONSE` | Yes | Response ended early or cut off | Send targeted continuation prompt via `POST /api/gemini/send-message` in same conversation. |
| `CONVERSATION_NOT_FOUND` | Yes | Direct `/app/{id}` redirect failed | Call `GET /api/gemini/conversations` to pick valid ID or start a new conversation. |
| `TASK_NOT_FOUND` | No | Invalid `{id}` (`HTTP 404`) | Verify task ID from `GET /api/tasks`. |
| `TASK_CANCELLED` | No | Cancelled via `POST /api/tasks/{id}/cancel` | Start a new task only if explicitly requested. |
| `INTERNAL_ERROR` | No | Unexpected app/Playwright exception (`HTTP 500`) | Report exact error message and state; do not fabricate results or blindly loop. |

### Non-App Health Failure
- **`/health` unreachable**: Launch the app with `C:\Program Files\nodejs` added to `PATH` (see `api-integration.md`) or ask the user to start it.
