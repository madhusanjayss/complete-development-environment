# Workflow: Timestamp-Based Editing Timeline Format

Every editing plan produced by this skill **must** use the standardized 7-column Markdown timeline format below.

---

## Standard Timeline Table Schema

| Timestamp | Narration / Story | Viewer psychology | Visual editing | Animation / Effects | Sound design | Retention objective |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `00:00–00:04` | *[Exact line or concise beat summary]* | *[Named principle + evidence tier if technical]* | *[Shot, framing, cut/transition, hold length]* | *[Specific graphic/callout/text or "None — clean hold"]* | *[Music stem, SFX, mix cue, or silence]* | *[Concrete abandonment/engagement purpose]* |

---

## Authoring Standards (Zero Generic Advice)

1. **Derive actual timestamps** from the supplied video, transcript, or WPM-estimated script (never copy placeholder timestamps from examples).
2. **Every row must tie back to the narration or story beat.** Never write generic filler like *"Add cool B-roll"* or *"Add whoosh."* Instead write: *"Cut to macro shot of rusted flange bolt (2.8s hold); slow 4% push-in on hairline crack."*
3. **Explicitly mark intentional holds.** Writing `"Hold shot intentionally (6s) — emotional processing"` proves the Adaptive Rhythm Engine evaluated the beat rather than defaulting to constant cuts.
4. **Audio-Visual Sync checks:** Note J-cuts, L-cuts, ±1–2 frame graphic lands, and pre-reveal pauses directly inside the `Visual editing` and `Sound design` cells.
5. **Restraint check:** Leave `Animation / Effects` and `SFX` cleanly marked `"None"` when the shot works better clean—silence and stillness are precision tools.
6. **Granularity guidance:**
   - **00:00–01:00 (Opening):** Dense granularity (every 3–6 seconds / per key line).
   - **01:00–25:00 (Long-form body):** Beat-by-beat (typically 5–20 seconds per row during detailed edits, or grouped scene blocks with internal 3–5s inspection cues noted when summarizing an entire 25-minute film).
