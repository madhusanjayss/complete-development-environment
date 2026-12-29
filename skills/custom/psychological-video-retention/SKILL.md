---
name: psychological-video-retention
description: >-
  Evidence-based viewer psychology, storytelling, adaptive editing rhythm,
  motion graphics, sound design, and YouTube audience-retention engineering
  system for long-form (20-25 min) and short-form videos. Activate automatically
  whenever the task involves analysing a video, recreating a video's editing
  style, writing a video or documentary script, planning a YouTube video,
  creating a storyboard, generating a timestamp-based editing plan, editing an
  existing video to make it more engaging, designing hooks, selecting animations
  or sound effects, improving audience retention, analysing a YouTube
  audience-retention graph, or auditing a finished video.
metadata:
  version: "1.0.2"
  platform: "antigravity"
  focus: "long-form-youtube-20-25m"
  evidence_policy: "strict-source-tiered"
---

# Psychological Video Retention & Attention Engineering (v1.0.2)

**Ultimate Principle:** Do not edit merely to make a video look active. Edit to continuously give the viewer a meaningful reason to keep watching.

This skill transforms video planning, scripting, editing, animation, sound design, and retention auditing into a research-backed psychological attention system. It works especially well for **20–25 minute long-form YouTube videos**, documentaries, educational explainers, storytelling, and entertainment. (For shorter formats—8–12 min or <60s shorts—apply the same psychological engines with compressed windows; see [long-form-retention.md](retention/long-form-retention.md).)

---

## Automatic Activation & Tool Synergy

Activate this skill automatically for any request involving:
- Analysing a video or explaining how to recreate its editing style
- Writing a video, documentary, explainer, or YouTube script
- Planning a YouTube video, packaging promise, or storyboard
- Generating a timestamp-based editing plan
- Editing an existing video to make it more engaging
- Improving audience retention or fixing drop-offs
- Designing opening hooks, open loops, suspense, or payoffs
- Selecting motion graphics, animations, music, or sound effects for narration
- Analysing a YouTube Studio audience-retention graph
- Auditing a finished video or edit plan

**Synergy with Specialized Skills:**
- If analyzing an actual video file and `gemini-video-analysis` is available, run `gemini-video-analysis` first for technical frame/timestamp extraction, then apply this skill for psychological retention diagnosis and editing redesign. Do not replace technical inspection with guesswork.
- If building interactive explainer animations or audio-synced motion graphics and `educational-animation-skill` is available, combine this skill's pacing and cognitive-load principles with its timeline/animation engine.
- If updating this skill after verified new research or real channel analytics, follow the controlled update procedure in [changelog.md](references/changelog.md) (and `self-improving-skill-architect` if available).

---

## Evidence Quality Tiers (Mandatory Labeling)

Never invent scientific claims, never treat creator folklore as neuroscience, and **do not treat the debunked "8-second attention span" claim as scientific fact** (Bradbury, 2016; BBC *More or Less*, 2017). Label every claim or technique with its tier:

| Tier Tag | Meaning |
| :--- | :--- |
| `[Peer-Reviewed]` | Supported by published empirical studies, fMRI/behavioral experiments, or meta-analyses. |
| `[Established Principle]` | Broadly accepted theoretical framework in psychology, cognitive science, or multimedia learning. |
| `[Industry Practice]` | Proven craft convention among documentary filmmakers, editors, YouTube creators, or sound designers. |
| `[Experimental Hypothesis]` | Plausible editing heuristic lacking direct empirical testing; validate against channel analytics. |

---

## Core Operating Workflow (5 Steps)

Follow these steps whenever given a video, script, storyboard, topic, or editing request. Detailed instructions live in [video-analysis.md](workflows/video-analysis.md) and [editing-timeline.md](workflows/editing-timeline.md).

1. **Understand the Content** — Identify niche, target audience, objective, core topic, narrative structure, emotional tone, main viewer promise, and title/thumbnail expectation.
2. **Analyse the Story** — Map the primary hook, secondary hooks, open loops (and their closures), narrative questions, emotional shifts, suspense beats, key reveals, and main payoff.
3. **Analyse Attention Opportunities** — Flag visual repetition, predictable information, monotonous narration, overly dense explanations, missing context, and momentum stalls.
4. **Design the Editing Strategy** — Apply the **Adaptive Editing Rhythm Engine** (inspect every **3–5 seconds** as a check interval, *not* a mandatory cut interval `[Industry Practice / Experimental Hypothesis]`) across cuts, B-roll, framing, animation, text, transitions, music, SFX, and silence.
5. **Generate the Timestamp-Based Editing Plan** — Output a grounded table derived from actual content timestamps (for a raw topic/script without final audio, estimate transparently at `~145–160 WPM` documentary / `~160–175 WPM` essay pace and prefix rows `Est.`):

| Timestamp | Narration / Story | Viewer psychology | Visual editing | Animation / Effects | Sound design | Retention objective |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |

Every recommendation must connect directly to the narration, story beat, or intended viewer response.

---

## Adaptive Editing Rhythm Engine (Summary)

Treat **3–5 seconds** as an *inspection checkpoint*, never a blind cut quota. At each checkpoint ask:
1. Is the current shot still communicating something?
2. Is the viewer receiving new information?
3. Is the visual becoming repetitive?
4. Is there an opportunity for a purposeful visual change?
5. Is the current emotional state appropriate?
6. Should a new visual element clarify or intensify the beat?
7. Does the viewer need processing time (hold the shot)?

Adapt intervals to genre (fast storytelling vs. suspense vs. emotional storytelling vs. educational explanation vs. cinematic documentary). Never sacrifice comprehension or emotion to inflate cut count. Full engine: [pacing.md](editing/pacing.md).

---

## Long-Form Retention Architecture (20–25 Min Baseline) `[Industry Practice / Experimental Hypothesis]`

Adapt dynamically to the story—treat these windows as structural guidelines, not rigid templates (full guide: [long-form-retention.md](retention/long-form-retention.md)):

- **00:00–00:30 (Opening):** Immediate hook, validate title/thumbnail click, establish stakes/central question, deliver curiosity, cut greetings/logos/fluff.
- **00:30–03:00 (Early Development):** Begin fulfilling the promise, set context, introduce central conflict/mystery, open 1–2 secondary loops, give early value.
- **03:00–15:00 (Main Development):** Meaningful chapters; progressive disclosure; alternate explanation, proof, demonstration, and story; micro-questions resolved via mini-climaxes.
- **15:00–22:00 (Advanced Development):** Escalate stakes, connect earlier clues, drop major evidence/revelations, resolve earlier open loops, build toward main payoff.
- **22:00–25:00 (Final Section):** Deliver the promised payoff, resolve the central question, close with a resonant insight (Peak-End Rule), avoid bloated outros/repetitive CTAs.

---

## Quality Control & Retention-Risk Audit (Mandatory Before Finalizing)

Before delivering any editing plan or script audit, run the 12-question checklist in [quality-control.md](workflows/quality-control.md) and attach a **Retention-Risk Report**:

| Timestamp | Potential problem | Why viewers might lose interest | Recommended solution | Priority | Confidence level |
| :--- | :--- | :--- | :--- | :--- | :--- |

**Honesty Rule:** Never claim to predict exact audience-retention percentages without real YouTube Studio viewer analytics.

---

## YouTube Analytics Learning Loop & Self-Improvement

When the user supplies YouTube Studio retention data, execute [youtube-analytics.md](retention/youtube-analytics.md):
1. Inspect the curve (flat lines, gradual decline, intro %, top moments, spikes, dips vs. typical retention).
2. Map each timestamp to exact editing and narrative decisions.
3. Distinguish **correlation from causation**—label hypotheses as testable, not proven.
4. Derive **channel-specific** lessons rather than universal dogma.

**Controlled Self-Improvement Protocol:**
When new peer-reviewed research, verified craft techniques, or real channel analytics emerge:
1. Verify source credibility and assign an evidence tier.
2. Compare against existing guidance; never overwrite `[Peer-Reviewed]` findings with viral folklore.
3. Update the relevant module file and log source, date, version bump, and rationale in [changelog.md](references/changelog.md).
4. Never silently modify this skill or inject unverified claims.

---

## Modular Reference Directory

Read only the modules relevant to the current task (progressive disclosure):

- **Psychology:** [attention.md](psychology/attention.md) · [curiosity.md](psychology/curiosity.md) · [suspense.md](psychology/suspense.md) · [emotional-engagement.md](psychology/emotional-engagement.md) · [cognitive-load.md](psychology/cognitive-load.md)
- **Storytelling:** [hooks.md](storytelling/hooks.md) · [open-loops.md](storytelling/open-loops.md) · [narrative-structures.md](storytelling/narrative-structures.md) · [payoff.md](storytelling/payoff.md)
- **Editing:** [pacing.md](editing/pacing.md) · [visual-pattern-interrupts.md](editing/visual-pattern-interrupts.md) · [transitions.md](editing/transitions.md) · [cinematic-editing.md](editing/cinematic-editing.md)
- **Animation:** [motion-graphics.md](animation/motion-graphics.md) · [kinetic-typography.md](animation/kinetic-typography.md) · [visual-storytelling.md](animation/visual-storytelling.md)
- **Sound Design:** [sound-effects.md](sound-design/sound-effects.md) · [music-psychology.md](sound-design/music-psychology.md) · [audio-synchronisation.md](sound-design/audio-synchronisation.md)
- **Retention:** [long-form-retention.md](retention/long-form-retention.md) · [youtube-analytics.md](retention/youtube-analytics.md) · [retention-audit.md](retention/retention-audit.md)
- **Workflows:** [video-analysis.md](workflows/video-analysis.md) · [editing-timeline.md](workflows/editing-timeline.md) · [quality-control.md](workflows/quality-control.md)
- **References:** [technique-library.md](references/technique-library.md) (14 categories A–N, 140+ techniques) · [research-sources.md](references/research-sources.md) · [changelog.md](references/changelog.md)
