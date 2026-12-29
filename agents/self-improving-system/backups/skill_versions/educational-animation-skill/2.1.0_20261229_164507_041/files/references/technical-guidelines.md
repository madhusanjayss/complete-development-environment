# Technical Implementation Guidelines

All educational animations must run natively in modern browsers using **HTML5, CSS3, Vanilla JavaScript (ES6+), and inline SVG** (plus Canvas API strictly when high-count procedural rendering or live math plots are needed). Zero external libraries or build steps are required.

## 1. HTML Architecture

- Keep the DOM minimal and semantic:
  1. `.studio-shell` — Full-viewport dark flex container centering the 16:9 stage and controls.
  2. `.stage-perspective` — Applies `perspective: 1400px` for 3D Y-axis card-flip transitions.
  3. `.stage-frame` — Locked `aspect-ratio: 16 / 9`, pure `#000000` surface, hosting `<svg id="stage-svg" viewBox="0 0 1280 720" preserveAspectRatio="xMidYMid meet">`.
  4. Inside `<svg id="stage-svg">`:
     - `<defs>` for reusable SVG `<marker>` arrowheads (white, amber, red, blue, green) and horizontal swimlane `<linearGradient>` presets.
     - `<g id="layer-bg">` (swimlanes, dividers, containers).
     - `<g id="layer-main">` (diagrams, nodes, memory columns, lifelines).
     - `<g id="layer-fx">` (arrows, flying tokens, focus boxes, curly braces, thought bubbles).
     - `<g id="layer-ui">` (Level-1/Level-2 titles, stage overlays).
  5. `.caption-bar` — Dedicated synced narration bar below the stage (never covers SVG coordinates).
  6. `.controls-bar` — Play/Pause, Restart Scene, Prev Scene, Next Scene, Scene Selector dropdown/pills, Progress bar, and Elapsed/Total timestamp.

## 2. CSS Architecture

- Define all visual tokens from `references/visual-design-system.md` once under `:root`.
- Provide reusable semantic SVG utility classes:
  - `.node-primary`, `.node-secondary`, `.node-system`, `.node-tertiary`
  - `.text-l1`, `.text-l2`, `.text-l3`, `.text-l4`
  - `.divider-dashed`, `.cell-box`, `.pill-box`, `.enclosure-box`
- Use CSS transitions *only* for external HUD buttons and the 3D `.stage-frame` flip class; drive all stage animations in JavaScript via `requestAnimationFrame` so **Pause**, **Resume**, and **Scene Scrubbing/Switching** remain 100% deterministic.

## 3. Centralized Timeline Engine (`TimelineEngine`)

Never use raw `setTimeout` chains to sequence animations. Implement a single master `requestAnimationFrame` engine with these invariants:

1. **Deterministic Clock:** Track `elapsedMs` per scene (`dt = Math.min(now - lastFrame, 50)` to prevent tab-switch jumps).
2. **Cue Track Model:** Every scene declares an array of cues:
   `{ at: ms, duration: ms, easing: fn, onStart?: fn, onUpdate?: (t) => void, onComplete?: fn }`
3. **Clean Pause & Resume:** Pausing stops `elapsedMs` progression immediately—freezing every mid-flight stroke trace, camera pan, and packet motion cleanly in place.
4. **Zero Overlap Guarantee:** Switching scenes or restarting increments a `runId` token, cancels active physics callbacks (`onFrame` hooks), clears all 4 SVG layers (`innerHTML = ''`), resets the SVG `viewBox` to `0 0 1280 720`, and initializes the target scene cleanly.
5. **Auto-Advance Option:** When `elapsedMs >= scene.duration`, either pause at the end of the final scene or automatically execute `transitionScene(current, next, scene.transition)` when auto-play is active.

## 4. Reusable Animation Primitives (`AnimOps`)

Every primitive returns a cue object or progress updater driven by `t ∈ [0, 1]`:

- `EASING.enter(t)` — JS approximation of `cubic-bezier(0.22, 1, 0.36, 1)` (e.g., `1 - Math.pow(1 - t, 3.2)`).
- `EASING.camera(t)` — JS approximation of `cubic-bezier(0.45, 0, 0.55, 1)` (smooth cubic ease-in-out).
- `fadeElement(el, from, to, at, duration = 350)`
- `crossFadeText(oldEl, newEl, at, duration = 350)`
- `drawLine(pathEl, at, duration = 600, { arrowEl, labelEl })` — Computes `getTotalLength()`, updates `strokeDashoffset`, and clips `labelEl` in lockstep.
- `moveObject(el, fromPos, toPos, at, duration = 750, easing = EASING.camera)` — Updates `transform="translate(x, y)"`.
- `moveAlongPath(tokenEl, pathEl, at, duration = 700, { onArrive })` — Samples `pathEl.getPointAtLength(t * L)`.
- `morphRect(rectEl, fromBox, toBox, at, duration = 850, { onTick })` — Interpolates `x, y, width, height`; calls `onTick(box)` to keep attached curly braces synced.
- `highlightElement(svgParent, box, color, at, duration = 500)` — Appends and stroke-traces a rounded focus rectangle.
- `cameraFocus(svgEl, fromVB, toVB, at, duration = 900)` — Interpolates `viewBox` coordinates smoothly.
- `setCaption(text, at)` — Updates the synchronized narration caption bar at exact cue timestamps.

## 5. Reusable Diagram Component Factory (`DiagramKit`)

All factories create namespaced SVG elements (`document.createElementNS('http://www.w3.org/2000/svg', tag)`) styled with CSS classes:

- `createNodeCircle(parent, { cx, cy, r, label, role })`
- `createMemoryColumn(parent, { x, y, w, h, title, segments })`
- `createBrace(parent, { x, y1, y2, label, side = 'right' })` — Generates a mathematically smooth cubic-bezier `{` or `}` SVG path with a live `.update(y1, y2)` method.
- `createSwimlane(parent, { x1, x2, y, h, role })`
- `createCellArray(parent, { x, y, cellW, cellH, values, role })`
- `createThoughtBubble(parent, { x, y, text, tint })`
- `createSequenceDiagram(parent, { actors, x, y, w, h })` — Returns `{ lifelines, addCall(at, fromIdx, toIdx, label, opts), addSelfCall(at, actorIdx, label) }`.
- `runCollisionDrift(nodes, bounds)` — Returns a per-frame updater `step(dt)` registered cleanly with the active scene's `onFrame` loop.

## 6. Performance & Responsiveness

- Prefer `transform` and `opacity` / `stroke-dashoffset` updates inside `rAF`; avoid forcing synchronous layout reflows during animation loops.
- Use `<canvas>` overlay *only* for pixel-level generative hooks (e.g., Mandelbrot sets, particle fields, signal waveforms); use inline SVG for all diagrams so lines remain razor-sharp at any DPI or zoom level.
- Support keyboard shortcuts (`Space` = Play/Pause, `ArrowRight` = Next Scene, `ArrowLeft` = Prev Scene, `R` = Restart Scene) for smooth presentation and study control.

## 7. v2.0 Voice-Synced Extension (`AudioSyncTimelineEngine`)

For voiced animations (the v2.0 default), replace the silent `TimelineEngine` above with `AudioSyncTimelineEngine` and the `onWord()` cue helper documented in `references/voice-timestamp-sync.md`:
- Reads `audio/sync-manifest.json` generated by `scripts/generate_voice_sync.py` (free `edge-tts` with `boundary="WordBoundary"`).
- Locks `elapsedMs` directly to `audioEl.currentTime * 1000` while MP3 audio plays, then finishes `postHoldMs` via `rAF`.
- Highlights the active spoken word in `#f5a623` inside `.caption-bar`.
- Automatically falls back to the browser's native Web Speech API (`window.speechSynthesis` + `onboundary`) when opened via `file://` or before MP3 generation.
- Supports silent mode cleanly by falling back to `fallbackAt` timestamps and `TimelineEngine` behavior.
