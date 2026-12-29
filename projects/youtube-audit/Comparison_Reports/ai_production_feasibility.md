# AI Video Production Feasibility Report (20–25 Minute Long-Form)

**Date:** 2026-12-29  
**Target Duration:** 20–25 minutes per episode (~3,000–3,750 spoken words at ~145–155 WPM)  
**Core Constraint:** Primarily autonomous, AI-assisted pipeline with **zero paid subscriptions required** for MVP production, prioritizing programmatic visuals/FFmpeg/HTML-SVG animations over expensive per-scene AI video generation.

---

## 1. End-to-End Pipeline Architecture

| Production Stage | Primary Tooling (Current / Free) | Secondary / Upgrade Option | Automation Level | Cost Tier |
|---|---|---|---|---|
| **1. Topic & Fact Research** | Web search + NotebookLM (`notebook.google.com`) + primary papers/patents/filings | Gemini Deep Research (if API enabled) | 85–95% autonomous | \$0 |
| **2. Script & Scene Plan** | Structured 8-Beat / 6-Step documentary script (`narration.json`) + visual cue tags | Gemini Web review for pacing & retention | 90–95% autonomous | \$0 |
| **3. Voiceover Generation** | **Primary:** Google AI Studio TTS (consistent studio narrator profile, chunked into 2–4 min sections) | **Offline/CLI (after Python install):** `edge-tts` (`WordBoundary`) or `Kokoro-82M` ONNX | 90% autonomous | \$0 |
| **4. Visual Assets & Illustrations** | **Primary:** Programmatic HTML5/CSS3/JS/SVG (`educational-animation-skill`) + Chart.js/D3/SVG charts + GeoJSON maps + **Google Flow** (authenticated) for bespoke editorial illustrations | Public-domain archival assets (NASA, Library of Congress, Wikimedia, US Patent Office) | 85–95% autonomous | \$0 |
| **5. Motion / Video Clips** | Programmatic SVG stroke traces, camera pan/zoom, Ken Burns transforms, data reveals | **Selective** Google Flow short video clips (only 2–4 hero transitions/episode — never every scene!) | 85–90% autonomous | \$0 (quota-disciplined) |
| **6. Video Assembly & Subtitles** | Headless Chromium frame capture / Remotion / Motion Canvas + **FFmpeg** muxing + `.srt` word-synced captions | Kdenlive / DaVinci Resolve (optional human final polish) | 80–90% autonomous | \$0 (needs FFmpeg + Python install in Phase 2) |
| **7. Thumbnail Generation** | Google Flow focal illustration + programmatic crisp HTML/SVG typography overlay | Manual A/B test variations via YouTube Studio | 90% autonomous | \$0 |
| **8. QA & Compliance Check** | `ffprobe` codec/loudness check + originality/copyright/policy checklist + fact audit | Gemini Video Analysis (GAB AI Studio) review pass | 85% autonomous | \$0 |

---

## 2. Feasibility Matrix: Shortlisted & Benchmark Candidates

| Channel Reference Model | Typical Visual Mix | AI Feasibility Score | Bottleneck / Risk | Est. Assets per 22-Min Episode |
|---|---|---:|---|---|
| **Asianometry (`@Asianometry`)** — Shortlist #1 | Editorial slides, patents, engineering schematics, timelines, charts, archival photos | **94 / 100** | Fact-checking technical specs; sourcing clean public-domain archival images | ~45–60 SVG diagrams/charts + ~25–35 Flow/archival stills + 2–3 Flow motion clips |
| **How Money Works (`@howmoneyworks`)** — Shortlist #2 | Financial charts, P&L visuals, headline cards, vector icons, minimalist silhouettes | **90 / 100** | Keeping current economic data fresh; avoiding generic finance-slop look | ~50–65 charts/cards + ~20–30 Flow/SVG illustrations + kinetic text |
| **Core Dumped (`@CoreDumpped`)** — Visual Benchmark | Pitch-black `#000000` semantic SVG diagrams, bit/memory layouts, animated step traces | **98 / 100** | Niche ceiling / slower topic velocity; high technical rigor required | ~8–12 interactive SVG scenes (100% covered by installed `educational-animation-skill`) |
| **Plainly Difficult (`@PlainlyDifficult`)** — Backup Benchmark | Flat facility schematics, timelines, incident flowcharts | **95 / 100** | Advertiser-suitability care around fatal disasters | ~40–55 flat schematics/timelines |
| **fern (`@fern-tv`)** — Anti-Example for Direct Cloning | Bespoke Blender 3D mannequin environments & dynamic lighting | **42 / 100** | Custom 3D character continuity is prohibitive autonomously | Not recommended for direct AI replication |
| **Mustard (`@MustardChannel`)** — Anti-Example for Direct Cloning | Photoreal custom 3D CAD aircraft/ships | **45 / 100** | Exact mechanical CAD geometry breaks in generative video | Not recommended for direct AI replication |

---

## 3. Resource & Time Estimate per 22-Minute Episode (Post-Phase 2 Setup)

| Phase | Estimated Wall-Clock Time | Dominant Resource |
|---|---:|---|
| Research & primary-source verification | 45–90 min | Web + NotebookLM + human spot-check |
| Script & storyboard (`~3,300 words`, ~12 chapters/scenes) | 30–45 min | LLM drafting + structural QA |
| Voiceover generation + word timestamps | 15–25 min | Google AI Studio TTS or local `edge-tts` / `Kokoro` |
| SVG diagrams, charts & Flow hero illustrations | 45–75 min | Local CPU + Flow quota (~20–35 images, 2–4 short clips) |
| Assembly, audio leveling, captions & render (`1080p 30fps`) | 20–40 min | Local CPU/GPU + FFmpeg + Chromium capture |
| Fact-check, YouTube policy check & final QA | 20–30 min | Review pass |
| **Total per 22-min episode** | **~3.0 – 5.0 hours** | **\$0 incremental tool cost** (using existing authenticated Google + local OSS stack) |

> **Critical Policy & Monetization Guardrail:** YouTube's policies on *inauthentic / mass-produced* and *altered/synthetic* content penalize low-effort templated slop, clipped stock slideshows, and undisclosed realistic AI impersonations. To remain fully monetizable:
> 1. Anchor every episode in **original research, primary documents, engineering papers, filings, or data models**.
> 2. Generate **bespoke explanatory diagrams, charts, and original scripts** (never reworded competitor transcripts).
> 3. Use **stylized editorial illustrations and technical diagrams** rather than deceptive photoreal deepfakes.
> 4. Add clear **synthetic-media disclosures** in YouTube Studio if any realistic AI scene depicts real people/events.
