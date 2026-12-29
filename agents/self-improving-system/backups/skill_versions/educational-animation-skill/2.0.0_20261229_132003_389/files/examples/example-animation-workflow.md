# Example End-to-End Agent Workflow

This trace demonstrates how an AI agent executes the **Mandatory 11-Step Workflow** upon receiving a brand-new user prompt.

## Incoming User Request
> *"Create an educational animation explaining Hash Table Collision Resolution (Chaining vs. Open Addressing) for undergraduate CS students."*

## Agent Execution Trace

1. **Step 1 — Understand Topic:** Core mechanism is mapping unbounded keys into fixed array slots via $h(k) = k \bmod m$; central problem is two distinct keys hashing to the same slot; central trade-off is pointer-chasing linked lists vs. contiguous cache-friendly probing (clustering).
2. **Step 2 — Audience & Level:** Undergraduate CS, Intermediate depth, English, concrete numeric keys (`12, 22, 32` with $m = 10$).
3. **Step 3 — Atomic Concept Breakdown:**
   - Scene 1: Concrete Hook (O(1) dictionary lookup vs. slow linear array scan).
   - Scene 2: Progressive Assembly (Hash function box + fixed vertical bucket column `0..9` + curly brace).
   - Scene 3: Failure-First Collision (`insert(22)` overwrites `12` at slot `2` → data loss).
   - Scene 4: Taxonomy Split (50/50 split: `Separate Chaining` vs. `Open Addressing` iconic glyphs).
   - Scene 5: Dual-View Chaining (Left: logical key insertion; Right: bucket column + dynamic heap linked-list nodes).
   - Scene 6: Spatial Morph to Open Addressing (Horizontal contiguous cell strip showing Linear Probing & Primary Clustering).
   - Scene 7: Quantitative Comparison (33/67 Icon + Sequence/Step comparison of Cache Misses & Probe Counts).
4. **Step 4 — Map to 6-Pillar Pedagogy:** Hook (S1) → Layering (S2) → Failure-First Overwrite (S3) → Dual-View Heap vs. Array (S5–S6) → Real-World Engine Callout (Python `dict` vs. Java `HashMap`) → Quantitative Proof (S7).
5. **Step 5 — Populate Storyboard:** Assign semantic colors once: Crimson Red = Key A (`12`), Slate Blue = Colliding Key B (`22`), Amber Gold = Hash Function $h(k)$ & probe arrows, Olive Green = Available/Resolved slot.
6. **Step 6 — Choose Visual Demonstrations:** Vertical bucket column with curly braces for address ranges; horizontal contiguous byte/slot array with yellow span brackets showing primary clustering; pastel thought bubble (`Slot 2 taken → try 3`).
7. **Step 7 — Bind Visual Design System:** Pure `#000000` canvas, `#1d1d1d` empty slots, `0px` array cell radius, `8px` hash-function pill, `JetBrains Mono` 4-tier typography.
8. **Step 8 — Choreograph Timing:** `350ms` slot fades, `600ms` hash arrow stroke-traces with synced `h(22) = 2` clip-reveal, `900ms` 38/62 camera reframe, `2.5s` stillness holds after collision & cluster reveals.
9. **Step 9 — Generate Code:** Emit `index.html`, `style.css`, and `script.js` using `TimelineEngine`, `StageCamera`, `AnimOps`, and `DiagramKit` with full playback controls.
10. **Step 10 — Test & Refine:** Verify every `path.getTotalLength()` call happens after DOM insertion; verify `viewBox` resets cleanly on `prevScene`/`nextScene`; verify zero text overlap on `1280×720` and scaled `768px` tablet viewports.
11. **Step 11 — Run 12-Point QA Checklist:** Confirm color roles never drift between Chaining and Probing, confirm zero decorative loops, confirm mathematical accuracy of all hash indices, and deliver complete files + run instructions.
