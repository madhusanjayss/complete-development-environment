# Educational Animation Storyboard

## Metadata
- **Topic:** [Exact Topic Name]
- **Target Audience:** [e.g., Undergraduate CS / GATE CS / High School Physics]
- **Explanation Depth:** [Beginner | Intermediate | Advanced]
- **Language:** [e.g., English]
- **Total Scene Count:** [N scenes]
- **Estimated Total Runtime:** [MM:SS]

## Learning Objectives
1. [Concrete conceptual outcome 1]
2. [Concrete conceptual outcome 2]
3. [Concrete comparison/trade-off outcome 3]

## Semantic Color-Role Assignment (Locked Across All Scenes)
- **Crimson Red (`--role-primary`):** [Entity A / Context / Error]
- **Slate Blue (`--role-secondary`):** [Entity B / Peer]
- **Amber Gold (`--role-system` / `--role-title-gold`):** [Mediator / Controller / Section Anchors / Active Calls]
- **Olive Green (`--role-tertiary`):** [Category Headers / Entity C / Valid State]
- **Indigo + Magenta → Violet (`--role-blend-*`):** [Zone A + Zone B → Shared/Mapped Region]
- **Burnt Orange (`--role-accent-orange`):** [Active Segments / Enforcement Barrier / Brackets]

## Iconic Anchors Established Early
- **Concept/Model 1 Glyph:** [Simple geometric representation]
- **Concept/Model 2 Glyph:** [Simple geometric representation]

---

## Master Scene Sequence

| # | Scene ID | Title | Instructional Pillar | Layout Archetype | Est. Duration | Transition Out |
| :-: | :--- | :--- | :--- | :--- | :-: | :--- |
| 1 | `s01-hook` | ... | Concrete Hook | Center Stage | 12s | Fade (`350ms`) |
| 2 | `s02-...` | ... | Progressive Assembly | Center Stage | 16s | Camera Zoom (`900ms`) |
| 3 | `s03-...` | ... | Failure-First Break | Swimlane | 18s | Cross-Fade (`350ms`) |
| 4 | `s04-...` | ... | Dual-View Reality | 38/62 Dual-View | 20s | FLIP Morph (`850ms`) |
| 5 | `s05-...` | ... | Real-World Transfer | Center / Swimlane | 16s | 3D FlipY (`700ms`) |
| 6 | `s06-...` | ... | Quantitative Proof | 33/67 Icon + Sequence | 22s | Fade (`350ms`) |

---

## Per-Scene Detail Blocks

### Scene [N]: [Scene Title] (`[scene-id]`)
- **Teaching Objective:** [Single atomic concept this scene proves]
- **Narration / Explanation Script (`narration.json`):** *(Follow `references/verbal-explanation-script.md` — 8-Beat + 6-Step Micro-Loop; ~145–155 WPM; copy verbatim into `templates/narration-script-template.json` schema)*
  > "[Beat 1 narration synced to cues 0–4s]"
  > "[Beat 2 narration synced to cues 4–9s]"
- **Word-Anchor Triggers (`onWord()`):** `[e.g., "terminate" → -80ms fade, "mailbox" → cross-fade]`
- **On-Screen Text:** `[Title]`, `[Node labels]`, `[Callouts]`
- **Visual Demonstration:** [Exact diagram elements and what physical/logical behavior they demonstrate]
- **Animation Sequence & Timing:**
  - `0.0s` — [Entrance cue + duration + easing]
  - `1.2s` — [Action cue + duration + easing]
  - `3.0s` — [Comprehension hold `1.5–4.0s`]
- **Transition to Next Scene:** [Fade / Morph / Camera Reframe / 3D FlipY + continuity anchor]
- **Expected Learning Outcome:** [What the student can now visually predict or explain]
