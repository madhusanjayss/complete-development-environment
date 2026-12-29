# Emotional Annotation & TTS Adaptation Template

Use this template when converting a canonical documentary script into **engine-safe voice-generation payloads** or registering a new user-approved vocal expression tag.

---

## 1. Canonical Script Segment (Layer 1 — Authoring Master)

```markdown
<curious>Okay... but seriously, why doesn't a bigger engine always make a faster car?</curious>

<short_pause/>

<explaining>Past a certain point, you're not fighting horsepower anymore. You're fighting heat, traction, and weight.</explaining>

<amused>Turns out, slapping a giant turbo onto everything doesn't magically beat physics.</amused>

<dramatic_pause/>

<softly>And that exact trade-off shows up inside modern computing, too.</softly>
```

---

## 2. Gemini 3.8 TTS Payload (Layer 2 — `gemini-3.8-flash-tts`, Speaker: `Sadaltager`)

Keep sustained acting direction in `speech_metadata.style` (**outside** verbatim `text`). Keep only verified inline vocal events (`<short pause>`, `<breath>`, `<sigh>`, `<laugh>`) inside `text`.

```json
{
  "model": "gemini-3.8-flash-tts",
  "response_format": { "type": "audio", "mime_type": "audio/wav" },
  "segments": [
    {
      "id": "seg_01",
      "text": "Okay... but seriously, why doesn't a bigger engine always make a faster car? <short pause>",
      "annotations": [
        {
          "type": "speech_metadata",
          "speaker": "Sadaltager",
          "style": "curious, warm, slight upward intrigue, natural masculine conversational documentary narrator"
        }
      ]
    },
    {
      "id": "seg_02",
      "text": "Past a certain point, you're not fighting horsepower anymore. You're fighting heat, traction, and weight.",
      "annotations": [
        {
          "type": "speech_metadata",
          "speaker": "Sadaltager",
          "style": "clear engaging teacher, crisp calm pacing, approachable"
        }
      ]
    },
    {
      "id": "seg_03",
      "text": "Turns out, slapping a giant turbo onto everything doesn't magically beat physics.",
      "annotations": [
        {
          "type": "speech_metadata",
          "speaker": "Sadaltager",
          "style": "amused, subtle dry smile in voice, relaxed warmth"
        }
      ]
    },
    {
      "id": "seg_04_silence",
      "silence_ms": 1000
    },
    {
      "id": "seg_05",
      "text": "And that exact trade-off shows up inside modern computing, too.",
      "annotations": [
        {
          "type": "speech_metadata",
          "speaker": "Sadaltager",
          "style": "soft, gentle, reflective warm close"
        }
      ]
    }
  ]
}
```

---

## 3. Free Local Fallback Payload (`edge-tts` — `en-US-AndrewNeural`)

Strip **all** XML tags before synthesis. Emulate emotional arcs with per-beat `rate`, `pitch`, `volume`, and explicit silence padding. Label output honestly as `edge-tts` (`en-US-AndrewNeural`), never `Sadaltager`.

| Segment | Clean Spoken Text (0 Tags) | `rate` | `pitch` | `volume` | Trailing Gap |
| :--- | :--- | :---: | :---: | :---: | :---: |
| `seg_01` | `Okay... but seriously, why doesn't a bigger engine always make a faster car?` | `+0%` | `+2Hz` | `+0%` | `450ms` |
| `seg_02` | `Past a certain point, you're not fighting horsepower anymore. You're fighting heat, traction, and weight.` | `-2%` | `+0Hz` | `+0%` | `300ms` |
| `seg_03` | `Turns out, slapping a giant turbo onto everything doesn't magically beat physics.` | `+1%` | `+1Hz` | `+0%` | `1000ms` |
| `seg_05` | `And that exact trade-off shows up inside modern computing, too.` | `-8%` | `-2Hz` | `-10%` | `500ms` |

> **Word-Preservation Check:** Verify spoken words in Layer 2 match Layer 1 verbatim (excluding tags).

---

## 4. Custom Tag Registration Card (For Self-Improvement)

Copy and fill when adding a verified new emotional tag from user feedback:

```markdown
- **Tag:** `<new_tag>` (`wrapper` | `self-closing event`)
- **Family:** `[Curiosity | Excitement | Surprise | Humour | Seriousness | Suspense | Explanation | Reflection | Vocal Event]`
- **Vocal Mechanics:** `[pitch, pace, breath, energy]`
- **When to Use:** `[Exact narrative context]`
- **When NOT to Use / Restraint Budget:** `[Cap per 10 min]`
- **Gemini 3.8 TTS Mapping:** `[speech_metadata.style phrase or verified inline tag]`
- **edge-tts Mapping:** `[rate / pitch / volume / silence]`
- **Canary Test Status:** `[UNTESTED | PASS (date + engine) | FAIL (reason)]`
```
