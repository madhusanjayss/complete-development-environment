(() => {
  'use strict';

  const SVG_NS = 'http://www.w3.org/2000/svg';

  /* =====================================================================
   * 0. PERMANENT SEMANTIC COLOR ROLES (Locked Across All 11 Scenes)
   * ===================================================================== */
  const ROLES = {
    primary:   { stroke: '#d93838', fill: 'rgba(185, 28, 28, 0.24)' },   // Process A / Sender / Faults
    secondary: { stroke: '#6e8fb8', fill: 'rgba(74, 120, 180, 0.22)' },  // Process B / Receiver / Queues
    system:    { stroke: '#e2a829', fill: 'rgba(175, 125, 15, 0.28)' },  // OS / Kernel / Syscalls / Focus
    tertiary:  { stroke: '#8dc63f', fill: 'rgba(110, 165, 45, 0.20)' },  // Categories / Entity C / Valid & Lock
    blendA:    { stroke: '#ffffff', fill: '#3e3bb8' },                   // Process A Physical RAM
    blendB:    { stroke: '#ffffff', fill: '#a4249c' },                   // Process B Physical RAM
    overlap:   { stroke: '#ffffff', fill: '#5d2ea6' },                   // Shared Memory Overlap Region
    orange:    { stroke: '#d96b27', fill: 'rgba(217, 107, 39, 0.26)' },  // TEXT/DATA / Barrier / Renderer
    teal:      { stroke: '#6e8fb8', fill: 'rgba(11, 70, 90, 0.30)' },    // Host / Browser Container
    surface:   { stroke: '#ffffff', fill: '#1d1d1d' },                   // Neutral Charcoal Well
    free:      { stroke: '#555555', fill: '#141414' }                    // Unmapped / Empty Slot
  };

  /* =====================================================================
   * 1. EASING CURVES & HELPERS
   * ===================================================================== */
  const EASING = {
    linear: (t) => t,
    enter:  (t) => 1 - Math.pow(1 - t, 3.2),                // cubic-bezier(0.22, 1, 0.36, 1)
    camera: (t) => (t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2)
  };

  const lerp = (a, b, t) => a + (b - a) * t;
  const unwrap = (target) => (target && target.group ? target.group : target);

  function normalizeWord(w) {
    return String(w || '').replace(/[^a-zA-Z0-9\u0B80-\u0BFF]+/g, '').toLowerCase();
  }

  /**
   * Word-anchor cue binding (v2.0):
   * Triggers `animCue` relative to a spoken keyword inside the scene narration.
   * Works with:
   *   - Pre-generated edge-tts / Kokoro sync-manifest.json (exact ms WordBoundary)
   *   - Browser Web Speech API onboundary (real-time snap to spoken word)
   *   - Silent mode / proportional fallback estimates
   */
  function onWord(anchor, animCue, opts = {}) {
    return {
      ...animCue,
      anchor: normalizeWord(anchor),
      occurrence: opts.occurrence || 1,
      offsetMs: opts.offsetMs ?? -60,
      fallbackAt: opts.fallbackAt
    };
  }

  /**
   * Estimates per-word timestamps (~150 WPM + punctuation breaths) when no
   * pre-generated edge-tts sync-manifest.json is present yet.
   */
  function buildEstimatedWords(text) {
    const rawTokens = String(text || '').trim().split(/\s+/).filter(Boolean);
    const words = [];
    let cursorMs = 150;
    for (const token of rawTokens) {
      const cleanLen = Math.max(2, normalizeWord(token).length);
      const durMs = Math.max(180, Math.min(720, 145 + cleanLen * 40));
      words.push({
        word: token,
        norm: normalizeWord(token),
        startMs: Math.round(cursorMs),
        endMs: Math.round(cursorMs + durMs)
      });
      cursorMs += durMs + 42;
      if (/[.?!]$/.test(token)) cursorMs += 420;
      else if (/[,;:—]$/.test(token)) cursorMs += 200;
    }
    return { words, speechDurationMs: words.length ? words[words.length - 1].endMs : 0 };
  }

  function svgEl(tag, attrs = {}, parent = null) {
    const node = document.createElementNS(SVG_NS, tag);
    for (const [k, v] of Object.entries(attrs)) {
      if (v !== undefined && v !== null) node.setAttribute(k, String(v));
    }
    if (parent) parent.appendChild(node);
    return node;
  }

  function roundedRectPath(x, y, w, h, r = 8) {
    const rr = Math.min(r, w / 2, h / 2);
    return [
      `M ${x + rr} ${y}`,
      `L ${x + w - rr} ${y}`,
      `A ${rr} ${rr} 0 0 1 ${x + w} ${y + rr}`,
      `L ${x + w} ${y + h - rr}`,
      `A ${rr} ${rr} 0 0 1 ${x + w - rr} ${y + h}`,
      `L ${x + rr} ${y + h}`,
      `A ${rr} ${rr} 0 0 1 ${x} ${y + h - rr}`,
      `L ${x} ${y + rr}`,
      `A ${rr} ${rr} 0 0 1 ${x + rr} ${y}`,
      'Z'
    ].join(' ');
  }

  /* =====================================================================
   * 2. REUSABLE DIAGRAM COMPONENT FACTORY (DiagramKit)
   * ===================================================================== */
  const DiagramKit = {
    createText(parent, { x, y, text, cls = 'text-l4', fill, anchor, opacity = 1, weight, size }) {
      const t = svgEl('text', { x, y, class: cls, opacity }, parent);
      if (fill) t.style.fill = fill;
      if (anchor) t.style.textAnchor = anchor;
      if (weight) t.style.fontWeight = String(weight);
      if (size) t.style.fontSize = typeof size === 'number' ? `${size}px` : size;
      t.textContent = text;
      return t;
    },

    createLine(parent, { x1, y1, x2, y2, cls, stroke = '#ffffff', strokeWidth = 2, dash, opacity = 1 }) {
      return svgEl('line', {
        x1, y1, x2, y2,
        class: cls || null,
        stroke: cls ? null : stroke,
        'stroke-width': cls ? null : strokeWidth,
        'stroke-dasharray': dash || null,
        opacity
      }, parent);
    },

    createPath(parent, { d, stroke = '#ffffff', strokeWidth = 2, fill = 'none', dash, markerEnd, opacity = 1 }) {
      const path = svgEl('path', {
        d, stroke, 'stroke-width': strokeWidth, fill,
        'stroke-dasharray': dash || null,
        opacity
      }, parent);
      if (markerEnd) {
        path.dataset.markerEnd = markerEnd;
        path.setAttribute('marker-end', markerEnd);
      }
      return path;
    },

    createNodeCircle(parent, { cx, cy, r = 46, label, sublabel = '', role = 'primary', strokeWidth = 2, opacity = 1 }) {
      const style = ROLES[role] || ROLES.primary;
      const g = svgEl('g', { opacity }, parent);
      const circle = svgEl('circle', {
        cx, cy, r, fill: style.fill, stroke: style.stroke, 'stroke-width': strokeWidth
      }, g);
      const text = this.createText(g, {
        x: cx, y: sublabel ? cy - 8 : cy, text: label, cls: r < 34 ? 'text-l4' : 'text-l3'
      });
      let subEl = null;
      if (sublabel) {
        subEl = this.createText(g, { x: cx, y: cy + 14, text: sublabel, cls: 'text-l4-sm' });
      }
      return { group: g, circle, text, subEl };
    },

    createRectBox(parent, { x, y, w, h, label = '', sublabel = '', role = 'surface', rx = 0, strokeWidth = 2, dash, labelCls, labelFill, subFill, opacity = 1 }) {
      const style = ROLES[role] || ROLES.surface;
      const g = svgEl('g', { opacity }, parent);
      const rect = svgEl('rect', {
        x, y, width: w, height: h, rx, ry: rx,
        fill: style.fill, stroke: style.stroke,
        'stroke-width': strokeWidth,
        'stroke-dasharray': dash || null
      }, g);
      let textEl = null;
      let subEl = null;
      const chosenCls = labelCls || (h < 48 ? 'text-l4' : 'text-l3');
      if (label) {
        textEl = this.createText(g, {
          x: x + w / 2,
          y: sublabel ? y + h / 2 - 11 : y + h / 2,
          text: label, cls: chosenCls, fill: labelFill
        });
      }
      if (sublabel) {
        subEl = this.createText(g, {
          x: x + w / 2,
          y: y + h / 2 + 13,
          text: sublabel, cls: 'text-l4-sm', fill: subFill
        });
      }
      return { group: g, rect, textEl, subEl };
    },

    createPill(parent, opts) {
      return this.createRectBox(parent, { rx: 8, labelCls: 'text-l4', ...opts });
    },

    createFocusBox(parent, { x, y, w, h, rx = 8, color = '#e2a829', strokeWidth = 2.5, opacity = 0 }) {
      return svgEl('path', {
        d: roundedRectPath(x, y, w, h, rx),
        fill: 'none', stroke: color, 'stroke-width': strokeWidth, opacity
      }, parent);
    },

    createMemoryColumn(parent, { x, y, w, title = '', segments = [], opacity = 1 }) {
      const g = svgEl('g', { opacity }, parent);
      let titleEl = null;
      if (title) {
        titleEl = this.createText(g, { x: x + w / 2, y: y - 24, text: title, cls: 'text-l3', size: 19 });
      }
      let curY = y;
      const segRefs = [];
      for (const seg of segments) {
        const h = seg.h ?? seg.height ?? 70;
        const box = this.createRectBox(g, {
          x, y: curY, w, h,
          label: seg.label || '',
          sublabel: seg.sublabel || '',
          role: seg.role || 'surface',
          rx: 0, strokeWidth: seg.strokeWidth || 2,
          labelCls: seg.labelCls || 'text-l4',
          labelFill: seg.labelFill
        });
        segRefs.push({ ...box, x, y: curY, w, h, midY: curY + h / 2 });
        curY += h;
      }
      return { group: g, titleEl, segments: segRefs, bottomY: curY };
    },

    createBrace(parent, { x, y1, y2, label = '', side = 'right', color = '#ffffff', labelY = null, opacity = 1 }) {
      const g = svgEl('g', { opacity }, parent);
      const dir = side === 'right' ? 1 : -1;
      const buildD = (a, b) => {
        const mid = (a + b) / 2;
        const w = 14 * dir;
        return `M ${x} ${a} C ${x + w} ${a}, ${x + w * 0.35} ${mid}, ${x + w} ${mid} ` +
               `C ${x + w * 0.35} ${mid}, ${x + w} ${b}, ${x} ${b}`;
      };
      const path = svgEl('path', { d: buildD(y1, y2), fill: 'none', stroke: color, 'stroke-width': 1.5 }, g);
      const text = label
        ? this.createText(g, {
            x: x + (side === 'right' ? 24 : -24),
            y: labelY !== null ? labelY : (y1 + y2) / 2,
            text: label, cls: 'text-l4-sm', fill: color,
            anchor: side === 'right' ? 'start' : 'end'
          })
        : null;
      return {
        group: g, path, text,
        update(newY1, newY2, newLabelY = null) {
          path.setAttribute('d', buildD(newY1, newY2));
          if (text && labelY === null && newLabelY === null) {
            text.setAttribute('y', String((newY1 + newY2) / 2));
          } else if (text && newLabelY !== null) {
            text.setAttribute('y', String(newLabelY));
          }
        }
      };
    },

    createSwimlane(parent, { x1, x2, y, h, role = 'primary', opacity = 1 }) {
      return svgEl('rect', { x: x1, y, width: x2 - x1, height: h, fill: `url(#swim-${role})`, opacity }, parent);
    },

    createCellArray(parent, { x, y, cellW, cellH, cells, opacity = 1 }) {
      const g = svgEl('g', { opacity }, parent);
      const refs = [];
      cells.forEach((cell, i) => {
        const cx = x + i * cellW;
        const box = this.createRectBox(g, {
          x: cx, y, w: cellW, h: cellH,
          label: cell.text, sublabel: cell.sub || '',
          role: cell.role || 'surface', rx: 0, strokeWidth: 2,
          labelCls: cell.labelCls || 'text-l4-sm',
          subFill: cell.subFill || '#cfcfcf'
        });
        if (cell.index !== undefined) {
          this.createText(g, { x: cx + cellW / 2, y: y - 16, text: String(cell.index), cls: 'text-l4-sm', fill: '#8a8a8a' });
        }
        refs.push({ ...box, x: cx, midX: cx + cellW / 2 });
      });
      return { group: g, cells: refs };
    },

    createUnderBracket(parent, { x1, x2, y, label, color = '#d96b27', opacity = 1 }) {
      const g = svgEl('g', { opacity }, parent);
      const buildD = (a, b) => {
        const mid = (a + b) / 2;
        return `M ${a} ${y} L ${a} ${y + 16} L ${b} ${y + 16} L ${b} ${y} M ${mid} ${y + 16} L ${mid} ${y + 32}`;
      };
      const path = svgEl('path', { d: buildD(x1, x2), fill: 'none', stroke: color, 'stroke-width': 2 }, g);
      const text = this.createText(g, { x: (x1 + x2) / 2, y: y + 52, text: label, cls: 'text-l4', fill: color });
      return {
        group: g, path, text,
        update(a, b, newLabel, newColor) {
          path.setAttribute('d', buildD(a, b));
          text.setAttribute('x', String((a + b) / 2));
          if (newLabel !== undefined) text.textContent = newLabel;
          if (newColor) {
            path.setAttribute('stroke', newColor);
            text.style.fill = newColor;
          }
        }
      };
    },

    createThoughtBubble(parent, { x, y, w = 290, h = 52, text, role = 'primary', tailDir = 'down', textCls = 'text-l4', opacity = 1 }) {
      const style = ROLES[role] || ROLES.primary;
      const g = svgEl('g', { opacity }, parent);
      svgEl('rect', {
        x: x - w / 2, y: y - h / 2, width: w, height: h, rx: 22, ry: 22,
        fill: style.fill, stroke: style.stroke, 'stroke-width': 1.5
      }, g);
      if (tailDir === 'down') {
        svgEl('circle', { cx: x, cy: y + h / 2 + 12, r: 5, fill: style.fill, stroke: style.stroke, 'stroke-width': 1.5 }, g);
        svgEl('circle', { cx: x, cy: y + h / 2 + 24, r: 3, fill: style.fill, stroke: style.stroke, 'stroke-width': 1.5 }, g);
      }
      this.createText(g, { x, y, text, cls: textCls, fill: '#ffffff' });
      return g;
    },

    createVennGlyph(parent, { cx, cy, r = 74, offset = 42, scale = 1, showLabels = true, opacity = 1 }) {
      const g = svgEl('g', { transform: `translate(${cx}, ${cy}) scale(${scale})`, opacity }, parent);
      const x1 = -offset;
      const x2 = offset;
      const h = Math.sqrt(Math.max(0, r * r - offset * offset));
      svgEl('circle', { cx: x1, cy: 0, r, fill: 'rgba(62, 59, 184, 0.55)', stroke: '#d93838', 'stroke-width': 2 }, g);
      svgEl('circle', { cx: x2, cy: 0, r, fill: 'rgba(164, 36, 156, 0.55)', stroke: '#6e8fb8', 'stroke-width': 2 }, g);
      const lensD = `M 0 ${-h} A ${r} ${r} 0 0 1 0 ${h} A ${r} ${r} 0 0 1 0 ${-h} Z`;
      svgEl('path', { d: lensD, fill: '#5d2ea6', stroke: '#ffffff', 'stroke-width': 2 }, g);
      if (showLabels) {
        this.createText(g, { x: x1 - 24, y: 0, text: 'A', cls: 'text-l3' });
        this.createText(g, { x: x2 + 24, y: 0, text: 'B', cls: 'text-l3' });
      }
      return g;
    },

    createMessageGlyph(parent, { cx, cy, span = 108, scale = 1, opacity = 1 }) {
      const g = svgEl('g', { transform: `translate(${cx}, ${cy}) scale(${scale})`, opacity }, parent);
      this.createNodeCircle(g, { cx: -span, cy: 0, r: 44, label: 'A', role: 'primary' });
      this.createNodeCircle(g, { cx: span, cy: 0, r: 44, label: 'B', role: 'secondary' });
      this.createPill(g, { x: -38, y: -30, w: 76, h: 60, label: 'OS', role: 'system', labelCls: 'text-l3' });
      this.createPath(g, { d: `M ${-span + 45} -12 L -41 -12`, stroke: '#e2a829', strokeWidth: 2, markerEnd: 'url(#arrow-gold)' });
      this.createPath(g, { d: `M 39 -12 L ${span - 47} -12`, stroke: '#e2a829', strokeWidth: 2, markerEnd: 'url(#arrow-gold)' });
      this.createPath(g, { d: `M ${span - 45} 12 L 41 12`, stroke: '#6e8fb8', strokeWidth: 2, dash: '5 4', markerEnd: 'url(#arrow-blue)' });
      this.createPath(g, { d: `M -39 12 L ${-span + 47} 12`, stroke: '#6e8fb8', strokeWidth: 2, dash: '5 4', markerEnd: 'url(#arrow-blue)' });
      return g;
    },

    createSequenceDiagram(parent, { actors, x, y, w, h, opacity = 1 }) {
      const g = svgEl('g', { opacity }, parent);
      const span = w / actors.length;
      const xs = actors.map((_, i) => x + span * (i + 0.5));
      actors.forEach((act, i) => {
        this.createRectBox(g, {
          x: xs[i] - 64, y, w: 128, h: 46, label: act.label, role: act.role, rx: 8, labelCls: 'text-l3'
        });
        this.createLine(g, {
          x1: xs[i], y1: y + 46, x2: xs[i], y2: y + h,
          stroke: '#ffffff', strokeWidth: 1.5, dash: '6 6', opacity: 0.65
        });
      });
      return { group: g, xs };
    },

    runCollisionDrift(items, bounds) {
      const initial = items.map((it) => ({ x: it.x, y: it.y, vx: it.vx, vy: it.vy, r: it.r }));
      const apply = () => {
        items.forEach((it) => {
          it.el.setAttribute('transform', `translate(${it.x - it.originX}, ${it.y - it.originY})`);
        });
      };
      apply();
      return {
        reset() {
          items.forEach((it, i) => {
            it.x = initial[i].x; it.y = initial[i].y;
            it.vx = initial[i].vx; it.vy = initial[i].vy;
          });
          apply();
        },
        step(dtMs) {
          const dt = dtMs / 1000;
          for (const it of items) {
            it.x += it.vx * dt; it.y += it.vy * dt;
            if (it.x - it.r < bounds.x1) { it.x = bounds.x1 + it.r; it.vx = Math.abs(it.vx); }
            if (it.x + it.r > bounds.x2) { it.x = bounds.x2 - it.r; it.vx = -Math.abs(it.vx); }
            if (it.y - it.r < bounds.y1) { it.y = bounds.y1 + it.r; it.vy = Math.abs(it.vy); }
            if (it.y + it.r > bounds.y2) { it.y = bounds.y2 - it.r; it.vy = -Math.abs(it.vy); }
          }
          for (let i = 0; i < items.length; i++) {
            for (let j = i + 1; j < items.length; j++) {
              const a = items[i], b = items[j];
              const dx = b.x - a.x, dy = b.y - a.y;
              const dist = Math.hypot(dx, dy) || 0.001;
              const minDist = a.r + b.r + 14;
              if (dist < minDist) {
                const nx = dx / dist, ny = dy / dist;
                const overlap = (minDist - dist) / 2;
                a.x -= nx * overlap; a.y -= ny * overlap;
                b.x += nx * overlap; b.y += ny * overlap;
                const rel = (b.vx - a.vx) * nx + (b.vy - a.vy) * ny;
                if (rel < 0) {
                  a.vx += rel * nx; a.vy += rel * ny;
                  b.vx -= rel * nx; b.vy -= rel * ny;
                }
              }
            }
          }
          apply();
        }
      };
    }
  };

  /* =====================================================================
   * 3. REUSABLE ANIMATION PRIMITIVES (AnimOps)
   * ===================================================================== */
  let clipCounter = 0;
  function attachSvgClipRect(labelEl) {
    const clipDefs = document.getElementById('runtime-clips');
    if (!clipDefs || !labelEl) return null;
    try {
      const box = labelEl.getBBox();
      if (!box || box.width === 0) return null;
      const id = `lbl-clip-${++clipCounter}`;
      const cp = svgEl('clipPath', { id }, clipDefs);
      const rect = svgEl('rect', { x: box.x - 4, y: box.y - 4, width: 0, height: box.height + 8 }, cp);
      labelEl.setAttribute('clip-path', `url(#${id})`);
      return { rect, fullW: box.width + 8 };
    } catch {
      return null;
    }
  }

  const AnimOps = {
    fadeElement(target, from, to, at, duration = 350, easing = EASING.enter) {
      const node = unwrap(target);
      return {
        at, duration, easing,
        onStart: () => node.setAttribute('opacity', String(from)),
        onUpdate: (t) => node.setAttribute('opacity', String(lerp(from, to, t))),
        onComplete: () => node.setAttribute('opacity', String(to))
      };
    },

    crossFadeText(oldTarget, newTarget, at, duration = 350) {
      const oldEl = unwrap(oldTarget);
      const newEl = unwrap(newTarget);
      return {
        at, duration, easing: EASING.enter,
        onUpdate: (t) => {
          oldEl.setAttribute('opacity', String(1 - t));
          newEl.setAttribute('opacity', String(t));
        },
        onComplete: () => {
          oldEl.setAttribute('opacity', '0');
          newEl.setAttribute('opacity', '1');
        }
      };
    },

    drawLine(pathEl, at, duration = 600, opts = {}) {
      let totalLen = 0;
      let clip = null;
      const { labelEl, keepDash, showMarkerAt = 0.85 } = opts;
      const markerEnd = pathEl.dataset.markerEnd || pathEl.getAttribute('marker-end') || null;
      if (markerEnd) pathEl.dataset.markerEnd = markerEnd;

      return {
        at, duration, easing: EASING.enter,
        onStart: () => {
          totalLen = pathEl.getTotalLength();
          pathEl.setAttribute('opacity', '1');
          pathEl.style.strokeDasharray = `${totalLen} ${totalLen}`;
          pathEl.style.strokeDashoffset = `${totalLen}`;
          if (markerEnd) pathEl.removeAttribute('marker-end');
          if (labelEl) {
            labelEl.setAttribute('opacity', '1');
            clip = attachSvgClipRect(labelEl);
            if (clip) clip.rect.setAttribute('width', '0');
          }
        },
        onUpdate: (t) => {
          pathEl.style.strokeDashoffset = `${totalLen * (1 - t)}`;
          if (markerEnd) {
            if (t >= showMarkerAt) pathEl.setAttribute('marker-end', markerEnd);
            else pathEl.removeAttribute('marker-end');
          }
          if (labelEl) {
            if (clip) clip.rect.setAttribute('width', String(clip.fullW * t));
            else labelEl.setAttribute('opacity', String(t));
          }
        },
        onComplete: () => {
          pathEl.style.strokeDashoffset = '0';
          pathEl.style.strokeDasharray = keepDash ? keepDash : 'none';
          if (markerEnd) pathEl.setAttribute('marker-end', markerEnd);
          if (labelEl) {
            if (clip) clip.rect.setAttribute('width', String(clip.fullW));
            labelEl.setAttribute('opacity', '1');
          }
        }
      };
    },

    moveObject(target, from, to, at, duration = 800, easing = EASING.camera) {
      const node = unwrap(target);
      return {
        at, duration, easing,
        onUpdate: (t) => {
          const x = lerp(from.x, to.x, t);
          const y = lerp(from.y, to.y, t);
          const s = lerp(from.scale ?? 1, to.scale ?? 1, t);
          if (from.scale !== undefined || to.scale !== undefined) {
            node.setAttribute('transform', `translate(${x}, ${y}) scale(${s})`);
          } else {
            node.setAttribute('transform', `translate(${x}, ${y})`);
          }
        }
      };
    },

    moveAlongPath(tokenTarget, pathEl, at, duration = 750, opts = {}) {
      const node = unwrap(tokenTarget);
      let totalLen = 0;
      const offsetX = opts.offsetX || 0;
      const offsetY = opts.offsetY || 0;
      return {
        at, duration, easing: EASING.camera,
        onStart: () => {
          totalLen = pathEl.getTotalLength();
          node.setAttribute('opacity', '1');
        },
        onUpdate: (t) => {
          const pt = pathEl.getPointAtLength(t * totalLen);
          node.setAttribute('transform', `translate(${pt.x + offsetX}, ${pt.y + offsetY})`);
        },
        onComplete: () => {
          if (opts.hideOnArrive) node.setAttribute('opacity', '0');
          if (opts.onArrive) opts.onArrive();
        }
      };
    },

    morphRect(rectEl, fromBox, toBox, at, duration = 850, onTick = null) {
      return {
        at, duration, easing: EASING.camera,
        onUpdate: (t) => {
          const box = {
            x: lerp(fromBox.x, toBox.x, t),
            y: lerp(fromBox.y, toBox.y, t),
            w: lerp(fromBox.w, toBox.w, t),
            h: lerp(fromBox.h, toBox.h, t)
          };
          rectEl.setAttribute('x', String(box.x));
          rectEl.setAttribute('y', String(box.y));
          rectEl.setAttribute('width', String(box.w));
          rectEl.setAttribute('height', String(box.h));
          if (onTick) onTick(box, t);
        }
      };
    },

    tween(at, duration, easing, onUpdate, onStart, onComplete) {
      return { at, duration, easing, onStart, onUpdate, onComplete };
    }
  };

  /* =====================================================================
   * 4. 11 WORD-SYNCED SCENES (8-Beat Blueprint + 6-Step Micro-Loop)
   * ===================================================================== */
  const SCENES = [
    /* -------------------------------------------------------------------
     * SCENE 1: BEAT 1 (CONCRETE MYSTERY HOOK) + BEAT 2 (PARADOX THESIS)
     * ------------------------------------------------------------------- */
    {
      id: 's01-hook',
      title: '1. Processes in the Wild',
      postHoldMs: 1800,
      transition: 'fade',
      narrationText: "What you see in a terminal looks like one command, but it's actually three separate programs running side by side. First, cat reads the log file. Then those pipe bars forward raw bytes into grep, which filters errors and streams the matching lines into wc. How do three isolated programs cooperate like this? Today we'll explore inter-process communication.",
      setup({ layers }) {
        // Opening title & terminal card start visible so Frame 0 looks crisp before pressing Play
        const title = DiagramKit.createText(layers.ui, {
          x: 640, y: 66, text: 'INTER-PROCESS COMMUNICATION', cls: 'text-l1', size: 46, opacity: 1
        });

        const card = svgEl('g', { opacity: 1 }, layers.main);
        svgEl('rect', {
          x: 210, y: 158, width: 860, height: 148, rx: 14, ry: 14,
          fill: '#1d1d1d', stroke: '#ffffff', 'stroke-width': 2
        }, card);
        DiagramKit.createText(card, {
          x: 255, y: 196, text: 'terminal — bash pipeline', cls: 'text-l4-sm', fill: '#8a8a8a', anchor: 'start'
        });
        const cmdText = DiagramKit.createText(card, {
          x: 255, y: 248,
          text: '$ cat server.log \u00A0|\u00A0 grep "ERROR" \u00A0|\u00A0 wc -l',
          cls: 'text-code', size: 26, anchor: 'start'
        });

        const getPipeBox = (charIndex, fallbackX) => {
          try {
            const ext = cmdText.getExtentOfChar(charIndex);
            if (ext && ext.width > 0) {
              return { x: ext.x - 10, y: ext.y - 4, w: ext.width + 20, h: ext.height + 8 };
            }
          } catch { /* fallback below */ }
          return { x: fallbackX, y: 222, w: 38, h: 52 };
        };
        const pipeIdx1 = cmdText.textContent.indexOf('|');
        const pipeIdx2 = cmdText.textContent.indexOf('|', pipeIdx1 + 1);
        const pipeFocus1 = DiagramKit.createFocusBox(layers.fx, { ...getPipeBox(pipeIdx1, 523), color: '#e2a829' });
        const pipeFocus2 = DiagramKit.createFocusBox(layers.fx, { ...getPipeBox(pipeIdx2, 794), color: '#e2a829' });

        const p1 = DiagramKit.createNodeCircle(layers.main, { cx: 340, cy: 455, r: 52, label: 'cat', sublabel: 'PID 101', role: 'primary', opacity: 0 });
        const p2 = DiagramKit.createNodeCircle(layers.main, { cx: 640, cy: 455, r: 52, label: 'grep', sublabel: 'PID 102', role: 'secondary', opacity: 0 });
        const p3 = DiagramKit.createNodeCircle(layers.main, { cx: 940, cy: 455, r: 52, label: 'wc', sublabel: 'PID 103', role: 'tertiary', opacity: 0 });

        const a1 = DiagramKit.createPath(layers.fx, { d: 'M 396 455 L 582 455', stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const l1 = DiagramKit.createText(layers.fx, { x: 490, y: 432, text: 'log bytes', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });
        const a2 = DiagramKit.createPath(layers.fx, { d: 'M 696 455 L 882 455', stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const l2 = DiagramKit.createText(layers.fx, { x: 790, y: 432, text: 'error lines', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });

        const tok = DiagramKit.createPill(layers.fx, { x: -22, y: -12, w: 44, h: 24, label: 'msg', role: 'system', labelCls: 'text-l4-sm', opacity: 0 });
        const question = DiagramKit.createText(layers.ui, {
          x: 640, y: 590, text: 'How do three isolated programs cooperate safely?',
          cls: 'text-l4', fill: '#f5a623', size: 20, opacity: 0
        });

        return {
          cues: [
            onWord('three',        AnimOps.fadeElement(p1, 0, 1, 0, 350)),
            onWord('three',        AnimOps.fadeElement(p2, 0, 1, 0, 350), { offsetMs: 140 }),
            onWord('three',        AnimOps.fadeElement(p3, 0, 1, 0, 350), { offsetMs: 280 }),
            onWord('cat',          AnimOps.fadeElement(title, 1, 1, 0, 1)),
            onWord('pipe',         AnimOps.drawLine(pipeFocus1, 0, 450)),
            onWord('pipe',         AnimOps.drawLine(pipeFocus2, 0, 450), { offsetMs: 200 }),
            onWord('forward',      AnimOps.drawLine(a1, 0, 550, { labelEl: l1 })),
            onWord('forward',      AnimOps.moveAlongPath(tok, a1, 0, 700, { hideOnArrive: true }), { offsetMs: 380 }),
            onWord('streams',      AnimOps.drawLine(a2, 0, 550, { labelEl: l2 })),
            onWord('streams',      AnimOps.moveAlongPath(tok, a2, 0, 700, { hideOnArrive: true }), { offsetMs: 380 }),
            onWord('isolated',     AnimOps.fadeElement(question, 0, 1, 0, 400)),
            onWord('interprocess', AnimOps.fadeElement(title, 0.7, 1, 0, 350))
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 2: BEAT 3 — CONTEXT RE-DEFINITION + ELASTIC DRIFT SANDBOX
     * ------------------------------------------------------------------- */
    {
      id: 's02-isolation',
      title: '2. Inside a Process & Isolation',
      postHoldMs: 1900,
      transition: 'fade',
      narrationText: "First, let's fix a common assumption. A process is more than just executable code loaded into memory. It also owns a heap, a stack, and saved CPU register state. Thus, a process is not just a program. It's the entire isolated context around it. One crashing process cannot accidentally touch or corrupt another.",
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, {
          x: 640, y: 60, text: 'Inside a Process: Private Isolated Space', cls: 'text-l2', opacity: 0
        });

        const assembly = svgEl('g', { opacity: 1 }, layers.main);
        const enclosure = svgEl('rect', {
          x: 500, y: 205, width: 280, height: 112, rx: 18, ry: 18,
          fill: 'rgba(185, 28, 28, 0.08)', stroke: '#d93838', 'stroke-width': 2, opacity: 0
        }, assembly);
        const procLbl = DiagramKit.createText(assembly, {
          x: 640, y: 184, text: 'Process A Boundary', cls: 'text-l4', fill: '#d93838', opacity: 0
        });

        const segText = DiagramKit.createRectBox(assembly, { x: 535, y: 228, w: 210, h: 66, label: 'TEXT / DATA', role: 'orange', opacity: 0 });
        const segHeap = DiagramKit.createRectBox(assembly, { x: 535, y: 294, w: 210, h: 74, label: 'HEAP', role: 'primary', opacity: 0 });
        const segFree = DiagramKit.createRectBox(assembly, { x: 535, y: 368, w: 210, h: 70, label: 'FREE', role: 'free', opacity: 0 });
        const segStack = DiagramKit.createRectBox(assembly, { x: 535, y: 438, w: 210, h: 68, label: 'STACK', role: 'primary', opacity: 0 });
        const cpuBox = DiagramKit.createPill(assembly, { x: 535, y: 528, w: 210, h: 52, label: 'CPU State (PC, Regs)', role: 'system', opacity: 0 });

        const brace = DiagramKit.createBrace(layers.fx, {
          x: 798, y1: 228, y2: 294, label: 'Private Address Space', color: '#ffffff', opacity: 0
        });

        const sandbox = svgEl('g', { opacity: 0 }, layers.main);
        svgEl('rect', {
          x: 240, y: 165, width: 800, height: 430, rx: 16, ry: 16,
          fill: 'none', stroke: '#555555', 'stroke-width': 1.5, 'stroke-dasharray': '8 8'
        }, sandbox);
        DiagramKit.createText(sandbox, {
          x: 640, y: 140, text: 'OS schedules isolated processes — zero accidental overlap', cls: 'text-l4', fill: '#8a8a8a'
        });

        const nA = DiagramKit.createNodeCircle(sandbox, { cx: 430, cy: 360, r: 58, label: 'A', sublabel: 'Isolated', role: 'primary' });
        const nB = DiagramKit.createNodeCircle(sandbox, { cx: 650, cy: 310, r: 58, label: 'B', sublabel: 'Isolated', role: 'secondary' });
        const nC = DiagramKit.createNodeCircle(sandbox, { cx: 830, cy: 430, r: 58, label: 'C', sublabel: 'Isolated', role: 'tertiary' });

        const drift = DiagramKit.runCollisionDrift([
          { el: nA.group, originX: 430, originY: 360, x: 430, y: 360, vx: 38, vy: -26, r: 58 },
          { el: nB.group, originX: 650, originY: 310, x: 650, y: 310, vx: -32, vy: 34, r: 58 },
          { el: nC.group, originX: 830, originY: 430, x: 830, y: 430, vx: -28, vy: -30, r: 58 }
        ], { x1: 256, y1: 182, x2: 1024, y2: 578 });

        let driftActive = false;

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            onWord('executable', AnimOps.fadeElement(enclosure, 0, 1, 0, 350)),
            onWord('executable', AnimOps.fadeElement(procLbl, 0, 1, 0, 350)),
            onWord('executable', AnimOps.fadeElement(segText, 0, 1, 0, 350)),
            onWord('executable', AnimOps.fadeElement(brace, 0, 1, 0, 350), { offsetMs: 180 }),

            onWord('heap', AnimOps.fadeElement(segHeap, 0, 1, 0, 350)),
            onWord('heap', AnimOps.morphRect(enclosure, { x: 500, y: 205, w: 280, h: 112 }, { x: 500, y: 205, w: 280, h: 188 }, 0, 600,
              (_, t) => brace.update(228, lerp(294, 368, t)))),

            onWord('stack', AnimOps.fadeElement(segFree, 0, 1, 0, 300)),
            onWord('stack', AnimOps.fadeElement(segStack, 0, 1, 0, 350), { offsetMs: 120 }),
            onWord('stack', AnimOps.morphRect(enclosure, { x: 500, y: 205, w: 280, h: 188 }, { x: 500, y: 205, w: 280, h: 326 }, 0, 650,
              (_, t) => brace.update(228, lerp(368, 506, t)))),

            onWord('register', AnimOps.fadeElement(cpuBox, 0, 1, 0, 350)),
            onWord('register', AnimOps.morphRect(enclosure, { x: 500, y: 205, w: 280, h: 326 }, { x: 500, y: 205, w: 280, h: 398 }, 0, 550)),

            onWord('isolated', AnimOps.fadeElement(assembly, 1, 0, 0, 350)),
            onWord('isolated', AnimOps.fadeElement(brace, 1, 0, 0, 300)),
            onWord('isolated', AnimOps.fadeElement(sandbox, 0, 1, 0, 420), { offsetMs: 280 }),
            onWord('isolated', AnimOps.tween(0, 1, EASING.linear, () => {}, () => { drift.reset(); driftActive = true; }), { offsetMs: 280 })
          ],
          onFrame(dt) {
            if (driftActive) drift.step(dt);
          }
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 3: BEAT 4 — DEDUCTIVE PROBLEM DERIVATION (50/50 COLLAPSE)
     * ------------------------------------------------------------------- */
    {
      id: 's03-taxonomy',
      title: '3. Independent vs. Cooperating',
      postHoldMs: 1800,
      transition: 'fade',
      narrationText: 'This isolation, however, introduces a significant drawback. Operating systems classify running processes as either independent or cooperating. Independent processes never affect one another. Cooperating processes share data for three huge payoffs: information sharing, modularity, and computation speedup. Notice that in all three cases, they hit the exact same wall. They need IPC.',
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 62, text: 'PROCESS TAXONOMY', cls: 'text-l1', opacity: 0 });
        const divider = DiagramKit.createLine(layers.bg, { x1: 640, y1: 128, x2: 640, y2: 635, cls: 'divider-dashed', opacity: 0 });

        const leftGrp = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(leftGrp, { x: 340, y: 165, text: 'Independent', cls: 'text-l2', fill: '#8dc63f' });
        DiagramKit.createNodeCircle(leftGrp, { cx: 245, cy: 315, r: 46, label: 'P1', role: 'primary' });
        DiagramKit.createNodeCircle(leftGrp, { cx: 435, cy: 315, r: 46, label: 'P2', role: 'secondary' });
        DiagramKit.createLine(leftGrp, { x1: 340, y1: 265, x2: 340, y2: 365, stroke: '#555555', strokeWidth: 2, dash: '6 5' });
        DiagramKit.createText(leftGrp, { x: 340, y: 428, text: 'Cannot affect other processes', cls: 'text-l4' });
        DiagramKit.createText(leftGrp, { x: 340, y: 460, text: 'No shared data or signals', cls: 'text-l4-sm', fill: '#8a8a8a' });

        const rightGrp = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(rightGrp, { x: 940, y: 165, text: 'Cooperating', cls: 'text-l2', fill: '#8dc63f' });
        DiagramKit.createNodeCircle(rightGrp, { cx: 840, cy: 315, r: 46, label: 'A', role: 'primary' });
        DiagramKit.createNodeCircle(rightGrp, { cx: 1040, cy: 315, r: 46, label: 'B', role: 'secondary' });
        DiagramKit.createPath(rightGrp, { d: 'M 888 303 L 990 303', stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)' });
        DiagramKit.createPath(rightGrp, { d: 'M 992 327 L 890 327', stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)' });
        const rightSub1 = DiagramKit.createText(rightGrp, { x: 940, y: 428, text: 'Share data & coordinate work', cls: 'text-l4' });
        const rightSub2 = DiagramKit.createText(rightGrp, { x: 940, y: 460, text: 'Requires an IPC mechanism', cls: 'text-l4-sm', fill: '#f5a623' });

        const goal1 = DiagramKit.createPill(layers.main, { x: 250, y: 410, w: 320, h: 52, label: 'Information Sharing', role: 'surface', opacity: 0 });
        const goal2 = DiagramKit.createPill(layers.main, { x: 250, y: 478, w: 320, h: 52, label: 'Modularity (microservices / tabs)', role: 'surface', opacity: 0 });
        const goal3 = DiagramKit.createPill(layers.main, { x: 250, y: 546, w: 320, h: 52, label: 'Computation Speedup (parallel)', role: 'surface', opacity: 0 });
        const goalFocus = DiagramKit.createFocusBox(layers.fx, { x: 234, y: 396, w: 352, h: 216, color: '#e2a829' });
        const causalArrow = DiagramKit.createPath(layers.fx, { d: 'M 588 504 L 728 504', stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const needIpc = DiagramKit.createRectBox(layers.main, {
          x: 734, y: 462, w: 280, h: 84, label: 'NEED IPC', sublabel: 'Controlled exchange', role: 'system', rx: 10, opacity: 0
        });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            { at: 200, ...AnimOps.fadeElement(divider, 0, 1, 0, 350) },
            onWord('independent', AnimOps.fadeElement(leftGrp, 0, 1, 0, 400)),
            onWord('cooperating', AnimOps.fadeElement(rightGrp, 0, 1, 0, 400)),
            onWord('three',       AnimOps.fadeElement(leftGrp, 1, 0, 0, 350)),
            onWord('three',       AnimOps.fadeElement(divider, 1, 0, 0, 350)),
            onWord('three',       AnimOps.fadeElement(rightSub1, 1, 0, 0, 280)),
            onWord('three',       AnimOps.fadeElement(rightSub2, 1, 0, 0, 280)),
            onWord('three',       AnimOps.moveObject(rightGrp, { x: 0, y: 0 }, { x: -300, y: -30 }, 0, 750, EASING.camera)),
            onWord('sharing',     AnimOps.fadeElement(goal1, 0, 1, 0, 320)),
            onWord('modularity',  AnimOps.fadeElement(goal2, 0, 1, 0, 320)),
            onWord('speedup',     AnimOps.fadeElement(goal3, 0, 1, 0, 320)),
            onWord('wall',        AnimOps.drawLine(goalFocus, 0, 500)),
            onWord('ipc',         AnimOps.drawLine(causalArrow, 0, 480)),
            onWord('ipc',         AnimOps.fadeElement(needIpc, 0, 1, 0, 350), { offsetMs: 180 })
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 4: BASELINE RULE + DRAMATIC FAILURE (SWIMLANE ARCHITECTURE)
     * ------------------------------------------------------------------- */
    {
      id: 's04-naive-fail',
      title: '4. Failure-First: Unauthorized Read',
      postHoldMs: 1800,
      transition: 'fade',
      narrationText: "Wait. Why can't process A simply read a pointer inside process B's memory? Remember the baseline rule: the operating system and MMU guard every memory access. If process A attempts that shortcut directly, the OS immediately interrupts and terminates process A with a segmentation fault. So cooperation requires an official, OS-approved channel.",
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 58, text: 'Why Process A Cannot Just Read Process B', cls: 'text-l2', opacity: 0 });
        const swimA = DiagramKit.createSwimlane(layers.bg, { x1: 135, x2: 750, y: 175, h: 130, role: 'primary', opacity: 0 });
        const swimB = DiagramKit.createSwimlane(layers.bg, { x1: 135, x2: 750, y: 405, h: 130, role: 'secondary', opacity: 0 });

        const procA = DiagramKit.createNodeCircle(layers.main, { cx: 135, cy: 240, r: 48, label: 'A', role: 'primary', opacity: 0 });
        const procB = DiagramKit.createNodeCircle(layers.main, { cx: 135, cy: 470, r: 48, label: 'B', role: 'secondary', opacity: 0 });
        const osBarrier = DiagramKit.createRectBox(layers.main, { x: 425, y: 155, w: 96, h: 405, label: 'OS', sublabel: 'MMU', role: 'orange', rx: 8, opacity: 0 });

        const ram = DiagramKit.createMemoryColumn(layers.main, {
          x: 750, y: 175, w: 220, title: 'Physical RAM',
          segments: [
            { label: 'A Private RAM', h: 130, role: 'blendA' },
            { label: 'OS Kernel', h: 100, role: 'orange' },
            { label: 'B Private RAM', h: 130, role: 'blendB' }
          ], opacity: 0
        });

        const bA = DiagramKit.createBrace(layers.fx, { x: 984, y1: 175, y2: 305, label: 'Allowed for A', color: '#8dc63f', opacity: 0 });
        const bK = DiagramKit.createBrace(layers.fx, { x: 984, y1: 305, y2: 405, label: 'Kernel only', color: '#d96b27', opacity: 0 });
        const bB = DiagramKit.createBrace(layers.fx, { x: 984, y1: 405, y2: 535, label: 'Blocked for A!', color: '#d93838', opacity: 0 });

        const badPath = DiagramKit.createPath(layers.fx, { d: 'M 183 255 L 420 432', stroke: '#d93838', strokeWidth: 2.5, markerEnd: 'url(#arrow-red)', opacity: 0 });
        const badLabel = DiagramKit.createText(layers.fx, { x: 325, y: 262, text: '*(0x7000) read B', cls: 'text-l4-sm', fill: '#d93838', opacity: 0 });

        const xMark = svgEl('g', { opacity: 0 }, layers.fx);
        DiagramKit.createLine(xMark, { x1: 408, y1: 416, x2: 444, y2: 452, stroke: '#d93838', strokeWidth: 3.5 });
        DiagramKit.createLine(xMark, { x1: 444, y1: 416, x2: 408, y2: 452, stroke: '#d93838', strokeWidth: 3.5 });

        const barrierFocus = DiagramKit.createFocusBox(layers.fx, { x: 416, y: 146, w: 114, h: 423, color: '#d93838' });
        const faultBubble = DiagramKit.createThoughtBubble(layers.fx, {
          x: 640, y: 618, w: 560, h: 48, text: 'PROTECTION FAULT (SIGSEGV) — Process A Killed!', role: 'primary', tailDir: 'none', opacity: 0
        });
        const solutionNote = DiagramKit.createText(layers.ui, {
          x: 640, y: 620, text: 'Solution: ask the OS to create a sanctioned IPC channel.', cls: 'text-l4', fill: '#8dc63f', opacity: 0
        });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            onWord('pointer',    AnimOps.fadeElement(swimA, 0, 1, 0, 350)),
            onWord('pointer',    AnimOps.fadeElement(swimB, 0, 1, 0, 350)),
            onWord('pointer',    AnimOps.fadeElement(procA, 0, 1, 0, 350)),
            onWord('pointer',    AnimOps.fadeElement(procB, 0, 1, 0, 350)),
            onWord('pointer',    AnimOps.fadeElement(ram.group, 0, 1, 0, 400)),
            onWord('guard',      AnimOps.fadeElement(osBarrier, 0, 1, 0, 350)),
            onWord('guard',      AnimOps.fadeElement(bA, 0, 1, 0, 280)),
            onWord('guard',      AnimOps.fadeElement(bK, 0, 1, 0, 280), { offsetMs: 140 }),
            onWord('guard',      AnimOps.fadeElement(bB, 0, 1, 0, 280), { offsetMs: 280 }),
            onWord('shortcut',   AnimOps.drawLine(badPath, 0, 550, { labelEl: badLabel })),
            onWord('interrupts', AnimOps.drawLine(barrierFocus, 0, 450)),
            onWord('interrupts', AnimOps.fadeElement(xMark, 0, 1, 0, 250), { offsetMs: 240 }),
            onWord('terminates', AnimOps.fadeElement(faultBubble, 0, 1, 0, 350)),
            onWord('terminates', AnimOps.fadeElement(procA, 1, 0.28, 0, 350)),
            onWord('osapproved', AnimOps.fadeElement(faultBubble, 1, 0, 0, 300)),
            onWord('osapproved', AnimOps.fadeElement(solutionNote, 0, 1, 0, 350), { offsetMs: 220 })
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 5: BEAT 5 — EXPLICIT TWO-PILLAR ROADMAP (ICONIC ANCHORS)
     * ------------------------------------------------------------------- */
    {
      id: 's05-two-models',
      title: '5. The Two Core IPC Models',
      postHoldMs: 1800,
      transition: 'fade',
      narrationText: 'There are two fundamental models of inter-process communication: shared memory and message passing. Shared memory maps one common slice of physical RAM into both processes. Message passing keeps memory strictly separate and routes explicit packets through the kernel. Keep both icons in mind.',
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 62, text: 'TWO IPC MODELS', cls: 'text-l1', opacity: 0 });
        const divider = DiagramKit.createLine(layers.bg, { x1: 640, y1: 126, x2: 640, y2: 635, cls: 'divider-dashed', opacity: 0 });

        const left = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(left, { x: 340, y: 162, text: 'Shared Memory', cls: 'text-l2', fill: '#ffffff' });
        DiagramKit.createVennGlyph(left, { cx: 340, cy: 325, r: 78, offset: 45, scale: 1 });
        DiagramKit.createText(left, { x: 340, y: 462, text: '• Overlap a common RAM region', cls: 'text-l4' });
        DiagramKit.createText(left, { x: 340, y: 498, text: '• Read/write directly after setup', cls: 'text-l4', fill: '#8dc63f' });
        DiagramKit.createText(left, { x: 340, y: 534, text: '• Fastest for large local data', cls: 'text-l4-sm', fill: '#8a8a8a' });

        const right = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(right, { x: 940, y: 162, text: 'Message Passing', cls: 'text-l2', fill: '#ffffff' });
        DiagramKit.createMessageGlyph(right, { cx: 940, cy: 325, span: 118, scale: 1 });
        DiagramKit.createText(right, { x: 940, y: 462, text: '• Keep memory completely separate', cls: 'text-l4' });
        DiagramKit.createText(right, { x: 940, y: 498, text: '• Exchange via send() / receive()', cls: 'text-l4', fill: '#f5a623' });
        DiagramKit.createText(right, { x: 940, y: 534, text: '• Safer & works across networks', cls: 'text-l4-sm', fill: '#8a8a8a' });

        const footerNote = DiagramKit.createText(layers.ui, {
          x: 640, y: 618, text: 'Remember these two icons—we will inspect each one inside real memory next.',
          cls: 'text-l4-sm', fill: '#8a8a8a', opacity: 0
        });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            { at: 200, ...AnimOps.fadeElement(divider, 0, 1, 0, 350) },
            onWord('shared',  AnimOps.fadeElement(left, 0, 1, 0, 450)),
            onWord('message', AnimOps.fadeElement(right, 0, 1, 0, 450)),
            onWord('icons',   AnimOps.fadeElement(footerNote, 0, 1, 0, 400))
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 6: BEAT 6A — SHARED MEMORY DUAL-VIEW (CAMERA REFRAME)
     * ------------------------------------------------------------------- */
    {
      id: 's06-shared-mem',
      title: '6. Shared Memory: Dual-View Setup',
      postHoldMs: 2000,
      transition: 'fade',
      narrationText: "Let's start with shared memory. As the name suggests, processes share one physical region. Slide the logical view left to see physical RAM. First, process A asks the kernel to create and map a frame. Next, process B attaches to that exact same frame. Here's the important detail. Once mapped, the kernel steps out completely. Direct reads and writes bypass the OS.",
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 58, text: 'Model 1: Shared Memory (Dual View)', cls: 'text-l2', opacity: 0 });
        const divider = DiagramKit.createLine(layers.bg, { x1: 486, y1: 112, x2: 486, y2: 660, cls: 'divider-dashed', opacity: 0 });

        const logical = svgEl('g', { transform: 'translate(375, 45) scale(1)' }, layers.main);
        DiagramKit.createText(logical, { x: 240, y: 120, text: 'Logical View', cls: 'text-l3', fill: '#cfcfcf' });

        const logA = DiagramKit.createNodeCircle(logical, { cx: 145, cy: 270, r: 58, label: 'A', role: 'primary', opacity: 0 });
        const logB = DiagramKit.createNodeCircle(logical, { cx: 335, cy: 270, r: 58, label: 'B', role: 'secondary', opacity: 0 });
        const sharedLens = svgEl('path', {
          d: 'M 240 221 A 58 58 0 0 1 240 319 A 58 58 0 0 1 240 221 Z',
          fill: '#5d2ea6', stroke: '#ffffff', 'stroke-width': 2, opacity: 0
        }, logical);
        const logOS = DiagramKit.createPill(logical, { x: 170, y: 445, w: 140, h: 58, label: 'OS Kernel', role: 'system', opacity: 0 });
        const callA = DiagramKit.createPath(logical, { d: 'M 145 330 L 205 442', stroke: '#e2a829', strokeWidth: 2.2, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const callALbl = DiagramKit.createText(logical, { x: 108, y: 392, text: 'shm_open()', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });
        const callB = DiagramKit.createPath(logical, { d: 'M 335 330 L 275 442', stroke: '#e2a829', strokeWidth: 2.2, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const callBLbl = DiagramKit.createText(logical, { x: 372, y: 392, text: 'mmap()', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });

        // Clean callout above lens with downward pointer arrow (no overlap with A or B!)
        const directTok = svgEl('g', { opacity: 0 }, logical);
        DiagramKit.createPill(directTok, { x: 196, y: 158, w: 88, h: 32, label: 'x = 42', role: 'tertiary', labelCls: 'text-l4-sm' });
        DiagramKit.createPath(directTok, { d: 'M 240 190 L 240 232', stroke: '#8dc63f', strokeWidth: 2, markerEnd: 'url(#arrow-green)' });
        const bypassLbl = DiagramKit.createText(logical, { x: 240, y: 552, text: 'Direct R/W — OS idle!', cls: 'text-l4', fill: '#8dc63f', opacity: 0 });

        const rightLbl = DiagramKit.createText(layers.main, { x: 730, y: 140, text: 'Physical RAM', cls: 'text-l3', opacity: 0 });
        const segA = DiagramKit.createRectBox(layers.main, { x: 615, y: 175, w: 230, h: 125, label: 'A Private RAM', role: 'blendA', opacity: 0 });
        const segFree = DiagramKit.createRectBox(layers.main, { x: 615, y: 300, w: 230, h: 130, label: 'Unmapped Frame', role: 'free', opacity: 0 });
        const segShared = DiagramKit.createRectBox(layers.main, {
          x: 615, y: 300, w: 230, h: 130, label: 'SHARED REGION', sublabel: 'x = 42', role: 'overlap', strokeWidth: 2.5, opacity: 0
        });
        const segB = DiagramKit.createRectBox(layers.main, { x: 615, y: 430, w: 230, h: 125, label: 'B Private RAM', role: 'blendB', opacity: 0 });

        const braceA = DiagramKit.createBrace(layers.fx, { x: 862, y1: 178, y2: 296, label: 'A maps', labelY: 232, color: '#d93838', opacity: 0 });
        const braceB = DiagramKit.createBrace(layers.fx, { x: 904, y1: 434, y2: 552, label: 'B maps', labelY: 495, color: '#6e8fb8', opacity: 0 });
        const overlapNote = DiagramKit.createText(layers.fx, { x: 938, y: 365, text: 'Same physical frame!', cls: 'text-l4-sm', fill: '#f5a623', anchor: 'start', opacity: 0 });
        const footerNote = DiagramKit.createText(layers.ui, {
          x: 855, y: 618, text: 'Syscall cost paid ONCE at setup — then raw memory speed.', cls: 'text-l4', fill: '#8dc63f', opacity: 0
        });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            { at: 200, ...AnimOps.fadeElement(logA, 0, 1, 0, 350) },
            { at: 400, ...AnimOps.fadeElement(logB, 0, 1, 0, 350) },
            { at: 600, ...AnimOps.fadeElement(logOS, 0, 1, 0, 350) },

            onWord('slide',    AnimOps.moveObject(logical, { x: 375, y: 45, scale: 1 }, { x: 48, y: 55, scale: 0.88 }, 0, 850, EASING.camera)),
            onWord('slide',    AnimOps.fadeElement(divider, 0, 1, 0, 400), { offsetMs: 250 }),
            onWord('slide',    AnimOps.fadeElement(rightLbl, 0, 1, 0, 350), { offsetMs: 420 }),
            onWord('slide',    AnimOps.fadeElement(segA, 0, 1, 0, 350), { offsetMs: 520 }),
            onWord('slide',    AnimOps.fadeElement(segFree, 0, 1, 0, 350), { offsetMs: 640 }),
            onWord('slide',    AnimOps.fadeElement(segB, 0, 1, 0, 350), { offsetMs: 760 }),
            onWord('slide',    AnimOps.fadeElement(braceA, 0, 1, 0, 300), { offsetMs: 900 }),
            onWord('slide',    AnimOps.fadeElement(braceB, 0, 1, 0, 300), { offsetMs: 1000 }),

            onWord('create',   AnimOps.drawLine(callA, 0, 500, { labelEl: callALbl })),
            onWord('create',   AnimOps.crossFadeText(segFree, segShared, 0, 420), { offsetMs: 360 }),
            onWord('create',   AnimOps.tween(0, 680, EASING.camera, (t) => braceA.update(178, lerp(296, 426, t))), { offsetMs: 360 }),
            onWord('create',   AnimOps.moveObject(logA, { x: 0, y: 0 }, { x: 64, y: 0 }, 0, 680, EASING.camera), { offsetMs: 360 }),
            onWord('create',   AnimOps.moveObject(logA.text, { x: 0, y: 0 }, { x: -24, y: 0 }, 0, 680, EASING.camera), { offsetMs: 360 }),

            onWord('attaches', AnimOps.drawLine(callB, 0, 500, { labelEl: callBLbl })),
            onWord('attaches', AnimOps.tween(0, 680, EASING.camera, (t) => braceB.update(lerp(434, 304, t), 552)), { offsetMs: 360 }),
            onWord('attaches', AnimOps.moveObject(logB, { x: 0, y: 0 }, { x: -64, y: 0 }, 0, 680, EASING.camera), { offsetMs: 360 }),
            onWord('attaches', AnimOps.moveObject(logB.text, { x: 0, y: 0 }, { x: 24, y: 0 }, 0, 680, EASING.camera), { offsetMs: 360 }),
            onWord('attaches', AnimOps.fadeElement(sharedLens, 0, 1, 0, 350), { offsetMs: 820 }),
            onWord('attaches', AnimOps.fadeElement(overlapNote, 0, 1, 0, 350), { offsetMs: 920 }),

            onWord('detail',   AnimOps.fadeElement(logOS, 1, 0.3, 0, 400)),
            onWord('detail',   AnimOps.fadeElement(callA, 1, 0.25, 0, 400)),
            onWord('detail',   AnimOps.fadeElement(callB, 1, 0.25, 0, 400)),
            onWord('bypass',   AnimOps.fadeElement(directTok, 0, 1, 0, 350)),
            onWord('bypass',   AnimOps.fadeElement(bypassLbl, 0, 1, 0, 350)),
            onWord('bypass',   AnimOps.fadeElement(footerNote, 0, 1, 0, 400))
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 7: BEAT 6A — HIDDEN CATCH + BIT-LEVEL COUNTEREXAMPLE
     * ------------------------------------------------------------------- */
    {
      id: 's07-shm-pitfall',
      title: '7. Shared Memory Pitfall: Raw Bytes',
      postHoldMs: 2200,
      transition: 'fade',
      narrationText: 'Wait—once the OS grants that region, it no longer manages what the processes put inside it. Flatten that vertical block into raw bytes. Shared memory has zero built-in types. Suppose process A writes the letters A and B. If process B reads those exact four bytes as a little-endian integer, it sees sixteen thousand nine hundred sixty-one instead. Concurrent writes also race, so you need agreed formats and locks.',
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 58, text: 'The Catch: Shared Memory Is Just Raw Bytes', cls: 'text-l2', opacity: 0 });
        const neighA = DiagramKit.createRectBox(layers.main, { x: 540, y: 155, w: 200, h: 105, label: 'A Private', role: 'blendA', opacity: 1 });
        const neighB = DiagramKit.createRectBox(layers.main, { x: 540, y: 405, w: 200, h: 105, label: 'B Private', role: 'blendB', opacity: 1 });
        const morphBox = svgEl('rect', {
          x: 540, y: 260, width: 200, height: 145, rx: 0, ry: 0,
          fill: '#5d2ea6', stroke: '#ffffff', 'stroke-width': 2
        }, layers.main);
        const morphLbl = DiagramKit.createText(layers.main, { x: 640, y: 332, text: 'SHARED RAM', cls: 'text-l3' });

        const bytes = [
          { text: '01000001', sub: "0x41 ('A')", index: '+0', role: 'overlap' },
          { text: '01000010', sub: "0x42 ('B')", index: '+1', role: 'overlap' },
          { text: '00000000', sub: '0x00',       index: '+2', role: 'overlap' },
          { text: '00000000', sub: '0x00',       index: '+3', role: 'overlap' },
          { text: '01000011', sub: "0x43 ('C')", index: '+4', role: 'surface' },
          { text: '01000100', sub: "0x44 ('D')", index: '+5', role: 'surface' },
          { text: '00000000', sub: '0x00',       index: '+6', role: 'surface' },
          { text: '00000000', sub: '0x00',       index: '+7', role: 'surface' }
        ];
        const strip = DiagramKit.createCellArray(layers.main, { x: 240, y: 315, cellW: 100, cellH: 88, cells: bytes, opacity: 0 });
        const thoughtA = DiagramKit.createThoughtBubble(layers.fx, { x: 410, y: 205, w: 300, h: 52, text: 'A writes: char[] = "AB"', role: 'primary', opacity: 0 });
        const thoughtB = DiagramKit.createThoughtBubble(layers.fx, { x: 870, y: 205, w: 300, h: 52, text: 'B reads: uint32 = 16961!', role: 'secondary', opacity: 0 });
        const bracket = DiagramKit.createUnderBracket(layers.fx, { x1: 244, x2: 336, y: 412, label: "1 byte → char 'A' (65)", color: '#d96b27', opacity: 0 });

        const racePill = DiagramKit.createRectBox(layers.main, {
          x: 240, y: 528, w: 380, h: 66, label: 'No Lock → Race Condition',
          sublabel: 'Torn reads on concurrent writes', role: 'primary', rx: 8, opacity: 0
        });
        const lockPill = DiagramKit.createRectBox(layers.main, {
          x: 660, y: 528, w: 380, h: 66, label: 'Fix: Mutex + Shared Format',
          sublabel: 'Semaphore / atomic guards access', role: 'tertiary', rx: 8, opacity: 0
        });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            onWord('flatten', AnimOps.fadeElement(neighA, 1, 0, 0, 320)),
            onWord('flatten', AnimOps.fadeElement(neighB, 1, 0, 0, 320)),
            onWord('flatten', AnimOps.fadeElement(morphLbl, 1, 0, 0, 220)),
            onWord('flatten', AnimOps.morphRect(morphBox, { x: 540, y: 260, w: 200, h: 145 }, { x: 240, y: 315, w: 800, h: 88 }, 0, 800), { offsetMs: 120 }),
            onWord('raw',     AnimOps.fadeElement(strip.group, 0, 1, 0, 400)),
            onWord('raw',     AnimOps.fadeElement(morphBox, 1, 0, 0, 250), { offsetMs: 150 }),
            onWord('writes',  AnimOps.fadeElement(thoughtA, 0, 1, 0, 380)),
            onWord('writes',  AnimOps.fadeElement(bracket, 0, 1, 0, 350), { offsetMs: 220 }),
            onWord('reads',   AnimOps.fadeElement(thoughtB, 0, 1, 0, 380)),
            onWord('reads',   AnimOps.tween(0, 750, EASING.camera, (t) => {
              bracket.update(244, lerp(336, 636, t), t > 0.55 ? '4 bytes (LE) → 0x00004241 = 16961' : "1 byte → char 'A' (65)", t > 0.55 ? '#d93838' : '#d96b27');
            })),
            onWord('race',    AnimOps.fadeElement(racePill, 0, 1, 0, 380)),
            onWord('locks',   AnimOps.fadeElement(lockPill, 0, 1, 0, 380))
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 8: BEAT 6B — MESSAGE PASSING + FIRST-PERSON ROLEPLAY + QUEUE
     * ------------------------------------------------------------------- */
    {
      id: 's08-msg-passing',
      title: '8. Message Passing: Kernel Queue',
      postHoldMs: 2000,
      transition: 'flipY', // 3D Y-axis card flip into Scene 9!
      narrationText: "Now let's examine message passing. Here, A and B never overlap in memory. Notice the logical path runs straight through the kernel. What's actually happening? Picture process A politely asking the OS: I need to send M1 to B, but I cannot touch B's memory, so please handle this for me. The kernel copies M1 into its FIFO queue, buffers M2 behind it, and finally copies M1 out when B calls receive.",
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 58, text: 'Model 2: Message Passing (Dual View)', cls: 'text-l2', opacity: 0 });
        const divider = DiagramKit.createLine(layers.bg, { x1: 486, y1: 112, x2: 486, y2: 655, cls: 'divider-dashed', opacity: 0 });

        DiagramKit.createText(layers.main, { x: 260, y: 138, text: 'Logical View', cls: 'text-l3', fill: '#cfcfcf' });
        const logA = DiagramKit.createNodeCircle(layers.main, { cx: 140, cy: 245, r: 44, label: 'A', role: 'primary', opacity: 0 });
        const logB = DiagramKit.createNodeCircle(layers.main, { cx: 380, cy: 245, r: 44, label: 'B', role: 'secondary', opacity: 0 });
        const logOS = DiagramKit.createPill(layers.main, { x: 192, y: 425, w: 136, h: 62, label: 'OS Kernel', role: 'system', opacity: 0 });

        const sendPath = DiagramKit.createPath(layers.fx, { d: 'M 140 290 C 140 365, 195 395, 222 422', stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const sendLbl = DiagramKit.createText(layers.fx, { x: 115, y: 368, text: 'send(B, M)', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });
        const recvPath = DiagramKit.createPath(layers.fx, { d: 'M 298 422 C 325 395, 380 365, 380 292', stroke: '#6e8fb8', strokeWidth: 2.5, markerEnd: 'url(#arrow-blue)', opacity: 0 });
        const recvLbl = DiagramKit.createText(layers.fx, { x: 405, y: 368, text: 'receive()', cls: 'text-l4-sm', fill: '#6e8fb8', opacity: 0 });

        // First-person anthropomorphic roleplay dialogue pill (signature Core Dumped move!)
        const roleplay = DiagramKit.createThoughtBubble(layers.fx, {
          x: 256, y: 545, w: 420, h: 48,
          text: 'A: "Please send M1—I can\'t touch B\'s RAM!"',
          role: 'primary', tailDir: 'none', textCls: 'text-l4-sm', opacity: 0
        });

        const rightLbl = DiagramKit.createText(layers.main, { x: 765, y: 138, text: 'Physical RAM', cls: 'text-l3', opacity: 0 });
        const ramA = DiagramKit.createRectBox(layers.main, { x: 600, y: 175, w: 330, h: 96, label: 'A Private Space', sublabel: 'Holds M1, M2', role: 'blendA', opacity: 0 });
        const kernelBox = svgEl('g', { opacity: 0 }, layers.main);
        svgEl('rect', { x: 600, y: 271, width: 330, height: 184, rx: 0, ry: 0, fill: 'rgba(175, 125, 15, 0.16)', stroke: '#e2a829', 'stroke-width': 2 }, kernelBox);
        DiagramKit.createText(kernelBox, { x: 765, y: 300, text: 'OS Kernel — Message Queue', cls: 'text-l4', fill: '#f5a623' });

        const qEmpty0 = DiagramKit.createRectBox(kernelBox, { x: 635, y: 332, w: 80, h: 78, label: 'empty', role: 'free', labelCls: 'text-l4-sm' });
        const qEmpty1 = DiagramKit.createRectBox(kernelBox, { x: 725, y: 332, w: 80, h: 78, label: 'empty', role: 'free', labelCls: 'text-l4-sm' });
        DiagramKit.createRectBox(kernelBox, { x: 815, y: 332, w: 80, h: 78, label: 'empty', role: 'free', labelCls: 'text-l4-sm' });
        DiagramKit.createText(kernelBox, { x: 765, y: 432, text: 'FIFO buffered inside kernel space', cls: 'text-l4-sm', fill: '#8a8a8a' });

        const qM1Slot0 = DiagramKit.createRectBox(layers.fx, { x: 635, y: 332, w: 80, h: 78, label: 'M1', role: 'system', opacity: 0 });
        const qM2Slot1 = DiagramKit.createRectBox(layers.fx, { x: 725, y: 332, w: 80, h: 78, label: 'M2', role: 'system', opacity: 0 });
        const qM2Slot0 = DiagramKit.createRectBox(layers.fx, { x: 635, y: 332, w: 80, h: 78, label: 'M2', role: 'system', opacity: 0 });

        const ramB = DiagramKit.createRectBox(layers.main, { x: 600, y: 455, w: 330, h: 96, label: 'B Private Space', sublabel: 'Waiting…', role: 'blendB', opacity: 0 });
        const bRecvM1 = DiagramKit.createRectBox(layers.fx, { x: 600, y: 455, w: 330, h: 96, label: 'B Private Space', sublabel: 'Received copy of M1!', role: 'tertiary', opacity: 0 });
        const brace = DiagramKit.createBrace(layers.fx, { x: 948, y1: 178, y2: 548, label: 'Zero shared RAM!', color: '#8dc63f', opacity: 0 });

        const tokM1 = DiagramKit.createPill(layers.fx, { x: -26, y: -15, w: 52, h: 30, label: 'M1', role: 'primary', opacity: 0 });
        const tokM2 = DiagramKit.createPill(layers.fx, { x: -26, y: -15, w: 52, h: 30, label: 'M2', role: 'primary', opacity: 0 });
        const tokOut = DiagramKit.createPill(layers.fx, { x: -26, y: -15, w: 52, h: 30, label: 'M1', role: 'tertiary', opacity: 0 });

        const copyBadge1 = DiagramKit.createText(layers.fx, { x: 765, y: 608, text: 'Copy #1: User A → Kernel queue', cls: 'text-l4', fill: '#f5a623', opacity: 0 });
        const copyBadge2 = DiagramKit.createText(layers.fx, { x: 765, y: 608, text: 'Copy #2: Kernel queue → User B', cls: 'text-l4', fill: '#8dc63f', opacity: 0 });
        const costNote = DiagramKit.createText(layers.ui, { x: 256, y: 608, text: 'Safe by default • Copy overhead', cls: 'text-l4-sm', fill: '#cfcfcf', opacity: 0 });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            { at: 200, ...AnimOps.fadeElement(divider, 0, 1, 0, 350) },
            { at: 350, ...AnimOps.fadeElement(logA, 0, 1, 0, 350) },
            { at: 500, ...AnimOps.fadeElement(logB, 0, 1, 0, 350) },
            { at: 650, ...AnimOps.fadeElement(logOS, 0, 1, 0, 350) },

            onWord('overlap',  AnimOps.fadeElement(rightLbl, 0, 1, 0, 350)),
            onWord('overlap',  AnimOps.fadeElement(ramA, 0, 1, 0, 350), { offsetMs: 120 }),
            onWord('overlap',  AnimOps.fadeElement(kernelBox, 0, 1, 0, 400), { offsetMs: 260 }),
            onWord('overlap',  AnimOps.fadeElement(ramB, 0, 1, 0, 350), { offsetMs: 420 }),
            onWord('overlap',  AnimOps.fadeElement(brace, 0, 1, 0, 350), { offsetMs: 560 }),

            onWord('logical',  AnimOps.drawLine(sendPath, 0, 550, { labelEl: sendLbl })),
            onWord('politely', AnimOps.fadeElement(roleplay, 0, 1, 0, 380)),

            onWord('m1',       AnimOps.moveAlongPath(tokM1, sendPath, 0, 750, {
              hideOnArrive: true,
              onArrive: () => {
                qEmpty0.group.setAttribute('opacity', '0');
                qM1Slot0.group.setAttribute('opacity', '1');
              }
            })),
            onWord('m1',       AnimOps.fadeElement(copyBadge1, 0, 1, 0, 300), { offsetMs: 550 }),

            onWord('m2',       AnimOps.moveAlongPath(tokM2, sendPath, 0, 750, {
              hideOnArrive: true,
              onArrive: () => {
                qEmpty1.group.setAttribute('opacity', '0');
                qM2Slot1.group.setAttribute('opacity', '1');
              }
            })),

            onWord('receive',  AnimOps.drawLine(recvPath, 0, 500, { labelEl: recvLbl }), { offsetMs: -600 }),
            onWord('receive',  AnimOps.fadeElement(roleplay, 1, 0, 0, 300), { offsetMs: -500 }),
            onWord('receive',  AnimOps.fadeElement(copyBadge1, 1, 0, 0, 220), { offsetMs: -200 }),
            onWord('receive',  AnimOps.fadeElement(copyBadge2, 0, 1, 0, 300), { offsetMs: -120 }),
            onWord('receive',  AnimOps.tween(0, 1, EASING.linear, () => {}, () => {
              qM1Slot0.group.setAttribute('opacity', '0');
              qM2Slot1.group.setAttribute('opacity', '0');
              qEmpty1.group.setAttribute('opacity', '1');
              qEmpty0.group.setAttribute('opacity', '0');
              qM2Slot0.group.setAttribute('opacity', '1');
            }), { offsetMs: -120 }),
            onWord('receive',  AnimOps.moveAlongPath(tokOut, recvPath, 0, 750, {
              hideOnArrive: true,
              onArrive: () => {
                ramB.group.setAttribute('opacity', '0');
                bRecvM1.group.setAttribute('opacity', '1');
              }
            }), { offsetMs: -120 }),
            onWord('receive',  AnimOps.fadeElement(costNote, 0, 1, 0, 350), { offsetMs: 650 })
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 9: BEAT 6B — HISTORICAL BRIDGE (MAILBOX → PORT) & OS TOOLS
     * ------------------------------------------------------------------- */
    {
      id: 's09-mp-variants',
      title: '9. Message Passing Variants & Tools',
      postHoldMs: 1800,
      transition: 'fade',
      narrationText: 'Some of these concepts may sound familiar. Message passing can be direct, naming process B, or indirect through a shared mailbox. Modern kernels typically rename that mailbox a port, letting many senders share one endpoint. Transfers can also be blocking, pausing until received, or non-blocking, keeping execution moving. On Linux and POSIX, you meet these as pipes, FIFOs, message queues, and sockets.',
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 58, text: 'Message Passing: Naming, Sync & OS Tools', cls: 'text-l2', opacity: 0 });
        const divider = DiagramKit.createLine(layers.bg, { x1: 640, y1: 118, x2: 640, y2: 492, cls: 'divider-dashed', opacity: 0 });

        const leftHdr = DiagramKit.createText(layers.main, { x: 340, y: 148, text: '1. Addressing (Naming)', cls: 'text-l3', fill: '#f5a623', opacity: 0 });
        const dirGrp = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(dirGrp, { x: 150, y: 205, text: 'Direct', cls: 'text-l4', fill: '#8dc63f', anchor: 'start' });
        DiagramKit.createNodeCircle(dirGrp, { cx: 195, cy: 268, r: 34, label: 'A', role: 'primary' });
        DiagramKit.createNodeCircle(dirGrp, { cx: 485, cy: 268, r: 34, label: 'B', role: 'secondary' });
        DiagramKit.createPath(dirGrp, { d: 'M 232 268 L 448 268', stroke: '#e2a829', strokeWidth: 2.2, markerEnd: 'url(#arrow-gold)' });
        DiagramKit.createText(dirGrp, { x: 340, y: 248, text: 'send(B, msg)', cls: 'text-l4-sm', fill: '#f5a623' });

        const indGrp = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(indGrp, { x: 150, y: 348, text: 'Indirect', cls: 'text-l4', fill: '#8dc63f', anchor: 'start' });
        DiagramKit.createNodeCircle(indGrp, { cx: 195, cy: 416, r: 34, label: 'A', role: 'primary' });
        DiagramKit.createNodeCircle(indGrp, { cx: 485, cy: 416, r: 34, label: 'B', role: 'secondary' });
        DiagramKit.createRectBox(indGrp, { x: 282, y: 386, w: 116, h: 60, label: '', role: 'system', rx: 8 });
        const nameOld = DiagramKit.createText(indGrp, { x: 340, y: 416, text: 'Mailbox', cls: 'text-l4', fill: '#ffffff', opacity: 1 });
        const nameNew = DiagramKit.createText(indGrp, { x: 340, y: 416, text: 'PORT', cls: 'text-l3', fill: '#f5a623', opacity: 0 });
        DiagramKit.createPath(indGrp, { d: 'M 232 416 L 279 416', stroke: '#e2a829', strokeWidth: 2.2, markerEnd: 'url(#arrow-gold)' });
        DiagramKit.createPath(indGrp, { d: 'M 400 416 L 448 416', stroke: '#6e8fb8', strokeWidth: 2.2, markerEnd: 'url(#arrow-blue)' });
        DiagramKit.createText(indGrp, { x: 340, y: 472, text: 'Many processes can share one port', cls: 'text-l4-sm', fill: '#8a8a8a' });

        const rightHdr = DiagramKit.createText(layers.main, { x: 940, y: 148, text: '2. Synchronization', cls: 'text-l3', fill: '#f5a623', opacity: 0 });
        const syncGrp = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(syncGrp, { x: 720, y: 205, text: 'Blocking (Synchronous)', cls: 'text-l4', fill: '#d93838', anchor: 'start' });
        DiagramKit.createPill(syncGrp, { x: 720, y: 238, w: 120, h: 52, label: 'send()', role: 'primary' });
        DiagramKit.createPill(syncGrp, { x: 856, y: 238, w: 165, h: 52, label: 'paused / wait', role: 'surface', dash: '5 4', labelFill: '#d93838' });
        DiagramKit.createPill(syncGrp, { x: 1037, y: 238, w: 120, h: 52, label: 'resume', role: 'tertiary' });
        DiagramKit.createText(syncGrp, { x: 940, y: 312, text: 'Rendezvous: sender waits for receiver', cls: 'text-l4-sm', fill: '#8a8a8a' });

        const asyncGrp = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(asyncGrp, { x: 720, y: 356, text: 'Non-Blocking (Async)', cls: 'text-l4', fill: '#8dc63f', anchor: 'start' });
        DiagramKit.createPill(asyncGrp, { x: 720, y: 388, w: 120, h: 52, label: 'send()', role: 'primary' });
        DiagramKit.createPill(asyncGrp, { x: 856, y: 388, w: 300, h: 52, label: 'keeps running immediately', role: 'tertiary' });
        DiagramKit.createText(asyncGrp, { x: 940, y: 462, text: 'OS buffers message in bounded queue', cls: 'text-l4-sm', fill: '#8a8a8a' });

        const toolsLbl = DiagramKit.createText(layers.ui, { x: 640, y: 528, text: 'Common OS Implementations', cls: 'text-l4', fill: '#cfcfcf', opacity: 0 });
        const t1 = DiagramKit.createPill(layers.main, { x: 118, y: 558, w: 236, h: 68, label: 'Anonymous Pipe', sublabel: 'Parent ↔ Child (|)', role: 'primary', opacity: 0 });
        const t2 = DiagramKit.createPill(layers.main, { x: 388, y: 558, w: 236, h: 68, label: 'Named Pipe (FIFO)', sublabel: 'Unrelated local procs', role: 'secondary', opacity: 0 });
        const t3 = DiagramKit.createPill(layers.main, { x: 658, y: 558, w: 236, h: 68, label: 'Message Queue', sublabel: 'POSIX / SysV typed', role: 'system', opacity: 0 });
        const t4 = DiagramKit.createPill(layers.main, { x: 928, y: 558, w: 236, h: 68, label: 'Sockets', sublabel: 'Unix local & TCP/IP', role: 'tertiary', opacity: 0 });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            { at: 200, ...AnimOps.fadeElement(divider, 0, 1, 0, 350) },
            onWord('direct',      AnimOps.fadeElement(leftHdr, 0, 1, 0, 300), { offsetMs: -300 }),
            onWord('direct',      AnimOps.fadeElement(dirGrp, 0, 1, 0, 380)),
            onWord('indirect',    AnimOps.fadeElement(indGrp, 0, 1, 0, 380)),
            onWord('port',        AnimOps.crossFadeText(nameOld, nameNew, 0, 420)),
            onWord('blocking',    AnimOps.fadeElement(rightHdr, 0, 1, 0, 300), { offsetMs: -300 }),
            onWord('blocking',    AnimOps.fadeElement(syncGrp, 0, 1, 0, 380)),
            onWord('nonblocking', AnimOps.fadeElement(asyncGrp, 0, 1, 0, 380)),
            onWord('pipes',       AnimOps.fadeElement(toolsLbl, 0, 1, 0, 280), { offsetMs: -250 }),
            onWord('pipes',       AnimOps.fadeElement(t1, 0, 1, 0, 320)),
            onWord('fifos',       AnimOps.fadeElement(t2, 0, 1, 0, 320)),
            onWord('queues',      AnimOps.fadeElement(t3, 0, 1, 0, 320)),
            onWord('sockets',     AnimOps.fadeElement(t4, 0, 1, 0, 320))
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 10: BEAT 6 — REAL-WORLD BRIDGE + MISCONCEPTION FIX
     * ------------------------------------------------------------------- */
    {
      id: 's10-real-world',
      title: '10. Real-World Systems',
      postHoldMs: 1900,
      transition: 'fade',
      narrationText: "Okay, but are there popular programs using these models? Look inside a modern web browser. It isn't one giant process—each tab runs sandboxed, sending control messages over IPC pipes while sharing pixel buffers via shared memory. And once processes live on separate computers, shared physical RAM disappears entirely. That's why message passing through network sockets powers APIs, microservices, and the whole internet.",
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 58, text: 'Where Both Models Live in Real Software', cls: 'text-l2', opacity: 0 });
        const divider = DiagramKit.createLine(layers.bg, { x1: 640, y1: 118, x2: 640, y2: 648, cls: 'divider-dashed', opacity: 0 });

        const browserHdr = DiagramKit.createText(layers.main, { x: 340, y: 138, text: 'Multi-Process Browser (1 Host)', cls: 'text-l3', fill: '#f5a623', opacity: 0 });
        const chassis = svgEl('rect', {
          x: 92, y: 175, width: 496, height: 390, rx: 18, ry: 18,
          fill: 'rgba(11, 70, 90, 0.30)', stroke: '#6e8fb8', 'stroke-width': 2, opacity: 0
        }, layers.bg);
        const core = DiagramKit.createRectBox(layers.main, { x: 205, y: 215, w: 270, h: 74, label: 'Browser Process', sublabel: 'UI, Network, Security', role: 'system', rx: 8, opacity: 0 });

        const tab1 = DiagramKit.createRectBox(layers.main, { x: 122, y: 412, w: 204, h: 96, label: 'Renderer Tab 1', sublabel: 'Sandboxed PID', role: 'orange', rx: 12, opacity: 0 });
        const tab2 = DiagramKit.createRectBox(layers.main, { x: 354, y: 412, w: 204, h: 96, label: 'Renderer Tab 2', sublabel: 'Sandboxed PID', role: 'orange', rx: 12, opacity: 0 });
        const ch1 = DiagramKit.createPath(layers.fx, { d: 'M 224 410 L 295 292', stroke: '#e2a829', strokeWidth: 2.2, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const ch2 = DiagramKit.createPath(layers.fx, { d: 'M 456 410 L 385 292', stroke: '#8dc63f', strokeWidth: 2.2, markerEnd: 'url(#arrow-green)', opacity: 0 });
        const browserNote = DiagramKit.createText(layers.fx, { x: 340, y: 540, text: 'Control msgs: IPC Pipes  •  Pixels: Shared Mem', cls: 'text-l4-sm', fill: '#8dc63f', opacity: 0 });
        const browserSub = DiagramKit.createText(layers.ui, { x: 340, y: 612, text: 'If Tab 1 crashes, Tab 2 stays alive.', cls: 'text-l4', opacity: 0 });

        const netHdr = DiagramKit.createText(layers.main, { x: 940, y: 138, text: 'Distributed Hosts (Network)', cls: 'text-l3', fill: '#f5a623', opacity: 0 });
        const hostA = svgEl('g', { opacity: 0 }, layers.main);
        svgEl('rect', { x: 690, y: 215, width: 192, height: 265, rx: 16, fill: 'rgba(11, 70, 90, 0.30)', stroke: '#6e8fb8', 'stroke-width': 2 }, hostA);
        DiagramKit.createText(hostA, { x: 786, y: 248, text: 'Client PC', cls: 'text-l4', fill: '#cfcfcf' });
        DiagramKit.createNodeCircle(hostA, { cx: 786, cy: 360, r: 48, label: 'App', role: 'primary' });

        const hostB = svgEl('g', { opacity: 0 }, layers.main);
        svgEl('rect', { x: 998, y: 215, width: 192, height: 265, rx: 16, fill: 'rgba(11, 70, 90, 0.30)', stroke: '#6e8fb8', 'stroke-width': 2 }, hostB);
        DiagramKit.createText(hostB, { x: 1094, y: 248, text: 'Server', cls: 'text-l4', fill: '#cfcfcf' });
        DiagramKit.createNodeCircle(hostB, { cx: 1094, cy: 360, r: 48, label: 'API', role: 'secondary' });

        const wire = DiagramKit.createPath(layers.fx, { d: 'M 836 360 L 1044 360', stroke: '#e2a829', strokeWidth: 2.5, dash: '8 6', markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const wireLbl = DiagramKit.createText(layers.fx, { x: 940, y: 318, text: 'TCP/IP Socket', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });
        const pkt = DiagramKit.createPill(layers.fx, { x: -24, y: -13, w: 48, h: 26, label: 'HTTP', role: 'system', labelCls: 'text-l4-sm', opacity: 0 });
        const netNote = DiagramKit.createText(layers.fx, { x: 940, y: 540, text: 'Separate RAM chips → no shared memory possible', cls: 'text-l4-sm', fill: '#d93838', opacity: 0 });
        const netSub = DiagramKit.createText(layers.ui, { x: 940, y: 612, text: 'Message Passing scales across machines.', cls: 'text-l4', fill: '#8dc63f', opacity: 0 });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            { at: 200, ...AnimOps.fadeElement(divider, 0, 1, 0, 350) },
            onWord('browser',  AnimOps.fadeElement(browserHdr, 0, 1, 0, 320)),
            onWord('browser',  AnimOps.fadeElement(chassis, 0, 1, 0, 380), { offsetMs: 100 }),
            onWord('browser',  AnimOps.fadeElement(core, 0, 1, 0, 350), { offsetMs: 260 }),
            onWord('tab',      AnimOps.fadeElement(tab1, 0, 1, 0, 280)),
            onWord('tab',      AnimOps.moveObject(tab1, { x: 0, y: 90 }, { x: 0, y: 0 }, 0, 700, EASING.enter)),
            onWord('tab',      AnimOps.fadeElement(tab2, 0, 1, 0, 280), { offsetMs: 200 }),
            onWord('tab',      AnimOps.moveObject(tab2, { x: 0, y: 90 }, { x: 0, y: 0 }, 0, 700, EASING.enter), { offsetMs: 200 }),
            onWord('pipes',    AnimOps.drawLine(ch1, 0, 480)),
            onWord('pipes',    AnimOps.drawLine(ch2, 0, 480), { offsetMs: 180 }),
            onWord('sharing',  AnimOps.fadeElement(browserNote, 0, 1, 0, 360)),
            onWord('sharing',  AnimOps.fadeElement(browserSub, 0, 1, 0, 360), { offsetMs: 260 }),
            onWord('separate', AnimOps.fadeElement(netHdr, 0, 1, 0, 320)),
            onWord('separate', AnimOps.fadeElement(hostA, 0, 1, 0, 380), { offsetMs: 160 }),
            onWord('separate', AnimOps.fadeElement(hostB, 0, 1, 0, 380), { offsetMs: 320 }),
            onWord('sockets',  AnimOps.drawLine(wire, 0, 600, { labelEl: wireLbl, keepDash: '8 6' })),
            onWord('sockets',  AnimOps.moveAlongPath(pkt, wire, 0, 900, { hideOnArrive: true }), { offsetMs: 520 }),
            onWord('powers',   AnimOps.fadeElement(netNote, 0, 1, 0, 360)),
            onWord('powers',   AnimOps.fadeElement(netSub, 0, 1, 0, 360), { offsetMs: 250 })
          ]
        };
      }
    },

    /* -------------------------------------------------------------------
     * SCENE 11: BEAT 7 (QUANTITATIVE + NUANCE GUARDRAIL) + BEAT 8 SIGN-OFF
     * ------------------------------------------------------------------- */
    {
      id: 's11-proof',
      title: '11. Side-by-Side Performance Proof',
      postHoldMs: 2800,
      transition: 'fade',
      narrationText: "Unfortunately, message passing does have a cost. Comparing three exchanges side by side makes it obvious. Shared memory pays just two setup system calls once—then every read and write bypasses the OS entirely. Message passing crosses the kernel and copies data on every single transfer. Just to clarify, I'm not saying message passing is slow—shared memory is simply faster. In ninety-nine percent of cases, message passing is more than enough. Pick wisely.",
      setup({ layers }) {
        const title = DiagramKit.createText(layers.ui, { x: 640, y: 52, text: 'SIDE-BY-SIDE PROOF', cls: 'text-l1', opacity: 0 });
        const divider = DiagramKit.createLine(layers.bg, { x1: 425, y1: 112, x2: 425, y2: 575, cls: 'divider-dashed', opacity: 0 });

        const modeShm = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(modeShm, { x: 235, y: 170, text: 'Shared Memory', cls: 'text-l2', fill: '#8dc63f', size: 30 });
        DiagramKit.createVennGlyph(modeShm, { cx: 235, cy: 315, r: 66, offset: 38, scale: 1 });
        DiagramKit.createPill(modeShm, { x: 75, y: 425, w: 320, h: 68, label: '2 setup syscalls total', sublabel: '0 copies per exchange', role: 'tertiary' });
        DiagramKit.createText(modeShm, { x: 235, y: 526, text: 'Trade-off: you manage locks', cls: 'text-l4-sm', fill: '#cfcfcf' });

        const modeMsg = svgEl('g', { opacity: 0 }, layers.main);
        DiagramKit.createText(modeMsg, { x: 235, y: 170, text: 'Message Passing', cls: 'text-l2', fill: '#f5a623', size: 30 });
        DiagramKit.createMessageGlyph(modeMsg, { cx: 235, cy: 315, span: 102, scale: 0.92 });
        DiagramKit.createPill(modeMsg, { x: 75, y: 425, w: 320, h: 68, label: '6 syscalls for 3 msgs', sublabel: 'Copied on every transfer', role: 'primary' });
        DiagramKit.createText(modeMsg, { x: 235, y: 526, text: 'Benefit: safe + network-ready', cls: 'text-l4-sm', fill: '#8dc63f' });

        const seq = DiagramKit.createSequenceDiagram(layers.main, {
          actors: [
            { label: 'Proc A', role: 'primary' },
            { label: 'OS Kernel', role: 'system' },
            { label: 'Proc B', role: 'secondary' }
          ],
          x: 455, y: 120, w: 780, h: 445, opacity: 0
        });
        const [xA, xOS, xB] = seq.xs;

        const shmSeq = svgEl('g', { opacity: 1 }, layers.fx);
        const s1 = DiagramKit.createPath(shmSeq, { d: `M ${xA} 214 L ${xOS - 6} 214`, stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const s1L = DiagramKit.createText(shmSeq, { x: (xA + xOS) / 2, y: 196, text: '1. shm_open + mmap', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });
        const s2 = DiagramKit.createPath(shmSeq, { d: `M ${xB} 274 L ${xOS + 6} 274`, stroke: '#e2a829', strokeWidth: 2.5, markerEnd: 'url(#arrow-gold)', opacity: 0 });
        const s2L = DiagramKit.createText(shmSeq, { x: (xB + xOS) / 2, y: 256, text: '2. mmap (attach)', cls: 'text-l4-sm', fill: '#f5a623', opacity: 0 });

        const makeBypassRow = (y, fromX, toX, label, dashed) => {
          const arrow = DiagramKit.createPath(shmSeq, {
            d: `M ${fromX} ${y} L ${toX} ${y}`, stroke: '#8dc63f', strokeWidth: 2.5,
            dash: dashed ? '7 5' : null, markerEnd: 'url(#arrow-green)', opacity: 0
          });
          const lblG = svgEl('g', { opacity: 0 }, shmSeq);
          svgEl('rect', { x: xOS - 122, y: y - 24, width: 244, height: 22, fill: '#000000' }, lblG);
          DiagramKit.createText(lblG, { x: xOS, y: y - 13, text: label, cls: 'text-l4-sm', fill: '#8dc63f' });
          return { arrow, lblG };
        };
        const b1 = makeBypassRow(360, xA, xB - 6, 'write(msg1) — bypasses OS!', false);
        const b2 = makeBypassRow(426, xB, xA + 6, 'read / write — bypasses OS!', true);
        const b3 = makeBypassRow(492, xA, xB - 6, 'write(msg3) — bypasses OS!', false);
        const osIdle = DiagramKit.createText(shmSeq, { x: xOS, y: 536, text: '(OS idle after setup)', cls: 'text-l4-sm', fill: '#8a8a8a', opacity: 0 });

        const msgSeq = svgEl('g', { opacity: 1 }, layers.fx);
        const makeTrip = (y, x1, x2, text, color, marker) => {
          const p = DiagramKit.createPath(msgSeq, { d: `M ${x1} ${y} L ${x2} ${y}`, stroke: color, strokeWidth: 2.5, markerEnd: marker, opacity: 0 });
          const l = DiagramKit.createText(msgSeq, { x: (x1 + x2) / 2, y: y - 15, text, cls: 'text-l4-sm', fill: color, opacity: 0 });
          return { p, l };
        };
        const m1 = makeTrip(214, xA, xOS - 6, 'send(M1) + copy', '#d93838', 'url(#arrow-red)');
        const m2 = makeTrip(266, xOS, xB - 6, 'recv(M1) + copy', '#d93838', 'url(#arrow-red)');
        const m3 = makeTrip(330, xB, xOS + 6, 'send(ACK) + copy', '#6e8fb8', 'url(#arrow-blue)');
        const m4 = makeTrip(382, xOS, xA + 6, 'recv(ACK) + copy', '#6e8fb8', 'url(#arrow-blue)');
        const m5 = makeTrip(446, xA, xOS - 6, 'send(M2) + copy', '#d93838', 'url(#arrow-red)');
        const m6 = makeTrip(498, xOS, xB - 6, 'recv(M2) + copy', '#d93838', 'url(#arrow-red)');

        const summary = svgEl('g', { opacity: 0 }, layers.ui);
        DiagramKit.createRectBox(summary, {
          x: 78, y: 602, w: 540, h: 62, label: 'Large local data? → Shared Memory',
          role: 'tertiary', rx: 10, labelCls: 'text-l4', labelFill: '#ffffff'
        });
        DiagramKit.createRectBox(summary, {
          x: 662, y: 602, w: 540, h: 62, label: '99% of apps / network? → Message Passing',
          role: 'system', rx: 10, labelCls: 'text-l4', labelFill: '#ffffff'
        });

        return {
          cues: [
            { at: 0, ...AnimOps.fadeElement(title, 0, 1, 0, 350) },
            { at: 200, ...AnimOps.fadeElement(divider, 0, 1, 0, 350) },
            onWord('three',    AnimOps.fadeElement(seq.group, 0, 1, 0, 380)),
            onWord('three',    AnimOps.fadeElement(modeShm, 0, 1, 0, 380), { offsetMs: 120 }),
            onWord('setup',    AnimOps.drawLine(s1, 0, 480, { labelEl: s1L })),
            onWord('setup',    AnimOps.drawLine(s2, 0, 480, { labelEl: s2L }), { offsetMs: 420 }),
            onWord('bypasses', AnimOps.drawLine(b1.arrow, 0, 520, { labelEl: b1.lblG })),
            onWord('bypasses', AnimOps.drawLine(b2.arrow, 0, 520, { labelEl: b2.lblG, keepDash: '7 5' }), { offsetMs: 520 }),
            onWord('bypasses', AnimOps.drawLine(b3.arrow, 0, 520, { labelEl: b3.lblG }), { offsetMs: 1040 }),
            onWord('bypasses', AnimOps.fadeElement(osIdle, 0, 1, 0, 350), { offsetMs: 1450 }),
            onWord('crosses',  AnimOps.fadeElement(shmSeq, 1, 0, 0, 320)),
            onWord('crosses',  AnimOps.crossFadeText(modeShm, modeMsg, 0, 320)),
            onWord('crosses',  AnimOps.drawLine(m1.p, 0, 360, { labelEl: m1.l }), { offsetMs: 360 }),
            onWord('crosses',  AnimOps.drawLine(m2.p, 0, 360, { labelEl: m2.l }), { offsetMs: 740 }),
            onWord('crosses',  AnimOps.drawLine(m3.p, 0, 360, { labelEl: m3.l }), { offsetMs: 1120 }),
            onWord('crosses',  AnimOps.drawLine(m4.p, 0, 360, { labelEl: m4.l }), { offsetMs: 1500 }),
            onWord('crosses',  AnimOps.drawLine(m5.p, 0, 360, { labelEl: m5.l }), { offsetMs: 1880 }),
            onWord('crosses',  AnimOps.drawLine(m6.p, 0, 360, { labelEl: m6.l }), { offsetMs: 2260 }),
            onWord('clarify',  AnimOps.fadeElement(summary, 0, 1, 0, 450))
          ]
        };
      }
    }
  ];

  /* =====================================================================
   * 5. AUDIO-LOCKED WORD-SYNC TIMELINE ENGINE (v2.0)
   *    Tier 1: edge-tts / Kokoro MP3 + audio/sync-manifest.json (Primary)
   *    Tier 3: Native Browser Web Speech API + onboundary (Zero-install Fallback)
   *    Silent: Deterministic rAF clock + Amber Gold word highlighting
   * ===================================================================== */
  class AudioSyncTimelineEngine {
    constructor(scenes, manifestUrl = 'audio/sync-manifest.json') {
      this.scenes = scenes;
      this.manifestUrl = manifestUrl;
      this.manifest = null;
      this.voiceMode = 'webspeech'; // 'mp3' | 'webspeech' | 'silent'
      this.muted = false;
      this.playbackRate = 1.0;

      this.svg = document.getElementById('stage-svg');
      this.frame = document.getElementById('stage-frame');
      this.clipDefs = document.getElementById('runtime-clips');
      this.layers = {
        bg:   document.getElementById('layer-bg'),
        main: document.getElementById('layer-main'),
        fx:   document.getElementById('layer-fx'),
        ui:   document.getElementById('layer-ui')
      };

      this.captionEl = document.getElementById('caption-text');
      this.counterEl = document.getElementById('scene-counter');
      this.titleEl = document.getElementById('scene-title-label');
      this.voiceBadge = document.getElementById('voice-badge');
      this.voiceHint = document.getElementById('voice-hint');
      this.progressTrack = document.getElementById('progress-track');
      this.progressFill = document.getElementById('progress-fill');
      this.progressThumb = document.getElementById('progress-thumb');
      this.timeEl = document.getElementById('time-readout');
      this.playBtn = document.getElementById('btn-play');
      this.prevBtn = document.getElementById('btn-prev');
      this.nextBtn = document.getElementById('btn-next');
      this.muteBtn = document.getElementById('btn-mute');
      this.speedSelect = document.getElementById('speed-select');
      this.selectEl = document.getElementById('scene-select');
      this.autoChk = document.getElementById('chk-auto');

      this.audio = new Audio();
      this.audio.preload = 'auto';
      this.audioEnded = false;
      this.audio.addEventListener('ended', () => { this.audioEnded = true; });

      this.speechEnded = true;
      this.speechToken = 0;
      this.speechActiveWordIdx = -1;
      this.speechWordCursor = 0;
      this.preferredVoice = null;

      this.currentIndex = 0;
      this.elapsed = 0;
      this.sceneDuration = 15000;
      this.playing = false;
      this.lastTs = 0;
      this.rafId = null;
      this.runId = 0;
      this.isScrubbing = false;

      this.activeCues = [];
      this.activeWords = [];
      this.wordSpans = [];
      this.activeOnFrame = null;
      this.activeOnExit = null;

      this._initUI();
      this._pickPreferredBrowserVoice();
      if ('speechSynthesis' in window) {
        window.speechSynthesis.addEventListener('voiceschanged', () => this._pickPreferredBrowserVoice());
      }
      this._boot();
    }

    _pickPreferredBrowserVoice() {
      if (!('speechSynthesis' in window)) return;
      const voices = window.speechSynthesis.getVoices() || [];
      const rank = [
        (v) => /en-US/i.test(v.lang) && /Andrew|Guy|Brian|Aria|Natural|Neural/i.test(v.name),
        (v) => /en-(US|GB)/i.test(v.lang) && /Google|Microsoft (David|Mark|Zira|Aria)/i.test(v.name),
        (v) => /en-(US|GB|IN)/i.test(v.lang),
        (v) => /^en/i.test(v.lang)
      ];
      for (const pred of rank) {
        const hit = voices.find(pred);
        if (hit) { this.preferredVoice = hit; return; }
      }
    }

    async _boot() {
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
      this._updateVoiceBadge();
      this.loadScene(0, false);
    }

    _updateVoiceBadge() {
      this.voiceBadge.classList.remove('mode-webspeech', 'mode-silent');
      if (this.muted) {
        this.voiceBadge.textContent = 'Voice: Muted (Caption Sync)';
        this.voiceBadge.classList.add('mode-silent');
      } else if (this.voiceMode === 'mp3') {
        this.voiceBadge.textContent = 'Voice: edge-tts MP3 (Locked)';
      } else if (this.voiceMode === 'webspeech') {
        this.voiceBadge.textContent = 'Voice: Browser Speech (Live)';
        this.voiceBadge.classList.add('mode-webspeech');
        if (this.voiceHint) {
          this.voiceHint.textContent = 'Run scripts/generate_voice_sync.py + http server for neural MP3';
        }
      } else {
        this.voiceBadge.textContent = 'Voice: Silent (Timed)';
        this.voiceBadge.classList.add('mode-silent');
      }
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
      this.prevBtn.addEventListener('click', () => this.goToScene(this.currentIndex - 1));
      this.nextBtn.addEventListener('click', () => this.goToScene(this.currentIndex + 1));
      this.selectEl.addEventListener('change', (e) => this.goToScene(Number(e.target.value)));

      this.muteBtn.addEventListener('click', () => this.toggleMute());
      this.speedSelect.addEventListener('change', (e) => {
        this.playbackRate = Number(e.target.value) || 1.0;
        this.audio.playbackRate = this.playbackRate;
        if (this.playing && this.voiceMode === 'webspeech' && !this.muted) {
          this._stopAudio();
          this._startWebSpeechFallback(this.scenes[this.currentIndex], this.speechWordCursor);
        }
      });

      // Clickable timeline scrubber
      const scrubFromPointer = (clientX) => {
        const rect = this.progressTrack.getBoundingClientRect();
        const ratio = Math.max(0, Math.min(1, (clientX - rect.left) / rect.width));
        this.seekTo(ratio * this.sceneDuration);
      };
      this.progressTrack.addEventListener('pointerdown', (e) => {
        this.isScrubbing = true;
        this.progressTrack.setPointerCapture(e.pointerId);
        this.pause();
        scrubFromPointer(e.clientX);
      });
      this.progressTrack.addEventListener('pointermove', (e) => {
        if (!this.isScrubbing) return;
        scrubFromPointer(e.clientX);
      });
      this.progressTrack.addEventListener('pointerup', () => { this.isScrubbing = false; });
      this.progressTrack.addEventListener('pointercancel', () => { this.isScrubbing = false; });
      this.progressTrack.addEventListener('keydown', (e) => {
        if (e.key === 'ArrowRight') { e.preventDefault(); this.seekTo(Math.min(this.sceneDuration, this.elapsed + 1000)); }
        if (e.key === 'ArrowLeft') { e.preventDefault(); this.seekTo(Math.max(0, this.elapsed - 1000)); }
      });

      window.addEventListener('keydown', (e) => {
        const tag = e.target.tagName;
        if (tag === 'SELECT' || tag === 'INPUT' || e.target === this.progressTrack) return;
        if (e.code === 'Space') { e.preventDefault(); this.playing ? this.pause() : this.play(); }
        if (e.code === 'ArrowRight') this.goToScene(this.currentIndex + 1);
        if (e.code === 'ArrowLeft') this.goToScene(this.currentIndex - 1);
        if (e.key === 'r' || e.key === 'R') this.loadScene(this.currentIndex, true);
        if (e.key === 'm' || e.key === 'M') this.toggleMute();
      });
    }

    toggleMute() {
      this.muted = !this.muted;
      this.audio.muted = this.muted;
      this.muteBtn.textContent = this.muted ? '🔇' : '🔊';
      if (this.muted && 'speechSynthesis' in window) {
        this.speechToken++;
        window.speechSynthesis.cancel();
        this.speechEnded = true;
      } else if (!this.muted && this.playing && this.voiceMode === 'webspeech' && this.speechEnded) {
        this._startWebSpeechFallback(this.scenes[this.currentIndex], this.speechWordCursor);
      }
      this._updateVoiceBadge();
    }

    _resolveWordTimestamps(cues, words) {
      return cues
        .map((cue, order) => {
          let resolvedAt = cue.at ?? cue.fallbackAt ?? 0;
          if (cue.anchor && words.length > 0) {
            let hits = 0;
            for (const w of words) {
              if (w.norm === cue.anchor) {
                hits++;
                if (hits === (cue.occurrence || 1)) {
                  resolvedAt = Math.max(0, w.startMs + (cue.offsetMs ?? -60));
                  break;
                }
              }
            }
          }
          return { ...cue, at: resolvedAt, order, started: false, done: false };
        })
        .sort((a, b) => a.at - b.at || a.order - b.order);
    }

    _renderWordCaptions(words) {
      this.captionEl.innerHTML = '';
      this.wordSpans = [];
      words.forEach((w, idx) => {
        const span = document.createElement('span');
        span.className = 'cap-word';
        span.textContent = w.word + (idx < words.length - 1 ? ' ' : '');
        this.captionEl.appendChild(span);
        this.wordSpans.push(span);
      });
    }

    _highlightActiveWord(ms) {
      if (!this.activeWords.length) return;
      for (let i = 0; i < this.activeWords.length; i++) {
        const span = this.wordSpans[i];
        if (!span) continue;
        const w = this.activeWords[i];
        const isLiveSpeech = this.voiceMode === 'webspeech' && !this.muted && this.speechActiveWordIdx >= 0;
        if (isLiveSpeech) {
          span.classList.toggle('is-active', i === this.speechActiveWordIdx);
          span.classList.toggle('is-spoken', i < this.speechActiveWordIdx);
        } else {
          const active = ms >= w.startMs && ms <= w.endMs + 120;
          const spoken = ms > w.endMs + 120;
          span.classList.toggle('is-active', active);
          span.classList.toggle('is-spoken', spoken);
        }
      }
    }

    _stopAudio() {
      this.speechToken++;
      this.audio.pause();
      try { this.audio.currentTime = 0; } catch { /* ignore */ }
      this.audioEnded = false;
      this.speechEnded = true;
      this.speechActiveWordIdx = -1;
      if ('speechSynthesis' in window) window.speechSynthesis.cancel();
    }

    _clearStage() {
      if (this.activeOnExit) {
        try { this.activeOnExit(); } catch { /* ignore cleanup */ }
      }
      Object.values(this.layers).forEach((g) => { g.innerHTML = ''; });
      if (this.clipDefs) this.clipDefs.innerHTML = '';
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
      this.speechWordCursor = 0;
      const postHold = mScene?.postHoldMs ?? scene.postHoldMs ?? 1800;

      if (mScene?.words?.length) {
        this.activeWords = mScene.words;
        this.sceneDuration = mScene.totalDurationMs;
      } else {
        const est = buildEstimatedWords(scene.narrationText || '');
        this.activeWords = est.words;
        this.sceneDuration = est.speechDurationMs + postHold;
      }

      if (this.voiceMode === 'mp3' && mScene?.audioFile) {
        this.audio.src = mScene.audioFile;
        this.audio.playbackRate = this.playbackRate;
        this.audio.muted = this.muted;
        this.audio.load();
      }

      this.counterEl.textContent = `Scene ${this.currentIndex + 1} / ${this.scenes.length}`;
      this.titleEl.textContent = scene.title;
      this.selectEl.value = String(this.currentIndex);
      this.prevBtn.disabled = this.currentIndex === 0;
      this.nextBtn.disabled = this.currentIndex === this.scenes.length - 1;

      const built = scene.setup({ svg: this.svg, layers: this.layers });
      this._renderWordCaptions(this.activeWords);
      this.activeCues = this._resolveWordTimestamps(built.cues || [], this.activeWords);
      this.activeOnFrame = built.onFrame || null;
      this.activeOnExit = built.onExit || null;

      this._stepCues(0);
      this._highlightActiveWord(0);
      this._updateHUD();
      if (autoPlay) this.play();
    }

    seekTo(targetMs) {
      const clamped = Math.max(0, Math.min(targetMs, this.sceneDuration));
      const wasPlaying = this.playing;
      this.loadScene(this.currentIndex, false);
      this.elapsed = clamped;

      // Sync cursor & MP3 position cleanly
      if (this.voiceMode === 'mp3' && this.audio.readyState >= 1) {
        this.audio.currentTime = Math.min(this.audio.duration || 0, clamped / 1000);
      }
      this.speechWordCursor = Math.max(0, this.activeWords.findIndex((w) => w.endMs >= clamped));
      this._stepCues(0);
      this._highlightActiveWord(clamped);
      this._updateHUD();
      if (wasPlaying) this.play();
    }

    _startWebSpeechFallback(scene, startWordIdx = 0) {
      if (this.muted || !scene.narrationText || !('speechSynthesis' in window)) {
        this.speechEnded = true;
        return;
      }
      const token = ++this.speechToken;
      window.speechSynthesis.cancel();
      this.speechEnded = false;

      const wordsSlice = this.activeWords.slice(startWordIdx);
      const speakText = startWordIdx > 0 ? wordsSlice.map((w) => w.word).join(' ') : scene.narrationText;
      if (!speakText.trim()) { this.speechEnded = true; return; }

      const utter = new SpeechSynthesisUtterance(speakText);
      if (this.preferredVoice) utter.voice = this.preferredVoice;
      utter.rate = Math.max(0.65, Math.min(1.6, 0.96 * this.playbackRate));
      utter.pitch = 1.0;

      // Build char-index lookup table matching wordsSlice
      const wordCharOffsets = [];
      let cursor = 0;
      for (let i = 0; i < wordsSlice.length; i++) {
        const w = wordsSlice[i].word;
        const idx = speakText.indexOf(w, cursor);
        wordCharOffsets.push(idx >= 0 ? idx : cursor);
        cursor = (idx >= 0 ? idx : cursor) + w.length;
      }

      const seenCounts = {};
      for (let i = 0; i < startWordIdx; i++) {
        const n = this.activeWords[i].norm;
        seenCounts[n] = (seenCounts[n] || 0) + 1;
      }

      utter.onboundary = (ev) => {
        if (token !== this.speechToken || ev.name !== 'word') return;
        let relIdx = 0;
        for (let i = 0; i < wordCharOffsets.length; i++) {
          if (wordCharOffsets[i] <= ev.charIndex + 1) relIdx = i;
          else break;
        }
        const absIdx = startWordIdx + relIdx;
        this.speechActiveWordIdx = absIdx;
        this.speechWordCursor = absIdx;

        const wObj = this.activeWords[absIdx];
        if (!wObj) return;
        // Count exact occurrences up to absIdx
        let occ = 0;
        for (let k = 0; k <= absIdx; k++) {
          if (this.activeWords[k].norm === wObj.norm) occ++;
        }
        // Snap pending word-anchored cues directly to the live spoken word!
        for (const cue of this.activeCues) {
          if (!cue.started && cue.anchor === wObj.norm && (cue.occurrence || 1) === occ) {
            cue.at = this.elapsed;
          }
        }
        // Keep clock gently synced near the spoken word's nominal time
        if (Math.abs(this.elapsed - wObj.startMs) > 650) {
          this.elapsed = wObj.startMs;
        }
        this._highlightActiveWord(this.elapsed);
      };

      utter.onend = () => {
        if (token !== this.speechToken) return;
        this.speechEnded = true;
        this.speechActiveWordIdx = this.activeWords.length;
        this._highlightActiveWord(this.sceneDuration);
      };

      utter.onerror = () => {
        if (token !== this.speechToken) return;
        this.speechEnded = true;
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
        this.frame.classList.remove('flip-in-active', 'fade-out');
        this.frame.classList.add('flip-out');
        window.setTimeout(() => {
          if (token !== this.runId) return;
          this.loadScene(targetIndex, false);
          this.frame.classList.remove('flip-out');
          this.frame.classList.add('flip-in-start');
          void this.frame.offsetWidth;
          this.frame.classList.remove('flip-in-start');
          this.frame.classList.add('flip-in-active');
          this.play();
          window.setTimeout(() => {
            if (token === this.runId) this.frame.classList.remove('flip-in-active');
          }, 360);
        }, 350);
      } else {
        this.frame.classList.remove('flip-out', 'flip-in-start', 'flip-in-active');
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
        this.audio.playbackRate = this.playbackRate;
        this.audio.muted = this.muted;
        this.audio.play().catch(() => {
          this.voiceMode = 'speechSynthesis' in window ? 'webspeech' : 'silent';
          this._updateVoiceBadge();
          this._startWebSpeechFallback(scene, this.speechWordCursor);
        });
      } else if (this.voiceMode === 'webspeech' && !this.muted) {
        if (window.speechSynthesis.paused && !this.speechEnded) {
          window.speechSynthesis.resume();
        } else if (this.speechEnded) {
          this._startWebSpeechFallback(scene, this.speechWordCursor);
        }
      }

      const tick = (now) => {
        if (!this.playing) return;
        const dt = Math.min(now - this.lastTs, 50);
        this.lastTs = now;

        // SINGLE MASTER CLOCK: lock elapsed directly to audio.currentTime while MP3 plays
        if (this.voiceMode === 'mp3' && mScene && !this.audioEnded && !this.audio.paused) {
          this.elapsed = this.audio.currentTime * 1000;
        } else {
          this.elapsed += dt * this.playbackRate;
        }

        this._stepCues(dt * this.playbackRate);
        this._highlightActiveWord(this.elapsed);
        this._updateHUD();

        const speechDone = this.voiceMode !== 'webspeech' || this.muted || this.speechEnded || this.elapsed > this.sceneDuration + 5000;
        if (this.elapsed >= this.sceneDuration && speechDone) {
          if (this.autoChk.checked && this.currentIndex < this.scenes.length - 1) {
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
      if (this.rafId !== null) {
        cancelAnimationFrame(this.rafId);
        this.rafId = null;
      }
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
      const pct = Math.min(100, (this.elapsed / Math.max(1, this.sceneDuration)) * 100);
      this.progressFill.style.width = `${pct}%`;
      this.progressThumb.style.left = `${pct}%`;
      this.progressTrack.setAttribute('aria-valuenow', String(Math.round(pct)));
      const cur = (Math.min(this.elapsed, this.sceneDuration) / 1000).toFixed(1).padStart(4, '0');
      const tot = (this.sceneDuration / 1000).toFixed(1).padStart(4, '0');
      this.timeEl.textContent = `${cur}s / ${tot}s`;
    }
  }

  document.addEventListener('DOMContentLoaded', () => {
    window.__ipcEngine = new AudioSyncTimelineEngine(SCENES);
  });
})();
