# Audition Generation Settings & Raw Audio Specification

**Date:** 2026-12-29

- **Active Synthesis Engine:** `edge-tts 7.4.3` (Microsoft Neural TTS via Python `3.12.10`) — chosen as zero-cost authorized fallback after Google AI Studio `gemini-3.8-flash-tts` returned HTTP `403` (`Link a paid API key` required).
- **Speaking Rate:** `-2%` (identical across ALL 8 Round 1 candidates & ALL 3 Round 2 finalists — calm documentary pacing).
- **Pitch Adjustment:** `0%` (native voice pitch unmodified!).
- **Volume Adjustment:** `0%` (unmodified!).
- **Post-Processing:** **NONE.** Strictly ZERO background music, ZERO SFX, ZERO EQ, ZERO compression, ZERO limiting, ZERO artificial enhancement.
- **Output Container & Codec:** `WAV` (`pcm_s16le`, `24,000 Hz`, `mono`, 16-bit signed linear PCM) — raw lossless format converted cleanly from Edge TTS output via FFmpeg `9.1`.
- **Inter-Section Silence Pauses (Identical Across All Candidates):**
  - After Section 1 (Intro): `600 ms`
  - After Section 2 (Curiosity): `650 ms`
  - After Section 3 (Suspense): `700 ms`
  - After Section 4 (Excitement): `600 ms`
  - After Section 5 (Serious Explanation): `650 ms`
  - After Section 6 (Emotional Storytelling): `700 ms`
  - After Section 7 (Conclusion): `0 ms`
- **Future Gemini 3.8 Flash TTS Re-Audition Ready:** If a paid Google AI Studio API key is linked later, re-run the exact same `VOICE_AUDITION_MASTER_SCRIPT.md` across verified `Masculine` IDs (`Algenib`, `Jett`, `Knox`, `Fenrir`, `Charon`, `Neno`, `Algieba`, `Riko`).
