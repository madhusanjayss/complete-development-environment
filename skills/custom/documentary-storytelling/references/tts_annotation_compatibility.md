# TTS Annotation Compatibility & Voice-Generation Layer

Canonical documentary scripts use **descriptive human-readable annotations** (`<curious>`, `<playful_chuckle>`, `<lower_voice>`, `<short_pause/>`) so writers and directors can read emotional intent at a glance.

> **Critical Rule:** **Never assume a TTS engine understands XML-style emotional tags.** Sending unsupported `<curious>` or `<confident_emphasis>` tags raw inside spoken text causes engines to either **speak the tag names aloud**, ignore them awkwardly, or fail validation.

Always maintain a **two-layer separation**:
1. **Layer 1 — Canonical Script:** Creative master document with full descriptive tags (human-readable, engine-agnostic).
2. **Layer 2 — Engine Render Payload:** Deterministic translation into the exact controls supported by the chosen TTS engine, preserving 100% of spoken words.

---

## 1. Engine Compatibility Matrix (Verified vs. Test-Required)

| Engine / Tier | Voice Profile | Descriptive Wrapper Tags (`<curious>`, `<excited>`) | Verified Inline Controls | Sustained Emotion / Style Control | Status |
| :--- | :--- | :--- | :--- | :--- | :--- |
| **`gemini-3.8-flash-tts`** / **`gemini-3.8-flash-lite-tts`** *(Primary Production)* | `Sadaltager` *(verified masculine narrator)* | **NO — DO NOT put inside transcript `text`!** Move to `speech_metadata.style` | `<laugh>`, `<sigh>`, `<cough>`, `<breath>`, `<short pause>`, pipe backchannels (`\|mhm\|`) — *avoid SFX tags* | `annotations: [{"type": "speech_metadata", "speaker": "Sadaltager", "style": "..."}]` (OUTSIDE transcript `text`) | Verified via `gemini-api-dev` migration spec & workspace LL-011 *(requires API key)* |
| **`edge-tts`** *(Free Local Fallback)* | `en-US-AndrewNeural` / `en-US-AndrewMultilingualNeural` / `en-GB-RyanNeural` | **NO — strip before synthesis** | None in plain text; SSML `<break time="..."/>` & `<prosody>` support varies by `edge-tts` version — **smoke-test first** | Per-beat `rate`, `pitch`, `volume` + inter-clip silence padding | Free fallback *(never mislabel output as `Sadaltager`)* |
| **Azure Neural TTS / Cloud SSML** | Masculine documentary neural voice | **NO — strip or translate** | Standard SSML (`<break time="450ms"/>`, `<prosody>`, `<emphasis>`) | `<mstts:express-as style="...">` only on supported voices — verify voice capabilities list | Test per voice before production |
| **ElevenLabs / Voice-Cloning APIs** | Consistent masculine narrator clone | **NO — strip** (varies by model version) | Check current model docs; punctuation + pause cues are safest baseline | Stability / style / similarity sliders + prompt context | Verify model version before production |
| **Kokoro-82M / Web Speech API** | Default English masculine voice | **NO — strip all tags** | Plain punctuation + sentence chunking + silence timers (Web Speech: guard `pause()`/`resume()` with `.speaking`) | Rate / pitch adjustments per sentence | Local/browser preview fallback |

> **Gemini 3.8 TTS Audio Format Note (Verified):** Unary calls default to `audio/wav` (RIFF header included — do not double-wrap). Streaming calls default to headerless `audio/l16`. Always keep `"speaker"` populated inside `speech_metadata` on every turn in multi-speaker requests.

---

## 2. Canonical Tag -> TTS Translation Table

Use this dictionary to map Layer 1 documentary annotations into Layer 2 engine controls without losing meaning or speaking tag text aloud.

| Canonical Tag | `gemini-3.8-flash-tts` (`speech_metadata.style` + inline) | `edge-tts` Fallback (`rate` / `pitch` / `break`) | Plain-Text / Fallback Handling |
| :--- | :--- | :--- | :--- |
| `<curious>...</curious>` | Style: `"curious, warm, slight upward intrigue, conversational"` | `rate="+0%"`, `pitch="+2Hz"` | Strip tag; keep `?` and phrasing |
| `<intrigued>...</intrigued>` | Style: `"intrigued, leaning in, measured warm curiosity"` | `rate="-4%"`, `pitch="+1Hz"` | Strip tag; add brief lead pause |
| `<questioning>...</questioning>` | Style: `"lightly skeptical, crisp questioning inflection"` | `rate="-2%"`, `pitch="+2Hz"` | Strip tag; keep `?` |
| `<thoughtful>...</thoughtful>` | Style: `"thoughtful, unhurried, reflective calm"` | `rate="-6%"`, `pitch="-1Hz"` | Strip tag; keep `,` / `...` |
| `<excited>...</excited>` | Style: `"genuinely excited, bright energy, brisk natural pace"` | `rate="+6%"`, `pitch="+3Hz"` | Strip tag; keep punchy rhythm |
| `<enthusiastic>...</enthusiastic>` | Style: `"warm, enthusiastic storyteller, lively smile in voice"` | `rate="+4%"`, `pitch="+2Hz"` | Strip tag |
| `<energetic>...</energetic>` | Style: `"energetic, confident momentum, crisp articulation"` | `rate="+6%"`, `pitch="+2Hz"` | Strip tag |
| `<animated>...</animated>` | Style: `"animated, expressive pitch movement, conversational warmth"` | `rate="+5%"`, `pitch="+3Hz"` | Strip tag |
| `<surprised>...</surprised>` | Style: `"surprised, natural lift, slight pause before key reveal"` | `rate="+3%"`, `pitch="+3Hz"` | Strip tag; slight lead pause |
| `<astonished>...</astonished>` | Style: `"astonished, genuine wonder, wide contrast on stressed words"` | `rate="-2%"`, `pitch="+3Hz"` | Strip tag; `350ms` lead pause |
| `<amazed>...</amazed>` | Style: `"amazed, warm awe, airy lift"` | `rate="-4%"`, `pitch="+2Hz"` | Strip tag |
| `<gasp>` | Inline: `<breath>` *(test `<gasp>` on canary clip before using)* | Drop or `250ms` lead pause | Strip tag |
| `<amused>...</amused>` | Style: `"amused, subtle dry smile in voice, relaxed warmth"` | `rate="+1%"`, `pitch="+1Hz"` | Strip tag |
| `<chuckle>` / `<playful_chuckle>` | Inline: `<laugh>` + style: `"playful, warm light chuckle, conversational"` *(or strip inline `<laugh>` if subtle smile suffices)* | Strip tag; `rate="+2%"`, `pitch="+1Hz"` | Strip tag |
| `<laugh>` | Inline: `<laugh>` *(verified Gemini 3.8 inline tag)* | Strip tag | Strip tag |
| `<teasing>...</teasing>` | Style: `"lightly teasing, wry conversational warmth"` | `rate="+0%"`, `pitch="+1Hz"` | Strip tag |
| `<serious>...</serious>` | Style: `"serious, grounded, lower-mid pitch, steady deliberate pace"` | `rate="-5%"`, `pitch="-2Hz"` | Strip tag |
| `<firm>...</firm>` | Style: `"firm, crisp clarity, calm certainty"` | `rate="-3%"`, `pitch="-2Hz"` | Strip tag |
| `<confident>...</confident>` | Style: `"confident, relaxed authority, even cadence"` | `rate="-2%"`, `pitch="-1Hz"` | Strip tag |
| `<confident_emphasis>...</confident_emphasis>` | Style: `"confident, weighty emphasis on key phrase, steady build"` | `rate="-5%"`, `pitch="-2Hz"` | Strip tag; slight pre-pause |
| `<authoritative>...</authoritative>` | Style: `"calm authoritative documentary narrator, unhurried weight"` | `rate="-7%"`, `pitch="-3Hz"` | Strip tag |
| `<whisper>...</whisper>` | Style: `"soft intimate whisper, close-mic, quiet tension"` | `volume="-20%"`, `rate="-6%"`, `pitch="-2Hz"` | Strip tag |
| `<lower_voice>...</lower_voice>` | Style: `"lower voice, intimate insider tone, calm focus"` | `volume="-8%"`, `rate="-5%"`, `pitch="-3Hz"` | Strip tag |
| `<low_intense>...</low_intense>` | Style: `"low intense focus, quiet suspense, measured pace"` | `rate="-8%"`, `pitch="-3Hz"` | Strip tag; `500ms` pre-pause |
| `<conversational>...</conversational>` | Style: `"warm natural conversational documentary narrator"` | `rate="+0%"`, `pitch="+0Hz"` | Strip tag |
| `<explaining>...</explaining>` | Style: `"clear engaging teacher, crisp pacing, approachable"` | `rate="-2%"`, `pitch="+0Hz"` | Strip tag |
| `<emphasis>` / `<emphatic>` | Style: `"clear strong emphasis on target phrase"` *(pair with plain pause before phrase)* | `rate="-4%"`, `volume="+8%"` | Strip tag; optional pre-pause |
| `<slight_emphasis>` | Style: `"gentle natural stress on key contrast word"` | Keep baseline; rely on phrasing | Strip tag |
| `<reflective>...</reflective>` | Style: `"reflective, warm, unhurried downward contour"` | `rate="-7%"`, `pitch="-2Hz"` | Strip tag |
| `<softly>...</softly>` | Style: `"soft, gentle, warm quiet close"` | `volume="-10%"`, `rate="-8%"`, `pitch="-2Hz"` | Strip tag |
| `<inspired>...</inspired>` | Style: `"quietly inspired, hopeful warmth, open cadence"` | `rate="-4%"`, `pitch="+1Hz"` | Strip tag |
| `<strained>...</strained>` | Style: `"slightly strained effortful rhythm mimicking tedious work"` | `rate="-6%"`, `pitch="-1Hz"` | Strip tag |
| `<frustrated>...</frustrated>` | Style: `"mild relatable exasperation, human conversational push"` | `rate="+3%"`, `pitch="+2Hz"` | Strip tag |
| `<sigh>` | Inline: `<sigh>` *(verified Gemini 3.8 inline tag)* | Strip tag; `300ms` gap | Strip tag |
| `<breath>` | Inline: `<breath>` *(verified Gemini 3.8 inline tag)* | Strip tag; `200ms` gap | Strip tag |
| `<short_pause/>` | Inline: `<short pause>` *(note space, no underscore/slash!)* | `450ms` silence gap | Blank line / `...` |
| `<pause/>` | Inline: `<short pause>` or segment break (`~700ms` audio pad) | `750ms` silence gap | Paragraph break |
| `<dramatic_pause/>` | Segment split + `900–1300ms` true audio silence *(most reliable!)* | `1100ms` silence gap | Paragraph break |

> **Important Syntax Detail for `gemini-3.8-flash-tts`:** Use `<short pause>` (space, not underscore) for Gemini 3.8 inline pauses, and verify any untested tag (like `<gasp>` or `<chuckle>`) via the canary test below before batch rendering a 25-minute documentary.

---

## 3. Pre-Production Conversion Algorithm

When turning a canonical script into TTS input:

1. **Parse into beat segments** — Split on emotional shifts and pause tags (`<dramatic_pause/>`, `<pause/>`).
2. **Extract style vs. spoken text** — Move wrapper tag meanings into the engine's metadata/prosody layer (`speech_metadata.style` for Gemini 3.8, `rate`/`pitch`/`volume` for `edge-tts`).
3. **Map point-in-time events** — Keep only verified inline events (`<breath>`, `<sigh>`, `<laugh>`, `<short pause>` for Gemini 3.8). Convert `<dramatic_pause/>` to an explicit silence buffer between segments for exact timing control.
4. **Strip every remaining unknown `<...>` tag** — Run a regex audit confirming zero leftover unknown XML/angle-bracket tags remain in the spoken text.
5. **Verify word preservation** — Compare stripped spoken word tokens between Layer 1 and Layer 2. Only annotation tags should differ — zero dropped or altered words.
6. **Lock voice identity** — Keep the exact same speaker/voice ID across every segment of a documentary (`Sadaltager` on Gemini 3.8; `en-US-AndrewNeural` on `edge-tts` fallback). Do not let one chunk silently switch speakers or pitch baselines.
7. **Batch chunk duration rule (MANDATORY)** — Always generate **`1.5 to 3.0 minutes` of audio (`~220–445` spoken words @ ~148 WPM)** per generation call, NOT 1-line or 2-line micro-clips. Combine adjacent short scenes into cohesive emotional chunks.

---

## 4. Unknown-Tag Canary Test Checklist (Before Long-Form Renders)

Before generating a full 10–30 minute documentary voiceover:

- [ ] Render **15–25 seconds** covering at least: 1 untagged baseline line, 1 `<short_pause/>`, 1 inline event (e.g., `<breath>` or `<laugh>`), 1 emotional shift, and 1 emphatic reveal.
- [ ] **Listen check:** Confirm zero tag names (e.g., *"curious"*, *"slash emphatic"*, *"short pause"*) are spoken aloud.
- [ ] **Voice check:** Confirm consistent masculine narrator timbre and room tone across segment boundaries.
- [ ] **Timing check:** Confirm pause lengths feel natural — not clipped (`<150ms`) or awkwardly dead (`>2s`).
- [ ] **Honesty check:** Record exact engine + voice name used in production metadata. Never label fallback audio as `Sadaltager`.
