# Voice Comparison Report — Round 1 Audit & Final `Sadaltager` Lock

**Updated:** 2026-12-29  
**Channel:** *The Bottleneck Ledger* (`20–25 min` long-form documentaries)  
**Evaluator Transparency Notice:**
- **Google AI Studio (`gemini-3.8-flash-tts`):** Verified live — **36 `Gender = Masculine` US English voices** including **`Sadaltager`**. Automated `Run` calls from headless browser returned **HTTP `403 permission denied`** (`No API key selected` / `"Link a paid API key"` modal), and no `GEMINI_API_KEY` / `GOOGLE_API_KEY` is configured in shell environment.
- **Gemini Web (`gemini.google.com/app`, `Helium Medium`):** Accepted `.wav` uploads, **but explicitly reported it could access only the text transcript, NOT the raw audio waveform**. Zero fake Gemini audio scores are claimed.
- **Round 1 Free Audition Pool (`edge-tts 7.4.3`, raw `24kHz PCM WAV`, zero FX):** All 8 explicitly `Male` voices auditioned on the identical verbatim 7-section `VOICE_AUDITION_MASTER_SCRIPT.md` (~248 words) and evaluated via **direct native multimodal audio listening (`read_file`) + Python/FFmpeg DSP waveform telemetry**.

---

## 1. Round 1 Weighted Ranking (8 Verified Male Voices — Free `edge-tts` Fallback Pool)

**Weights:** Naturalness `20%` · Emotional Expression `15%` · Listening Comfort `15%` · Voice Identity `10%` · Pronunciation/Clarity `10%` · Storytelling `10%` · Suspense/Curiosity `10%` · Professional Suitability `5%` · Vocal Consistency `5%`

| Rank | Slot | Voice Name | Voice ID | Locale | Score (/100) | Median F0 (`±Std` / `IQR`) | WPM | LUFS / LRA | ZCR | Role After User Update |
|---:|:---:|---|---|---|---:|---|---:|---|---:|---|
| **1** | B | **Andrew** | `en-US-AndrewNeural` | `en-US` | **89.10** | `123.7 Hz` (`±33.0` / `42.9`) | `155.6` | `-20.1 / 2.9` | `0.0927` | **Primary Free Local Fallback** (expressive demo generated) |
| **2** | C | **Brian** | `en-US-BrianNeural` | `en-US` | **82.90** | `125.7 Hz` (`±25.8` / `35.6`) | `158.1` | `-18.3 / 3.0` | `0.1116` | Eliminated (Round 1 Finalist #2 before `Sadaltager` lock) |
| **3** | A | **Christopher** | `en-US-ChristopherNeural` | `en-US` | **80.70** | `115.4 Hz` (`±23.5` / `28.7`) | `137.0` | `-20.0 / 3.6` | `0.1084` | Eliminated (Round 1 Finalist #3 before `Sadaltager` lock) |
| **4** | H | Oliver | `en-GB-OliverNeural` | `en-GB` | 76.90 | `139.5 Hz` (`±25.1` / `32.1`) | 141.6 | `-21.9 / 3.7` | 0.1134 | Eliminated (too bright/friendly for gritty bottlenecks) |
| **5** | G | Eric | `en-US-EricNeural` | `en-US` | 76.40 | `108.6 Hz` (`±22.9` / `29.7`) | 134.8 | `-20.9 / 3.7` | 0.0975 | Eliminated (deepest pitch, dry emotional arc) |
| **6** | E | Steffan | `en-US-SteffanNeural` | `en-US` | 74.00 | `129.0 Hz` (`±20.5` / `25.2`) | 137.8 | `-19.1 / 4.1` | 0.0918 | Eliminated (flattest F0 std `±20.5 Hz`) |
| **7** | F | Guy | `en-US-GuyNeural` | `en-US` | 73.75 | `152.9 Hz` (`±38.0` / `43.5`) | 140.1 | `-19.5 / 3.8` | 0.0959 | Eliminated (highest pitch, stock-TTS recognition) |
| **8** | D | Roger | `en-US-RogerNeural` | `en-US` | 68.20 | `149.1 Hz` (`±31.7` / `53.5`) | 128.3 | `-23.5 / 3.7` | 0.0871 | Eliminated (slowest, theatrical cadence) |

*Individual 20-category reports:* `gemini_evaluations/round_1/eval_voice_A_christopher.md` through `eval_voice_H_oliver.md`.

---

## 2. Final Primary Selection (User Directive Override)

- **Primary Channel Voice (Google AI Studio / `gemini-3.8-flash-tts`):** **`Sadaltager`** (`Speaker 1 - Sadaltager`, verified `Gender = Masculine`, baseline style `Narration`) — explicitly selected by the user with mandatory split-scope expressive direction (`speech_metadata.style` / `< > + Expression` + highs/lows/emotion + inline `< >` vocal tags).
- **Zero-Cost Local Fallback (`edge-tts`):** **`en-US-AndrewNeural`** (`89.10/100` Round 1 `#1`) with per-beat `rate`, `pitch`, and silence-pause modulation (clearly labeled `EDGE_FALLBACK`, never mislabeled as `Sadaltager`).
- **Round 2 Status:** Round 2 `edge-tts` generation (`task-568`) was superseded and canceled when the user locked **`Sadaltager`** directly.
