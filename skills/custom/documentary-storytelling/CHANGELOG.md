# Changelog — documentary-storytelling

All meaningful methodology updates, tag dictionary additions, TTS compatibility updates, and feedback-driven refinements are logged here. Follow Semantic Versioning (`MAJOR.MINOR.PATCH`).

---

## [1.0.0] — 2026-12-29

### Added
- Created complete `documentary-storytelling` skill package following Antigravity's `~/.gemini/config/skills/<kebab-case>/` convention.
- `SKILL.md`: concise activation, voice personality, 8-step workflow, default clean output format, error handling, skill synergy notes (`psychological-video-retention`, `educational-animation-skill`, `self-improving-skill-architect`), and self-improvement loop.
- `references/storytelling_methodology.md`: forensic breakdown of the reference script's mechanics (without copy-paste templates), narrator personality matrix + anti-pattern rewrites, 6-step explanation methodology, analogy craft & boundary checks, 7-type transition library, and technical/scientific/historical accuracy rules.
- `references/emotional_expression_library.md`: configurable tag dictionary covering all 9 families plus situational reference tags (`<strained>`, `<frustrated>`), vocal mechanics, restraint budgets, transition/contrast rules, untagged baseline guidance, and 4 topic-specific emotional arc shapes.
- `references/conversational_writing_rules.md`: 4-type sentence rhythm system, spoken connector palette with per-10-minute repetition caps, punctuation-as-direction rules, anti-AI-slop filter, ear-friendly number/acronym rules, and speak-aloud diagnostic test.
- `references/retention_framework.md`: continuous 10-beat documentary arc, 10–30+ minute word count & pacing matrix (~145–155 WPM), section purpose rule, open-loop ledger, listener fatigue prevention, and full 12-criterion QC rubric (minimum `8/10` per criterion, no score inflation).
- `references/tts_annotation_compatibility.md`: two-layer separation (Canonical Script vs. Engine Render Payload), full canonical-to-TTS mapping table grounded in verified `gemini-3.8-flash-tts` (`Sadaltager` masculine primary voice, `speech_metadata.style` + verified inline tags per official `gemini-api-dev` migration spec and workspace LL-011), `edge-tts` free fallback (`en-US-AndrewNeural`), SSML/Web Speech notes, conversion algorithm, and canary test protocol.
- `templates/long_form_script_template.md`: internal pre-draft planning sheet, open-loop ledger, chapter map, clean script scaffold, and 12-criterion QC scorecard.
- `templates/emotional_annotation_template.md`: canonical-to-Gemini-3.8-TTS JSON + `edge-tts` fallback translation templates and custom tag registration card.
- `tests/`: three full cross-domain validation scripts (`technology_test.md`, `science_test.md`, `business_history_test.md`) with honest 12-criterion evaluations, repetition audits, tag-alignment checks, and TTS compatibility spot-checks.

### Verified Environment Compatibility
- Pure UTF-8 (no BOM), zero external dependencies, zero secret patterns, Antigravity progressive disclosure compliant.
- Existing installed skills (`psychological-video-retention`, `educational-animation-skill`, `gemini-video-analysis`, `gemini-watermark-handling`, `self-improving-skill-architect`) remain unmodified.

---

## Future Entry Template

```markdown
## [x.y.z] — YYYY-MM-DD
- **Trigger / Feedback Source:** [user script / feedback / TTS engine update]
- **Scope Classification:** [reusable improvement | tag addition | compatibility fix]
- **Changes Made:** [exact file + rule updated]
- **Contradiction Check:** [confirmed no conflict with core narrator personality]
- **Verification:** [test suite & audit result]
```
