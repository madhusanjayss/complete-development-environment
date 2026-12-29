# Round 1 Audio Evaluation — Voice H: Oliver (`en-GB-OliverNeural`)

> **Evaluator Methodology (Transparent & Verified):** Direct native multimodal audio listening (`read_file`, full `0–120s` raw WAV waveform) + Python/FFmpeg DSP acoustic measurement (`measure_acoustics.py`).  
> **Note on Google AI Studio / Gemini Web:** Live AI Studio TTS (`gemini-3.8-flash-tts`) and AI Studio Chat (`Gemini Hydrogen`) both returned `permission denied` / `403` without a linked paid API key. Authenticated Gemini Web (`Helium Medium`) accepted `.wav` uploads but explicitly reported it could access **only the text transcript, NOT the raw audio waveform**. Per anti-fabrication rules, **NO fake Gemini evaluation is claimed.**

- **File:** `audio_samples/round_1/voice_H_oliver.wav` (`105.06s`, raw `24kHz` PCM mono WAV, zero FX)
- **Archetype:** British Documentary Narrator | **Locale:** `en-GB` | **Verified Gender:** `Male`
- **Weighted Score:** **76.90 / 100** (7.69 / 10)

## Objective DSP Waveform Telemetry

| Metric | Value |
|---|---:|
| Duration | `105.06 s` |
| Speaking Rate (incl. pauses) | `141.6 WPM` |
| Integrated Loudness / LRA | `-21.9 LUFS` / `3.7 LU` |
| RMS / Peak | `-22.82 dBFS` / `-3.76 dBFS` |
| Voiced Ratio | `63.7%` |
| Median / Mean F0 Pitch | `139.5 Hz` / `141.8 Hz` |
| Pitch Variation (Std / IQR) | `±25.1 Hz` / `32.1 Hz` |
| Brightness (ZCR) | `0.1134` |

## 20-Category Vocal Performance Analysis

| # | Criterion | Score (/10) | Observation |
|---:|---|---:|---|
| 1 | Perceived vocal gender presentation | **10.0** | Clearly adult male British voice (F0 median 139.5 Hz). |
| 2 | Vocal depth and pitch | **7.2** | Mid-high tenor-baritone; polite and light. |
| 3 | Vocal warmth | **7.6** | Friendly, clear, slightly bright (ZCR 0.1134—brightest in pool). |
| 4 | Vocal texture | **7.9** | Crisp British diction, clean tone. |
| 5 | Naturalness | **7.6** | Pleasant educational narrator polish. |
| 6 | Human-like speaking quality | **7.5** | Clear and articulate, mildly scripted BBC-explainer cadence. |
| 7 | Conversational authenticity | **7.6** | Polite and approachable. |
| 8 | Pronunciation | **9.1** | Impeccable RP-adjacent clarity. |
| 9 | Articulation | **9.1** | Top-tier crispness on consonants. |
| 10 | Speaking rhythm | **8.0** | Measured 141.6 WPM, clean pauses (63.7% voiced). |
| 11 | Sentence-level intonation | **7.3** | Balanced modulation (±25.1 Hz, IQR 32.1 Hz). |
| 12 | Emotional expression | **7.2** | Warmly positive, limited darker tonal shift. |
| 13 | Suspense performance | **6.6** | Too upbeat/polite for tense industrial mystery. |
| 14 | Excitement performance | **7.5** | Cheerful surprise, less cinematic punch. |
| 15 | Serious narration | **7.8** | Good educational authority. |
| 16 | Emotional storytelling | **7.3** | Thoughtful and gentle. |
| 17 | Dramatic delivery | **7.1** | Neat, slightly understated. |
| 18 | Vocal consistency | **8.4** | Even loudness (-21.9 LUFS, peak -3.76 dBFS, LRA 3.7 LU). |
| 19 | Listening comfort | **7.8** | Easy clarity; slightly brighter ZCR may feel light across dark tech topics. |
| 20 | Suitability for extended documentary narration | **7.5** | Well-suited for friendly science/history explainers; less matched to supply-chain bottlenecks. |

## 9-Category Weighted Rubric Breakdown

| Category | Weight | Score (/10) | Weighted Points (/100) |
|---|---:|---:|---:|
| Naturalness | 20% | 7.6 | 15.20 |
| Emotional Expression | 15% | 7.2 | 10.80 |
| Listening Comfort | 15% | 7.8 | 11.70 |
| Voice Identity | 10% | 8.0 | 8.00 |
| Pronunciation Clarity | 10% | 9.0 | 9.00 |
| Storytelling | 10% | 7.4 | 7.40 |
| Suspense Curiosity | 10% | 6.8 | 6.80 |
| Professional Suitability | 5% | 7.6 | 3.80 |
| Vocal Consistency | 5% | 8.4 | 4.20 |
| **TOTAL** | **100%** | — | **76.90** |

## Summary & Verdict
- **Robotic / Synthetic Observations:** Subtle cheerful British-educator inflection slightly clashes with suspenseful passages; brightest ZCR (0.1134).
- **Strengths:** Crisp British articulation; distinct accent identity; polite educational clarity.
- **Weaknesses:** Too bright/friendly for gritty industrial chokepoint documentaries; weaker suspense gravitas.
- **Final Round 1 Verdict:** Eliminated in Round 1 (#4 overall). Distinct accent, but lower genre fit than the three US finalists.
