# Channel Narration Template — `Sadaltager` Expressive Workflow

Use this reusable template for every future *The Bottleneck Ledger* script (and `educational-animation-skill` narration manifest).

---

## 1. Locked Voice Configuration

```yaml
model: gemini-3.8-flash-tts
voice_id: Sadaltager
ui_speaker_label: "Speaker 1 - Sadaltager"
ui_baseline_style: Narration
language: en-US
gender: Masculine (verified)
fallback_engine_if_no_key: edge-tts (en-US-AndrewNeural, per-beat rate/pitch/pause modulation)
```

---

## 2. Segment Blueprint Table (20–25 Min Episodes)

Break scripts into **8–12 speech blocks** (1 beat / emotional turn per block) so `Sadaltager` shifts highs, lows, warmth, and tempo naturally:

| Block | Narrative Beat | Pitch Curve | Pace | `speech_metadata.style` / `< > + Expression` Prompt | Inline Tags |
|---:|---|---|---|---|---|
| 01 | Opening Hook | Mid → High → Low | Moderate | `Narration — warm, intelligent documentary host; open with bright upward curiosity, then slow and drop low with knowing weight; natural human breath.` | `<breath>`, `<short pause>` |
| 02 | Paradox / Contrast | Mid → Soft Low | Moderate → Slow | `Narration — understated, conversational; crisp brisk list, then drop pitch low with quiet intrigue.` | `<short pause>`, `<sigh>` |
| 03 | Technical Core | Balanced Mid | Steady (~148 WPM) | `Narration — calm, authoritative, clear articulation on numbers and acronyms; pleasant long-form warmth, zero robotic stiffness.` | `<breath>` |
| 04 | Suspense Build | Low chest | Slow, tight | `Narration — hushed restraint, lowered resonance, deliberate tension; let silence do the work, no exaggerated whisper.` | `<breath>`, `<short pause>` |
| 05 | Breakthrough / Twist | High lift | Brisk, dynamic | `Narration — lifted energy, crisp upward peaks on key metrics, genuine human wonder without shouting.` | `<gasp>`, `<short pause>` |
| 06 | Human Impact | Soft Mid-Low | Unhurried | `Narration — sincere, empathetic, reflective warmth honoring the real people behind the engineering.` | `<sigh>`, `<short pause>` |
| 07 | Chapter Payoff | Warm Low | Grounded | `Narration — composed, cinematic finality; drop gently down to a satisfying resonant close.` | `<breath>`, `<short pause>` |

---

## 3. Ready-to-Use Google AI Studio Playground Pattern

For each row in the table above, click **`+ Add speech block`**:
1. Select **`Speaker 1 - Sadaltager`**.
2. Keep style dropdown on **`Narration`**.
3. Open **`< > + Expression`** and paste the **Turn-Level Style** (never paste it into the spoken text box!).
4. Paste the **clean verbatim transcript** containing ONLY spoken words + selective inline `< >` tags (`<breath>`, `<short pause>`, `<sigh>`, `<gasp>`, `<laugh>`).

### API / `interactions.create` Equivalent (`google-genai >= 3.8.0`)

```json
{
  "model": "gemini-3.8-flash-tts",
  "input": [
    {
      "type": "text",
      "text": "<breath> Have you ever wondered why the most powerful AI chips on Earth <short pause> depend on a factory almost nobody has ever heard of?",
      "annotations": [
        {
          "type": "speech_metadata",
          "speaker": "Sadaltager",
          "style": "Narration — warm, intelligent documentary host; open with bright upward curiosity, then slow and drop low with knowing weight; natural human breath, zero newsreader stiffness."
        }
      ]
    }
  ]
}
```

---

## 4. Technical Guardrails & Pre-Export QA Checklist

- [ ] `Speaker 1 - Sadaltager` locked across every block (no accidental voice switch).
- [ ] **Chunk duration rule:** Each generation call is **`1.5 to 3.0 minutes` (`~220–445` spoken words)** — zero 1–2 line micro-clips.
- [ ] Zero stage directions (`"Say happily:"`, `"[excited]"`) inside the verbatim spoken text.
- [ ] Contrast present: at least one **High** energy/curiosity lift and one **Low** grounded/suspense drop per chapter.
- [ ] Inline tags used sparingly (`1–2` per block max, never spam).
- [ ] Pronunciation verified on proper nouns, chemical terms, acronyms (`C-T-E`, `Nitto Boseki`, `Koriyama`, `0.091 dB/km`).
- [ ] Raw audio exported cleanly (`WAV` preferred) before final `-14 LUFS` YouTube mastering.
- [ ] If using `edge-tts` fallback (`en-US-AndrewNeural`), apply per-beat `rate`/`pitch`/pause swings and clearly mark the output file as `EDGE_FALLBACK`.
