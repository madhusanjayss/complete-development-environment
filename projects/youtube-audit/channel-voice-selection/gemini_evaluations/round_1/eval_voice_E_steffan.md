# Round 1 Audio Evaluation — Voice E: Steffan (`en-US-SteffanNeural`)

> **Evaluator Methodology (Transparent & Verified):** Direct native multimodal audio listening (`read_file`, full `0–120s` raw WAV waveform) + Python/FFmpeg DSP acoustic measurement (`measure_acoustics.py`).  
> **Note on Google AI Studio / Gemini Web:** Live AI Studio TTS (`gemini-3.8-flash-tts`) and AI Studio Chat (`Gemini Hydrogen`) both returned `permission denied` / `403` without a linked paid API key. Authenticated Gemini Web (`Helium Medium`) accepted `.wav` uploads but explicitly reported it could access **only the text transcript, NOT the raw audio waveform**. Per anti-fabrication rules, **NO fake Gemini evaluation is claimed.**

- **File:** `audio_samples/round_1/voice_E_steffan.wav` (`107.96s`, raw `24kHz` PCM mono WAV, zero FX)
- **Archetype:** Mature Authoritative Narrator | **Locale:** `en-US` | **Verified Gender:** `Male`
- **Weighted Score:** **74.00 / 100** (7.40 / 10)

## Objective DSP Waveform Telemetry

| Metric | Value |
|---|---:|
| Duration | `107.96 s` |
| Speaking Rate (incl. pauses) | `137.8 WPM` |
| Integrated Loudness / LRA | `-19.1 LUFS` / `4.1 LU` |
| RMS / Peak | `-19.51 dBFS` / `-0.01 dBFS` |
| Voiced Ratio | `68.6%` |
| Median / Mean F0 Pitch | `129.0 Hz` / `132.2 Hz` |
| Pitch Variation (Std / IQR) | `±20.5 Hz` / `25.2 Hz` |
| Brightness (ZCR) | `0.0918` |

## 20-Category Vocal Performance Analysis

| # | Criterion | Score (/10) | Observation |
|---:|---|---:|---|
| 1 | Perceived vocal gender presentation | **10.0** | Clearly adult male voice (F0 median 129.0 Hz). |
| 2 | Vocal depth and pitch | **7.8** | Balanced mid-baritone, clean and calm. |
| 3 | Vocal warmth | **7.7** | Pleasant, restrained warmth (ZCR 0.0918—very smooth). |
| 4 | Vocal texture | **8.0** | Clean, polished, zero rasp. |
| 5 | Naturalness | **7.5** | Smooth but slightly corporate/AI-newsreader feel. |
| 6 | Human-like speaking quality | **7.2** | Competent reader; lacks spontaneous micro-inflection. |
| 7 | Conversational authenticity | **6.7** | Slightly stiff and formal. |
| 8 | Pronunciation | **9.0** | Crisp, precise American pronunciation. |
| 9 | Articulation | **8.9** | Clean word separation throughout. |
| 10 | Speaking rhythm | **7.8** | Steady 137.8 WPM; evenly spaced pauses. |
| 11 | Sentence-level intonation | **6.3** | Flattest F0 distribution of all 8 voices (±20.5 Hz std, IQR 25.2 Hz). |
| 12 | Emotional expression | **6.2** | Limited dynamic contrast across emotional shifts. |
| 13 | Suspense performance | **6.7** | Clear, yet reads tension in nearly the same tone as exposition. |
| 14 | Excitement performance | **5.8** | Noticeably muted on 'unbelievable!'. |
| 15 | Serious narration | **8.5** | Very solid for corporate/explainer narration. |
| 16 | Emotional storytelling | **6.5** | Polite but emotionally distant. |
| 17 | Dramatic delivery | **7.0** | Neat close, understated to a fault. |
| 18 | Vocal consistency | **8.8** | Very consistent loudness (-19.1 LUFS) and tone, though peak hits -0.01 dBFS. |
| 19 | Listening comfort | **7.9** | Smooth texture, though flatness risks drifting/monotony over 20-25 min. |
| 20 | Suitability for extended documentary narration | **7.6** | Dependable, yet lacks the spark needed for top retention. |

## 9-Category Weighted Rubric Breakdown

| Category | Weight | Score (/10) | Weighted Points (/100) |
|---|---:|---:|---:|
| Naturalness | 20% | 7.5 | 15.00 |
| Emotional Expression | 15% | 6.2 | 9.30 |
| Listening Comfort | 15% | 7.9 | 11.85 |
| Voice Identity | 10% | 7.1 | 7.10 |
| Pronunciation Clarity | 10% | 8.9 | 8.90 |
| Storytelling | 10% | 6.9 | 6.90 |
| Suspense Curiosity | 10% | 6.6 | 6.60 |
| Professional Suitability | 5% | 7.9 | 3.95 |
| Vocal Consistency | 5% | 8.8 | 4.40 |
| **TOTAL** | **100%** | — | **74.00** |

## Summary & Verdict
- **Robotic / Synthetic Observations:** Monotone tendency (±20.5 Hz F0 std—lowest in pool) creates subtle AI-newsreader flatness; peak nearly clips (-0.01 dBFS).
- **Strengths:** Smooth low-ZCR tone; crisp clarity; rational authority; steady pacing.
- **Weaknesses:** Flattest emotional range; minor peak headroom issue (-0.01 dBFS); lacks memorable vocal identity.
- **Final Round 1 Verdict:** Eliminated in Round 1 (respectable runner-up). Outperformed on naturalness & expressiveness by Andrew, Brian, and Christopher.
