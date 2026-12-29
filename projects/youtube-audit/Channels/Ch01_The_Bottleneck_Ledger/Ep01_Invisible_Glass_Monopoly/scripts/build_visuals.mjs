import fs from 'node:fs';
import path from 'node:path';
import { execFileSync } from 'node:child_process';

const EP = 'C:\\Users\\Madhu Sanjay\\.gemini\\antigravity\\scratch\\YouTube_Audit\\Channels\\Ch01_The_Bottleneck_Ledger\\Ep01_Invisible_Glass_Monopoly';
const SLIDES_DIR = path.join(EP, 'assets', 'slides');
const HTML_DIR = path.join(EP, 'assets', 'html');
const THUMB_DIR = path.join(EP, 'thumbnail');
fs.mkdirSync(SLIDES_DIR, { recursive: true });
fs.mkdirSync(HTML_DIR, { recursive: true });
fs.mkdirSync(THUMB_DIR, { recursive: true });

const BROWSER = [
  'C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe',
  'C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe'
].find((p) => fs.existsSync(p));
if (!BROWSER) throw new Error('No Chromium browser found.');

const CSS = `
  * { box-sizing: border-box; margin: 0; padding: 0; }
  html, body {
    width: 1920px; height: 1080px; overflow: hidden;
    background: #0B1120; color: #F8FAFC;
    font-family: "Segoe UI", system-ui, -apple-system, Arial, sans-serif;
  }
  .bg-grid {
    position: absolute; inset: 0;
    background-image:
      radial-gradient(circle at 78% 28%, rgba(56,189,248,0.10), transparent 44%),
      radial-gradient(circle at 22% 76%, rgba(245,158,11,0.09), transparent 48%),
      linear-gradient(rgba(148,163,184,0.05) 1px, transparent 1px),
      linear-gradient(90deg, rgba(148,163,184,0.05) 1px, transparent 1px);
    background-size: 100% 100%, 100% 100%, 64px 64px, 64px 64px;
  }
  .frame {
    position: relative; width: 1920px; height: 1080px;
    padding: 58px 84px 96px 84px;
    display: flex; flex-direction: column;
  }
  .topbar {
    display: flex; justify-content: space-between; align-items: center;
    padding-bottom: 18px; border-bottom: 1px solid rgba(148,163,184,0.22);
  }
  .brand {
    display: flex; align-items: center; gap: 14px;
    font-family: Consolas, "Courier New", monospace;
    font-size: 20px; letter-spacing: 2.5px; color: #F59E0B; font-weight: 700;
  }
  .brand-mark { width: 16px; height: 16px; background: #F59E0B; border-radius: 3px; }
  .pill {
    font-family: Consolas, "Courier New", monospace;
    font-size: 18px; letter-spacing: 1.5px;
    padding: 8px 18px; border-radius: 999px;
    border: 1.5px solid rgba(56,189,248,0.55);
    background: rgba(56,189,248,0.10); color: #7DD3FC; font-weight: 600;
  }
  .pill-amber { border-color: rgba(245,158,11,0.65); background: rgba(245,158,11,0.12); color: #FCD34D; }
  .main { flex: 1; display: flex; flex-direction: column; justify-content: center; gap: 28px; }
  .kicker {
    font-family: Consolas, monospace; font-size: 20px; letter-spacing: 3px;
    color: #38BDF8; font-weight: 700; text-transform: uppercase;
  }
  h1.hero { font-size: 74px; line-height: 1.07; font-weight: 800; letter-spacing: -1.5px; max-width: 1500px; }
  h1.title { font-size: 56px; line-height: 1.1; font-weight: 800; letter-spacing: -1px; }
  .amber { color: #F59E0B; } .cyan { color: #38BDF8; } .muted { color: #94A3B8; } .green { color: #34D399; } .red { color: #F87171; }
  .sub { font-size: 30px; line-height: 1.38; color: #CBD5E1; max-width: 1450px; }
  .grid-2 { display: grid; grid-template-columns: 1fr 1fr; gap: 36px; align-items: stretch; }
  .grid-3 { display: grid; grid-template-columns: repeat(3, 1fr); gap: 28px; align-items: stretch; }
  .card {
    background: rgba(17,24,39,0.88);
    border: 1.5px solid rgba(148,163,184,0.22);
    border-radius: 16px; padding: 34px 36px;
  }
  .card-amber { border-color: rgba(245,158,11,0.55); background: rgba(245,158,11,0.06); }
  .card-cyan { border-color: rgba(56,189,248,0.55); background: rgba(56,189,248,0.06); }
  .card-red { border-color: rgba(248,113,113,0.5); background: rgba(248,113,113,0.06); }
  .card h3 { font-size: 28px; margin-bottom: 14px; font-weight: 700; }
  .big-num { font-family: Consolas, monospace; font-size: 68px; font-weight: 800; line-height: 1; }
  .stat-label { font-size: 22px; color: #94A3B8; margin-top: 10px; line-height: 1.35; }
  .footer {
    position: absolute; bottom: 32px; left: 84px; right: 84px;
    display: flex; justify-content: space-between; align-items: center;
    font-family: Consolas, monospace; font-size: 16px; color: #64748B; letter-spacing: 1px;
  }
  .progress-track { width: 320px; height: 6px; background: rgba(148,163,184,0.2); border-radius: 4px; overflow: hidden; }
  .progress-fill { height: 100%; background: linear-gradient(90deg, #F59E0B, #38BDF8); }
`;

function pageHtml(chapterLabel, badge, badgeAmber, pct, inner, sourceNote) {
  return `<!doctype html><html><head><meta charset="utf-8"><style>${CSS}</style></head><body>
  <div class="bg-grid"></div>
  <div class="frame">
    <div class="topbar">
      <div class="brand"><div class="brand-mark"></div>THE BOTTLENECK LEDGER &middot; ${chapterLabel}</div>
      <div class="pill ${badgeAmber ? 'pill-amber' : ''}">${badge}</div>
    </div>
    <div class="main">${inner}</div>
  </div>
  <div class="footer">
    <span>SOURCE: ${sourceNote}</span>
    <div style="display:flex;align-items:center;gap:14px;">
      <span>EP 01</span>
      <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
    </div>
  </div>
</body></html>`;
}

// 10 chapters x 2 distinct editorial slides = 20 Full HD 1920x1080 slides (smooth chapter visual progression!)
const slides = [
  // CH 01
  {
    id: 's01_a',
    html: pageHtml('CH 01 / 10', 'EPISODE 01 · MATERIALS CHOKEPOINT', true, 5, `
      <div class="kicker">HIDDEN INFRASTRUCTURE DOCUMENTARY</div>
      <h1 class="hero">The <span class="amber">Invisible Glass</span> Monopoly Inside Every AI Data Center</h1>
      <p class="sub">Everyone watches GPUs, fabs, and power grids. Almost nobody tracks the two engineered glass technologies quietly setting the physical ceiling of artificial intelligence.</p>
      <div class="grid-3" style="margin-top:16px;">
        <div class="card card-amber"><div class="big-num amber">~90%</div><div class="stat-label">Estimated global share of <strong>T-glass</strong> held by one Japanese maker (Nittobo)</div></div>
        <div class="card card-cyan"><div class="big-num cyan">$6B</div><div class="stat-label">Meta &times; Corning optical fiber deal announced <strong>January 2026</strong></div></div>
        <div class="card"><div class="big-num green">0.091</div><div class="stat-label">dB/km hollow-core loss &mdash; shattering the solid silica floor</div></div>
      </div>
    `, 'TrendForce · Yole Group · Corning (Jan 2026) · Microsoft Research')
  },
  {
    id: 's01_b',
    html: pageHtml('CH 01 / 10', 'THREE LAYERS OF GLASS', false, 10, `
      <div class="kicker">TODAY&rsquo;S ARCHITECTURE MAP</div>
      <h1 class="title">Not Window Glass. Three Ultra-Specialized Engineering Monopolies.</h1>
      <svg viewBox="0 0 1750 470" style="width:100%;height:470px;margin-top:10px;">
        <rect x="20" y="30" width="510" height="400" rx="18" fill="#111827" stroke="#F59E0B" stroke-width="3"/>
        <text x="58" y="88" fill="#F59E0B" font-family="Consolas" font-size="22" font-weight="700">LAYER 01 · INSIDE THE CHIP</text>
        <text x="58" y="138" fill="#F8FAFC" font-size="36" font-weight="800">Nittobo T-Glass Cloth</text>
        <g transform="translate(58,175)">
          <rect width="430" height="150" rx="10" fill="#0B1120" stroke="#334155" stroke-width="2"/>
          <path d="M20 35 H410 M20 75 H410 M20 115 H410" stroke="#F59E0B" stroke-width="4" opacity="0.85"/>
          <path d="M60 15 V135 M130 15 V135 M200 15 V135 M270 15 V135 M340 15 V135" stroke="#FCD34D" stroke-width="4" opacity="0.65"/>
        </g>
        <text x="58" y="378" fill="#CBD5E1" font-size="24">Prevents AI GPU substrates warping</text>

        <path d="M542 230 H608" stroke="#94A3B8" stroke-width="4" stroke-dasharray="8 8"/>
        <polygon points="608,218 632,230 608,242" fill="#94A3B8"/>

        <rect x="640" y="30" width="510" height="400" rx="18" fill="#111827" stroke="#38BDF8" stroke-width="3"/>
        <text x="678" y="88" fill="#38BDF8" font-family="Consolas" font-size="22" font-weight="700">LAYER 02 · BETWEEN RACKS</text>
        <text x="678" y="138" fill="#F8FAFC" font-size="36" font-weight="800">Corning OVD Preforms</text>
        <g transform="translate(678,175)">
          <rect width="430" height="150" rx="10" fill="#0B1120" stroke="#334155" stroke-width="2"/>
          <rect x="40" y="45" width="350" height="60" rx="30" fill="rgba(56,189,248,0.18)" stroke="#38BDF8" stroke-width="3"/>
          <line x1="65" y1="75" x2="365" y2="75" stroke="#E0F2FE" stroke-width="6"/>
        </g>
        <text x="678" y="378" fill="#CBD5E1" font-size="24">Ultra-pure silica SMF-28 clusters</text>

        <path d="M1162 230 H1228" stroke="#94A3B8" stroke-width="4" stroke-dasharray="8 8"/>
        <polygon points="1228,218 1252,230 1228,242" fill="#94A3B8"/>

        <rect x="1260" y="30" width="470" height="400" rx="18" fill="#111827" stroke="#34D399" stroke-width="3"/>
        <text x="1298" y="88" fill="#34D399" font-family="Consolas" font-size="22" font-weight="700">LAYER 03 · NEXT FRONTIER</text>
        <text x="1298" y="138" fill="#F8FAFC" font-size="36" font-weight="800">Hollow-Core DNANF</text>
        <g transform="translate(1298,175)">
          <rect width="390" height="150" rx="10" fill="#0B1120" stroke="#334155" stroke-width="2"/>
          <circle cx="195" cy="75" r="56" fill="none" stroke="#34D399" stroke-width="4"/>
          <circle cx="195" cy="36" r="16" fill="none" stroke="#34D399" stroke-width="2.5"/>
          <circle cx="232" cy="63" r="16" fill="none" stroke="#34D399" stroke-width="2.5"/>
          <circle cx="218" cy="107" r="16" fill="none" stroke="#34D399" stroke-width="2.5"/>
          <circle cx="172" cy="107" r="16" fill="none" stroke="#34D399" stroke-width="2.5"/>
          <circle cx="158" cy="63" r="16" fill="none" stroke="#34D399" stroke-width="2.5"/>
          <circle cx="195" cy="75" r="10" fill="#E0F2FE"/>
        </g>
        <text x="1298" y="378" fill="#CBD5E1" font-size="24">Guides light through pure air (~33% faster)</text>
      </svg>
    `, 'The Bottleneck Ledger Synthesis · Primary Specs')
  },
  // CH 02
  {
    id: 's02_a',
    html: pageHtml('CH 02 / 10', 'FUKUSHIMA, JAPAN · 1923–2026', true, 20, `
      <div class="kicker">FROM SILK SPINNING TO AI SILICON</div>
      <h1 class="title">How a Century-Old Textile Mill Became an <span class="amber">AI Chokepoint</span></h1>
      <svg viewBox="0 0 1750 420" style="width:100%;height:420px;">
        <line x1="80" y1="210" x2="1670" y2="210" stroke="#334155" stroke-width="6"/>
        <line x1="80" y1="210" x2="1520" y2="210" stroke="#F59E0B" stroke-width="6"/>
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
          return `
            <circle cx="${n.x}" cy="210" r="18" fill="#0B1120" stroke="${color}" stroke-width="5"/>
            <line x1="${n.x}" y1="${top ? 192 : 228}" x2="${n.x}" y2="${top ? 140 : 280}" stroke="${color}" stroke-width="2.5"/>
            <text x="${n.x}" y="${top ? 122 : 316}" text-anchor="middle" fill="${color}" font-family="Consolas" font-size="30" font-weight="800">${n.y}</text>
            <text x="${n.x}" y="${top ? 86 : 352}" text-anchor="middle" fill="#F8FAFC" font-size="24" font-weight="700">${n.t}</text>
            <text x="${n.x}" y="${top ? 42 : 386}" text-anchor="middle" fill="#94A3B8" font-size="18">${n.d.split('\n')[0]}</text>
          `;
        }).join('')}
      </svg>
    `, 'Nitto Boseki Co., Ltd. Corporate History (nittobo.co.jp)')
  },
  {
    id: 's02_b',
    html: pageHtml('CH 02 / 10', 'E-GLASS vs T-GLASS vs NE-GLASS', false, 26, `
      <div class="kicker">SPECIALTY FORMULATIONS</div>
      <h1 class="title">Why Ordinary Fiberglass Fails Inside Modern AI Hardware</h1>
      <div class="grid-3">
        <div class="card">
          <h3 class="muted">Standard E-Glass</h3>
          <p class="stat-label" style="font-size:24px;color:#CBD5E1;">Commodity recipe used in consumer electronics, laptops &amp; low-speed boards.</p>
          <hr style="border:none;border-top:1px solid #334155;margin:22px 0;">
          <div style="font-size:22px;color:#94A3B8;">CTE: <span class="red"><strong>Higher</strong></span></div>
          <div style="font-size:22px;color:#94A3B8;margin-top:10px;">AI Package Fit: <span class="red"><strong>Warps / Cracks</strong></span></div>
        </div>
        <div class="card card-amber">
          <h3 class="amber">Nittobo T-Glass (1984)</h3>
          <p class="stat-label" style="font-size:24px;color:#F8FAFC;">High-silica, alumina-rich specialty yarn woven as structural skeleton inside ABF substrates.</p>
          <hr style="border:none;border-top:1px solid rgba(245,158,11,0.35);margin:22px 0;">
          <div style="font-size:22px;color:#FDE68A;">CTE: <strong>Ultra-Low (~30% lower next-gen)</strong></div>
          <div style="font-size:22px;color:#FDE68A;margin-top:10px;">Global Share: <strong>~90%</strong></div>
        </div>
        <div class="card card-cyan">
          <h3 class="cyan">Nittobo NE / NER-Glass (1998+)</h3>
          <p class="stat-label" style="font-size:24px;color:#F8FAFC;">Tuned for low dielectric constant &amp; low signal loss in high-speed AI server switches.</p>
          <hr style="border:none;border-top:1px solid rgba(56,189,248,0.35);margin:22px 0;">
          <div style="font-size:22px;color:#BAE6FD;">Signal Loss: <strong>Ultra-Low Dk/Df</strong></div>
          <div style="font-size:22px;color:#BAE6FD;margin-top:10px;">Global Share: <strong>~60&ndash;70%</strong></div>
        </div>
      </div>
    `, 'nittobo.co.jp · TrendForce · Yole Group')
  },
  // CH 03
  {
    id: 's03_a',
    html: pageHtml('CH 03 / 10', 'DUAL-VIEW PHYSICS DIAGRAM', true, 34, `
      <div class="kicker">THERMAL EXPANSION MISMATCH (CTE)</div>
      <h1 class="title">The Warpage Trap Under <span class="amber">Reflow Heat</span></h1>
      <div class="grid-2" style="margin-top:10px;">
        <div class="card card-red">
          <h3 class="red">&#10007; Without T-Glass (Standard E-Glass)</h3>
          <svg viewBox="0 0 760 320" style="width:100%;height:320px;">
            <text x="20" y="34" fill="#94A3B8" font-family="Consolas" font-size="20">SILICON EXPANDS SLOWLY · RESIN &amp; COPPER EXPAND FAST</text>
            <path d="M90 120 Q380 185 670 120" fill="none" stroke="#94A3B8" stroke-width="28"/>
            <text x="380" y="102" text-anchor="middle" fill="#F8FAFC" font-size="20" font-weight="800">SILICON DIE + HBM</text>
            <path d="M55 188 Q380 285 705 188" fill="none" stroke="#F87171" stroke-width="46"/>
            <text x="380" y="242" text-anchor="middle" fill="#0B1120" font-size="20" font-weight="800">WARPED SUBSTRATE CORE</text>
            <circle cx="150" cy="170" r="14" fill="none" stroke="#FCA5A5" stroke-width="4"/>
            <circle cx="610" cy="170" r="14" fill="none" stroke="#FCA5A5" stroke-width="4"/>
            <text x="380" y="305" text-anchor="middle" fill="#FCA5A5" font-size="22" font-weight="700">SOLDER JOINT STRESS &amp; MICRO-CRACKS</text>
          </svg>
        </div>
        <div class="card card-cyan">
          <h3 class="cyan">&#10003; With Nittobo T-Glass Core</h3>
          <svg viewBox="0 0 760 320" style="width:100%;height:320px;">
            <text x="20" y="34" fill="#7DD3FC" font-family="Consolas" font-size="20">LOW-CTE GLASS REBAR PINS THE PACKAGE FLAT</text>
            <rect x="90" y="110" width="580" height="32" rx="4" fill="#CBD5E1"/>
            <text x="380" y="133" text-anchor="middle" fill="#0B1120" font-size="18" font-weight="800">SILICON DIE + HBM STACKS</text>
            <g fill="#F59E0B">
              <rect x="130" y="146" width="18" height="22"/><rect x="210" y="146" width="18" height="22"/>
              <rect x="290" y="146" width="18" height="22"/><rect x="370" y="146" width="18" height="22"/>
              <rect x="450" y="146" width="18" height="22"/><rect x="530" y="146" width="18" height="22"/>
              <rect x="610" y="146" width="18" height="22"/>
            </g>
            <rect x="55" y="172" width="650" height="64" rx="6" fill="#1E3A5F" stroke="#38BDF8" stroke-width="3"/>
            <line x1="70" y1="204" x2="690" y2="204" stroke="#F59E0B" stroke-width="10" stroke-dasharray="18 10"/>
            <text x="380" y="266" text-anchor="middle" fill="#FDE68A" font-size="20" font-weight="700">T-GLASS WOVEN REINFORCEMENT SHEET</text>
            <text x="380" y="305" text-anchor="middle" fill="#34D399" font-size="22" font-weight="700">DIMENSIONALLY STABLE · HIGH YIELD</text>
          </svg>
        </div>
      </div>
    `, 'Materials Physics · ABF / Multi-Chip AI Packaging')
  },
  {
    id: 's03_b',
    html: pageHtml('CH 03 / 10', 'CROSS-SECTION STACK', false, 40, `
      <div class="kicker">WHY BIGGER AI CHIPS MULTIPLY GLASS DEMAND</div>
      <h1 class="title">Inside an Advanced AI Accelerator Package</h1>
      <svg viewBox="0 0 1750 470" style="width:100%;height:470px;">
        <rect x="360" y="30" width="380" height="72" rx="6" fill="#334155" stroke="#94A3B8" stroke-width="3"/>
        <text x="550" y="75" text-anchor="middle" fill="#F8FAFC" font-size="26" font-weight="700">AI Compute Dies</text>
        <rect x="780" y="30" width="260" height="72" rx="6" fill="#1E293B" stroke="#38BDF8" stroke-width="3"/>
        <text x="910" y="75" text-anchor="middle" fill="#7DD3FC" font-size="24" font-weight="700">HBM Memory</text>
        <rect x="1080" y="30" width="260" height="72" rx="6" fill="#1E293B" stroke="#38BDF8" stroke-width="3"/>
        <text x="1210" y="75" text-anchor="middle" fill="#7DD3FC" font-size="24" font-weight="700">HBM Memory</text>

        <rect x="290" y="130" width="1120" height="58" rx="6" fill="rgba(148,163,184,0.2)" stroke="#CBD5E1" stroke-width="2.5"/>
        <text x="850" y="167" text-anchor="middle" fill="#F8FAFC" font-size="24" font-weight="700">Silicon Interposer / CoWoS Bridge Layer</text>

        <rect x="210" y="216" width="1280" height="70" rx="6" fill="rgba(56,189,248,0.16)" stroke="#38BDF8" stroke-width="2.5"/>
        <text x="850" y="260" text-anchor="middle" fill="#BAE6FD" font-size="25" font-weight="700">ABF Build-Up Layers (Ajinomoto Film + Copper Traces)</text>

        <rect x="170" y="306" width="1360" height="90" rx="8" fill="rgba(245,158,11,0.24)" stroke="#F59E0B" stroke-width="4"/>
        <path d="M190 351 H1510" stroke="#FDE68A" stroke-width="8" stroke-dasharray="22 14"/>
        <text x="850" y="344" text-anchor="middle" fill="#FDE68A" font-size="28" font-weight="800">NITTOBO T-GLASS CLOTH CORE (LOW-CTE SKELETON)</text>
        <text x="850" y="382" text-anchor="middle" fill="#F8FAFC" font-size="20">~90% Single-Supplier Chokepoint &bull; Zero Acceptable Warp</text>

        <text x="850" y="445" text-anchor="middle" fill="#94A3B8" font-family="Consolas" font-size="22">LARGER PACKAGE + MORE LAYERS = EXPONENTIALLY MORE T-GLASS PER GPU</text>
      </svg>
    `, 'Yole Group · Fusion Worldwide · Semiconductor Packaging Stack')
  },
  // CH 04
  {
    id: 's04_a',
    html: pageHtml('CH 04 / 10', 'GLOBAL SHARE ESTIMATE', true, 48, `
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
            <text x="680" y="103" fill="#94A3B8" font-size="20">10%</text>

            <text x="10" y="186" fill="#F8FAFC" font-size="26" font-weight="700">NER-Glass (Low-Dk Networking)</text>
            <rect x="10" y="205" width="660" height="58" rx="8" fill="#1E293B"/>
            <rect x="10" y="205" width="429" height="58" rx="8" fill="#38BDF8"/>
            <text x="414" y="244" text-anchor="end" fill="#0B1120" font-family="Consolas" font-size="28" font-weight="800">60&ndash;70% NITTOBO</text>
            <text x="454" y="244" fill="#94A3B8" font-size="20">Others</text>
          </svg>
        </div>
        <div class="card card-amber">
          <h3 class="amber">Why Relief Takes Until Mid-2027</h3>
          <ul style="font-size:25px;line-height:1.58;margin-left:28px;color:#E2E8F0;">
            <li>Specialty glass furnaces run continuously &mdash; zero overnight scale-up</li>
            <li>Zero-bubble filament drawing &amp; micron-clean weaving</li>
            <li>Months of substrate &amp; GPU reliability qualification</li>
            <li><strong>~&yen;15B</strong> Fukushima expansion + Taiwan lines underway</li>
            <li>Next-gen T-glass already targeting <strong>~30% lower CTE</strong></li>
          </ul>
        </div>
      </div>
    `, 'TrendForce · Yole Group · PublicNow · Tom’s Hardware')
  },
  {
    id: 's04_b',
    html: pageHtml('CH 04 / 10', 'SUPPLY CHAIN CASCADE', false, 54, `
      <div class="kicker">SINGLE POINT OF FAILURE</div>
      <h1 class="title">How One Glass Yarn Throttles the Entire AI Stack</h1>
      <svg viewBox="0 0 1750 380" style="width:100%;height:380px;">
        ${[
          { x: 20, w: 320, c: '#F59E0B', h: 'UPSTREAM', t: 'Nittobo', s: 'Fukushima & Taiwan\n~90% T-Glass' },
          { x: 400, w: 320, c: '#38BDF8', h: 'SUBSTRATES', t: 'Ibiden / Unimicron', s: 'Nan Ya Plastics\nABF + T-Glass Core' },
          { x: 780, w: 320, c: '#A78BFA', h: 'PACKAGING', t: 'TSMC CoWoS', s: 'Blackwell / Rubin\nMulti-chip assembly' },
          { x: 1160, w: 280, c: '#F87171', h: 'SQUEEZE', t: 'Allocations', s: 'Nvidia pre-booked\nRivals fight scraps' },
          { x: 1495, w: 235, c: '#34D399', h: 'CHALLENGERS', t: 'Mid-2027+', s: 'Taiwan Glass\nUnitika / Nan Ya' }
        ].map((b, i) => `
          <rect x="${b.x}" y="60" width="${b.w}" height="240" rx="16" fill="#111827" stroke="${b.c}" stroke-width="3"/>
          <text x="${b.x + 28}" y="112" fill="${b.c}" font-family="Consolas" font-size="20" font-weight="700">${b.h}</text>
          <text x="${b.x + 28}" y="168" fill="#F8FAFC" font-size="30" font-weight="800">${b.t}</text>
          <text x="${b.x + 28}" y="220" fill="#CBD5E1" font-size="22">${b.s.split('\n')[0]}</text>
          <text x="${b.x + 28}" y="254" fill="#94A3B8" font-size="20">${b.s.split('\n')[1]}</text>
          ${i < 4 ? `<line x1="${b.x + b.w + 8}" y1="180" x2="${b.x + b.w + 48}" y2="180" stroke="#94A3B8" stroke-width="4"/><polygon points="${b.x+b.w+44},170 ${b.x+b.w+56},180 ${b.x+b.w+44},190" fill="#94A3B8"/>` : ''}
        `).join('')}
      </svg>
      <p class="sub" style="text-align:center;max-width:100%;">Parallel to the 2021 <strong>Ajinomoto (ABF)</strong> crunch &mdash; invisible materials decide who ships silicon.</p>
    `, 'Fusion Worldwide · Yole Group · Tom’s Hardware')
  },
  // CH 05
  {
    id: 's05_a',
    html: pageHtml('CH 05 / 10', 'ARCHITECTURE SHIFT', true, 60, `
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
            ${[80,300,520].map(x => `<rect x="${x}" y="210" width="140" height="72" rx="8" fill="#111827" stroke="#64748B" stroke-width="2.5"/><text x="${x+70}" y="255" text-anchor="middle" fill="#CBD5E1" font-size="20">Server</text>`).join('')}
          </svg>
        </div>
        <div class="card card-cyan">
          <h3 class="cyan">AI Clusters: Massive East&ndash;West Optical Fabric</h3>
          <svg viewBox="0 0 740 310" style="width:100%;height:310px;">
            ${[[110,90],[370,90],[630,90],[110,235],[370,235],[630,235]].map(([x,y],i,arr) =>
              arr.slice(i+1).map(([x2,y2]) => `<line x1="${x}" y1="${y}" x2="${x2}" y2="${y2}" stroke="#38BDF8" stroke-width="3" opacity="0.65"/>`).join('')
            ).join('')}
            ${[[110,90],[370,90],[630,90],[110,235],[370,235],[630,235]].map(([x,y]) =>
              `<rect x="${x-68}" y="${y-30}" width="136" height="60" rx="10" fill="#0B1120" stroke="#F59E0B" stroke-width="3"/><text x="${x}" y="${y+8}" text-anchor="middle" fill="#FDE68A" font-size="20" font-weight="700">GPU Rack</text>`
            ).join('')}
          </svg>
        </div>
      </div>
    `, 'Network World · AI Cluster Optical Interconnect Architecture')
  },
  // CH 06
  {
    id: 's06_a',
    html: pageHtml('CH 06 / 10', 'CORNING · 1970 BREAKTHROUGH', true, 68, `
      <div class="kicker">OUTSIDE VAPOR DEPOSITION (OVD)</div>
      <h1 class="title">Why You Can&rsquo;t Melt Beach Sand Into <span class="amber">AI Fiber</span></h1>
      <svg viewBox="0 0 1750 430" style="width:100%;height:430px;">
        <rect x="30" y="30" width="380" height="360" rx="16" fill="#111827" stroke="#38BDF8" stroke-width="2.5"/>
        <text x="65" y="84" fill="#38BDF8" font-family="Consolas" font-size="22" font-weight="700">STEP 1 · VAPOR SOOT</text>
        <rect x="115" y="130" width="210" height="120" rx="60" fill="rgba(56,189,248,0.14)" stroke="#7DD3FC" stroke-width="3"/>
        <text x="220" y="198" text-anchor="middle" fill="#E0F2FE" font-size="22">Ultra-pure SiO2</text>
        <text x="65" y="315" fill="#CBD5E1" font-size="22">Layered soot deposited</text>
        <text x="65" y="348" fill="#CBD5E1" font-size="22">to exact index profile</text>

        <rect x="465" y="30" width="380" height="360" rx="16" fill="#111827" stroke="#F59E0B" stroke-width="2.5"/>
        <text x="500" y="84" fill="#F59E0B" font-family="Consolas" font-size="22" font-weight="700">STEP 2 · SINTER PREFORM</text>
        <rect x="570" y="115" width="170" height="150" rx="22" fill="rgba(245,158,11,0.22)" stroke="#F59E0B" stroke-width="3"/>
        <text x="655" y="198" text-anchor="middle" fill="#FEF3C7" font-size="22" font-weight="700">GLASS ROD</text>
        <text x="500" y="315" fill="#CBD5E1" font-size="22">Dried of trace water</text>
        <text x="500" y="348" fill="#CBD5E1" font-size="22">&amp; sintered bubble-free</text>

        <rect x="900" y="30" width="380" height="360" rx="16" fill="#111827" stroke="#FCD34D" stroke-width="2.5"/>
        <text x="935" y="84" fill="#FCD34D" font-family="Consolas" font-size="22" font-weight="700">STEP 3 · DRAW TOWER</text>
        <rect x="1065" y="110" width="50" height="70" fill="#F8FAFC"/>
        <polygon points="1065,180 1115,180 1094,250 1086,250" fill="#F59E0B"/>
        <line x1="1090" y1="250" x2="1090" y2="288" stroke="#38BDF8" stroke-width="4"/>
        <text x="935" y="315" fill="#CBD5E1" font-size="22">Pulled thinner than</text>
        <text x="935" y="348" fill="#CBD5E1" font-size="22">human hair w/ laser QC</text>

        <rect x="1335" y="30" width="390" height="360" rx="16" fill="#111827" stroke="#34D399" stroke-width="2.5"/>
        <text x="1370" y="84" fill="#34D399" font-family="Consolas" font-size="22" font-weight="700">RESULT · SMF-28</text>
        <circle cx="1530" cy="195" r="76" fill="rgba(52,211,153,0.12)" stroke="#34D399" stroke-width="3"/>
        <circle cx="1530" cy="195" r="14" fill="#E0F2FE"/>
        <text x="1370" y="315" fill="#CBD5E1" font-size="22">Global single-mode</text>
        <text x="1370" y="348" fill="#CBD5E1" font-size="22">standard since 1970</text>
      </svg>
    `, 'Corning History (Maurer, Keck & Schultz, 1970) · OVD Process')
  },
  // CH 07
  {
    id: 's07_a',
    html: pageHtml('CH 07 / 10', 'JANUARY 2026 MILESTONE', true, 75, `
      <div class="kicker">HYPERSCALER CAPACITY LOCK-IN</div>
      <h1 class="title">Meta &times; Corning: The <span class="amber">Up-to-$6B</span> Glass Contract</h1>
      <div class="grid-3" style="margin-top:16px;">
        <div class="card card-amber"><div class="big-num amber">$6B</div><div class="stat-label">Multiyear commitment through end of decade for AI fiber &amp; connectivity</div></div>
        <div class="card card-cyan"><div class="big-num cyan">+15&ndash;20%</div><div class="stat-label">Capacity expansion anchored at Corning&rsquo;s <strong>Hickory, North Carolina</strong> plant</div></div>
        <div class="card"><div class="big-num green">2030</div><div class="stat-label">Hyperscalers (Meta, Microsoft, Google, Amazon) booking factory lines years ahead</div></div>
      </div>
      <div class="card" style="margin-top:14px;">
        <p class="sub" style="font-size:26px;max-width:100%;">Old telecom cycle: lay fiber once, upgrade optics every decade. &nbsp;&bull;&nbsp; <strong class="amber">AI cluster reality:</strong> fiber density scales directly with GPU count &amp; switch radix.</p>
      </div>
    `, 'Corning Press Release (Jan 2026) · Fortune · Fierce Network')
  },
  // CH 08
  {
    id: 's08_a',
    html: pageHtml('CH 08 / 10', 'SHATTERING A 50-YEAR LIMIT', false, 84, `
      <div class="kicker">SOLID SILICA vs. HOLLOW-CORE DNANF</div>
      <h1 class="title">Guiding Light Through <span class="green">Pure Air</span> Instead of Glass</h1>
      <div class="grid-2" style="margin-top:8px;">
        <div class="card card-red">
          <h3 class="red">Legacy Solid Silica (SMF-28)</h3>
          <div class="big-num red" style="margin:12px 0;">~0.14 dB/km</div>
          <p class="stat-label" style="font-size:24px;color:#E2E8F0;">Rayleigh scattering floor at 1,550 nm</p>
          <div style="margin-top:26px;font-size:24px;color:#CBD5E1;">Refractive index: <strong>n &approx; 1.45</strong></div>
          <div style="margin-top:10px;font-size:24px;color:#CBD5E1;">Propagation delay: <strong class="red">~5.0 &mu;s / km</strong></div>
        </div>
        <div class="card" style="border-color:#34D399;background:rgba(52,211,153,0.08);">
          <h3 class="green">Microsoft DNANF Hollow-Core Fiber</h3>
          <div class="big-num green" style="margin:12px 0;">0.091 dB/km</div>
          <p class="stat-label" style="font-size:24px;color:#E2E8F0;">&lt;0.2 dB/km across 66 THz bandwidth</p>
          <div style="margin-top:26px;font-size:24px;color:#CBD5E1;">Speed vs silica: <strong class="green">+30% to +47% faster</strong></div>
          <div style="margin-top:10px;font-size:24px;color:#CBD5E1;">Latency: <strong class="green">~3.3&ndash;3.5 &mu;s/km (&minus;33%)</strong></div>
        </div>
      </div>
    `, 'Microsoft Research · Azure Fiber · Network World')
  },
  {
    id: 's08_b',
    html: pageHtml('CH 08 / 10', 'DNANF CROSS-SECTION', true, 89, `
      <div class="kicker">DOUBLE NESTED ANTIRESONANT NODELESS FIBER</div>
      <h1 class="title">How Five Paper-Thin Glass Petals <span class="cyan">Cage a Laser in Air</span></h1>
      <div class="grid-2" style="align-items:center;">
        <svg viewBox="0 0 600 440" style="width:100%;height:440px;">
          <circle cx="300" cy="220" r="195" fill="#0F172A" stroke="#38BDF8" stroke-width="8"/>
          <circle cx="300" cy="220" r="180" fill="#0B1120" stroke="#1E3A5F" stroke-width="2"/>
          ${[0, 72, 144, 216, 288].map((deg) => {
            const rad = (deg - 90) * Math.PI / 180;
            const cx = 300 + Math.cos(rad) * 116;
            const cy = 220 + Math.sin(rad) * 116;
            const icx = 300 + Math.cos(rad) * 134;
            const icy = 220 + Math.sin(rad) * 134;
            return `<circle cx="${cx}" cy="${cy}" r="58" fill="none" stroke="#34D399" stroke-width="5"/>
                    <circle cx="${icx}" cy="${icy}" r="36" fill="none" stroke="#34D399" stroke-width="3.5"/>
                    <circle cx="${300 + Math.cos(rad) * 150}" cy="${220 + Math.sin(rad) * 150}" r="18" fill="none" stroke="#34D399" stroke-width="2.5"/>`;
          }).join('')}
          <circle cx="300" cy="220" r="46" fill="rgba(56,189,248,0.22)" stroke="#E0F2FE" stroke-width="3"/>
          <circle cx="300" cy="220" r="18" fill="#E0F2FE"/>
          <text x="300" y="227" text-anchor="middle" fill="#0B1120" font-family="Consolas" font-size="14" font-weight="800">AIR</text>
        </svg>
        <div class="card">
          <h3 class="amber">Industrial Breakthrough</h3>
          <ul style="font-size:25px;line-height:1.56;margin-left:28px;color:#E2E8F0;">
            <li>Early Lumenisity HCF loss: <strong>~2.5 dB/km</strong></li>
            <li>Microsoft Research DNANF: <strong>0.091 dB/km</strong> (27&times; improvement!)</li>
            <li>Shaves <strong>&gt;1.5 ms</strong> per 1,000 km link</li>
            <li>Manufacturing partners: <strong>Corning &amp; Heraeus Covantics</strong></li>
          </ul>
        </div>
      </div>
    `, 'Microsoft Research · Lumenisity · arXiv · Fiber Infrastructure')
  },
  // CH 09
  {
    id: 's09_a',
    html: pageHtml('CH 09 / 10', 'BOTTLENECK SCORECARD', true, 94, `
      <div class="kicker">COMPARATIVE VERDICT</div>
      <h1 class="title">The Bottleneck Ledger Scorecard</h1>
      <table style="width:100%;border-collapse:collapse;font-size:23px;margin-top:14px;">
        <thead>
          <tr style="background:#1E293B;color:#FCD34D;">
            <th style="padding:20px;text-align:left;border:1px solid #334155;">Glass Layer</th>
            <th style="padding:20px;text-align:left;border:1px solid #334155;">Key Chokepoint</th>
            <th style="padding:20px;text-align:left;border:1px solid #334155;">Relief Window</th>
            <th style="padding:20px;text-align:center;border:1px solid #334155;">Severity</th>
          </tr>
        </thead>
        <tbody>
          <tr style="background:#111827;">
            <td style="padding:22px;border:1px solid #334155;"><strong class="amber">Nittobo T-Glass Cloth</strong></td>
            <td style="padding:22px;border:1px solid #334155;">~90% share · low-CTE ABF core</td>
            <td style="padding:22px;border:1px solid #334155;">Mid-2027+ (¥15B Fukushima)</td>
            <td style="padding:22px;text-align:center;border:1px solid #334155;font-family:Consolas;font-size:32px;font-weight:800;color:#F87171;">9.4 / 10</td>
          </tr>
          <tr style="background:#0F172A;">
            <td style="padding:22px;border:1px solid #334155;"><strong class="green">Hollow-Core DNANF</strong></td>
            <td style="padding:22px;border:1px solid #334155;">Sub-micron suspended air tubes</td>
            <td style="padding:22px;border:1px solid #334155;">Scaling w/ Corning &amp; Heraeus</td>
            <td style="padding:22px;text-align:center;border:1px solid #334155;font-family:Consolas;font-size:32px;font-weight:800;color:#F59E0B;">8.6 / 10</td>
          </tr>
          <tr style="background:#111827;">
            <td style="padding:22px;border:1px solid #334155;"><strong class="cyan">OVD Silica Preforms</strong></td>
            <td style="padding:22px;border:1px solid #334155;">Multi-decade vapor-deposition moat</td>
            <td style="padding:22px;border:1px solid #334155;">$6B Meta–Corning → 2030</td>
            <td style="padding:22px;text-align:center;border:1px solid #334155;font-family:Consolas;font-size:32px;font-weight:800;color:#38BDF8;">8.2 / 10</td>
          </tr>
        </tbody>
      </table>
    `, 'The Bottleneck Ledger Composite Analysis (2026-12-29)')
  },
  // CH 10
  {
    id: 's10_a',
    html: pageHtml('CH 10 / 10', 'NEXT EPISODE PREVIEW', true, 100, `
      <div class="kicker">THE PHYSICAL CEILING OF SOFTWARE</div>
      <h1 class="hero">Software Looks Weightless.<br><span class="amber">Its Ceiling Is Made of Glass.</span></h1>
      <p class="sub">From Fukushima silk looms to Hickory draw towers to five microscopic glass petals caging air &mdash; materials science decides how fast artificial intelligence can grow.</p>
      <div class="card card-cyan" style="max-width:1180px;margin-top:16px;">
        <div class="kicker" style="color:#F59E0B;margin-bottom:8px;">UP NEXT ON THE BOTTLENECK LEDGER · EPISODE 02</div>
        <h3 style="font-size:34px;">Why Nobody Can Build a Cheap Transformer for the AI Power Grid</h3>
      </div>
    `, 'The Bottleneck Ledger · Episode 01 Complete')
  }
];

function renderShot(htmlPath, pngPath, w, h) {
  const url = 'file:///' + htmlPath.replace(/\\/g, '/').replace(/ /g, '%20');
  execFileSync(BROWSER, [
    '--headless=new',
    '--disable-gpu',
    '--hide-scrollbars',
    `--window-size=${w},${h}`,
    `--screenshot=${pngPath}`,
    url
  ], { stdio: 'ignore', timeout: 45000 });
}

for (const s of slides) {
  const hp = path.join(HTML_DIR, `${s.id}.html`);
  const pp = path.join(SLIDES_DIR, `${s.id}.png`);
  fs.writeFileSync(hp, s.html, 'utf8');
  renderShot(hp, pp, 1920, 1080);
  console.log(`Rendered slide: ${s.id}.png (${(fs.statSync(pp).size / 1024).toFixed(1)} KB)`);
}

// Render 1280x720 High-CTR Thumbnail (distinct copper/navy brand, ZERO copy of Asianometry green boxes!)
const thumbHtml = `<!doctype html><html><head><meta charset="utf-8"><style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  html, body { width: 1280px; height: 720px; overflow: hidden; background: #070B14; font-family: "Segoe UI", Impact, Arial, sans-serif; color: #fff; }
  .bg { position: absolute; inset: 0; background:
    radial-gradient(circle at 76% 52%, rgba(245,158,11,0.34), transparent 38%),
    radial-gradient(circle at 82% 30%, rgba(56,189,248,0.28), transparent 34%),
    linear-gradient(125deg, #070B14 48%, #0F1A2E 100%);
  }
  .label {
    position: absolute; top: 44px; left: 52px;
    background: #F59E0B; color: #070B14; padding: 9px 20px;
    font-family: Consolas, monospace; font-size: 22px; font-weight: 900; letter-spacing: 2px; border-radius: 6px;
  }
  .title {
    position: absolute; top: 122px; left: 52px; width: 650px;
    font-size: 112px; font-weight: 900; line-height: 0.94; letter-spacing: -2px;
    text-shadow: 0 8px 32px rgba(0,0,0,0.85);
  }
  .sub {
    position: absolute; bottom: 52px; left: 52px;
    font-family: Consolas, monospace; font-size: 32px; font-weight: 800; color: #38BDF8;
    background: rgba(7,11,20,0.82); border: 2px solid #38BDF8; padding: 10px 20px; border-radius: 8px;
  }
</style></head><body>
  <div class="bg"></div>
  <svg viewBox="0 0 1280 720" style="position:absolute;inset:0;width:1280px;height:720px;">
    <g transform="translate(940,360)">
      <circle cx="0" cy="0" r="225" fill="rgba(11,17,32,0.88)" stroke="#38BDF8" stroke-width="10"/>
      <circle cx="0" cy="0" r="205" fill="none" stroke="rgba(56,189,248,0.35)" stroke-width="3"/>
      ${[0,72,144,216,288].map(deg => {
        const rad = (deg - 90) * Math.PI / 180;
        const cx = Math.cos(rad) * 130, cy = Math.sin(rad) * 130;
        return `<circle cx="${cx}" cy="${cy}" r="66" fill="none" stroke="#F59E0B" stroke-width="8"/>
                <circle cx="${Math.cos(rad)*152}" cy="${Math.sin(rad)*152}" r="40" fill="none" stroke="#FCD34D" stroke-width="5"/>`;
      }).join('')}
      <circle cx="0" cy="0" r="52" fill="rgba(56,189,248,0.35)" stroke="#E0F2FE" stroke-width="5"/>
      <circle cx="0" cy="0" r="22" fill="#E0F2FE"/>
    </g>
  </svg>
  <div class="label">THE 90% MONOPOLY</div>
  <div class="title">AI RUNS<br>ON <span style="color:#F59E0B;">GLASS.</span></div>
  <div class="sub">$6B CHOKEPOINT</div>
</body></html>`;
const thumbHtmlPath = path.join(HTML_DIR, 'thumb_ep01.html');
const thumbPngPath = path.join(THUMB_DIR, 'ep01_thumbnail_1280x720.png');
fs.writeFileSync(thumbHtmlPath, thumbHtml, 'utf8');
renderShot(thumbHtmlPath, thumbPngPath, 1280, 720);
console.log(`Rendered thumbnail: ep01_thumbnail_1280x720.png (${(fs.statSync(thumbPngPath).size / 1024).toFixed(1)} KB)`);
