# Video Analysis Workflows

## Supported Analysis Modes

| Mode | When to Use | Required Focus |
|---|---|---|
| `comprehensive` | General "analyse this video completely" requests | Subject, major concepts, sequence, demonstrations, visuals, on-screen text, timestamps, final summary |
| `educational` | Lectures, courses, revision | Concepts, definitions, formulas, examples, key lessons, study notes |
| `technical` | Electronics, engineering, coding, lab demos | Components, tools, diagrams, procedures, technical mistakes, safety notes |
| `timeline` | Chronological breakdown | `MM:SS` timestamps, events, transitions, demonstrations |
| `tutorial` | How-to guides | Step-by-step instructions, prerequisites, warnings, common mistakes |
| `critical` | Fact-checking or reviewing claims | Claims vs visible evidence, contradictions, facts vs opinions |
| `qa` | Specific questions about a video | Direct evidence-grounded answers |
| `transcription` | Spoken content extraction | Available spoken content with timestamps and explanation (only claim complete if full speech observed) |

## Long-Video Handling

1. Inspect file size and duration before uploading (the browser config defaults to `maxDirectUploadMb: 2048`).
2. Avoid unnecessary transcoding or splitting when the original file fits within Gemini Web's limits.
3. If the video exceeds applicable limits:
   - Inform the user of the exact size/duration limitation.
   - Split into logically ordered segments with `ffmpeg` only when authorized, preserving original timestamp offsets.
   - Analyse each segment sequentially and combine results into one coherent report.
   - Never silently discard portions or claim full analysis if only part of the video was processed.

## Failure Handling

- **Health check fails**: Tell the user Gemini Autonomous Browser is not running on `http://127.0.0.1:47891` and ask them to launch it with `npm.cmd start`.
- **401 Unauthorized**: Verify the bearer token file path and never guess or invent tokens.
- **`authenticated: false`**: Ask the user to sign in manually in the Gemini Autonomous Browser window.
- **`UPLOAD_FAILED` / `PROCESSING_TIMEOUT` / `GENERATION_TIMEOUT`**: Report the exact error code and state; do not silently retry an operation that may already have succeeded.
