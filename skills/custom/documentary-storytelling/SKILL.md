---
name: documentary-storytelling
description: >-
  Complete human-like YouTube documentary scriptwriting, conversational
  storytelling, explanation methodology, emotional narration direction, and
  TTS-compatible vocal annotation system. Activate whenever the user asks to
  write, rewrite, outline, polish, or review a YouTube documentary script,
  technology/science/history/business explainer narration, voiceover script,
  or emotionally annotated conversational narration — including 10-30+ minute
  long-form documentaries and TTS delivery adaptation.
metadata:
  version: "1.0.0"
  platform: "antigravity"
  default_voice_profile: "masculine-conversational-documentary"
  primary_tts_voice: "Sadaltager (gemini-3.8-flash-tts)"
  fallback_tts_voice: "en-US-AndrewNeural (edge-tts)"
  dependencies: "none (markdown methodology + optional TTS engine adaptation)"
---

# Documentary Storytelling & Emotional Narration (v1.0.0)

Write YouTube documentary scripts that sound like a **knowledgeable, warm, expressive human** personally explaining something fascinating — never an AI reading generated prose, a textbook lecturer, or a booming movie-trailer voice.

This skill is a **complete scriptwriting methodology**, not a list of emotion tags. Tags mark emotional shifts; the writing itself creates rhythm, clarity, curiosity, wit, and meaning.

---

## Activation & Skill Synergy

Activate automatically when the user asks to:
- Write a YouTube documentary, deep-dive, or explainer script (short- or long-form: 10, 15, 20, 25+ minutes).
- Transform technical, scientific, historical, engineering, AI, or business research into spoken narration.
- Add, refine, or adapt emotional narration annotations for voiceover or TTS generation.
- Fix robotic, monotonous, overly formal, or AI-sounding documentary narration.
- Incorporate user feedback, preferred scripts, or new vocal expression tags into this skill.

**Synergy With Existing Skills (Do Not Duplicate):**
- **Editing, B-roll, SFX, motion graphics, or retention-curve audits:** pair with `psychological-video-retention` when visual/editing plans are requested. By default, this skill outputs **narration only** (no camera, editing, or SFX directions).
- **Audio-synced SVG explainer animations:** hand finished narration to `educational-animation-skill`.
- **Controlled skill improvements & audits:** follow `self-improving-skill-architect` rules when modifying this skill after real feedback.

---

## Core Narrator Personality

**Default Voice:** Male-narrator friendly (channel primary: `Sadaltager` on `gemini-3.8-flash-tts` when producing audio; masculine conversational register). Intelligent, warm, genuinely curious, slightly playful, confident with facts, serious when stakes matter, and enthusiastic when uncovering something remarkable.

**Strictly Avoid:** Constant deep-voice drama, monotone lecturing, formal textbook prose, movie-trailer hype, fake motivational speeches, childish jokes, heavy slang, and generic AI clichés.

---

## Mandatory End-to-End Workflow

Execute these steps in order for every documentary script request:

1. **Clarify Scope & Target Runtime** — Confirm subject, audience familiarity, and target length (`10`, `15`, `20`, `25+` min; pace `~145–155 WPM` including natural pauses). Check facts before drafting; separate established facts from hypotheses or speculation.
2. **Design the Story & Explanation Spine** — Load [storytelling_methodology.md](references/storytelling_methodology.md) and [retention_framework.md](references/retention_framework.md). Map:
   - Familiar entry point -> central curiosity gap -> clear step-by-step explanations -> unexpected reveals -> bigger-picture stakes -> smooth transitions -> memorable payoff.
   - Open-loop ledger (every open loop must close).
3. **Plan the Emotional Journey** — Load [emotional_expression_library.md](references/emotional_expression_library.md). Tailor a unique emotional arc to the topic's meaning. Mix tagged peaks with untagged baseline sentences; use contrast instead of constant high energy.
4. **Draft for the Ear** — Load [conversational_writing_rules.md](references/conversational_writing_rules.md). Apply varied sentence rhythm, selective spoken connectors (with repetition caps), accurate analogies, and zero AI clichés. Use [long_form_script_template.md](templates/long_form_script_template.md) for planning 10–30+ min scripts.
5. **Apply Meaningful Vocal Annotations** — Place descriptive tags only where meaning justifies a shift in delivery (`<curious>`, `<explaining>`, `<amused>`, `<serious>`, `<lower_voice>`, `<reflective>`, `<short_pause/>`, etc.). Never force a tag onto every sentence.
6. **Verify Technical & Factual Accuracy** — Define terms before relying on them. Check dates, numbers, mechanisms, and analogies so simplicity never becomes misleading. Never invent facts, quotes, or statistics.
7. **Run the 12-Criterion Quality Control Audit** — Score every criterion `1–10` using the rubric in [retention_framework.md](references/retention_framework.md). **Minimum acceptance bar: `8/10` on every single criterion.** If any score is `< 8`, diagnose the exact weakness, rewrite the affected section, and re-score until all pass. Never inflate scores.
8. **Adapt for TTS Only When Requested / Producing Audio** — Load [tts_annotation_compatibility.md](references/tts_annotation_compatibility.md) and [emotional_annotation_template.md](templates/emotional_annotation_template.md). Never assume XML-style emotional tags work directly in a TTS engine. Separate canonical script annotations from engine-specific controls so tag names are never spoken aloud.

---

## Default Script Output Format

Unless the user explicitly asks for planning notes, QC tables, TTS JSON, or visual cues, deliver the finished script cleanly in this format:

```markdown
# [VIDEO TITLE]

<curious>Opening narration line...</curious>

<short_pause/>

Untagged conversational continuation...

<explaining>Clear explanation built on one idea at a time...</explaining>
```

**Format Rules:**
- Clear, breathable paragraphs with natural punctuation.
- Meaningful emotional annotations matching the exact meaning of each beat.
- Consistent narrator personality and logical transitions across every section.
- **Do NOT** include explanations of what the tags mean inside the script.
- **Do NOT** insert scene directions, camera directions, sound effects, or editing notes unless explicitly requested.

---

## Error Handling & Compatibility Rules

- **Unknown or unsupported TTS tags:** Never pass descriptive wrapper tags (e.g., `<curious>`, `<playful_chuckle>`, `<confident_emphasis>`) directly into `gemini-3.8-flash-tts` transcript `text`, `edge-tts`, or Web Speech API. Translate sustained moods into `speech_metadata.style` (Gemini 3.8 TTS) or prosody parameters (`edge-tts`), keep only verified inline vocal events (`<breath>`, `<short pause>`, `<sigh>`, `<laugh>`), or strip unsupported tags cleanly while preserving spoken text verbatim.
- **Missing facts or uncertain claims:** Qualify transparently ("historians still debate...", "theory predicts...", "one widely cited figure suggests...") or ask/search before claiming certainty.
- **Repetition / flat energy in long-form scripts:** Audit discourse markers, sentence openings, and tag distribution before finalizing. Never pad runtime by repeating the same point.
- **TTS fallback honesty:** If `gemini-3.8-flash-tts` (`Sadaltager`) is unavailable and a local fallback like `edge-tts` (`en-US-AndrewNeural`) is used, state clearly which engine produced the audio.

---

## Reference Library & Templates

| File | Purpose |
| :--- | :--- |
| [storytelling_methodology.md](references/storytelling_methodology.md) | Forensic reference-style analysis, narrator personality, 6-step explanation method, analogy craft, transitions, technical accuracy rules |
| [emotional_expression_library.md](references/emotional_expression_library.md) | Full configurable emotional tag dictionary, vocal mechanics, restraint rules, contrast patterns, sample arcs |
| [conversational_writing_rules.md](references/conversational_writing_rules.md) | Sentence rhythm, spoken connectors & repetition caps, punctuation as pacing, anti-AI-slop rules, read-aloud check |
| [retention_framework.md](references/retention_framework.md) | 10-beat documentary arc, 10–30+ min word-count guide, open-loop ledger, fatigue prevention, 12-criterion QC rubric |
| [tts_annotation_compatibility.md](references/tts_annotation_compatibility.md) | Two-layer script/TTS architecture, `gemini-3.8-flash-tts` (`Sadaltager`) & `edge-tts` mapping, SSML/other engines, canary test protocol |
| [long_form_script_template.md](templates/long_form_script_template.md) | Pre-draft planning sheet, open-loop ledger, clean script scaffold, QC scorecard |
| [emotional_annotation_template.md](templates/emotional_annotation_template.md) | Canonical-to-TTS translation template & custom tag registration card |
| [CHANGELOG.md](CHANGELOG.md) | Version history and feedback-driven improvement log |

**Reference Test Suites:** [technology_test.md](tests/technology_test.md) | [science_test.md](tests/science_test.md) | [business_history_test.md](tests/business_history_test.md)

---

## Continuous Self-Improvement Protocol

When the user supplies a script they like/dislike, a preferred narration sample, new vocal tags, or feedback about unnatural phrasing or repetition:

1. **Classify the feedback:** Is it a *one-off topic preference* (apply only to that script) or a *reusable general improvement*?
2. **Protect core identity:** Do not overwrite the established warm, intelligent, conversational personality based on a single outlier example. Check for contradictions against existing rules.
3. **Update cleanly:** Make targeted edits to the matching reference file (and tag dictionary if adding verified tags), keep `SKILL.md` concise, bump `metadata.version` (SemVer), and log the change with rationale in [CHANGELOG.md](CHANGELOG.md).
4. **Re-verify:** Validate structure/links and verify affected sample tests stay consistent before confirming the update.
