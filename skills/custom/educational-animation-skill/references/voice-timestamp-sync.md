# Voice Generation & Audio-Locked Timestamp Sync Specification

This specification extends `references/technical-guidelines.md` by making **spoken audio the single master clock** and binding every animation cue to exact spoken word timestamps.

## 1. Free 3-Tier Voice-Over + Word-Timestamp Stack

| Tier | Engine / Tool | Cost & Requirements | Timestamp Granularity | Best Use Case |
| :--- | :--- | :--- | :--- | :--- |
| **Tier 1 (Primary Production)** | `edge-tts` (Python 7.x+) | 100% Free, no API key, lightweight Python (`pip install -U edge-tts`), 400+ neural voices across 100+ languages (English, Tamil, etc.) | Exact Word-Level (`WordBoundary`) in 100-ns ticks (`ms = offset / 10_000`) — **must explicitly pass `boundary="WordBoundary"`** | Studio-quality `.mp3` voiceover + `sync-manifest.json` locked to `<audio>.currentTime` for zero-drift playback and video export. |
| **Tier 2 (100% Offline Local AI)** | `HeadTTS` / `Kokoro-82M-v1.0-ONNX-timestamped` | 100% Free & offline; runs locally in browser (WebGPU/WASM) or Node.js (`q8f16` ~86 MB model) | Phoneme & Word-Level timestamps + visemes | Fully offline local desktop/browser apps with zero external servers or rate limits. |
| **Tier 3 (Zero-Install Instant Preview)** | Web Speech API (`window.speechSynthesis`) | 100% Free, built into Chrome/Edge/Safari, zero downloads | Live `SpeechSynthesisUtterance.onboundary` (`event.name === 'word'`, `charIndex`) | Instant live voice + sync when opening `index.html` directly via `file://` before running the Python TTS builder. |

> **Critical `edge-tts` 7.x Detail:** In `edge-tts` 7.x+, the default metadata boundary changed to `SentenceBoundary`. You **must** pass `boundary="WordBoundary"` to `edge_tts.Communicate(...)` to receive per-word timestamps. Keep it upgraded (`pip install -U edge-tts`) to avoid 403 handshake errors when Microsoft rotates tokens.

## 2. Core Sync Principle: Audio Is the Master Clock

Never run an independent `performance.now()` timer alongside an `<audio>` element—browser timers and audio codecs drift apart by hundreds of milliseconds within seconds, and pause/seek operations break alignment.

Enforce **Single-Source-of-Truth Clocking**:
- **Mode A (Pre-Generated Free MP3 + `audio/sync-manifest.json` — Default):**
  - `elapsedMs = audioEl.currentTime * 1000` during speech.
  - Once `audioEl` ends, seamlessly continue `elapsedMs` via `rAF` for the scene's `postHoldMs` (the mandatory `1500–3000ms` comprehension hold) before advancing.
  - Because every `AnimOps` cue is a pure function of `elapsedMs`, **Play, Pause, Restart, Playback Speed (`0.75x–1.5x`), and Scrubbing** stay 100% locked to the spoken voice.
- **Mode B (Web Speech API Fallback — Zero Setup):**
  - If `audio/sync-manifest.json` is missing (e.g., user opened `index.html` directly without running Python or serving over HTTP), `AudioSyncTimelineEngine` speaks each scene's `narrationText` via `window.speechSynthesis`.
  - `utterance.onboundary` (`event.name === 'word'`) maps `event.charIndex` directly to the exact spoken word and snaps pending word-anchor cues in real time.

## 3. Word-Anchor Cue Resolution

Instead of brittle hardcoded timestamps (`at: 4280`), scenes declare **word-anchored cues**:

```javascript
// Triggers 80ms BEFORE the 1st occurrence of the spoken word "terminate"
onWord('terminate', AnimOps.fadeElement(p2, 1, 0.2, 0, 400), {
  occurrence: 1,
  offsetMs: -80,
  fallbackAt: 4280
})
```

When a scene loads:
1. `_resolveWordTimestamps(cues, manifestScene)` scans `manifestScene.words[]` (`{ word, norm, startMs, endMs }`) case-insensitively (stripping punctuation; preserving Unicode Tamil range `\u0B80-\u0BFF`).
2. Computes exact `at = Math.max(0, wordEntry.startMs + (offsetMs || 0))`.
3. Sorts resolved cues chronologically by `at` (preserving stable order when timestamps match).
4. If an anchor word isn't found (or when running without a manifest), gracefully falls back to `fallbackAt` (proportional estimate across the scene's duration).

## 4. Recommended Free Neural Voices (`edge-tts`)

Pick a calm, clear documentary/instructor voice matching the target language:
- **English (US — Calm Systems Instructor):** `en-US-AndrewMultilingualNeural` (or `en-US-GuyNeural`, `en-US-BrianNeural`) with `rate: "-4%"`.
- **English (UK — Crisp Academic):** `en-GB-RyanNeural` with `rate: "-3%"`.
- **English (Indian):** `en-IN-PrabhatNeural` or `en-IN-NeerjaNeural`.
- **Tamil:** `ta-IN-ValluvarNeural` (Male) or `ta-IN-PallaviNeural` (Female).

Run `edge-tts --list-voices` to inspect all 400+ available free voices.

## 5. Offline Alternative: HeadTTS / Kokoro-82M

When a project requires 100% offline synthesis with word timestamps (zero network dependency):
- Use **HeadTTS** (`github.com/met4citizen/HeadTTS`) backed by `onnx-community/Kokoro-82M-v1.0-ONNX-timestamped` (`dtype: "q8f16"`, ~86 MB) via WebGPU/WASM in browser or a local Node.js server (port `8882`).
- Map HeadTTS output arrays (`words[]`, `wtimes[]`, `wdurations[]`) directly into the identical `sync-manifest.json` schema (`{ word, norm, startMs, endMs }`) so zero changes are needed in `AudioSyncTimelineEngine`.

## 6. Audio-Locked Drop-In Engine (`AudioSyncTimelineEngine`)

Replace the silent v1.0 `TimelineEngine` in `script.js` with this unified engine whenever narration audio or live speech fallback is enabled:

```javascript
/* =====================================================================
 * AUDIO-LOCKED WORD-SYNC TIMELINE ENGINE (v2.0)
 * Supports:
 *   1. Pre-generated edge-tts / Kokoro MP3 + sync-manifest.json (Primary)
 *   2. Native Browser Web Speech API + onboundary (Zero-install Fallback)
 * ===================================================================== */

function normalizeWord(w) {
  return String(w || '').replace(/[^a-zA-Z0-9\u0B80-\u0BFF]+/g, '').toLowerCase();
}

function onWord(anchor, animCue, opts = {}) {
  return {
    ...animCue,
    anchor: normalizeWord(anchor),
    occurrence: opts.occurrence || 1,
    offsetMs: opts.offsetMs ?? -60, // Lead slightly (-60ms) so visual lands on the syllable
    fallbackAt: opts.fallbackAt ?? animCue.at ?? 0
  };
}

class AudioSyncTimelineEngine {
  constructor(scenes, manifestUrl = 'audio/sync-manifest.json') {
    this.scenes = scenes;
    this.manifestUrl = manifestUrl;
    this.manifest = null;
    this.voiceMode = 'mp3'; // 'mp3' | 'webspeech' | 'silent'

    this.svg = document.getElementById('stage-svg');
    this.frame = document.getElementById('stage-frame');
    this.layers = {
      bg:   document.getElementById('layer-bg'),
      main: document.getElementById('layer-main'),
      fx:   document.getElementById('layer-fx'),
      ui:   document.getElementById('layer-ui')
    };

    this.captionEl = document.getElementById('caption-text');
    this.counterEl = document.getElementById('scene-counter');
    this.titleEl = document.getElementById('scene-title-label');
    this.progressEl = document.getElementById('progress-fill');
    this.timeEl = document.getElementById('time-readout');
    this.playBtn = document.getElementById('btn-play');
    this.selectEl = document.getElementById('scene-select');

    this.audio = new Audio();
    this.audio.preload = 'auto';
    this.audioEnded = false;
    this.audio.addEventListener('ended', () => { this.audioEnded = true; });

    this.currentIndex = 0;
    this.elapsed = 0;
    this.sceneDuration = 10000;
    this.playing = false;
    this.lastTs = 0;
    this.rafId = null;
    this.runId = 0;
    this.speechToken = 0;

    this.activeCues = [];
    this.activeWords = [];
    this.wordSpans = [];
    this.activeOnFrame = null;
    this.activeOnExit = null;

    this._initUI();
    this._boot();
  }

  async _boot() {
    // Avoid noisy CORS console errors when opened directly via file://
    if (window.location.protocol !== 'file:') {
      try {
        const res = await fetch(this.manifestUrl);
        if (res.ok) {
          this.manifest = await res.json();
          this.voiceMode = 'mp3';
        } else {
          this.voiceMode = 'speechSynthesis' in window ? 'webspeech' : 'silent';
        }
      } catch {
        this.voiceMode = 'speechSynthesis' in window ? 'webspeech' : 'silent';
      }
    } else {
      this.voiceMode = 'speechSynthesis' in window ? 'webspeech' : 'silent';
    }
    this.loadScene(0, false);
  }

  _initUI() {
    this.scenes.forEach((s, idx) => {
      const opt = document.createElement('option');
      opt.value = String(idx);
      opt.textContent = s.title;
      this.selectEl.appendChild(opt);
    });

    this.playBtn.addEventListener('click', () => (this.playing ? this.pause() : this.play()));
    document.getElementById('btn-restart').addEventListener('click', () => this.loadScene(this.currentIndex, true));
    document.getElementById('btn-prev').addEventListener('click', () => this.goToScene(this.currentIndex - 1));
    document.getElementById('btn-next').addEventListener('click', () => this.goToScene(this.currentIndex + 1));
    this.selectEl.addEventListener('change', (e) => this.goToScene(Number(e.target.value)));

    window.addEventListener('keydown', (e) => {
      if (e.target.tagName === 'SELECT' || e.target.tagName === 'INPUT') return;
      if (e.code === 'Space') { e.preventDefault(); this.playing ? this.pause() : this.play(); }
      if (e.code === 'ArrowRight') this.goToScene(this.currentIndex + 1);
      if (e.code === 'ArrowLeft') this.goToScene(this.currentIndex - 1);
      if (e.key === 'r' || e.key === 'R') this.loadScene(this.currentIndex, true);
    });
  }

  _resolveWordTimestamps(cues, manifestScene) {
    const words = manifestScene?.words || [];
    return cues
      .map((cue, order) => {
        let resolvedAt = cue.at ?? cue.fallbackAt ?? 0;
        if (cue.anchor && words.length > 0) {
          let hits = 0;
          for (const w of words) {
            if (w.norm === cue.anchor || w.norm.startsWith(cue.anchor)) {
              hits++;
              if (hits === (cue.occurrence || 1)) {
                resolvedAt = Math.max(0, w.startMs + (cue.offsetMs || 0));
                break;
              }
            }
          }
        }
        return { ...cue, at: resolvedAt, order, started: false, done: false };
      })
      .sort((a, b) => a.at - b.at || a.order - b.order);
  }

  _renderWordCaptions(words, fallbackText) {
    this.captionEl.innerHTML = '';
    this.wordSpans = [];
    if (words && words.length > 0) {
      words.forEach((w, idx) => {
        const span = document.createElement('span');
        span.textContent = w.word + (idx < words.length - 1 ? ' ' : '');
        span.style.transition = 'color 120ms ease';
        span.style.color = '#8a8a8a';
        this.captionEl.appendChild(span);
        this.wordSpans.push(span);
      });
    } else if (fallbackText) {
      this.captionEl.textContent = fallbackText;
    }
  }

  _highlightActiveWord(ms) {
    if (!this.activeWords.length) return;
    for (let i = 0; i < this.activeWords.length; i++) {
      const w = this.activeWords[i];
      const span = this.wordSpans[i];
      if (!span) continue;
      if (ms >= w.startMs && ms <= w.endMs + 120) {
        span.style.color = '#f5a623'; // Active spoken word in Amber Gold
      } else if (ms > w.endMs + 120) {
        span.style.color = '#ffffff'; // Spoken words crisp white
      } else {
        span.style.color = '#7a7a7a'; // Upcoming words muted
      }
    }
  }

  _stopAudio() {
    this.speechToken++;
    this.audio.pause();
    this.audio.currentTime = 0;
    this.audioEnded = false;
    if ('speechSynthesis' in window) window.speechSynthesis.cancel();
  }

  _clearStage() {
    if (this.activeOnExit) this.activeOnExit();
    Object.values(this.layers).forEach((g) => { g.innerHTML = ''; });
    this.svg.setAttribute('viewBox', '0 0 1280 720');
    this.activeCues = [];
    this.activeWords = [];
    this.wordSpans = [];
    this.activeOnFrame = null;
    this.activeOnExit = null;
  }

  loadScene(index, autoPlay = false) {
    this.runId++;
    this.pause();
    this._stopAudio();
    this._clearStage();

    this.currentIndex = Math.max(0, Math.min(index, this.scenes.length - 1));
    const scene = this.scenes[this.currentIndex];
    const mScene = this.manifest?.scenes?.[scene.id] || null;

    this.elapsed = 0;
    this.activeWords = mScene?.words || [];
    this.sceneDuration = mScene?.totalDurationMs || scene.duration;

    if (this.voiceMode === 'mp3' && mScene?.audioFile) {
      this.audio.src = mScene.audioFile;
      this.audio.load();
    }

    this.counterEl.textContent = `Scene ${this.currentIndex + 1} / ${this.scenes.length}`;
    this.titleEl.textContent = scene.title;
    this.selectEl.value = String(this.currentIndex);

    const built = scene.setup({
      svg: this.svg,
      layers: this.layers,
      setCaption: (txt) => {
        if (!this.activeWords.length) this.captionEl.textContent = txt;
      }
    });

    this._renderWordCaptions(this.activeWords, scene.narrationText || '');
    this.activeCues = this._resolveWordTimestamps(built.cues || [], mScene);
    this.activeOnFrame = built.onFrame || null;
    this.activeOnExit = built.onExit || null;

    this._stepCues(0);
    this._updateHUD();
    if (autoPlay) this.play();
  }

  _startWebSpeechFallback(scene) {
    if (!scene.narrationText || !('speechSynthesis' in window)) return;
    const token = ++this.speechToken;
    window.speechSynthesis.cancel();
    const utter = new SpeechSynthesisUtterance(scene.narrationText);
    utter.rate = 0.96;
    const seenCounts = {};

    utter.onboundary = (ev) => {
      if (token !== this.speechToken || ev.name !== 'word') return;
      const tail = scene.narrationText.slice(ev.charIndex);
      const match = tail.match(/^[^\s]+/);
      if (!match) return;
      const norm = normalizeWord(match[0]);
      seenCounts[norm] = (seenCounts[norm] || 0) + 1;

      for (const cue of this.activeCues) {
        if (!cue.started && cue.anchor === norm && (cue.occurrence || 1) === seenCounts[norm]) {
          cue.at = this.elapsed;
        }
      }
    };
    utter.onerror = () => {
      if (token !== this.speechToken) return;
      // Gracefully keep visual timeline advancing silently if speech synthesis errors
      this.voiceMode = 'silent';
    };
    window.speechSynthesis.speak(utter);
  }

  goToScene(targetIndex) {
    if (targetIndex < 0 || targetIndex >= this.scenes.length) return;
    const mode = this.scenes[this.currentIndex]?.transition || 'fade';
    const token = ++this.runId;
    this.pause();
    this._stopAudio();

    if (mode === 'flipY') {
      this.frame.classList.add('flip-out');
      window.setTimeout(() => {
        if (token !== this.runId) return;
        this.loadScene(targetIndex, false);
        this.frame.classList.remove('flip-out');
        this.frame.classList.add('flip-in-start');
        void this.frame.offsetWidth;
        this.frame.classList.remove('flip-in-start');
        this.play();
      }, 350);
    } else {
      this.frame.classList.add('fade-out');
      window.setTimeout(() => {
        if (token !== this.runId) return;
        this.loadScene(targetIndex, true);
        this.frame.classList.remove('fade-out');
      }, 300);
    }
  }

  play() {
    if (this.playing) return;
    const scene = this.scenes[this.currentIndex];
    if (this.elapsed >= this.sceneDuration) {
      this.loadScene(this.currentIndex, true);
      return;
    }

    this.playing = true;
    this.playBtn.textContent = '⏸ Pause';
    this.lastTs = performance.now();

    const mScene = this.manifest?.scenes?.[scene.id];
    if (this.voiceMode === 'mp3' && mScene && !this.audioEnded) {
      this.audio.play().catch(() => {
        this.voiceMode = 'webspeech';
        this._startWebSpeechFallback(scene);
      });
    } else if (this.voiceMode === 'webspeech') {
      if (this.elapsed >= 50 && window.speechSynthesis.paused && window.speechSynthesis.speaking) {
        window.speechSynthesis.resume();
      } else if (this.elapsed < 50) {
        this._startWebSpeechFallback(scene);
      }
    }

    const tick = (now) => {
      if (!this.playing) return;
      const dt = Math.min(now - this.lastTs, 50);
      this.lastTs = now;

      // SINGLE MASTER CLOCK: lock elapsed directly to audio.currentTime while audio plays
      if (this.voiceMode === 'mp3' && mScene && !this.audioEnded && !this.audio.paused) {
        this.elapsed = this.audio.currentTime * 1000;
      } else {
        this.elapsed += dt;
      }

      this._stepCues(dt);
      this._highlightActiveWord(this.elapsed);
      this._updateHUD();

      if (this.elapsed >= this.sceneDuration) {
        if (this.currentIndex < this.scenes.length - 1) {
          this.goToScene(this.currentIndex + 1);
        } else {
          this.pause();
        }
        return;
      }
      this.rafId = requestAnimationFrame(tick);
    };
    this.rafId = requestAnimationFrame(tick);
  }

  pause() {
    this.playing = false;
    this.playBtn.textContent = '▶ Play';
    if (!this.audio.paused) this.audio.pause();
    if ('speechSynthesis' in window && window.speechSynthesis.speaking) {
      window.speechSynthesis.pause();
    }
    if (this.rafId) cancelAnimationFrame(this.rafId);
    this.rafId = null;
  }

  _stepCues(dt) {
    for (const cue of this.activeCues) {
      if (this.elapsed < cue.at || cue.done) continue;
      if (!cue.started) {
        cue.started = true;
        if (cue.onStart) cue.onStart();
      }
      if (cue.duration <= 0) {
        if (cue.onComplete) cue.onComplete();
        cue.done = true;
        continue;
      }
      const raw = Math.min(1, (this.elapsed - cue.at) / cue.duration);
      const eased = (cue.easing || EASING.enter)(raw);
      if (cue.onUpdate) cue.onUpdate(eased);
      if (raw >= 1) {
        if (cue.onComplete) cue.onComplete();
        cue.done = true;
      }
    }
    if (this.activeOnFrame) this.activeOnFrame(dt, this.elapsed);
  }

  _updateHUD() {
    const pct = Math.min(100, (this.elapsed / this.sceneDuration) * 100);
    this.progressEl.style.width = `${pct}%`;
    this.timeEl.textContent =
      `${(this.elapsed / 1000).toFixed(1).padStart(4, '0')}s / ${(this.sceneDuration / 1000).toFixed(1).padStart(4, '0')}s`;
  }
}
```

## 7. Local Voice-Synced Pipeline Runbook

First, probe whether a real Python 3 interpreter (not a Windows Store stub) and `edge-tts` are installed:

```powershell
powershell -NoProfile -NonInteractive -ExecutionPolicy Bypass -File "C:\Users\Madhu Sanjay\.gemini\config\skills\educational-animation-skill\scripts\Test-VoiceRuntime.ps1"
```

- **If `recommendedMode === "webspeech-fallback"`:** Open `index.html` directly in Chrome/Edge/Safari — `_boot()` skips `fetch()` on `file://` (zero CORS error) and automatically narrates via Web Speech API `onboundary` fallback.
- **If `recommendedMode === "install-edge-tts"` or `"mp3-edge-tts"`:**

```bash
# 1. Install free neural TTS (once, using detected pythonCandidate)
pip install -U edge-tts

# 2. Generate synced voice MP3s + word timestamps from narration.json
python scripts/generate_voice_sync.py narration.json --out audio

# 3. Serve locally so fetch('audio/sync-manifest.json') loads without file:// CORS blocks
python -m http.server 8000
```

Open `http://localhost:8000` and press `Space` (Play). Every arrow trace, memory reveal, failure highlight, and amber caption word stays frame-locked to the voice.

---

## 8. Permanent Channel Voice (`Sadaltager`) & Expressive Gemini 3.8 Flash TTS Standard

When generating scripts or prompts for **Google AI Studio Playground (`aistudio.google.com/generate-speech`)** or the **Gemini API (`gemini-3.8-flash-tts`)**, always apply this permanent voice and expressiveness contract:

- **Locked Primary Voice:** **`Sadaltager`** (`Speaker 1 - Sadaltager`, verified `Gender = Masculine`, English US).
- **Primary Model:** **`gemini-3.8-flash-tts`** (baseline UI dropdown: **`Narration`**).
- **Mandatory Split-Scope Expression Rule** (because `gemini-3.8-flash-tts` reads the transcript verbatim):
  1. **Sustained Delivery (`speech_metadata.style` / `< > + Expression` UI control):** Put ALL lasting acting instructions here — **emotion, pitch highs and lows, speaking pace, chest warmth, intensity, tension, whispering vs. projection, and conversational naturalness**. Never embed `"Say happily:"` or `"Speak deeply:"` inside the spoken script.
  2. **Momentary Vocal Events (Inline Angle-Bracket Tags `< >`):** Insert point-in-time non-speech cues and micro-pauses directly inside the spoken transcript using angle brackets:
     - **Pauses & pacing breaths:** `<short pause>`, `<breath>`
     - **Emotional human cues (use sparingly & tastefully):** `<sigh>`, `<gasp>`, `<laugh>`, `<cough>`, `<groan>`, `<whimper>`, `<pant>`, `<throat-clearing>`
  3. **Dynamic Highs & Lows (Anti-Monotone Requirement):** Every narration script MUST alternate energy deliberately instead of sitting in one flat tone:
     - **Highs:** Upward curiosity lift on hooks/questions, brisk energized climb on breakthroughs & surprising metrics (no shouting).
     - **Lows:** Grounded chest-voice drop, slower deliberate phrasing, restrained tension before reveals, and quiet reflective pauses on payoffs.
     - **Transitions:** Separate contrasting beats into distinct `+ Add speech block` turns with tailored `Expression` notes so `Sadaltager` sounds genuinely human across 20–25 minutes.
- **Canonical Multi-Block Prompt Pattern:**
  - *Metadata / Expression:* `Narration — warm, intelligent documentary host; open with bright upward curiosity, then slow and drop pitch low with knowing weight; natural human breath, zero newsreader stiffness.`
  - *Transcript:* `<breath> Have you ever wondered why the most powerful AI chips on Earth <short pause> depend on a factory almost nobody has ever heard of?`
- **Free Local / CI Fallback (Only When AI Studio API Key Is Unavailable):** Use `edge-tts` (`en-US-AndrewNeural`, verified `Male`, Round 1 `#1` in channel casting) with explicit **per-beat `rate` (`-11%` to `+7%`), `pitch` (`-9Hz` to `+8Hz`), and silence pauses (`450–900ms`)** to mirror the same high/low emotional curve. Always label fallback audio honestly — **never** present `edge-tts` output as `Sadaltager`.
- **Mandatory Chunk-Duration Rule (`1.5–3.0 min`):** ALWAYS generate **`1.5 to 3.0 minutes` per TTS call (`~220–445` spoken words @ ~148 WPM)** — never 1-line or 2-line snippets. Group shorter adjacent scenes into cohesive multi-beat chunks so voice warmth, pacing, and emotional arcs stay natural across the episode.
