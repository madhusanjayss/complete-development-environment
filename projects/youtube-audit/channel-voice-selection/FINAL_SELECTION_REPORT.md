# Final Voice Selection Report — *The Bottleneck Ledger*

**Date:** 2026-12-29  
**Locked Primary Voice:** **`Sadaltager`** (`Speaker 1 - Sadaltager` · `gemini-3.8-flash-tts`)

---

## Executive Summary (13 Required Items)

1. **Male Voices Discovered:** **36** verified `Gender = Masculine` US English voices in Google AI Studio (`gemini-3.8-flash-tts`, `Gacrux` explicitly excluded) + **12** verified `Gender = Male` voices in `edge-tts 7.4.3`.
2. **Voices Auditioned in Round 1:** **8 distinct male voices** (raw `24kHz` PCM mono WAV, identical verbatim `VOICE_AUDITION_MASTER_SCRIPT.md`, zero FX).
3. **Round 1 Candidates & IDs:** `en-US-ChristopherNeural` (A), `en-US-AndrewNeural` (B), `en-US-BrianNeural` (C), `en-US-RogerNeural` (D), `en-US-SteffanNeural` (E), `en-US-GuyNeural` (F), `en-US-EricNeural` (G), `en-GB-OliverNeural` (H).
4. **Audio Sample Locations:**
   - Round 1 (8 raw WAVs): `audio_samples/round_1/voice_A_christopher.wav` .. `voice_H_oliver.wav`
   - Expressive high/low fallback demo (`Andrew` demonstrating exact `Sadaltager` pacing/pitch dynamics — **NOT genuine `Sadaltager`**): `audio_samples/sadaltager_style_expressive_demo_EDGE_FALLBACK_andrew.wav` (`43.26s`, `2,027.7 KB`)
5. **Evaluation Summaries:** Full 20-category individual reports in `gemini_evaluations/round_1/eval_voice_*.md` (real direct native audio listening + Python/FFmpeg DSP metrics).
6. **Comparison Score Table:** Complete Round 1 weighted table in `FINAL_VOICE_COMPARISON.md` (`Andrew 89.10`, `Brian 82.90`, `Christopher 80.70`, `Oliver 76.90`, `Eric 76.40`, `Steffan 74.00`, `Guy 73.75`, `Roger 68.20`).
7. **Round 1 Top 3 Finalists:** `Andrew` (`89.10`), `Brian` (`82.90`), `Christopher` (`80.70`) — Round 2 `edge-tts` synthesis was stopped immediately upon the user's explicit **`Sadaltager`** selection.
8. **Final Selected Primary Voice:** **`Sadaltager`** (`Speaker 1 - Sadaltager`, baseline `Narration`, `gemini-3.8-flash-tts`).
9. **Reasons for Selection:** Explicitly chosen by the user inside Google AI Studio Playground (`generate-speech`), verified `Gender = Masculine`, supports split-scope `speech_metadata.style` / `< > + Expression` direction plus inline `< >` vocal tags (`<breath>`, `<short pause>`, `<sigh>`, `<gasp>`, `<laugh>`) for real human highs, lows, and emotion.
10. **Permanent Voice IDs:**
    - **Primary (AI Studio / Gemini API):** **`Sadaltager`** (`gemini-3.8-flash-tts`)
    - **Free Local CLI Fallback (`edge-tts`):** **`en-US-AndrewNeural`** (Round 1 `#1`, `89.10/100`)
11. **Voice Profile Created & Persisted:**
    - Project: `CHANNEL_VOICE_IDENTITY.md`
    - Global Skills & Memory Updated: `educational-animation-skill` (`v2.2.0` — `SKILL.md`, `references/voice-timestamp-sync.md`, `references/verbal-explanation-script.md`, SHA-256 backup verified) + `self-improving-system/knowledge/lessons_learned.md` (`LL-011`) + `changelog/skill_changes.md`.
12. **Narration Template & Copy-Paste Playground Prompt Created:**
    - `CHANNEL_NARRATION_TEMPLATE.md`
    - `documentation/sadaltager_aistudio_sample_prompt.md` (5 ready-to-paste `Speaker 1 - Sadaltager` speech blocks!)
13. **Honest Technical Limitations:**
    - `gemini-3.8-flash-tts` API/headless Playground calls return **HTTP `403 permission denied`** without a linked paid API key (`GEMINI_API_KEY` / `GOOGLE_API_KEY` not set in environment). Therefore, **genuine `Sadaltager` audio could NOT be rendered autonomously here** — generate it instantly by pasting `documentation/sadaltager_aistudio_sample_prompt.md` into your open AI Studio Playground tab and clicking **`▸` / Run** (or linking a paid key later).
    - Authenticated Gemini Web (`Helium Medium`) accepted `.wav` uploads but explicitly stated it could read **only the transcript text, not the raw audio stream**. All Round 1 evaluations therefore used **direct native audio listening + FFmpeg/Python DSP measurements** with zero fabricated Gemini audio claims.
