import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const EP = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly';
const FLOW_DIR = path.join(EP, 'assets', 'flow_images');
const SLIDES_DIR = path.join(EP, 'assets', 'slides_v2');
const HTML_DIR = path.join(EP, 'assets', 'html_v2');
const THUMB_DIR = path.join(EP, 'thumbnail');
fs.mkdirSync(SLIDES_DIR, { recursive: true });
fs.mkdirSync(HTML_DIR, { recursive: true });

const BROWSER = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
].find((p) => fs.existsSync(p));
if (!BROWSER) throw new Error('No Chromium browser found.');

const imgUrl = (name) => 'file:///' + path.join(FLOW_DIR, name).replace(/\\/g, '/').replace(/ /g, '%20');

const CSS = `
  * { box-sizing: border-box; margin: 0; padding: 0; }
  html, body {
    width: 1920px; height: 1080px; overflow: hidden;
    background: #0B1120; color: #F8FAFC;
    font-family: "Segoe UI", system-ui, -apple-system, Arial, sans-serif;
  }
  .photo-bg {
    position: absolute; inset: 0; width: 1920px; height: 1080px; object-fit: cover;
    transform: scale(1.02);
  }
  /* Subtle watermark corner mask in far bottom-right (keeps Flow framing clean & balanced) */
  .scrim-cinema {
    position: absolute; inset: 0;
    background:
      linear-gradient(180deg, rgba(7,11,20,0.68) 0%, rgba(7,11,20,0.12) 28%, rgba(7,11,20,0.10) 62%, rgba(7,11,20,0.88) 100%);
  }
  .scrim-data {
    position: absolute; inset: 0;
    background:
      linear-gradient(135deg, rgba(7,11,20,0.86) 0%, rgba(11,17,32,0.78) 55%, rgba(7,11,20,0.88) 100%);
    backdrop-filter: blur(2px);
  }
  .frame {
    position: relative; width: 1920px; height: 1080px;
    padding: 52px 80px 88px 80px;
    display: flex; flex-direction: column;
  }
  .topbar {
    display: flex; justify-content: space-between; align-items: center;
    padding-bottom: 16px; border-bottom: 1px solid rgba(248,250,252,0.18);
  }
  .brand {
    display: flex; align-items: center; gap: 14px;
    font-family: Consolas, "Courier New", monospace;
    font-size: 20px; letter-spacing: 2.5px; color: #F59E0B; font-weight: 700;
    text-shadow: 0 2px 12px rgba(0,0,0,0.75);
  }
  .brand-mark { width: 15px; height: 15px; background: #F59E0B; border-radius: 3px; }
  .pill {
    font-family: Consolas, monospace; font-size: 17px; letter-spacing: 1.5px;
    padding: 8px 18px; border-radius: 999px;
    border: 1.5px solid rgba(56,189,248,0.65);
    background: rgba(7,11,20,0.68); color: #7DD3FC; font-weight: 700;
  }
  .pill-amber { border-color: rgba(245,158,11,0.75); color: #FCD34D; }
  .lower-third {
    margin-top: auto; max-width: 1320px;
    border-left: 5px solid #F59E0B; padding: 10px 0 10px 28px;
    text-shadow: 0 3px 18px rgba(0,0,0,0.88);
  }
  .lower-third .k { font-family: Consolas, monospace; font-size: 20px; letter-spacing: 2.5px; color: #38BDF8; font-weight: 700; }
  .lower-third .h { font-size: 52px; font-weight: 800; line-height: 1.08; margin-top: 6px; }
  .lower-third .p { font-size: 26px; color: #E2E8F0; line-height: 1.35; margin-top: 8px; }
  .main { flex: 1; display: flex; flex-direction: column; justify-content: center; gap: 24px; }
  .kicker { font-family: Consolas, monospace; font-size: 20px; letter-spacing: 3px; color: #38BDF8; font-weight: 700; text-transform: uppercase; }
  h1.hero { font-size: 72px; line-height: 1.06; font-weight: 800; letter-spacing: -1.5px; max-width: 1520px; text-shadow: 0 4px 20px rgba(0,0,0,0.7); }
  h1.title { font-size: 54px; line-height: 1.1; font-weight: 800; letter-spacing: -1px; text-shadow: 0 4px 18px rgba(0,0,0,0.65); }
  .amber { color: #F59E0B; } .cyan { color: #38BDF8; } .muted { color: #CBD5E1; } .green { color: #34D399; } .red { color: #F87171; }
  .sub { font-size: 29px; line-height: 1.38; color: #E2E8F0; max-width: 1460px; }
  .grid-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 34px; align-items: stretch; }
  .grid-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 26px; align-items: stretch; }
  .card {
    background: rgba(11,17,32,0.82);
    border: 1.5px solid rgba(148,163,184,0.32);
    border-radius: 16px; padding: 30px 34px;
    box-shadow: 0 12px 36px rgba(0,0,0,0.45);
  }
  .card-amber { border-color: rgba(245,158,11,0.65); background: rgba(17,18,22,0.82); }
  .card-cyan { border-color: rgba(56,189,248,0.65); background: rgba(10,20,34,0.82); }
  .card-red { border-color: rgba(248,113,113,0.6); background: rgba(24,14,18,0.84); }
  .card h3 { font-size: 27px; margin-bottom: 12px; font-weight: 700; }
  .big-num { font-family: Consolas, monospace; font-size: 66px; font-weight: 800; line-height: 1; }
  .stat-label { font-size: 21px; color: #CBD5E1; margin-top: 10px; line-height: 1.35; }
  .footer {
    position: absolute; bottom: 28px; left: 80px; right: 80px;
    display: flex; justify-content: space-between; align-items: center;
    font-family: Consolas, monospace; font-size: 16px; color: #CBD5E1; letter-spacing: 1px;
    text-shadow: 0 2px 8px rgba(0,0,0,0.9);
  }
  .progress-track { width: 320px; height: 6px; background: rgba(248,250,252,0.22); border-radius: 4px; overflow: hidden; }
  .progress-fill { height: 100%; background: linear-gradient(90deg, #F59E0B, #38BDF8); }
`;

function cinemaSlide(chapterLabel, badge, pct, bgFile, kicker, headline, caption, srcNote) {
  return `<!doctype html><html><head><meta charset="utf-8"><style>${CSS}</style></head><body>
    <img class="photo-bg" src="${imgUrl(bgFile)}">
    <div class="scrim-cinema"></div>
    <div class="frame">
      <div class="topbar">
        <div class="brand"><div class="brand-mark"></div>THE BOTTLENECK LEDGER &middot; ${chapterLabel}</div>
        <div class="pill pill-amber">${badge}</div>
      </div>
      <div class="lower-third">
        <div class="k">${kicker}</div>
        <div class="h">${headline}</div>
        <div class="p">${caption}</div>
      </div>
    </div>
    <div class="footer">
      <span>SOURCE: ${srcNote}</span>
      <div style="display:flex;align-items:center;gap:14px;"><span>EP 01</span><div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div></div>
    </div>
  </body></html>`;
}

function dataSlide(chapterLabel, badge, badgeAmber, pct, bgFile, inner, srcNote) {
  return `<!doctype html><html><head><meta charset="utf-8"><style>${CSS}</style></head><body>
    <img class="photo-bg" src="${imgUrl(bgFile)}">
    <div class="scrim-data"></div>
    <div class="frame">
      <div class="topbar">
        <div class="brand"><div class="brand-mark"></div>THE BOTTLENECK LEDGER &middot; ${chapterLabel}</div>
        <div class="pill ${badgeAmber ? 'pill-amber' : ''}">${badge}</div>
      </div>
      <div class="main">${inner}</div>
    </div>
    <div class="footer">
      <span>SOURCE: ${srcNote}</span>
      <div style="display:flex;align-items:center;gap:14px;"><span>EP 01</span><div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div></div>
    </div>
  </body></html>`;
}

// 30 distinct visual beats across 10 chapters (~1 fresh visual every ~40s!)
const beats = [
  // CH 01 (124s -> 3 beats)
  { id: 'v2_s01_1', ch: 's01', html: cinemaSlide('CH 01 / 10', 'EPISODE 01 · AI INFRASTRUCTURE', 3, 'flow_01_datacenter.png', 'THE INVISIBLE CHOKEPOINT', 'Every AI Cluster Runs on <span class="amber">Engineered Glass</span>', 'Beneath every GPU rack sits a quiet century-old material bottleneck rarely mentioned in earnings calls.', 'TrendForce · Corning (Jan 2026) · Microsoft Research') },
  { id: 'v2_s01_2', ch: 's01', html: dataSlide('CH 01 / 10', 'THREE LAYERS OF GLASS', true, 7, 'flow_01_datacenter.png', `
      <div class="kicker">THE BOTTLENECK LEDGER · EPISODE 01</div>
      <h1 class="hero">The <span class="amber">Invisible Glass</span> Monopoly Inside Every AI Data Center</h1>
      <div class="grid-3" style="margin-top:16px;">
        <div class="card card-amber"><div class="big-num amber">~90%</div><div class="stat-label">Estimated global share of <strong>T-glass</strong> held by one Japanese maker (Nittobo)</div></div>
        <div class="card card-cyan"><div class="big-num cyan">$6B</div><div class="stat-label">Meta &times; Corning optical fiber deal announced <strong>January 2026</strong></div></div>
        <div class="card"><div class="big-num green">0.091</div><div class="stat-label">dB/km hollow-core loss &mdash; shattering the solid silica floor</div></div>
      </div>
    `, 'TrendForce · Yole Group · Corning (Jan 2026) · Microsoft Research') },
  { id: 'v2_s01_3', ch: 's01', html: cinemaSlide('CH 01 / 10', 'THREE GLASS FORMS', 10, 'flow_02_glass_macro.png', 'MATERIALS HIERARCHY', 'Cloth, Solid Silica &amp; <span class="cyan">Hollow Air</span>', 'From Fukushima weaving looms to vapor-deposition draw towers to microscopic air-core capillaries.', 'The Bottleneck Ledger Architecture Map') },

  // CH 02 (147s -> 3 beats)
  { id: 'v2_s02_1', ch: 's02', html: cinemaSlide('CH 02 / 10', 'FUKUSHIMA, JAPAN · 1923', 15, 'flow_03_fukushima_mill.png', 'HISTORICAL ORIGIN', 'A Silk-Spinning Mill in <span class="amber">Fukushima</span>', 'Nitto Boseki formally launched in 1923 — nobody imagined a textile firm would gate AI silicon.', 'Nitto Boseki Co., Ltd. (nittobo.co.jp)') },
  { id: 'v2_s02_2', ch: 's02', html: dataSlide('CH 02 / 10', '1923–2026 TIMELINE', true, 20, 'flow_03_fukushima_mill.png', `
      <div class="kicker">FROM SILK SPINNING TO AI SILICON</div>
      <h1 class="title">How a Century-Old Textile Mill Became an <span class="amber">AI Chokepoint</span></h1>
      <svg viewBox="0 0 1750 400" style="width:100%;height:400px;">
        <line x1="80" y1="200" x2="1670" y2="200" stroke="#475569" stroke-width="6"/>
        <line x1="80" y1="200" x2="1520" y2="200" stroke="#F59E0B" stroke-width="6"/>
        ${[
          { x: 140, y: '1923', t: 'Nitto Boseki', d: 'Fukushima silk & textiles' },
          { x: 470, y: '1938', t: 'Glass Fiber', d: 'Industrial fiber pioneer' },
          { x: 800, y: '1969', t: 'PCB Cloth', d: 'Electronic glass fabrics' },
          { x: 1130, y: '1984', t: 'T-Glass Launch', d: 'Ultra-low CTE specialty' },
          { x: 1460, y: '1998', t: 'NE-Glass', d: 'Low-Dk high-speed cloth' },
          { x: 1650, y: '2026', t: 'AI Bottleneck', d: 'Sold out → mid-2027' }
        ].map((n, i) => {
          const top = i % 2 === 0;
          const color = i >= 3 ? '#F59E0B' : '#38BDF8';
          return `<circle cx="${n.x}" cy="200" r="18" fill="#0B1120" stroke="${color}" stroke-width="5"/>
            <line x1="${n.x}" y1="${top ? 182 : 218}" x2="${n.x}" y2="${top ? 132 : 268}" stroke="${color}" stroke-width="2.5"/>
            <text x="${n.x}" y="${top ? 114 : 306}" text-anchor="middle" fill="${color}" font-family="Consolas" font-size="30" font-weight="800">${n.y}</text>
            <text x="${n.x}" y="${top ? 78 : 342}" text-anchor="middle" fill="#F8FAFC" font-size="24" font-weight="700">${n.t}</text>
            <text x="${n.x}" y="${top ? 42 : 374}" text-anchor="middle" fill="#CBD5E1" font-size="18">${n.d}</text>`;
        }).join('')}
      </svg>
    `, 'Nitto Boseki Co., Ltd. Corporate History (nittobo.co.jp)') },
  { id: 'v2_s02_3', ch: 's02', html: cinemaSlide('CH 02 / 10', 'T-GLASS & NE-GLASS', 24, 'flow_04_glass_loom.png', 'PRECISION WEAVING', 'Glass Spun <span class="amber">Thinner Than Hair</span>', 'Pivoting to glass fiber in 1938 laid the foundation for ultra-low-CTE T-glass (1984) and NE-glass (1998).', 'nittobo.co.jp · TrendForce') },

  // CH 03 (144s -> 4 beats, fixing s03_b label cleanly!)
  { id: 'v2_s03_1', ch: 's03', html: cinemaSlide('CH 03 / 10', 'THERMAL STRESS', 29, 'flow_05_gpu_thermal.png', 'MATERIALS PHYSICS', 'When Silicon Meets <span class="amber">Reflow Heat</span>', 'Large AI accelerator packages cycle between hot operating surges and cooling — tearing weak substrates apart.', 'ABF / Multi-Chip AI Packaging') },
  { id: 'v2_s03_2', ch: 's03', html: dataSlide('CH 03 / 10', 'DUAL-VIEW CTE DIAGRAM', true, 33, 'flow_05_gpu_thermal.png', `
      <div class="kicker">THERMAL EXPANSION MISMATCH (CTE)</div>
      <h1 class="title">The Warpage Trap Under <span class="amber">Reflow Heat</span></h1>
      <div class="grid-2" style="margin-top:8px;">
        <div class="card card-red">
          <h3 class="red">&#10007; Without T-Glass (Standard E-Glass)</h3>
          <svg viewBox="0 0 760 320" style="width:100%;height:320px;">
            <text x="20" y="34" fill="#CBD5E1" font-family="Consolas" font-size="20">SILICON EXPANDS SLOWLY · RESIN &amp; COPPER FAST</text>
            <path d="M90 124 Q380 189 670 124" fill="none" stroke="#94A3B8" stroke-width="28"/>
            <text x="380" y="102" text-anchor="middle" fill="#F8FAFC" font-size="20" font-weight="800">SILICON DIE + HBM</text>
            <path d="M55 190 Q380 285 705 190" fill="none" stroke="#F87171" stroke-width="46"/>
            <text x="380" y="244" text-anchor="middle" fill="#0B1120" font-size="20" font-weight="800">WARPED SUBSTRATE CORE</text>
            <circle cx="150" cy="172" r="14" fill="none" stroke="#FCA5A5" stroke-width="4"/>
            <circle cx="610" cy="172" r="14" fill="none" stroke="#FCA5A5" stroke-width="4"/>
            <text x="380" y="306" text-anchor="middle" fill="#FCA5A5" font-size="22" font-weight="700">SOLDER JOINT STRESS &amp; MICRO-CRACKS</text>
          </svg>
        </div>
        <div class="card card-cyan">
          <h3 class="cyan">&#10003; With Nittobo T-Glass Core</h3>
          <svg viewBox="0 0 760 320" style="width:100%;height:320px;">
            <text x="20" y="34" fill="#7DD3FC" font-family="Consolas" font-size="20">LOW-CTE GLASS REBAR PINS PACKAGE FLAT</text>
            <rect x="90" y="110" width="580" height="32" rx="4" fill="#CBD5E1"/>
            <text x="380" y="133" text-anchor="middle" fill="#0B1120" font-size="18" font-weight="800">SILICON DIE + HBM STACKS</text>
            <g fill="#F59E0B">${[130,210,290,370,450,530,610].map(x=>`<rect x="${x}" y="146" width="18" height="22"/>`).join('')}</g>
            <rect x="55" y="172" width="650" height="64" rx="6" fill="#1E3A5F" stroke="#38BDF8" stroke-width="3"/>
            <line x1="70" y1="204" x2="690" y2="204" stroke="#F59E0B" stroke-width="10" stroke-dasharray="18 10"/>
            <text x="380" y="266" text-anchor="middle" fill="#FDE68A" font-size="20" font-weight="700">T-GLASS WOVEN REINFORCEMENT SHEET</text>
            <text x="380" y="306" text-anchor="middle" fill="#34D399" font-size="22" font-weight="700">DIMENSIONALLY STABLE · HIGH YIELD</text>
          </svg>
        </div>
      </div>
    `, 'Materials Physics · ABF / Multi-Chip AI Packaging') },
  { id: 'v2_s03_3', ch: 's03', html: cinemaSlide('CH 03 / 10', 'SUBSTRATE CUTAWAY', 37, 'flow_06_substrate_cross.png', 'REBAR FOR SILICON', 'The Woven <span class="amber">Skeleton</span> Inside Blackwell &amp; Rubin', 'Buried inside ABF build-up layers, T-glass pins multi-chip substrates flat across extreme heat cycles.', 'Yole Group · Fusion Worldwide') },
  { id: 'v2_s03_4', ch: 's03', html: dataSlide('CH 03 / 10', 'CROSS-SECTION STACK', false, 40, 'flow_06_substrate_cross.png', `
      <div class="kicker">WHY BIGGER AI CHIPS MULTIPLY GLASS DEMAND</div>
      <h1 class="title">Inside an Advanced AI Accelerator Package</h1>
      <svg viewBox="0 0 1750 470" style="width:100%;height:470px;">
        <rect x="360" y="24" width="380" height="72" rx="6" fill="#334155" stroke="#94A3B8" stroke-width="3"/>
        <text x="550" y="69" text-anchor="middle" fill="#F8FAFC" font-size="26" font-weight="700">AI Compute Dies</text>
        <rect x="780" y="24" width="260" height="72" rx="6" fill="#1E293B" stroke="#38BDF8" stroke-width="3"/>
        <text x="910" y="69" text-anchor="middle" fill="#7DD3FC" font-size="24" font-weight="700">HBM Memory</text>
        <rect x="1080" y="24" width="260" height="72" rx="6" fill="#1E293B" stroke="#38BDF8" stroke-width="3"/>
        <text x="1210" y="69" text-anchor="middle" fill="#7DD3FC" font-size="24" font-weight="700">HBM Memory</text>
        <rect x="290" y="122" width="1120" height="58" rx="6" fill="rgba(148,163,184,0.25)" stroke="#CBD5E1" stroke-width="2.5"/>
        <text x="850" y="159" text-anchor="middle" fill="#F8FAFC" font-size="24" font-weight="700">Silicon Interposer / CoWoS Bridge Layer</text>
        <rect x="210" y="206" width="1280" height="68" rx="6" fill="rgba(56,189,248,0.20)" stroke="#38BDF8" stroke-width="2.5"/>
        <text x="850" y="249" text-anchor="middle" fill="#BAE6FD" font-size="25" font-weight="700">ABF Build-Up Layers (Ajinomoto Film + Copper Traces)</text>
        <!-- FIXED: clean spacing between title, dashed rebar line, and subtitle! -->
        <rect x="170" y="298" width="1360" height="114" rx="10" fill="rgba(245,158,11,0.24)" stroke="#F59E0B" stroke-width="4"/>
        <text x="850" y="336" text-anchor="middle" fill="#FDE68A" font-size="27" font-weight="800">NITTOBO T-GLASS CLOTH CORE (LOW-CTE SKELETON)</text>
        <line x1="210" y1="362" x2="1490" y2="362" stroke="#F59E0B" stroke-width="7" stroke-dasharray="22 14"/>
        <text x="850" y="397" text-anchor="middle" fill="#F8FAFC" font-size="20">~90% Single-Supplier Chokepoint &bull; Zero Acceptable Warp</text>
        <text x="850" y="454" text-anchor="middle" fill="#CBD5E1" font-family="Consolas" font-size="22">LARGER PACKAGE + MORE LAYERS = EXPONENTIALLY MORE T-GLASS PER GPU</text>
      </svg>
    `, 'Yole Group · Fusion Worldwide · Semiconductor Packaging Stack') },

  // CH 04 (142s -> 4 beats — VERIFIED EXACT FILES!)
  { id: 'v2_s04_1', ch: 's04', html: cinemaSlide('CH 04 / 10', 'FURNACE PHYSICS', 45, 'flow_08_silicon_fab.png', 'MARKET CHOKEPOINT', 'Sold Out Through <span class="amber">Mid-2027</span>', 'Continuous specialty glass furnaces and strict qualification cycles make rapid capacity expansion nearly impossible.', 'TrendForce · Yole Group · PublicNow') },
  { id: 'v2_s04_2', ch: 's04', html: dataSlide('CH 04 / 10', 'GLOBAL SHARE ESTIMATE', true, 49, 'flow_08_silicon_fab.png', `
      <div class="kicker">MARKET CONCENTRATION</div>
      <h1 class="title">Ninety Percent Through <span class="amber">One Specialist</span></h1>
      <div class="grid-2" style="margin-top:12px;">
        <div class="card">
          <h3>Estimated Global Market Share</h3>
          <svg viewBox="0 0 740 310" style="width:100%;height:310px;">
            <text x="10" y="45" fill="#F8FAFC" font-size="26" font-weight="700">T-Glass (Low-CTE Substrates)</text>
            <rect x="10" y="64" width="660" height="58" rx="8" fill="#1E293B"/>
            <rect x="10" y="64" width="594" height="58" rx="8" fill="#F59E0B"/>
            <text x="580" y="103" text-anchor="end" fill="#0B1120" font-family="Consolas" font-size="30" font-weight="800">~90% NITTOBO</text>
            <text x="680" y="103" fill="#CBD5E1" font-size="20">10%</text>
            <text x="10" y="186" fill="#F8FAFC" font-size="26" font-weight="700">NER-Glass (Low-Dk Networking)</text>
            <rect x="10" y="205" width="660" height="58" rx="8" fill="#1E293B"/>
            <rect x="10" y="205" width="429" height="58" rx="8" fill="#38BDF8"/>
            <text x="414" y="244" text-anchor="end" fill="#0B1120" font-family="Consolas" font-size="28" font-weight="800">60&ndash;70% NITTOBO</text>
            <text x="454" y="244" fill="#CBD5E1" font-size="20">Others</text>
          </svg>
        </div>
        <div class="card card-amber">
          <h3 class="amber">Why Relief Takes Until Mid-2027</h3>
          <ul style="font-size:24px;line-height:1.58;margin-left:28px;color:#F8FAFC;">
            <li>Continuous high-temp furnaces &mdash; zero overnight scale-up</li>
            <li>Zero-bubble filament drawing &amp; micron-clean weaving</li>
            <li>Months of substrate &amp; GPU reliability qualification</li>
            <li><strong>~&yen;15B</strong> Fukushima expansion + Taiwan lines underway</li>
            <li>Next-gen T-glass targeting <strong>~30% lower CTE</strong></li>
          </ul>
        </div>
      </div>
    `, 'TrendForce · Yole Group · PublicNow · Tom’s Hardware') },
  { id: 'v2_s04_3', ch: 's04', html: cinemaSlide('CH 04 / 10', 'PACKAGING CLEANROOM', 52, 'flow_09_cluster_fabric.png', 'THE ALLOCATION SQUEEZE', 'Locking Up <span class="cyan">Upstream Glass</span>', 'Leading AI chipmakers pre-booked capacity ahead of rivals, echoing the 2021 Ajinomoto ABF crunch.', 'Yole Group · Tom’s Hardware') },
  { id: 'v2_s04_4', ch: 's04', html: dataSlide('CH 04 / 10', 'SUPPLY CHAIN CASCADE', false, 55, 'flow_09_cluster_fabric.png', `
      <div class="kicker">SINGLE POINT OF FAILURE</div>
      <h1 class="title">How One Glass Yarn Throttles the Entire AI Stack</h1>
      <svg viewBox="0 0 1750 360" style="width:100%;height:360px;">
        ${[
          { x: 20, w: 320, c: '#F59E0B', h: 'UPSTREAM', t: 'Nittobo', s: 'Fukushima & Taiwan\n~90% T-Glass' },
          { x: 400, w: 320, c: '#38BDF8', h: 'SUBSTRATES', t: 'Ibiden / Unimicron', s: 'Nan Ya Plastics\nABF + T-Glass Core' },
          { x: 780, w: 320, c: '#A78BFA', h: 'PACKAGING', t: 'TSMC CoWoS', s: 'Blackwell / Rubin\nMulti-chip assembly' },
          { x: 1160, w: 280, c: '#F87171', h: 'SQUEEZE', t: 'Allocations', s: 'Nvidia pre-booked\nRivals fight scraps' },
          { x: 1495, w: 235, c: '#34D399', h: 'CHALLENGERS', t: 'Mid-2027+', s: 'Taiwan Glass\nUnitika / Nan Ya' }
        ].map((b, i) => `
          <rect x="${b.x}" y="55" width="${b.w}" height="240" rx="16" fill="rgba(11,17,32,0.88)" stroke="${b.c}" stroke-width="3"/>
          <text x="${b.x + 28}" y="108" fill="${b.c}" font-family="Consolas" font-size="20" font-weight="700">${b.h}</text>
          <text x="${b.x + 28}" y="164" fill="#F8FAFC" font-size="30" font-weight="800">${b.t}</text>
          <text x="${b.x + 28}" y="216" fill="#E2E8F0" font-size="22">${b.s.split('\n')[0]}</text>
          <text x="${b.x + 28}" y="250" fill="#CBD5E1" font-size="20">${b.s.split('\n')[1]}</text>
          ${i < 4 ? `<line x1="${b.x + b.w + 8}" y1="175" x2="${b.x + b.w + 48}" y2="175" stroke="#CBD5E1" stroke-width="4"/><polygon points="${b.x+b.w+44},165 ${b.x+b.w+56},175 ${b.x+b.w+44},185" fill="#CBD5E1"/>` : ''}
        `).join('')}
      </svg>
    `, 'Fusion Worldwide · Yole Group · Tom’s Hardware') },

  // CH 05 (93s -> 2 beats)
  { id: 'v2_s05_1', ch: 's05', html: cinemaSlide('CH 05 / 10', 'CLUSTER INTERCONNECT', 59, 'flow_01_datacenter.png', 'THE NETWORKING WALL', 'Beyond a Meter, <span class="cyan">Copper Loses</span> to Light', 'AI clusters stitch tens of thousands of GPUs into one distributed brain dominated by east-west optical traffic.', 'Network World · AI Cluster Architecture') },
  { id: 'v2_s05_2', ch: 's05', html: dataSlide('CH 05 / 10', 'NORTH-SOUTH → EAST-WEST', true, 63, 'flow_01_datacenter.png', `
      <div class="kicker">FROM CHIP TO CLUSTER</div>
      <h1 class="title">How AI Inverted <span class="cyan">Data Center Traffic</span></h1>
      <div class="grid-2">
        <div class="card">
          <h3 class="muted">Legacy Cloud: North&ndash;South Traffic</h3>
          <svg viewBox="0 0 740 310" style="width:100%;height:310px;">
            <rect x="270" y="20" width="200" height="58" rx="10" fill="#1E293B" stroke="#94A3B8" stroke-width="2.5"/>
            <text x="370" y="57" text-anchor="middle" fill="#F8FAFC" font-size="22" font-weight="700">USERS</text>
            <line x1="370" y1="78" x2="150" y2="210" stroke="#94A3B8" stroke-width="4"/>
            <line x1="370" y1="78" x2="370" y2="210" stroke="#94A3B8" stroke-width="4"/>
            <line x1="370" y1="78" x2="590" y2="210" stroke="#94A3B8" stroke-width="4"/>
            ${[80,300,520].map(x => `<rect x="${x}" y="210" width="140" height="72" rx="8" fill="#0B1120" stroke="#64748B" stroke-width="2.5"/><text x="${x+70}" y="255" text-anchor="middle" fill="#CBD5E1" font-size="20">Server</text>`).join('')}
          </svg>
        </div>
        <div class="card card-cyan">
          <h3 class="cyan">AI Clusters: Massive East&ndash;West Optical Fabric</h3>
          <svg viewBox="0 0 740 310" style="width:100%;height:310px;">
            ${[[110,90],[370,90],[630,90],[110,235],[370,235],[630,235]].map(([x,y],i,arr) =>
              arr.slice(i+1).map(([x2,y2]) => `<line x1="${x}" y1="${y}" x2="${x2}" y2="${y2}" stroke="#38BDF8" stroke-width="3" opacity="0.72"/>`).join('')
            ).join('')}
            ${[[110,90],[370,90],[630,90],[110,235],[370,235],[630,235]].map(([x,y]) =>
              `<rect x="${x-68}" y="${y-30}" width="136" height="60" rx="10" fill="#0B1120" stroke="#F59E0B" stroke-width="3"/><text x="${x}" y="${y+8}" text-anchor="middle" fill="#FDE68A" font-size="20" font-weight="700">GPU Rack</text>`
            ).join('')}
          </svg>
        </div>
      </div>
    `, 'Network World · AI Cluster Optical Interconnect Architecture') },

  // CH 06 (119s -> 2 beats)
  { id: 'v2_s06_1', ch: 's06', html: cinemaSlide('CH 06 / 10', 'CORNING · 1970 BREAKTHROUGH', 67, 'flow_10_ovd_tower.png', 'OUTSIDE VAPOR DEPOSITION', 'Drawing Hair-Thin Glass From <span class="amber">Incandescent Silica</span>', 'Maurer, Keck &amp; Schultz (1970) built the chemical-purity moat that birthed SMF-28 single-mode fiber.', 'Corning Optical History') },
  { id: 'v2_s06_2', ch: 's06', html: dataSlide('CH 06 / 10', 'OVD PREFORM PROCESS', true, 71, 'flow_11_corning_spools.png', `
      <div class="kicker">OUTSIDE VAPOR DEPOSITION (OVD)</div>
      <h1 class="title">Why You Can&rsquo;t Melt Beach Sand Into <span class="amber">AI Fiber</span></h1>
      <svg viewBox="0 0 1750 410" style="width:100%;height:410px;">
        <rect x="30" y="25" width="380" height="350" rx="16" fill="rgba(11,17,32,0.88)" stroke="#38BDF8" stroke-width="2.5"/>
        <text x="65" y="80" fill="#38BDF8" font-family="Consolas" font-size="22" font-weight="700">STEP 1 · VAPOR SOOT</text>
        <rect x="115" y="124" width="210" height="118" rx="59" fill="rgba(56,189,248,0.18)" stroke="#7DD3FC" stroke-width="3"/>
        <text x="220" y="191" text-anchor="middle" fill="#E0F2FE" font-size="22">Ultra-pure SiO2</text>
        <text x="65" y="308" fill="#E2E8F0" font-size="22">Layered soot deposited</text>
        <text x="65" y="340" fill="#CBD5E1" font-size="22">to exact index profile</text>

        <rect x="465" y="25" width="380" height="350" rx="16" fill="rgba(11,17,32,0.88)" stroke="#F59E0B" stroke-width="2.5"/>
        <text x="500" y="80" fill="#F59E0B" font-family="Consolas" font-size="22" font-weight="700">STEP 2 · SINTER PREFORM</text>
        <rect x="570" y="110" width="170" height="148" rx="22" fill="rgba(245,158,11,0.25)" stroke="#F59E0B" stroke-width="3"/>
        <text x="655" y="192" text-anchor="middle" fill="#FEF3C7" font-size="22" font-weight="700">GLASS ROD</text>
        <text x="500" y="308" fill="#E2E8F0" font-size="22">Dried of trace water</text>
        <text x="500" y="340" fill="#CBD5E1" font-size="22">&amp; sintered bubble-free</text>

        <rect x="900" y="25" width="380" height="350" rx="16" fill="rgba(11,17,32,0.88)" stroke="#FCD34D" stroke-width="2.5"/>
        <text x="935" y="80" fill="#FCD34D" font-family="Consolas" font-size="22" font-weight="700">STEP 3 · DRAW TOWER</text>
        <rect x="1065" y="104" width="50" height="68" fill="#F8FAFC"/>
        <polygon points="1065,172 1115,172 1094,242 1086,242" fill="#F59E0B"/>
        <line x1="1090" y1="242" x2="1090" y2="280" stroke="#38BDF8" stroke-width="4"/>
        <text x="935" y="308" fill="#E2E8F0" font-size="22">Pulled thinner than</text>
        <text x="935" y="340" fill="#CBD5E1" font-size="22">human hair w/ laser QC</text>

        <rect x="1335" y="25" width="390" height="350" rx="16" fill="rgba(11,17,32,0.88)" stroke="#34D399" stroke-width="2.5"/>
        <text x="1370" y="80" fill="#34D399" font-family="Consolas" font-size="22" font-weight="700">RESULT · SMF-28</text>
        <circle cx="1530" cy="188" r="74" fill="rgba(52,211,153,0.16)" stroke="#34D399" stroke-width="3"/>
        <circle cx="1530" cy="188" r="14" fill="#E0F2FE"/>
        <text x="1370" y="308" fill="#E2E8F0" font-size="22">Global single-mode</text>
        <text x="1370" y="340" fill="#CBD5E1" font-size="22">standard since 1970</text>
      </svg>
    `, 'Corning History (Maurer, Keck & Schultz, 1970) · OVD Process') },

  // CH 07 (88s -> 2 beats)
  { id: 'v2_s07_1', ch: 's07', html: cinemaSlide('CH 07 / 10', 'JANUARY 2026', 75, 'flow_12_silica_laser.png', 'HYPERSCALER LOCK-IN', 'Booking the Factory Floor <span class="amber">Years Ahead</span>', 'Meta signed up to $6B through 2030, expanding Corning’s Hickory, North Carolina optical hub by 15–20%.', 'Corning Press Release (Jan 2026) · Fortune') },
  { id: 'v2_s07_2', ch: 's07', html: dataSlide('CH 07 / 10', 'UP TO $6 BILLION DEAL', true, 78, 'flow_12_silica_laser.png', `
      <div class="kicker">HYPERSCALER CAPACITY LOCK-IN</div>
      <h1 class="title">Meta &times; Corning: The <span class="amber">Up-to-$6B</span> Glass Contract</h1>
      <div class="grid-3" style="margin-top:16px;">
        <div class="card card-amber"><div class="big-num amber">$6B</div><div class="stat-label">Multiyear commitment through end of decade for AI fiber &amp; connectivity</div></div>
        <div class="card card-cyan"><div class="big-num cyan">+15&ndash;20%</div><div class="stat-label">Capacity expansion anchored at Corning&rsquo;s <strong>Hickory, North Carolina</strong> plant</div></div>
        <div class="card"><div class="big-num green">2030</div><div class="stat-label">Hyperscalers locking up factory lines directly rather than spot buying</div></div>
      </div>
    `, 'Corning Press Release (Jan 2026) · Fortune · Fierce Network') },

  // CH 08 (207s -> 4 beats)
  { id: 'v2_s08_1', ch: 's08', html: cinemaSlide('CH 08 / 10', 'RAYLEIGH FLOOR', 82, 'flow_13_dnanf_macro.png', 'SOLID GLASS PHYSICS LIMIT', 'Solid Silica Hits <span class="red">~0.14 dB/km</span> &amp; Slows Light', 'At 1,550 nm, frozen density fluctuations scatter photons and silica’s refractive index delays light to ~5.0 μs/km.', 'Microsoft Research · Network World') },
  { id: 'v2_s08_2', ch: 's08', html: dataSlide('CH 08 / 10', 'SILICA vs. HOLLOW-CORE', false, 86, 'flow_13_dnanf_macro.png', `
      <div class="kicker">SOLID SILICA vs. HOLLOW-CORE DNANF</div>
      <h1 class="title">Guiding Light Through <span class="green">Pure Air</span> Instead of Glass</h1>
      <div class="grid-2" style="margin-top:8px;">
        <div class="card card-red">
          <h3 class="red">Legacy Solid Silica (SMF-28)</h3>
          <div class="big-num red" style="margin:12px 0;">~0.14 dB/km</div>
          <p class="stat-label" style="font-size:23px;color:#F8FAFC;">Rayleigh scattering floor at 1,550 nm</p>
          <div style="margin-top:24px;font-size:23px;color:#E2E8F0;">Refractive index: <strong>n &approx; 1.45</strong></div>
          <div style="margin-top:10px;font-size:23px;color:#E2E8F0;">Propagation delay: <strong class="red">~5.0 &mu;s / km</strong></div>
        </div>
        <div class="card" style="border-color:#34D399;background:rgba(8,26,22,0.84);">
          <h3 class="green">Microsoft DNANF Hollow-Core Fiber</h3>
          <div class="big-num green" style="margin:12px 0;">0.091 dB/km</div>
          <p class="stat-label" style="font-size:23px;color:#F8FAFC;">&lt;0.2 dB/km across 66 THz bandwidth</p>
          <div style="margin-top:24px;font-size:23px;color:#E2E8F0;">Speed vs silica: <strong class="green">+30% to +47% faster</strong></div>
          <div style="margin-top:10px;font-size:23px;color:#E2E8F0;">Latency: <strong class="green">~3.3&ndash;3.5 &mu;s/km (&minus;33%)</strong></div>
        </div>
      </div>
    `, 'Microsoft Research · Azure Fiber · Network World') },
  { id: 'v2_s08_3', ch: 's08', html: cinemaSlide('CH 08 / 10', 'DNANF HOLLOW-CORE', 89, 'flow_14_ledger_trio.png', 'AIR-GUIDED PHOTONS', 'Five Glass Petals <span class="green">Caging Pure Air</span>', 'Microsoft’s acquisition of Lumenisity unlocked DNANF — 27× lower loss than early commercial hollow-core designs.', 'Microsoft Research · arXiv') },
  { id: 'v2_s08_4', ch: 's08', html: dataSlide('CH 08 / 10', 'INDUSTRIAL SCALE-UP', true, 92, 'flow_14_ledger_trio.png', `
      <div class="kicker">DOUBLE NESTED ANTIRESONANT NODELESS FIBER</div>
      <h1 class="title">How Five Paper-Thin Glass Petals <span class="cyan">Cage a Laser in Air</span></h1>
      <div class="grid-2" style="align-items:center;">
        <svg viewBox="0 0 600 430" style="width:100%;height:430px;">
          <circle cx="300" cy="215" r="192" fill="rgba(11,17,32,0.86)" stroke="#38BDF8" stroke-width="8"/>
          ${[0,72,144,216,288].map((deg)=>{
            const rad=(deg-90)*Math.PI/180;
            return `<circle cx="${300+Math.cos(rad)*114}" cy="${215+Math.sin(rad)*114}" r="57" fill="none" stroke="#34D399" stroke-width="5"/>
                    <circle cx="${300+Math.cos(rad)*132}" cy="${215+Math.sin(rad)*132}" r="35" fill="none" stroke="#34D399" stroke-width="3.5"/>
                    <circle cx="${300+Math.cos(rad)*148}" cy="${215+Math.sin(rad)*148}" r="18" fill="none" stroke="#34D399" stroke-width="2.5"/>`;
          }).join('')}
          <circle cx="300" cy="215" r="46" fill="rgba(56,189,248,0.28)" stroke="#E0F2FE" stroke-width="3"/>
          <circle cx="300" cy="215" r="18" fill="#E0F2FE"/>
          <text x="300" y="222" text-anchor="middle" fill="#0B1120" font-family="Consolas" font-size="14" font-weight="800">AIR</text>
        </svg>
        <div class="card">
          <h3 class="amber">Key Verified Breakthroughs</h3>
          <ul style="font-size:25px;line-height:1.6;margin-left:28px;color:#F8FAFC;">
            <li>Early Lumenisity HCF loss: <strong>~2.5 dB/km</strong></li>
            <li>Microsoft Research DNANF: <strong>0.091 dB/km</strong> (27&times; lower!)</li>
            <li>Shaves <strong>&gt;1.5 ms</strong> per 1,000 km link</li>
            <li>Industrial partners: <strong>Corning &amp; Heraeus Covantics</strong></li>
          </ul>
        </div>
      </div>
    `, 'Microsoft Research · Lumenisity · Fiber Infrastructure') },

  // CH 09 (91s -> 2 beats)
  { id: 'v2_s09_1', ch: 's09', html: cinemaSlide('CH 09 / 10', 'THREE-LAYER SUMMARY', 94, 'flow_15_transformer.png', 'COMPARATIVE VERDICT', 'One Material. <span class="amber">Three Strategic Chokepoints.</span>', 'Woven substrate cloth, synthetic vapor-deposited preforms, and suspended hollow air capillaries.', 'The Bottleneck Ledger Synthesis') },
  { id: 'v2_s09_2', ch: 's09', html: dataSlide('CH 09 / 10', 'BOTTLENECK SCORECARD', true, 96, 'flow_15_transformer.png', `
      <div class="kicker">COMPARATIVE VERDICT</div>
      <h1 class="title">The Bottleneck Ledger Scorecard</h1>
      <table style="width:100%;border-collapse:collapse;font-size:23px;margin-top:14px;">
        <thead><tr style="background:rgba(30,41,59,0.92);color:#FCD34D;">
          <th style="padding:20px;text-align:left;border:1px solid #475569;">Glass Layer</th>
          <th style="padding:20px;text-align:left;border:1px solid #475569;">Key Chokepoint</th>
          <th style="padding:20px;text-align:left;border:1px solid #475569;">Relief Window</th>
          <th style="padding:20px;text-align:center;border:1px solid #475569;">Severity</th>
        </tr></thead>
        <tbody>
          <tr style="background:rgba(11,17,32,0.88);"><td style="padding:22px;border:1px solid #475569;"><strong class="amber">Nittobo T-Glass Cloth</strong></td><td style="padding:22px;border:1px solid #475569;">~90% share · low-CTE ABF core</td><td style="padding:22px;border:1px solid #475569;">Mid-2027+ (&yen;15B Fukushima)</td><td style="padding:22px;text-align:center;border:1px solid #475569;font-family:Consolas;font-size:32px;font-weight:800;color:#F87171;">9.4 / 10</td></tr>
          <tr style="background:rgba(15,23,42,0.88);"><td style="padding:22px;border:1px solid #475569;"><strong class="green">Hollow-Core DNANF</strong></td><td style="padding:22px;border:1px solid #475569;">Sub-micron suspended air tubes</td><td style="padding:22px;border:1px solid #475569;">Scaling w/ Corning &amp; Heraeus</td><td style="padding:22px;text-align:center;border:1px solid #475569;font-family:Consolas;font-size:32px;font-weight:800;color:#F59E0B;">8.6 / 10</td></tr>
          <tr style="background:rgba(11,17,32,0.88);"><td style="padding:22px;border:1px solid #475569;"><strong class="cyan">OVD Silica Preforms</strong></td><td style="padding:22px;border:1px solid #475569;">Multi-decade vapor-deposition moat</td><td style="padding:22px;border:1px solid #475569;">$6B Meta&ndash;Corning &rarr; 2030</td><td style="padding:22px;text-align:center;border:1px solid #475569;font-family:Consolas;font-size:32px;font-weight:800;color:#38BDF8;">8.2 / 10</td></tr>
        </tbody>
      </table>
    `, 'The Bottleneck Ledger Composite Analysis (2026-12-29)') },

  // CH 10 (74s -> 2 beats)
  { id: 'v2_s10_1', ch: 's10', html: cinemaSlide('CH 10 / 10', 'CLOSING THESIS', 98, 'flow_01_datacenter.png', 'THE PHYSICAL CEILING', 'Software Looks Weightless.<br><span class="amber">Its Ceiling Is Made of Glass.</span>', 'Every AI milestone still rides on materials scientists controlling atoms, heat, and empty corridors of air.', 'The Bottleneck Ledger · Episode 01') },
  { id: 'v2_s10_2', ch: 's10', html: cinemaSlide('CH 10 / 10', 'UP NEXT · EPISODE 02', 100, 'flow_thumb_bg.png', 'NEXT ON THE BOTTLENECK LEDGER', 'Why Nobody Can Build a Cheap <span class="amber">Power Grid Transformer</span>', 'Following the physical ceiling one layer further down — into copper, grain-oriented steel, and multi-year grid queues.', 'The Bottleneck Ledger · Subscribe for Ep 02') }
];

function renderShot(htmlPath, pngPath, w, h) {
  const url = 'file:///' + htmlPath.replace(/\\/g, '/').replace(/ /g, '%20');
  execFileSync(BROWSER, [
    '--headless=new', '--disable-gpu', '--hide-scrollbars',
    `--window-size=${w},${h}`, `--screenshot=${pngPath}`, url
  ], { stdio: 'ignore', timeout: 45000 });
}

for (const b of beats) {
  const hp = path.join(HTML_DIR, `${b.id}.html`);
  const pp = path.join(SLIDES_DIR, `${b.id}.png`);
  fs.writeFileSync(hp, b.html, 'utf8');
  renderShot(hp, pp, 1920, 1080);
  console.log(`Rendered v2 beat: ${b.id}.png (${(fs.statSync(pp).size/1024).toFixed(1)} KB)`);
}

// Upgraded photoreal Flow-backed 1280x720 Thumbnail!
const thumbHtml = `<!doctype html><html><head><meta charset="utf-8"><style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  html, body { width: 1280px; height: 720px; overflow: hidden; background: #070B14; font-family: "Segoe UI", Impact, Arial, sans-serif; color: #fff; }
  img.bg { position: absolute; inset: 0; width: 1280px; height: 720px; object-fit: cover; }
  .scrim { position: absolute; inset: 0; background: linear-gradient(90deg, rgba(5,8,16,0.92) 0%, rgba(5,8,16,0.72) 42%, rgba(5,8,16,0.08) 72%, rgba(5,8,16,0.22) 100%); }
  .label { position: absolute; top: 44px; left: 50px; background: #F59E0B; color: #070B14; padding: 9px 20px; font-family: Consolas, monospace; font-size: 23px; font-weight: 900; letter-spacing: 2px; border-radius: 6px; box-shadow: 0 6px 24px rgba(0,0,0,0.6); }
  .title { position: absolute; top: 126px; left: 50px; width: 650px; font-size: 112px; font-weight: 900; line-height: 0.94; letter-spacing: -2px; text-shadow: 0 8px 34px rgba(0,0,0,0.95); }
  .sub { position: absolute; bottom: 52px; left: 50px; font-family: Consolas, monospace; font-size: 32px; font-weight: 800; color: #38BDF8; background: rgba(7,11,20,0.88); border: 2.5px solid #38BDF8; padding: 10px 22px; border-radius: 8px; }
</style></head><body>
  <img class="bg" src="${imgUrl('flow_06_substrate_cross.png')}" style="object-position: 85% center;">
  <div class="scrim" style="background: linear-gradient(90deg, rgba(5,8,16,0.95) 0%, rgba(5,8,16,0.82) 38%, rgba(5,8,16,0.12) 66%, rgba(5,8,16,0.18) 100%);"></div>
  <div class="label">THE 90% MONOPOLY</div>
  <div class="title">AI RUNS<br>ON <span style="color:#F59E0B;">GLASS.</span></div>
  <div class="sub">$6B CHOKEPOINT</div>
</body></html>`;
const thp = path.join(HTML_DIR, 'thumb_v2.html');
const tpp = path.join(THUMB_DIR, 'ep01_thumbnail_v2_flow_1280x720.png');
fs.writeFileSync(thp, thumbHtml, 'utf8');
renderShot(thp, tpp, 1280, 720);
console.log(`Rendered v2 Flow Thumbnail: ep01_thumbnail_v2_flow_1280x720.png (${(fs.statSync(tpp).size/1024).toFixed(1)} KB)`);

// Save beat map JSON for assemble_video_v2.py
const beatMap = {};
for (const b of beats) {
  (beatMap[b.ch] ||= []).push(`${b.id}.png`);
}
fs.writeFileSync(path.join(SLIDES_DIR, 'beat_map.json'), JSON.stringify(beatMap, null, 2), 'utf8');
console.log(`=== ALL ${beats.length} v2 BEATS + FLOW THUMBNAIL COMPLETE ===`);
