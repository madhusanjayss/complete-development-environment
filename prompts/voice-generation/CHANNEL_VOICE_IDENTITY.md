# Permanent Channel Voice Identity — *The Bottleneck Ledger*

**Last Updated:** 2026-12-29  
**Selection Authority:** Explicit user directive locking **`Sadaltager`** + expressive human-voice prosody (confirmed via Google AI Studio Playground screenshot: `Speaker 1 - Sadaltager`, style `Narration`, `< > + Expression`).

---

## 1. Permanent Primary Voice Identity (Google AI Studio / Gemini TTS)

- **Voice Name / ID:** **`Sadaltager`** (`Speaker 1 - Sadaltager`)
- **Model ID:** **`gemini-3.8-flash-tts`**
- **Voice Source:** Verified Google AI Studio Extended/Classic Prebuilt Library
- **Primary Language & Accent:** English (`en-US`)
- **Verified Gender Presentation:** **`Male` / `Masculine`** (confirmed inside live Google AI Studio `Gender = Masculine` filter)
- **Baseline Playground Style:** **`Narration`**
- **Default Channel Role:** Sole permanent male documentary host across ALL 20–25 minute episodes of *The Bottleneck Ledger*.

---

## 2. Standard Expressive Narration Contract (Mandatory)

`gemini-3.8-flash-tts` reads the spoken transcript **verbatim**. Always split direction from spoken words:

- **Turn-Level `speech_metadata.style` / `< > + Expression`:** Put ALL sustained human-voice attributes here — **emotion, pitch highs and lows, warmth, speaking pace, tension/restraint, projection vs. hushed weight, and conversational authenticity**.
- **Inline Angle-Bracket Tags (`< >`):** Place ONLY momentary non-speech vocal events & pauses inside the transcript text: `<breath>`, `<short pause>`, `<sigh>`, `<gasp>`, `<laugh>`, `<cough>`, `<groan>`, `<whimper>`, `<pant>`, `<throat-clearing>`.
- **Anti-Monotone High/Low Rule:** Every episode MUST alternate pitch register, pace, and breath pauses across narrative beats so narration sounds like a real human storyteller—never a flat reader.

---

## 3. Emotional & High/Low Direction Matrix for `Sadaltager`

| Story Beat | Pitch Register | Pace & Rhythm | Turn-Level `Expression` Direction | Typical Inline Tags |
| :--- | :--- | :--- | :--- | :--- |
| **Opening Hook** | Mid → Bright High → Low drop | Moderate, crisp lift | Warm, curious documentary host; bright upward curiosity, then slow slightly and drop lower with knowing weight. | `<breath>`, `<short pause>` |
| **Curiosity & Mystery** | Mid-Low | Unhurried, lean-in | Intriguing, controlled, quietly observant; lean into questions without over-whispering. | `<short pause>` |
| **Factual Explanation** | Balanced Mid | Steady `~145–152 WPM` | Clear, articulate, calm analytical authority; comfortable for extended 20–25 min listening. | `<breath>` (long clauses) |
| **Suspense / Tension** | Low chest tone | Slow, deliberate | Hushed restraint, grounded low register, subtle tension; let pauses carry the drama. | `<breath>`, `<short pause>` |
| **Excitement / Revelation** | High energetic lift | Brisk, dynamic | Genuine astonishment and momentum; crisp upward peaks on key numbers—NO shouting. | `<gasp>`, `<short pause>` |
| **Emotional / Human Beat** | Soft Mid-Low | Gentle, unhurried | Sincere, empathetic, reflective warmth honoring engineers/builders; human softness. | `<sigh>`, `<short pause>` |
| **Chapter Transition / Close** | Warm Low drop | Grounded, unhurried | Confident Peak-End finality; reassuring warmth that hands smoothly to the next chapter. | `<breath>`, `<short pause>` |

---

## 4. Consistency Rules for Every Future Video

1. **Always** lock `Speaker 1 - Sadaltager` (`gemini-3.8-flash-tts`) — do **not** swap voice IDs between episodes.
2. **Always** keep `Narration` as the baseline style dropdown and attach explicit `Expression` directions + dynamic highs/lows to every speech block.
3. **Never** write stage directions like `"Say excitedly:"` inside the transcript text.
4. **Never** spam inline tags — use `<breath>` / `<short pause>` / `<sigh>` / `<gasp>` only where a real human narrator naturally breathes or reacts.
5. **Fallback Policy (Only When AI Studio API Key Is Unavailable):** Use free local `edge-tts` **`en-US-AndrewNeural`** (Round 1 `#1`, `89.10/100`) with per-beat `rate` (`-11%` to `+7%`), `pitch` (`-9Hz` to `+8Hz`), and silence pauses (`450–900ms`) to mirror the same high/low dynamic curve. Always label fallback audio honestly — **never** present `edge-tts` output as `Sadaltager`.
6. **Mandatory `1.5–3.0 Minute` Generation Rule:** ALWAYS generate **`1.5 to 3.0 minutes` of audio (`~220–445` spoken words @ ~148 WPM)** per call — never 1-line or 2-line clips. Group shorter adjacent scenes into cohesive multi-beat chunks.
