# Workflow: Complete Video Editing Analysis (5 Steps)

Execute this workflow whenever given a video file, URL/transcript, script, outline, storyboard, or editing/recreation request.

---

## Pre-Check: Technical Tool Synergy

- If given a **local video file** and `gemini-video-analysis` is available, run technical extraction first to capture real `MM:SS` timestamps, observed cuts, graphics, audio cues, and narration—never invent unseen timestamps.
- If given a **script or outline** without final audio timing, estimate timestamps transparently using **~145–160 words/minute** (documentary narration) or **~160–175 WPM** (fast YouTube essay), and explicitly note timestamps are *estimated from script length*.

---

## Step 1: Understand the Content
Extract and state briefly:
- **Video niche** (documentary, tech explainer, essay, tutorial, storytelling, entertainment)
- **Target audience** (cold Browse viewers vs. core subscribers vs. technical specialists)
- **Video objective** (educate, investigate, entertain, persuade, inspire)
- **Main topic & scope**
- **Narrative structure** (select best fit from [narrative-structures.md](../storytelling/narrative-structures.md))
- **Emotional tone** (awe, tension, curiosity, warmth, skepticism, urgency)
- **Main viewer promise** (exact contract implied by **title + thumbnail**)

## Step 2: Analyse the Story
Build a compact story map:
- **Main hook (`00:00–00:30`)** + secondary hooks (chapter re-hooks)
- **Open Loop Ledger** (`L-MACRO`, `L-M1..n`, `L-u1..n` with open → close timestamps & value check)
- **Core narrative questions**
- **Emotional transitions** (valence shifts across acts)
- **Suspense moments** (uncertainty + stakes beats)
- **Important reveals & mini-climaxes**
- **Main payoff & Peak-End insight**

## Step 3: Analyse Attention Opportunities
Scan the entire runtime (using **3–5s inspection checkpoints** mentally or per beat) and flag:
- Visual repetition (same layout/angle/B-roll mode lingering past value)
- Predictable information (*"and then"* chains with zero tension)
- Monotonous narration (unvaried cadence, missing pauses/emphasis)
- Overly dense explanations (extraneous cognitive load spikes)
- Missing context / disorienting jumps (violating event boundaries)
- Momentum stalls (recaps, fluff intros, bloated transitions, weak outro)

## Step 4: Design the Editing Strategy
Specify the intentional system-level choices:
- **Pacing profile** (genre signature from [pacing.md](../editing/pacing.md))
- **Cut placement rules** (aligned to Murch's Rule of Six & Zacks event boundaries)
- **B-roll visual strategy** (concrete proof & metaphors, zero generic filler)
- **Animation & diagram plan** (only where comprehension/emotion benefit)
- **Text overlay rules** (keyword stamps vs. clean CC—honor Mayer Redundancy)
- **Camera movements & framing progression** (wide → medium → tight → detail)
- **Transition language** (mostly hard cuts + J/L-cuts + motivated special transitions)
- **Music movements (5–8 tracks/stems)** & emotional arc mapping
- **SFX palette** (selective choices from [sound-effects.md](../sound-design/sound-effects.md))
- **Strategic silence points** (0.4–1.5s pre-reveal drops)
- **Visual emphasis system** (consistent accent color + spotlight dimming)

## Step 5: Generate the Timestamp-Based Editing Plan & QC Report
1. Produce the full grounded timeline table using [editing-timeline.md](editing-timeline.md).
2. Run the 12-question audit and attach the **Retention-Risk Report** from [quality-control.md](quality-control.md).
