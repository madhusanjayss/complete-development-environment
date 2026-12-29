# Recommended Project Structure

Choose **Option A (Modular Multi-File)** for multi-scene educational modules that will be iterated on, or **Option B (Single-File Standalone)** when the user explicitly requests a single portable `.html` file. Both use identical architecture and zero external dependencies.

## Option A: Modular Multi-File Architecture (Default)

```text
<topic-slug>-animation/
├── index.html            # Semantic 16:9 stage shell, SVG layer stacks, caption bar, playback HUD
├── style.css             # Permanent :root design tokens, typography tiers, SVG semantic classes, HUD styles
├── script.js             # Entry point: AudioSyncTimelineEngine (or TimelineEngine), scenes, controls & hotkeys
├── narration.json        # (v2.0) Spoken narration script per scene + voice/rate + postHoldMs
├── audio/                # (v2.0) Generated via scripts/generate_voice_sync.py
│   ├── s01-hook.mp3      # Free edge-tts WordBoundary MP3 per scene
│   └── sync-manifest.json # Exact millisecond word timestamps for audio-locked cues & caption highlight
└── engine/               # (Optional split for large projects; may be kept at top of script.js)
    ├── timeline.js       # AudioSyncTimelineEngine / TimelineEngine + StageCamera + EASING curves
    ├── anim-ops.js       # Reusable progress-driven animation primitives (AnimOps) + onWord()
    ├── diagram-kit.js    # SVG component factories (DiagramKit)
    └── scenes.js         # Declarative topic scene modules
```

> **Note:** If running directly via `file://` without a local HTTP server, load plain `<script defer src="...">` tags (or combine engine + scenes into `script.js`) instead of ES module `import` statements to avoid browser CORS restrictions on `file://` origins. When using pre-generated `audio/sync-manifest.json`, serve locally (e.g., `python -m http.server 8000`) so `fetch()` succeeds; otherwise `AudioSyncTimelineEngine` automatically falls back to the browser's Web Speech API.

## Option B: Single-File Standalone Architecture

```text
<topic-slug>-animation.html
  ├── <style>  Permanent visual design tokens + responsive 16:9 stage + HUD
  ├── <main>   Stage SVG (#layer-bg, #layer-main, #layer-fx, #layer-ui) + Caption + Controls
  └── <script> EASING → AnimOps → DiagramKit → StageCamera → TimelineEngine → Scenes[] → Boot
```

## Wiring Contract (Mandatory Across Both Options)

- `index.html` defines `#stage-perspective > #stage-frame > svg#stage-svg[viewBox="0 0 1280 720"]` containing `<defs>` and the 4 ordered `<g>` layers (`#layer-bg`, `#layer-main`, `#layer-fx`, `#layer-ui`), plus `#caption-text` and playback buttons (`#btn-play`, `#btn-prev`, `#btn-next`, `#btn-restart`, `#scene-select`, `#progress-bar`).
- `style.css` owns 100% of colors, fonts, stroke widths, dashed line styles, and responsive sizing via CSS variables—never hardcode unrelated hex colors inside scene code.
- `script.js` initializes `TimelineEngine` on `DOMContentLoaded`, preloads Scene 0 paused or playing cleanly, guarantees teardown on every scene switch, and binds keyboard navigation (`Space`, `ArrowLeft`, `ArrowRight`, `R`).
