# Custom AI Agent Skills Index

All user-created custom skills backed up from `C:\Users\Madhu Sanjay\.gemini\config\skills\`.
Each skill directory preserves `SKILL.md`, `references/`, `scripts/`, `templates/`, `examples/`, and `tests/` with intact relative links.

> **Verification Summary (2026-12-29):** 6/6 skills verified | 84 total files | 503.5 KB | 74/74 relative markdown links intact (0 broken).

| # | Skill Name | Version | Files | Size | Dependencies | Purpose |
|---|---|---|---:|---:|---|---|
| 1 | [`documentary-storytelling`](custom/documentary-storytelling/SKILL.md) | `1.0.0` | 12 | 99.4 KB | None (optional TTS: `Sadaltager` / `edge-tts`) | Human-like YouTube documentary scriptwriting, conversational storytelling, emotional narration direction, and TTS-compatible vocal annotations (10–30+ min long-form). |
| 2 | [`educational-animation-skill`](custom/educational-animation-skill/SKILL.md) | `2.2.0` | 16 | 103.1 KB | Browser (optional Python `edge-tts`, Kokoro-82M) | Precision dark-mode HTML5/SVG systems-diagram motion graphics, Core-Dumped-style deductive scripting, and audio-locked word-level timestamp sync engine. |
| 3 | [`gemini-video-analysis`](custom/gemini-video-analysis/SKILL.md) | unversioned | 5 | 22.9 KB | `gemini-autonomous-browser` | Autonomous video analysis via authenticated Google AI Studio (primary, 4-tab batching, structured outputs) with Gemini Web fallback. |
| 4 | [`gemini-watermark-handling`](custom/gemini-watermark-handling/SKILL.md) | `1.0.0` | 8 | 57.7 KB | Windows PS 5.1, FFmpeg & FFprobe | Non-destructive inspection, aspect-ratio-preserving reframing/cropping, localized presentation blur, temporal consistency checks, and QC reports for Gemini media. |
| 5 | [`psychological-video-retention`](custom/psychological-video-retention/SKILL.md) | `1.0.2` | 29 | 157.1 KB | None | Evidence-based viewer psychology, hooks, open loops, adaptive editing rhythm, motion graphics, sound design, and YouTube audience-retention auditing. |
| 6 | [`self-improving-skill-architect`](custom/self-improving-skill-architect/SKILL.md) | `1.0.0` | 14 | 63.3 KB | Windows PS 5.1 (no Python/Node/Git required) | Autonomous continuous-learning, error analysis, root-cause investigation, controlled skill modification, timestamped backup/rollback, testing, and reporting. |

## Third-Party / Built-in Skills (Not Duplicated Here)

Upstream Antigravity plugins (13) and built-in skills (21) are **not** copied into this repository because they are managed and updated by Antigravity. Their names and versions are recorded in:
- [`../agents/configurations/installed-plugins.json`](../agents/configurations/installed-plugins.json)
- [`../agents/configurations/builtin-skills-manifest.json`](../agents/configurations/builtin-skills-manifest.json)
