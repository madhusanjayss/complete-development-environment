# Changelog & Controlled Self-Improvement Protocol

This skill improves **only** through documented, evidence-checked, versioned updates—never silently, and never by overwriting verified findings with viral folklore.

---

## Controlled Update Procedure (6 Steps)

Whenever new research, verified craft practice, or real YouTube Studio channel analytics arrive:

1. **Evaluate Reliability:** Inspect the source directly. Is it peer-reviewed, official platform docs, replicated craft data, or a single creator anecdote? Assign an evidence tier tag (`[Peer-Reviewed]`, `[Established Principle]`, `[Industry Practice]`, `[Experimental Hypothesis]`).
2. **Compare Against Existing Principles:** Check for contradictions (e.g., if a meta-analysis overturns a textbook claim, document the nuance transparently rather than hiding history).
3. **Assess Value:** Does the update materially improve scripting, editing, animation, sound, or retention diagnosis? If trivial or redundant, skip it.
4. **Backup First:** Before modifying existing skill files, create a snapshot (e.g., via `self-improving-skill-architect/scripts/Backup-Skill.ps1` if installed).
5. **Apply Targeted Edit & Bump Version:**
   - `PATCH` (`1.0.x`): Typo fixes, wording clarity, minor example updates.
   - `MINOR` (`1.x.0`): New verified techniques, updated meta-analyses, channel-specific learning appendices.
   - `MAJOR` (`x.0.0`): Structural workflow changes or major theoretical revision.
6. **Log & Validate:** Record date, version, source, rationale, and files changed below; re-run `Test-Skill.ps1` to confirm zero broken links, valid frontmatter, and clean UTF-8 encoding.

**Prohibitions:**
- Never overwrite `[Peer-Reviewed]` findings with unsupported trends.
- Never modify this skill silently without logging an entry here.
- Never record unverified statistics or fabricated retention-percentage claims.

---

## Version History

### `v1.0.2` — `2026-12-29` (Verifier-Subagent Clarity Refinements)
- **Author:** Antigravity Agent
- **Trigger:** Fresh-session `research` subagent review of `SKILL.md`
- **Changes:**
  - Clarified short-form vs. primary 20–25 min scope in `SKILL.md` intro with link to `retention/long-form-retention.md`.
  - Added explicit `[Industry Practice / Experimental Hypothesis]` tier tags to the 3–5s inspection interval and 20–25 min baseline architecture headings inside `SKILL.md`.
  - Added explicit guidance in Step 5 for raw topic/script requests lacking final audio timestamps (`Est.` prefix + WPM basis).

### `v1.0.1` — `2026-12-29` (Compliance Audit Self-Correction)
- **Author:** Antigravity Agent
- **Trigger:** Mandatory full compliance audit against master specification
- **Changes:**
  - Updated `SKILL.md` YAML `description` to explicitly include `"editing an existing video"` and `"audience-retention graph"` so all 8 activation-test prompts match directly (8/8 coverage).
  - Added Section 7 (*Decision-Making & Viewer Motivation*) in 10-field format to `psychology/attention.md`.
  - Added explicit *Cliffhangers: When They Work vs. Backfire* subsection to `storytelling/open-loops.md`.
- **Backup Note:** Initial pre-release polish same day before production use.

### `v1.0.0` — `2026-12-29` (Initial Release)
- **Author:** Antigravity Agent
- **Trigger:** User master specification for `psychological-video-retention`
- **Summary:**
  - Created full modular 8-directory architecture (`SKILL.md`, `psychology/`, `storytelling/`, `editing/`, `animation/`, `sound-design/`, `retention/`, `workflows/`, `references/`).
  - Integrated verified research across attention, curiosity, suspense, emotional engagement, cognitive load, multimedia animation, film continuity, psychoacoustics, music psychology, and official YouTube Help retention documentation.
  - Explicitly incorporated **Ghibellini & Meier (2025)** meta-analysis nuance on Zeigarnik vs. Ovsiankina effects and **Bradbury (2016) / BBC (2017)** debunking of the 8-second attention-span myth.
  - Implemented 10-field evidence framework, Adaptive Editing Rhythm Engine (3–5s inspection interval, 7 checks, 14 interventions, 5 genre profiles), 20–25m long-form retention architecture, 14-category / 140-technique library (`A–N`), 5-step analysis workflow, 7-column timeline table format, 7-question audio-visual sync protocol, 15-effect SFX recommendation system, 12-question QC + Retention-Risk Report schema, and 9-step YouTube Analytics learning loop.
  - Configured progressive-disclosure YAML frontmatter for automatic Antigravity discovery and synergy with `gemini-video-analysis` and `educational-animation-skill`.
- **Sources:** See [research-sources.md](research-sources.md).
- **Status:** Installed; undergoing automated validation, activation audit, and end-to-end simulation.
