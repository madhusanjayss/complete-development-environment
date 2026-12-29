# Animation Rules & Motion Language

All motion in this system is **didactic, deterministic, and restrained**. Every movement must visually demonstrate state change, data flow, ownership, or logical causality.

## 1. Timing & Easing Constants

| Motion Class | Duration | Easing Curve | Purpose |
| :--- | :--- | :--- | :--- |
| **Micro Reveal / Fade / Text Swap** | `300–500ms` (default `350ms`) | `cubic-bezier(0.22, 1, 0.36, 1)` | Element entrances, opacity dissolves, label cross-fades (`P1 → A`). |
| **Stroke Trace & Highlight Draw** | `450–750ms` (default `600ms`) | `cubic-bezier(0.22, 1, 0.36, 1)` | Arrows, curly braces, focus boxes, dashed dividers, under-brackets. |
| **Spatial Transform & Camera Move** | `700–1100ms` (default `900ms`) | `cubic-bezier(0.45, 0, 0.55, 1)` | `viewBox` pan/zoom, 38/62 split reframes, vertical-to-horizontal FLIP morphs, container boundary expansion. |
| **3D Card-Flip Transition** | `700ms` (`350ms` out + `350ms` in) | `ease-in` out / `ease-out` in | Architectural scope jumps (e.g., single machine → networked machines). |
| **Comprehension Hold Window** | `1500–4000ms` | Static (zero motion) | Mandatory visual stillness after a key transformation while narration elaborates. |

**Inter-Element Stagger:** When revealing ordered siblings (bullet lists, memory segments, array cells, multiple icons), stagger entrances by `120–250ms` synced to narration cadence.

## 2. Core Animation Techniques

### A. Opacity Fade & Label Cross-Dissolve
- **Standard Entrance/Exit:** Animate `opacity: 0 → 1` (or `1 → 0`) over `350ms`. Avoid unnecessary vertical slide bounce unless elements are physically docking (e.g., browser renderer cards sliding up to dock into a host container).
- **Cross-Dissolve Rename:** To evolve terminology without breaking continuity (`P1 → A`, `Mailbox → PORT`), stack old and new `<text>` nodes at identical coordinates and cross-fade simultaneously over `350ms` (optionally precede with a `450ms` red or amber highlight box).

### B. SVG Stroke-Trace Drawing
- Measure exact path length via `const L = pathEl.getTotalLength()`.
- Initialize `stroke-dasharray: L; stroke-dashoffset: L`.
- Animate `stroke-dashoffset: L → 0` over `450–750ms`.
- Keep arrowheads hidden until `progress >= 0.85` (or translate a custom arrow tip along `getPointAtLength(progress * L)` for razor-sharp tracking).

### C. Synced Label Clip-Reveal
- Pair arrow traces with their function/action label (`connect(B)`, `create_shared_region()`, `send()`).
- Reveal the label using horizontal `clip-path: inset(0 100% 0 0) → inset(0 0% 0 0)` locked to the exact `progress` (`0 → 1`) of the companion stroke trace so text appears as the arrow draws across.

### D. Container Expansion & Dynamic Boundary Morph
- Animate SVG `<rect>` geometry (`x`, `y`, `width`, `height`) to wrap newly added subcomponents (e.g., a process boundary stretching vertically to enclose `HEAP`, `STACK`, and `CPU State`, or an address space growing into a shared overlap region).
- Recalculate attached curly-brace SVG paths (`d` attribute) every animation frame so braces stay mechanically locked to the expanding block edges.

### E. 2D Virtual Camera (Pan, Zoom, Split-Screen Reframe)
- Never rebuild a scene from scratch when shifting perspective.
- Interpolate the master SVG `viewBox` (`x, y, width, height`) or a `<g class="camera-rig">` transform over `700–1100ms` using symmetric ease-in-out (`cubic-bezier(0.45, 0, 0.55, 1)`).
- Signature move: Scale down and shift a centered logical diagram into the left `38%` while fading in the dashed `#555555` divider and physical internal view on the right `62%`.

### F. Spatial Orientation Morph (FLIP)
- To zoom from a macro layout into a micro data view (e.g., vertical shared memory slice → full-width horizontal byte array), fade surrounding columns out (`350ms`) while interpolating the target block's bounding rect (`x, y, w, h`) smoothly into its new centered horizontal orientation (`850ms`), then subdivide into cells.

### G. Path-Following Packet/Token Motion (With Lockstep Side-Effects)
- Move envelopes, bytes, or packets by sampling `pathEl.getPointAtLength(t * L)` inside `requestAnimationFrame`.
- In dual-view scenes, pair the left-side logical token flight with a synchronized right-side queue/table mutation (`onProgress` or `onArrive`) so the student sees cause and physical effect simultaneously.

### H. Dynamic Focus Grouping & Span Brackets
- Draw rounded amber (`#E2A829`) or red (`#D93838`) SVG boxes around grouped bullets or terms using stroke-trace drawing (`500ms`) before tracing a causal arrow connecting the two boxes.
- For bit/byte/element grouping, morph bottom curly brackets smoothly across cell indices (e.g., 1-cell span → 4-cell span) to illustrate changing interpretation widths.

### I. Soft-Collision Drift Physics
- For demonstrating independent or isolated entities (e.g., isolated processes/nodes), run a lightweight `requestAnimationFrame` 2D circle-circle elastic repulsion loop within a bounded box so circles drift calmly and bounce off each other without ever overlapping.

### J. 3D Card-Flip Transition
- Apply `perspective: 1400px` to the stage wrapper.
- Rotate outgoing stage `rotateY(0deg → 90deg)` over `350ms`, swap scene DOM/SVG cleanly at `90deg`, and rotate incoming stage `rotateY(-90deg → 0deg)` over `350ms`.

## 3. Synchronization & Anti-Patterns

- **Keyword Lock:** Every visual cue must start slightly ahead (`0–100ms`) or land directly on the matching spoken/captioned keyword.
- **Forbidden Animations:**
  - No continuous bobbing, floating, breathing, or pulsing idle loops.
  - No elastic cartoon bounces, confetti, or starburst particles.
  - No sweeping wipe/slide-deck transitions that hide spatial relationships.
