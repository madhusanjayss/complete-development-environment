# Round 1 Audio Evaluation — Voice D: Roger (`en-US-RogerNeural`)

> **Evaluator Methodology (Transparent & Verified):** Direct native multimodal audio listening (`read_file`, full `0–120s` raw WAV waveform) + Python/FFmpeg DSP acoustic measurement (`measure_acoustics.py`).  
> **Note on Google AI Studio / Gemini Web:** Live AI Studio TTS (`gemini-3.8-flash-tts`) and AI Studio Chat (`Gemini Hydrogen`) both returned `permission denied` / `403` without a linked paid API key. Authenticated Gemini Web (`Helium Medium`) accepted `.wav` uploads but explicitly reported it could access **only the text transcript, NOT the raw audio waveform**. Per anti-fabrication rules, **NO fake Gemini evaluation is claimed.**

- **File:** `audio_samples/round_1/voice_D_roger.wav` (`116.0s`, raw `24kHz` PCM mono WAV, zero FX)
- **Archetype:** Energetic Storyteller | **Locale:** `en-US` | **Verified Gender:** `Male`
- **Weighted Score:** **68.20 / 100** (6.82 / 10)

## Objective DSP Waveform Telemetry

| Metric | Value |
|---|---:|
| Duration | `116.0 s` |
| Speaking Rate (incl. pauses) | `128.3 WPM` |
| Integrated Loudness / LRA | `-23.5 LUFS` / `3.7 LU` |
| RMS / Peak | `-24.57 dBFS` / `-0.16 dBFS` |
| Voiced Ratio | `60.0%` |
| Median / Mean F0 Pitch | `149.1 Hz` / `153.8 Hz` |
| Pitch Variation (Std / IQR) | `±31.7 Hz` / `53.5 Hz` |
| Brightness (ZCR) | `0.0871` |

## 20-Category Vocal Performance Analysis

| # | Criterion | Score (/10) | Observation |
|---:|---|---:|---|
| 1 | Perceived vocal gender presentation | **10.0** | Clearly adult male voice (F0 median 149.1 Hz). |
| 2 | Vocal depth and pitch | **6.6** | Higher mid-tenor register; lacks grounded documentary bass warmth. |
| 3 | Vocal warmth | **6.5** | Slightly hollow/announcer timbre rather than intimate warmth. |
| 4 | Vocal texture | **6.8** | Noticeable old-school radio resonance; occasional stretched vowels. |
| 5 | Naturalness | **6.4** | Sounds more theatrical/synthetic than conversational. |
| 6 | Human-like speaking quality | **6.3** | Noticeably slower, stylized delivery (128.3 WPM). |
| 7 | Conversational authenticity | **5.9** | Feels staged rather than naturally speaking. |
| 8 | Pronunciation | **8.1** | Accurate words, slightly exaggerated cadence. |
| 9 | Articulation | **7.9** | Clear overall. |
| 10 | Speaking rhythm | **6.2** | Slowest tempo (128.3 WPM, 60.0% voiced); draggy pauses disrupt momentum. |
| 11 | Sentence-level intonation | **7.1** | Big pitch swings (IQR 53.5 Hz) sometimes land oddly on neutral phrases. |
| 12 | Emotional expression | **7.1** | Energetic, yet borders on over-acted. |
| 13 | Suspense performance | **6.9** | Dramatic, slightly campy rather than restrained tension. |
| 14 | Excitement performance | **7.3** | Enthusiastic, slightly commercial-announcer style. |
| 15 | Serious narration | **6.0** | Struggles to sound understated on serious engineering analysis. |
| 16 | Emotional storytelling | **6.4** | Lacks quiet, intimate sincerity. |
| 17 | Dramatic delivery | **6.8** | Big ending, slightly theatrical. |
| 18 | Vocal consistency | **7.1** | Noticeably quieter (-23.5 LUFS, peak -0.16 dBFS -> highest crest factor/spikiness). |
| 19 | Listening comfort | **6.3** | Slowness and theatrical swings would fatigue viewers over 20-25 min. |
| 20 | Suitability for extended documentary narration | **6.0** | Weak match for calm, technical bottleneck essays. |

## 9-Category Weighted Rubric Breakdown

| Category | Weight | Score (/10) | Weighted Points (/100) |
|---|---:|---:|---:|
| Naturalness | 20% | 6.4 | 12.80 |
| Emotional Expression | 15% | 7.1 | 10.65 |
| Listening Comfort | 15% | 6.3 | 9.45 |
| Voice Identity | 10% | 7.0 | 7.00 |
| Pronunciation Clarity | 10% | 8.0 | 8.00 |
| Storytelling | 10% | 6.9 | 6.90 |
| Suspense Curiosity | 10% | 6.8 | 6.80 |
| Professional Suitability | 5% | 6.1 | 3.05 |
| Vocal Consistency | 5% | 7.1 | 3.55 |
| **TOTAL** | **100%** | — | **68.20** |

## Summary & Verdict
- **Robotic / Synthetic Observations:** Stylized announcer cadence, slow pauses, and noticeable crest-factor spikes (-23.5 LUFS vs -0.16 dBFS peak).
- **Strengths:** High vocal energy and pitch excursion (IQR 53.5 Hz); memorable character voice.
- **Weaknesses:** Too theatrical and slow for tech docs; lowest loudness/consistency headroom; unnatural phrasing.
- **Final Round 1 Verdict:** Eliminated in Round 1. Better suited to casual promo/entertainment than serious 20-25 min documentaries.
